package com.lockin.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.lockin.app.R
import com.lockin.app.domain.WidgetDataAggregator
import com.lockin.app.domain.WidgetMascotMood
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget 2 (4x2): Interactive Flash Quiz & Spaced-Review Card right on the Home Screen!
 * Pulls the highest-priority UNLOCKED topic from BKT/FSRS and lets the user:
 * - Toggle non-leaking Hint 1 right on the widget ("Hint")
 * - Roll a fresh question right on the widget ("Soal Lain")
 * - Deep-link directly into Focus -> Soal with that exact topic ("Jawab & Coret")
 */
class FlashQuizWidgetProvider : AppWidgetProvider() {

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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        if (action == ACTION_TOGGLE_HINT || action == ACTION_NEXT_QUESTION) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    if (action == ACTION_TOGGLE_HINT) {
                        ScholarinWidgetPrefs.toggleQuizHintVisible(context, appWidgetId)
                    } else {
                        ScholarinWidgetPrefs.incrementQuizSeedOffset(context, appWidgetId)
                    }
                    val mgr = AppWidgetManager.getInstance(context)
                    updateWidgetsSuspend(context.applicationContext, mgr, intArrayOf(appWidgetId))
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { ScholarinWidgetPrefs.clearWidget(context, it) }
    }

    companion object {
        const val ACTION_TOGGLE_HINT = "com.lockin.app.widget.ACTION_QUIZ_TOGGLE_HINT"
        const val ACTION_NEXT_QUESTION = "com.lockin.app.widget.ACTION_QUIZ_NEXT"

        suspend fun updateWidgetsSuspend(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val deps = ScholarinWidgetUpdater.resolveDeps() ?: return
            runCatching { deps.initializer.ensureSeeded() }

            val now = System.currentTimeMillis()
            val settings = runCatching { deps.prefs.getCurrentSettings() }.getOrDefault(com.lockin.app.data.preferences.LockInSettings())
            val nodes = runCatching { deps.db.masteryDao().getAllOnce() }.getOrDefault(emptyList())
            val attempts = runCatching { deps.db.practiceAttemptDao().getAllOnce() }.getOrDefault(emptyList())
            val oral = runCatching { deps.db.oralRecordingDao().getAllOnce() }.getOrDefault(emptyList())
            val mocks = runCatching { deps.db.mockExamDao().getAllOnce() }.getOrDefault(emptyList())

            for (id in appWidgetIds) {
                val seedOffset = ScholarinWidgetPrefs.getQuizSeedOffset(context, id)
                val showHint = ScholarinWidgetPrefs.isQuizHintVisible(context, id)

                val data = WidgetDataAggregator.buildFlashQuizCard(
                    nowEpoch = now,
                    masteryNodes = nodes,
                    attempts = attempts,
                    oralRecordings = oral,
                    settings = settings,
                    seedOffset = seedOffset,
                    mockExamSessions = mocks
                )

                val mood = if (data.isSpacedReview) WidgetMascotMood.WARMING_UP else WidgetMascotMood.LOCKED_IN
                val mascotBmp = WidgetStickerRenderer.renderMascotSticker(context, mood, sizePx = 108, tiltDeg = 6.5f)

                val rv = RemoteViews(context.packageName, R.layout.widget_flash_quiz)
                rv.setImageViewBitmap(R.id.img_quiz_mascot, mascotBmp)
                rv.setTextViewText(R.id.txt_quiz_badge, data.badgeText)
                rv.setTextViewText(R.id.txt_quiz_level, "Lv ${data.problem.level}")
                rv.setTextViewText(R.id.txt_quiz_topic, data.problem.topicLabel)
                rv.setTextViewText(R.id.txt_quiz_exam_tag, data.problem.examTag.substringBefore(" · "))
                rv.setTextViewText(R.id.txt_quiz_question, data.problem.question)

                if (showHint) {
                    rv.setViewVisibility(R.id.txt_quiz_question, View.GONE)
                    rv.setViewVisibility(R.id.txt_quiz_hint_box, View.VISIBLE)
                    rv.setTextViewText(R.id.txt_quiz_hint_box, "Hint 1: ${data.hint1}")
                    rv.setTextViewText(R.id.btn_quiz_hint, "Soal")
                } else {
                    rv.setViewVisibility(R.id.txt_quiz_question, View.VISIBLE)
                    rv.setViewVisibility(R.id.txt_quiz_hint_box, View.GONE)
                    rv.setTextViewText(R.id.btn_quiz_hint, "Hint")
                }

                // Interactive buttons (unique data URI prevents PendingIntent collisions across widget instances)
                val hintIntent = Intent(context, FlashQuizWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_HINT
                    setData(Uri.parse("scholarin://quiz-hint/$id"))
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                rv.setOnClickPendingIntent(
                    R.id.btn_quiz_hint,
                    PendingIntent.getBroadcast(
                        context,
                        72000 + id * 4,
                        hintIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                val nextIntent = Intent(context, FlashQuizWidgetProvider::class.java).apply {
                    action = ACTION_NEXT_QUESTION
                    setData(Uri.parse("scholarin://quiz-next/$id"))
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                rv.setOnClickPendingIntent(
                    R.id.btn_quiz_next,
                    PendingIntent.getBroadcast(
                        context,
                        72001 + id * 4,
                        nextIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                val solvePending = ScholarinWidgetUpdater.buildDeepLinkPendingIntent(
                    context = context,
                    requestCode = 72002 + id * 4,
                    tab = 1,
                    focusSubTab = 2,
                    nodeId = data.problem.nodeId,
                    problemSeed = data.problemSeed,
                    problemLevel = data.problem.level,
                    openCanvas = true
                )
                val questionPending = ScholarinWidgetUpdater.buildDeepLinkPendingIntent(
                    context = context,
                    requestCode = 72003 + id * 4,
                    tab = 1,
                    focusSubTab = 2,
                    nodeId = data.problem.nodeId,
                    problemSeed = data.problemSeed,
                    problemLevel = data.problem.level,
                    openCanvas = false
                )
                rv.setOnClickPendingIntent(R.id.btn_quiz_solve, solvePending)
                rv.setOnClickPendingIntent(R.id.txt_quiz_question, questionPending)

                appWidgetManager.updateAppWidget(id, rv)
                runCatching { mascotBmp.recycle() }
            }
        }
    }
}
