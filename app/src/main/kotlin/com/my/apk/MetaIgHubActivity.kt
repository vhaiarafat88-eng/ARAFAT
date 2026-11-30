package com.my.apk

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MetaIgHubActivity : AppCompatActivity() {

    private var adminGuard: AdminControlManager.GuardHandle? = null

    private lateinit var tvAllWorksBanner: TextView
    private lateinit var tvAccessStatusBanner: TextView
    private lateinit var metaCard: LinearLayout
    private lateinit var tvMetaBadge: TextView
    private lateinit var btnOpenMeta: Button

    private lateinit var metaToIgCard: LinearLayout
    private lateinit var tvMetaToIgBadge: TextView
    private lateinit var btnOpenMetaToIg: Button

    private lateinit var metaAiCard: LinearLayout
    private lateinit var tvMetaAiBadge: TextView
    private lateinit var btnOpenMetaAi: Button

    private lateinit var metaCreator4Card: LinearLayout
    private lateinit var tvMetaCreator4Badge: TextView
    private lateinit var btnOpenMetaCreator4: Button

    private lateinit var metaAiPaidCard: LinearLayout
    private lateinit var tvMetaAiPaidBadge: TextView
    private lateinit var btnOpenMetaAiPaid: Button

    private lateinit var numberMetaV165Card: LinearLayout
    private lateinit var tvNumberMetaV165Badge: TextView
    private lateinit var btnOpenNumberMetaV165: Button

    private val adminStateListener: (AdminControlManager.ControlState) -> Unit = { state ->
        applyWorkStates(state)
    }

    private val paidApprovalListener: (AdminControlManager.MetaPaidApprovalRecord?) -> Unit = { _ ->
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                updatePaidAccessBanner()
                applyWorkStates(AdminControlManager.currentState)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        AdminControlManager.init(this)

        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) {
            startActivity(
                Intent(this, WorkSelectorActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            finish()
            return
        }

        val d = resources.displayMetrics.density
        val sansFont = ResourcesCompat.getFont(this, R.font.plus_jakarta_sans)
        val monoFont = ResourcesCompat.getFont(this, R.font.jetbrains_mono)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#070B14"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0C1322"))
            elevation = 0f
            outlineProvider = null
            setPadding((14 * d).toInt(), 0, (14 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (62 * d).toInt()
            )
        }

        val btnBack = Button(this).apply {
            text = "←"
            contentDescription = "Back to home workspace"
            textSize = 16f
            setTextColor(Color.parseColor("#93C5FD"))
            setBackgroundResource(R.drawable.bg_btn_blue_soft)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            minimumWidth = (48 * d).toInt()
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                (48 * d).toInt(),
                (48 * d).toInt()
            ).apply { marginEnd = (10 * d).toInt() }
            setOnClickListener { finish() }
        }
        header.addView(btnBack)

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = "META & IG"
            textSize = 16f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
        })
        titleCol.addView(TextView(this).apply {
            text = "Meta Work, Meta To Ig, Meta Ai, Meta Creator & Paid"
            textSize = 11f
            setTextColor(Color.parseColor("#34D399"))
            setTypeface(sansFont, Typeface.BOLD)
        })
        header.addView(titleCol)

        val btnSwitchHome = Button(this).apply {
            text = "⇄ Work"
            contentDescription = "Switch back to main workspace"
            textSize = 11f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            minimumWidth = (48 * d).toInt()
            minimumHeight = (48 * d).toInt()
            setPadding((12 * d).toInt(), 0, (12 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (42 * d).toInt()
            )
            setOnClickListener {
                startActivity(
                    Intent(this@MetaIgHubActivity, WorkSelectorActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
                finish()
            }
        }
        header.addView(btnSwitchHome)
        outer.addView(header)

        // Accent strip
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (3 * d).toInt()
            )
        }
        listOf("#10B981", "#3B82F6", "#F43F5E", "#EC4899").forEach { hex ->
            strip.addView(View(this).apply {
                setBackgroundColor(Color.parseColor(hex))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            })
        }
        outer.addView(strip)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((18 * d).toInt(), (24 * d).toInt(), (18 * d).toInt(), (24 * d).toInt())
        }

        tvAllWorksBanner = TextView(this).apply {
            text = "সব কাজ বর্তমানে অ্যাডমিন বন্ধ রেখেছেন।"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FDA4AF"))
            setBackgroundResource(R.drawable.bg_card_rose)
            setTypeface(sansFont, Typeface.BOLD)
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (16 * d).toInt() }
        }
        content.addView(tvAllWorksBanner)

        tvAccessStatusBanner = TextView(this).apply {
            textSize = 11.5f
            gravity = Gravity.CENTER
            setTypeface(sansFont, Typeface.BOLD)
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        content.addView(tvAccessStatusBanner)

        content.addView(TextView(this).apply {
            text = "SELECT META OR IG WORK"
            textSize = 12f
            letterSpacing = 0.08f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(monoFont, Typeface.BOLD)
            setPadding(0, 0, 0, (14 * d).toInt())
        })

        // Card 1: Work Meta
        metaCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_emerald)
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        val metaTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        metaTop.addView(TextView(this).apply {
            text = "1. Meta Work"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvMetaBadge = TextView(this).apply {
            text = "MUSE TOOLS"
            textSize = 10f
            setTextColor(Color.parseColor("#34D399"))
            setBackgroundResource(R.drawable.bg_badge_green)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        metaTop.addView(tvMetaBadge)
        metaCard.addView(metaTop)

        metaCard.addView(TextView(this).apply {
            text = "Muse Tool Premium • Manual Email • Hotmail Auto (1-10) • Auto Mail (temp-mail.io)"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        })

        btnOpenMeta = Button(this).apply {
            text = "OPEN META WORK"
            contentDescription = "Open Meta Work"
            textSize = 13f
            setTextColor(Color.parseColor("#041E15"))
            setBackgroundResource(R.drawable.bg_btn_selected_emerald)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openWorkMeta() }
        }
        metaCard.addView(btnOpenMeta)
        metaCard.setOnClickListener { openWorkMeta() }
        content.addView(metaCard)

        // Card 2: Meta To Ig
        metaToIgCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_rose)
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        val metaToIgTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        metaToIgTop.addView(TextView(this).apply {
            text = "2. Meta To Ig"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvMetaToIgBadge = TextView(this).apply {
            text = "INSTA AUTO"
            textSize = 10f
            setTextColor(Color.parseColor("#FDA4AF"))
            setBackgroundResource(R.drawable.bg_btn_rose_soft)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        metaToIgTop.addView(tvMetaToIgBadge)
        metaToIgCard.addView(metaToIgTop)

        metaToIgCard.addView(TextView(this).apply {
            text = "Arafat Insta Auto v9.0 • WebView Auto • Nuclear Clear & Full Cookie Saver"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        })

        btnOpenMetaToIg = Button(this).apply {
            text = "OPEN META TO IG"
            contentDescription = "Open Meta To Ig"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_pink)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openMetaToIg() }
        }
        metaToIgCard.addView(btnOpenMetaToIg)
        metaToIgCard.setOnClickListener { openMetaToIg() }
        content.addView(metaToIgCard)

        // Card 3: Meta Ai
        metaAiCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_violet)
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        val metaAiTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        metaAiTop.addView(TextView(this).apply {
            text = "3. Meta Ai"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvMetaAiBadge = TextView(this).apply {
            text = "META AI"
            textSize = 10f
            setTextColor(Color.parseColor("#C4B5FD"))
            setBackgroundResource(R.drawable.bg_btn_violet_soft)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        metaAiTop.addView(tvMetaAiBadge)
        metaAiCard.addView(metaAiTop)

        metaAiCard.addView(TextView(this).apply {
            text = "Parallel Meta Create (1-5) • Muse Login • FK 2FA • Mobile • Secret Key • Del Mail"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        })

        btnOpenMetaAi = Button(this).apply {
            text = "OPEN META AI"
            contentDescription = "Open Meta Ai"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_violet)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openMetaAi() }
        }
        metaAiCard.addView(btnOpenMetaAi)
        metaAiCard.setOnClickListener { openMetaAi() }
        content.addView(metaAiCard)

        // Card 4: Meta Creator
        metaCreator4Card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_blue)
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        val metaCreator4Top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        metaCreator4Top.addView(TextView(this).apply {
            text = "4. Meta Creator"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvMetaCreator4Badge = TextView(this).apply {
            text = "AUTO CREATE + 2FA"
            textSize = 10f
            setTextColor(Color.parseColor("#93C5FD"))
            setBackgroundResource(R.drawable.bg_btn_blue_soft)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        metaCreator4Top.addView(tvMetaCreator4Badge)
        metaCreator4Card.addView(metaCreator4Top)

        metaCreator4Card.addView(TextView(this).apply {
            text = "Create (1-5 Tabs) → Console Muse OTP → Muse Login → FK 2FA → Del Mail"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        })

        btnOpenMetaCreator4 = Button(this).apply {
            text = "OPEN META CREATOR"
            contentDescription = "Open Meta Creator"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openMetaCreator4() }
        }
        metaCreator4Card.addView(btnOpenMetaCreator4)
        metaCreator4Card.setOnClickListener { openMetaCreator4() }
        content.addView(metaCreator4Card)

        // Card 5: Meta Ai Paid
        metaAiPaidCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_emerald)
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        val metaAiPaidTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        metaAiPaidTop.addView(TextView(this).apply {
            text = "5. Meta Ai Paid"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvMetaAiPaidBadge = TextView(this).apply {
            text = "PAID • NEW API"
            textSize = 10f
            setTextColor(Color.parseColor("#34D399"))
            setBackgroundResource(R.drawable.bg_badge_green)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        metaAiPaidTop.addView(tvMetaAiPaidBadge)
        metaAiPaidCard.addView(metaAiPaidTop)

        metaAiPaidCard.addView(TextView(this).apply {
            text = "Meta Ai Paid (1-5 Tabs) → Forgot Reset → Meta Ai Login → FK 2FA → Del Mail"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        })

        btnOpenMetaAiPaid = Button(this).apply {
            text = "OPEN META AI PAID"
            contentDescription = "Open Meta Ai Paid"
            textSize = 13f
            setTextColor(Color.parseColor("#041E15"))
            setBackgroundResource(R.drawable.bg_btn_selected_emerald)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openMetaAiPaid() }
        }
        metaAiPaidCard.addView(btnOpenMetaAiPaid)
        metaAiPaidCard.setOnClickListener { openMetaAiPaid() }
        content.addView(metaAiPaidCard)

        // Card 6: NUMBER META V165
        numberMetaV165Card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_amber)
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        val numberMetaV165Top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        numberMetaV165Top.addView(TextView(this).apply {
            text = "6. NUMBER META V165"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvNumberMetaV165Badge = TextView(this).apply {
            text = "V165 CURL"
            textSize = 10f
            setTextColor(Color.parseColor("#FCD34D"))
            setBackgroundResource(R.drawable.bg_badge_amber)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        numberMetaV165Top.addView(tvNumberMetaV165Badge)
        numberMetaV165Card.addView(numberMetaV165Top)

        numberMetaV165Card.addView(TextView(this).apply {
            text = "Manual Full Cookie / cURL • TempMail (tempfastmail.com) → Send OTP → Confirm → Kadabra Register"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        })

        btnOpenNumberMetaV165 = Button(this).apply {
            text = "OPEN NUMBER META V165"
            contentDescription = "Open Number Meta V165"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_amber)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openNumberMetaV165() }
        }
        numberMetaV165Card.addView(btnOpenNumberMetaV165)
        numberMetaV165Card.setOnClickListener { openNumberMetaV165() }
        content.addView(numberMetaV165Card)

        content.addView(TextView(this).apply {
            text = "যেকোনো সময় Back বাটন বা '⇄ Work' দিয়ে মূল স্ক্রিনে ফিরে যেতে পারবেন।"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#94A3B8"))
            typeface = sansFont
            setBackgroundResource(R.drawable.bg_card)
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
        })

        scroll.addView(content)
        outer.addView(scroll)
        setContentView(outer)

        adminGuard = AdminControlManager.attachActivityGuard(
            activity = this,
            workKey = AdminControlManager.WORK_META_IG_ANY,
            allowSwitchWork = true
        )
        AdminControlManager.addListener(adminStateListener)
        AdminControlManager.addMetaPaidApprovalListener(paidApprovalListener)
        updatePaidAccessBanner()
    }

    override fun onResume() {
        super.onResume()
        if (Firebase.auth.currentUser != null) {
            AdminControlManager.refreshNow()
        }
        updatePaidAccessBanner()
    }

    override fun onDestroy() {
        AdminControlManager.removeListener(adminStateListener)
        AdminControlManager.removeMetaPaidApprovalListener(paidApprovalListener)
        adminGuard?.detach()
        adminGuard = null
        super.onDestroy()
    }

    private fun updatePaidAccessBanner() {
        val user = Firebase.auth.currentUser ?: return
        if (AdminControlManager.isCurrentUserAdmin()) {
            tvAccessStatusBanner.text = "👑 Admin Mode • অপশন ১-৪ ফ্রি এবং 5. Meta Ai Paid Unlimited"
            tvAccessStatusBanner.setTextColor(Color.parseColor("#34D399"))
            tvAccessStatusBanner.setBackgroundResource(R.drawable.bg_badge_green)
            tvAccessStatusBanner.visibility = View.VISIBLE
            return
        }
        val rec = AdminControlManager.currentMetaPaidApproval
        val nowMs = AdminControlManager.currentTrustedTimeMs()
        val trialRem = AdminControlManager.getRemainingTrialQuota()
        when {
            rec != null && !rec.active -> {
                tvAccessStatusBanner.text =
                    "⏸️ 5. Meta Ai Paid অ্যাডমিন Stop করেছেন • চালু করতে অ্যাডমিনকে (${AdminControlManager.ADMIN_TELEGRAM_ID}) Email দিন"
                tvAccessStatusBanner.setTextColor(Color.parseColor("#FDA4AF"))
                tvAccessStatusBanner.setBackgroundResource(R.drawable.bg_badge_rose)
            }
            rec != null && rec.isValidToRun(nowMs) -> {
                tvAccessStatusBanner.text =
                    "✅ 5. Meta Ai Paid Approved (${user.email ?: ""}) • বাকি: ${rec.remainingAccounts()}/${rec.accountLimit} • সময়: ${rec.remainingTimeLabel(nowMs)}"
                tvAccessStatusBanner.setTextColor(Color.parseColor("#34D399"))
                tvAccessStatusBanner.setBackgroundResource(R.drawable.bg_badge_green)
            }
            trialRem > 0 -> {
                tvAccessStatusBanner.text =
                    "🎁 5. Meta Ai Paid Free Trial (${user.email ?: ""}) • বাকি: $trialRem/${AdminControlManager.META_PAID_FREE_TRIAL_LIMIT} সফল অ্যাকাউন্ট (Approval লাগবে না) • বাকি ১-৪ ফ্রি"
                tvAccessStatusBanner.setTextColor(Color.parseColor("#34D399"))
                tvAccessStatusBanner.setBackgroundResource(R.drawable.bg_badge_green)
            }
            rec != null && !rec.isTimeValid(nowMs) -> {
                tvAccessStatusBanner.text =
                    "⌛ 5. Meta Ai Paid-এর মেয়াদ শেষ • অপশন ১-৪ ফ্রি • রিনিউ করতে অ্যাডমিনকে (${AdminControlManager.ADMIN_TELEGRAM_ID}) Email দিন"
                tvAccessStatusBanner.setTextColor(Color.parseColor("#FDA4AF"))
                tvAccessStatusBanner.setBackgroundResource(R.drawable.bg_badge_rose)
            }
            rec != null && rec.remainingAccounts() <= 0 -> {
                tvAccessStatusBanner.text =
                    "⛔ 5. Meta Ai Paid লিমিট শেষ (${rec.accountLimit}/${rec.accountLimit}) • রিনিউ করতে অ্যাডমিনকে বলুন"
                tvAccessStatusBanner.setTextColor(Color.parseColor("#FCD34D"))
                tvAccessStatusBanner.setBackgroundResource(R.drawable.bg_badge_amber)
            }
            else -> {
                tvAccessStatusBanner.text =
                    "🔒 5. Meta Ai Paid ফ্রি ট্রায়াল (30/30) শেষ — অ্যাপ্রুভাল নিতে আপনার Email (${user.email ?: ""}) অ্যাডমিনকে (${AdminControlManager.ADMIN_TELEGRAM_ID}) দিন • বাকি ১-৪ ফ্রি"
                tvAccessStatusBanner.setTextColor(Color.parseColor("#FCD34D"))
                tvAccessStatusBanner.setBackgroundResource(R.drawable.bg_badge_amber)
            }
        }
        tvAccessStatusBanner.visibility = View.VISIBLE
    }

    private fun applyWorkStates(state: AdminControlManager.ControlState) {
        val metaAllowed = state.isWorkAllowed(AdminControlManager.WORK_META)
        val metaToIgAllowed = state.isWorkAllowed(AdminControlManager.WORK_INSTAGRAM)
        val metaAiAllowed = state.isWorkAllowed(AdminControlManager.WORK_META_AI)
        val metaCreatorAllowed = state.isWorkAllowed(AdminControlManager.WORK_META_CREATOR)
        val metaAiPaidAllowed = state.isWorkAllowed(AdminControlManager.WORK_META_AI_PAID)
        val numberMetaV165Allowed = state.isWorkAllowed(AdminControlManager.WORK_META_IG_ANY)

        if (!state.allWorksEnabled) {
            tvAllWorksBanner.text = state.workOffMessage.ifBlank {
                "সব কাজ বর্তমানে অ্যাডমিন বন্ধ রেখেছেন।"
            }
            tvAllWorksBanner.visibility = View.VISIBLE
        } else {
            tvAllWorksBanner.visibility = View.GONE
        }

        if (metaAllowed) {
            metaCard.alpha = 1f
            tvMetaBadge.text = "MUSE TOOLS"
            tvMetaBadge.setTextColor(Color.parseColor("#34D399"))
            tvMetaBadge.setBackgroundResource(R.drawable.bg_badge_green)
            btnOpenMeta.text = "OPEN META WORK"
            btnOpenMeta.setTextColor(Color.parseColor("#041E15"))
            btnOpenMeta.setBackgroundResource(R.drawable.bg_btn_selected_emerald)
        } else {
            metaCard.alpha = 0.65f
            tvMetaBadge.text = "OFF"
            tvMetaBadge.setTextColor(Color.parseColor("#FDA4AF"))
            tvMetaBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenMeta.text = "META WORK OFF"
            btnOpenMeta.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenMeta.setBackgroundResource(R.drawable.bg_btn_unselected)
        }

        if (metaToIgAllowed) {
            metaToIgCard.alpha = 1f
            tvMetaToIgBadge.text = "INSTA AUTO"
            tvMetaToIgBadge.setTextColor(Color.parseColor("#FDA4AF"))
            tvMetaToIgBadge.setBackgroundResource(R.drawable.bg_btn_rose_soft)
            btnOpenMetaToIg.text = "OPEN META TO IG"
            btnOpenMetaToIg.setTextColor(Color.parseColor("#FFFFFF"))
            btnOpenMetaToIg.setBackgroundResource(R.drawable.bg_btn_solid_pink)
        } else {
            metaToIgCard.alpha = 0.65f
            tvMetaToIgBadge.text = "OFF"
            tvMetaToIgBadge.setTextColor(Color.parseColor("#FDA4AF"))
            tvMetaToIgBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenMetaToIg.text = "META TO IG OFF"
            btnOpenMetaToIg.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenMetaToIg.setBackgroundResource(R.drawable.bg_btn_unselected)
        }

        if (metaAiAllowed) {
            metaAiCard.alpha = 1f
            tvMetaAiBadge.text = "META AI"
            tvMetaAiBadge.setTextColor(Color.parseColor("#C4B5FD"))
            tvMetaAiBadge.setBackgroundResource(R.drawable.bg_btn_violet_soft)
            btnOpenMetaAi.text = "OPEN META AI"
            btnOpenMetaAi.setTextColor(Color.parseColor("#FFFFFF"))
            btnOpenMetaAi.setBackgroundResource(R.drawable.bg_btn_solid_violet)
        } else {
            metaAiCard.alpha = 0.65f
            tvMetaAiBadge.text = "OFF"
            tvMetaAiBadge.setTextColor(Color.parseColor("#FDA4AF"))
            tvMetaAiBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenMetaAi.text = "META AI OFF"
            btnOpenMetaAi.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenMetaAi.setBackgroundResource(R.drawable.bg_btn_unselected)
        }

        if (metaCreatorAllowed) {
            metaCreator4Card.alpha = 1f
            tvMetaCreator4Badge.text = "AUTO CREATE + 2FA"
            tvMetaCreator4Badge.setTextColor(Color.parseColor("#93C5FD"))
            tvMetaCreator4Badge.setBackgroundResource(R.drawable.bg_btn_blue_soft)
            btnOpenMetaCreator4.text = "OPEN META CREATOR"
            btnOpenMetaCreator4.setTextColor(Color.parseColor("#FFFFFF"))
            btnOpenMetaCreator4.setBackgroundResource(R.drawable.bg_btn_solid_blue)
        } else {
            metaCreator4Card.alpha = 0.65f
            tvMetaCreator4Badge.text = "OFF"
            tvMetaCreator4Badge.setTextColor(Color.parseColor("#FDA4AF"))
            tvMetaCreator4Badge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenMetaCreator4.text = "META CREATOR OFF"
            btnOpenMetaCreator4.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenMetaCreator4.setBackgroundResource(R.drawable.bg_btn_unselected)
        }

        if (metaAiPaidAllowed) {
            metaAiPaidCard.alpha = 1f
            val hasAccess = AdminControlManager.hasValidMetaPaidAccess()
            val rem = AdminControlManager.getRemainingMetaPaidQuota()
            val isStopped = AdminControlManager.isPaidApprovalStoppedByAdmin()
            val isTrial = AdminControlManager.isUsingFreeTrialForMetaPaid()
            if (AdminControlManager.isCurrentUserAdmin()) {
                tvMetaAiPaidBadge.text = "ADMIN • UNLIMITED"
                tvMetaAiPaidBadge.setTextColor(Color.parseColor("#34D399"))
                tvMetaAiPaidBadge.setBackgroundResource(R.drawable.bg_badge_green)
            } else if (isStopped) {
                tvMetaAiPaidBadge.text = "⏸️ STOPPED"
                tvMetaAiPaidBadge.setTextColor(Color.parseColor("#FDA4AF"))
                tvMetaAiPaidBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            } else if (hasAccess) {
                tvMetaAiPaidBadge.text = if (isTrial) "🎁 FREE $rem/30" else "✅ $rem LEFT"
                tvMetaAiPaidBadge.setTextColor(Color.parseColor("#34D399"))
                tvMetaAiPaidBadge.setBackgroundResource(R.drawable.bg_badge_green)
            } else {
                tvMetaAiPaidBadge.text = "🔒 APPROVAL REQ"
                tvMetaAiPaidBadge.setTextColor(Color.parseColor("#FCD34D"))
                tvMetaAiPaidBadge.setBackgroundResource(R.drawable.bg_badge_amber)
            }
            btnOpenMetaAiPaid.text = "OPEN META AI PAID"
            btnOpenMetaAiPaid.setTextColor(Color.parseColor("#041E15"))
            btnOpenMetaAiPaid.setBackgroundResource(R.drawable.bg_btn_selected_emerald)
        } else {
            metaAiPaidCard.alpha = 0.65f
            tvMetaAiPaidBadge.text = "OFF"
            tvMetaAiPaidBadge.setTextColor(Color.parseColor("#FDA4AF"))
            tvMetaAiPaidBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenMetaAiPaid.text = "META AI PAID OFF"
            btnOpenMetaAiPaid.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenMetaAiPaid.setBackgroundResource(R.drawable.bg_btn_unselected)
        }

        if (numberMetaV165Allowed) {
            numberMetaV165Card.alpha = 1f
            tvNumberMetaV165Badge.text = "V165 CURL"
            tvNumberMetaV165Badge.setTextColor(Color.parseColor("#FCD34D"))
            tvNumberMetaV165Badge.setBackgroundResource(R.drawable.bg_badge_amber)
            btnOpenNumberMetaV165.text = "OPEN NUMBER META V165"
            btnOpenNumberMetaV165.setTextColor(Color.parseColor("#FFFFFF"))
            btnOpenNumberMetaV165.setBackgroundResource(R.drawable.bg_btn_solid_amber)
        } else {
            numberMetaV165Card.alpha = 0.65f
            tvNumberMetaV165Badge.text = "OFF"
            tvNumberMetaV165Badge.setTextColor(Color.parseColor("#FDA4AF"))
            tvNumberMetaV165Badge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenNumberMetaV165.text = "NUMBER META V165 OFF"
            btnOpenNumberMetaV165.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenNumberMetaV165.setBackgroundResource(R.drawable.bg_btn_unselected)
        }
    }

    private fun openWorkMeta() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_META)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "Meta Work বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, MetaWorkActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun openMetaToIg() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_INSTAGRAM)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "Meta To Ig বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, MetaToIgActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun openMetaAi() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_META_AI)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "Meta Ai বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, MetaAiActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun openMetaCreator4() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_META_CREATOR)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "Meta Creator বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, MetaCreator4Activity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun openMetaAiPaid() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_META_AI_PAID)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "Meta Ai Paid বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, MetaAiPaidActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun openNumberMetaV165() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_META_IG_ANY)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "NUMBER META V165 বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, NumberMetaV165Activity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }
}
