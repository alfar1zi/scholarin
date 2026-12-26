package com.lockin.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.lockin.app.R
import com.lockin.app.domain.ActivityWidgetData
import com.lockin.app.domain.DailyVibeWidgetData
import com.lockin.app.domain.ScholarshipWidgetRow
import com.lockin.app.domain.WidgetMascotMood
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * High-craft Gen-Z Playful Sticker & Data Visualization Renderer for Scholarin Home Widgets.
 * Combines Warm Sage & Linen stationery aesthetics with tilted die-cut white-bordered mascot stickers,
 * translucent pastel washi tape strips, 4-point sparkles, GitHub-style contribution heatmaps,
 * and rounded progress gauges, all sized safely under Android's RemoteViews Binder IPC limit.
 */
object WidgetStickerRenderer {

    // Core Warm Sage & Linen + Gen-Z Pastel Sticker Palette
    private val COL_PAPER = Color.parseColor("#FAFBF8")
    private val COL_PAPER_ALT = Color.parseColor("#F4F5F0")
    private val COL_DOT = Color.parseColor("#DDE2D6")
    private val COL_BORDER = Color.parseColor("#DCE0D5")
    private val COL_INK = Color.parseColor("#232B24")
    private val COL_MUTED = Color.parseColor("#556157")
    private val COL_SUBTLE = Color.parseColor("#849086")
    private val COL_SAGE = Color.parseColor("#4A6B5D")
    private val COL_SAGE_DARK = Color.parseColor("#2F5545")
    private val COL_SAGE_SOFT = Color.parseColor("#E1EAE5")

    // Gen-Z Pastel Sticker Accents
    private val COL_BUTTER = Color.parseColor("#F7E3A1")
    private val COL_BUTTER_INK = Color.parseColor("#4D3B08")
    private val COL_PEACH = Color.parseColor("#F5C7B8")
    private val COL_PEACH_INK = Color.parseColor("#6B2D1F")
    private val COL_SKY = Color.parseColor("#C7DFEC")
    private val COL_SKY_INK = Color.parseColor("#1D4459")
    private val COL_LAVENDER = Color.parseColor("#DFD7F2")
    private val COL_LAVENDER_INK = Color.parseColor("#3D2D66")
    private val COL_MINT = Color.parseColor("#D4EAE0")
    private val COL_MINT_INK = Color.parseColor("#214536")

    // GitHub-style 5-level Warm Sage contribution ramp
    private val HEATMAP_RAMP = intArrayOf(
        Color.parseColor("#E8ECE4"), // 0: empty
        Color.parseColor("#C7DEC9"), // 1: light
        Color.parseColor("#8EB9A1"), // 2: medium
        Color.parseColor("#578B74"), // 3: high
        Color.parseColor("#2F5545")  // 4: intense
    )

    private fun loadTypeface(context: Context, bold: Boolean = false, semi: Boolean = false): Typeface {
        val res = when {
            bold -> R.font.inter_bold
            semi -> R.font.inter_semibold
            else -> R.font.inter_medium
        }
        return runCatching { ResourcesCompat.getFont(context, res) }.getOrNull()
            ?: if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun decodeMascot(context: Context, targetSize: Int): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val raw = BitmapFactory.decodeResource(context.resources, R.drawable.logo_lockin, opts) ?: return null
        Bitmap.createScaledBitmap(raw, targetSize, targetSize, true).also {
            if (it !== raw) raw.recycle()
        }
    }.getOrNull()

    /**
     * Die-cut white-bordered Scholarin mascot sticker with playful tilt, soft drop shadow,
     * dynamic mood mini-sticker (crown / fire / sparkle / zZz), and 4-point Gen-Z sparkles.
     * Output: 128x128 ARGB_8888 (~65 KB).
     */
    fun renderMascotSticker(
        context: Context,
        mood: WidgetMascotMood,
        sizePx: Int = 128,
        tiltDeg: Float = -6.5f
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawMascotDieCut(context, c, sizePx / 2f, sizePx / 2f, sizePx * 0.72f, mood, tiltDeg)
        return bmp
    }

    /**
     * GitHub-style Contribution Activity Heatmap graphic with crisp square cells,
     * dynamic width-filling layout (>90% width utilization), month labels, Today ring, and washi tape.
     */
    fun renderActivityHeatmap(
        context: Context,
        data: ActivityWidgetData
    ): Bitmap {
        val weekCount = data.weeks.size.coerceAtLeast(1)
        val cellSize = 22f
        val gap = 5.5f
        val pitch = cellSize + gap
        val leftPad = 38f
        val rightPad = 18f
        val topPad = 34f
        val bottomPad = 34f

        val gridW = weekCount * cellSize + (weekCount - 1) * gap
        val gridH = 7 * cellSize + 6 * gap
        val w = (leftPad + gridW + rightPad).toInt().coerceAtLeast(360)
        val h = (topPad + gridH + bottomPad).toInt().coerceAtLeast(210)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val tfSemi = loadTypeface(context, semi = true)
        val tfMed = loadTypeface(context, semi = false)

        // Subtle rounded inner linen plate
        val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COL_PAPER_ALT }
        val plateRect = RectF(3f, 3f, w - 3f, h - 3f)
        c.drawRoundRect(plateRect, 20f, 20f, platePaint)

        // Subtle dot-grid texture
        drawDotGrid(c, 14f, 14f, w - 14f, h - 14f, 22f, Color.parseColor("#E3E7DD"))

        // Playful tilted pastel washi tape strip in top-right corner
        drawWashiTape(c, w - 58f, 16f, 88f, 18f, 14f, COL_BUTTER)

        val startX = leftPad
        val startY = topPad

        // Month labels across top
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_MUTED
            textSize = 18f
            typeface = tfSemi
        }
        data.monthLabels.forEach { (colIdx, monthStr) ->
            val x = startX + colIdx * pitch
            if (x < w - 58f) {
                c.drawText(monthStr, x, topPad - 10f, labelPaint)
            }
        }

        // Day-of-week labels on left (Sen, Rab, Jum)
        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_SUBTLE
            textSize = 16f
            typeface = tfMed
        }
        listOf(0 to "S", 2 to "R", 4 to "J").forEach { (rowIdx, ch) ->
            val y = startY + rowIdx * pitch + cellSize * 0.78f
            c.drawText(ch, startX - 24f, y, dayPaint)
        }

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val todayRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.8f
            color = Color.parseColor("#C77B5B")
        }

        data.weeks.forEachIndexed { colIdx, week ->
            week.forEachIndexed { rowIdx, cell ->
                if (cell.isFuture) return@forEachIndexed
                val cx = startX + colIdx * pitch
                val cy = startY + rowIdx * pitch
                val rect = RectF(cx, cy, cx + cellSize, cy + cellSize)
                cellPaint.color = HEATMAP_RAMP[cell.level.coerceIn(0, 4)]
                c.drawRoundRect(rect, 5.5f, 5.5f, cellPaint)
                if (cell.isToday) {
                    c.drawRoundRect(
                        RectF(cx - 1.8f, cy - 1.8f, cx + cellSize + 1.8f, cy + cellSize + 1.8f),
                        6.5f, 6.5f, todayRingPaint
                    )
                }
            }
        }

        // Bottom legend
        val legendY = h - 11f
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_SUBTLE
            textSize = 16f
            typeface = tfMed
        }
        c.drawText("${data.activeDaysCount} hari aktif · ${data.totalMinutes30d / 60}j ${data.totalMinutes30d % 60}m (30h)", startX, legendY, legendPaint)

        val legBox = 14f
        val legGap = 4.5f
        var lx = w - rightPad - 48f - (5 * legBox + 4 * legGap)
        c.drawText("Min", lx - 36f, legendY, legendPaint)
        for (i in 0..4) {
            cellPaint.color = HEATMAP_RAMP[i]
            c.drawRoundRect(RectF(lx, legendY - 12f, lx + legBox, legendY + 2f), 3.5f, 3.5f, cellPaint)
            lx += legBox + legGap
        }
        c.drawText("Max", lx + 4f, legendY, legendPaint)

        // Cute 4-point Gen-Z sparkles in top-right area
        drawSparkle(c, w - 24f, 32f, 8f, COL_SAGE)
        drawSparkle(c, w - 40f, 20f, 5f, Color.parseColor("#D49B4B"))

        return bmp
    }

    /**
     * Scholarship Countdown Ring + Die-Cut H-XX Sticker + Sparkles for the Scholarship Widget.
     * Output: 210x210 ARGB_8888 (~176 KB).
     */
    fun renderScholarshipGauge(
        context: Context,
        primary: ScholarshipWidgetRow?
    ): Bitmap {
        val size = 210
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val tfBold = loadTypeface(context, bold = true)
        val tfSemi = loadTypeface(context, semi = true)

        val cx = size / 2f
        val cy = size / 2f - 8f
        val radius = 70f

        // Soft sage circular backdrop glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_SAGE_SOFT
        }
        c.drawCircle(cx, cy, radius + 12f, glowPaint)

        // Inner linen disc
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COL_PAPER }
        c.drawCircle(cx, cy, radius - 9f, discPaint)

        // Track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#DFE5DC")
        }
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        c.drawArc(oval, 0f, 360f, false, trackPaint)

        // Progress arc
        val pct = (primary?.completionPercent ?: 0).coerceIn(0, 100)
        val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                cx - radius, cy - radius, cx + radius, cy + radius,
                Color.parseColor("#67917D"), COL_SAGE_DARK, Shader.TileMode.CLAMP
            )
        }
        val sweep = (pct / 100f * 360f).coerceAtLeast(if (pct > 0) 14f else 0f)
        if (sweep > 0f) {
            c.drawArc(oval, -90f, sweep, false, progPaint)
        }

        // Percentage text in center
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_INK
            textSize = 38f
            typeface = tfBold
            textAlign = Paint.Align.CENTER
        }
        c.drawText("$pct%", cx, cy + 8f, pctPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_MUTED
            textSize = 15f
            typeface = tfSemi
            textAlign = Paint.Align.CENTER
        }
        c.drawText("terisi", cx, cy + 28f, subPaint)

        // Playful tilted die-cut H-XX countdown sticker at bottom!
        val hLabel = if (primary != null) "H-${primary.daysRemaining}" else "SIAP!"
        val isUrgent = primary != null && primary.daysRemaining <= 30
        drawTiltedStickerPill(
            canvas = c,
            centerX = cx,
            centerY = size - 28f,
            text = hLabel,
            bgColor = if (isUrgent) COL_PEACH else COL_BUTTER,
            textColor = if (isUrgent) COL_PEACH_INK else COL_BUTTER_INK,
            tiltDeg = -4.5f,
            tf = tfBold,
            textSize = 20f
        )

        // Corner sparkles + tiny mascot mini-sticker at top-right
        drawSparkle(c, 26f, 36f, 9f, Color.parseColor("#D9A84E"))
        drawSparkle(c, size - 24f, 44f, 7f, COL_SAGE)
        drawSparkle(c, 34f, size - 48f, 5.5f, Color.parseColor("#7CA7BC"))

        return bmp
    }

    /**
     * Full 2x2 Gen-Z Playful Daily Lock-In Vibe Card with mascot die-cut sticker,
     * pastel washi tape strips, BKT readiness ring, streak flame pill, today's minutes, and sparkles.
     * Output: 360x360 ARGB_8888 (~518 KB).
     */
    fun renderDailyVibeCard(
        context: Context,
        data: DailyVibeWidgetData
    ): Bitmap {
        val size = 360
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val tfBold = loadTypeface(context, bold = true)
        val tfSemi = loadTypeface(context, semi = true)
        val tfMed = loadTypeface(context, semi = false)

        // 1. Warm Linen Rounded Card + subtle glass highlight
        val bgRect = RectF(4f, 4f, size - 4f, size - 4f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                COL_PAPER, Color.parseColor("#EFF3EB"), Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(bgRect, 44f, 44f, bgPaint)

        // Dot-grid notebook background
        drawDotGrid(c, 24f, 24f, size - 24f, size - 24f, 26f, COL_DOT)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = COL_BORDER
        }
        c.drawRoundRect(bgRect, 44f, 44f, borderPaint)

        // 2. Playful Pastel Washi Tape Strips across corners
        drawWashiTape(c, 58f, 24f, 108f, 24f, -15f, COL_MINT)
        drawWashiTape(c, size - 54f, size - 26f, 96f, 22f, -12f, COL_LAVENDER)

        // 3. Top-right Streak Flame Sticker Pill
        drawTiltedStickerPill(
            canvas = c,
            centerX = size - 78f,
            centerY = 50f,
            text = "${data.streakDays}d streak",
            bgColor = COL_BUTTER,
            textColor = COL_BUTTER_INK,
            tiltDeg = 4.5f,
            tf = tfBold,
            textSize = 19f
        )

        // 4. Center-Left Die-Cut Scholarin Mascot Sticker (mood-reactive!)
        drawMascotDieCut(context, c, 94f, 146f, 126f, data.mood, -7.5f)

        // 5. Center-Right BKT Readiness Mini Ring
        val rx = 252f
        val ry = 148f
        val rr = 52f
        val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#DDE4DA")
        }
        c.drawCircle(rx, ry, rr, trackP)

        val progP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
            color = COL_SAGE
        }
        val sweep = (data.readinessPercent.coerceIn(0, 100) / 100f) * 360f
        if (sweep > 0f) {
            c.drawArc(RectF(rx - rr, ry - rr, rx + rr, ry + rr), -90f, sweep.coerceAtLeast(14f), false, progP)
        }
        val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_INK
            textSize = 34f
            typeface = tfBold
            textAlign = Paint.Align.CENTER
        }
        c.drawText("${data.readinessPercent}%", rx, ry + 8f, pctP)
        val bktLbl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_MUTED
            textSize = 16f
            typeface = tfSemi
            textAlign = Paint.Align.CENTER
        }
        c.drawText("BKT", rx, ry + 28f, bktLbl)

        // 6. Playful Mood Sticker Speech Pill
        val (moodBg, moodFg) = when (data.mood) {
            WidgetMascotMood.CROWN_SLAY -> COL_MINT to COL_MINT_INK
            WidgetMascotMood.LOCKED_IN -> COL_BUTTER to COL_BUTTER_INK
            WidgetMascotMood.WARMING_UP -> COL_SKY to COL_SKY_INK
            WidgetMascotMood.SLEEPY_START -> COL_LAVENDER to COL_LAVENDER_INK
        }
        drawTiltedStickerPill(
            canvas = c,
            centerX = 124f,
            centerY = 234f,
            text = data.moodLine,
            bgColor = moodBg,
            textColor = moodFg,
            tiltDeg = -2.5f,
            tf = tfBold,
            textSize = 20f
        )

        // 7. Bottom Info Strip (Today's Minutes + Next WIB Window)
        val stripRect = RectF(22f, 266f, size - 22f, size - 20f)
        val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFFFFFF") }
        c.drawRoundRect(stripRect, 22f, 22f, stripPaint)
        val stripBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = COL_BORDER
        }
        c.drawRoundRect(stripRect, 22f, 22f, stripBorder)

        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_INK
            textSize = 23f
            typeface = tfBold
        }
        val truncTitle = if (data.focusHeadline.length > 17) data.focusHeadline.take(16) + "…" else data.focusHeadline
        c.drawText(truncTitle, 38f, 300f, titleP)

        val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COL_MUTED
            textSize = 18f
            typeface = tfMed
        }
        val todoBadge = when {
            data.todayTotalBlocks > 0 && data.todayDoneBlocks >= data.todayTotalBlocks -> "✓ ${data.todayDoneBlocks}/${data.todayTotalBlocks} BERES!"
            data.liveBlockTitle.isNotBlank() -> "LIVE · ${data.todayDoneBlocks}/${data.todayTotalBlocks}"
            data.todayTotalBlocks > 0 -> "Todo ${data.todayDoneBlocks}/${data.todayTotalBlocks}"
            else -> "${data.todayMinutes}m hari ini"
        }
        c.drawText("$todoBadge · ${data.nextWindowLabel}", 38f, 326f, metaP)

        // 8. Gen-Z Sparkles around mascot & ring
        drawSparkle(c, 38f, 84f, 10f, Color.parseColor("#E3B24C"))
        drawSparkle(c, 166f, 84f, 8f, COL_SAGE)
        drawSparkle(c, 318f, 212f, 9f, Color.parseColor("#DE917C"))
        drawSparkle(c, 180f, 206f, 5.5f, Color.parseColor("#7CA7BC"))

        return bmp
    }

    private fun drawMascotDieCut(
        context: Context,
        canvas: Canvas,
        cx: Float,
        cy: Float,
        diameter: Float,
        mood: WidgetMascotMood,
        tiltDeg: Float
    ) {
        canvas.save()
        canvas.rotate(tiltDeg, cx, cy)

        val half = diameter / 2f
        val corner = diameter * 0.27f

        // Soft sticker shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 35, 43, 36)
        }
        canvas.drawRoundRect(
            RectF(cx - half - 5f, cy - half - 2f, cx + half + 7f, cy + half + 10f),
            corner + 6f, corner + 6f, shadowPaint
        )

        // Thick crisp white die-cut sticker outline!
        val dieCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(
            RectF(cx - half - 6f, cy - half - 6f, cx + half + 6f, cy + half + 6f),
            corner + 5f, corner + 5f, dieCutPaint
        )

        // Draw Scholarin mascot inside clipped rounded squircle
        val mascot = decodeMascot(context, diameter.toInt().coerceAtLeast(48))
        val clipPath = Path().apply {
            addRoundRect(RectF(cx - half, cy - half, cx + half, cy + half), corner, corner, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        if (mascot != null) {
            canvas.drawBitmap(
                mascot,
                Rect(0, 0, mascot.width, mascot.height),
                RectF(cx - half, cy - half, cx + half, cy + half),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            mascot.recycle()
        } else {
            val fallback = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COL_SAGE }
            canvas.drawRect(cx - half, cy - half, cx + half, cy + half, fallback)
        }
        canvas.restore()

        // Cute mini mood sticker at top-right corner of mascot!
        val bx = cx + half * 0.72f
        val by = cy - half * 0.72f
        val badgeR = diameter * 0.21f
        canvas.drawCircle(bx, by, badgeR + 3.5f, dieCutPaint)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (mood) {
                WidgetMascotMood.CROWN_SLAY -> COL_BUTTER
                WidgetMascotMood.LOCKED_IN -> COL_PEACH
                WidgetMascotMood.WARMING_UP -> COL_SKY
                WidgetMascotMood.SLEEPY_START -> COL_LAVENDER
            }
        }
        canvas.drawCircle(bx, by, badgeR, badgeBg)

        when (mood) {
            WidgetMascotMood.CROWN_SLAY -> {
                // Tiny golden crown vector
                val crown = Path().apply {
                    moveTo(bx - badgeR * 0.55f, by + badgeR * 0.35f)
                    lineTo(bx - badgeR * 0.65f, by - badgeR * 0.25f)
                    lineTo(bx - badgeR * 0.2f, by + badgeR * 0.05f)
                    lineTo(bx, by - badgeR * 0.45f)
                    lineTo(bx + badgeR * 0.2f, by + badgeR * 0.05f)
                    lineTo(bx + badgeR * 0.65f, by - badgeR * 0.25f)
                    lineTo(bx + badgeR * 0.55f, by + badgeR * 0.35f)
                    close()
                }
                canvas.drawPath(crown, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COL_BUTTER_INK })
            }
            WidgetMascotMood.LOCKED_IN -> {
                // Stylized bold 4-point star
                drawSparkle(canvas, bx, by, badgeR * 0.68f, COL_PEACH_INK)
            }
            WidgetMascotMood.WARMING_UP -> {
                // Tiny checkmark / bolt
                val bolt = Path().apply {
                    moveTo(bx + badgeR * 0.1f, by - badgeR * 0.55f)
                    lineTo(bx - badgeR * 0.42f, by + badgeR * 0.05f)
                    lineTo(bx + badgeR * 0.02f, by + badgeR * 0.05f)
                    lineTo(bx - badgeR * 0.12f, by + badgeR * 0.55f)
                    lineTo(bx + badgeR * 0.42f, by - badgeR * 0.08f)
                    lineTo(bx - badgeR * 0.02f, by - badgeR * 0.08f)
                    close()
                }
                canvas.drawPath(bolt, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COL_SKY_INK })
            }
            WidgetMascotMood.SLEEPY_START -> {
                // Cute "zZ" text
                val zp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COL_LAVENDER_INK
                    textSize = badgeR * 0.95f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("zZ", bx, by + badgeR * 0.33f, zp)
            }
        }

        canvas.restore()
    }

    private fun drawTiltedStickerPill(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        text: String,
        bgColor: Int,
        textColor: Int,
        tiltDeg: Float,
        tf: Typeface,
        textSize: Float
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val tw = textPaint.measureText(text)
        val padH = 18f
        val pillW = tw + padH * 2f
        val pillH = textSize * 1.75f

        canvas.save()
        canvas.rotate(tiltDeg, centerX, centerY)

        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(26, 35, 43, 36) }
        val rShadow = RectF(
            centerX - pillW / 2f - 2f,
            centerY - pillH / 2f,
            centerX + pillW / 2f + 4f,
            centerY + pillH / 2f + 6f
        )
        canvas.drawRoundRect(rShadow, pillH / 2f + 3f, pillH / 2f + 3f, shadow)

        // Crisp white die-cut sticker border
        val whiteBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val rOuter = RectF(
            centerX - pillW / 2f - 4f,
            centerY - pillH / 2f - 4f,
            centerX + pillW / 2f + 4f,
            centerY + pillH / 2f + 4f
        )
        canvas.drawRoundRect(rOuter, pillH / 2f + 4f, pillH / 2f + 4f, whiteBorder)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val rInner = RectF(
            centerX - pillW / 2f,
            centerY - pillH / 2f,
            centerX + pillW / 2f,
            centerY + pillH / 2f
        )
        canvas.drawRoundRect(rInner, pillH / 2f, pillH / 2f, fill)

        val fm = textPaint.fontMetrics
        val baselineY = centerY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, centerX, baselineY, textPaint)
        canvas.restore()
    }

    private fun drawWashiTape(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
        angleDeg: Float,
        color: Int
    ) {
        canvas.save()
        canvas.rotate(angleDeg, cx, cy)
        val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(175, Color.red(color), Color.green(color), Color.blue(color))
        }
        val rect = RectF(cx - width / 2f, cy - height / 2f, cx + width / 2f, cy + height / 2f)
        canvas.drawRoundRect(rect, 4f, 4f, tapePaint)
        // Subtle dashed stitch line along the washi tape
        val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            this.color = Color.argb(75, 35, 43, 36)
            pathEffect = DashPathEffect(floatArrayOf(6f, 5f), 0f)
        }
        canvas.drawLine(rect.left + 8f, cy, rect.right - 8f, cy, dash)
        canvas.restore()
    }

    private fun drawDotGrid(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        step: Float,
        color: Int
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        var y = top
        while (y <= bottom) {
            var x = left
            while (x <= right) {
                canvas.drawCircle(x, y, 1.8f, p)
                x += step
            }
            y += step
        }
    }

    /** Draws a crisp Y2K / Gen-Z 4-point sparkle star. */
    private fun drawSparkle(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }
}
