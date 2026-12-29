package com.huly.domain

data class AppUpdate(
    val version: String,
    val notes: List<String>,
    val url: String,
    val size: Long,
    val sha256: String?,
)

sealed interface UpdateCheck {
    data class Available(val update: AppUpdate) : UpdateCheck
    data object UpToDate : UpdateCheck
    data object Failed : UpdateCheck
}

interface UpdateRepository {
    suspend fun check(currentVersion: String): UpdateCheck

    /** Downloads and verifies the installer. Returns its path, or null when anything is wrong. */
    suspend fun download(update: AppUpdate, onProgress: (Float) -> Unit): String?
}
