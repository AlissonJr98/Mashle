package com.mashle.app.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.mashle.app.android.MainActivity
import com.mashle.app.android.R
import com.mashle.app.widget.AndroidWidgetUpdater

/**
 * Widget oficial do Mashle na tela inicial do Android:
 * - Mostra peso atual, barra de progresso até a meta e botão "+" de 1 toque para registrar peso.
 * - Respeita automaticamente o bloqueio biométrico (oculta valores quando protegido).
 */
class MashleWeightWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AndroidWidgetUpdater.ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, MashleWeightWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            }
        }
    }

    private fun updateSingleWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int
    ) {
        val prefs = context.getSharedPreferences(AndroidWidgetUpdater.PREFS_NAME, Context.MODE_PRIVATE)
        val isLocked = prefs.getBoolean(AndroidWidgetUpdater.KEY_LOCKED, false)
        val weightLabel = prefs.getString(AndroidWidgetUpdater.KEY_WEIGHT_LABEL, null)
        val goalLabel = prefs.getString(AndroidWidgetUpdater.KEY_GOAL_LABEL, null)
        val progress = prefs.getInt(AndroidWidgetUpdater.KEY_PROGRESS_PERCENT, 0).coerceIn(0, 100)

        val views = RemoteViews(context.packageName, R.layout.widget_mashle_weight)

        if (isLocked) {
            views.setTextViewText(R.id.widget_weight_value, "Protegido")
            views.setTextViewText(R.id.widget_goal_label, "Bloqueio por biometria ativo")
            views.setTextViewText(R.id.widget_percent_label, "")
            views.setProgressBar(R.id.widget_goal_progress, 100, 0, false)
            views.setViewVisibility(R.id.widget_goal_progress, View.GONE)
        } else if (weightLabel.isNullOrBlank()) {
            views.setTextViewText(R.id.widget_weight_value, "Mashle")
            views.setTextViewText(R.id.widget_goal_label, "Toque em + para registrar seu peso")
            views.setTextViewText(R.id.widget_percent_label, "")
            views.setProgressBar(R.id.widget_goal_progress, 100, 0, false)
            views.setViewVisibility(R.id.widget_goal_progress, View.VISIBLE)
        } else {
            views.setTextViewText(R.id.widget_weight_value, weightLabel)
            views.setTextViewText(R.id.widget_goal_label, goalLabel ?: "Acompanhe sua meta")
            views.setTextViewText(R.id.widget_percent_label, "$progress%")
            views.setProgressBar(R.id.widget_goal_progress, 100, progress, false)
            views.setViewVisibility(R.id.widget_goal_progress, View.VISIBLE)
        }

        // Toque no cartão abre o app normalmente
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

        // Toque no "+" abre direto a tela de Registrar Peso
        val addWeightIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_WIDGET_ADD_WEIGHT
            putExtra(MainActivity.EXTRA_OPEN_ADD_WEIGHT, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val addWeightPending = PendingIntent.getActivity(
            context,
            REQ_ADD_WEIGHT,
            addWeightIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_add_button, addWeightPending)

        manager.updateAppWidget(widgetId, views)
    }

    private companion object {
        const val REQ_OPEN_APP = 51001
        const val REQ_ADD_WEIGHT = 51002
    }
}
