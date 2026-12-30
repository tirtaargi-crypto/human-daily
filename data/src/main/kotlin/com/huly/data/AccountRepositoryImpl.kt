package com.huly.data

import android.content.Context
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.huly.core.decodeLayout
import com.huly.core.decodeModules
import com.huly.domain.Account
import com.huly.domain.AccountRepository
import com.huly.domain.BackupResult
import com.huly.domain.BackupState
import com.huly.domain.HealthSettingsRepository
import com.huly.domain.IslamicSettingsRepository
import com.huly.domain.PreferencesRepository
import com.huly.domain.RemoteBackup
import com.huly.domain.SignUpResult
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.http.HttpMethod
import java.io.IOException
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

private const val WORK = "backup"
private const val OFFLINE = "Tidak ada koneksi. Coba lagi."

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private class SessionExpired : Exception()
private class ServerError(val status: Int) : Exception()

private class Remote(val revision: Long, val uploadId: String, val info: RemoteBackup, val data: JsonObject?)

@Singleton
class AccountRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: SupabaseApi,
    private val store: SessionStore,
    private val dao: BackupDao,
    private val preferences: PreferencesRepository,
    private val islamic: IslamicSettingsRepository,
    private val health: HealthSettingsRepository,
) : AccountRepository {
    /** One request at a time: a refresh token may only be used once. */
    private val mutex = Mutex()

    private val accountState = MutableStateFlow(store.session()?.let { Account(it.email) })
    override val account = accountState.asStateFlow()

    private val backupState = MutableStateFlow(readState())
    override val state = backupState.asStateFlow()

    private fun readState() =
        BackupState(store.lastBackup.takeIf { it > 0 }?.let(Instant::ofEpochMilli), store.auto)

    override suspend fun signIn(email: String, password: String): String? = locked {
        try {
            val reply = api.send(
                HttpMethod.Post, "/auth/v1/token?grant_type=password", credentials(email, password),
            )
            val body = reply.json() as? JsonObject
            if (reply.ok && body != null && remember(body)) null else authMessage(reply)
        } catch (e: IOException) {
            OFFLINE
        }
    }

    override suspend fun signUp(email: String, password: String): SignUpResult = locked {
        try {
            val reply = api.send(HttpMethod.Post, "/auth/v1/signup", credentials(email, password))
            val body = reply.json() as? JsonObject
            when {
                !reply.ok || body == null -> SignUpResult.Failed(authMessage(reply))
                remember(body) -> SignUpResult.SignedIn
                else -> SignUpResult.ConfirmEmail
            }
        } catch (e: IOException) {
            SignUpResult.Failed(OFFLINE)
        }
    }

    override suspend fun signOut() = locked {
        val session = store.session()
        if (session != null) {
            try {
                api.send(HttpMethod.Post, "/auth/v1/logout", token = session.access)
            } catch (e: IOException) {
                // Signing out of this phone must work offline too.
            }
        }
        forget()
    }

    override suspend fun backup(overwrite: Boolean): BackupResult = guarded {
        val session = fresh()
        var remote = fetch(session, withData = false)
        // An earlier upload may have arrived although its answer was lost.
        if (remote != null && remote.uploadId == store.pendingUpload) store.revision = remote.revision
        if (remote != null && remote.revision != store.revision && !overwrite) {
            return@guarded BackupResult.Conflict(remote.info)
        }
        val current = preferences.preferences.first()
        val snapshot = Snapshot(
            name = current.name,
            layout = current.toLayoutBackup(),
            tables = dao.read(),
            islamic = islamic.settings.value.toBackup(),
            health = health.settings.value.toBackup(),
        )
        val uploadId = UUID.randomUUID().toString()
        store.pendingUpload = uploadId
        val next = (remote?.revision ?: 0) + 1
        val body = buildJsonObject {
            put("revision", next)
            put("upload_id", uploadId)
            put("device", "${Build.MANUFACTURER} ${Build.MODEL}".take(80))
            put("data", json.encodeToJsonElement(snapshot))
        }.toString()
        val reply = if (remote == null) {
            api.send(HttpMethod.Post, "/rest/v1/backups?select=revision", body, session.access, representation = true)
        } else {
            // The revision filter makes the update a no-op if someone else wrote in between.
            api.send(
                HttpMethod.Patch,
                "/rest/v1/backups?select=revision&user_id=eq.${session.userId}&revision=eq.${remote.revision}",
                body, session.access, representation = true,
            )
        }
        val written = reply.ok && (reply.json() as? JsonArray)?.isNotEmpty() == true
        if (!written) {
            // The table refuses documents over its size limit (a check constraint, code 23514).
            if (!reply.ok && (reply.json() as? JsonObject)?.text("code") == "23514") {
                return@guarded BackupResult.Failed("Data terlalu besar untuk dicadangkan (batas 5 MB)")
            }
            if (!reply.ok && reply.status != 409) throw ServerError(reply.status)
            remote = fetch(session, withData = false)
            return@guarded remote?.let { BackupResult.Conflict(it.info) }
                ?: BackupResult.Failed("Cadangan gagal disimpan")
        }
        store.revision = next
        store.pendingUpload = null
        store.lastBackup = System.currentTimeMillis()
        backupState.value = readState()
        BackupResult.Done
    }

    override suspend fun restore(): BackupResult = guarded {
        val remote = fetch(fresh(), withData = true) ?: return@guarded BackupResult.Empty
        val data = remote.data ?: return@guarded BackupResult.Failed("Cadangan rusak")
        val snapshot = runCatching { json.decodeFromJsonElement<Snapshot>(data) }.getOrNull()
            ?: return@guarded BackupResult.Failed("Cadangan rusak")
        if (snapshot.version > SNAPSHOT_VERSION) {
            return@guarded BackupResult.Failed("Perbarui aplikasi untuk membuka cadangan ini")
        }
        dao.replace(snapshot.tables, snapshot.version)
        islamic.update { snapshot.islamic.toSettings() }
        health.update { snapshot.health.toSettings() }
        preferences.setName(snapshot.name)
        snapshot.layout?.let { saved ->
            preferences.updateHome { decodeLayout(saved.order, saved.hidden, saved.shortcuts) }
            preferences.updateHiddenModules { decodeModules(saved.hiddenModules) }
        }
        store.revision = remote.revision
        store.pendingUpload = null
        store.lastBackup = remote.info.updatedAt.toEpochMilli()
        backupState.value = readState()
        BackupResult.Done
    }

    override suspend fun deleteBackup(): BackupResult = guarded {
        val session = fresh()
        val reply = api.send(HttpMethod.Delete, "/rest/v1/backups?user_id=eq.${session.userId}", token = session.access)
        if (!reply.ok) throw ServerError(reply.status)
        // Otherwise the next automatic run would put it straight back.
        applyAuto(false)
        store.revision = 0
        store.pendingUpload = null
        store.lastBackup = 0
        backupState.value = readState()
        BackupResult.Done
    }

    override fun setAuto(enabled: Boolean) {
        applyAuto(enabled)
        backupState.value = readState()
    }

    private fun applyAuto(enabled: Boolean) {
        store.auto = enabled
        val work = WorkManager.getInstance(context)
        if (!enabled) {
            work.cancelUniqueWork(WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private suspend fun <T> locked(block: suspend () -> T): T =
        withContext(Dispatchers.IO) { mutex.withLock { block() } }

    private suspend fun guarded(block: suspend () -> BackupResult): BackupResult = locked {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SessionExpired) {
            forget()
            BackupResult.Failed("Sesi berakhir. Masuk lagi.")
        } catch (e: IOException) {
            BackupResult.Failed(OFFLINE, retry = true)
        } catch (e: ServerError) {
            BackupResult.Failed("Server menolak permintaan (${e.status})", retry = e.status >= 500)
        } catch (e: Exception) {
            BackupResult.Failed("Terjadi kesalahan")
        }
    }

    /** A session whose access token is still valid for at least a minute. */
    private suspend fun fresh(): Session {
        val session = store.session() ?: throw SessionExpired()
        if (session.expiresAt - 60 > Instant.now().epochSecond) return session
        val body = buildJsonObject { put("refresh_token", session.refresh) }.toString()
        val reply = api.send(HttpMethod.Post, "/auth/v1/token?grant_type=refresh_token", body)
        if (reply.status in 400..403) throw SessionExpired()
        if (!reply.ok) throw ServerError(reply.status)
        val json = reply.json() as? JsonObject ?: throw ServerError(reply.status)
        if (!save(json)) throw ServerError(reply.status)
        return store.session() ?: throw SessionExpired()
    }

    private suspend fun fetch(session: Session, withData: Boolean): Remote? {
        val columns = "revision,upload_id,device,updated_at" + if (withData) ",data" else ""
        val reply = api.send(HttpMethod.Get, "/rest/v1/backups?select=$columns", token = session.access)
        if (reply.status == 401) throw SessionExpired()
        if (!reply.ok) throw ServerError(reply.status)
        val row = (reply.json() as? JsonArray)?.firstOrNull() as? JsonObject ?: return null
        return Remote(
            revision = row.text("revision")?.toLongOrNull() ?: throw ServerError(reply.status),
            uploadId = row.text("upload_id").orEmpty(),
            info = RemoteBackup(
                OffsetDateTime.parse(row.text("updated_at")).toInstant(),
                row.text("device").orEmpty(),
            ),
            data = row["data"] as? JsonObject,
        )
    }

    private fun credentials(email: String, password: String) = buildJsonObject {
        put("email", email.trim())
        put("password", password)
    }.toString()

    /** Stores the tokens of a sign-in. False when the answer carries none. */
    private fun remember(body: JsonObject): Boolean {
        if (!save(body)) return false
        // Unknown until this phone backs up or restores, so an existing copy is never replaced unasked.
        store.revision = 0
        store.pendingUpload = null
        accountState.value = store.session()?.let { Account(it.email) }
        backupState.value = readState()
        return true
    }

    private fun save(body: JsonObject): Boolean {
        val user = body["user"] as? JsonObject ?: return false
        store.save(
            Session(
                userId = user.text("id") ?: return false,
                email = user.text("email").orEmpty(),
                access = body.text("access_token") ?: return false,
                refresh = body.text("refresh_token") ?: return false,
                expiresAt = Instant.now().epochSecond + (body.text("expires_in")?.toLongOrNull() ?: 3600),
            ),
        )
        return true
    }

    private fun forget() {
        applyAuto(false)
        store.clear()
        accountState.value = null
        backupState.value = readState()
    }

    private fun authMessage(reply: Reply): String {
        val body = reply.json() as? JsonObject
        return when (body?.text("error_code")) {
            "invalid_credentials" -> "Email atau password salah"
            "email_not_confirmed" -> "Email belum dikonfirmasi. Buka tautan di email Anda."
            "user_already_exists", "email_exists" -> "Email sudah terdaftar"
            "weak_password" -> "Password terlalu lemah"
            "signup_disabled" -> "Pendaftaran akun baru ditutup"
            "email_address_invalid" -> "Alamat email tidak valid"
            "email_address_not_authorized" -> "Alamat ini belum bisa menerima email dari server"
            "over_email_send_rate_limit", "over_request_rate_limit" -> "Terlalu sering. Coba lagi nanti."
            else -> body?.text("msg") ?: "Gagal (${reply.status})"
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackupEntryPoint {
    fun accounts(): AccountRepository
}

/** Daily upload. It never overwrites a newer server copy; that waits for the user. */
class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val accounts = EntryPointAccessors.fromApplication(applicationContext, BackupEntryPoint::class.java).accounts()
        if (accounts.account.value == null) return Result.success()
        val result = accounts.backup()
        return if (result is BackupResult.Failed && result.retry && runAttemptCount < 5) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}
