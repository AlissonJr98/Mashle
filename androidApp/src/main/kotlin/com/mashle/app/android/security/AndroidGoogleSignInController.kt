package com.mashle.app.android.security

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.mashle.app.android.R
import com.mashle.app.domain.security.GoogleSignInController
import com.mashle.app.domain.security.GoogleSignInOutcome

/**
 * Implementação Android do Login com Google utilizando AndroidX Credential Manager.
 *
 * Usa o Web Client ID gerado automaticamente pelo plugin google-services a partir do
 * arquivo androidApp/google-services.json (R.string.default_web_client_id).
 */
class AndroidGoogleSignInController(
    private val activityContext: Context
) : GoogleSignInController {

    override suspend fun requestGoogleIdToken(): GoogleSignInOutcome {
        val webClientId = runCatching {
            activityContext.getString(R.string.default_web_client_id)
        }.getOrNull().orEmpty()

        if (webClientId.isBlank()) {
            return GoogleSignInOutcome.Error(
                "Configuração do Login com Google ausente. Verifique o google-services.json."
            )
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInOutcome.Token(googleCredential.idToken)
            } else {
                GoogleSignInOutcome.Error("Tipo de credencial Google inesperado.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Error(
                "Nenhuma conta Google encontrada neste aparelho. Adicione uma conta Google nas configurações do Android ou entre com e-mail e senha."
            )
        } catch (_: Exception) {
            GoogleSignInOutcome.Error(
                "Não foi possível conectar com o Google agora. Verifique sua internet ou tente entrar com e-mail."
            )
        }
    }
}
