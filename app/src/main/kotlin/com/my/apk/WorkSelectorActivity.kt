package com.my.apk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.text.Selection
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class WorkSelectorActivity : AppCompatActivity() {

    companion object {
        private var hasShownStartupSplash = false
    }

    private var adminGuard: AdminControlManager.GuardHandle? = null

    private lateinit var rootFrame: FrameLayout
    private lateinit var btnHeaderSignOut: Button
    private lateinit var tvHeaderSubtitle: TextView
    private lateinit var topActionsBar: LinearLayout
    private lateinit var btnHeaderChat: Button
    private lateinit var btnHeaderAdminPanel: Button

    private lateinit var authGateCard: LinearLayout
    private lateinit var btnTabSignIn: Button
    private lateinit var btnTabSignUp: Button
    private lateinit var tvAuthTitle: TextView
    private lateinit var tvAuthSubtitle: TextView
    private lateinit var nameFieldContainer: LinearLayout
    private lateinit var etAuthName: EditText
    private lateinit var etAuthEmail: EditText
    private lateinit var etAuthPassword: EditText
    private lateinit var btnToggleAuthPassword: Button
    private lateinit var tvAuthStatus: TextView
    private lateinit var btnEmailAuthSubmit: Button
    private lateinit var btnForgotPassword: Button

    private lateinit var verifyEmailGateCard: LinearLayout
    private lateinit var tvVerifyGateEmail: TextView
    private lateinit var btnVerifyGateCheck: Button
    private lateinit var btnVerifyGateResend: Button
    private lateinit var btnVerifyGateSignOut: Button

    private lateinit var workspaceContainer: LinearLayout
    private lateinit var tvFirebaseDiagBanner: TextView

    private lateinit var tvAllWorksBanner: TextView
    private lateinit var fbCard: LinearLayout
    private lateinit var tvFbBadge: TextView
    private lateinit var btnOpenFb: Button
    private lateinit var metaIgCard: LinearLayout
    private lateinit var tvMetaIgBadge: TextView
    private lateinit var tvMetaPaidSummary: TextView
    private lateinit var btnOpenMetaIg: Button

    private var isSigningIn = false
    private var isRegisterMode = false
    private var isAuthPasswordVisible = false

    private val adminStateListener: (AdminControlManager.ControlState) -> Unit = { state ->
        applyWorkStates(state)
    }

    private val paidApprovalListener: (AdminControlManager.MetaPaidApprovalRecord?) -> Unit = { _ ->
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                updateMetaPaidSummaryBadge()
            }
        }
    }

    private val firestoreErrorListener: (String?) -> Unit = { err ->
        runOnUiThread {
            if (!isFinishing && !isDestroyed && ::tvFirebaseDiagBanner.isInitialized) {
                if (err.isNullOrBlank()) {
                    tvFirebaseDiagBanner.visibility = View.GONE
                } else {
                    tvFirebaseDiagBanner.text = "⚠️ $err\n\n(ট্যাপ করে পুনরায় কানেক্ট করুন)"
                    tvFirebaseDiagBanner.visibility = View.VISIBLE
                }
            }
        }
    }

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                updateAuthUi(firebaseAuth.currentUser != null)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        AdminControlManager.init(this)

        val d = resources.displayMetrics.density
        val sansFont = ResourcesCompat.getFont(this, R.font.plus_jakarta_sans)
        val monoFont = ResourcesCompat.getFont(this, R.font.jetbrains_mono)

        rootFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#070B14"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#070B14"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0C1322"))
            elevation = 0f
            outlineProvider = null
            setPadding((16 * d).toInt(), 0, (16 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (64 * d).toInt()
            )
        }
        header.addView(View(this).apply {
            setBackgroundResource(R.drawable.bg_dot_blue)
            layoutParams = LinearLayout.LayoutParams((4 * d).toInt(), (26 * d).toInt()).apply {
                marginEnd = (10 * d).toInt()
            }
        })
        val headerCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerCol.addView(TextView(this).apply {
            text = "SMART EARNING Z"
            textSize = 17f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
        })
        tvHeaderSubtitle = TextView(this).apply {
            text = "Select Work Mode"
            textSize = 11f
            setTextColor(Color.parseColor("#60A5FA"))
            setTypeface(sansFont, Typeface.BOLD)
        }
        headerCol.addView(tvHeaderSubtitle)
        header.addView(headerCol)

        btnHeaderSignOut = Button(this).apply {
            text = "Sign Out"
            contentDescription = "Sign out of account"
            textSize = 11f
            setTextColor(Color.parseColor("#FDA4AF"))
            setBackgroundResource(R.drawable.bg_badge_rose)
            setTypeface(monoFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            minWidth = (48 * d).toInt()
            setPadding((12 * d).toInt(), 0, (12 * d).toInt(), 0)
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (48 * d).toInt()
            )
            setOnClickListener { handleSignOutClick() }
        }
        header.addView(btnHeaderSignOut)
        outer.addView(header)

        // 4-color accent strip (crisp 2dp hairline)
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (2 * d).toInt()
            )
        }
        listOf("#3B82F6", "#10B981", "#8B5CF6", "#F59E0B").forEach { hex ->
            strip.addView(View(this).apply {
                setBackgroundColor(Color.parseColor(hex))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            })
        }
        outer.addView(strip)

        // Top quick-action bar: AI Chat + Admin Panel (verified admin Gmail only)
        topActionsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0A101E"))
            elevation = 0f
            outlineProvider = null
            setPadding((14 * d).toInt(), (8 * d).toInt(), (14 * d).toInt(), (8 * d).toInt())
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        btnHeaderChat = Button(this).apply {
            text = "💬 AI Chat"
            contentDescription = "Open Gemini AI Chat"
            textSize = 12f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f)
            setOnClickListener { openAiChat() }
        }
        topActionsBar.addView(btnHeaderChat)

        btnHeaderAdminPanel = Button(this).apply {
            text = "🛡️ Admin Panel"
            contentDescription = "Open Admin Panel"
            textSize = 12f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_violet)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
                marginStart = (10 * d).toInt()
            }
            setOnClickListener { openAdminPanel() }
        }
        topActionsBar.addView(btnHeaderAdminPanel)
        outer.addView(topActionsBar)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((18 * d).toInt(), (24 * d).toInt(), (18 * d).toInt(), (24 * d).toInt())
        }

        // Email & Password Auth Gate Card (shown only when unauthenticated)
        authGateCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_card_blue)
            elevation = 0f
            outlineProvider = null
            setPadding((20 * d).toInt(), (24 * d).toInt(), (20 * d).toInt(), (24 * d).toInt())
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        authGateCard.addView(TextView(this).apply {
            text = "EMAIL & PASSWORD ACCESS"
            textSize = 11f
            setTextColor(Color.parseColor("#93C5FD"))
            setBackgroundResource(R.drawable.bg_btn_blue_soft)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((14 * d).toInt(), (6 * d).toInt(), (14 * d).toInt(), (6 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        })
        tvAuthTitle = TextView(this).apply {
            text = "অ্যাপ ব্যবহার করতে লগইন করুন"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * d).toInt() }
        }
        authGateCard.addView(tvAuthTitle)

        tvAuthSubtitle = TextView(this).apply {
            text = "আপনার Email ও Password দিয়ে লগইন করুন অথবা @gmail.com দিয়ে নতুন অ্যাকাউন্ট তৈরি করুন।"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (16 * d).toInt() }
        }
        authGateCard.addView(tvAuthSubtitle)

        val modeTabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        btnTabSignIn = Button(this).apply {
            text = "Sign In"
            contentDescription = "Switch to Sign In"
            textSize = 13f
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
                marginEnd = (6 * d).toInt()
            }
            setOnClickListener { setAuthMode(register = false) }
        }
        btnTabSignUp = Button(this).apply {
            text = "Create Account"
            contentDescription = "Switch to Create Account"
            textSize = 13f
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
                marginStart = (6 * d).toInt()
            }
            setOnClickListener { setAuthMode(register = true) }
        }
        modeTabRow.addView(btnTabSignIn)
        modeTabRow.addView(btnTabSignUp)
        authGateCard.addView(modeTabRow)

        nameFieldContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (10 * d).toInt() }
        }
        nameFieldContainer.addView(TextView(this).apply {
            text = "FULL NAME"
            textSize = 10.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(monoFont, Typeface.BOLD)
            setPadding(0, 0, 0, (4 * d).toInt())
        })
        etAuthName = EditText(this).apply {
            hint = "আপনার নাম লিখুন"
            contentDescription = "Full Name"
            setBackgroundResource(R.drawable.bg_input_surface)
            setTextColor(Color.parseColor("#FFFFFF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 14f
            typeface = sansFont
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            filters = arrayOf(InputFilter.LengthFilter(80))
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
        }
        nameFieldContainer.addView(etAuthName)
        authGateCard.addView(nameFieldContainer)

        authGateCard.addView(TextView(this).apply {
            text = "EMAIL ADDRESS"
            textSize = 10.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(monoFont, Typeface.BOLD)
            setPadding(0, 0, 0, (4 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        })
        etAuthEmail = EditText(this).apply {
            hint = "example@gmail.com"
            contentDescription = "Email Address"
            setBackgroundResource(R.drawable.bg_input_surface)
            setTextColor(Color.parseColor("#FFFFFF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 14f
            typeface = sansFont
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            imeOptions = EditorInfo.IME_ACTION_NEXT
            filters = arrayOf(InputFilter.LengthFilter(254))
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            ).apply { bottomMargin = (10 * d).toInt() }
        }
        authGateCard.addView(etAuthEmail)

        authGateCard.addView(TextView(this).apply {
            text = "PASSWORD"
            textSize = 10.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(monoFont, Typeface.BOLD)
            setPadding(0, 0, 0, (4 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        })
        val passwordRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        etAuthPassword = EditText(this).apply {
            hint = "••••••••"
            contentDescription = "Password"
            setBackgroundResource(R.drawable.bg_input_surface)
            setTextColor(Color.parseColor("#FFFFFF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 14f
            typeface = sansFont
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
            filters = arrayOf(InputFilter.LengthFilter(128))
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(0, (50 * d).toInt(), 1f).apply {
                marginEnd = (8 * d).toInt()
            }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    handleEmailAuthSubmit()
                    true
                } else {
                    false
                }
            }
        }
        passwordRow.addView(etAuthPassword)

        btnToggleAuthPassword = Button(this).apply {
            text = "SHOW"
            contentDescription = "Toggle password visibility"
            textSize = 11f
            setTextColor(Color.parseColor("#CBD5E1"))
            setBackgroundResource(R.drawable.bg_btn_unselected)
            setTypeface(monoFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            minWidth = (68 * d).toInt()
            setPadding((10 * d).toInt(), 0, (10 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (50 * d).toInt()
            )
            setOnClickListener { toggleAuthPasswordVisibility() }
        }
        passwordRow.addView(btnToggleAuthPassword)
        authGateCard.addView(passwordRow)

        tvAuthStatus = TextView(this).apply {
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FDA4AF"))
            typeface = sansFont
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        authGateCard.addView(tvAuthStatus)

        btnEmailAuthSubmit = Button(this).apply {
            text = "Sign In"
            contentDescription = "Sign In with Email and Password"
            textSize = 14f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (52 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (52 * d).toInt()
            )
            setOnClickListener { handleEmailAuthSubmit() }
        }
        authGateCard.addView(btnEmailAuthSubmit)

        btnForgotPassword = Button(this).apply {
            text = "Forgot Password?"
            contentDescription = "Send password reset email"
            textSize = 12f
            setTextColor(Color.parseColor("#93C5FD"))
            setBackgroundResource(R.drawable.bg_btn_unselected)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            ).apply { topMargin = (10 * d).toInt() }
            setOnClickListener { handleForgotPassword() }
        }
        authGateCard.addView(btnForgotPassword)
        content.addView(authGateCard)
        setAuthMode(register = false)

        // Email Verification Gate Card (shown when signed up / logged in with unverified email)
        verifyEmailGateCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_card_amber)
            elevation = 0f
            outlineProvider = null
            setPadding((20 * d).toInt(), (24 * d).toInt(), (20 * d).toInt(), (24 * d).toInt())
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        verifyEmailGateCard.addView(TextView(this).apply {
            text = "EMAIL VERIFICATION REQUIRED"
            textSize = 11f
            setTextColor(Color.parseColor("#FCD34D"))
            setBackgroundResource(R.drawable.bg_badge_amber)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((14 * d).toInt(), (6 * d).toInt(), (14 * d).toInt(), (6 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        })
        verifyEmailGateCard.addView(TextView(this).apply {
            text = "আপনার Gmail ভেরিফাই করুন"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * d).toInt() }
        })
        tvVerifyGateEmail = TextView(this).apply {
            text = "Sign Up করার সময় আপনার Gmail ইনবক্স/স্প্যাম ফোল্ডারে একটি ভেরিফিকেশন লিংক পাঠানো হয়েছে। লিংকে ক্লিক করে নিচের বাটনে চাপ দিন।"
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FDE68A"))
            typeface = sansFont
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (16 * d).toInt() }
        }
        verifyEmailGateCard.addView(tvVerifyGateEmail)

        btnVerifyGateCheck = Button(this).apply {
            text = "✓ ভেরিফাই চেক করুন (Continue)"
            contentDescription = "Check email verification status"
            textSize = 13.5f
            setTextColor(Color.parseColor("#041E15"))
            setBackgroundResource(R.drawable.bg_btn_selected_emerald)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            ).apply { bottomMargin = (10 * d).toInt() }
            setOnClickListener { handleRefreshVerification() }
        }
        verifyEmailGateCard.addView(btnVerifyGateCheck)

        btnVerifyGateResend = Button(this).apply {
            text = "↻ ভেরিফিকেশন লিংক পুনরায় পাঠান"
            contentDescription = "Resend email verification link"
            textSize = 12.5f
            setTextColor(Color.parseColor("#1C1300"))
            setBackgroundResource(R.drawable.bg_btn_solid_amber)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            ).apply { bottomMargin = (10 * d).toInt() }
            setOnClickListener { handleResendVerification() }
        }
        verifyEmailGateCard.addView(btnVerifyGateResend)

        btnVerifyGateSignOut = Button(this).apply {
            text = "Sign Out / অন্য অ্যাকাউন্ট"
            contentDescription = "Sign out to switch account"
            textSize = 12f
            setTextColor(Color.parseColor("#FDA4AF"))
            setBackgroundResource(R.drawable.bg_badge_rose)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            )
            setOnClickListener { handleSignOutClick() }
        }
        verifyEmailGateCard.addView(btnVerifyGateSignOut)
        content.addView(verifyEmailGateCard)

        // Authenticated + Verified Workspace Container
        workspaceContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        tvFirebaseDiagBanner = TextView(this).apply {
            textSize = 11.5f
            setTextColor(Color.parseColor("#FDA4AF"))
            setBackgroundResource(R.drawable.bg_card_rose)
            setTypeface(sansFont, Typeface.BOLD)
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
            visibility = View.GONE
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
            setOnClickListener {
                AdminControlManager.restartFirestoreListeners(this@WorkSelectorActivity)
                Toast.makeText(this@WorkSelectorActivity, "Firestore পুনরায় কানেক্ট করা হচ্ছে...", Toast.LENGTH_SHORT).show()
            }
        }
        workspaceContainer.addView(tvFirebaseDiagBanner)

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
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        workspaceContainer.addView(tvAllWorksBanner)

        workspaceContainer.addView(TextView(this).apply {
            text = "CHOOSE WORKSPACE"
            textSize = 12f
            letterSpacing = 0.08f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(monoFont, Typeface.BOLD)
            setPadding(0, 0, 0, (14 * d).toInt())
        })

        // Option 1: Work Facebook
        fbCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_blue)
            elevation = 0f
            outlineProvider = null
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (16 * d).toInt() }
        }
        val fbTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fbTop.addView(TextView(this).apply {
            text = "1. Work Facebook"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvFbBadge = TextView(this).apply {
            text = "FB SUITE"
            textSize = 10f
            setTextColor(Color.parseColor("#93C5FD"))
            setBackgroundResource(R.drawable.bg_btn_blue_soft)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        fbTop.addView(tvFbBadge)
        fbCard.addView(fbTop)

        fbCard.addView(TextView(this).apply {
            text = "OLD FACEBOOK & NEW FACEBOOK • Free FB Suite • Live Range • OTP Watcher"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        })

        btnOpenFb = Button(this).apply {
            text = "OPEN WORK FACEBOOK"
            contentDescription = "Open Work Facebook"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openWorkFacebook() }
        }
        fbCard.addView(btnOpenFb)
        fbCard.setOnClickListener { openWorkFacebook() }
        workspaceContainer.addView(fbCard)

        // Option 2: META & IG
        metaIgCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_emerald)
            elevation = 0f
            outlineProvider = null
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        val metaIgTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        metaIgTop.addView(TextView(this).apply {
            text = "2. META & IG"
            textSize = 18f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvMetaIgBadge = TextView(this).apply {
            text = "META • IG"
            textSize = 10f
            setTextColor(Color.parseColor("#34D399"))
            setBackgroundResource(R.drawable.bg_badge_green)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        }
        metaIgTop.addView(tvMetaIgBadge)
        metaIgCard.addView(metaIgTop)

        metaIgCard.addView(TextView(this).apply {
            text = "Meta Work • Meta To Ig • Meta Ai • Meta Creator • 5. Meta Ai Paid"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (8 * d).toInt())
        })

        tvMetaPaidSummary = TextView(this).apply {
            text = "🔑 5. Meta Ai Paid: Checking..."
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
            typeface = monoFont
            setPadding(0, 0, 0, (12 * d).toInt())
        }
        metaIgCard.addView(tvMetaPaidSummary)

        btnOpenMetaIg = Button(this).apply {
            text = "OPEN META & IG"
            contentDescription = "Open META and IG workspace"
            textSize = 13f
            setTextColor(Color.parseColor("#041E15"))
            setBackgroundResource(R.drawable.bg_btn_selected_emerald)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (50 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (50 * d).toInt()
            )
            setOnClickListener { openMetaIgHub() }
        }
        metaIgCard.addView(btnOpenMetaIg)
        metaIgCard.setOnClickListener { openMetaIgHub() }
        workspaceContainer.addView(metaIgCard)

        workspaceContainer.addView(TextView(this).apply {
            text = "ভেতরে থাকা '⇄ Work' বাটনে ট্যাপ করে যেকোনো সময় কাজ পরিবর্তন করতে পারবেন।"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#94A3B8"))
            typeface = sansFont
            setBackgroundResource(R.drawable.bg_card)
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
        })

        content.addView(workspaceContainer)

        scroll.addView(content)
        outer.addView(scroll)
        rootFrame.addView(outer)
        setContentView(rootFrame)

        if (!hasShownStartupSplash) {
            hasShownStartupSplash = true
            playStartupSplashOverlay(d, sansFont, monoFont)
        }

        adminGuard = AdminControlManager.attachActivityGuard(
            activity = this,
            workKey = null,
            allowSwitchWork = false
        )
        AdminControlManager.addListener(adminStateListener)
        AdminControlManager.addMetaPaidApprovalListener(paidApprovalListener)
        AdminControlManager.addFirestoreErrorListener(firestoreErrorListener)
        Firebase.auth.addAuthStateListener(authStateListener)
        updateAuthUi(Firebase.auth.currentUser != null)
        requestNotificationPermissionIfNeeded()
    }

    private fun playStartupSplashOverlay(d: Float, sansFont: Typeface?, monoFont: Typeface?) {
        val splashOverlay = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#070B14"))
            isClickable = true
            isFocusable = true
            elevation = 0f
            outlineProvider = null
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val centerCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        val zBadge = TextView(this).apply {
            text = "Z"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            elevation = 0f
            outlineProvider = null
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#2563EB"), Color.parseColor("#10B981"))
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f * d
            }
            alpha = 0f
            scaleX = 0.72f
            scaleY = 0.72f
            layoutParams = LinearLayout.LayoutParams((74 * d).toInt(), (74 * d).toInt()).apply {
                bottomMargin = (18 * d).toInt()
            }
        }
        centerCol.addView(zBadge)

        val titleView = TextView(this).apply {
            text = "SMART EARNING Z"
            textSize = 24f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#F8FAFC"))
            setTypeface(sansFont, Typeface.BOLD)
            alpha = 0f
            translationY = 18f * d
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * d).toInt() }
        }
        centerCol.addView(titleView)

        val subView = TextView(this).apply {
            text = "PRO AUTOMATION SUITE"
            textSize = 11f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#34D399"))
            setTypeface(monoFont, Typeface.BOLD)
            alpha = 0f
            translationY = 12f * d
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        centerCol.addView(subView)

        val accentBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            scaleX = 0f
            alpha = 0f
            layoutParams = LinearLayout.LayoutParams((168 * d).toInt(), (3 * d).toInt())
        }
        listOf("#3B82F6", "#10B981", "#8B5CF6", "#F59E0B").forEach { hex ->
            accentBar.addView(View(this).apply {
                setBackgroundColor(Color.parseColor(hex))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            })
        }
        centerCol.addView(accentBar)

        splashOverlay.addView(centerCol)
        rootFrame.addView(splashOverlay)

        val interp = DecelerateInterpolator(1.6f)
        zBadge.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(420L)
            .setInterpolator(interp)
            .start()

        titleView.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(140L)
            .setDuration(420L)
            .setInterpolator(interp)
            .start()

        subView.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(240L)
            .setDuration(380L)
            .setInterpolator(interp)
            .start()

        accentBar.animate()
            .alpha(1f)
            .scaleX(1f)
            .setStartDelay(300L)
            .setDuration(420L)
            .setInterpolator(interp)
            .start()

        splashOverlay.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            splashOverlay.animate()
                .alpha(0f)
                .setDuration(260L)
                .withEndAction {
                    try {
                        rootFrame.removeView(splashOverlay)
                    } catch (_: Exception) {
                    }
                }
                .start()
        }, 1150L)
    }

    override fun onResume() {
        super.onResume()
        if (Firebase.auth.currentUser != null) {
            AdminControlManager.refreshNow()
        }
    }

    override fun onDestroy() {
        Firebase.auth.removeAuthStateListener(authStateListener)
        AdminControlManager.removeListener(adminStateListener)
        AdminControlManager.removeMetaPaidApprovalListener(paidApprovalListener)
        AdminControlManager.removeFirestoreErrorListener(firestoreErrorListener)
        adminGuard?.detach()
        adminGuard = null
        super.onDestroy()
    }

    private fun setAuthMode(register: Boolean) {
        isRegisterMode = register
        tvAuthStatus.visibility = View.GONE
        nameFieldContainer.visibility = if (register) View.VISIBLE else View.GONE
        btnForgotPassword.visibility = if (register) View.GONE else View.VISIBLE

        if (register) {
            btnTabSignUp.setBackgroundResource(R.drawable.bg_btn_selected_emerald)
            btnTabSignUp.setTextColor(Color.parseColor("#041E15"))
            btnTabSignIn.setBackgroundResource(R.drawable.bg_btn_unselected)
            btnTabSignIn.setTextColor(Color.parseColor("#CBD5E1"))
            etAuthEmail.hint = "example@gmail.com (Only @gmail.com)"
            tvAuthTitle.text = "নতুন অ্যাকাউন্ট তৈরি করুন"
            tvAuthSubtitle.text = "শুধুমাত্র @gmail.com দিয়ে Sign Up করা যাবে। সাইন আপের পর ইমেইলে ভেরিফিকেশন লিংক যাবে।"
            if (!isSigningIn) btnEmailAuthSubmit.text = "Create Account"
        } else {
            btnTabSignIn.setBackgroundResource(R.drawable.bg_btn_solid_blue)
            btnTabSignIn.setTextColor(Color.parseColor("#FFFFFF"))
            btnTabSignUp.setBackgroundResource(R.drawable.bg_btn_unselected)
            btnTabSignUp.setTextColor(Color.parseColor("#CBD5E1"))
            etAuthEmail.hint = "example@gmail.com"
            tvAuthTitle.text = "অ্যাপ ব্যবহার করতে লগইন করুন"
            tvAuthSubtitle.text = "আপনার Email ও Password দিয়ে সরাসরি লগইন করুন।"
            if (!isSigningIn) btnEmailAuthSubmit.text = "Sign In"
        }
    }

    private fun toggleAuthPasswordVisibility() {
        isAuthPasswordVisible = !isAuthPasswordVisible
        val pos = etAuthPassword.selectionStart.coerceAtLeast(0)
        etAuthPassword.inputType = if (isAuthPasswordVisible) {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        } else {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        Selection.setSelection(etAuthPassword.text, pos.coerceAtMost(etAuthPassword.text.length))
        btnToggleAuthPassword.text = if (isAuthPasswordVisible) "HIDE" else "SHOW"
    }

    private fun updateAuthUi(isAuthenticated: Boolean) {
        val user = Firebase.auth.currentUser
        if (isAuthenticated && user != null) {
            authGateCard.visibility = View.GONE
            btnHeaderSignOut.visibility = View.VISIBLE
            tvAuthStatus.visibility = View.GONE
            btnEmailAuthSubmit.isEnabled = true
            btnEmailAuthSubmit.text = if (isRegisterMode) "Create Account" else "Sign In"

            if (!user.isEmailVerified) {
                verifyEmailGateCard.visibility = View.VISIBLE
                workspaceContainer.visibility = View.GONE
                topActionsBar.visibility = View.GONE
                btnHeaderAdminPanel.visibility = View.GONE
                val userEmail = user.email?.takeIf { it.isNotBlank() } ?: "আপনার Email"
                tvHeaderSubtitle.text = "Email Verification Pending"
                tvVerifyGateEmail.text =
                    "$userEmail-এ Sign Up করার সময় একটি ভেরিফিকেশন লিংক পাঠানো হয়েছে। Gmail চেক করে লিংকে ক্লিক করুন, তারপর '✓ ভেরিফাই চেক করুন' বাটনে চাপ দিন।"
            } else {
                verifyEmailGateCard.visibility = View.GONE
                workspaceContainer.visibility = View.VISIBLE
                topActionsBar.visibility = View.VISIBLE
                btnHeaderAdminPanel.visibility =
                    if (AdminControlManager.isCurrentUserAdmin()) View.VISIBLE else View.GONE
                tvHeaderSubtitle.text = user.email?.takeIf { it.isNotBlank() } ?: "Select Work Mode"
                applyWorkStates(AdminControlManager.currentState)
                updateMetaPaidSummaryBadge()
            }
        } else {
            workspaceContainer.visibility = View.GONE
            verifyEmailGateCard.visibility = View.GONE
            authGateCard.visibility = View.VISIBLE
            btnHeaderSignOut.visibility = View.GONE
            topActionsBar.visibility = View.GONE
            btnHeaderAdminPanel.visibility = View.GONE
            tvHeaderSubtitle.text = "Sign-In Required"
            if (!isSigningIn) {
                btnEmailAuthSubmit.isEnabled = true
                btnEmailAuthSubmit.text = if (isRegisterMode) "Create Account" else "Sign In"
            }
        }
    }

    private fun updateMetaPaidSummaryBadge() {
        if (!::tvMetaPaidSummary.isInitialized) return
        val user = Firebase.auth.currentUser ?: return
        if (AdminControlManager.isCurrentUserAdmin()) {
            tvMetaPaidSummary.text = "👑 Admin Mode • 5. Meta Ai Paid Unlimited"
            tvMetaPaidSummary.setTextColor(Color.parseColor("#34D399"))
            return
        }
        val rec = AdminControlManager.currentMetaPaidApproval
        val nowMs = AdminControlManager.currentTrustedTimeMs()
        val trialRem = AdminControlManager.getRemainingTrialQuota()
        when {
            rec != null && !rec.active -> {
                tvMetaPaidSummary.text =
                    "⏸️ 5. Meta Ai Paid Stop করা আছে (${user.email ?: ""}) • অ্যাডমিনের সাথে যোগাযোগ করুন"
                tvMetaPaidSummary.setTextColor(Color.parseColor("#FDA4AF"))
            }
            rec != null && rec.isValidToRun(nowMs) -> {
                tvMetaPaidSummary.text =
                    "✅ 5. Meta Ai Paid Approved • বাকি: ${rec.remainingAccounts()}/${rec.accountLimit} • ${rec.remainingTimeLabel(nowMs)}"
                tvMetaPaidSummary.setTextColor(Color.parseColor("#34D399"))
            }
            trialRem > 0 -> {
                tvMetaPaidSummary.text =
                    "🎁 5. Meta Ai Paid Free Trial • বাকি: $trialRem/${AdminControlManager.META_PAID_FREE_TRIAL_LIMIT} অ্যাকাউন্ট (Approval ছাড়াই)"
                tvMetaPaidSummary.setTextColor(Color.parseColor("#34D399"))
            }
            rec != null && !rec.isTimeValid(nowMs) -> {
                tvMetaPaidSummary.text =
                    "⌛ 5. Meta Ai Paid মেয়াদ শেষ • অ্যাডমিনের কাছে রিনিউ নিন"
                tvMetaPaidSummary.setTextColor(Color.parseColor("#FDA4AF"))
            }
            rec != null && rec.remainingAccounts() <= 0 -> {
                tvMetaPaidSummary.text =
                    "⛔ 5. Meta Ai Paid লিমিট শেষ (${rec.accountLimit}/${rec.accountLimit}) • রিনিউ নিন"
                tvMetaPaidSummary.setTextColor(Color.parseColor("#FBBF24"))
            }
            else -> {
                tvMetaPaidSummary.text =
                    "🔒 5. Meta Ai Paid Free Trial (30/30) শেষ (${user.email ?: ""}) • Admin Approval নিন"
                tvMetaPaidSummary.setTextColor(Color.parseColor("#FBBF24"))
            }
        }
    }

    private fun handleEmailAuthSubmit() {
        if (isSigningIn) return
        val email = etAuthEmail.text.toString()
        val password = etAuthPassword.text.toString()

        isSigningIn = true
        tvAuthStatus.visibility = View.GONE
        btnEmailAuthSubmit.isEnabled = false

        if (isRegisterMode) {
            btnEmailAuthSubmit.text = "Creating Account..."
            EmailAuthHelper.signUpWithEmail(
                rawName = etAuthName.text.toString(),
                rawEmail = email,
                password = password,
                scope = lifecycleScope,
                onAuthSuccess = { verificationSent ->
                    isSigningIn = false
                    updateAuthUi(true)
                    AdminControlManager.syncCurrentUserNow(this)
                    AdminControlManager.refreshNow()
                    if (verificationSent) {
                        Toast.makeText(
                            this,
                            "অ্যাকাউন্ট তৈরি হয়েছে! আপনার Gmail ইনবক্সে ভেরিফিকেশন লিংক পাঠানো হয়েছে।",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onAuthError = { errorMsg ->
                    isSigningIn = false
                    btnEmailAuthSubmit.isEnabled = true
                    btnEmailAuthSubmit.text = "Create Account"
                    tvAuthStatus.setTextColor(Color.parseColor("#FDA4AF"))
                    tvAuthStatus.text = errorMsg
                    tvAuthStatus.visibility = View.VISIBLE
                }
            )
        } else {
            btnEmailAuthSubmit.text = "Signing in..."
            EmailAuthHelper.signInWithEmail(
                rawEmail = email,
                password = password,
                scope = lifecycleScope,
                onAuthSuccess = {
                    isSigningIn = false
                    updateAuthUi(true)
                    AdminControlManager.syncCurrentUserNow(this)
                    AdminControlManager.refreshNow()
                },
                onAuthError = { errorMsg ->
                    isSigningIn = false
                    btnEmailAuthSubmit.isEnabled = true
                    btnEmailAuthSubmit.text = "Sign In"
                    tvAuthStatus.setTextColor(Color.parseColor("#FDA4AF"))
                    tvAuthStatus.text = errorMsg
                    tvAuthStatus.visibility = View.VISIBLE
                }
            )
        }
    }

    private fun handleForgotPassword() {
        if (isSigningIn) return
        tvAuthStatus.visibility = View.GONE
        btnForgotPassword.isEnabled = false
        EmailAuthHelper.sendPasswordReset(
            rawEmail = etAuthEmail.text.toString(),
            scope = lifecycleScope,
            onSent = {
                btnForgotPassword.isEnabled = true
                tvAuthStatus.setTextColor(Color.parseColor("#34D399"))
                tvAuthStatus.text = "Password রিসেট লিংক আপনার Email-এ পাঠানো হয়েছে।"
                tvAuthStatus.visibility = View.VISIBLE
            },
            onError = { errorMsg ->
                btnForgotPassword.isEnabled = true
                tvAuthStatus.setTextColor(Color.parseColor("#FDA4AF"))
                tvAuthStatus.text = errorMsg
                tvAuthStatus.visibility = View.VISIBLE
            }
        )
    }

    private fun handleResendVerification() {
        btnVerifyGateResend.isEnabled = false
        EmailAuthHelper.resendVerificationEmail(
            scope = lifecycleScope,
            onSent = {
                btnVerifyGateResend.isEnabled = true
                Toast.makeText(
                    this,
                    "ভেরিফিকেশন লিংক পাঠানো হয়েছে। Gmail ইনবক্স/স্প্যাম চেক করে Refresh চাপুন।",
                    Toast.LENGTH_LONG
                ).show()
            },
            onError = { err ->
                btnVerifyGateResend.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun handleRefreshVerification() {
        btnVerifyGateCheck.isEnabled = false
        EmailAuthHelper.reloadCurrentUser(
            scope = lifecycleScope,
            onReloaded = { verified ->
                btnVerifyGateCheck.isEnabled = true
                updateAuthUi(Firebase.auth.currentUser != null)
                if (verified) {
                    Toast.makeText(this, "✅ Gmail ভেরিফাই সম্পন্ন! অ্যাপ আনলক হয়েছে।", Toast.LENGTH_SHORT).show()
                    AdminControlManager.restartFirestoreListeners(this)
                    AdminControlManager.syncCurrentUserNow(this)
                } else {
                    Toast.makeText(this, "এখনো ভেরিফাই হয়নি। Gmail-এর লিংকে ক্লিক করে আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show()
                }
            },
            onError = { err ->
                btnVerifyGateCheck.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun handleSignOutClick() {
        btnHeaderSignOut.isEnabled = false
        EmailAuthHelper.signOut(
            scope = lifecycleScope,
            onSignOutComplete = {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        btnHeaderSignOut.isEnabled = true
                        etAuthPassword.setText("")
                        updateAuthUi(false)
                    }
                }
            }
        )
    }

    private fun openAiChat() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        startActivity(
            Intent(this, AiChatActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun openAdminPanel() {
        if (!AdminControlManager.isCurrentUserAdmin()) return
        startActivity(
            Intent(this, AdminPanelActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    9101
                )
            }
        }
    }

    private fun applyWorkStates(state: AdminControlManager.ControlState) {
        val fbAllowed = state.isWorkAllowed(AdminControlManager.WORK_FACEBOOK)
        val metaIgAllowed = state.isWorkAllowed(AdminControlManager.WORK_META_IG_ANY)

        if (!state.allWorksEnabled) {
            tvAllWorksBanner.text = state.workOffMessage.ifBlank {
                "সব কাজ বর্তমানে অ্যাডমিন বন্ধ রেখেছেন।"
            }
            tvAllWorksBanner.visibility = View.VISIBLE
        } else {
            tvAllWorksBanner.visibility = View.GONE
        }

        if (fbAllowed) {
            fbCard.alpha = 1f
            tvFbBadge.text = "FB SUITE"
            tvFbBadge.setTextColor(Color.parseColor("#93C5FD"))
            tvFbBadge.setBackgroundResource(R.drawable.bg_btn_blue_soft)
            btnOpenFb.text = "OPEN WORK FACEBOOK"
            btnOpenFb.setTextColor(Color.parseColor("#FFFFFF"))
            btnOpenFb.setBackgroundResource(R.drawable.bg_btn_solid_blue)
        } else {
            fbCard.alpha = 0.65f
            tvFbBadge.text = "OFF"
            tvFbBadge.setTextColor(Color.parseColor("#FDA4AF"))
            tvFbBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenFb.text = "WORK FACEBOOK OFF"
            btnOpenFb.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenFb.setBackgroundResource(R.drawable.bg_btn_unselected)
        }

        if (metaIgAllowed) {
            metaIgCard.alpha = 1f
            tvMetaIgBadge.text = "META • IG"
            tvMetaIgBadge.setTextColor(Color.parseColor("#34D399"))
            tvMetaIgBadge.setBackgroundResource(R.drawable.bg_badge_green)
            btnOpenMetaIg.text = "OPEN META & IG"
            btnOpenMetaIg.setTextColor(Color.parseColor("#041E15"))
            btnOpenMetaIg.setBackgroundResource(R.drawable.bg_btn_selected_emerald)
        } else {
            metaIgCard.alpha = 0.65f
            tvMetaIgBadge.text = "OFF"
            tvMetaIgBadge.setTextColor(Color.parseColor("#FDA4AF"))
            tvMetaIgBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            btnOpenMetaIg.text = "META & IG OFF"
            btnOpenMetaIg.setTextColor(Color.parseColor("#CBD5E1"))
            btnOpenMetaIg.setBackgroundResource(R.drawable.bg_btn_unselected)
        }
    }

    private fun openWorkFacebook() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_FACEBOOK)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "Work Facebook বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, FacebookHubActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

    private fun openMetaIgHub() {
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) return
        val state = AdminControlManager.currentState
        if (!state.isWorkAllowed(AdminControlManager.WORK_META_IG_ANY)) {
            Toast.makeText(
                this,
                state.workOffMessage.ifBlank { "META & IG বর্তমানে বন্ধ আছে।" },
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        startActivity(
            Intent(this, MetaIgHubActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }
}
