package com.mashle.app.domain.widget

/**
 * Instantâneo seguro e enxuto para o Widget da tela inicial do Android.
 * Quando [isPrivateLocked] == true (biometria ativa) ou usuário deslogado,
 * nenhum valor corporal é armazenado para o widget.
 */
data class WidgetSnapshot(
    val weightLabel: String,
    val goalLabel: String,
    val progressPercent: Int,
    val isPrivateLocked: Boolean = false
)

/**
 * Contrato multiplataforma para atualizar ou limpar o Widget da tela inicial.
 */
interface WidgetUpdater {
    fun update(snapshot: WidgetSnapshot)
    fun clear()
}
