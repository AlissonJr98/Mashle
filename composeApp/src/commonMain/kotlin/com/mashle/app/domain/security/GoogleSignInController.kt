package com.mashle.app.domain.security

/**
 * Resultado da tentativa de obter um ID Token do Google no aparelho.
 */
sealed interface GoogleSignInOutcome {
    data class Token(val idToken: String) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

/**
 * Contrato multiplataforma para disparar a tela nativa de escolha de conta Google.
 * No Android, usa o AndroidX Credential Manager moderno.
 */
interface GoogleSignInController {
    suspend fun requestGoogleIdToken(): GoogleSignInOutcome
}

object UnavailableGoogleSignInController : GoogleSignInController {
    override suspend fun requestGoogleIdToken(): GoogleSignInOutcome =
        GoogleSignInOutcome.Error("Login com Google indisponível neste ambiente.")
}
