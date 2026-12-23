package com.lockin.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.lockin.app.R
import com.lockin.app.domain.AdaptiveLearningEngine
import com.lockin.app.domain.WidgetDataAggregator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget 3 (4x2): Scholarship Completion Percentage & Deadline Countdown Widget
 * with exact Indonesian deadline dates, H-XX die-cut sticker gauge, progress bar, and upcoming rows.
 */
class ScholarshipCountdownWidgetProvider : AppWidgetProvider() {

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
            val scholarships = runCatching { deps.db.scholarshipDao().getAllOnce() }.getOrDefault(emptyList())
            val docs = runCatching { deps.db.documentDao().getAllOnce() }.getOrDefault(emptyList())
            val achievements = runCatching { deps.db.achievementDao().getAllOnce() }.getOrDefault(emptyList())
            val nodes = runCatching { deps.db.masteryDao().getAllOnce() }.getOrDefault(emptyList())
            val attempts = runCatching { deps.db.practiceAttemptDao().getAllOnce() }.getOrDefault(emptyList())
            val oral = runCatching { deps.db.oralRecordingDao().getAllOnce() }.getOrDefault(emptyList())
            val mocks = runCatching { deps.db.mockExamDao().getAllOnce() }.getOrDefault(emptyList())

            val plan = AdaptiveLearningEngine.computePlan(
                nowEpoch = now,
                masteryNodes = nodes,
                practiceAttempts = attempts,
                oralRecordings = oral,
                mextEnabled = settings.mextTrackEnabled,
                mockExamSessions = mocks
            )
            val data = WidgetDataAggregator.buildScholarshipCountdown(
                nowEpoch = now,
                scholarships = scholarships,
                documents = docs,
                achievements = achievements,
                masteryNodes = nodes,
                settings = settings,
                adaptiveReadinessPercent = plan.overallReadinessPercent,
                json = deps.json
            )

            val gaugeBmp = WidgetStickerRenderer.renderScholarshipGauge(context, data.primary)

            for (id in appWidgetIds) {
                val rv = RemoteViews(context.packageName, R.layout.widget_scholarship_countdown)
                rv.setImageViewBitmap(R.id.img_sch_gauge, gaugeBmp)
                rv.setTextViewText(R.id.txt_sch_stamp, data.vibeStamp)
                rv.setTextViewText(R.id.txt_sch_docs_badge, "${data.overallDocsReady}/${data.overallDocsTotal} berkas")

                val p = data.primary
                if (p != null) {
                    rv.setTextViewText(R.id.txt_sch_primary_name, p.shortName)
                    rv.setTextViewText(R.id.txt_sch_primary_date, "Tenggat: ${p.deadlineDateLabel} (${p.stagesLabel})")
                    rv.setProgressBar(R.id.prog_sch_primary, 100, p.completionPercent, false)
                } else {
                    rv.setTextViewText(R.id.txt_sch_primary_name, "Target Beasiswa S1")
                    rv.setTextViewText(R.id.txt_sch_primary_date, "Buka aplikasi untuk cek jadwal")
                    rv.setProgressBar(R.id.prog_sch_primary, 100, 0, false)
                }

                val next1 = data.upcoming.getOrNull(0)
                if (next1 != null) {
                    rv.setViewVisibility(R.id.row_sch_next_1, View.VISIBLE)
                    rv.setTextViewText(R.id.txt_sch_next_1_name, "${next1.shortName} · ${next1.deadlineDateLabel}")
                    rv.setTextViewText(R.id.txt_sch_next_1_pct, "${next1.completionPercent}%")
                } else {
                    rv.setViewVisibility(R.id.row_sch_next_1, View.GONE)
                }

                val next2 = data.upcoming.getOrNull(1)
                if (next2 != null) {
                    rv.setViewVisibility(R.id.row_sch_next_2, View.VISIBLE)
                    rv.setTextViewText(R.id.txt_sch_next_2_name, "${next2.shortName} · ${next2.deadlineDateLabel}")
                    rv.setTextViewText(R.id.txt_sch_next_2_pct, "${next2.completionPercent}%")
                } else {
                    rv.setViewVisibility(R.id.row_sch_next_2, View.GONE)
                }

                val openSch = ScholarinWidgetUpdater.buildDeepLinkPendingIntent(
                    context = context,
                    requestCode = 73000 + id,
                    tab = 3
                )
                rv.setOnClickPendingIntent(R.id.widget_sch_root, openSch)
                appWidgetManager.updateAppWidget(id, rv)
            }
            runCatching { gaugeBmp.recycle() }
        }
    }
}
