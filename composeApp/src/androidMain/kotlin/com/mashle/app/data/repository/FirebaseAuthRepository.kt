package com.mashle.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.mashle.app.domain.model.AuthResult
import com.mashle.app.domain.model.AuthUser
import com.mashle.app.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Implementação Android de autenticação utilizando Firebase Authentication.
 *
 * SEGURANÇA: nunca registra tokens, senhas ou e-mails em logs e converte erros técnicos
 * do Firebase em mensagens claras e amigáveis em português.
 */
class FirebaseAuthRepository : AuthRepository {

    private val auth: FirebaseAuth get() = Firebase.auth

    override fun observeCurrentUser(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toDomain())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toDomain())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override fun getCurrentUser(): AuthUser? = auth.currentUser?.toDomain()

    override suspend fun signInWithEmail(email: String, password: String): AuthResult =
        runAuthSafely {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user?.toDomain()
                ?: return@runAuthSafely AuthResult.Error("Não foi possível concluir o login.")
            AuthResult.Success(user)
        }

    override suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult =
        runAuthSafely {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = result.user
                ?: return@runAuthSafely AuthResult.Error("Não foi possível criar sua conta.")

            val cleanedName = name.trim()
            if (cleanedName.isNotEmpty()) {
                val updates = userProfileChangeRequest { displayName = cleanedName }
                runCatching { firebaseUser.updateProfile(updates).await() }
            }

            AuthResult.Success(
                firebaseUser.toDomain().copy(
                    displayName = cleanedName.ifEmpty { firebaseUser.displayName }
                )
            )
        }

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthResult =
        runAuthSafely {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user?.toDomain()
                ?: return@runAuthSafely AuthResult.Error("Não foi possível entrar com sua conta Google.")
            AuthResult.Success(user)
        }

    override suspend fun sendPasswordReset(email: String): AuthResult =
        runAuthSafely {
            auth.sendPasswordResetEmail(email.trim()).await()
            AuthResult.EmailSent
        }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun deleteAccount(beforeAuthDelete: suspend () -> Unit): AuthResult =
        runAuthSafely {
            val firebaseUser = auth.currentUser
                ?: return@runAuthSafely AuthResult.Error("Nenhuma conta ativa encontrada.")

            // Verifica se o último login foi recente (< 4 min) antes de apagar dados na nuvem,
            // evitando remover dados caso o Firebase exija reautenticação para excluir a conta.
            val lastSignIn = firebaseUser.metadata?.lastSignInTimestamp ?: 0L
            val elapsedMs = System.currentTimeMillis() - lastSignIn
            if (lastSignIn <= 0L || elapsedMs > RECENT_LOGIN_WINDOW_MS) {
                return@runAuthSafely AuthResult.Error(RECENT_LOGIN_REQUIRED_MESSAGE)
            }

            beforeAuthDelete()
            firebaseUser.delete().await()
            auth.signOut()
            AuthResult.AccountDeleted
        }

    private suspend fun runAuthSafely(block: suspend () -> AuthResult): AuthResult =
        try {
            block()
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseAuthError(e))
        }

    private fun mapFirebaseAuthError(e: Exception): String = when (e) {
        is FirebaseNetworkException ->
            "Sem conexão com a internet. Verifique sua rede e tente novamente."
        is FirebaseAuthRecentLoginRequiredException ->
            RECENT_LOGIN_REQUIRED_MESSAGE
        is FirebaseAuthWeakPasswordException ->
            "Senha muito fraca. Use pelo menos 6 caracteres."
        is FirebaseAuthUserCollisionException ->
            "Já existe uma conta cadastrada com este e-mail. Tente entrar ou recuperar sua senha."
        is FirebaseAuthInvalidUserException ->
            "Conta não encontrada ou desativada. Verifique o e-mail informado."
        is FirebaseAuthInvalidCredentialsException ->
            "E-mail ou senha inválidos. Confira os dados e tente novamente."
        else ->
            "Não foi possível autenticar agora. Tente novamente em instantes."
    }

    private fun FirebaseUser.toDomain(): AuthUser = AuthUser(
        uid = uid,
        email = email,
        displayName = displayName,
        photoUrl = photoUrl?.toString(),
        isEmailVerified = isEmailVerified
    )

    private companion object {
        const val RECENT_LOGIN_WINDOW_MS = 4 * 60 * 1000L
        const val RECENT_LOGIN_REQUIRED_MESSAGE =
            "Por segurança, saia da conta e entre novamente antes de excluir sua conta permanentemente."
    }
}
