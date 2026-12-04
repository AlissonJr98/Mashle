package com.mashle.app.widget

import android.content.Context
import android.content.Intent
import com.mashle.app.domain.widget.WidgetSnapshot
import com.mashle.app.domain.widget.WidgetUpdater

/**
 * Atualiza o estado do Widget Android de forma leve e segura, sem abrir SQLCipher
 * em background e ocultando valores quando o bloqueio biométrico está ativo.
 */
class AndroidWidgetUpdater(
    private val context: Context
) : WidgetUpdater {

    override fun update(snapshot: WidgetSnapshot) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (snapshot.isPrivateLocked) {
            prefs.edit()
                .putBoolean(KEY_LOCKED, true)
                .remove(KEY_WEIGHT_LABEL)
                .remove(KEY_GOAL_LABEL)
                .putInt(KEY_PROGRESS_PERCENT, 0)
                .apply()
        } else {
            prefs.edit()
                .putBoolean(KEY_LOCKED, false)
                .putString(KEY_WEIGHT_LABEL, snapshot.weightLabel)
                .putString(KEY_GOAL_LABEL, snapshot.goalLabel)
                .putInt(KEY_PROGRESS_PERCENT, snapshot.progressPercent.coerceIn(0, 100))
                .apply()
        }
        notifyWidget()
    }

    override fun clear() {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        notifyWidget()
    }

    private fun notifyWidget() {
        val intent = Intent(ACTION_REFRESH_WIDGET).apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)
    }

    companion object {
        const val PREFS_NAME = "mashle_widget_state"
        const val KEY_LOCKED = "is_locked"
        const val KEY_WEIGHT_LABEL = "weight_label"
        const val KEY_GOAL_LABEL = "goal_label"
        const val KEY_PROGRESS_PERCENT = "progress_percent"
        const val ACTION_REFRESH_WIDGET = "com.mashle.app.action.REFRESH_WIDGET"
    }
}
