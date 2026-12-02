package com.mashle.app.domain.security

/**
 * Contrato multiplataforma para autenticação biométrica / credencial nativa do aparelho.
 *
 * No Android, é implementado com BiometricPrompt (digital, facial, PIN ou padrão do sistema).
 * No iOS, poderá ser implementado com LocalAuthentication (Face ID / Touch ID) no futuro.
 */
interface BiometricAuthController {
    fun isAvailable(): Boolean
    fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )
}

/**
 * Implementação padrão segura para ambientes sem suporte biométrico configurado.
 */
object UnavailableBiometricAuthController : BiometricAuthController {
    override fun isAvailable(): Boolean = false

    override fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        onError("Configure uma biometria ou PIN nas configurações do aparelho primeiro.")
    }
}
