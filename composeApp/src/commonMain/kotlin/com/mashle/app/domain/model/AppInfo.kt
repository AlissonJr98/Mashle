package com.mashle.app.domain.model

/**
 * Informações institucionais e resumo da Política de Privacidade exibidos
 * na seção "Sobre o Mashle" dentro do próprio aplicativo.
 */
object AppInfo {
    const val APP_NAME = "Mashle"
    const val VERSION_NAME = "5.4.0"

    val SECURITY_HIGHLIGHTS: List<String> = listOf(
        "Banco local criptografado (SQLCipher + Android Keystore)",
        "Nuvem privada protegida (Cloud Firestore owner-only)",
        "Fotos de progresso 100% locais (nunca saem do aparelho)",
        "Zero anúncios, zero rastreadores comerciais, 100% gratuito"
    )

    val PRIVACY_SECTIONS: List<Pair<String, String>> = listOf(
        "1. Dados utilizados" to
            "Armazenamos apenas dados da sua conta (e-mail/nome via Firebase Auth), seus registros privados de peso e medidas, e — caso você configure — seu perfil social (@usuario, conquistas e amizades). Integração com Android Health Connect (leitura e escrita opcional de peso) só funciona se você autorizar expressamente.",
        "2. Proteção e criptografia" to
            "Seus dados locais ficam em um banco SQLCipher cuja chave nasce no Android Keystore, com backup automático do sistema bloqueado. Na nuvem, regras rigorosas garantem acesso exclusivo ao titular. Fotos de progresso ficam apenas na pasta privada interna do app e não aparecem na Galeria.",
        "3. Privacidade social por padrão" to
            "No perfil social, seu peso atual exato e sua variação vêm desligados por padrão. Quando uma opção está desativada, o dado nem sequer é gravado no documento público.",
        "4. O que nunca fazemos" to
            "Não exibimos anúncios, não vendemos nem compartilhamos seus dados de saúde com terceiros e não fazemos rastreamento comercial. PDFs, CSVs, cartões compartilháveis e lembretes são gerados localmente no aparelho.",
        "5. Exclusão completa (LGPD / Google Play)" to
            "A qualquer momento, em Configurações > Seus dados e conta, você pode exportar seus dados, apagar todo o histórico ou excluir permanentemente sua conta (Firebase Auth, nuvem Firestore, @usuario, amizades e aparelho).",
        "6. Aviso educativo" to
            "Cálculos como IMC, % de gordura (US Navy), Relação Cintura-Altura, TMB/TDEE e proteína são estimativas informativas e não substituem avaliação médica ou nutricional."
    )
}
