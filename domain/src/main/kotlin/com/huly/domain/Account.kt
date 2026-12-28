package com.huly.domain

import java.time.Instant
import kotlinx.coroutines.flow.StateFlow

data class Account(val email: String)

data class RemoteBackup(val updatedAt: Instant, val device: String)

data class BackupState(val lastBackup: Instant? = null, val auto: Boolean = false)

sealed interface SignUpResult {
    data object SignedIn : SignUpResult
    data object ConfirmEmail : SignUpResult
    data class Failed(val message: String) : SignUpResult
}

sealed interface BackupResult {
    data object Done : BackupResult

    /** There is no backup on the server. */
    data object Empty : BackupResult

    /** The server copy was written elsewhere since this phone last saw it. Nothing was changed. */
    data class Conflict(val remote: RemoteBackup) : BackupResult

    data class Failed(val message: String, val retry: Boolean = false) : BackupResult
}

/** Optional account. Everything keeps working on the phone without it. */
interface AccountRepository {
    val account: StateFlow<Account?>
    val state: StateFlow<BackupState>

    /** Returns a message to show, or null on success. */
    suspend fun signIn(email: String, password: String): String?
    suspend fun signUp(email: String, password: String): SignUpResult
    suspend fun signOut()

    /** [overwrite] replaces the server copy even when it is newer; only after the user chose to. */
    suspend fun backup(overwrite: Boolean = false): BackupResult

    /** Replaces the data on this phone with the server copy. */
    suspend fun restore(): BackupResult
    suspend fun deleteBackup(): BackupResult
    fun setAuto(enabled: Boolean)
}
