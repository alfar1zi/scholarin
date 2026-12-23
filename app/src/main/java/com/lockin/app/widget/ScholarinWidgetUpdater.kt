package com.lockin.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.lockin.app.MainActivity
import com.lockin.app.data.local.AppDatabase
import com.lockin.app.data.local.DatabaseInitializer
import com.lockin.app.data.preferences.LockInPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.core.context.GlobalContext

object WidgetIntentExtras {
    const val EXTRA_TAB = "scholarin_widget_tab"               // 0=Today, 1=Focus, 2=Mastery, 3=Beasiswa, 4=Recap
    const val EXTRA_FOCUS_SUBTAB = "scholarin_widget_subtab"   // 0=Timer, 1=Speaking, 2=Soal, 3=Writing
    const val EXTRA_NODE_ID = "scholarin_widget_node_id"
    const val EXTRA_PROBLEM_SEED = "scholarin_widget_problem_seed"
    const val EXTRA_PROBLEM_LEVEL = "scholarin_widget_problem_level"
    const val EXTRA_OPEN_CANVAS = "scholarin_widget_open_canvas"
    const val EXTRA_OPEN_POCKET_SPRINT = "scholarin_open_pocket_sprint"
    const val EXTRA_START_QUICK_SPRINT_MIN = "scholarin_start_quick_sprint_min"
}

/**
 * Lightweight per-widget state store for Flash Quiz interactive controls (Hint toggle & Soal Lain seed).
 */
object ScholarinWidgetPrefs {
    private const val PREF_NAME = "scholarin_widget_prefs"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getQuizSeedOffset(context: Context, appWidgetId: Int): Long =
        prefs(context).getLong("quiz_seed_$appWidgetId", 0L)

    fun incrementQuizSeedOffset(context: Context, appWidgetId: Int): Long {
        val next = getQuizSeedOffset(context, appWidgetId) + 1L
        prefs(context).edit()
            .putLong("quiz_seed_$appWidgetId", next)
            .putBoolean("quiz_hint_$appWidgetId", false)
            .apply()
        return next
    }

    fun isQuizHintVisible(context: Context, appWidgetId: Int): Boolean =
        prefs(context).getBoolean("quiz_hint_$appWidgetId", false)

    fun toggleQuizHintVisible(context: Context, appWidgetId: Int): Boolean {
        val next = !isQuizHintVisible(context, appWidgetId)
        prefs(context).edit().putBoolean("quiz_hint_$appWidgetId", next).apply()
        return next
    }

    fun clearWidget(context: Context, appWidgetId: Int) {
        prefs(context).edit()
            .remove("quiz_seed_$appWidgetId")
            .remove("quiz_hint_$appWidgetId")
            .apply()
    }
}

/**
 * Central refresh & 1-tap Home Screen pinning coordinator for all 4 Scholarin widgets.
 */
object ScholarinWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun resolveDeps(): WidgetDependencies? {
        val koin = GlobalContext.getOrNull() ?: return null
        return runCatching {
            WidgetDependencies(
                db = koin.get<AppDatabase>(),
                prefs = koin.get<LockInPreferences>(),
                initializer = koin.get<DatabaseInitializer>(),
                json = koin.get<Json>()
            )
        }.getOrNull()
    }

    fun buildDeepLinkPendingIntent(
        context: Context,
        requestCode: Int,
        tab: Int,
        focusSubTab: Int? = null,
        nodeId: String? = null,
        problemSeed: Long? = null,
        problemLevel: Int? = null,
        openCanvas: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = Uri.parse(
                "scholarin://widget/$requestCode/$tab/${focusSubTab ?: -1}/${nodeId.orEmpty()}/${problemSeed ?: 0L}/${if (openCanvas) 1 else 0}"
            )
            putExtra(WidgetIntentExtras.EXTRA_TAB, tab)
            if (focusSubTab != null) putExtra(WidgetIntentExtras.EXTRA_FOCUS_SUBTAB, focusSubTab)
            if (!nodeId.isNullOrBlank()) putExtra(WidgetIntentExtras.EXTRA_NODE_ID, nodeId)
            if (problemSeed != null) putExtra(WidgetIntentExtras.EXTRA_PROBLEM_SEED, problemSeed)
            if (problemLevel != null) putExtra(WidgetIntentExtras.EXTRA_PROBLEM_LEVEL, problemLevel)
            if (openCanvas) putExtra(WidgetIntentExtras.EXTRA_OPEN_CANVAS, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Refreshes every active instance of all 4 Scholarin widgets asynchronously. */
    fun refreshAll(context: Context) {
        val appCtx = context.applicationContext
        scope.launch {
            runCatching {
                val mgr = AppWidgetManager.getInstance(appCtx)
                refreshProvider(appCtx, mgr, ActivityHeatmapWidgetProvider::class.java) { ids ->
                    ActivityHeatmapWidgetProvider.updateWidgetsSuspend(appCtx, mgr, ids)
                }
                refreshProvider(appCtx, mgr, FlashQuizWidgetProvider::class.java) { ids ->
                    FlashQuizWidgetProvider.updateWidgetsSuspend(appCtx, mgr, ids)
                }
                refreshProvider(appCtx, mgr, ScholarshipCountdownWidgetProvider::class.java) { ids ->
                    ScholarshipCountdownWidgetProvider.updateWidgetsSuspend(appCtx, mgr, ids)
                }
                refreshProvider(appCtx, mgr, DailyVibeWidgetProvider::class.java) { ids ->
                    DailyVibeWidgetProvider.updateWidgetsSuspend(appCtx, mgr, ids)
                }
            }
        }
    }

    private suspend fun refreshProvider(
        context: Context,
        mgr: AppWidgetManager,
        clazz: Class<out AppWidgetProvider>,
        block: suspend (IntArray) -> Unit
    ) {
        val ids = mgr.getAppWidgetIds(ComponentName(context, clazz))
        if (ids.isNotEmpty()) {
            block(ids)
        }
    }

    /**
     * Requests Android's native "Add to Home Screen" dialog for the selected widget (Android 8+).
     * Returns true if the launcher accepted the pin request, false if launcher requires manual placement.
     */
    fun requestPinWidget(context: Context, providerClass: Class<out AppWidgetProvider>): Boolean {
        val mgr = AppWidgetManager.getInstance(context)
        if (!mgr.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, providerClass)
        return runCatching {
            mgr.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}

data class WidgetDependencies(
    val db: AppDatabase,
    val prefs: LockInPreferences,
    val initializer: DatabaseInitializer,
    val json: Json
)
