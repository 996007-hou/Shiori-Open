package org.skepsun.kototoro.sync.google.data

import android.accounts.Account
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import org.skepsun.kototoro.sync.google.domain.GoogleDriveSyncAuthorizationException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleDriveAuthorization(
    val accessToken: String,
    val email: String?,
    val displayName: String?,
    val account: Account?,
)

@Singleton
class GoogleDriveSyncAuth @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun authorize(promptSelectAccount: Boolean = false): GoogleDriveAuthorization =
        throw UnsupportedOperationException("Google Drive authorization is unavailable in this build")

    suspend fun requireAccessToken(): String = authorize().accessToken

    fun authorizationFromIntent(data: Intent?): GoogleDriveAuthorization =
        throw UnsupportedOperationException("Google Drive authorization is unavailable in this build")

    suspend fun revokeAccess(account: Account?) = Unit

    companion object {
        const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
    }
}
