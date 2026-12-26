package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.IRattalApp
import com.example.MainActivity
import com.example.R

class IRattalPlayerWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_PLAY) {
            val app = context.applicationContext as? IRattalApp
            app?.playerManager?.togglePlayPause()
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_TOGGLE_PLAY = "com.irattal.quran.widget.ACTION_TOGGLE_PLAY"
        private const val PREFS_NAME = "irattal_widget_prefs"
        private const val KEY_TITLE = "title"
        private const val KEY_SUBTITLE = "subtitle"
        private const val KEY_PLAYING = "is_playing"

        fun saveAndUpdate(context: Context, title: String, subtitle: String, isPlaying: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TITLE, title)
                .putString(KEY_SUBTITLE, subtitle)
                .putBoolean(KEY_PLAYING, isPlaying)
                .apply()
            updateAllWidgets(context)
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, IRattalPlayerWidget::class.java))
            ids.forEach { updateSingleWidget(context, manager, it) }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val title = prefs.getString(KEY_TITLE, context.getString(R.string.app_name))
                ?: context.getString(R.string.app_name)
            val subtitle = prefs.getString(KEY_SUBTITLE, context.getString(R.string.home_subtitle))
                ?: context.getString(R.string.home_subtitle)
            val isPlaying = prefs.getBoolean(KEY_PLAYING, false)

            val views = RemoteViews(context.packageName, R.layout.widget_irattal_player)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setTextViewText(R.id.widget_play_btn, if (isPlaying) "⏸" else "▶")

            val openIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, openIntent)

            val toggleIntent = PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, IRattalPlayerWidget::class.java).apply {
                    action = ACTION_TOGGLE_PLAY
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_play_btn, toggleIntent)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
