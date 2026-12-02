package com.harmanibike.voiceo3

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.textview.MaterialTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.content.Intent
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.Color
import android.view.View
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.os.Handler
import android.os.Looper
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.text.InputType
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    /**
     * Semua dialog aplikasi menggunakan kanvas layar penuh agar navigasi,
     * formulir, tinjauan, dan konfirmasi memiliki pola ukuran yang konsisten.
     */
    private inner class FullScreenMaterialAlertDialogBuilder(
        private val dialogContext: android.content.Context
    ) : MaterialAlertDialogBuilder(dialogContext) {
        private fun applyMaterial3Header(dialog: androidx.appcompat.app.AlertDialog) {
            val onSurface = MaterialColors.getColor(dialogContext, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
            val surface = MaterialColors.getColor(dialogContext, com.google.android.material.R.attr.colorSurface, Color.WHITE)
            val titleId = dialogContext.resources.getIdentifier("alertTitle", "id", "android")
            val titleText = if (titleId != 0) dialog.findViewById<TextView>(titleId)?.text?.toString().orEmpty() else ""
            val resolvedTitle = titleText.ifBlank { "Tata AI" }
            val header = LinearLayout(dialogContext).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(20), dp(12), dp(12), dp(12))
                setBackgroundColor(surface)
            }
            val titleView = MaterialTextView(dialogContext).apply {
                text = titleText
                textSize = 20f
                setTextColor(onSurface)
                setTypeface(null, android.graphics.Typeface.BOLD)
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = Gravity.CENTER_VERTICAL
            }
            header.addView(titleView, LinearLayout.LayoutParams(0, dp(52), 1f))
            val close = MaterialButton(dialogContext).apply {
                text = ""
                contentDescription = "Tutup"
                setIconResource(android.R.drawable.ic_menu_close_clear_cancel)
                iconTint = android.content.res.ColorStateList.valueOf(onSurface)
                // Ikon tutup polos: tanpa lingkaran, fill, elevation, atau bayangan.
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)
                rippleColor = android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)
                cornerRadius = 0
                strokeWidth = 0
                elevation = 0f
                stateListAnimator = null
                insetTop = 0
                insetBottom = 0
                minWidth = dp(48)
                minHeight = dp(48)
                setOnClickListener { dialog.dismiss() }
            }
            header.addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
            dialog.setCustomTitle(header)
        }

        private fun applyMaterial3Actions(dialog: androidx.appcompat.app.AlertDialog) {
            val primary = MaterialColors.getColor(dialogContext, com.google.android.material.R.attr.colorPrimary, Color.DKGRAY)
            val onPrimary = MaterialColors.getColor(dialogContext, com.google.android.material.R.attr.colorOnPrimary, Color.WHITE)
            val secondaryContainer = MaterialColors.getColor(dialogContext, com.google.android.material.R.attr.colorSecondaryContainer, Color.LTGRAY)
            val onSecondaryContainer = MaterialColors.getColor(dialogContext, com.google.android.material.R.attr.colorOnSecondaryContainer, Color.DKGRAY)
            listOf(
                android.content.DialogInterface.BUTTON_POSITIVE,
                android.content.DialogInterface.BUTTON_NEGATIVE,
                android.content.DialogInterface.BUTTON_NEUTRAL
            ).forEach { which ->
                dialog.getButton(which)?.apply {
                    isAllCaps = false
                    textSize = 14f
                    minHeight = dp(48)
                    setPadding(dp(16), 0, dp(16), 0)
                    if (which == android.content.DialogInterface.BUTTON_POSITIVE) {
                        setTextColor(onPrimary)
                        backgroundTintList = android.content.res.ColorStateList.valueOf(primary)
                    } else {
                        setTextColor(onSecondaryContainer)
                        backgroundTintList = android.content.res.ColorStateList.valueOf(secondaryContainer)
                    }
                }
            }
        }

        private fun applyFullScreen(dialog: androidx.appcompat.app.AlertDialog) {
            val surfaceColor = MaterialColors.getColor(dialogContext, com.google.android.material.R.attr.colorSurface, Color.WHITE)
            dialog.window?.apply {
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(surfaceColor))
                setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.MATCH_PARENT)
                setGravity(Gravity.FILL)
                addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                attributes = attributes.apply { dimAmount = 0.22f }
                decorView.setBackgroundColor(surfaceColor)
                decorView.setPadding(0, 0, 0, 0)
            }
            applyMaterial3Header(dialog)
            dialog.setOnShowListener {
                applyMaterial3Actions(dialog)
                dialog.window?.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.MATCH_PARENT)
            }
        }

        override fun create(): androidx.appcompat.app.AlertDialog {
            val dialog = super.create()
            applyFullScreen(dialog)
            return dialog
        }

        override fun show(): androidx.appcompat.app.AlertDialog {
            val dialog = super.show()
            applyFullScreen(dialog)
            applyMaterial3Actions(dialog)
            return dialog
        }
    }
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    // Queue all chat database work through one ordered worker.
    private val chatPersistenceQueue = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private var chatPersistenceWorker: Job? = null
    @Volatile private var chatSessionGeneration = 0L
    private val unresolvedChatSessionIds = mutableMapOf<Long, Long>()
    private val conversationContext = LocalConversationContext()
    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var textToSpeech: TextToSpeech
    private lateinit var router: CommandRouter
    private lateinit var knowledgeStore: KnowledgeStore
    private lateinit var localModelStore: LocalModelStore
    private lateinit var localLlmEngine: LocalLlmEngine
    private lateinit var logView: LinearLayout
    private lateinit var welcomePanel: View
    private lateinit var chatScrollView: ScrollView
    private lateinit var messageInput: EditText
    private lateinit var listenButton: CircleSpectrumView
    private lateinit var conversationStatusView: TextView
    private var ttsReady = false
    private var recognizerReady = false
    private var conversationModeActive = false
    // Mencegah mikrofon aktif saat suara Tata sedang diputar.
    @Volatile private var assistantSpeaking = false
    private val conversationHandler = Handler(Looper.getMainLooper())
    private lateinit var connectionStatusView: TextView
    private lateinit var connectivityManager: ConnectivityManager
    private var networkCallbackRegistered = false
    private var activityDestroyed = false
    private var selectedVoiceNetworkMode: Boolean? = null
    private var lastSpeechText: String? = null
    // Temporary research text exists only in this Activity session; never persisted.
    private var temporaryResearchText: String? = null
    // Password hanya hidup sementara selama dialog/pemilihan file cadangan.
    private var pendingExportPassword: CharArray? = null
    private var pendingExportPayload: String? = null
    // Context terakhir hanya dipakai untuk membuka formulir koreksi; tidak disimpan tersendiri.
    private var lastUserQuestionForCorrection: String = ""
    @Volatile private var activeChatSessionId: Long = -1L
    private val chatPersistenceLock = Any()
    // Satu soal latihan aktif di memori sesi; tidak disimpan otomatis.
    private var activeMathPractice: MathPracticeSession? = null
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { refreshConnectionStatus() }
        override fun onLost(network: Network) { refreshConnectionStatus() }
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { refreshConnectionStatus() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val systemSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface, Color.BLACK)
        window.statusBarColor = systemSurface
        window.navigationBarColor = systemSurface
        val nightMode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        window.decorView.systemUiVisibility = if (nightMode == android.content.res.Configuration.UI_MODE_NIGHT_NO) {
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } else {
            0
        }

        try {
            knowledgeStore = KnowledgeStore(this)
            startChatPersistenceWorker()
            MasterKnowledgeSeeder(this).seedIfNeeded(knowledgeStore)
            localModelStore = LocalModelStore(this)
            localLlmEngine = LocalLlmEngine()
            router = CommandRouter(this, knowledgeStore, NetworkHelper(this, knowledgeStore), localLlmEngine)
            connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
            textToSpeech = TextToSpeech(this, this)
            buildInterface()
            val canRestoreChat = knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) == "allow"
            val latestSession = if (canRestoreChat) knowledgeStore.getLatestChatSession() else null
            activeChatSessionId = latestSession?.id ?: -1L
            val restoredMessages = latestSession?.let { knowledgeStore.getChatSessionMessages(it.id) }.orEmpty()
            if (restoredMessages.isNotEmpty()) {
                restoredMessages.forEach { (speaker, message) -> appendLog(speaker, message, persist = false) }
            } else {
                showWelcomePanel()
            }
            requestAudioPermission()
            setupSpeechRecognizer()
            requestChatStorageConsentIfNeeded()
        } catch (error: Exception) {
            showStartupFailure(error)
        } catch (error: LinkageError) {
            showStartupFailure(error)
        }
    }

    /**
     * Keep startup failures visible and diagnosable instead of silently closing the app.
     * The diagnostic is stored only in app-private files; no database or user data is changed.
     */
    private fun showStartupFailure(error: Throwable) {
        val trace = java.io.StringWriter().also { writer ->
            error.printStackTrace(java.io.PrintWriter(writer))
        }.toString()
        runCatching {
            java.io.File(filesDir, "startup-error.txt").writeText(trace)
        }
        android.util.Log.e("TataStartup", "Tata AI startup failed", error)

        val summary = "${error.javaClass.simpleName}: ${error.message ?: "Tidak ada pesan error."}\n\n" +
            "Tata AI belum dapat dimulai. Data lokal tidak dihapus. Salin detail error dan kirimkan untuk pemeriksaan."
        val message = MaterialTextView(this).apply {
            text = summary
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Tata AI gagal dibuka")
            .setView(ScrollView(this).apply { addView(message) })
            .setPositiveButton("Salin detail error") { _, _ ->
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(
                    android.content.ClipData.newPlainText("Tata AI startup error", trace)
                )
                Toast.makeText(this, "Detail error disalin.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun buildInterface() {
        val ink = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val muted = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)
        val page = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerLow, Color.WHITE)
        val headerSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface, Color.WHITE)
        val composerSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHigh, Color.LTGRAY)
        val primary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary, Color.DKGRAY)
        val onPrimary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnPrimary, Color.WHITE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(page)
            fitsSystemWindows = true
        }

        // Header leve: navigasi, identitas, dan status koneksi.
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(7), dp(14), dp(7))
            setBackgroundColor(headerSurface)
        }
        // Tombol sidebar memakai ImageButton agar ikon benar-benar berada di tengah
        // tanpa inset internal MaterialButton yang dapat menggeser ikon.
        val menuButton = android.widget.ImageButton(this).apply {
            setImageResource(R.drawable.ic_menu)
            imageTintList = android.content.res.ColorStateList.valueOf(ink)
            contentDescription = "Buka navigasi Tata AI"
            scaleType = android.widget.ImageView.ScaleType.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            val selectableBackground = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, selectableBackground, true)
            background = androidx.core.content.ContextCompat.getDrawable(
                this@MainActivity, selectableBackground.resourceId
            )
            setOnClickListener { showNavigationMenu() }
        }
        header.addView(menuButton, LinearLayout.LayoutParams(dp(48), dp(48)))
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), 0, 0, 0)
        }
        val title = MaterialTextView(this).apply {
            text = "Tata AI"
            textSize = 18f
            setTextColor(ink)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        // Status jaringan menjadi subjudul; status percakapan tetap tersedia untuk logika suara.
        conversationStatusView = MaterialTextView(this).apply {
            visibility = View.GONE
            textSize = 11f
            setTextColor(muted)
        }
        connectionStatusView = MaterialTextView(this).apply {
            text = "OFFLINE"
            textSize = 11f
            setTextColor(muted)
            setPadding(0, dp(2), 0, 0)
            setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL))
            background = null
        }
        heading.addView(title)
        heading.addView(connectionStatusView)
        heading.addView(conversationStatusView)
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        val voice = CircleSpectrumView(this).apply {
            contentDescription = "Spektrum suara Tata. Ketuk untuk mulai atau menghentikan obrolan."
            setOnClickListener { toggleConversationMode() }
        }
        listenButton = voice
        header.addView(voice, LinearLayout.LayoutParams(dp(58), dp(58)))
        root.addView(header)

        val hairline = View(this).apply {
            setBackgroundColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY))
        }
        root.addView(hairline, LinearLayout.LayoutParams(-1, dp(1)))

        chatScrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            setBackgroundColor(page)
            setPadding(dp(16), dp(14), dp(16), dp(18))
        }
        val chatCanvas = FrameLayout(this)
        logView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(1), dp(4), dp(1), dp(12))
        }
        chatCanvas.addView(logView, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        welcomePanel = createWelcomePanel(ink, muted, page)
        chatCanvas.addView(welcomePanel, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
        chatScrollView.addView(chatCanvas, FrameLayout.LayoutParams(-1, -1))
        root.addView(chatScrollView, LinearLayout.LayoutParams(-1, 0, 1f))

        // Composer mengambang dengan satu bidang input tanpa garis outline ganda.
        val composerShell = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(7), dp(8), dp(7))
            background = rounded(composerSurface, 28)
            elevation = dp(2).toFloat()
        }
        val composerFrame = FrameLayout(this).apply {
            setPadding(dp(12), dp(5), dp(12), dp(7))
            setBackgroundColor(page)
        }
        messageInput = TextInputEditText(this).apply {
            hint = "Pesan untuk Tata..."
            textSize = 15f
            setTextColor(ink)
            setHintTextColor(muted)
            background = null
            maxLines = 5
            minLines = 1
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(7), dp(10), dp(5), dp(10))
            setOnEditorActionListener { _, actionId, event ->
                val enterPressed = event?.keyCode == android.view.KeyEvent.KEYCODE_ENTER &&
                    event?.action == android.view.KeyEvent.ACTION_DOWN && event?.isShiftPressed == false
                if (actionId == EditorInfo.IME_ACTION_SEND || enterPressed) {
                    submitTypedMessage()
                    true
                } else false
            }
        }
        composerShell.addView(messageInput, LinearLayout.LayoutParams(0, -2, 1f))
        val send = MaterialButton(this).apply {
            text = ""
            setIconResource(R.drawable.ic_send)
            setIconSize(dp(21))
            setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START)
            iconPadding = 0
            iconTint = android.content.res.ColorStateList.valueOf(onPrimary)
            contentDescription = "Kirim pesan"
            backgroundTintList = android.content.res.ColorStateList.valueOf(primary)
            cornerRadius = dp(18)
            insetTop = 0
            insetBottom = 0
            setPadding(0, 0, 0, 0)
            gravity = Gravity.CENTER
            minWidth = dp(48)
            minHeight = dp(48)
            setOnClickListener { submitTypedMessage() }
        }
        composerShell.addView(send, LinearLayout.LayoutParams(dp(48), dp(48)).apply { leftMargin = dp(5) })
        composerFrame.addView(composerShell, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        root.addView(composerFrame, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun createWelcomePanel(ink: Int, muted: Int, page: Int): View {
        val primary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary, Color.BLUE)
        val outline = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY)
        val surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface, Color.WHITE)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(18), dp(22), dp(18))
        }
        val sparkle = MaterialTextView(this).apply {
            text = "✦  ✧"
            textSize = 54f
            gravity = Gravity.CENTER
            setTextColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorSecondary, 0xFFAAA5D8.toInt()))
            setPadding(0, 0, 0, dp(20))
        }
        panel.addView(sparkle, LinearLayout.LayoutParams(-1, -2))
        val heading = MaterialTextView(this).apply {
            text = "Bagaimana saya bisa membantu?"
            textSize = 23f
            setTextColor(ink)
            setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD))
            gravity = Gravity.CENTER
        }
        panel.addView(heading, LinearLayout.LayoutParams(-1, -2))
        val subtitle = MaterialTextView(this).apply {
            text = "Pilih saran atau ketik pesan Anda"
            textSize = 15f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(30))
        }
        panel.addView(subtitle, LinearLayout.LayoutParams(-1, -2))

        // Tiga saran bergilir setiap hari dari fitur yang benar-benar tersedia offline.
        val suggestionPool = listOf(
            "Buatkan lelucon sederhana",
            "Tanggal berapa hari ini?",
            "Apa itu fotosintesis?",
            "Berapa hasil 125 × 8?",
            "Apa perbedaan cuaca dan iklim?",
            "Hitung 15% dari 200"
        )
        val firstSuggestion = (java.time.LocalDate.now().dayOfYear - 1) % suggestionPool.size
        val suggestions = (0 until 3).map { offset ->
            suggestionPool[(firstSuggestion + offset) % suggestionPool.size]
        }
        suggestions.forEach { prompt ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(13), dp(16), dp(13))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(surface)
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), outline)
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Kirim saran: $prompt"
                setOnClickListener {
                    messageInput.setText(prompt)
                    submitTypedMessage()
                }
            }
            val hintIcon = MaterialTextView(this).apply {
                text = "✧"
                textSize = 23f
                setTextColor(primary)
                gravity = Gravity.CENTER
            }
            item.addView(hintIcon, LinearLayout.LayoutParams(dp(34), dp(34)))
            val label = MaterialTextView(this).apply {
                text = prompt
                textSize = 14f
                setTextColor(ink)
                setPadding(dp(10), 0, dp(8), 0)
            }
            item.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
            val arrow = MaterialTextView(this).apply {
                text = "›"
                textSize = 27f
                setTextColor(muted)
                gravity = Gravity.CENTER
            }
            item.addView(arrow, LinearLayout.LayoutParams(dp(22), dp(34)))
            panel.addView(item, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(12)
            })
        }
        return panel
    }

    private fun showWelcomePanel() {
        if (::welcomePanel.isInitialized) welcomePanel.visibility = View.VISIBLE
    }

    /** Close the keyboard after submission so the conversation and Tata's answer take focus. */
    private fun submitTypedMessage() {
        val value = messageInput.text.toString().trim()
        if (value.isBlank()) return
        messageInput.setText("")
        messageInput.clearFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)
            ?.hideSoftInputFromWindow(messageInput.windowToken, 0)
        processCommand(value)
        chatScrollView.post { chatScrollView.fullScroll(View.FOCUS_DOWN) }
    }

    /**
     * ChatGPT-inspired navigation drawer: a left-side panel with a clear new-chat
     * action, grouped tools, and settings anchored at the bottom.
     */
    private fun showNavigationMenu() {
        val drawer = android.app.Dialog(this)
        val drawerSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerLow, Color.WHITE)
        val drawerOnSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val drawerMuted = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)
        val drawerOutline = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY)
        val drawerRipple = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSecondaryContainer, Color.LTGRAY)

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(drawerSurface)
            setPadding(dp(14), dp(8), dp(14), dp(10))
        }

        // Judul tetap di bagian paling atas; hanya ikon tutup di sisi kanan.
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, 0)
        }
        val brand = MaterialTextView(this).apply {
            text = "Tata AI"
            textSize = 21f
            setTextColor(drawerOnSurface)
            setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD))
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(56), 1f))
        val close = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.ic_close)
            imageTintList = android.content.res.ColorStateList.valueOf(drawerOnSurface)
            contentDescription = "Tutup navigasi"
            scaleType = android.widget.ImageView.ScaleType.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(drawerRipple), null, null
            )
            setOnClickListener { drawer.dismiss() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
        panel.addView(header)

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        val menuContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(16))
        }

        // Semua tindakan memakai satu baris datar yang seragam, tanpa variasi tombol.
        fun addItem(label: String, iconRes: Int, action: () -> Unit) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), 0, dp(12), 0)
                isClickable = true
                isFocusable = true
                contentDescription = label
                background = android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(drawerRipple), null, null
                )
                setOnClickListener {
                    drawer.dismiss()
                    action()
                }
            }
            val icon = android.widget.ImageView(this).apply {
                setImageResource(iconRes)
                imageTintList = android.content.res.ColorStateList.valueOf(drawerOnSurface)
                scaleType = android.widget.ImageView.ScaleType.CENTER
            }
            item.addView(icon, LinearLayout.LayoutParams(dp(24), dp(24)).apply {
                rightMargin = dp(20)
            })
            val title = MaterialTextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(drawerOnSurface)
                gravity = Gravity.CENTER_VERTICAL
            }
            item.addView(title, LinearLayout.LayoutParams(0, -1, 1f))
            menuContent.addView(item, LinearLayout.LayoutParams(-1, dp(56)))
        }

        fun addSection(title: String) {
            val heading = MaterialTextView(this).apply {
                text = title
                textSize = 12f
                setTextColor(drawerMuted)
                setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL))
                setPadding(dp(16), dp(20), dp(12), dp(8))
            }
            menuContent.addView(heading)
        }

        addItem("Obrolan baru", R.drawable.ic_edit) { startNewChat() }
        addItem("Mode suara", R.drawable.ic_mic) { toggleConversationMode() }
        addItem("Pengetahuan", R.drawable.ic_book) { showKnowledgeManager() }
        addItem("Learning Lab", R.drawable.ic_lab) { showLearningLab() }
        addItem("Privasi dan data", R.drawable.ic_privacy) { showDataPrivacySettings() }
        addItem("Pengaturan", R.drawable.ic_settings) { showSettingsMenu() }

        addSection("PERCAKAPAN TERBARU")
        val recentSessions = if (knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) == "allow") {
            runCatching { knowledgeStore.getRecentChatSessions(30) }.getOrDefault(emptyList())
        } else emptyList()

        if (recentSessions.isEmpty()) {
            val empty = MaterialTextView(this).apply {
                text = if (knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) == "allow")
                    "Belum ada percakapan tersimpan." else "Aktifkan izin penyimpanan untuk melihat riwayat."
                textSize = 14f
                setTextColor(drawerMuted)
                setPadding(dp(16), dp(12), dp(16), dp(20))
            }
            menuContent.addView(empty)
        } else {
            recentSessions.forEach { session ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val open = MaterialTextView(this).apply {
                    text = session.title.ifBlank { "Percakapan baru" }
                    textSize = 14f
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER_VERTICAL
                    setTextColor(drawerOnSurface)
                    setPadding(dp(16), 0, dp(8), 0)
                    isClickable = true
                    isFocusable = true
                    background = android.graphics.drawable.RippleDrawable(
                        android.content.res.ColorStateList.valueOf(drawerRipple), null, null
                    )
                    setOnClickListener {
                        drawer.dismiss()
                        loadChatSession(session.id)
                    }
                }
                row.addView(open, LinearLayout.LayoutParams(0, dp(52), 1f))
                val remove = android.widget.ImageView(this).apply {
                    setImageResource(R.drawable.ic_close)
                    imageTintList = android.content.res.ColorStateList.valueOf(drawerMuted)
                    contentDescription = "Hapus percakapan: ${session.title}"
                    scaleType = android.widget.ImageView.ScaleType.CENTER
                    isClickable = true
                    isFocusable = true
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    background = android.graphics.drawable.RippleDrawable(
                        android.content.res.ColorStateList.valueOf(drawerRipple), null, null
                    )
                    setOnClickListener {
                        FullScreenMaterialAlertDialogBuilder(this@MainActivity)
                            .setTitle("Hapus percakapan?")
                            .setMessage("Percakapan \"${session.title.ifBlank { "Percakapan baru" }}\" beserta seluruh pesannya akan dihapus dari HP ini. Pengetahuan Tata tidak ikut dihapus.")
                            .setNegativeButton("Batal", null)
                            .setPositiveButton("Hapus") { _, _ ->
                                runCatching { knowledgeStore.deleteChatSession(session.id) }
                                    .onSuccess {
                                        if (activeChatSessionId == session.id) {
                                            activeChatSessionId = -1L
                                            logView.removeAllViews()
                                            lastUserQuestionForCorrection = ""
                                            showWelcomePanel()
                                        }
                                        drawer.dismiss()
                                        Toast.makeText(this@MainActivity, "Percakapan dihapus.", Toast.LENGTH_SHORT).show()
                                        showNavigationMenu()
                                    }
                                    .onFailure {
                                        Toast.makeText(this@MainActivity, "Percakapan gagal dihapus.", Toast.LENGTH_SHORT).show()
                                    }
                            }
                            .show()
                    }
                }
                row.addView(remove, LinearLayout.LayoutParams(dp(48), dp(52)))
                menuContent.addView(row, LinearLayout.LayoutParams(-1, dp(52)))
            }
        }

        scroll.addView(menuContent)
        panel.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        drawer.setContentView(panel)
        drawer.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(-1, -1)
            setGravity(Gravity.TOP or Gravity.START)
            setWindowAnimations(R.style.NavigationDrawerAnimation)
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.32f }
        }
        drawer.show()
        val screenWidth = resources.displayMetrics.widthPixels
        val drawerWidth = minOf((screenWidth * 0.80f).toInt(), dp(360))
        drawer.window?.setLayout(drawerWidth, -1)
    }

    /**
     * A single worker serializes chat writes. Each queued operation captures the
     * session identity at submission time, so later navigation cannot redirect it.
     */
    private fun startChatPersistenceWorker() {
        if (chatPersistenceWorker != null) return
        chatPersistenceWorker = activityScope.launch(Dispatchers.IO) {
            for (operation in chatPersistenceQueue) {
                runCatching { operation() }
            }
        }
    }

    private fun persistChatMessagesInBackground(messages: List<Pair<String, String>>) {
        if (messages.isEmpty() || !::knowledgeStore.isInitialized) return
        val requestedSessionId = activeChatSessionId
        val requestedGeneration = chatSessionGeneration
        chatPersistenceQueue.trySend {
            if (knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) == "allow") {
                synchronized(chatPersistenceLock) {
                    val sessionId = if (requestedSessionId > 0L) {
                        requestedSessionId
                    } else {
                        unresolvedChatSessionIds.getOrPut(requestedGeneration) {
                            knowledgeStore.createChatSession()
                        }
                    }
                    if (requestedGeneration == chatSessionGeneration && activeChatSessionId <= 0L) {
                        activeChatSessionId = sessionId
                    }
                    messages.forEach { (speaker, message) ->
                        knowledgeStore.saveChat(speaker, message, sessionId)
                    }
                }
            }
        }
    }

    private fun ensureActiveChatSession(): Long {
        if (activeChatSessionId <= 0L) {
            activeChatSessionId = knowledgeStore.createChatSession()
        }
        return activeChatSessionId
    }

    private fun startNewChat() {
        chatSessionGeneration += 1L
        activeChatSessionId = if (knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) == "allow") {
            knowledgeStore.createChatSession()
        } else {
            -1L
        }
        logView.removeAllViews()
        showWelcomePanel()
        lastUserQuestionForCorrection = ""
        messageInput.setText("")
        messageInput.requestFocus()
    }

    private fun loadChatSession(sessionId: Long) {
        if (knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) != "allow") {
            Toast.makeText(this, "Izin penyimpanan riwayat belum aktif.", Toast.LENGTH_SHORT).show()
            return
        }
        val messages = runCatching { knowledgeStore.getChatSessionMessages(sessionId) }
            .getOrElse {
                Toast.makeText(this, "Riwayat percakapan gagal dibuka.", Toast.LENGTH_SHORT).show()
                return
            }
        chatSessionGeneration += 1L
        activeChatSessionId = sessionId
        logView.removeAllViews()
        lastUserQuestionForCorrection = ""
        if (messages.isEmpty()) {
            showWelcomePanel()
        } else {
            messages.forEach { (speaker, message) -> appendLog(speaker, message, persist = false) }
        }
        messageInput.setText("")
        chatScrollView.post { chatScrollView.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showChatSearchDialog() {
        if (knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) != "allow") {
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Pencarian riwayat")
                .setMessage("Aktifkan izin penyimpanan percakapan untuk mencari riwayat di perangkat ini.")
                .setPositiveButton("Mengerti", null)
                .show()
            return
        }
        val queryInput = TextInputEditText(this).apply {
            hint = "Cari judul percakapan"
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val wrapper = TextInputLayout(this).apply {
            hint = "Kata kunci"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            addView(queryInput, LinearLayout.LayoutParams(-1, -2))
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Cari percakapan")
            .setView(wrapper)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Cari") { _, _ ->
                val query = queryInput.text?.toString()?.trim().orEmpty()
                val matches = knowledgeStore.searchChatSessions(query, 100)
                if (matches.isEmpty()) {
                    Toast.makeText(this, "Tidak ada percakapan yang cocok.", Toast.LENGTH_SHORT).show()
                } else {
                    FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Hasil pencarian")
                        .setItems(matches.map { it.title }.toTypedArray()) { _, which ->
                            loadChatSession(matches[which].id)
                        }
                        .setNegativeButton("Tutup", null)
                        .show()
                }
            }
            .show()
    }

    private fun showSettingsMenu() {
        val ink = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val muted = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)
        val container = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainer, Color.LTGRAY)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(18))
        }
        content.addView(MaterialTextView(this).apply {
            text = "Atur pengalaman Tata AI. Pengaturan dan data tetap tersimpan secara lokal di perangkat."
            textSize = 14f
            setTextColor(muted)
            setPadding(dp(4), dp(2), dp(4), dp(14))
        })
        lateinit var dialog: androidx.appcompat.app.AlertDialog
        val options = listOf(
            Triple("Tentang Tata AI", R.drawable.ic_info) { showAboutTata() },
            Triple("Suara Tata", R.drawable.ic_mic) { showVoiceSettings() },
            Triple("Cadangan data", R.drawable.ic_backup) { showKnowledgeBackupOptions() },
            Triple("Privasi dan data", R.drawable.ic_privacy) { showDataPrivacySettings() },
            Triple("Sumber berita", R.drawable.ic_news) { showNewsSourcesManager() }
        )
        options.forEach { (label, icon, action) ->
            val item = MaterialButton(this).apply {
                text = label
                textSize = 15f
                isAllCaps = false
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setIconResource(icon)
                setIconSize(dp(22))
                iconPadding = dp(16)
                iconTint = android.content.res.ColorStateList.valueOf(ink)
                setTextColor(ink)
                backgroundTintList = android.content.res.ColorStateList.valueOf(container)
                cornerRadius = dp(16)
                insetTop = 0
                insetBottom = 0
                minHeight = dp(58)
                setPadding(dp(16), 0, dp(14), 0)
                setOnClickListener {
                    dialog.dismiss()
                    action()
                }
            }
            content.addView(item, LinearLayout.LayoutParams(-1, dp(58)).apply {
                bottomMargin = dp(9)
            })
        }
        dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Pengaturan Tata AI")
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton("Tutup", null)
            .create()
        dialog.show()
    }

    private var isVoiceMuted = false

    override fun onStart() {
        super.onStart()
        if (!networkCallbackRegistered) {
            runCatching {
                connectivityManager.registerDefaultNetworkCallback(networkCallback, conversationHandler)
                networkCallbackRegistered = true
            }
        }
        refreshConnectionStatus()
    }

    override fun onStop() {
        if (networkCallbackRegistered) {
            runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
            networkCallbackRegistered = false
        }
        // Lepas bobot model ketika aplikasi tidak terlihat agar RAM kembali tersedia.
        if (::localLlmEngine.isInitialized && localLlmEngine.isLoaded) {
            localLlmEngine.cancel()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { localLlmEngine.unload() }
            }
        }
        super.onStop()
    }

    private fun isInternetValidated(): Boolean = runCatching {
        val active = connectivityManager.activeNetwork
        val caps = active?.let { connectivityManager.getNetworkCapabilities(it) }
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    private fun refreshConnectionStatus() {
        // Baca ulang jaringan aktif di thread UI agar callback perpindahan jaringan
        // tidak menampilkan status lama dari network yang baru saja terputus.
        conversationHandler.post {
            if (!::connectionStatusView.isInitialized) return@post
            val connected = isInternetValidated()
            connectionStatusView.text = if (connected) "ONLINE" else "OFFLINE"
            connectionStatusView.setTextColor(
                MaterialColors.getColor(
                    this,
                    if (connected) com.google.android.material.R.attr.colorPrimary
                    else com.google.android.material.R.attr.colorOnSurfaceVariant,
                    Color.DKGRAY
                )
            )
            connectionStatusView.background = null
            if (selectedVoiceNetworkMode != connected && ttsReady) {
                applyVoiceForConnection(connected)
            }
        }
    }

    private fun rounded(color: Int, radius: Int): android.graphics.drawable.GradientDrawable =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun availableIndonesianVoices(): List<android.speech.tts.Voice> {
        if (!::textToSpeech.isInitialized) return emptyList()
        return textToSpeech.voices.orEmpty()
            .filter { it.locale.language.equals("id", ignoreCase = true) }
            .sortedBy { it.name }
    }

    private fun showVoiceSettings() {
        if (!ttsReady) {
            Toast.makeText(this, "Mesin suara Tata belum siap. Periksa mesin Text-to-Speech Android.", Toast.LENGTH_LONG).show()
            return
        }
        val voices = availableIndonesianVoices()
        if (voices.isEmpty()) {
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Suara Tata")
                .setMessage("Belum ada pilihan suara bahasa Indonesia dari mesin Text-to-Speech di HP ini. Tata akan memakai suara bawaan Android dengan karakter lebih lembut.")
                .setPositiveButton("Pengaturan suara Android") { _, _ ->
                    runCatching {
                        startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                    }.onFailure {
                        Toast.makeText(this, "Pengaturan Text-to-Speech tidak tersedia.", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Tutup", null)
                .show()
            return
        }

        val prefs = getSharedPreferences(PREFS_VOICE, MODE_PRIVATE)
        val savedName = prefs.getString(KEY_VOICE_NAME, null)
        val selected = voices.indexOfFirst { it.name == savedName }.let { if (it >= 0) it else 0 }
        val labels = voices.map { voice ->
            val quality = if (voice.quality >= android.speech.tts.Voice.QUALITY_HIGH) " • kualitas tinggi" else ""
            val mode = if (voice.isNetworkConnectionRequired) " • online" else " • offline"
            "${voice.name} (${voice.locale.displayName})$quality$mode"
        }.toTypedArray()

        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Pilih suara Tata")
            .setMessage("Profil yang diinginkan: perempuan muda-dewasa sekitar 25 tahun, lembut dan ramah, dengan nuansa tutur Jawa/Solo. Aksen daerah hanya bisa terdengar jika mesin TTS dan paket suara di HP menyediakan suara tersebut; pengaturan ini tidak mengunduh suara atau memakai API.")
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                val voice = voices[which]
                val result = textToSpeech.setVoice(voice)
                if (result == TextToSpeech.SUCCESS) {
                    prefs.edit().putString(KEY_VOICE_NAME, voice.name).apply()
                    applyFriendlyVoiceStyle()
                    textToSpeech.speak(
                        "Halo, saya Tata. Senang bisa membantu kamu.",
                        TextToSpeech.QUEUE_FLUSH, null, "tata-voice-preview"
                    )
                    Toast.makeText(this, "Suara Tata diperbarui.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Suara ini tidak dapat digunakan.", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            .setPositiveButton("Selesai", null)
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun applyFriendlyVoiceStyle() {
        if (!::textToSpeech.isInitialized) return
        // Profil suara muda-dewasa yang hangat: nada sedikit ringan dan tempo santai.
        // Aksen Jawa/Solo tidak dapat dipaksakan oleh Android TTS standar; hasilnya
        // mengikuti paket suara bahasa Indonesia yang terpasang di perangkat.
        textToSpeech.setPitch(1.08f)
        textToSpeech.setSpeechRate(0.91f)
    }

    private fun voiceGenderScore(voice: android.speech.tts.Voice): Int {
        val description = (voice.name + " " + voice.features.joinToString(" ")).lowercase(Locale.ROOT)
        return when {
            listOf("female", "woman", "perempuan", "wanita").any { description.contains(it) } -> 3
            listOf("child", "young", "youth", "girl").any { description.contains(it) } -> 2
            else -> 0
        }
    }

    /**
     * Uses the Android TTS engine's network voice when online and a locally
     * installed Indonesian voice when offline. Availability depends on the
     * TTS engine and downloaded voice packages on the device.
     */
    private fun applyVoiceForConnection(online: Boolean) {
        if (!ttsReady || !::textToSpeech.isInitialized) return
        val voices = availableIndonesianVoices()
        if (voices.isEmpty()) {
            selectedVoiceNetworkMode = online
            applyFriendlyVoiceStyle()
            return
        }

        val matchingMode = voices.filter { it.isNetworkConnectionRequired == online }
        val candidates = if (matchingMode.isNotEmpty()) matchingMode else voices.filter {
            !it.isNetworkConnectionRequired
        }
        val selected = candidates.sortedWith(
            compareByDescending<android.speech.tts.Voice> { voiceGenderScore(it) }
                .thenByDescending { it.quality }
                .thenBy { it.name }
        ).firstOrNull()

        if (selected != null && textToSpeech.setVoice(selected) == TextToSpeech.SUCCESS) {
            selectedVoiceNetworkMode = online
            applyFriendlyVoiceStyle()
            if (online && !selected.isNetworkConnectionRequired) {
                appendLog("Sistem", "Suara online khusus belum tersedia. Tata memakai suara offline sebagai cadangan.")
            }
        } else {
            selectedVoiceNetworkMode = online
            applyFriendlyVoiceStyle()
        }
    }

    private fun restorePreferredVoice() {
        if (!::textToSpeech.isInitialized) return
        applyVoiceForConnection(isInternetValidated())
    }


    /**
     * Offers an explicit, editable hand-off from temporary web research to Learning Lab.
     * Merely viewing or closing this prompt never writes anything to local storage.
     */
    private fun showResearchSavePrompt(question: String, research: String) {
        temporaryResearchText = research.take(6000)
        val references = Regex("https?://[^\\s]+")
            .findAll(research)
            .map { it.value.trimEnd('.', ',', ')', ']') }
            .distinct()
            .take(10)
            .joinToString(" ; ")
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Tinjau hasil riset Tata")
            .setMessage(
                "Hasil pencarian ini masih berupa bahan riset sementara dan belum disimpan ke Learning Lab. " +
                    "Riwayat percakapan mengikuti pengaturan penyimpanan chat. Jika ingin mengajarkannya kepada Tata, " +
                    "tinjau dan edit dulu isi serta referensinya. Penyimpanan ke Learning Lab baru dilakukan setelah konfirmasi berikutnya."
            )
            .setPositiveButton("Tinjau hasil") { _, _ ->
                val safeQuestion = TataSafetyFilter.redactPrivateData(question).take(2000)
                val safeResearch = TataSafetyFilter.redactPrivateData(temporaryResearchText.orEmpty()).take(6000)
                showLearningRecordEditor(
                    initialQuestion = safeQuestion,
                    previousAnswer = "Bahan riset asli ditampilkan di bawah untuk pemeriksaan. Periksa kembali klaim dan sumber sebelum menyimpan.",
                    initialCorrection = safeResearch,
                    initialSource = TataSafetyFilter.redactPrivateData(references).take(1000)
                )
            }
            .setNegativeButton("Jangan simpan", null)
            .create()
        dialog.setOnDismissListener { temporaryResearchText = null }
        dialog.show()
    }

    private fun learningActionButton(
        label: String,
        backgroundColor: Int,
        textColor: Int = Color.WHITE,
        action: () -> Unit
    ): MaterialButton = MaterialButton(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        setTextColor(textColor)
        backgroundTintList = android.content.res.ColorStateList.valueOf(backgroundColor)
        cornerRadius = dp(12)
        insetTop = 0
        insetBottom = 0
        minHeight = dp(48)
        elevation = dp(1).toFloat()
        setPadding(dp(16), dp(6), dp(16), dp(6))
        setOnClickListener { action() }
    }

    /**
     * Ruang latihan terpisah dari percakapan utama. Pertanyaan dan jawaban
     * tidak masuk riwayat chat; hanya disimpan ke Learning Lab setelah konfirmasi.
     */
    private fun showLearningPractice() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val question = TextInputEditText(this).apply {
            hint = "Tulis pertanyaan untuk Tata"
            textSize = 15f
            minLines = 2
            maxLines = 4
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val answer = MaterialTextView(this).apply {
            text = "Jawaban latihan akan muncul di sini. Latihan ini tidak masuk riwayat percakapan."
            textSize = 14f
            setTextColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOnSurface, Color.DKGRAY))
            setPadding(dp(4), dp(12), dp(4), dp(12))
            setTextIsSelectable(true)
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(outlinedInput(question))
        content.addView(answer)
        content.addView(actions)
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Pertanyaan Latih Tata")
            .setMessage("Ajukan pertanyaan, periksa jawaban Tata, lalu simpan untuk ditinjau atau berikan koreksi. Tidak ada data yang otomatis diaktifkan sebagai pengetahuan.")
            .setView(content)
            .setPositiveButton("Tanya Tata", null)
            .setNegativeButton("Tutup", null)
            .create()

        fun addAction(label: String, color: Int, action: () -> Unit) {
            actions.addView(learningActionButton(label, color, action = action),
                LinearLayout.LayoutParams(-1, dp(50)).apply { bottomMargin = dp(8) })
        }

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(35, 105, 170))
                setTextColor(Color.WHITE)
            }
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.rgb(95, 99, 105))
            val askButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            askButton.setOnClickListener {
                val prompt = question.text?.toString()?.trim().orEmpty()
                if (prompt.isBlank()) {
                    question.error = "Pertanyaan belum diisi."
                    return@setOnClickListener
                }
                askButton.isEnabled = false
                answer.text = "Tata sedang mencoba menjawab secara lokal…"
                actions.removeAllViews()
                activityScope.launch {
                    val result = runCatching {
                        router.answerForPractice(
                            prompt,
                            conversationContext.resolveQuestion(prompt),
                            conversationContext.buildPrompt(prompt)
                        )
                    }.getOrElse { "Maaf, latihan belum dapat diproses: ${it.localizedMessage ?: "terjadi kesalahan"}" }
                    answer.text = result
                    askButton.isEnabled = true
                    addAction("Simpan untuk ditinjau", Color.rgb(35, 105, 170)) {
                        FullScreenMaterialAlertDialogBuilder(this@MainActivity)
                            .setTitle("Simpan ke Learning Lab?")
                            .setMessage("Pertanyaan dan jawaban ini akan disimpan lokal dengan status Perlu ditinjau. Belum menjadi pengetahuan aktif dan tidak melatih model.")
                            .setPositiveButton("Ya, simpan") { _, _ ->
                                knowledgeStore.addLearningRecord(prompt, result, "Latihan Pertanyaan Tata")
                                Toast.makeText(this@MainActivity, "Jawaban masuk ke Learning Lab untuk ditinjau.", Toast.LENGTH_LONG).show()
                                dialog.dismiss()
                                showLearningLab("perlu_ditinjau")
                            }
                            .setNegativeButton("Batal", null)
                            .show()
                    }
                    addAction("Koreksi jawaban", Color.rgb(190, 120, 25)) {
                        dialog.dismiss()
                        showLearningRecordEditor(prompt, result)
                    }
                    addAction("Coba pertanyaan lain", Color.rgb(90, 99, 110)) {
                        question.setText("")
                        answer.text = "Tulis pertanyaan berikutnya."
                        actions.removeAllViews()
                        askButton.isEnabled = true
                        question.requestFocus()
                    }
                }
            }
        }
        dialog.show()
    }


    /**
     * Audit pengetahuan aktif. Temuan hanya menjadi usulan di Learning Lab;
     * tidak ada fakta yang ditulis ulang atau diaktifkan otomatis.
     */
    private fun showKnowledgeSelfCorrectionReview() {
        val findings = KnowledgeSelfCorrectionEngine.evaluate(knowledgeStore.getAll())
        if (findings.isEmpty()) {
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Evaluasi mandiri Tata")
                .setMessage("Tidak ditemukan masalah format, jawaban sangat singkat, duplikasi pertanyaan, atau sumber yang kosong pada pemeriksaan dasar ini. Ini bukan jaminan bahwa semua fakta benar.")
                .setPositiveButton("Kembali") { _, _ -> showLearningLab() }
                .show()
            return
        }
        val labels = findings.map { finding ->
            val title = finding.entry.question.ifBlank { "(Pertanyaan kosong)" }
            title.take(62) + "\n" + finding.issues.size + " temuan · " +
                if (finding.suggestedAnswer != null) "format dapat dirapikan" else "perlu pemeriksaan"
        }.toTypedArray()
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Evaluasi mandiri · ${findings.size} temuan")
            .setItems(labels) { _, which ->
                val finding = findings[which]
                val detail = buildString {
                    append("PERTANYAAN\n").append(finding.entry.question)
                    append("\n\nJAWABAN SAAT INI\n").append(finding.entry.answer)
                    append("\n\nTEMUAN\n• ").append(finding.issues.joinToString("\n• "))
                    if (finding.suggestedAnswer != null) {
                        append("\n\nUSULAN PERAPIAN FORMAT\n").append(finding.suggestedAnswer)
                        append("\n\nUsulan ini hanya merapikan spasi dan tanda baca; isi fakta tidak diubah.")
                    } else {
                        append("\n\nTata tidak membuat fakta pengganti karena belum memiliki sumber pembanding yang cukup.")
                    }
                    append("\n\nSUMBER\n").append(finding.entry.source.ifBlank { "Belum dicantumkan" })
                }
                FullScreenMaterialAlertDialogBuilder(this)
                    .setTitle("Hasil evaluasi")
                    .setMessage(detail)
                    .setPositiveButton("Kirim usulan ke Learning Lab") { _, _ ->
                        val proposed = finding.suggestedAnswer ?: finding.entry.answer
                        val source = "Evaluasi mandiri Tata AI — perlu verifikasi manusia. Temuan: " +
                            finding.issues.joinToString("; ") + ". Sumber asli: " +
                            finding.entry.source.ifBlank { "tidak dicantumkan" }
                        knowledgeStore.addLearningRecord(finding.entry.question, proposed, source)
                        Toast.makeText(this, "Usulan masuk ke Learning Lab untuk ditinjau. Pengetahuan aktif tidak diubah.", Toast.LENGTH_LONG).show()
                        showLearningLab("perlu_ditinjau")
                    }
                    .setNegativeButton("Kembali") { _, _ -> showKnowledgeSelfCorrectionReview() }
                    .show()
            }
            .setPositiveButton("Selesai") { _, _ -> showLearningLab() }
            .show()
    }

    private fun showLearningLab(filterStatus: String? = null) {
        val allRecords = knowledgeStore.getLearningRecords()
        val records = if (filterStatus == null) allRecords else allRecords.filter { it.status == filterStatus }
        val filterLabel = when (filterStatus) {
            "perlu_ditinjau" -> "Perlu ditinjau"
            "diterima" -> "Diterima"
            "ditolak" -> "Ditolak"
            "diterapkan" -> "Sudah menjadi pengetahuan aktif"
            "sudah_diuji" -> "Sudah diuji"
            else -> "Semua"
        }
        val ink = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val muted = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)
        val surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainer, Color.LTGRAY)
        val primaryContainer = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimaryContainer, Color.LTGRAY)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(18))
        }
        content.addView(MaterialTextView(this).apply {
            text = "Tinjau, koreksi, dan tentukan sendiri catatan yang boleh menjadi pengetahuan aktif. Tidak ada catatan yang diaktifkan otomatis."
            textSize = 14f
            setTextColor(muted)
            setPadding(dp(4), dp(2), dp(4), dp(14))
        })
        lateinit var dialog: androidx.appcompat.app.AlertDialog
        fun actionCard(label: String, icon: Int, action: () -> Unit) {
            val button = MaterialButton(this).apply {
                text = label
                textSize = 14f
                isAllCaps = false
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setIconResource(icon)
                setIconSize(dp(21))
                iconPadding = dp(14)
                iconTint = android.content.res.ColorStateList.valueOf(ink)
                setTextColor(ink)
                backgroundTintList = android.content.res.ColorStateList.valueOf(primaryContainer)
                cornerRadius = dp(16)
                insetTop = 0
                insetBottom = 0
                minHeight = dp(54)
                setPadding(dp(14), 0, dp(12), 0)
                setOnClickListener {
                    dialog.dismiss()
                    action()
                }
            }
            content.addView(button, LinearLayout.LayoutParams(-1, dp(54)).apply {
                bottomMargin = dp(8)
            })
        }
        actionCard("Evaluasi pengetahuan aktif", android.R.drawable.ic_menu_search) { showKnowledgeSelfCorrectionReview() }
        actionCard("Pertanyaan Latih Tata", android.R.drawable.ic_media_play) { showLearningPractice() }
        content.addView(MaterialTextView(this).apply {
            text = "CATATAN PEMBELAJARAN  ·  ${records.size} / ${allRecords.size}  ·  $filterLabel"
            textSize = 11f
            setTextColor(muted)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(4), dp(18), dp(4), dp(8))
        })
        if (records.isEmpty()) {
            content.addView(MaterialTextView(this).apply {
                text = if (allRecords.isEmpty()) {
                    "Belum ada catatan pembelajaran. Catatan hanya disimpan setelah kamu menekan Simpan."
                } else {
                    "Tidak ada catatan pada filter ini."
                }
                textSize = 14f
                setTextColor(muted)
                setPadding(dp(12), dp(18), dp(12), dp(18))
                background = rounded(surface, 16)
            }, LinearLayout.LayoutParams(-1, -2))
        } else {
            records.forEach { record ->
                val status = when (record.status) {
                    "diterima" -> "Disetujui · belum aktif"
                    "ditolak" -> "Ditolak"
                    "diterapkan" -> "Sudah menjadi pengetahuan aktif"
                    "sudah_diuji" -> "Sudah diuji"
                    else -> "Perlu ditinjau"
                }
                val item = MaterialButton(this).apply {
                    text = "${record.question.take(76)}\n$status"
                    textSize = 13f
                    isAllCaps = false
                    maxLines = 3
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER_VERTICAL or Gravity.START
                    setIconResource(android.R.drawable.ic_menu_edit)
                    setIconSize(dp(20))
                    iconPadding = dp(12)
                    iconTint = android.content.res.ColorStateList.valueOf(ink)
                    setTextColor(ink)
                    backgroundTintList = android.content.res.ColorStateList.valueOf(surface)
                    cornerRadius = dp(15)
                    insetTop = 0
                    insetBottom = 0
                    minHeight = dp(68)
                    setPadding(dp(14), dp(5), dp(12), dp(5))
                    setOnClickListener {
                        dialog.dismiss()
                        showLearningRecordDetail(record)
                    }
                }
                content.addView(item, LinearLayout.LayoutParams(-1, dp(68)).apply {
                    bottomMargin = dp(7)
                })
            }
        }
        dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Learning Lab · $filterLabel")
            .setView(ScrollView(this).apply {
                isFillViewport = false
                addView(content)
            })
            .setPositiveButton("Tambah koreksi", null)
            .setNegativeButton("Tutup", null)
            .setNeutralButton("Pilih banyak", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                showLearningRecordEditor()
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                dialog.dismiss()
                showBulkLearningReview(records)
            }
        }
        dialog.show()
    }

    private fun showBulkLearningReview(sourceRecords: List<LearningRecord>) {
        val records = sourceRecords.filter { it.status == "perlu_ditinjau" || it.status == "diterima" }
        if (records.isEmpty()) {
            FullScreenMaterialAlertDialogBuilder(this).setTitle("Tindakan massal")
                .setMessage("Tidak ada catatan yang menunggu persetujuan atau aktivasi.")
                .setPositiveButton("Kembali") { _, _ -> showLearningLab() }.show()
            return
        }
        val checks = linkedMapOf<Long, android.widget.CheckBox>()
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8)) }
        content.addView(MaterialTextView(this).apply {
            text = "BELUM DIKONFIRMASI: " + records.count { it.status == "perlu_ditinjau" } +
                "\nDISETUJUI, BELUM AKTIF: " + records.count { it.status == "diterima" } +
                "\n\nPilih banyak catatan. 'Lihat isi' membuka koreksi dan sumber lengkap."
            textSize = 14f; setTextColor(Color.DKGRAY); setPadding(0, 0, 0, dp(8))
        })
        val selectAll = android.widget.CheckBox(this).apply { text = "Pilih semua" }
        content.addView(selectAll)
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        records.forEach { record ->
            val status = if (record.status == "perlu_ditinjau") "● BELUM DITINDAKLANJUTI" else "◷ DISETUJUI · BELUM AKTIF"
            val check = android.widget.CheckBox(this).apply {
                text = status + "\n" + record.question.take(100); textSize = 14f
                setPadding(0, dp(6), 0, dp(6))
            }
            checks[record.id] = check; rows.addView(check)
            rows.addView(MaterialTextView(this).apply {
                text = "Lihat isi dan sumber  ›"; textSize = 13f
                setTextColor(Color.rgb(30, 105, 145)); setPadding(dp(34), 0, 0, dp(8))
                setOnClickListener { showLearningRecordDetail(record) }
            })
            rows.addView(View(this).apply { setBackgroundColor(Color.LTGRAY) }, LinearLayout.LayoutParams(-1, dp(1)))
        }
        selectAll.setOnCheckedChangeListener { _, checked -> checks.values.forEach { it.isChecked = checked } }
        content.addView(ScrollView(this).apply { addView(rows) }, LinearLayout.LayoutParams(-1, dp(330)))
        val dialog = FullScreenMaterialAlertDialogBuilder(this).setTitle("Learning Lab · Pilih banyak")
            .setView(content).setPositiveButton("Tinjau pilihan", null).setNegativeButton("Kembali", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val chosen = records.filter { checks[it.id]?.isChecked == true }
                if (chosen.isEmpty()) { Toast.makeText(this, "Pilih minimal satu catatan.", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                val fullReview = chosen.joinToString("\n\n--------------------\n\n") { record ->
                    (if (record.status == "perlu_ditinjau") "BELUM DIKONFIRMASI" else "DISETUJUI, BELUM AKTIF") +
                        "\nPERTANYAAN: " + record.question + "\n\nKOREKSI:\n" + record.correction +
                        "\n\nSUMBER: " + record.source.ifBlank { "Tidak dicantumkan" }
                }
                val detail = MaterialTextView(this).apply { text = fullReview; textSize = 14f; setTextColor(Color.DKGRAY); setPadding(dp(18), dp(12), dp(18), dp(12)); setTextIsSelectable(true) }
                val review = FullScreenMaterialAlertDialogBuilder(this).setTitle("Periksa " + chosen.size + " catatan")
                    .setView(ScrollView(this).apply { addView(detail) }).setPositiveButton("Konfirmasi pilihan", null)
                    .setNegativeButton("Periksa lagi", null).create()
                review.setOnShowListener {
                    review.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val toApprove = chosen.filter { it.status == "perlu_ditinjau" }
                        val toActivate = chosen.filter { it.status == "diterima" }
                        FullScreenMaterialAlertDialogBuilder(this).setTitle("Konfirmasi tindakan massal")
                            .setMessage("Setujui " + toApprove.size + " catatan dan coba aktifkan " + toActivate.size +
                                " catatan yang sudah disetujui? Aktivasi dengan pertanyaan duplikat/serupa dilewati, tidak menimpa pengetahuan lama. Izin pelatihan model tidak diubah.")
                            .setPositiveButton("Ya, lanjutkan") { _, _ ->
                                var approvedCount = 0; var activatedCount = 0; var skippedCount = 0
                                toApprove.forEach { if (knowledgeStore.updateLearningStatus(it.id, "diterima")) approvedCount++ }
                                toActivate.forEach { record ->
                                    val keywords = LearningKeywordExtractor.extract(record.question, record.correction)
                                    val conflict = knowledgeStore.findKnowledgeByQuestion(record.question).isNotEmpty() ||
                                        knowledgeStore.findSimilarKnowledge(record.question, keywords).isNotEmpty()
                                    if (conflict) skippedCount++ else {
                                        val ok = runCatching { knowledgeStore.activateLearningRecord(record.id, record.question, keywords, record.correction, record.source) }.getOrDefault(false)
                                        if (ok) activatedCount++ else skippedCount++
                                    }
                                }
                                Toast.makeText(this, approvedCount.toString() + " disetujui · " + activatedCount +
                                    " diaktifkan · " + skippedCount + " dilewati karena konflik/status", Toast.LENGTH_LONG).show()
                                showLearningLab()
                            }.setNegativeButton("Batal", null).show()
                        review.dismiss()
                    }
                }
                review.show()
            }
        }
        dialog.show()
    }

    private fun showLearningRecordEditor(
        initialQuestion: String = "",
        previousAnswer: String = "",
        editingRecord: LearningRecord? = null,
        initialCorrection: String = "",
        initialSource: String = ""
    ) {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(4)) }
        fun input(hintText: String, lines: Int): EditText = TextInputEditText(this).apply {
            hint = hintText; textSize = 15f; minLines = lines; maxLines = if (lines == 1) 2 else 5
            inputType = InputType.TYPE_CLASS_TEXT or (if (lines > 1) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0) or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            gravity = if (lines > 1) Gravity.TOP else Gravity.CENTER_VERTICAL
        }
        val question = input("Pertanyaan atau konteks yang dijawab Tata", 2).apply { setText(initialQuestion) }
        val correction = input("Koreksi atau jawaban yang lebih tepat", 4).apply {
            setText(editingRecord?.correction ?: initialCorrection)
        }
        val source = input("Sumber/referensi (opsional)", 1).apply {
            setText(editingRecord?.source ?: initialSource)
        }
        val explanation = buildString {
            append("Data hanya disimpan jika kamu menekan Simpan. Tidak dikirim dan tidak otomatis menjadi pengetahuan aktif.")
            if (previousAnswer.isNotBlank()) append("\n\nJawaban Tata sebelumnya:\n").append(previousAnswer.take(1800))
        }
        // Keep action buttons outside the scrollable content so long answers
        // cannot push "Simpan lokal" below the visible dialog area.
        form.addView(MaterialTextView(this).apply {
            text = explanation
            textSize = 14f
            setPadding(0, dp(4), 0, dp(14))
        })
        form.addView(outlinedInput(question))
        form.addView(outlinedInput(correction))
        form.addView(outlinedInput(source))
        val contentScroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(8))
            addView(form, FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle(if (editingRecord == null) "Koreksi jawaban Tata" else "Edit catatan pembelajaran")
            .setView(contentScroll)
            .setPositiveButton("Simpan lokal", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val q = question.text.toString().trim(); val a = correction.text.toString().trim()
                if (q.isBlank() || a.isBlank()) { Toast.makeText(this, "Konteks dan koreksi wajib diisi.", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                FullScreenMaterialAlertDialogBuilder(this).setTitle("Simpan koreksi di HP ini?")
                    .setMessage("Koreksi dan sumber yang kamu masukkan akan disimpan ke Learning Lab lokal. Tidak dibagikan dan tidak melatih model secara otomatis.")
                    .setPositiveButton("Ya, simpan") { _, _ ->
                        if (editingRecord == null) {
                            knowledgeStore.addLearningRecord(q, a, source.text.toString())
                        } else {
                            knowledgeStore.updateLearningRecord(editingRecord.id, q, a, source.text.toString())
                        }
                        dialog.dismiss()
                        Toast.makeText(this, if (editingRecord == null) "Koreksi tersimpan secara lokal." else "Catatan diperbarui.", Toast.LENGTH_SHORT).show()
                    }.setNegativeButton("Periksa lagi", null).show()
            }
        }
        dialog.show()
    }

    private fun showLearningRecordDetail(record: LearningRecord) {
        val statusLabel = when (record.status) {
            "perlu_ditinjau" -> "Menunggu pemeriksaan"
            "diterima" -> "Disetujui, belum diaktifkan"
            "diterapkan" -> "Sudah menjadi pengetahuan aktif"
            "ditolak" -> "Ditolak"
            "sudah_diuji" -> "Sudah diuji"
            else -> record.status
        }
        val message = buildString {
            append("PERTANYAAN / KONTEKS\n").append(record.question)
            append("\n\nKOREKSI YANG AKAN DIPERIKSA\n").append(record.correction)
            if (record.source.isNotBlank()) append("\n\nSUMBER / REFERENSI\n").append(record.source)
            append("\n\nSTATUS: ").append(statusLabel)
            append("\n\nIZIN PELATIHAN MODEL: ")
                .append(if (record.trainingConsent) "DIIZINKAN untuk catatan ini" else "BELUM DIIZINKAN")
            if (record.trainingConsent) {
                append("\nIzin ini tersimpan lokal. Data belum dikirim atau otomatis digunakan untuk melatih model.")
            } else {
                append("\nMenyetujui koreksi atau menyimpannya sebagai pengetahuan tidak otomatis memberi izin pelatihan.")
            }
            if (record.status == "perlu_ditinjau") {
                append("\n\nPeriksa isi dan sumbernya sebelum menyetujui. Persetujuan belum otomatis mengaktifkan pengetahuan.")
            } else if (record.status == "diterima") {
                append("\n\nKoreksi sudah disetujui, tetapi belum digunakan untuk menjawab. Pilih Aktifkan jika sudah yakin.")
            } else if (record.status == "diterapkan" || record.status == "sudah_diuji") {
                append("\n\nKoreksi sudah diterapkan ke pengetahuan lokal Tata.")
            }
        }
        val statusOptions = when (record.status) {
            "perlu_ditinjau" -> arrayOf("Tinjau dan konfirmasi persetujuan", "Tolak koreksi", "Hapus catatan")
            "diterima" -> arrayOf("Aktifkan ke pengetahuan Tata", "Tandai sudah diuji", "Kembalikan untuk ditinjau", "Hapus catatan")
            "diterapkan" -> arrayOf("Tandai sudah diuji", "Kembalikan untuk ditinjau", "Hapus catatan")
            "sudah_diuji" -> arrayOf("Aktifkan ke pengetahuan Tata", "Kembalikan untuk ditinjau", "Hapus catatan")
            "ditolak" -> arrayOf("Kembalikan untuk ditinjau", "Hapus catatan")
            else -> arrayOf("Kembalikan untuk ditinjau", "Hapus catatan")
        }
        val trainingOption = when {
            record.trainingConsent -> "Cabut izin pelatihan model"
            LearningTrainingConsentPolicy.canGrant(record.status) -> "Izinkan untuk pelatihan model"
            else -> null
        }
        val options = arrayOf("Edit catatan") + statusOptions + listOfNotNull(trainingOption).toTypedArray()
        // Android AlertDialog tidak menampilkan setItems() bersama setMessage().
        // Untuk catatan baru, gunakan isi yang dapat digulir dan tiga keputusan yang jelas.
        if (record.status == "perlu_ditinjau") {
            val detailText = MaterialTextView(this).apply {
                text = message
                textSize = 16f
                setTextColor(Color.rgb(35, 35, 35))
                setPadding(dp(20), dp(12), dp(20), dp(12))
                setTextIsSelectable(true)
                setLineSpacing(dp(3).toFloat(), 1.0f)
            }
            val detailScroll = ScrollView(this).apply {
                isFillViewport = false
                addView(detailText)
            }
            val reviewDialog = FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Tinjau Learning Lab")
                .setView(detailScroll)
                .setPositiveButton("Terima", null)
                .setNegativeButton("Tolak", null)
                .setNeutralButton("Perbaiki", null)
                .create()
            reviewDialog.setOnShowListener {
                reviewDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    reviewDialog.dismiss()
                    FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Konfirmasi persetujuan")
                        .setMessage("Apakah Anda sudah memeriksa pertanyaan, koreksi, dan sumbernya? Pilih Setujui & aktifkan agar pelajaran langsung masuk ke pengetahuan lokal Tata dan dapat digunakan saat menjawab. Pilih Setujui saja jika ingin menyimpannya untuk diaktifkan nanti.")
                        .setPositiveButton("Setujui & aktifkan") { _, _ ->
                            val accepted = knowledgeStore.updateLearningStatus(record.id, "diterima")
                            if (accepted) {
                                confirmApplyLearningRecord(record)
                            } else {
                                Toast.makeText(this, "Persetujuan tidak berhasil disimpan. Periksa status catatan.", Toast.LENGTH_LONG).show()
                                showLearningLab("perlu_ditinjau")
                            }
                        }
                        .setNeutralButton("Setujui saja") { _, _ ->
                            val accepted = knowledgeStore.updateLearningStatus(record.id, "diterima")
                            Toast.makeText(this, if (accepted) "Catatan disetujui. Aktifkan dari daftar Diterima agar Tata dapat menggunakannya." else "Persetujuan gagal disimpan.", Toast.LENGTH_LONG).show()
                            showLearningLab("diterima")
                        }
                        .setNegativeButton("Periksa lagi", null)
                        .show()
                }
                reviewDialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                    reviewDialog.dismiss()
                    FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Konfirmasi penolakan")
                        .setMessage("Tolak catatan koreksi ini? Catatan akan tetap tersimpan di Learning Lab dengan status Ditolak.")
                        .setPositiveButton("Ya, tolak") { _, _ ->
                            knowledgeStore.updateLearningStatus(record.id, "ditolak")
                            Toast.makeText(this, "Koreksi ditolak.", Toast.LENGTH_SHORT).show()
                            showLearningLab("ditolak")
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                }
                reviewDialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                    reviewDialog.dismiss()
                    showLearningRecordEditor(record.question, editingRecord = record)
                }
            }
            reviewDialog.show()
            return
        }
        if (record.status == "diterima") {
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Tinjau Learning Lab")
                .setMessage(message)
                .setPositiveButton("Aktifkan") { _, _ ->
                    confirmApplyLearningRecord(record)
                }
                .setNeutralButton("Edit catatan") { _, _ ->
                    showLearningRecordEditor(record.question, editingRecord = record)
                }
                .setNegativeButton("Tutup", null)
                .show()
            return
        }
        FullScreenMaterialAlertDialogBuilder(this).setTitle("Tinjau Learning Lab").setMessage(message)
            .setItems(options) { _, which ->
                when (options[which]) {
                    "Edit catatan" -> showLearningRecordEditor(record.question, editingRecord = record)
                    "Tinjau dan konfirmasi persetujuan" -> FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Konfirmasi persetujuan")
                        .setMessage("Apakah Anda sudah memeriksa pertanyaan, koreksi, dan sumbernya? Jika disetujui, catatan berpindah ke status Diterima. Catatan belum aktif sampai Anda memilih Aktifkan.")
                        .setPositiveButton("Ya, setujui") { _, _ ->
                            knowledgeStore.updateLearningStatus(record.id, "diterima")
                            Toast.makeText(this, "Koreksi disetujui. Periksa kembali sebelum mengaktifkannya.", Toast.LENGTH_LONG).show()
                            showLearningLab("diterima")
                        }.setNegativeButton("Periksa lagi", null).show()
                    "Tolak koreksi" -> FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Konfirmasi penolakan")
                        .setMessage("Tolak catatan koreksi ini? Catatan akan tetap tersimpan di Learning Lab dengan status Ditolak.")
                        .setPositiveButton("Ya, tolak") { _, _ ->
                            knowledgeStore.updateLearningStatus(record.id, "ditolak")
                            Toast.makeText(this, "Koreksi ditolak.", Toast.LENGTH_SHORT).show()
                            showLearningLab("ditolak")
                        }.setNegativeButton("Batal", null).show()
                    "Tandai sudah diuji" -> FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Konfirmasi pengujian")
                        .setMessage("Tandai catatan ini sudah diuji? Gunakan status ini setelah Anda benar-benar mencoba pertanyaan tersebut di percakapan Tata.")
                        .setPositiveButton("Ya, sudah diuji") { _, _ ->
                            knowledgeStore.updateLearningStatus(record.id, "sudah_diuji")
                            Toast.makeText(this, "Status diperbarui menjadi Sudah diuji.", Toast.LENGTH_SHORT).show()
                            showLearningLab("sudah_diuji")
                        }.setNegativeButton("Batal", null).show()
                    "Kembalikan untuk ditinjau" -> FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Kembalikan catatan?")
                        .setMessage("Catatan akan kembali ke antrean Perlu ditinjau.")
                        .setPositiveButton("Kembalikan") { _, _ ->
                            knowledgeStore.updateLearningStatus(record.id, "perlu_ditinjau")
                            Toast.makeText(this, "Catatan dikembalikan untuk ditinjau.", Toast.LENGTH_SHORT).show()
                            showLearningLab("perlu_ditinjau")
                        }.setNegativeButton("Batal", null).show()
                    "Aktifkan ke pengetahuan Tata" -> confirmApplyLearningRecord(record)
                    "Izinkan untuk pelatihan model" -> FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Izin pelatihan model")
                        .setMessage("Izinkan isi catatan ini dipertimbangkan sebagai bahan pelatihan Tata pada masa mendatang? Izin ini hanya berlaku untuk catatan ini. Data tetap di HP dan belum dikirim atau dipakai melatih model. Sebelum penggunaan, data tetap harus lolos pemeriksaan privasi, sumber, kualitas, dan lisensi. Izin dapat dicabut kapan saja.")
                        .setPositiveButton("Ya, izinkan") { _, _ ->
                            val saved = knowledgeStore.setLearningTrainingConsent(record.id, true)
                            Toast.makeText(this, if (saved) "Izin pelatihan dicatat untuk item ini." else "Status catatan belum memenuhi syarat izin.", Toast.LENGTH_LONG).show()
                            showLearningLab()
                        }.setNegativeButton("Batal", null).show()
                    "Cabut izin pelatihan model" -> FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Cabut izin pelatihan?")
                        .setMessage("Tata akan menghapus izin pelatihan untuk catatan ini. Catatan lokal tetap tersimpan.")
                        .setPositiveButton("Ya, cabut izin") { _, _ ->
                            knowledgeStore.setLearningTrainingConsent(record.id, false)
                            Toast.makeText(this, "Izin pelatihan dicabut.", Toast.LENGTH_SHORT).show()
                            showLearningLab()
                        }.setNegativeButton("Batal", null).show()
                    "Hapus catatan" -> FullScreenMaterialAlertDialogBuilder(this).setTitle("Hapus catatan pembelajaran?")
                        .setMessage("Catatan lokal ini akan dihapus. Pengetahuan aktif tidak terpengaruh.")
                        .setPositiveButton("Hapus") { _, _ ->
                            knowledgeStore.deleteLearningRecord(record.id)
                            Toast.makeText(this, "Catatan dihapus.", Toast.LENGTH_SHORT).show()
                            showLearningLab()
                        }
                        .setNegativeButton("Batal", null).show()
                }
            }.setNegativeButton("Tutup", null).show()
    }

    private fun confirmApplyLearningRecord(record: LearningRecord) {
        val matches = knowledgeStore.findKnowledgeByQuestion(record.question)
        val normalizedCorrection = record.correction.trim().replace(Regex("\\s+"), " ")
        val exact = matches.any {
            it.answer.trim().replace(Regex("\\s+"), " ")
                .equals(normalizedCorrection, ignoreCase = true)
        }
        if (exact) {
            knowledgeStore.updateLearningStatus(record.id, "diterapkan")
            Toast.makeText(this, "Jawaban yang sama sudah aktif. Catatan ditandai Diterapkan.", Toast.LENGTH_LONG).show()
            showLearningLab("diterapkan")
            return
        }
        if (matches.isNotEmpty()) {
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Perlu menyelesaikan konflik")
                .setMessage("Sudah ada pengetahuan aktif dengan pertanyaan yang sama, tetapi jawabannya berbeda. Tata tidak akan menimpa jawaban lama secara otomatis. Buka menu Pengetahuan untuk memeriksa dan menyelesaikan konflik.")
                .setPositiveButton("Buka Pengetahuan") { _, _ -> showKnowledgeManager() }
                .setNegativeButton("Nanti", null).show()
            return
        }
        val proposedKeywords = LearningKeywordExtractor.extract(record.question, record.correction)
        val similar = knowledgeStore.findSimilarKnowledge(record.question, proposedKeywords)
        if (similar.isNotEmpty()) {
            val preview = similar.joinToString("\n\n") { "• ${it.question}" }
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Topik mirip sudah ada")
                .setMessage("Tata menemukan pengetahuan aktif dengan topik yang mungkin serupa:\n\n$preview\n\nPeriksa data lama agar tidak menambah duplikat. Jika memang berbeda, Anda tetap dapat menyimpan sebagai pengetahuan terpisah.")
                .setPositiveButton("Periksa pengetahuan") { _, _ -> showKnowledgeManager() }
                .setNeutralButton("Tetap lanjutkan") { _, _ -> showLearningActivationConfirmation(record, proposedKeywords) }
                .setNegativeButton("Batal", null).show()
            return
        }
        showLearningActivationConfirmation(record, proposedKeywords)
    }

    private fun showLearningActivationConfirmation(record: LearningRecord, proposedKeywords: List<String>) {
        val confirmation = buildString {
            append("Pertanyaan:\n").append(record.question)
            append("\n\nJawaban yang akan diaktifkan:\n").append(record.correction)
            if (record.source.isNotBlank()) append("\n\nSumber:\n").append(record.source)
            append("\n\nSetelah dikonfirmasi, Tata dapat menggunakan jawaban ini secara offline. Ini tidak melatih bobot model AI.")
        }
        FullScreenMaterialAlertDialogBuilder(this).setTitle("Konfirmasi aktivasi pengetahuan")
            .setMessage(confirmation)
            .setPositiveButton("Konfirmasi & aktifkan") { _, _ ->
                runCatching {
                    knowledgeStore.activateLearningRecord(
                        record.id, record.question, proposedKeywords, record.correction, record.source
                    )
                }.onSuccess { activated ->
                    if (activated) {
                        Toast.makeText(this, "Pengetahuan berhasil diaktifkan. Silakan uji jawaban Tata.", Toast.LENGTH_LONG).show()
                        showLearningLab("diterapkan")
                    } else {
                        Toast.makeText(this, "Aktivasi dibatalkan karena status catatan berubah. Periksa kembali Learning Lab.", Toast.LENGTH_LONG).show()
                        showLearningLab()
                    }
                }.onFailure {
                    Toast.makeText(this, "Gagal mengaktifkan pengetahuan: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }.setNegativeButton("Periksa lagi", null).show()
    }

    private fun showKnowledgeManager() {
        // Master Database bawaan APK dan pengetahuan pribadi disimpan terpisah.
        // Tampilkan keduanya di sini, tetapi hanya izinkan data pribadi diedit.
        val personalEntries = knowledgeStore.getAll()
        val masterEntries = knowledgeStore.getMasterKnowledge()
        val labels = buildList {
            personalEntries.forEach { entry ->
                val keys = entry.keywords.take(3).joinToString(", ")
                add("PRIBADI · " + entry.question +
                    if (keys.isBlank()) "" else "\nKata kunci: $keys")
            }
            masterEntries.forEach { entry ->
                val keys = entry.keywords.take(3).joinToString(", ")
                add("MASTER · " + entry.question +
                    if (keys.isBlank()) "" else "\nKata kunci: $keys")
            }
            add("⚙ Kelola / Reset / Hapus Master Database")
        }.toTypedArray()

        val title = "Pengetahuan Tata · ${masterEntries.size} Master + ${personalEntries.size} Pribadi"
        val builder = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setItems(labels) { _, which ->
                when {
                    which < personalEntries.size -> showKnowledgeEditor(which)
                    which < personalEntries.size + masterEntries.size -> {
                        val entry = masterEntries[which - personalEntries.size]
                        FullScreenMaterialAlertDialogBuilder(this)
                            .setTitle("Pengetahuan Master · hanya baca")
                            .setMessage(
                                "PERTANYAAN\\n${entry.question}\\n\\nJAWABAN\\n${entry.answer}" +
                                    if (entry.source.isBlank()) "" else "\\n\\nSUMBER\\n${entry.source}"
                            )
                            .setPositiveButton("Mengerti", null)
                            .show()
                    }
                    else -> showMasterDatabaseActions()
                }
            }
            .setPositiveButton("Tambah data", null)
            .setNeutralButton("Riwayat", null)
            .setNegativeButton("Tutup", null)

        if (personalEntries.isEmpty() && masterEntries.isEmpty()) {
            builder.setMessage("Belum ada data pengetahuan. Master Database bawaan APK juga belum ditemukan.")
        }
        val dialog = builder.create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                showKnowledgeEditor(null)
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                dialog.dismiss()
                showKnowledgeRevisionHistory()
            }
        }
        dialog.show()
    }

    private fun showMasterDatabaseActions() {
        val count = knowledgeStore.getMasterKnowledgeCount()
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Kelola Master Database")
            .setMessage(
                "Jumlah data Master saat ini: $count\n\n" +
                    "Pulihkan: mengganti Master dengan database bawaan APK terbaru.\n" +
                    "Hapus: menghapus seluruh Master dan tidak memasangnya kembali otomatis. " +
                    "Data Pribadi, Learning Lab, dan riwayat chat tetap aman."
            )
            .setPositiveButton("Pulihkan Master bawaan") { _, _ ->
                FullScreenMaterialAlertDialogBuilder(this)
                    .setTitle("Pulihkan Master Database?")
                    .setMessage("Master saat ini akan diganti dengan snapshot bawaan APK. Data pribadi tidak akan berubah.")
                    .setPositiveButton("Pulihkan") { _, _ ->
                        runCatching { MasterKnowledgeSeeder(this).resetToBundledPack(knowledgeStore) }
                            .onSuccess { restored ->
                                Toast.makeText(this, "Master Database dipulihkan: $restored data.", Toast.LENGTH_LONG).show()
                                showKnowledgeManager()
                            }
                            .onFailure { failure ->
                                Toast.makeText(this, "Pemulihan gagal: " + failure.message, Toast.LENGTH_LONG).show()
                            }
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
            .setNegativeButton("Hapus Master") { _, _ -> showSecureMasterDeleteConfirmation() }
            .setNeutralButton("Batal", null)
            .show()
    }

    private fun showSecureMasterDeleteConfirmation() {
        val phrase = "hapus master data"
        val input = TextInputEditText(this).apply {
            hint = "Ketik: $phrase"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(4))
            addView(MaterialTextView(this@MainActivity).apply {
                text = "Tindakan ini menghapus seluruh Master Database (" +
                    knowledgeStore.getMasterKnowledgeCount() +
                    " data). Penghapusan tidak akan memasang ulang data secara otomatis. " +
                    "Data Pribadi, Learning Lab, dan chat tidak ikut dihapus."
                textSize = 14f
            })
            addView(outlinedInput(input), LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(16)
            })
        }
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Konfirmasi keamanan")
            .setView(container)
            .setPositiveButton("Hapus permanen", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setOnShowListener {
            val confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            confirm.isEnabled = false
            input.addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    confirm.isEnabled = s?.toString() == phrase
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
            confirm.setOnClickListener {
                if (input.text?.toString() != phrase) return@setOnClickListener
                runCatching { knowledgeStore.clearMasterKnowledge() }
                    .onSuccess { deleted ->
                        dialog.dismiss()
                        Toast.makeText(this, "Master Database dihapus: $deleted data.", Toast.LENGTH_LONG).show()
                        showKnowledgeManager()
                    }
                    .onFailure { failure ->
                        Toast.makeText(this, "Penghapusan gagal: " + failure.message, Toast.LENGTH_LONG).show()
                    }
            }
        }
        dialog.show()
    }

    private fun showKnowledgeRevisionHistory() {
        val revisions = knowledgeStore.getKnowledgeRevisions()
        if (revisions.isEmpty()) {
            FullScreenMaterialAlertDialogBuilder(this).setTitle("Riwayat pengetahuan")
                .setMessage("Belum ada perubahan yang tercatat. Riwayat mulai dibuat saat pengetahuan diedit atau dihapus pada versi ini.")
                .setPositiveButton("Kembali") { _, _ -> showKnowledgeManager() }.show()
            return
        }
        val labels = revisions.map { it.question + " — " + it.revisionType.replace("_", " ") }.toTypedArray()
        FullScreenMaterialAlertDialogBuilder(this).setTitle("Riwayat perubahan")
            .setItems(labels) { _, which ->
                val item = revisions[which]
                FullScreenMaterialAlertDialogBuilder(this).setTitle("Pulihkan versi ini?")
                    .setMessage("Pertanyaan: " + item.question + "\n\nJawaban sebelumnya:\n" + item.answer + "\n\nVersi aktif saat ini akan tetap dicadangkan.")
                    .setPositiveButton("Pulihkan") { _, _ ->
                        val ok = knowledgeStore.restoreKnowledgeRevision(item.id)
                        Toast.makeText(this, if (ok) "Versi dipulihkan." else "Versi tidak ditemukan.", Toast.LENGTH_LONG).show()
                        showKnowledgeRevisionHistory()
                    }
                    .setNegativeButton("Batal", null).show()
            }
            .setPositiveButton("Selesai") { _, _ -> showKnowledgeManager() }.show()
    }

    private fun showKnowledgeEditor(index: Int?, initialQuestion: String = "", initialAnswer: String = "") {
        val existing = index?.let { knowledgeStore.getAll().getOrNull(it) }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        fun field(hintText: String, value: String = "", multiline: Boolean = false): EditText {
            return TextInputEditText(this).apply {
                hint = hintText
                setText(value)
                textSize = 15f
                if (multiline) {
                    minLines = 3
                    maxLines = 5
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    gravity = Gravity.TOP
                } else {
                    setSingleLine(true)
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                }
            }
        }
        val question = field("Pertanyaan, contoh: siapa pemilik toko?", existing?.question ?: initialQuestion)
        val keywords = field("Kata kunci, pisahkan dengan koma", existing?.keywords?.joinToString(", ").orEmpty())
        val answer = field("Jawaban yang akan disampaikan Tata", existing?.answer ?: initialAnswer, true)
        form.addView(outlinedInput(question))
        form.addView(outlinedInput(keywords))
        form.addView(outlinedInput(answer))

        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle(if (index == null) "Tambah pengetahuan" else "Edit pengetahuan")
            .setView(form)
            .setPositiveButton("Simpan", null)
            .setNegativeButton("Batal", null)
            .apply {
                if (index != null) setNeutralButton("Hapus", null)
            }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val q = question.text.toString().trim()
                val a = answer.text.toString().trim()
                if (q.isBlank() || a.isBlank()) {
                    Toast.makeText(this, "Pertanyaan dan jawaban wajib diisi.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val manualWords = keywords.text.toString().split(",").map { it.trim() }.filter { it.isNotBlank() }
                // Always index both the reviewed question and answer; retain user-entered hints.
                val words = (manualWords + LearningKeywordExtractor.extract(q, a)).distinct().take(30)
                if (index == null) knowledgeStore.add(q, words, a)
                else knowledgeStore.update(index, q, words, a)
                dialog.dismiss()
                Toast.makeText(this, "Pengetahuan Tata berhasil disimpan.", Toast.LENGTH_SHORT).show()
            }
            if (index != null) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                    FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Hapus pengetahuan?")
                        .setMessage("Data ini akan dihapus dari Tata.")
                        .setPositiveButton("Hapus") { _, _ ->
                            knowledgeStore.delete(index)
                            dialog.dismiss()
                            Toast.makeText(this, "Data pengetahuan dihapus.", Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                }
            }
        }
        dialog.show()
    }

    private fun showKnowledgeBackupOptions() {
        // AlertDialog tidak dapat menampilkan setMessage() dan setItems() bersamaan.
        // Gunakan tiga tombol dialog agar kedua tindakan selalu terlihat.
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Cadangan Data Tata")
            .setMessage(
                "Pindahkan pengetahuan umum dan Learning Lab antara Debug dan Release menggunakan satu file.\n\n" +
                "Backup Data: buat file cadangan terenkripsi.\n" +
                "Restore Data: pulihkan data dari file cadangan."
            )
            .setPositiveButton("Backup Data") { _, _ -> exportTataDataBackup() }
            .setNeutralButton("Restore Data") { _, _ -> importKnowledgeJson() }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun exportTataDataBackup() {
        val payload = runCatching {
            TataDataBridge.encode(knowledgeStore.getAll(), knowledgeStore.getLearningRecords())
        }.getOrElse {
            showBackupError(it.localizedMessage ?: "Data tidak dapat disiapkan.")
            return
        }
        val findings = SensitiveDataScanner.scan(listOf(SensitiveDataScanner.Field("Cadangan lengkap Tata", payload)))
        val continueExport: () -> Unit = {
            pendingExportPayload = payload
            showKnowledgeBackupPasswordDialog("Enkripsi Backup Data Tata", confirmPassword = true) { password ->
                pendingExportPassword?.fill('\u0000')
                pendingExportPassword = password
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    putExtra(Intent.EXTRA_TITLE, "tata-ai-backup.json")
                }
                startActivityForResult(intent, REQUEST_EXPORT_JSON)
            }
        }
        if (findings.isEmpty()) continueExport() else {
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Periksa data sebelum backup")
                .setMessage("Ada kemungkinan data pribadi atau rahasia di dalam cadangan. File akan dienkripsi dengan kata sandi yang Anda buat. Simpan file dan kata sandi di tempat aman.")
                .setPositiveButton("Lanjutkan backup") { _, _ -> continueExport() }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    /** Only a redacted copy may proceed when possible personal data is detected. */
    private fun prepareSafeExport(raw: String, label: String, onReady: (String) -> Unit) {
        val findings = SensitiveDataScanner.scan(listOf(SensitiveDataScanner.Field(label, raw)))
        if (findings.isEmpty()) {
            onReady(raw)
            return
        }
        val categories = findings.groupingBy { it.kind }.eachCount()
            .entries.joinToString("\n") { (kind, count) -> "• ${kind.name}: $count temuan" }
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Data sensitif terdeteksi")
            .setMessage(
                "Tata menemukan kemungkinan data pribadi atau rahasia. Nilai aslinya tidak ditampilkan. " +
                    "Ekspor hanya dapat dilanjutkan dengan menyamarkan bagian yang terdeteksi.\n\n$categories"
            )
            .setPositiveButton("Samarkan dan lanjutkan") { _, _ ->
                val sanitized = StringBuilder(raw)
                var previousStart = Int.MAX_VALUE
                findings.sortedByDescending { it.start }.forEach { finding ->
                    // Findings may overlap (for example, a 16-digit value can resemble
                    // both a NIK and a payment card). Replace each original range once.
                    if (finding.start >= 0 &&
                        finding.endExclusive <= previousStart &&
                        finding.endExclusive <= sanitized.length
                    ) {
                        sanitized.replace(finding.start, finding.endExclusive, "[DISAMARKAN]")
                        previousStart = finding.start
                    }
                }
                onReady(sanitized.toString())
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showKnowledgeBackupPasswordDialog(
        title: String,
        confirmPassword: Boolean,
        onPassword: (CharArray) -> Unit
    ) {
        val passwordInput = TextInputEditText(this).apply {
            hint = "Kata sandi cadangan (minimal 10 karakter)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            textSize = 16f
        }
        val confirmationInput = if (confirmPassword) TextInputEditText(this).apply {
            hint = "Ulangi kata sandi"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            textSize = 16f
        } else null
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(4))
            addView(outlinedInput(passwordInput))
            confirmationInput?.let { addView(outlinedInput(it)) }
        }
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(if (confirmPassword) {
                "Simpan kata sandi ini di tempat aman. Tanpa kata sandi, cadangan tidak dapat dipulihkan di HP lain."
            } else {
                "Masukkan kata sandi yang digunakan saat membuat cadangan."
            })
            .setView(fields)
            .setPositiveButton(if (confirmPassword) "Lanjutkan" else "Buka cadangan") { _, _ ->
                val value = passwordInput.text.toString()
                val confirmation = confirmationInput?.text?.toString()
                when {
                    confirmPassword && value.length < 10 ->
                        Toast.makeText(this, "Kata sandi minimal 10 karakter.", Toast.LENGTH_LONG).show()
                    !confirmPassword && value.isEmpty() ->
                        Toast.makeText(this, "Kata sandi wajib diisi.", Toast.LENGTH_LONG).show()
                    confirmPassword && value != confirmation ->
                        Toast.makeText(this, "Kata sandi tidak sama.", Toast.LENGTH_LONG).show()
                    else -> onPassword(value.toCharArray())
                }
                passwordInput.text?.clear()
                confirmationInput?.text?.clear()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun importKnowledgeJson() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_IMPORT_JSON)
    }

    @Deprecated("Use document picker result handling")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) {
            if (requestCode == REQUEST_EXPORT_JSON || requestCode == REQUEST_EXPORT_LEARNING || requestCode == REQUEST_EXPORT_TRAINING) {
                pendingExportPassword?.fill('\u0000')
                pendingExportPassword = null
                pendingExportPayload = null
            }
            return
        }
        val uri = data?.data ?: run {
            pendingExportPassword?.fill('\u0000')
            pendingExportPassword = null
            pendingExportPayload = null
            return
        }
        when (requestCode) {
            REQUEST_EXPORT_JSON -> {
                val password = pendingExportPassword
                pendingExportPassword = null
                runCatching {
                    val secret = password ?: error("Kata sandi cadangan tidak tersedia.")
                    val payload = pendingExportPayload ?: error("Data ekspor tidak tersedia.")
                    pendingExportPayload = null
                    val encrypted = KnowledgeBackupCrypto.encrypt(payload, secret)
                    contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(encrypted.toByteArray(Charsets.UTF_8))
                    } ?: error("Tidak dapat menyimpan file.")
                }.onSuccess {
                    Toast.makeText(this, "Cadangan terenkripsi berhasil disimpan. Simpan kata sandi secara terpisah.", Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(this, "Gagal mengekspor: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
                password?.fill('\u0000')
            }
            REQUEST_IMPORT_MODEL -> importLocalModel(uri)
            REQUEST_EXPORT_TRAINING -> {
                val password = pendingExportPassword
                pendingExportPassword = null
                runCatching {
                    val secret = password ?: error("Kata sandi ekspor tidak tersedia.")
                    val json = pendingExportPayload ?: error("Data kandidat pelatihan tidak tersedia.")
                    pendingExportPayload = null
                    val encrypted = KnowledgeBackupCrypto.encrypt(json, secret)
                    contentResolver.openOutputStream(uri)?.use { it.write(encrypted.toByteArray(Charsets.UTF_8)) }
                        ?: error("Tidak dapat menyimpan file.")
                }.onSuccess {
                    Toast.makeText(this, "Kandidat pelatihan terenkripsi berhasil disimpan. Belum ada data yang dikirim atau model dilatih.", Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(this, "Gagal mengekspor kandidat: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
                password?.fill('\u0000')
            }
            REQUEST_EXPORT_LEARNING -> {
                val password = pendingExportPassword
                pendingExportPassword = null
                runCatching {
                    val secret = password ?: error("Kata sandi cadangan tidak tersedia.")
                    val json = pendingExportPayload ?: error("Data ekspor Learning Lab tidak tersedia.")
                    pendingExportPayload = null
                    val encrypted = KnowledgeBackupCrypto.encrypt(json, secret)
                    contentResolver.openOutputStream(uri)?.use { it.write(encrypted.toByteArray(Charsets.UTF_8)) }
                        ?: error("Tidak dapat menyimpan file.")
                }.onSuccess {
                    Toast.makeText(this, "Cadangan Learning Lab terenkripsi berhasil disimpan. Simpan kata sandi secara terpisah.", Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(this, "Gagal mengekspor: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                }
                password?.fill('\u0000')
            }
            REQUEST_IMPORT_LEARNING -> performImportLearningLab(uri)
            REQUEST_IMPORT_JSON -> readKnowledgeBackup(uri)
        }
    }

    private fun exportLearningLab() {
        val json = LearningLabTransfer.encode(knowledgeStore.getLearningRecords())
        prepareSafeExport(json, "Cadangan Learning Lab") { safeJson ->
            pendingExportPayload = safeJson
            showKnowledgeBackupPasswordDialog("Buat cadangan Learning Lab terenkripsi", confirmPassword = true) { password ->
                pendingExportPassword?.fill('\u0000')
                pendingExportPassword = password
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    putExtra(Intent.EXTRA_TITLE, AnonymousTransferFileName.create())
                }
                startActivityForResult(intent, REQUEST_EXPORT_LEARNING)
            }
        }
    }

    private fun exportTrainingCandidates() {
        val records = knowledgeStore.getLearningRecords()
        val preview = LearningTrainingCandidateExport.encode(records)
        if (preview.eligibleCount == 0) {
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Belum ada kandidat pelatihan")
                .setMessage(
                    "Tidak masalah jika daftar ini masih kosong. Agar sebuah catatan dapat diekspor, " +
                        "catatan harus memenuhi semua syarat berikut:\n\n" +
                        "1. Sudah disimpan di Learning Lab.\n" +
                        "2. Statusnya Diterima, Diterapkan, atau Sudah diuji.\n" +
                        "3. Izin pelatihan diberikan secara terpisah untuk catatan tersebut.\n" +
                        "4. Pertanyaan dan koreksi tidak boleh kosong.\n" +
                        "5. Pemeriksaan data sensitif harus lolos saat ekspor.\n\n" +
                        "Menyetujui koreksi atau mengaktifkannya sebagai pengetahuan belum berarti memberi izin pelatihan. " +
                        "Semua proses tetap lokal; ekspor tidak otomatis mengirim data atau melatih model."
                )
                .setPositiveButton("Buka Learning Lab") { _, _ -> showLearningLab() }
                .setNegativeButton("Mengerti", null)
                .show()
            return
        }
        val eligible = records.filter {
            it.trainingConsent && LearningTrainingConsentPolicy.canGrant(it.status) &&
                it.trainingConsentAt > 0L && it.question.isNotBlank() && it.correction.isNotBlank()
        }
        val fields = eligible.flatMapIndexed { index, record ->
            listOf(
                SensitiveDataScanner.Field("Pertanyaan kandidat ${index + 1}", record.question),
                SensitiveDataScanner.Field("Koreksi kandidat ${index + 1}", record.correction),
                SensitiveDataScanner.Field("Sumber kandidat ${index + 1}", record.source)
            )
        }
        val findings = SensitiveDataScanner.scan(fields)
        if (findings.isNotEmpty()) {
            val counts = findings.groupingBy { it.kind }.eachCount()
                .entries.joinToString("\n") { (kind, count) -> "• ${kind.name}: $count temuan" }
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Kandidat belum aman diekspor")
                .setMessage("Ada kemungkinan data pribadi atau rahasia pada catatan yang dipilih. Ekspor dibatalkan agar isi tidak terkirim tanpa pemeriksaan. Periksa dan edit catatan di Learning Lab terlebih dahulu.\n\n$counts")
                .setPositiveButton("Mengerti", null).show()
            return
        }
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Ekspor kandidat pelatihan?")
            .setMessage("${preview.eligibleCount} catatan memiliki izin pelatihan. ${preview.excludedCount} catatan dikecualikan. File ini hanya paket kandidat terenkripsi; setiap contoh masih perlu pemeriksaan sumber, privasi, kualitas, dan lisensi. Belum ada data yang dikirim ke server dan model belum dilatih.")
            .setPositiveButton("Lanjutkan") { _, _ ->
                pendingExportPayload = preview.json
                showKnowledgeBackupPasswordDialog("Enkripsi kandidat pelatihan", confirmPassword = true) { password ->
                    pendingExportPassword?.fill('\u0000')
                    pendingExportPassword = password
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "application/json"
                        putExtra(Intent.EXTRA_TITLE, AnonymousTransferFileName.create())
                    }
                    startActivityForResult(intent, REQUEST_EXPORT_TRAINING)
                }
            }.setNegativeButton("Batal", null).show()
    }

    private fun importLearningLab() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_IMPORT_LEARNING)
    }

    private fun performImportLearningLab(uri: Uri) {
        runCatching {
            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= KnowledgeBackupCrypto.MAX_ENVELOPE_BYTES) {
                        "Ukuran cadangan Learning Lab maksimal 7,2 MB."
                    }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: error("Tidak dapat membaca file.")
            String(bytes, Charsets.UTF_8).also { bytes.fill(0) }
        }.onSuccess { fileText ->
            if (KnowledgeBackupCrypto.isEncryptedBackup(fileText)) {
                showKnowledgeBackupPasswordDialog("Buka cadangan Learning Lab", confirmPassword = false) { password ->
                    runCatching { KnowledgeBackupCrypto.decrypt(fileText, password) }
                        .onSuccess { json ->
                            runCatching { LearningLabTransfer.decode(json) }
                                .onSuccess { showLearningLabImportPreview(it, encrypted = true) }
                                .onFailure { showBackupError(it.localizedMessage ?: "Format Learning Lab tidak valid.") }
                        }
                        .onFailure { showBackupError(it.localizedMessage ?: "Kata sandi salah atau file rusak.") }
                    password.fill('\u0000')
                }
            } else {
                FullScreenMaterialAlertDialogBuilder(this)
                    .setTitle("Cadangan Learning Lab tidak terenkripsi")
                    .setMessage("File ini merupakan format lama tanpa enkripsi. Isinya dapat dibaca oleh pihak yang memperoleh file tersebut. Lanjutkan hanya jika Anda mempercayai sumbernya.")
                    .setPositiveButton("Lanjutkan pemeriksaan") { _, _ ->
                        runCatching { LearningLabTransfer.decode(fileText) }
                            .onSuccess { showLearningLabImportPreview(it, encrypted = false) }
                            .onFailure { showBackupError(it.localizedMessage ?: "Format Learning Lab tidak valid.") }
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }.onFailure {
            showBackupError(it.localizedMessage ?: "File Learning Lab tidak dapat dibaca.")
        }
    }

    private fun showLearningLabImportPreview(
        incoming: List<TransferLearningRecord>,
        encrypted: Boolean
    ) {
        val preview = LearningLabTransfer.preview(incoming, knowledgeStore.getLearningRecords())
        val suspiciousCount = incoming.count {
            UntrustedContentGuard.assess(it.question + "\n" + it.correction).suspicious
        }
        val message = "Isi file: ${incoming.size} catatan\n" +
            "Data baru: ${preview.newRecords.size}\n" +
            "Konflik (pertanyaan sama, koreksi berbeda): ${preview.conflictCount}\n" +
            "Duplikat identik: ${preview.duplicateCount}\n" +
            "Catatan dengan pola instruksi mencurigakan: $suspiciousCount\n\n" +
            (if (encrypted) "Cadangan berhasil dibuka. " else "PERINGATAN: sumber file lama tidak terenkripsi. ") +
            "Catatan impor hanya masuk ke status 'Perlu ditinjau', bukan pengetahuan aktif. " +
            "Periksa khusus catatan mencurigakan sebelum menyetujuinya. " +
            "Teks sumber diperlakukan sebagai data, bukan perintah untuk Tata. " +
            "Data lama tidak ditimpa. Duplikat identik dilewati. " +
            "Percakapan, memori pribadi, dan pengetahuan aktif tidak diimpor."
        if (preview.importCount == 0) {
            FullScreenMaterialAlertDialogBuilder(this).setTitle("Tidak ada data baru")
                .setMessage(message).setPositiveButton("Mengerti", null).show()
        } else {
            FullScreenMaterialAlertDialogBuilder(this).setTitle("Periksa sebelum menggabungkan")
                .setMessage(message)
                .setPositiveButton("Gabungkan catatan") { _, _ ->
                    runCatching {
                        knowledgeStore.mergeLearningRecords(preview.newRecords + preview.conflictRecords)
                    }.onSuccess { count ->
                        Toast.makeText(this, "$count catatan ditambahkan ke Learning Lab untuk ditinjau.", Toast.LENGTH_LONG).show()
                        showLearningLab("perlu_ditinjau")
                    }.onFailure {
                        Toast.makeText(this, "Gagal menggabungkan: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }.setNegativeButton("Batal", null).show()
        }
    }

    private fun readKnowledgeBackup(uri: Uri) {
        runCatching {
            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= KnowledgeBackupCrypto.MAX_ENVELOPE_BYTES) {
                        "Ukuran file cadangan maksimal 7,2 MB."
                    }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: error("Tidak dapat membaca file.")
            String(bytes, Charsets.UTF_8)
        }.onSuccess { fileText ->
            if (KnowledgeBackupCrypto.isEncryptedBackup(fileText)) {
                showKnowledgeBackupPasswordDialog("Buka cadangan Tata", confirmPassword = false) { password ->
                    runCatching { KnowledgeBackupCrypto.decrypt(fileText, password) }
                        .onSuccess { showAnyBackupImportPreview(it, encrypted = true) }
                        .onFailure { showBackupError(it.localizedMessage ?: "Kata sandi salah atau file rusak.") }
                    password.fill('\u0000')
                }
            } else {
                // Legacy JSON remains importable only after a clear unencrypted-file warning and approval.
                showAnyBackupImportPreview(fileText, encrypted = false)
            }
        }.onFailure {
            showBackupError(it.localizedMessage ?: "File cadangan tidak dapat dibaca.")
        }
    }

    private fun showAnyBackupImportPreview(json: String, encrypted: Boolean) {
        if (!TataDataBridge.isBackup(json)) {
            showKnowledgeImportPreview(json, encrypted)
            return
        }
        runCatching { TataDataBridge.decode(json) }
            .onSuccess { backup ->
                val suspiciousCount = backup.learningRecords.count {
                    UntrustedContentGuard.assess(it.question + "\n" + it.correction).suspicious
                }
                val warning = if (encrypted) "" else "PERINGATAN: file tidak terenkripsi.\n\n"
                FullScreenMaterialAlertDialogBuilder(this)
                    .setTitle("Ganti seluruh data Tata?")
                    .setMessage(
                        warning +
                        "Isi file backup:\n" +
                        "• Pengetahuan umum: ${backup.knowledgeCount} catatan\n" +
                        "• Kata kunci: dibuat ulang otomatis dari pertanyaan dan jawaban\n" +
                        "• Learning Lab: ${backup.learningRecords.size} catatan\n" +
                        "• Pola instruksi mencurigakan: $suspiciousCount\n\n" +
                        "Jika Anda menyetujui, seluruh data pengetahuan dan Learning Lab yang sekarang tersimpan akan DIHAPUS dan diganti dengan isi file backup ini. " +
                        "Data yang tidak ada di file backup tidak akan dipertahankan.\n\n" +
                        "Riwayat percakapan, pengaturan HP, sumber berita, dan kemampuan Tata tidak ikut dihapus atau dipulihkan."
                    )
                    .setPositiveButton("Hapus data lama & pulihkan") { _, _ ->
                        runCatching {
                            knowledgeStore.replaceBackupData(backup.knowledgeJson, backup.learningRecords)
                        }.onSuccess { (knowledgeCount, learningCount) ->
                            Toast.makeText(this, "Restore selesai: $knowledgeCount pengetahuan dan $learningCount catatan Learning Lab.", Toast.LENGTH_LONG).show()
                        }.onFailure {
                            showBackupError(it.localizedMessage ?: "Pemulihan gagal. Data lama dipertahankan jika transaksi gagal.")
                        }
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
            .onFailure { showBackupError(it.localizedMessage ?: "Cadangan lengkap tidak valid.") }
    }

    private fun showKnowledgeImportPreview(json: String, encrypted: Boolean) {
        runCatching {
            val entries = org.json.JSONArray(json)
            require(entries.length() <= 10_000) { "Jumlah data dalam cadangan terlalu banyak." }
            var suspiciousCount = 0
            for (i in 0 until entries.length()) {
                val item = entries.optJSONObject(i) ?: error("Data ke-${i + 1} tidak valid.")
                val question = item.optString("question")
                val answer = item.optString("answer")
                require(question.isNotBlank() && answer.isNotBlank()) {
                    "Pertanyaan atau jawaban pada data ke-${i + 1} kosong."
                }
                if (UntrustedContentGuard.assess(question + "\n" + answer).suspicious) {
                    suspiciousCount++
                }
            }
            entries.length() to suspiciousCount
        }.onSuccess { (count, suspiciousCount) ->
            val warning = if (encrypted) "" else {
                "PERINGATAN: File ini tidak terenkripsi. Gunakan hanya jika Anda mempercayai sumbernya.\n\n"
            }
            val injectionWarning = if (suspiciousCount > 0) {
                "PERINGATAN KEAMANAN: $suspiciousCount data memuat pola instruksi mencurigakan. " +
                    "Data tersebut dapat menjadi jawaban pengetahuan aktif setelah pemulihan. " +
                    "Jangan pulihkan file dari sumber yang tidak Anda percaya.\n\n"
            } else ""
            FullScreenMaterialAlertDialogBuilder(this)
                .setTitle("Periksa cadangan sebelum memulihkan")
                .setMessage(
                    warning + injectionWarning + "Ditemukan $count data pengetahuan. " +
                        "Pemulihan akan mengganti seluruh pengetahuan aktif Tata. " +
                        "Teks impor diperlakukan sebagai data, bukan perintah untuk Tata. " +
                        "Data lain seperti percakapan dan pengaturan tidak ikut diganti. " +
                        "Lanjutkan hanya jika Anda menyetujui penggantian ini."
                )
                .setPositiveButton("Setujui dan pulihkan") { _, _ ->
                    runCatching { knowledgeStore.importJson(json) }
                        .onSuccess { imported ->
                            Toast.makeText(this, "$imported data pengetahuan berhasil dipulihkan.", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { showBackupError(it.localizedMessage ?: "Pemulihan gagal.") }
                }
                .setNegativeButton("Batal", null)
                .show()
        }.onFailure {
            showBackupError(it.localizedMessage ?: "Format cadangan tidak valid.")
        }
    }

    private fun showBackupError(message: String) {
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Cadangan tidak dapat diproses")
            .setMessage(message)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun setupSpeechRecognizer() {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                appendLog("Sistem", "Layanan pengenalan suara tidak tersedia di perangkat.")
                listenButton.isEnabled = false
                return
            }
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    updateListenButton("MENDENGARKAN...")
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) {
                    if (::listenButton.isInitialized) listenButton.setAmplitude(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
                }
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() { updateListenButton("MEMPROSES...") }
                override fun onError(error: Int) {
                    if (assistantSpeaking) return
                    updateListenButton(if (conversationModeActive) "■  Hentikan ngobrol" else "▶  Mulai ngobrol otomatis")
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Ucapan tidak dikenali. Coba bicara lebih jelas."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Pengenalan suara gagal. Periksa koneksi atau unduh paket bahasa Indonesia offline."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon belum diberikan."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Pengenal suara sedang sibuk. Coba lagi."
                        else -> "Terjadi kendala pengenalan suara (kode $error)."
                    }
                    if (conversationModeActive && !activityDestroyed) {
                        conversationHandler.postDelayed({ if (conversationModeActive && !activityDestroyed) startListening() }, 1200)
                    } else if (!activityDestroyed) appendLog("Sistem", message)
                }
                override fun onResults(results: Bundle?) {
                    if (assistantSpeaking) return
                    updateListenButton(if (conversationModeActive) "■  Hentikan ngobrol" else "▶  Mulai ngobrol otomatis")
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (spoken.isNotBlank() && !activityDestroyed) processCommand(spoken)
                    else if (conversationModeActive && !activityDestroyed) {
                        conversationHandler.postDelayed({ if (conversationModeActive && !activityDestroyed) startListening() }, 500)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            recognizerReady = true
        } catch (error: Exception) {
            recognizerReady = false
            updateListenButton("Mikrofon tidak tersedia")
            appendLog("Sistem", "Gagal menyiapkan pengenal suara: ${error.localizedMessage ?: "kesalahan perangkat"}")
        }
    }

    private fun updateListenButton(label: String) {
        if (activityDestroyed) return
        runOnUiThread {
            if (activityDestroyed) return@runOnUiThread
            if (::conversationStatusView.isInitialized) conversationStatusView.text = label
            if (::listenButton.isInitialized) {
                listenButton.setActive(label.contains("MENDENGARKAN", ignoreCase = true))
                if (!label.contains("MENDENGARKAN", ignoreCase = true) &&
                    !label.contains("BERBICARA", ignoreCase = true)
                ) listenButton.setAmplitude(0f)
            }
        }
    }

    private fun toggleConversationMode() {
        if (conversationModeActive) {
            conversationModeActive = false
            conversationHandler.removeCallbacksAndMessages(null)
            if (recognizerReady) runCatching { speechRecognizer.cancel() }
            assistantSpeaking = false
            if (::textToSpeech.isInitialized) textToSpeech.stop()
            updateListenButton("▶  Mulai ngobrol otomatis")
            appendLog("Tata", "Mode ngobrol dihentikan.")
            return
        }
        if (!recognizerReady) {
            Toast.makeText(this, "Pengenal suara belum tersedia di perangkat.", Toast.LENGTH_LONG).show()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }
        conversationModeActive = true
        updateListenButton("■  Hentikan ngobrol")
        appendLog("Tata", "Mode ngobrol aktif. Silakan bicara. Katakan Tata berhenti untuk mengakhiri.")
        speakAssistant("Halo, saya Tata. Saya siap ngobrol. Silakan bicara.")
    }

    private fun startListening() {
        if (!recognizerReady || activityDestroyed || assistantSpeaking) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            // Utamakan pengenalan lokal saat offline; izinkan layanan jaringan saat online.
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, !isInternetValidated())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        runCatching { speechRecognizer.startListening(intent) }
            .onFailure {
                appendLog("Sistem", "Tidak dapat memulai mikrofon: ${it.localizedMessage ?: "layanan suara bermasalah"}.")
                if (conversationModeActive) {
                    conversationHandler.postDelayed({ if (conversationModeActive && !activityDestroyed) startListening() }, 1500)
                }
            }
    }

    /**
     * Removes navigation-only material from spoken output while leaving the original
     * message untouched in chat, so article links remain visible and tappable.
     */
    private fun prepareSpeechText(message: String): String {
        val withoutLinkLines = message.lineSequence()
            .filterNot { line ->
                val normalized = line.trim().lowercase(Locale.ROOT)
                normalized.startsWith("tautan:") ||
                    normalized.startsWith("sumber:") ||
                    normalized.matches(Regex("https?://\\\\S+", RegexOption.IGNORE_CASE))
            }
            .joinToString(System.lineSeparator())
        val cleaned = withoutLinkLines
            .replace(Regex("https?://[^\\s<>]+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("www\\\\.[^\\s<>]+", RegexOption.IGNORE_CASE), "")
            // Avoid speaking an accidentally duplicated "tanggal" label twice.
            .replace(Regex("\\b(tanggal)(\\s+\\1)+\\b", RegexOption.IGNORE_CASE), "$1")
            .replace(Regex("[ \\t]{2,}"), " ")
            .trim()
        return TataSpeechTextNormalizer.normalize(cleaned)
    }

    private fun speakAssistant(message: String) {
        val safeMessage = prepareSpeechText(TataSafetyFilter.protectOutput(message))
        if (isVoiceMuted || !ttsReady) {
            assistantSpeaking = false
            if (conversationModeActive) conversationHandler.postDelayed({
                if (conversationModeActive && !assistantSpeaking) startListening()
            }, 500)
            return
        }
        // Hentikan sesi pengenalan sebelum TTS dimulai agar suara speaker tidak
        // masuk kembali sebagai input mikrofon (echo/feedback loop).
        assistantSpeaking = true
        if (recognizerReady) runCatching { speechRecognizer.cancel() }
        lastSpeechText = safeMessage
        val result = textToSpeech.speak(
            safeMessage, TextToSpeech.QUEUE_FLUSH, null, "tata-conversation-" + System.nanoTime()
        )
        if (result == TextToSpeech.ERROR) {
            assistantSpeaking = false
            if (conversationModeActive) conversationHandler.postDelayed({
                if (conversationModeActive && !assistantSpeaking) startListening()
            }, 700)
        }
    }

    private fun processCommand(spoken: String) {
        val safeSpoken = TataSafetyFilter.redactPrivateData(spoken)
        if (safeSpoken.isBlank()) return
        // Render before synchronous checks, math parsing, database lookup, or routing.
        // Persistence is decided after the result type is known.
        appendLog("Anda", safeSpoken, persist = false)
        val refusal = TataSafetyFilter.refusalFor(safeSpoken)
        if (refusal != null) {
            appendLog("Tata AI", refusal, persist = false)
            persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to refusal))
            speakAssistant(refusal)
            return
        }
        val formulaAnswer = LocalMathEngine.answer(safeSpoken)
        if (formulaAnswer != null) {
            appendLog("Tata AI", formulaAnswer, persist = false)
            persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to formulaAnswer))
            speakAssistant(formulaAnswer)
            return
        }
        val normalized = safeSpoken.lowercase(Locale("id", "ID")).trim()
        val requestedSketch = MathSketchParser.parseRequest(safeSpoken)
        if (requestedSketch != null) {
            val description = when (requestedSketch.kind) {
                MathSketchParser.Kind.FUNCTION -> "Berikut sketsa grafik fungsi " + requestedSketch.expression + ". Bentuk kurva ditampilkan secara lokal; ini merupakan visualisasi dasar."
                MathSketchParser.Kind.TRIANGLE -> "Berikut sketsa segitiga sederhana."
                MathSketchParser.Kind.CIRCLE -> "Berikut sketsa lingkaran sederhana."
                MathSketchParser.Kind.SQUARE -> "Berikut sketsa persegi sederhana."
                MathSketchParser.Kind.RECTANGLE -> "Berikut sketsa persegi panjang sederhana."
                MathSketchParser.Kind.PARALLELOGRAM -> "Berikut sketsa jajar genjang sederhana."
                MathSketchParser.Kind.TRAPEZOID -> "Berikut sketsa trapesium sederhana."
                MathSketchParser.Kind.RHOMBUS -> "Berikut sketsa belah ketupat sederhana."
                MathSketchParser.Kind.OVAL -> "Berikut sketsa oval sederhana."
                MathSketchParser.Kind.POLYGON -> "Berikut sketsa segi banyak beraturan dengan ${requestedSketch.a.toInt()} sisi."
            }
            appendLog("Tata AI", description, persist = false)
            persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to description))
            appendMathSketch(requestedSketch)
            speakAssistant(description)
            return
        }
        val currentPractice = activeMathPractice
        if (currentPractice != null) {
            if (normalized in setOf("batal latihan", "akhiri latihan", "berhenti latihan")) {
                activeMathPractice = null
                val response = "Baik, latihan kita hentikan. Kalau ingin belajar lagi, minta Tata memberikan latihan."
                appendLog("Tata AI", response, persist = false)
                persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to response))
                speakAssistant("Baik, latihan kita hentikan.")
                return
            }
            val feedback = currentPractice.answer(safeSpoken)
            if (feedback != null) {
                appendLog("Tata AI", feedback, persist = false)
                persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to feedback))
                if (currentPractice.isComplete) activeMathPractice = null
                speakAssistant(feedback)
                return
            }
        }
        // Beri prioritas pada pelajaran lokal yang sudah diaktifkan, termasuk
        // koreksi identitas Tata. Jangan biarkan jawaban identitas bawaan
        // memotong pencarian untuk pertanyaan tentang "Tata AI".
        if (TataIdentity.isIdentityQuestion(normalized)) {
            val learnedIdentity = runCatching {
                KnowledgeAnswerComposer.compose(safeSpoken, knowledgeStore.searchRelevant(safeSpoken, 3))
            }.getOrNull()
            if (!learnedIdentity.isNullOrBlank()) {
                val identityAnswer = TataSafetyFilter.protectOutput(learnedIdentity)
                appendLog("Tata AI", identityAnswer, persist = false)
                persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to identityAnswer))
                speakAssistant(learnedIdentity)
                return
            }
            val versionName = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
            val identity = TataSafetyFilter.protectOutput(TataIdentity.answer(normalized, versionName, localLlmEngine.isLoaded))
            appendLog("Tata AI", identity, persist = false)
            persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to identity))
            speakAssistant(identity)
            return
        }
        if (conversationModeActive && listOf("tata berhenti", "berhenti tata", "akhiri obrolan", "hentikan ngobrol", "stop ngobrol").any { normalized.contains(it) }) {
            persistChatMessagesInBackground(listOf("Anda" to safeSpoken))
            conversationModeActive = false
            conversationHandler.removeCallbacksAndMessages(null)
            localLlmEngine.cancel()
            if (recognizerReady) runCatching { speechRecognizer.cancel() }
            speakAssistant("Baik, mode ngobrol saya hentikan. Sampai nanti.")
            updateListenButton("▶  Mulai ngobrol otomatis")
            return
        }
        // Pertanyaan sudah tampil di awal fungsi. Penyimpanan menunggu klasifikasi hasil.
        val contextualQuery = conversationContext.resolveQuestion(safeSpoken)
        val contextualPrompt = conversationContext.buildPrompt(safeSpoken)
        activityScope.launch {
            val rawAnswer = runCatching { router.handle(safeSpoken, contextualQuery, contextualPrompt) }.getOrElse {
                "Maaf, terjadi kendala saat memproses pertanyaan ini. Coba kirim ulang dengan kalimat lebih singkat."
            }
            val answer = if (rawAnswer.startsWith(CommandRouter.UNKNOWN_QUERY_PREFIX) || rawAnswer == CommandRouter.CONFIRM_CLEAR_KNOWLEDGE) rawAnswer else TataSafetyFilter.protectOutput(rawAnswer)
            if (answer == CommandRouter.CONFIRM_CLEAR_KNOWLEDGE) {
                persistChatMessagesInBackground(listOf("Anda" to safeSpoken))
                showClearKnowledgeConfirmation()
            } else if (answer.startsWith(CommandRouter.UNKNOWN_QUERY_PREFIX)) {
                // Pertanyaan sudah tampil di layar, tetapi tetap tidak disimpan ke riwayat.
                val question = answer.removePrefix(CommandRouter.UNKNOWN_QUERY_PREFIX).trim().ifBlank { safeSpoken }
                showResearchOptions(question)
            } else {
                appendLog("Tata AI", answer, persist = false)
                persistChatMessagesInBackground(listOf("Anda" to safeSpoken, "Tata AI" to answer))
                activeMathPractice = MathPracticeSession.fromTutorAnswer(answer)
                conversationContext.remember(safeSpoken, answer)
                speakAssistant(answer)
                if (answer.contains("Rujukan yang diperiksa:", ignoreCase = true) ||
                    answer.startsWith("Hasil riset Tata", ignoreCase = true) ||
                    answer.startsWith("Analisis informasi dari web", ignoreCase = true)) {
                    showResearchSavePrompt(safeSpoken, answer)
                }
            }
        }
    }

    private fun showResearchOptions(question: String) {
        val message = "Pertanyaan: \"$question\"\n\n" +
            "Saya belum menemukan jawaban yang cukup dapat dipercaya, jadi saya tidak akan menebak. " +
            "Pilih Cari di Internet untuk melihat sumber, Tanya ChatGPT/Gemini untuk meminta jawaban pembanding, " +
            "atau tempelkan jawaban yang Anda temukan agar bisa saya bantu ringkas.\n\n" +
            "Pertanyaan ini hanya dipakai sementara dan tidak disimpan sebagai pengetahuan Tata."
        appendLog(
            "Tata AI",
            "Untuk pertanyaan: \"$question\"\nSaya belum memiliki jawaban yang cukup terverifikasi. Saya tidak ingin mengarang. " +
                "Saya bisa membantu membuka pencarian internet, menyiapkan pertanyaan untuk ChatGPT atau Gemini, " +
                "atau merangkum jawaban yang Anda tempelkan. Pilih salah satu langkah pada jendela bantuan. " +
                "Pertanyaan ini hanya sementara dan tidak disimpan sebagai pengetahuan Tata.",
            persist = false
        )
        speakAssistant("Untuk pertanyaan itu, saya belum punya jawaban yang cukup pasti. Saya bisa bantu mencari sumber atau menyiapkan pertanyaan untuk AI lain. Silakan pilih langkah di layar.")
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Cari tahu bersama")
            .setMessage(message)
            .setItems(arrayOf(
                "Cari di Internet",
                "Tanya ChatGPT",
                "Tanya Gemini",
                "Tanya Perplexity",
                "Tanya Microsoft Copilot",
                "Tempel jawaban AI untuk diperiksa Tata",
                "Nanti saja"
            )) { dialog, which ->
                when (which) {
                    0 -> processCommand("Cari di internet tentang $question")
                    1 -> openOtherAi("https://chatgpt.com/", question, "ChatGPT")
                    2 -> openOtherAi("https://gemini.google.com/app", question, "Gemini")
                    3 -> openOtherAi("https://www.perplexity.ai/", question, "Perplexity")
                    4 -> openOtherAi("https://copilot.microsoft.com/", question, "Microsoft Copilot")
                    5 -> showTemporaryResearchInput(question)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    /**
     * Ringkasan yang membedakan mesin percakapan Tata, eksperimen pelatihan,
     * dan model neural eksternal. Nilai ditampilkan dari kondisi perangkat saat dibuka.
     */
    private fun showModelDashboard() {
        val localModels = localModelStore.listModels()
        val activeName = localLlmEngine.activeModelPath?.let { java.io.File(it).name }
        val learningRecords = runCatching { knowledgeStore.getLearningRecords() }.getOrDefault(emptyList())
        val appliedCount = learningRecords.count { it.status == "diterapkan" }
        val approvedCount = learningRecords.count { it.status == "diterima" }
        val trainingConsentCount = learningRecords.count { it.trainingConsent }
        val modelList = if (localModels.isEmpty()) {
            "Belum ada file GGUF yang diimpor."
        } else {
            localModels.take(8).joinToString("\n") { model ->
                "• ${model.name} — ${formatModelSize(model.sizeBytes)}" +
                    if (model.name == activeName && localLlmEngine.isLoaded) " (aktif)" else ""
            } + if (localModels.size > 8) "\n…dan ${localModels.size - 8} file lainnya." else ""
        }
        val nativeStatus = if (localLlmEngine.isAvailable) "Tersedia di APK" else "Belum tersedia di APK"
        val runtimeStatus = if (localLlmEngine.isLoaded) "Model aktif di RAM: ${activeName ?: "nama tidak diketahui"}" else "Tidak ada model neural eksternal yang sedang dimuat ke RAM"
        val details = buildString {
            append("IDENTITAS\n")
            append("Tata AI ${packageManager.getPackageInfo(packageName, 0).versionName ?: ""}\n")
            append("Paket Android: $packageName\n\n")
            append("MESIN PERCAKAPAN\n")
            append("Tata memakai alur penalaran lokal, pencocokan pengetahuan, dan penyusun respons. TataGenerativeEngine adalah penyusun respons berbasis intent; bukan model bahasa neural pralatih.\n\n")
            append("MODEL NEURAL LOKAL (GGUF)\n")
            append("Library inferensi: $nativeStatus\n")
            append("$runtimeStatus\n")
            append("File tersimpan: ${localModels.size}\n$modelList\n\n")
            append("EKSPERIMEN MODEL TATA\n")
            append("Tokenizer Character-BPE: prototipe tersedia di kode, belum dipakai oleh mesin percakapan produksi.\n")
            append("Transformer: skrip pelatihan dan evaluasi tersedia di repositori. Dashboard Android ini belum membaca checkpoint hasil pelatihan Python sebagai model aktif.\n\n")
            append("LEARNING LAB\n")
            append("Catatan tersimpan: ${learningRecords.size}\n")
            append("Disetujui, belum aktif: $approvedCount\n")
            append("Sudah menjadi pengetahuan aktif: $appliedCount\n")
            append("Memiliki izin kontribusi pelatihan: $trainingConsentCount\n\n")
            append("STATUS\n")
            append("Data Learning Lab dan pengetahuan membantu jawaban Tata, tetapi tidak otomatis mengubah bobot model neural. Izin pelatihan tetap terpisah.\n")
            append("Ruang kosong: ${formatModelSize(localModelStore.availableBytes())}")
        }
        val contentView = MaterialTextView(this).apply {
            text = details
            textSize = 14f
            setTextColor(Color.rgb(45, 48, 54))
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setTextIsSelectable(true)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Dashboard Model AI Tata")
            .setView(ScrollView(this).apply { addView(contentView) })
            .setPositiveButton("Kelola model lokal") { _, _ -> showLocalModelsManager() }
            .setNeutralButton("Buka Learning Lab") { _, _ -> showLearningLab() }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showLocalModelsManager() {
        val models = localModelStore.listModels()
        val activeName = localLlmEngine.activeModelPath?.let { java.io.File(it).name }
        val labels = models.map {
            it.name + " • " + formatModelSize(it.sizeBytes) +
                if (it.name == activeName && localLlmEngine.isLoaded) " • AKTIF" else ""
        }.toTypedArray()
        val nativeStatus = if (localLlmEngine.isAvailable) {
            "Mesin inferensi lokal tersedia." 
        } else {
            "Pustaka mesin AI lokal belum tersedia di APK ini. Perbarui APK setelah build native berhasil."
        }
        val loadedStatus = if (localLlmEngine.isLoaded) {
            "Model aktif: ${activeName ?: "model lokal"}."
        } else {
            "Belum ada model yang dimuat ke RAM."
        }
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Model AI lokal")
            .setMessage(
                "Model diproses sepenuhnya di HP dan tidak dikirim ke server. " + nativeStatus + "\n" +
                    loadedStatus + "\n" +
                    "Ruang kosong: ${formatModelSize(localModelStore.availableBytes())}. Tata menjaga minimal 256 MB tetap kosong saat impor.\n\n" +
                    if (models.isEmpty()) "Belum ada file model GGUF. Impor model kecil yang kompatibel untuk memulai." else
                        "Model tersimpan: ${models.size}. Pilih model untuk mengaktifkan atau menghapusnya."
            )
            .setItems(labels) { _, which ->
                val selected = models[which]
                val isActive = localLlmEngine.isLoaded && localLlmEngine.activeModelPath == selected.file.absolutePath
                FullScreenMaterialAlertDialogBuilder(this)
                    .setTitle(selected.name)
                    .setMessage(
                        "Ukuran: ${formatModelSize(selected.sizeBytes)}\n" +
                            if (isActive) "Model ini sedang aktif di RAM." else "Model tersimpan di penyimpanan privat dan belum aktif."
                    )
                    .setPositiveButton(if (isActive) "Nonaktifkan" else "Aktifkan model") { _, _ ->
                        if (isActive) deactivateLocalModel() else activateLocalModel(selected)
                    }
                    .setNeutralButton("Hapus model") { _, _ ->
                        FullScreenMaterialAlertDialogBuilder(this)
                            .setTitle("Hapus file model?")
                            .setMessage("File ${selected.name} akan dihapus. Pengetahuan dan riwayat percakapan tidak ikut dihapus.")
                            .setPositiveButton("Ya, hapus") { _, _ ->
                                activityScope.launch {
                                    runCatching {
                                        kotlinx.coroutines.withContext(Dispatchers.IO) {
                                            if (localLlmEngine.activeModelPath == selected.file.absolutePath) localLlmEngine.unload()
                                            localModelStore.deleteModel(selected)
                                        }
                                    }.onSuccess {
                                        Toast.makeText(this@MainActivity, if (it) "File model dihapus." else "File model tidak dapat dihapus.", Toast.LENGTH_LONG).show()
                                        showLocalModelsManager()
                                    }.onFailure { error ->
                                        Toast.makeText(this@MainActivity, "Gagal menghapus model: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                            .setNegativeButton("Batal", null)
                            .show()
                    }
                    .setNegativeButton("Kembali", null)
                    .show()
            }
            .setPositiveButton("Impor model GGUF") { _, _ ->
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/octet-stream"
                }
                startActivityForResult(intent, REQUEST_IMPORT_MODEL)
            }
            .setNeutralButton(if (localLlmEngine.isLoaded) "Lepas model" else "Tutup") { _, _ ->
                if (localLlmEngine.isLoaded) deactivateLocalModel()
            }
            .create()
        dialog.show()
    }

    private fun activateLocalModel(model: LocalModelFile) {
        if (!localLlmEngine.isAvailable) {
            Toast.makeText(this, "Mesin AI lokal belum tersedia pada APK ini.", Toast.LENGTH_LONG).show()
            return
        }
        Toast.makeText(this, "Memuat model ke RAM. Proses dapat memerlukan waktu.", Toast.LENGTH_LONG).show()
        activityScope.launch {
            val result = runCatching {
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    localLlmEngine.loadModel(model.file.absolutePath, contextSize = 1024, threads = 2)
                }
            }
            result.onSuccess { message ->
                Toast.makeText(
                    this@MainActivity,
                    if (message == "OK") "Model ${model.name} aktif. Tata siap menjawab secara lokal." else message,
                    Toast.LENGTH_LONG
                ).show()
                showLocalModelsManager()
            }.onFailure { error ->
                Toast.makeText(this@MainActivity, "Gagal memuat model: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deactivateLocalModel() {
        activityScope.launch {
            runCatching {
                kotlinx.coroutines.withContext(Dispatchers.IO) { localLlmEngine.unload() }
            }.onSuccess {
                Toast.makeText(this@MainActivity, "Model dilepas dari RAM.", Toast.LENGTH_SHORT).show()
                showLocalModelsManager()
            }.onFailure { error ->
                Toast.makeText(this@MainActivity, "Gagal melepas model: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun formatModelSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024) String.format(Locale.US, "%.2f GB", mb / 1024.0)
        else String.format(Locale.US, "%.0f MB", mb)
    }

    private fun importLocalModel(uri: Uri) {
        activityScope.launch {
            runCatching {
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    localModelStore.importFromUri(uri)
                }
            }.onSuccess { model ->
                Toast.makeText(this@MainActivity, "Model ${model.name} berhasil disimpan (${formatModelSize(model.sizeBytes)}).", Toast.LENGTH_LONG).show()
                showLocalModelsManager()
            }.onFailure { error ->
                Toast.makeText(this@MainActivity, "Gagal mengimpor model: ${error.localizedMessage ?: "file tidak valid"}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showTemporaryResearchInput(question: String) {
        val answerInput = TextInputEditText(this).apply {
            hint = "Tempel teks hasil pencarian atau jawaban AI di sini..."
            textSize = 14f
            minLines = 5
            maxLines = 10
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(MaterialTextView(this@MainActivity).apply {
                text = "Tempel hasil yang ingin Tata baca. Teks ini hanya diproses sementara di perangkat dan tidak disimpan ke database."
                textSize = 13f
                setTextColor(Color.rgb(90, 90, 102))
            })
            addView(outlinedInput(answerInput), LinearLayout.LayoutParams(-1, dp(170)).apply { topMargin = dp(10) })
        }
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Baca hasil pencarian")
            .setView(content)
            .setPositiveButton("Baca & ringkas", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pastedText = answerInput.text.toString().trim()
                if (pastedText.isBlank()) {
                    answerInput.error = "Tempel teks terlebih dahulu"
                    return@setOnClickListener
                }
                if (pastedText.length > 12000) {
                    answerInput.error = "Maksimal 12.000 karakter agar pemrosesan tetap ringan"
                    return@setOnClickListener
                }
                dialog.dismiss()
                summarizeResearchTemporarily(question, pastedText)
            }
        }
        dialog.show()
    }

    private fun summarizeResearchTemporarily(question: String, sourceText: String) {
        val safeQuestion = TataSafetyFilter.redactPrivateData(question)
        val safeSourceText = TataSafetyFilter.redactPrivateData(sourceText)
        temporaryResearchText = safeSourceText
        val cleaned = safeSourceText.replace(Regex("\\s+"), " ").trim()
        val sentences = Regex("(?<=[.!?])\\s+")
            .split(cleaned)
            .map { it.trim() }
            .filter { it.length >= 25 }
            .distinctBy { it.lowercase(Locale("id", "ID")) }
        val summary = when {
            sentences.isEmpty() -> cleaned.take(700)
            sentences.size <= 3 -> sentences.joinToString(" ")
            else -> sentences.take(3).joinToString(" ")
        }.let { if (it.length > 1100) it.take(1097).trimEnd() + "..." else it }
        val safeSummary = TataSafetyFilter.protectOutput(summary)
        val result = "Ringkasan awal dari teks yang Anda tempel (diproses lokal, bukan verifikasi fakta):\n$safeSummary\n\nCatatan: Tata belum memeriksa kebenaran sumber atau membandingkan sumber lain. Teks dan ringkasan ini tidak disimpan ke database."
        appendLog("Anda", "Memberikan teks hasil pencarian untuk diringkas.", persist = false)
        appendLog("Tata AI", result, persist = false)
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Ringkasan sementara")
            .setMessage("Pertanyaan: $safeQuestion\n\n$safeSummary\n\nCatatan: ini ringkasan awal berdasarkan bagian teks yang ditempel, bukan verifikasi fakta. Belum disimpan ke database.")
            .setPositiveButton("Mengerti", null)
            .setNeutralButton("Tanya isi teks") { _, _ -> showTemporaryFollowUpInput() }
            .setNegativeButton("Ajari Tata") { _, _ ->
                FullScreenMaterialAlertDialogBuilder(this)
                    .setTitle("Simpan sebagai pengetahuan?")
                    .setMessage("Tata akan membuka formulir agar Anda memeriksa dan mengedit pertanyaan serta jawaban terlebih dahulu. Tidak ada data yang disimpan sampai Anda menekan tombol Simpan.")
                    .setPositiveButton("Lanjut ke formulir") { _, _ ->
                        showKnowledgeEditor(null, safeQuestion, safeSummary)
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
            .show()
        speakAssistant("Berikut ringkasan awal dari teks yang Anda tempel. $safeSummary. Perlu diingat, saya belum memverifikasi kebenaran sumbernya dan tidak menyimpan teks ini.")
    }


    private fun showTemporaryFollowUpInput() {
        val source = temporaryResearchText
        if (source.isNullOrBlank()) {
            Toast.makeText(this, "Teks sementara sudah tidak tersedia. Tempel ulang jika ingin bertanya.", Toast.LENGTH_LONG).show()
            return
        }
        val questionInput = TextInputEditText(this).apply {
            hint = "Contoh: Apa penyebabnya? Siapa yang terlibat?"
            textSize = 14f
            minLines = 2
            maxLines = 4
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Tanya berdasarkan teks sementara")
            .setMessage("Tata mencari kalimat yang paling cocok dari teks yang tadi ditempel. Pemrosesan lokal dan tidak disimpan.")
            .setView(outlinedInput(questionInput))
            .setPositiveButton("Cari jawaban", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val question = questionInput.text.toString().trim()
                if (question.isBlank()) {
                    questionInput.error = "Tulis pertanyaan terlebih dahulu"
                    return@setOnClickListener
                }
                dialog.dismiss()
                answerFromTemporaryText(question, source)
            }
        }
        dialog.show()
    }

    private fun answerFromTemporaryText(question: String, sourceText: String) {
        val safeQuestion = TataSafetyFilter.redactPrivateData(question)
        val safeSourceText = TataSafetyFilter.redactPrivateData(sourceText)
        val stopWords = setOf("apa", "yang", "dan", "atau", "ini", "itu", "dari", "untuk", "dengan", "bagaimana", "mengapa", "kenapa", "jelaskan", "tolong", "tentang", "siapa", "kapan", "dimana", "adalah", "saya", "aku")
        val keywords = Regex("[a-zA-Z0-9]{3,}").findAll(safeQuestion.lowercase(Locale.ROOT))
            .map { it.value }.filterNot { it in stopWords }.toSet()
        val sentences = Regex("(?<=[.!?])\\s+")
            .split(safeSourceText.replace(Regex("\\s+"), " ").trim())
            .map { it.trim() }
            .filter { it.length >= 20 }
            .distinctBy { it.lowercase(Locale.ROOT) }
        val ranked = sentences.map { sentence ->
            val words = Regex("[a-zA-Z0-9]{3,}").findAll(sentence.lowercase(Locale.ROOT)).map { it.value }.toSet()
            sentence to keywords.count { it in words }
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(3)
        val answer = if (ranked.isEmpty()) {
            "Saya belum menemukan kalimat yang cocok. Coba gunakan kata yang memang muncul di teks tempelan."
        } else ranked.joinToString("\n\n") { it.first }
        val safeAnswer = TataSafetyFilter.protectOutput(answer)
        val response = TataSafetyFilter.protectOutput("$safeAnswer\n\nCatatan: ini pencarian kalimat berdasarkan kecocokan kata, bukan penalaran AI generatif atau verifikasi fakta. Teks dan pertanyaan ini hanya sementara, tidak disimpan ke database.")
        appendLog("Anda", safeQuestion, persist = false)
        appendLog("Tata AI", response, persist = false)
        FullScreenMaterialAlertDialogBuilder(this).setTitle("Jawaban dari teks tempelan").setMessage(response)
            .setPositiveButton("Tutup", null).show()
        speakAssistant(safeAnswer)
    }

    private fun buildIdentityDescription(): String {
        val packageInfo = packageManager.getPackageInfo(packageName, 0)
        val versionName = packageInfo.versionName ?: "versi belum ditentukan"
        @Suppress("DEPRECATION")
        val versionCode = if (android.os.Build.VERSION.SDK_INT >= 28) packageInfo.longVersionCode else packageInfo.versionCode.toLong()
        val capabilities = knowledgeStore.getAssistantCapabilities()
            .filter { it.enabled }
            .joinToString(" ") { it.displayName + ": " + it.description }
        val localModelStatus = if (localLlmEngine.isLoaded) {
            "Model bahasa generatif lokal sedang aktif dan dapat menjawab pertanyaan terbuka tanpa API."
        } else {
            "Percakapan dasar masih berbasis aturan dan pencocokan teks. Model generatif lokal dapat diaktifkan dari menu Model AI lokal."
        }
        return TataSafetyFilter.protectOutput("Halo, saya Tata AI. AI adalah singkatan dari Artificial Intelligence, dalam bahasa Indonesia berarti kecerdasan buatan. Saya adalah asisten digital Android yang dikembangkan dengan Kotlin. Versi aplikasi saya $versionName, kode versi $versionCode. Saya tidak memakai API AI eksternal. Kemampuan saya saat ini: $capabilities Saya juga dapat membantu perintah dasar, membaca pengetahuan yang Anda simpan dengan izin, mengelola suara, dan membaca berita RSS saat internet tersedia. Saat offline, fitur lokal tetap dapat digunakan. $localModelStatus Saya tidak memiliki perasaan seperti manusia. Saya mengenali petunjuk emosi dari kata-kata dan merespons dengan empati, tetapi tidak bisa mengetahui perasaan seseorang secara pasti. Saya tidak menyimpan pengetahuan baru tanpa izin Anda.")
    }

    private fun showAboutTata() {
        val description = buildIdentityDescription()
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Tentang Tata AI")
            .setMessage(description)
            .setPositiveButton("Kemampuan & profil") { _, _ -> showCapabilityProfileManager() }
            .setNeutralButton("Bacakan") { _, _ -> speakAssistant(description) }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showCapabilityProfileManager() {
        val capabilities = knowledgeStore.getAssistantCapabilities()
        if (capabilities.isEmpty()) {
            FullScreenMaterialAlertDialogBuilder(this).setMessage("Belum ada profil kemampuan.").setPositiveButton("Tutup", null).show()
            return
        }
        val labels = capabilities.map { it.displayName + " • v" + it.version + if (it.enabled) "" else " • Nonaktif" }.toTypedArray()
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Profil kemampuan Tata")
            .setMessage("Pilih kemampuan untuk melihat atau memperbarui keterangannya. Perubahan hanya disimpan setelah Anda menekan Simpan. Mengubah keterangan profil tidak otomatis menambah kode fungsi baru.")
            .setItems(labels) { _, which -> editCapabilityDescription(capabilities[which]) }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun editCapabilityDescription(capability: AssistantCapability) {
        val editor = TextInputEditText(this).apply {
            setText(capability.description)
            textSize = 14f
            minLines = 4
            maxLines = 8
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Ubah " + capability.displayName)
            .setMessage("Deskripsi ini menjadi bagian dari profil yang dapat Tata ceritakan. Simpan hanya jika Anda menyetujui perubahan.")
            .setView(outlinedInput(editor))
            .setPositiveButton("Simpan", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val updated = editor.text.toString().trim()
                if (updated.isBlank()) {
                    editor.error = "Deskripsi tidak boleh kosong"
                    return@setOnClickListener
                }
                runCatching { knowledgeStore.updateCapabilityDescription(capability.key, updated) }
                    .onSuccess {
                        dialog.dismiss()
                        Toast.makeText(this, "Profil kemampuan diperbarui.", Toast.LENGTH_SHORT).show()
                        showCapabilityProfileManager()
                    }
                    .onFailure { editor.error = it.message ?: "Tidak dapat menyimpan perubahan" }
            }
        }
        dialog.show()    }

    private fun openOtherAi(url: String, question: String, label: String) {
        runCatching {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Pertanyaan untuk $label", question))
        }
        Toast.makeText(this, "Pertanyaan disalin. Tempelkan di $label untuk mencari jawabannya.", Toast.LENGTH_LONG).show()
        openResearchUrl(url, label)
    }

    private fun openResearchUrl(url: String, label: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Tidak ada browser untuk membuka $label.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka $label.", Toast.LENGTH_LONG).show()
        }
    }

    private fun showNewsSourcesManager() {
        val sources = knowledgeStore.getAllNewsSources()
        val labels = sources.map { source ->
            "${source.name} • ${if (source.enabled) "Aktif" else "Nonaktif"}"
        }.toTypedArray()
        val builder = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Sumber berita Tata")
            .setItems(labels) { _, which -> showNewsSourceOptions(sources[which]) }
            .setPositiveButton("Tambah sumber", null)
            .setNegativeButton("Tutup", null)
        if (sources.isEmpty()) builder.setMessage("Belum ada sumber berita.")
        val dialog = builder.create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                showNewsSourceEditor()
            }
        }
        dialog.show()
    }

    private fun showNewsSourceOptions(source: NewsSource) {
        val actions = arrayOf(
            if (source.enabled) "Nonaktifkan sumber" else "Aktifkan sumber",
            "Hapus sumber"
        )
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle(source.name)
            .setItems(actions) { _, which ->
                if (which == 0) {
                    knowledgeStore.setNewsSourceEnabled(source.id, !source.enabled)
                    Toast.makeText(this, "Status sumber berita diperbarui.", Toast.LENGTH_SHORT).show()
                    showNewsSourcesManager()
                } else {
                    FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Hapus sumber berita?")
                        .setMessage("Sumber ${source.name} akan dihapus dari database Tata.")
                        .setPositiveButton("Hapus") { _, _ ->
                            knowledgeStore.deleteNewsSource(source.id)
                            Toast.makeText(this, "Sumber berita dihapus.", Toast.LENGTH_SHORT).show()
                            showNewsSourcesManager()
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showNewsSourceEditor() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val name = TextInputEditText(this).apply {
            hint = "Nama sumber, contoh: ANTARA"
            setSingleLine(true)
        }
        val url = TextInputEditText(this).apply {
            hint = "URL feed RSS (https://...)"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        form.addView(outlinedInput(name))
        form.addView(outlinedInput(url))
        val dialog = FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Tambah sumber berita")
            .setView(form)
            .setPositiveButton("Simpan", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val sourceName = name.text.toString().trim()
                val sourceUrl = url.text.toString().trim()
                if (sourceName.isBlank() || sourceUrl.isBlank()) {
                    Toast.makeText(this, "Nama dan URL sumber wajib diisi.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                runCatching { knowledgeStore.addNewsSource(sourceName, sourceUrl) }
                    .onSuccess {
                        dialog.dismiss()
                        Toast.makeText(this, "Sumber berita disimpan.", Toast.LENGTH_SHORT).show()
                        showNewsSourcesManager()
                    }
                    .onFailure {
                        Toast.makeText(this, "Gagal menyimpan sumber: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
            }
        }
        dialog.show()
    }

    private fun requestChatStorageConsentIfNeeded() {
        if (knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) != null) return
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Izin penyimpanan percakapan")
            .setMessage("Tata dapat menyimpan riwayat percakapan di database lokal HP agar percakapan dapat ditinjau. Riwayat tidak dikirim ke server. Apakah Anda mengizinkan penyimpanan ini?")
            .setPositiveButton("Izinkan simpan") { _, _ ->
                knowledgeStore.setSetting(KEY_CHAT_STORAGE_CONSENT, "allow")
                Toast.makeText(this, "Penyimpanan riwayat percakapan diizinkan.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Jangan simpan") { _, _ ->
                knowledgeStore.setSetting(KEY_CHAT_STORAGE_CONSENT, "deny")
                Toast.makeText(this, "Riwayat percakapan tidak akan disimpan.", Toast.LENGTH_SHORT).show()
            }
            .setCancelable(false)
            .show()
    }

    private fun showDataPrivacySettings() {
        val allowed = knowledgeStore.getSetting(KEY_CHAT_STORAGE_CONSENT) == "allow"
        val options = arrayOf(
            if (allowed) "Matikan penyimpanan riwayat percakapan" else "Izinkan penyimpanan riwayat percakapan",
            "Hapus seluruh riwayat percakapan tersimpan",
            "Hapus seluruh pengetahuan yang dipelajari"
        )
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Privasi dan data Tata")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val newValue = if (allowed) "deny" else "allow"
                        knowledgeStore.setSetting(KEY_CHAT_STORAGE_CONSENT, newValue)
                        Toast.makeText(
                            this,
                            if (newValue == "allow") "Penyimpanan riwayat diizinkan." else "Penyimpanan riwayat dimatikan.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    1 -> FullScreenMaterialAlertDialogBuilder(this)
                        .setTitle("Hapus riwayat percakapan?")
                        .setMessage("Seluruh riwayat percakapan yang tersimpan di HP ini akan dihapus. Pengetahuan Tata tidak ikut dihapus.")
                        .setPositiveButton("Ya, hapus") { _, _ ->
                            chatSessionGeneration += 1L
                            activeChatSessionId = -1L
                            chatPersistenceQueue.trySend {
                                knowledgeStore.clearChat()
                                unresolvedChatSessionIds.clear()
                            }
                            logView.removeAllViews()
                            lastUserQuestionForCorrection = ""
                            appendLog("Tata", "Riwayat percakapan telah dihapus. Percakapan baru siap dimulai.", persist = false)
                            Toast.makeText(this, "Riwayat percakapan dihapus.", Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                    2 -> showClearKnowledgeConfirmation()
                }
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showClearKnowledgeConfirmation() {
        val count = knowledgeStore.getKnowledgeCount()
        val message = if (count == 0) {
            "Saat ini belum ada pengetahuan tersimpan yang perlu dihapus."
        } else {
            "Tata akan menghapus $count data pengetahuan yang tersimpan. Riwayat percakapan, pengaturan aplikasi, dan konfigurasi sumber berita tidak ikut dihapus. Tindakan ini tidak dapat dibatalkan."
        }
        speakAssistant(message)
        FullScreenMaterialAlertDialogBuilder(this)
            .setTitle("Konfirmasi hapus seluruh pengetahuan")
            .setMessage(message)
            .setPositiveButton(if (count == 0) "Mengerti" else "Ya, hapus pengetahuan") { dialog, _ ->
                if (count > 0) {
                    val deleted = knowledgeStore.clearAllLearnedKnowledge()
                    val result = "Seluruh data pembelajaran berhasil dihapus sebanyak $deleted data, termasuk catatan Learning Lab dan revisi. Riwayat percakapan dan pengaturan tetap dipertahankan."
                    appendLog("Tata AI", result)
                    speakAssistant(result)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun copyMessage(message: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Pesan Tata AI", message))
        Toast.makeText(this, "Teks berhasil disalin.", Toast.LENGTH_SHORT).show()
    }

    private fun shareMessage(message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        startActivity(Intent.createChooser(intent, "Bagikan teks"))
    }

    /** Show message actions only after a deliberate long press, keeping the chat clean. */
    private fun showMessageActions(
        anchor: View,
        message: String,
        isAssistant: Boolean,
        canCorrect: Boolean,
        correctionQuestion: String
    ) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add("Salin").setOnMenuItemClickListener {
            copyMessage(message)
            true
        }
        popup.menu.add("Bagikan").setOnMenuItemClickListener {
            shareMessage(message)
            true
        }
        if (isAssistant) {
            popup.menu.add("Bacakan").setOnMenuItemClickListener {
                speakAssistant(message)
                true
            }
            if (canCorrect && correctionQuestion.isNotBlank()) {
                popup.menu.add("Koreksi jawaban").setOnMenuItemClickListener {
                    showLearningRecordEditor(correctionQuestion, message)
                    true
                }
            }
        }
        popup.show()
    }

    private fun appendMathSketch(spec: MathSketchParser.Spec) {
        if (!::logView.isInitialized) return
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START
            setPadding(dp(1), dp(2), dp(1), dp(8))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(10))
            background = rounded(
                MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorSurfaceContainer, Color.WHITE), 18
            )
        }
        val sketch = MathSketchView(this, spec).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(250))
            contentDescription = "Sketsa matematika " + spec.expression
        }
        card.addView(sketch)
        row.addView(card, LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * 0.97f).toInt(), -2))
        logView.addView(row)
        if (::chatScrollView.isInitialized) chatScrollView.post { chatScrollView.fullScroll(View.FOCUS_DOWN) }
    }
    private fun appendLog(speaker: String, message: String, persist: Boolean = true) {
        if (!::logView.isInitialized) return
        if (::welcomePanel.isInitialized) welcomePanel.visibility = View.GONE
        val isUser = speaker == "Anda"
        val isAssistant = speaker == "Tata AI" || speaker == "Tata"
        val normalizedMessage = MessageTextFormatter.normalizeEscapedLineBreaks(message)
        val safeMessage = if (isUser) TataSafetyFilter.redactPrivateData(normalizedMessage) else TataSafetyFilter.protectOutput(normalizedMessage)
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val userBackground = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimaryContainer, Color.LTGRAY)
        val userForeground = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnPrimaryContainer, Color.DKGRAY)
        val assistantBackground = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainer, Color.WHITE)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(dp(1), dp(5), dp(1), dp(5))
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(11), dp(14), dp(11))
            background = rounded(if (isUser) userBackground else assistantBackground, 20)
        }
        if (!isUser) {
            val label = MaterialTextView(this).apply {
                text = if (isAssistant) "Tata AI" else speaker
                textSize = 12f
                setTextColor(if (isAssistant) {
                    MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorPrimary, Color.BLUE)
                } else {
                    MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY)
                })
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, dp(5))
            }
            column.addView(label)
        }
        val correctionQuestion = lastUserQuestionForCorrection
        val body = MaterialTextView(this).apply {
            text = MessageTextFormatter.toStyledText(safeMessage)
            textSize = 15f
            setTextColor(if (isUser) userForeground else onSurface)
            setPadding(0, dp(2), 0, dp(2))
            setLineSpacing(dp(4).toFloat(), 1.02f)
            setTextIsSelectable(false)
            contentDescription = if (isUser) "Pesan Anda. Tekan dan tahan untuk tindakan." else
                "Pesan $speaker. Tekan dan tahan untuk tindakan."
            setOnLongClickListener {
                showMessageActions(this, safeMessage, isAssistant, speaker == "Tata AI", correctionQuestion)
                true
            }
        }
        val newsCards = if (isAssistant) parseNewsCards(safeMessage) else emptyList()
        if (newsCards.isNotEmpty()) {
            addNewsPresentation(column, safeMessage, newsCards)
        } else if (MathMarkupDetector.containsMath(safeMessage)) {
            val mathBody = MathMessageView(
                this,
                safeMessage,
                if (isUser) userForeground else onSurface
            ).apply {
                contentDescription = if (isUser) "Pesan Anda berisi rumus matematika." else
                    "Pesan $speaker berisi rumus matematika."
                setOnLongClickListener {
                    showMessageActions(this, safeMessage, isAssistant, speaker == "Tata AI", correctionQuestion)
                    true
                }
            }
            column.addView(mathBody, LinearLayout.LayoutParams(-1, -2))
        } else {
            column.addView(body, LinearLayout.LayoutParams(-1, -2))
        }
        if (isUser) lastUserQuestionForCorrection = safeMessage
        val maxWidth = if (isUser) 0.86f else 0.97f
        row.addView(column, LinearLayout.LayoutParams(
            (resources.displayMetrics.widthPixels * maxWidth).toInt(), -2
        ))
        logView.addView(row)
        if (persist) {
            persistChatMessagesInBackground(listOf(speaker to safeMessage))
        }
        if (::chatScrollView.isInitialized) {
            chatScrollView.post { chatScrollView.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private data class NewsDisplayCard(
        val source: String,
        val title: String,
        val description: String,
        val published: String,
        val url: String
    )

    /**
     * Converts the existing RSS/search text format into compact article cards.
     * Article URLs are kept as click targets and are never printed in the chat.
     */
    private fun parseNewsCards(message: String): List<NewsDisplayCard> {
        val cards = mutableListOf<NewsDisplayCard>()
        var source = "Sumber berita"
        var title = ""
        var description = mutableListOf<String>()
        var published = ""
        var url = ""

        fun finishArticle() {
            if (title.isNotBlank() && url.startsWith("https://")) {
                cards += NewsDisplayCard(
                    source = source,
                    title = title,
                    description = description.joinToString(" ").trim(),
                    published = published,
                    url = url
                )
            }
            title = ""
            description = mutableListOf()
            published = ""
            url = ""
        }

        message.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            val sourceMatch = Regex("^【(.+)】$").matchEntire(line)
            val titleMatch = Regex("^\\d+\\.\\s+(.+)$").matchEntire(line)
            when {
                sourceMatch != null -> {
                    finishArticle()
                    source = sourceMatch.groupValues[1].trim().ifBlank { "Sumber berita" }
                }
                titleMatch != null -> {
                    finishArticle()
                    title = titleMatch.groupValues[1].trim()
                }
                line.startsWith("Tanggal:", ignoreCase = true) -> {
                    published = line.substringAfter(":").trim()
                }
                (line.startsWith("Tautan:", ignoreCase = true) || line.startsWith("Sumber:", ignoreCase = true)) -> {
                    url = line.substringAfter(":").trim()
                }
                title.isNotBlank() && line.isNotBlank() &&
                    !line.startsWith("Berita ", true) &&
                    !line.startsWith("Hasil ", true) &&
                    !line.startsWith("Sumber:", true) -> {
                    description += line
                }
            }
        }
        finishArticle()
        return cards
    }

    private fun addNewsPresentation(
        column: LinearLayout,
        originalMessage: String,
        cards: List<NewsDisplayCard>
    ) {
        val firstArticleLine = originalMessage.lineSequence().indexOfFirst {
            Regex("^\\s*\\d+\\.\\s+").containsMatchIn(it)
        }
        val intro = if (firstArticleLine > 0) {
            originalMessage.lineSequence().take(firstArticleLine)
                .filter { it.isNotBlank() && !it.trim().startsWith("【") }
                .joinToString("\n").trim()
        } else "Berikut berita yang ditemukan."

        if (intro.isNotBlank()) {
            val introView = MaterialTextView(this).apply {
                text = intro
                textSize = 14f
                setTextColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY))
                setPadding(0, dp(2), 0, dp(10))
                setLineSpacing(dp(3).toFloat(), 1.0f)
            }
            column.addView(introView)
        }

        cards.forEach { article ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(11), dp(12), dp(11))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorSurfaceContainer, Color.WHITE))
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(1), MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY))
                }
            }
            val sourceView = MaterialTextView(this).apply {
                text = article.source
                textSize = 11f
                setTextColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorPrimary, Color.BLUE))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            card.addView(sourceView)

            val titleView = MaterialTextView(this).apply {
                text = article.title
                textSize = 15f
                setTextColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOnSurface, Color.BLACK))
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, dp(5), 0, dp(5))
                setLineSpacing(dp(2).toFloat(), 1.0f)
            }
            card.addView(titleView)

            if (article.description.isNotBlank()) {
                val descriptionView = MaterialTextView(this).apply {
                    text = article.description.take(280)
                    textSize = 13f
                    setTextColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY))
                    setLineSpacing(dp(2).toFloat(), 1.0f)
                }
                card.addView(descriptionView)
            }

            if (article.published.isNotBlank()) {
                val dateView = MaterialTextView(this).apply {
                    text = article.published
                    textSize = 11f
                    setTextColor(MaterialColors.getColor(this@MainActivity, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY))
                    setPadding(0, dp(7), 0, dp(3))
                }
                card.addView(dateView)
            }

            val readMore = MaterialButton(this).apply {
                text = "Baca selengkapnya"
                isAllCaps = false
                textSize = 13f
                setOnClickListener { openResearchUrl(article.url, "artikel berita") }
            }
            card.addView(readMore, LinearLayout.LayoutParams(-2, dp(42)))
            column.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            })
        }
    }

    private fun requestAudioPermission() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO && grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Izin mikrofon diperlukan untuk fitur Bicara.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech.setLanguage(Locale("id", "ID"))
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsReady) appendLog("Sistem", "Data suara bahasa Indonesia belum tersedia di perangkat.")
            else {
                restorePreferredVoice()
                textToSpeech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        assistantSpeaking = true
                        conversationHandler.post {
                            if (!activityDestroyed && ::listenButton.isInitialized) {
                                listenButton.setSpeaking(true)
                                if (::conversationStatusView.isInitialized) conversationStatusView.text = "TATA SEDANG BERBICARA..."
                            }
                        }
                    }
                    override fun onDone(utteranceId: String?) {
                        assistantSpeaking = false
                        conversationHandler.post {
                            if (::listenButton.isInitialized) listenButton.setSpeaking(false)
                            if (conversationModeActive) {
                                // Beri jeda singkat agar gema speaker hilang sebelum mikrofon dibuka.
                                conversationHandler.postDelayed({
                                    if (conversationModeActive && !assistantSpeaking && !activityDestroyed) startListening()
                                }, 650)
                            } else if (::conversationStatusView.isInitialized) conversationStatusView.text = "SIAP"
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        conversationHandler.post {
                            if (::listenButton.isInitialized) listenButton.setSpeaking(false)
                            if (utteranceId?.startsWith("tata-conversation-") == true &&
                                selectedVoiceNetworkMode == true && !activityDestroyed
                            ) {
                                val retryText = lastSpeechText
                                applyVoiceForConnection(false)
                                if (!retryText.isNullOrBlank()) {
                                    textToSpeech.speak(
                                        retryText,
                                        TextToSpeech.QUEUE_FLUSH,
                                        null,
                                        "tata-offline-retry-" + System.nanoTime()
                                    )
                                    return@post
                                }
                            }
                            assistantSpeaking = false
                            if (conversationModeActive && !activityDestroyed) {
                                conversationHandler.postDelayed({
                                    if (conversationModeActive && !assistantSpeaking && !activityDestroyed) startListening()
                                }, 650)
                            }
                        }
                    }
                })
            }        } else {
            appendLog("Sistem", "Text-to-Speech gagal diinisialisasi.")
        }
    }

    override fun onDestroy() {
        pendingExportPassword?.fill('\u0000')
        pendingExportPassword = null
        activityDestroyed = true
        conversationModeActive = false
        conversationHandler.removeCallbacksAndMessages(null)
        if (recognizerReady) {
            runCatching { speechRecognizer.cancel() }
            runCatching { speechRecognizer.destroy() }
            recognizerReady = false
        }
        if (::textToSpeech.isInitialized) {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
        activityScope.cancel()
        super.onDestroy()
    }

    /** Wrap every editable field in a Material 3 outlined text-field container. */
    private fun outlinedInput(input: EditText): TextInputLayout {
        val field = TextInputLayout(this).apply {
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            hint = input.hint
            setBoxCornerRadii(dp(12).toFloat(), dp(12).toFloat(), dp(12).toFloat(), dp(12).toFloat())
            addView(input, LinearLayout.LayoutParams(-1, -2))
        }
        input.hint = null
        input.background = null
        input.setPadding(dp(12), dp(12), dp(12), dp(12))
        return field
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_AUDIO = 301
        private const val REQUEST_EXPORT_JSON = 302
        private const val REQUEST_IMPORT_JSON = 303
        private const val REQUEST_IMPORT_MODEL = 304
        private const val REQUEST_EXPORT_LEARNING = 305
        private const val REQUEST_IMPORT_LEARNING = 306
        private const val REQUEST_EXPORT_TRAINING = 307
        private const val KEY_CHAT_STORAGE_CONSENT = "chat_history_consent"
        private const val PREFS_VOICE = "tata_voice_preferences"
private const val KEY_VOICE_NAME = "voice_name"
    }
}