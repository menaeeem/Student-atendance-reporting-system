package com.example.data.firebase

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.GoogleAuthProvider

data class GoogleSignInAccountInfo(
    val credential: AuthCredential,
    val email: String,
    val displayName: String?
)

object GoogleAuthHelper {
    suspend fun getGoogleCredential(context: Context): GoogleSignInAccountInfo? {
        val serverClientId = try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else "713433442202-908vg4493qlbnbo6hce1qni6ltfs1692.apps.googleusercontent.com"
        } catch (e: Exception) {
            "713433442202-908vg4493qlbnbo6hce1qni6ltfs1692.apps.googleusercontent.com"
        }

        val credentialManager = CredentialManager.create(context)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId = serverClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        return try {
            val result = credentialManager.getCredential(
                request = request,
                context = context
            )
            val credential = result.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                val email = googleIdTokenCredential.id
                val displayName = googleIdTokenCredential.displayName
                GoogleSignInAccountInfo(
                    credential = GoogleAuthProvider.getCredential(idToken, null),
                    email = email,
                    displayName = displayName
                )
            } else {
                null
            }
        } catch (e: GetCredentialCancellationException) {
            null
        }
    }
}
