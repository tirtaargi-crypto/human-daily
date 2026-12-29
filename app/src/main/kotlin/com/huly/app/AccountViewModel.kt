package com.huly.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.domain.AccountRepository
import com.huly.domain.BackupResult
import com.huly.domain.SignUpResult
import com.huly.feature.islamic.AdhanScheduler
import com.huly.feature.productivity.ReminderScheduler
import com.huly.feature.profile.AccountUi
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val accounts: AccountRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val local = MutableStateFlow(AccountUi())

    val ui = combine(accounts.account, accounts.state, local) { account, backup, ui ->
        ui.copy(email = account?.email, backup = backup)
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000),
        AccountUi(accounts.account.value?.email, accounts.state.value),
    )

    /** One action at a time; buttons are disabled while it runs. */
    private fun act(block: suspend () -> Unit) {
        if (local.value.busy) return
        local.value = AccountUi(busy = true)
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                show("Terjadi kesalahan", failed = true)
            } finally {
                local.update { it.copy(busy = false) }
            }
        }
    }

    private fun show(message: String, failed: Boolean = false) {
        local.update { it.copy(message = message, failed = failed) }
    }

    private fun report(result: BackupResult, done: String) {
        when (result) {
            BackupResult.Done -> show(done)
            BackupResult.Empty -> show("Belum ada cadangan di server")
            is BackupResult.Conflict -> local.update { it.copy(conflict = result.remote) }
            is BackupResult.Failed -> show(result.message, failed = true)
        }
    }

    fun signIn(email: String, password: String) = act {
        accounts.signIn(email, password)?.let { show(it, failed = true) }
    }

    fun signUp(email: String, password: String) = act {
        when (val result = accounts.signUp(email, password)) {
            SignUpResult.SignedIn -> show("Akun dibuat")
            SignUpResult.ConfirmEmail -> show(
                "Cek email Anda dan buka tautan konfirmasinya, lalu tekan Masuk. " +
                    "Halaman yang terbuka boleh diabaikan.",
            )
            is SignUpResult.Failed -> show(result.message, failed = true)
        }
    }

    fun signOut() = act { accounts.signOut() }

    fun backup(overwrite: Boolean) = act { report(accounts.backup(overwrite), "Data sudah dicadangkan") }

    fun restore() = act {
        val result = accounts.restore()
        // Restored settings and tasks may have different reminders.
        if (result == BackupResult.Done) {
            AdhanScheduler.schedule(context)
            ReminderScheduler.refresh(context)
        }
        report(result, "Data sudah dipulihkan")
    }

    fun delete() = act { report(accounts.deleteBackup(), "Cadangan di server sudah dihapus") }

    fun setAuto(enabled: Boolean) = accounts.setAuto(enabled)

    fun dismissConflict() {
        local.update { it.copy(conflict = null) }
    }
}
