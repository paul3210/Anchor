package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class GoogleAccount(
    val displayName: String,
    val email: String,
    val avatarUrl: String,
    val subject: String,
)

/**
 * Google Sign-In through Credential Manager. The profile is kept on the device
 * for display only: the ID token is not verified by a server, so never use it
 * to grant Pro or other privileges.
 */
class AnchorAuthManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("anchor_google_account", Context.MODE_PRIVATE)
    private val credentialManager = CredentialManager.create(appContext)

    private val _account = MutableStateFlow(load())
    val account: StateFlow<GoogleAccount?> = _account.asStateFlow()

    suspend fun signIn(activity: Activity): Result<GoogleAccount> {
        if (WEB_CLIENT_ID.startsWith("YOUR_")) {
            return Result.failure(IllegalStateException("Google Sign-In is not configured yet."))
        }
        return try {
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(WEB_CLIENT_ID)
                .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = credentialManager.getCredential(activity, request).credential
            check(
                credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
            ) { "Unexpected credential type." }
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            val account = GoogleAccount(
                displayName = google.displayName ?: google.id,
                email = google.id,
                avatarUrl = google.profilePictureUri?.toString().orEmpty(),
                subject = subjectOf(google.idToken),
            )
            save(account)
            Result.success(account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in canceled."))
        } catch (e: NoCredentialException) {
            Result.failure(IllegalStateException("Add a Google account to this device, then try again."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Google Sign-In failed. Check your connection."))
        }
    }

    suspend fun signOut() {
        prefs.edit().clear().apply()
        _account.value = null
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The local profile is already removed.
        }
    }

    private fun subjectOf(idToken: String): String {
        val payload = Base64.decode(idToken.split(".")[1], Base64.URL_SAFE)
        return JSONObject(String(payload, Charsets.UTF_8)).getString("sub")
    }

    private fun load(): GoogleAccount? {
        val subject = prefs.getString("subject", null) ?: return null
        return GoogleAccount(
            displayName = prefs.getString("name", "").orEmpty(),
            email = prefs.getString("email", "").orEmpty(),
            avatarUrl = prefs.getString("avatar", "").orEmpty(),
            subject = subject,
        )
    }

    private fun save(account: GoogleAccount) {
        prefs.edit()
            .putString("name", account.displayName)
            .putString("email", account.email)
            .putString("avatar", account.avatarUrl)
            .putString("subject", account.subject)
            .apply()
        _account.value = account
    }

    companion object {
        // The OAuth "Web application" client ID, not the Android one.
        const val WEB_CLIENT_ID = "YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"
    }
}
