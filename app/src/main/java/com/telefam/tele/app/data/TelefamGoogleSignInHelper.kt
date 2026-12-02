package com.telefam.tele.app.data

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.telefam.tele.app.BuildConfig

sealed class TelefamGoogleCredentialResult {
    data class Success(val idToken: String) : TelefamGoogleCredentialResult()
    data object Cancelled : TelefamGoogleCredentialResult()
    data object UnavailableOrFailed : TelefamGoogleCredentialResult()
}

class TelefamGoogleSignInHelper {
    suspend fun requestGoogleIdToken(activity: Activity): TelefamGoogleCredentialResult {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty() || webClientId.startsWith("YOUR_")) {
            return TelefamGoogleCredentialResult.UnavailableOrFailed
        }
        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val response = credentialManager.getCredential(
                request = request,
                context = activity
            )
            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                TelefamGoogleCredentialResult.Success(googleCred.idToken)
            } else {
                TelefamGoogleCredentialResult.UnavailableOrFailed
            }
        } catch (_: GetCredentialCancellationException) {
            TelefamGoogleCredentialResult.Cancelled
        } catch (_: GetCredentialException) {
            TelefamGoogleCredentialResult.UnavailableOrFailed
        } catch (_: Throwable) {
            TelefamGoogleCredentialResult.UnavailableOrFailed
        }
    }
}
