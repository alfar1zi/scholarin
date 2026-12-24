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
 * Widget 1 (4x2): GitHub-style 12-week Study Activity Contribution Graph
 * with Warm Sage intensity tiles, streak badge, Gen-Z vibe pill, and die-cut mascot sticker.
 */
class ActivityHeatmapWidgetProvider : AppWidgetProvider() {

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
            val sessions = runCatching { deps.db.focusSessionDao().getSinceOnce(0L) }.getOrDefault(emptyList())
            val attempts = runCatching { deps.db.practiceAttemptDao().getAllOnce() }.getOrDefault(emptyList())
            val oral = runCatching { deps.db.oralRecordingDao().getAllOnce() }.getOrDefault(emptyList())
            val settings = runCatching { deps.prefs.getCurrentSettings() }.getOrNull()
            val todayIso = java.time.Instant.ofEpochMilli(now).atZone(com.lockin.app.domain.WibTimeConverter.WIB_ZONE).toLocalDate().toString()
            val extToday = if (settings?.externalStudyDateKey == todayIso) settings.externalStudyTotalMinutes.coerceAtLeast(0) else 0

            val data = WidgetDataAggregator.buildActivityHeatmap(
                nowEpoch = now,
                sessions = sessions,
                attempts = attempts,
                oralRecordings = oral,
                weekColumns = 18,
                externalStudyMinutesToday = extToday
            )

            val mascotBmp = WidgetStickerRenderer.renderMascotSticker(context, data.mood, sizePx = 112, tiltDeg = -6f)
            val heatmapBmp = WidgetStickerRenderer.renderActivityHeatmap(context, data)

            for (id in appWidgetIds) {
                val rv = RemoteViews(context.packageName, R.layout.widget_activity_heatmap)
                rv.setImageViewBitmap(R.id.img_activity_mascot, mascotBmp)
                rv.setImageViewBitmap(R.id.img_activity_heatmap, heatmapBmp)
                rv.setTextViewText(R.id.txt_activity_title, "Study Activity")
                rv.setTextViewText(R.id.txt_activity_sub, "${data.totalContributions} aktivitas · 18 minggu")
                rv.setTextViewText(R.id.txt_activity_vibe, data.vibeTag)
                rv.setTextViewText(R.id.txt_activity_streak, "${data.streakDays}d")

                val openRecap = ScholarinWidgetUpdater.buildDeepLinkPendingIntent(
                    context = context,
                    requestCode = 71000 + id,
                    tab = 4
                )
                rv.setOnClickPendingIntent(R.id.widget_activity_root, openRecap)
                appWidgetManager.updateAppWidget(id, rv)
            }
            runCatching { mascotBmp.recycle() }
            runCatching { heatmapBmp.recycle() }
        }
    }
}
