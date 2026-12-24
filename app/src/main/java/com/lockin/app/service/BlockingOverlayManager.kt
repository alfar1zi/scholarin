package com.lockin.app.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.lockin.app.MainActivity
import com.lockin.app.R
import com.lockin.app.domain.BlockDecisionReason
import com.lockin.app.domain.StrictModeChallengeGenerator
import com.lockin.app.domain.StudyBankSnapshot
import com.lockin.app.widget.WidgetIntentExtras

class BlockingOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null
    private var warningBannerView: View? = null
    private var dismissBannerRunnable: Runnable? = null
    private var cooldownTimer: CountDownTimer? = null
    var currentBlockedPackage: String? = null
        private set
    var currentReason: BlockDecisionReason? = null
        private set

    fun isShowing(): Boolean = overlayView != null

    /**
     * Non-intrusive Warm Sage floating banner for time-blindness nudges
     * (e.g., 60s Study Bank left or 5m continuous scroll reality-check).
     */
    fun showTimeWarningBanner(message: String, isUrgent: Boolean = false) {
        if (!Settings.canDrawOverlays(context)) return
        dismissWarningBanner()
        val density = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()
        val fontSemi = runCatching { ResourcesCompat.getFont(context, R.font.inter_semibold) }.getOrNull() ?: Typeface.DEFAULT_BOLD

        val pill = TextView(context).apply {
            text = message
            setTextColor(Color.parseColor("#FAFBF8"))
            textSize = 13f
            typeface = fontSemi
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(12), dp(18), dp(12))
            elevation = dp(8).toFloat()
            background = GradientDrawable().apply {
                setColor(if (isUrgent) Color.parseColor("#A8544E") else Color.parseColor("#4A6B5D"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#44FFFFFF"))
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(48)
        }
        runCatching {
            windowManager.addView(pill, params)
            warningBannerView = pill
            val r = Runnable { dismissWarningBanner() }
            dismissBannerRunnable = r
            mainHandler.postDelayed(r, 4_500L)
        }
    }

    fun dismissWarningBanner() {
        dismissBannerRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissBannerRunnable = null
        warningBannerView?.let { v -> runCatching { windowManager.removeView(v) } }
        warningBannerView = null
    }

    fun show(
        blockedPackage: String,
        appLabel: String,
        reason: BlockDecisionReason,
        activeGoalTitle: String,
        strictModeEnabled: Boolean,
        bankSnapshot: StudyBankSnapshot? = null,
        emergencyUnlocksRemaining: Int = 1,
        onTemporaryUnlock: (String) -> Unit,
        onMindfulPauseContinue: ((String) -> Unit)? = null
    ) {
        if (!Settings.canDrawOverlays(context)) return
        if (overlayView != null) dismiss()

        val density = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()
        val fontBold = runCatching { ResourcesCompat.getFont(context, R.font.inter_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val fontSemi = runCatching { ResourcesCompat.getFont(context, R.font.inter_semibold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val fontRegular = runCatching { ResourcesCompat.getFont(context, R.font.inter_regular) }.getOrNull() ?: Typeface.DEFAULT

        fun launchScholarin(openPocketSprint: Boolean = false, quickSprintMinutes: Int = 0) {
            dismiss()
            val homeIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(WidgetIntentExtras.EXTRA_TAB, if (quickSprintMinutes > 0) 1 else 0)
                if (openPocketSprint) putExtra(WidgetIntentExtras.EXTRA_OPEN_POCKET_SPRINT, true)
                if (quickSprintMinutes > 0) putExtra(WidgetIntentExtras.EXTRA_START_QUICK_SPRINT_MIN, quickSprintMinutes)
            }
            runCatching { context.startActivity(homeIntent) }
        }

        val handleBackToScholarin = View.OnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                launchScholarin()
                true
            } else false
        }

        val root = ScrollView(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#F7F8F3"), Color.parseColor("#E9EDE4"))
            )
            isFillViewport = true
            isFocusableInTouchMode = true
            setOnKeyListener(handleBackToScholarin)
        }

        val outer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(48), dp(20), dp(36))
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(24))
            elevation = dp(12).toFloat()
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#FFFFFF"), Color.parseColor("#F7F8F4"))
            ).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), Color.parseColor("#DCE0D5"))
            }
        }

        val logoView = ImageView(context).apply {
            setImageResource(R.drawable.logo_lockin)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(60), dp(60)).apply {
                bottomMargin = dp(14)
            }
        }

        val badgeText = when (reason) {
            BlockDecisionReason.FOCUS_ACTIVE -> "SCHOLARIN FOCUS SHIELD AKTIF"
            BlockDecisionReason.SCHEDULE_ACTIVE -> "JADWAL BELAJAR AKTIF (WIB)"
            BlockDecisionReason.QUOTA_EXCEEDED -> "KUOTA HARIAN HABIS"
            BlockDecisionReason.STUDY_BANK_EMPTY -> "DOMPET SOSMED KOSONG (0 MENIT)"
            BlockDecisionReason.STUDY_BANK_CAP_REACHED -> "BATAS HARIAN SOSMED TERCAPAI"
            BlockDecisionReason.MINDFUL_PAUSE -> "JEDA NAPAS ANTI-IMPULSIF"
            BlockDecisionReason.YOUTUBE_SHORTS -> "YOUTUBE SHORTS DIKUNCI"
            BlockDecisionReason.BROWSER_SOCIAL -> "SOSMED BROWSER DIKUNCI"
        }

        val isPauseMode = reason == BlockDecisionReason.MINDFUL_PAUSE
        val isBankEmpty = reason == BlockDecisionReason.STUDY_BANK_EMPTY
        val isCapReached = reason == BlockDecisionReason.STUDY_BANK_CAP_REACHED

        val badge = TextView(context).apply {
            text = badgeText
            setTextColor(if (isCapReached) Color.parseColor("#7D6652") else Color.parseColor("#4A6B5D"))
            textSize = 11.5f
            typeface = fontSemi
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(if (isCapReached) Color.parseColor("#F3EBE3") else Color.parseColor("#E1EAE5"))
                cornerRadius = dp(50).toFloat()
            }
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }

        val headline = TextView(context).apply {
            text = when {
                isPauseMode -> "Tarik napas dulu.\nMau cari apa di $appLabel?"
                isBankEmpty -> "Isi Dompet Sosmed dulu untuk buka $appLabel"
                isCapReached -> "Batas sosmed harianmu sudah tercapai"
                else -> "$appLabel dikunci sementara"
            }
            setTextColor(Color.parseColor("#1F2620"))
            textSize = 21.5f
            typeface = fontBold
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(8))
        }

        val bankLine = bankSnapshot?.let { b ->
            val spentMin = b.spentTodaySeconds / 60
            "Saldo Dompet Sosmed: ${b.formattedBalance} · Terpakai hari ini: ${spentMin}/${b.dailyCapMinutes}m\n" +
                "Aturan: ${b.minutesPerReward}m belajar = +1m sosmed | 1 Soal Kilat = +${b.quizRewardMinutes}m"
        }.orEmpty()

        val sub = TextView(context).apply {
            text = when {
                isPauseMode -> "$bankLine\n\nKalau cuma refleks jempol, tutup saja dan kembali ke target."
                isBankEmpty -> "$bankLine\n\nKerjakan 1 Soal Kilat (60 detik, tanpa kertas) atau sprint 5 menit untuk isi saldo."
                isCapReached -> "$bankLine\n\nJatah sosmed hari ini sudah maksimal agar waktu & tidurmu aman. Kembali besok pagi WIB."
                activeGoalTitle.isNotBlank() ->
                    "Sasaran aktif: $activeGoalTitle.\nWhatsApp, Gemini, ChatGPT, Claude, Chrome belajar & YouTube kuliah tetap bebas."
                else ->
                    "WhatsApp, Gemini, ChatGPT, Claude, Chrome belajar & YouTube kuliah tetap bebas saat Focus Shield aktif."
            }
            setTextColor(Color.parseColor("#556157"))
            textSize = 13.5f
            typeface = fontRegular
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }

        fun makePrimaryButton(label: String, onClick: () -> Unit): Button = Button(context).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.parseColor("#FAFBF8"))
            textSize = 14.5f
            typeface = fontSemi
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#587B6C"), Color.parseColor("#3F5D50"))
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#33FFFFFF"))
            }
            setPadding(dp(20), dp(14), dp(20), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
            setOnClickListener { onClick() }
        }

        fun makeSecondaryButton(label: String, onClick: () -> Unit): Button = Button(context).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.parseColor("#232B24"))
            textSize = 14f
            typeface = fontSemi
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EAECE4"))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#DCE0D5"))
            }
            setPadding(dp(20), dp(12), dp(20), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
            setOnClickListener { onClick() }
        }

        container.addView(logoView)
        container.addView(badge)
        container.addView(headline)
        container.addView(sub)

        if (isPauseMode) {
            val pauseSec = (bankSnapshot?.mindfulPauseSeconds ?: 8).coerceIn(1, 20)
            val cancelBtn = makePrimaryButton("Batal, Kembali Fokus ke Scholarin") {
                launchScholarin()
            }
            val continueBtn = makeSecondaryButton("Tunggu ${pauseSec}d...") {
                dismiss()
                onMindfulPauseContinue?.invoke(blockedPackage)
            }.apply {
                isEnabled = false
                alpha = 0.55f
            }
            container.addView(cancelBtn)
            container.addView(continueBtn)

            cooldownTimer?.cancel()
            cooldownTimer = object : CountDownTimer(pauseSec * 1_000L, 1_000L) {
                override fun onTick(millisUntilFinished: Long) {
                    val sec = (millisUntilFinished / 1000L) + 1
                    badge.text = "JEDA NAPAS · ${sec}d"
                    continueBtn.text = "Lanjutkan ke $appLabel (${sec}d...)"
                    continueBtn.isEnabled = false
                    continueBtn.alpha = 0.55f
                }

                override fun onFinish() {
                    badge.text = "JEDA SELESAI"
                    val bal = bankSnapshot?.formattedBalance ?: ""
                    continueBtn.text = "Lanjutkan ke $appLabel ($bal)"
                    continueBtn.isEnabled = true
                    continueBtn.alpha = 1f
                }
            }.start()
        } else {
            val quizReward = bankSnapshot?.quizRewardMinutes ?: 2
            val minPerReward = bankSnapshot?.minutesPerReward ?: 5
            if (isBankEmpty) {
                container.addView(
                    makePrimaryButton("Soal Kilat 60d (+${quizReward}m Sosmed)") {
                        launchScholarin(openPocketSprint = true)
                    }
                )
                container.addView(
                    makeSecondaryButton("Sprint Fokus ${minPerReward} Menit (+1m Sosmed)") {
                        launchScholarin(quickSprintMinutes = minPerReward)
                    }
                )
                container.addView(
                    Button(context).apply {
                        text = "Tutup, Kembali ke Scholarin"
                        isAllCaps = false
                        setTextColor(Color.parseColor("#556157"))
                        textSize = 13f
                        typeface = fontSemi
                        setBackgroundColor(Color.TRANSPARENT)
                        setPadding(dp(12), dp(8), dp(12), dp(8))
                        setOnClickListener { launchScholarin() }
                    }
                )
            } else {
                container.addView(
                    makePrimaryButton("Kembali ke Scholarin") {
                        launchScholarin()
                    }
                )
                if (isCapReached) {
                    container.addView(
                        makeSecondaryButton("Mode Saku 2 Menit (Tanpa Buku)") {
                            launchScholarin(openPocketSprint = true)
                        }
                    )
                }
            }

            // Emergency unlock: strictly capped at 1x/day and disabled when daily cap is reached
            if (!isCapReached) {
                val challengeContainer = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    visibility = View.GONE
                    setPadding(dp(8), dp(16), dp(8), dp(8))
                }

                if (emergencyUnlocksRemaining <= 0) {
                    val exhaustedNote = TextView(context).apply {
                        text = "Jatah buka darurat hari ini sudah terpakai (1/1). Kerjakan soal kilat atau fokus dulu."
                        setTextColor(Color.parseColor("#849086"))
                        textSize = 12f
                        typeface = fontRegular
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(10), dp(8), dp(4))
                    }
                    container.addView(exhaustedNote)
                } else {
                    val unlockBtn = Button(context).apply {
                        text = if (strictModeEnabled) {
                            "Buka Darurat 5 Menit (Sisa 1x/hari · Strict)"
                        } else {
                            "Buka Darurat 5 Menit (Sisa 1x/hari)"
                        }
                        isAllCaps = false
                        setTextColor(Color.parseColor("#5D695F"))
                        textSize = 12.5f
                        typeface = fontSemi
                        setBackgroundColor(Color.TRANSPARENT)
                        setPadding(dp(12), dp(12), dp(12), dp(8))
                    }

                    if (!strictModeEnabled) {
                        unlockBtn.setOnClickListener {
                            dismiss()
                            onTemporaryUnlock(blockedPackage)
                        }
                    } else {
                        val challenges = StrictModeChallengeGenerator.generate()
                        val cooldownText = TextView(context).apply {
                            setTextColor(Color.parseColor("#7D6652"))
                            textSize = 13f
                            typeface = fontSemi
                            fontFeatureSettings = "tnum"
                            gravity = Gravity.CENTER
                            setPadding(0, 0, 0, dp(12))
                        }
                        val inputs = mutableListOf<EditText>()
                        for (ch in challenges) {
                            val qLabel = TextView(context).apply {
                                text = ch.prompt
                                setTextColor(Color.parseColor("#1F2620"))
                                textSize = 13f
                                typeface = fontRegular
                                setPadding(0, dp(8), 0, dp(4))
                            }
                            val et = EditText(context).apply {
                                hint = "Jawaban angka..."
                                setHintTextColor(Color.parseColor("#8C978E"))
                                setTextColor(Color.parseColor("#1F2620"))
                                typeface = fontRegular
                                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
                                background = GradientDrawable().apply {
                                    setColor(Color.parseColor("#FAFBF8"))
                                    setStroke(dp(1), Color.parseColor("#DCE0D5"))
                                    cornerRadius = dp(12).toFloat()
                                }
                                setPadding(dp(12), dp(10), dp(12), dp(10))
                                setOnKeyListener(handleBackToScholarin)
                            }
                            inputs.add(et)
                            challengeContainer.addView(qLabel)
                            challengeContainer.addView(et)
                        }
                        val statusText = TextView(context).apply {
                            setTextColor(Color.parseColor("#A8544E"))
                            textSize = 12f
                            typeface = fontRegular
                            setPadding(0, dp(8), 0, dp(8))
                        }
                        val verifyBtn = Button(context).apply {
                            text = "Tunggu Cooldown..."
                            isAllCaps = false
                            isEnabled = false
                            typeface = fontSemi
                            setTextColor(Color.WHITE)
                            background = GradientDrawable().apply {
                                setColor(Color.parseColor("#A8544E"))
                                cornerRadius = dp(16).toFloat()
                            }
                        }
                        challengeContainer.addView(cooldownText)
                        challengeContainer.addView(statusText)
                        challengeContainer.addView(verifyBtn)

                        unlockBtn.setOnClickListener {
                            unlockBtn.visibility = View.GONE
                            challengeContainer.visibility = View.VISIBLE
                            cooldownTimer?.cancel()
                            cooldownTimer = object : CountDownTimer(30_000L, 1_000L) {
                                override fun onTick(millisUntilFinished: Long) {
                                    val sec = (millisUntilFinished / 1000L) + 1
                                    cooldownText.text = "Cooldown anti-impulsif: ${sec}s"
                                    verifyBtn.isEnabled = false
                                    verifyBtn.text = "Tunggu ${sec}s..."
                                }

                                override fun onFinish() {
                                    cooldownText.text = "Cooldown selesai. Selesaikan 2 soal di atas."
                                    verifyBtn.isEnabled = true
                                    verifyBtn.text = "Verifikasi & Buka 5 Menit (1x/hari)"
                                }
                            }.start()

                            verifyBtn.setOnClickListener {
                                val answers = inputs.map { it.text.toString() }
                                if (StrictModeChallengeGenerator.verify(challenges, answers)) {
                                    dismiss()
                                    onTemporaryUnlock(blockedPackage)
                                } else {
                                    statusText.text = "Jawaban salah. Fokus ke target dulu, atau hitung ulang."
                                }
                            }
                        }
                    }
                    container.addView(unlockBtn)
                    container.addView(challengeContainer)
                }
            }
        }

        outer.addView(container)
        root.addView(outer)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            @Suppress("DEPRECATION")
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        runCatching {
            windowManager.addView(root, params)
            overlayView = root
            currentBlockedPackage = blockedPackage
            currentReason = reason
        }
    }

    fun dismiss() {
        cooldownTimer?.cancel()
        cooldownTimer = null
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        currentBlockedPackage = null
        currentReason = null
    }
}
