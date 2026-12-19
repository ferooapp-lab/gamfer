package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.GamferDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

class LoveCounterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, LoveCounterWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, manager, ids)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_LOVE_COUNTER"

        fun refreshAllWidgets(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, LoveCounterWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    updateWidgets(context, manager, ids)
                }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val nowMillis = System.currentTimeMillis()
            val couple = runCatching {
                GamferDatabase.getInstance(context).gamferDao().getCoupleOnce()
            }.getOrNull()

            val coupleName = couple?.coupleName?.takeIf { it.isNotBlank() } ?: "Gamfer Aşkımız"
            val ownerName = couple?.ownerName?.takeIf { it.isNotBlank() } ?: "Ben"
            val partnerName = couple?.partnerName?.takeIf { it.isNotBlank() } ?: "Sevgilim"
            val startMillis = couple?.startDateMillis ?: (nowMillis - 86_400_000L * 120)

            val diffMillis = max(0L, nowMillis - startMillis)
            val totalMinutes = diffMillis / 60_000L
            val days = totalMinutes / 1_440L
            val hours = (totalMinutes % 1_440L) / 60L
            val minutes = totalMinutes % 60L

            val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale("tr"))
            val sinceLabel = "Başlangıç: ${dateFormatter.format(Date(startMillis))}"

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, LoveCounterWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_love_counter).apply {
                    setTextViewText(R.id.widget_title, "${coupleName.uppercase(Locale("tr"))} 💕")
                    setTextViewText(R.id.widget_subtitle, "$ownerName ❤️ $partnerName")
                    setTextViewText(R.id.widget_days_value, days.toString())
                    setTextViewText(R.id.widget_hours_value, String.format(Locale.US, "%02d", hours))
                    setTextViewText(R.id.widget_minutes_value, String.format(Locale.US, "%02d", minutes))
                    setTextViewText(R.id.widget_since_text, sinceLabel)
                    setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
