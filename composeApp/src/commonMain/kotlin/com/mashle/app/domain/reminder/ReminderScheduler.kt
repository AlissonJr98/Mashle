package com.mashle.app.domain.reminder

/**
 * Contrato multiplataforma para agendamento de lembretes locais (100% offline e gratuito).
 */
interface ReminderScheduler {
    fun schedule(hour: Int, minute: Int, daysOfWeek: Set<Int>)
    fun cancel()
    fun sendTestNotification(): Boolean = false
}

/**
 * Controlador de permissão de notificação (Android 13+ exige POST_NOTIFICATIONS em runtime).
 */
interface NotificationPermissionController {
    fun hasPermission(): Boolean
    fun requestPermission(onResult: (granted: Boolean) -> Unit)
}

object GrantedNotificationPermissionController : NotificationPermissionController {
    override fun hasPermission(): Boolean = true
    override fun requestPermission(onResult: (granted: Boolean) -> Unit) = onResult(true)
}
