package com.mashle.app.domain.export

/**
 * Dados para gerar o cartão visual compartilhável (WhatsApp / Instagram Stories).
 * Por privacidade, o peso exato NUNCA é incluído neste cartão.
 */
data class ShareCardData(
    val displayName: String,
    val username: String?,
    val badgeEmoji: String,
    val badgeTitle: String,
    val badgeDescription: String,
    val streakDays: Int,
    val unlockedCount: Int,
    val totalAchievements: Int,
    val goalProgressPercent: Int? = null
)

/**
 * Contrato multiplataforma para gerar imagem estilizada do Mashle e abrir o compartilhamento nativo.
 */
interface ShareCardExporter {
    suspend fun shareAchievementCard(data: ShareCardData): ExportResult
}
