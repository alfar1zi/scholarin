package com.lockin.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.lockin.app.R
import com.lockin.app.domain.WidgetDataAggregator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget 4 (2x2): Playful Gen-Z Daily Lock-In Vibe Card
 * featuring mood-reactive Scholarin mascot die-cut sticker, pastel washi tape,
 * BKT readiness gauge, streak flame sticker, and next WIB study block.
 */
class DailyVibeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgetsSuspend(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        suspend fun updateWidgetsSuspend(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val deps = ScholarinWidgetUpdater.resolveDeps() ?: return
            runCatching { deps.initializer.ensureSeeded() }

            val now = System.currentTimeMillis()
            val settings = runCatching { deps.prefs.getCurrentSettings() }.getOrDefault(com.lockin.app.data.preferences.LockInSettings())
            val sessions = runCatching { deps.db.focusSessionDao().getSinceOnce(0L) }.getOrDefault(emptyList())
            val attempts = runCatching { deps.db.practiceAttemptDao().getAllOnce() }.getOrDefault(emptyList())
            val oral = runCatching { deps.db.oralRecordingDao().getAllOnce() }.getOrDefault(emptyList())
            val nodes = runCatching { deps.db.masteryDao().getAllOnce() }.getOrDefault(emptyList())
            val schedules = runCatching { deps.db.scheduleDao().getAllOnce() }.getOrDefault(emptyList())
            val mocks = runCatching { deps.db.mockExamDao().getAllOnce() }.getOrDefault(emptyList())

            val data = WidgetDataAggregator.buildDailyVibe(
                nowEpoch = now,
                sessions = sessions,
                attempts = attempts,
                oralRecordings = oral,
                masteryNodes = nodes,
                schedules = schedules,
                settings = settings,
                mockExamSessions = mocks
            )

            val cardBmp = WidgetStickerRenderer.renderDailyVibeCard(context, data)

            for (id in appWidgetIds) {
                val rv = RemoteViews(context.packageName, R.layout.widget_daily_vibe)
                rv.setImageViewBitmap(R.id.img_daily_vibe, cardBmp)

                val openToday = ScholarinWidgetUpdater.buildDeepLinkPendingIntent(
                    context = context,
                    requestCode = 74000 + id,
                    tab = 0
                )
                rv.setOnClickPendingIntent(R.id.widget_vibe_root, openToday)
                appWidgetManager.updateAppWidget(id, rv)
            }
            runCatching { cardBmp.recycle() }
        }
    }
}
