package com.my.apk

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.NestedScrollView
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminPanelActivity : AppCompatActivity() {

    private lateinit var swAppEnabled: SwitchCompat
    private lateinit var swWorkFbMaster: SwitchCompat
    private lateinit var swWorkFbOld: SwitchCompat
    private lateinit var swWorkFbNew: SwitchCompat
    private lateinit var swWorkMeta: SwitchCompat
    private lateinit var swWorkMetaToIg: SwitchCompat
    private lateinit var swWorkMetaAi: SwitchCompat
    private lateinit var swWorkMetaCreator: SwitchCompat
    private lateinit var swWorkMetaAiPaid: SwitchCompat

    private lateinit var etAppOffTitle: EditText
    private lateinit var etAppOffMsg: EditText
    private lateinit var etWorkOffMsg: EditText
    private lateinit var etMinAppVersion: EditText
    private lateinit var etUpdateUrl: EditText
    private lateinit var etUpdateMsg: EditText
    private lateinit var tvControlSyncStatus: TextView

    // Paid Approval Views (5. Meta Ai Paid Only — Email Keyed)
    private lateinit var paidApprovalCard: LinearLayout
    private lateinit var etApprovalEmail: EditText
    private lateinit var etApprovalName: EditText
    private lateinit var etApprovalLimit: EditText
    private lateinit var etApprovalDuration: EditText
    private lateinit var btnUnitMin: Button
    private lateinit var btnUnitHour: Button
    private lateinit var btnUnitDay: Button
    private lateinit var btnUnitLifetime: Button
    private lateinit var btnApproveEmail: Button
    private lateinit var btnCleanExpiredApprovals: Button
    private lateinit var tvApprovalsCount: TextView
    private lateinit var tvApprovalsEmpty: TextView
    private lateinit var paidApprovalsListView: ListView
    private var paidApprovalsAdapter: PaidApprovalsAdapter? = null
    private var selectedDurationUnit: String = AdminControlManager.UNIT_HOUR

    private lateinit var tvNoticeStatus: TextView
    private lateinit var etNoticeTitle: EditText
    private lateinit var etNoticeBody: EditText
    private lateinit var etNoticeLink: EditText

    private lateinit var tvUsersCount: TextView
    private lateinit var etUserSearch: EditText
    private lateinit var usersListView: ListView
    private lateinit var tvUsersEmpty: TextView

    private lateinit var mainScrollView: NestedScrollView
    private var usersAdapter: UsersAdapter? = null

    private var usersReg: ListenerRegistration? = null
    private var noticeReg: ListenerRegistration? = null
    private var paidApprovalsReg: ListenerRegistration? = null
    private var latestUsers: List<AdminControlManager.UserRecord> = emptyList()
    private var latestPaidApprovals: List<AdminControlManager.MetaPaidApprovalRecord> = emptyList()
    private var userSearchQuery: String = ""
    private var isUpdatingFromSnapshot = false
    private val uiHandler = Handler(Looper.getMainLooper())
    private var searchDebounceRunnable: Runnable? = null
    private var usersRenderRunnable: Runnable? = null
    private var approvalsRenderRunnable: Runnable? = null

    private fun flatCardDrawable(
        fillHex: String,
        strokeHex: String,
        radiusDp: Float = 14f,
        strokeDp: Float = 1f
    ): GradientDrawable {
        val d = resources.displayMetrics.density
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * d
            setColor(Color.parseColor(fillHex))
            setStroke((strokeDp * d).toInt().coerceAtLeast(1), Color.parseColor(strokeHex))
        }
    }

    private val stateListener: (AdminControlManager.ControlState) -> Unit = { state ->
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                bindControlState(state)
            }
        }
    }

    private val firestoreErrorListener: (String?) -> Unit = { err ->
        runOnUiThread {
            if (!isFinishing && !isDestroyed && ::tvControlSyncStatus.isInitialized) {
                if (err.isNullOrBlank()) {
                    tvControlSyncStatus.text = "● Firestore Real-time Connected"
                    tvControlSyncStatus.setTextColor(Color.parseColor("#34D399"))
                } else {
                    tvControlSyncStatus.text = "❌ $err"
                    tvControlSyncStatus.setTextColor(Color.parseColor("#FDA4AF"))
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        AdminControlManager.init(this)

        if (!AdminControlManager.isCurrentUserAdmin()) {
            Toast.makeText(this, "শুধুমাত্র অ্যাডমিন অ্যাকাউন্ট দিয়ে অ্যাক্সেস করা যাবে।", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val d = resources.displayMetrics.density
        val sansFont = ResourcesCompat.getFont(this, R.font.plus_jakarta_sans)
        val monoFont = ResourcesCompat.getFont(this, R.font.jetbrains_mono)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#070B14"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Top Bar
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0D1424"))
            setPadding((14 * d).toInt(), (8 * d).toInt(), (14 * d).toInt(), (8 * d).toInt())
            elevation = 0f
            outlineProvider = null
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val btnBack = Button(this).apply {
            text = "← Back"
            contentDescription = "Back to workspace selector"
            textSize = 12f
            setTextColor(Color.parseColor("#93C5FD"))
            setBackgroundResource(R.drawable.bg_btn_blue_soft)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            setPadding((12 * d).toInt(), 0, (12 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (48 * d).toInt()
            ).apply { marginEnd = (12 * d).toInt() }
            setOnClickListener { finish() }
        }
        header.addView(btnBack)

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = "ADMIN CONTROL PANEL"
            textSize = 15.5f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
        })
        titleCol.addView(TextView(this).apply {
            text = "Admin: ${AdminControlManager.ADMIN_EMAIL}"
            textSize = 10.5f
            setTextColor(Color.parseColor("#34D399"))
            setTypeface(monoFont, Typeface.BOLD)
        })
        header.addView(titleCol)

        val btnRefreshAdmin = Button(this).apply {
            text = "↻ Sync"
            contentDescription = "Refresh admin panel and reconnect Firestore"
            textSize = 11.5f
            setTextColor(Color.parseColor("#34D399"))
            setBackgroundResource(R.drawable.bg_badge_green)
            setTypeface(monoFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumWidth = (48 * d).toInt()
            minimumHeight = (48 * d).toInt()
            setPadding((12 * d).toInt(), 0, (12 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (48 * d).toInt()
            )
            setOnClickListener {
                tvControlSyncStatus.text = "⏳ Reconnecting to Firestore..."
                tvControlSyncStatus.setTextColor(Color.parseColor("#FCD34D"))
                AdminControlManager.restartFirestoreListeners(this@AdminPanelActivity)
                attachAdminListeners(d, sansFont, monoFont)
                Toast.makeText(this@AdminPanelActivity, "Firestore সিঙ্ক রিফ্রেশ হচ্ছে...", Toast.LENGTH_SHORT).show()
            }
        }
        header.addView(btnRefreshAdmin)
        root.addView(header)

        // Crisp flat accent strip
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (2 * d).toInt())
        }
        listOf("#8B5CF6", "#3B82F6", "#10B981", "#F59E0B").forEach { hex ->
            strip.addView(View(this).apply {
                setBackgroundColor(Color.parseColor(hex))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            })
        }
        root.addView(strip)

        val scroll = NestedScrollView(this).apply {
            isFillViewport = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        mainScrollView = scroll
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isFocusableInTouchMode = true
            descendantFocusability = ViewGroup.FOCUS_BEFORE_DESCENDANTS
            setPadding((14 * d).toInt(), (14 * d).toInt(), (14 * d).toInt(), (28 * d).toInt())
        }

        // --- CARD 1: PER-ITEM ADMIN ON / OFF CONTROLS ---
        val ctlCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = flatCardDrawable("#0C1322", "#1E2D4A", 14f)
            elevation = 0f
            outlineProvider = null
            setPadding((16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        ctlCard.addView(TextView(this).apply {
            text = "⚡ PER-ITEM ON / OFF CONTROLS"
            textSize = 12f
            setTextColor(Color.parseColor("#93C5FD"))
            setTypeface(monoFont, Typeface.BOLD)
            setPadding(0, 0, 0, (4 * d).toInt())
        })
        ctlCard.addView(TextView(this).apply {
            text = "যেকোনো টুল বা ওয়ার্ক আলাদাভাবে ON / OFF করুন (রিয়েল-টাইম সিঙ্ক)।"
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
            typeface = sansFont
            setPadding(0, 0, 0, (10 * d).toInt())
        })

        swAppEnabled = buildSwitchRow(ctlCard, "0. Full App Stop", "বন্ধ করলে পুরো অ্যাপ স্টপ/লক হবে", d, sansFont)
        swWorkFbMaster = buildSwitchRow(ctlCard, "Work Facebook (Master)", "বন্ধ করলে Old + New Facebook দুটোই স্টপ হবে", d, sansFont)
        swWorkFbOld = buildSwitchRow(ctlCard, "1A. Old Facebook", "শুধুমাত্র Old Facebook ON / OFF", d, sansFont)
        swWorkFbNew = buildSwitchRow(ctlCard, "1B. New Facebook", "শুধুমাত্র New Facebook ON / OFF", d, sansFont)
        swWorkMeta = buildSwitchRow(ctlCard, "1. Meta Work", "শুধুমাত্র Meta Work ON / OFF", d, sansFont)
        swWorkMetaToIg = buildSwitchRow(ctlCard, "2. Meta To Ig", "শুধুমাত্র Meta To Ig ON / OFF", d, sansFont)
        swWorkMetaAi = buildSwitchRow(ctlCard, "3. Meta Ai", "শুধুমাত্র Meta Ai ON / OFF", d, sansFont)
        swWorkMetaCreator = buildSwitchRow(ctlCard, "4. Meta Creator", "শুধুমাত্র Meta Creator ON / OFF", d, sansFont)
        swWorkMetaAiPaid = buildSwitchRow(ctlCard, "5. Meta Ai Paid", "শুধুমাত্র Meta Ai Paid ON / OFF", d, sansFont)

        listOf(
            swAppEnabled,
            swWorkFbMaster,
            swWorkFbOld,
            swWorkFbNew,
            swWorkMeta,
            swWorkMetaToIg,
            swWorkMetaAi,
            swWorkMetaCreator,
            swWorkMetaAiPaid
        ).forEach { sw ->
            sw.setOnCheckedChangeListener { _, _ ->
                if (!isUpdatingFromSnapshot) {
                    pushControlChanges()
                }
            }
        }

        etAppOffTitle = buildField(ctlCard, "App Off Title (Max 120)", 120, false, d, sansFont)
        etAppOffMsg = buildField(ctlCard, "App Off Message (Max 500)", 500, true, d, sansFont)
        etWorkOffMsg = buildField(ctlCard, "Work Off Message (Max 500)", 500, true, d, sansFont)

        tvControlSyncStatus = TextView(this).apply {
            text = "⏳ Connecting to Firestore..."
            textSize = 11f
            setTextColor(Color.parseColor("#FCD34D"))
            setTypeface(monoFont, Typeface.BOLD)
            setPadding(0, (10 * d).toInt(), 0, (10 * d).toInt())
        }
        ctlCard.addView(tvControlSyncStatus)

        val btnSaveCtl = Button(this).apply {
            text = "💾 SAVE & SYNC CONTROLS"
            contentDescription = "Save and sync all app controls"
            textSize = 13f
            setTextColor(Color.parseColor("#041E15"))
            setBackgroundResource(R.drawable.bg_btn_selected_emerald)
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
            setOnClickListener { pushControlChanges() }
        }
        ctlCard.addView(btnSaveCtl)
        body.addView(ctlCard)

        // --- CARD 1B: APP UPDATE & VERSION CONTROL ---
        val updateCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = flatCardDrawable("#0D1529", "#284378", 14f)
            elevation = 0f
            outlineProvider = null
            setPadding((16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        val updateHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (4 * d).toInt())
        }
        updateHead.addView(TextView(this).apply {
            text = "🚀 APP UPDATE & VERSION CONTROL"
            textSize = 12f
            setTextColor(Color.parseColor("#60A5FA"))
            setTypeface(monoFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        updateHead.addView(TextView(this).apply {
            text = "APK v${AdminControlManager.getInstalledAppVersion(this@AdminPanelActivity)}"
            textSize = 10f
            setTextColor(Color.parseColor("#93C5FD"))
            background = flatCardDrawable("#102247", "#3B82F6", 99f)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((8 * d).toInt(), (4 * d).toInt(), (8 * d).toInt(), (4 * d).toInt())
        })
        updateCard.addView(updateHead)

        updateCard.addView(TextView(this).apply {
            text = "এখানে Minimum Version সেট করুন (যেমন 1.1 বা 1.2)। এর আগের সব ভার্সন অটোমেটিক বন্ধ হয়ে Download Update বাটন দেখাবে।"
            textSize = 11f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, 0, 0, (8 * d).toInt())
        })

        etMinAppVersion = buildField(updateCard, "Minimum Active Version (যেমন 1.0, 1.1, 1.2)", 32, false, d, sansFont).apply {
            hint = AdminControlManager.DEFAULT_MIN_APP_VERSION
            inputType = InputType.TYPE_CLASS_TEXT
        }
        etUpdateUrl = buildField(updateCard, "New APK Download Link (https://...)", 500, false, d, sansFont).apply {
            hint = "https://t.me/... অথবা ডাউনলোড লিংক"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        etUpdateMsg = buildField(updateCard, "Update Message (Max 500)", 500, true, d, sansFont).apply {
            hint = AdminControlManager.DEFAULT_UPDATE_MESSAGE
        }

        val btnSaveUpdate = Button(this).apply {
            text = "🚀 SAVE UPDATE SETTINGS"
            contentDescription = "Save minimum version, update message and download link"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            ).apply { topMargin = (12 * d).toInt() }
            setOnClickListener { pushControlChanges() }
        }
        updateCard.addView(btnSaveUpdate)
        body.addView(updateCard)

        // --- CARD 2: 5. META AI PAID — EMAIL APPROVAL & QUOTA ---
        paidApprovalCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = flatCardDrawable("#0B1B1A", "#155E4B", 14f)
            elevation = 0f
            outlineProvider = null
            setPadding((16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        val paidHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (4 * d).toInt())
        }
        paidHead.addView(TextView(this).apply {
            text = "🔑 5. META AI PAID — EMAIL APPROVAL"
            textSize = 12f
            setTextColor(Color.parseColor("#34D399"))
            setTypeface(monoFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvApprovalsCount = TextView(this).apply {
            text = "0 Approved"
            textSize = 10f
            setTextColor(Color.parseColor("#34D399"))
            setBackgroundResource(R.drawable.bg_badge_green)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((8 * d).toInt(), (4 * d).toInt(), (8 * d).toInt(), (4 * d).toInt())
        }
        paidHead.addView(tvApprovalsCount)
        paidApprovalCard.addView(paidHead)

        paidApprovalCard.addView(TextView(this).apply {
            text = "শুধুমাত্র 5. Meta Ai Paid-এর জন্য Sign-Up Email দিয়ে অ্যাপ্রুভাল, সময় (Min/Hour/Day/Lifetime) ও সফল অ্যাকাউন্ট লিমিট সেট করুন।"
            textSize = 11f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, 0, 0, (8 * d).toInt())
        })

        etApprovalEmail = buildField(paidApprovalCard, "User Sign-Up Email (e.g. user@gmail.com)", 254, false, d, sansFont).apply {
            hint = "user@gmail.com"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        etApprovalName = buildField(paidApprovalCard, "User Name / Note (Optional)", 80, false, d, sansFont).apply {
            hint = "ইউজার নাম বা নোট"
        }

        val quotaRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * d).toInt() }
        }
        val limitCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = (6 * d).toInt()
            }
        }
        limitCol.addView(TextView(this).apply {
            text = "Successful Limit (Accounts)"
            textSize = 10.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(sansFont, Typeface.BOLD)
            setPadding(0, 0, 0, (4 * d).toInt())
        })
        etApprovalLimit = EditText(this).apply {
            hint = "100"
            setText("100")
            setBackgroundResource(R.drawable.bg_input_surface)
            setTextColor(Color.parseColor("#FFFFFF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            typeface = monoFont
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(7))
            isSingleLine = true
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (48 * d).toInt())
        }
        limitCol.addView(etApprovalLimit)
        quotaRow.addView(limitCol)

        val durCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (6 * d).toInt()
            }
        }
        durCol.addView(TextView(this).apply {
            text = "Duration Value"
            textSize = 10.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(sansFont, Typeface.BOLD)
            setPadding(0, 0, 0, (4 * d).toInt())
        })
        etApprovalDuration = EditText(this).apply {
            hint = "24"
            setText("24")
            setBackgroundResource(R.drawable.bg_input_surface)
            setTextColor(Color.parseColor("#FFFFFF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            typeface = monoFont
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(6))
            isSingleLine = true
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (48 * d).toInt())
        }
        durCol.addView(etApprovalDuration)
        quotaRow.addView(durCol)
        paidApprovalCard.addView(quotaRow)

        paidApprovalCard.addView(TextView(this).apply {
            text = "Select Time Unit"
            textSize = 10.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(sansFont, Typeface.BOLD)
            setPadding(0, (10 * d).toInt(), 0, (6 * d).toInt())
        })

        val unitRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (12 * d).toInt() }
        }
        btnUnitMin = buildUnitButton("Min", AdminControlManager.UNIT_MIN, d, sansFont, marginEndDp = 4f)
        btnUnitHour = buildUnitButton("Hour", AdminControlManager.UNIT_HOUR, d, sansFont, marginEndDp = 4f)
        btnUnitDay = buildUnitButton("Day", AdminControlManager.UNIT_DAY, d, sansFont, marginEndDp = 4f)
        btnUnitLifetime = buildUnitButton("Lifetime", AdminControlManager.UNIT_LIFETIME, d, sansFont, marginEndDp = 0f)
        unitRow.addView(btnUnitMin)
        unitRow.addView(btnUnitHour)
        unitRow.addView(btnUnitDay)
        unitRow.addView(btnUnitLifetime)
        paidApprovalCard.addView(unitRow)
        selectDurationUnit(AdminControlManager.UNIT_HOUR)

        val approveActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (12 * d).toInt() }
        }
        btnApproveEmail = Button(this).apply {
            text = "✅ APPROVE EMAIL"
            contentDescription = "Approve email for 5. Meta Ai Paid"
            textSize = 12.5f
            setTextColor(Color.parseColor("#041E15"))
            setBackgroundResource(R.drawable.bg_btn_selected_emerald)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1.35f).apply {
                marginEnd = (6 * d).toInt()
            }
            setOnClickListener { handleApproveEmailSubmit() }
        }
        btnCleanExpiredApprovals = Button(this).apply {
            text = "🧹 Clean Expired"
            contentDescription = "Delete expired or revoked approvals"
            textSize = 11.5f
            setTextColor(Color.parseColor("#CBD5E1"))
            setBackgroundResource(R.drawable.bg_btn_unselected)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f)
            setOnClickListener { handleCleanExpiredApprovals() }
        }
        approveActionRow.addView(btnApproveEmail)
        approveActionRow.addView(btnCleanExpiredApprovals)
        paidApprovalCard.addView(approveActionRow)

        tvApprovalsEmpty = TextView(this).apply {
            text = "এখনো কোনো Email 5. Meta Ai Paid-এর জন্য অ্যাপ্রুভ করা হয়নি।"
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            typeface = sansFont
            setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
            visibility = View.GONE
        }
        paidApprovalCard.addView(tvApprovalsEmpty)

        paidApprovalsAdapter = PaidApprovalsAdapter(d, sansFont, monoFont)
        paidApprovalsListView = ListView(this).apply {
            adapter = paidApprovalsAdapter
            divider = null
            dividerHeight = (8 * d).toInt()
            isNestedScrollingEnabled = true
            overScrollMode = View.OVER_SCROLL_ALWAYS
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (260 * d).toInt()
            )
            setOnTouchListener { v, event ->
                val scrollable = v.canScrollVertically(1) || v.canScrollVertically(-1)
                if (scrollable) {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
        paidApprovalCard.addView(paidApprovalsListView)
        body.addView(paidApprovalCard)

        // --- CARD 3: BROADCAST NOTICE ---
        val noticeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = flatCardDrawable("#16120B", "#523B14", 14f)
            elevation = 0f
            outlineProvider = null
            setPadding((16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        val noticeHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (8 * d).toInt())
        }
        noticeHead.addView(TextView(this).apply {
            text = "📢 LIVE NOTICE BROADCAST"
            textSize = 12f
            setTextColor(Color.parseColor("#FCD34D"))
            setTypeface(monoFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvNoticeStatus = TextView(this).apply {
            text = "INACTIVE"
            textSize = 10f
            setTextColor(Color.parseColor("#94A3B8"))
            setBackgroundResource(R.drawable.bg_badge_amber)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((8 * d).toInt(), (4 * d).toInt(), (8 * d).toInt(), (4 * d).toInt())
        }
        noticeHead.addView(tvNoticeStatus)
        noticeCard.addView(noticeHead)

        etNoticeTitle = buildField(noticeCard, "Notice Title (Max 150)", 150, false, d, sansFont)
        etNoticeBody = buildField(noticeCard, "Notice Body (Max 1000)", 1000, true, d, sansFont)
        etNoticeLink = buildField(noticeCard, "Link (Optional https://...)", 500, false, d, sansFont)

        val noticeBtnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (12 * d).toInt() }
        }
        val btnSendNotice = Button(this).apply {
            text = "🚀 Send Notice"
            contentDescription = "Send live notice to all users"
            textSize = 12f
            setTextColor(Color.parseColor("#1C1300"))
            setBackgroundResource(R.drawable.bg_btn_solid_amber)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
                marginEnd = (6 * d).toInt()
            }
            setOnClickListener { viewBtn ->
                viewBtn.isEnabled = false
                AdminControlManager.sendNotice(
                    context = this@AdminPanelActivity,
                    title = etNoticeTitle.text.toString(),
                    body = etNoticeBody.text.toString(),
                    link = etNoticeLink.text.toString()
                ) { res ->
                    runOnUiThread {
                        viewBtn.isEnabled = true
                        res.onSuccess { id ->
                            Toast.makeText(this@AdminPanelActivity, "Notice পাঠানো হয়েছে ($id)", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(this@AdminPanelActivity, err.localizedMessage ?: "Failed", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
        val btnClearNotice = Button(this).apply {
            text = "🧹 Clear Notice"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            setBackgroundResource(R.drawable.bg_btn_unselected)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
                marginStart = (6 * d).toInt()
            }
            setOnClickListener {
                AdminControlManager.clearNotice(this@AdminPanelActivity) { res ->
                    runOnUiThread {
                        res.onSuccess {
                            Toast.makeText(this@AdminPanelActivity, "Active Notice বন্ধ করা হয়েছে।", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(this@AdminPanelActivity, err.localizedMessage ?: "Failed", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
        noticeBtnRow.addView(btnSendNotice)
        noticeBtnRow.addView(btnClearNotice)
        noticeCard.addView(noticeBtnRow)
        body.addView(noticeCard)

        // --- CARD 4: SIGNED-IN USERS ---
        val usersCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = flatCardDrawable("#0D1526", "#1F3457", 14f)
            elevation = 0f
            outlineProvider = null
            setPadding((16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        val usersHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (6 * d).toInt())
        }
        usersHead.addView(TextView(this).apply {
            text = "👥 SIGNED-IN USERS"
            textSize = 12f
            setTextColor(Color.parseColor("#93C5FD"))
            setTypeface(monoFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        tvUsersCount = TextView(this).apply {
            text = "0 Users"
            textSize = 10f
            setTextColor(Color.parseColor("#34D399"))
            setBackgroundResource(R.drawable.bg_badge_green)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (6 * d).toInt() }
        }
        usersHead.addView(tvUsersCount)

        val btnRefreshUsers = Button(this).apply {
            text = "↻"
            contentDescription = "Refresh signed-in users from server"
            textSize = 14f
            setTextColor(Color.parseColor("#34D399"))
            setBackgroundResource(R.drawable.bg_badge_green)
            setTypeface(monoFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumWidth = (48 * d).toInt()
            minimumHeight = (48 * d).toInt()
            setPadding((8 * d).toInt(), 0, (8 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(
                (48 * d).toInt(),
                (48 * d).toInt()
            )
            setOnClickListener { btn ->
                btn.isEnabled = false
                AdminControlManager.syncCurrentUserNow(this@AdminPanelActivity)
                AdminControlManager.refreshUsersForAdmin(
                    context = this@AdminPanelActivity,
                    onUpdate = { users ->
                        runOnUiThread {
                            btn.isEnabled = true
                            if (!isFinishing && !isDestroyed) {
                                latestUsers = users
                                renderUsers(d)
                                Toast.makeText(
                                    this@AdminPanelActivity,
                                    "✅ ${users.size} জন ইউজার সার্ভার থেকে সিঙ্ক হয়েছে!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onError = { err ->
                        runOnUiThread {
                            btn.isEnabled = true
                            if (!isFinishing && !isDestroyed) {
                                Toast.makeText(this@AdminPanelActivity, err, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )
            }
        }
        usersHead.addView(btnRefreshUsers)
        usersCard.addView(usersHead)

        usersCard.addView(TextView(this).apply {
            text = "যেকোনো ইউজারের '✅ Paid Approve' বাটনে চাপ দিলে তার Email ও Name উপরের অ্যাপ্রুভাল ফর্মে অটো বসে যাবে।"
            textSize = 11f
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            setPadding(0, 0, 0, (10 * d).toInt())
        })

        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (10 * d).toInt() }
        }
        etUserSearch = EditText(this).apply {
            hint = "🔍 নাম বা Email খুঁজুন..."
            contentDescription = "Search signed-in users"
            setBackgroundResource(R.drawable.bg_input_surface)
            setTextColor(Color.parseColor("#FFFFFF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            typeface = sansFont
            isSingleLine = true
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    userSearchQuery = s?.toString()?.trim().orEmpty()
                    searchDebounceRunnable?.let { uiHandler.removeCallbacks(it) }
                    val r = Runnable { renderUsers(d) }
                    searchDebounceRunnable = r
                    uiHandler.postDelayed(r, 150L)
                }
            })
        }
        val btnClearUserSearch = Button(this).apply {
            text = "✕"
            contentDescription = "Clear user search"
            textSize = 13f
            setTextColor(Color.parseColor("#CBD5E1"))
            setBackgroundResource(R.drawable.bg_btn_unselected)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumWidth = (48 * d).toInt()
            minimumHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams((48 * d).toInt(), (48 * d).toInt()).apply {
                marginStart = (6 * d).toInt()
            }
            setOnClickListener { etUserSearch.setText("") }
        }
        searchRow.addView(etUserSearch)
        searchRow.addView(btnClearUserSearch)
        usersCard.addView(searchRow)

        tvUsersEmpty = TextView(this).apply {
            text = "এখনো কোনো ইউজার সাইন ইন করেনি।"
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            typeface = sansFont
            setPadding(0, (8 * d).toInt(), 0, (8 * d).toInt())
            visibility = View.GONE
        }
        usersCard.addView(tvUsersEmpty)

        usersAdapter = UsersAdapter(d, sansFont, monoFont)
        usersListView = ListView(this).apply {
            adapter = usersAdapter
            divider = null
            dividerHeight = (8 * d).toInt()
            isNestedScrollingEnabled = true
            overScrollMode = View.OVER_SCROLL_ALWAYS
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (380 * d).toInt()
            )
            setOnTouchListener { v, event ->
                val scrollable = v.canScrollVertically(1) || v.canScrollVertically(-1)
                if (scrollable) {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
        usersCard.addView(usersListView)
        body.addView(usersCard)

        scroll.addView(body)
        root.addView(scroll)
        setContentView(root)

        AdminControlManager.addListener(stateListener)
        AdminControlManager.addFirestoreErrorListener(firestoreErrorListener)
        bindControlState(AdminControlManager.currentState)
        attachAdminListeners(d, sansFont, monoFont)
    }

    private fun buildUnitButton(
        label: String,
        unit: String,
        d: Float,
        sansFont: Typeface?,
        marginEndDp: Float
    ): Button {
        return Button(this).apply {
            text = label
            textSize = 11.5f
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            outlineProvider = null
            isAllCaps = false
            minimumHeight = (48 * d).toInt()
            setPadding((6 * d).toInt(), 0, (6 * d).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
                if (marginEndDp > 0f) marginEnd = (marginEndDp * d).toInt()
            }
            setOnClickListener { selectDurationUnit(unit) }
        }
    }

    private fun selectDurationUnit(unit: String) {
        selectedDurationUnit = unit
        val buttons = listOf(
            btnUnitMin to AdminControlManager.UNIT_MIN,
            btnUnitHour to AdminControlManager.UNIT_HOUR,
            btnUnitDay to AdminControlManager.UNIT_DAY,
            btnUnitLifetime to AdminControlManager.UNIT_LIFETIME
        )
        buttons.forEach { (btn, code) ->
            val selected = code == unit
            if (selected) {
                btn.setBackgroundResource(R.drawable.bg_btn_selected_emerald)
                btn.setTextColor(Color.parseColor("#041E15"))
            } else {
                btn.setBackgroundResource(R.drawable.bg_btn_unselected)
                btn.setTextColor(Color.parseColor("#CBD5E1"))
            }
        }
        val isLifetime = unit == AdminControlManager.UNIT_LIFETIME
        etApprovalDuration.isEnabled = !isLifetime
        etApprovalDuration.alpha = if (isLifetime) 0.45f else 1f
        if (isLifetime) {
            etApprovalDuration.hint = "∞"
        } else {
            etApprovalDuration.hint = when (unit) {
                AdminControlManager.UNIT_MIN -> "30"
                AdminControlManager.UNIT_DAY -> "7"
                else -> "24"
            }
        }
    }

    private fun handleApproveEmailSubmit() {
        val email = etApprovalEmail.text.toString().trim()
        val name = etApprovalName.text.toString().trim()
        val limit = etApprovalLimit.text.toString().trim().toIntOrNull()
        if (limit == null || limit < 1) {
            Toast.makeText(this, "কমপক্ষে 1 টি অ্যাকাউন্ট লিমিট দিন।", Toast.LENGTH_SHORT).show()
            return
        }
        val durVal = if (selectedDurationUnit == AdminControlManager.UNIT_LIFETIME) {
            0
        } else {
            val v = etApprovalDuration.text.toString().trim().toIntOrNull()
            if (v == null || v < 1) {
                Toast.makeText(this, "সঠিক সময় (সংখ্যা) লিখুন।", Toast.LENGTH_SHORT).show()
                return
            }
            v
        }

        btnApproveEmail.isEnabled = false
        btnApproveEmail.text = "⏳ Approving..."
        AdminControlManager.approveEmailForMetaPaid(
            context = this,
            rawEmail = email,
            userName = name,
            accountLimit = limit,
            durationValue = durVal,
            durationUnit = selectedDurationUnit
        ) { res ->
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                btnApproveEmail.isEnabled = true
                btnApproveEmail.text = "✅ APPROVE EMAIL"
                res.onSuccess {
                    Toast.makeText(
                        this,
                        "✅ ${AdminControlManager.normalizeEmailKey(email)} অ্যাপ্রুভ হয়েছে ($limit টি অ্যাকাউন্ট)!",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(this, err.localizedMessage ?: "Approve failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun handleCleanExpiredApprovals() {
        btnCleanExpiredApprovals.isEnabled = false
        AdminControlManager.deleteExpiredMetaPaidApprovals(this, latestPaidApprovals) { res ->
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                btnCleanExpiredApprovals.isEnabled = true
                res.onSuccess { count ->
                    val msg = if (count > 0) {
                        "🧹 $count টি মেয়াদোত্তীর্ণ অ্যাপ্রুভাল মুছে ফেলা হয়েছে!"
                    } else {
                        "কোনো মেয়াদোত্তীর্ণ অ্যাপ্রুভাল নেই।"
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(this, err.localizedMessage ?: "Cleanup failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun attachAdminListeners(
        d: Float,
        sansFont: Typeface?,
        monoFont: Typeface?
    ) {
        noticeReg?.remove()
        noticeReg = AdminControlManager.observeLatestNoticeForAdmin(
            context = this,
            onUpdate = { notice ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (notice != null && notice.active) {
                        tvNoticeStatus.text = "ACTIVE"
                        tvNoticeStatus.setTextColor(Color.parseColor("#34D399"))
                        if (etNoticeTitle.text.isBlank()) etNoticeTitle.setText(notice.title)
                        if (etNoticeBody.text.isBlank()) etNoticeBody.setText(notice.body)
                        if (etNoticeLink.text.isBlank()) etNoticeLink.setText(notice.link)
                    } else {
                        tvNoticeStatus.text = "INACTIVE"
                        tvNoticeStatus.setTextColor(Color.parseColor("#94A3B8"))
                    }
                }
            },
            onError = { _ ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    tvNoticeStatus.text = "ERROR"
                    tvNoticeStatus.setTextColor(Color.parseColor("#FDA4AF"))
                }
            }
        )

        paidApprovalsReg?.remove()
        paidApprovalsReg = AdminControlManager.observeAllMetaPaidApprovalsForAdmin(
            context = this,
            onUpdate = { records ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        latestPaidApprovals = records
                        approvalsRenderRunnable?.let { uiHandler.removeCallbacks(it) }
                        val r = Runnable { renderPaidApprovals(d) }
                        approvalsRenderRunnable = r
                        uiHandler.postDelayed(r, 100L)
                    }
                }
            },
            onError = { err ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tvApprovalsEmpty.text = err
                        tvApprovalsEmpty.setTextColor(Color.parseColor("#FDA4AF"))
                        tvApprovalsEmpty.visibility = View.VISIBLE
                        paidApprovalsListView.visibility = View.GONE
                    }
                }
            }
        )

        usersReg?.remove()
        usersReg = AdminControlManager.observeUsersForAdmin(
            context = this,
            onUpdate = { users ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        latestUsers = users
                        usersRenderRunnable?.let { uiHandler.removeCallbacks(it) }
                        val r = Runnable { renderUsers(d) }
                        usersRenderRunnable = r
                        uiHandler.postDelayed(r, 120L)
                    }
                }
            },
            onError = { err ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tvUsersEmpty.text = err
                        tvUsersEmpty.setTextColor(Color.parseColor("#FDA4AF"))
                        tvUsersEmpty.visibility = View.VISIBLE
                        usersListView.visibility = View.GONE
                    }
                }
            }
        )
    }

    override fun onResume() {
        super.onResume()
        if (!AdminControlManager.isCurrentUserAdmin()) {
            finish()
            return
        }
        AdminControlManager.refreshNow()
    }

    override fun onDestroy() {
        searchDebounceRunnable?.let { uiHandler.removeCallbacks(it) }
        usersRenderRunnable?.let { uiHandler.removeCallbacks(it) }
        approvalsRenderRunnable?.let { uiHandler.removeCallbacks(it) }
        AdminControlManager.removeListener(stateListener)
        AdminControlManager.removeFirestoreErrorListener(firestoreErrorListener)
        usersReg?.remove()
        usersReg = null
        noticeReg?.remove()
        noticeReg = null
        paidApprovalsReg?.remove()
        paidApprovalsReg = null
        super.onDestroy()
    }

    private fun buildSwitchRow(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        d: Float,
        font: Typeface?
    ): SwitchCompat {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = flatCardDrawable("#10192E", "#1F3052", 10f)
            elevation = 0f
            outlineProvider = null
            setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * d).toInt() }
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(this).apply {
            text = title
            textSize = 13.5f
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(font, Typeface.BOLD)
        })
        textCol.addView(TextView(this).apply {
            text = subtitle
            textSize = 10.5f
            setTextColor(Color.parseColor("#94A3B8"))
            typeface = font
        })
        row.addView(textCol)

        val sw = SwitchCompat(this).apply {
            minimumWidth = (48 * d).toInt()
            minimumHeight = (48 * d).toInt()
        }
        row.addView(sw)
        parent.addView(row)
        return sw
    }

    private fun buildField(
        parent: LinearLayout,
        label: String,
        maxLen: Int,
        multiline: Boolean,
        d: Float,
        font: Typeface?
    ): EditText {
        parent.addView(TextView(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(font, Typeface.BOLD)
            setPadding(0, (8 * d).toInt(), 0, (4 * d).toInt())
        })
        val et = EditText(this).apply {
            setBackgroundResource(R.drawable.bg_input_surface)
            setTextColor(Color.parseColor("#FFFFFF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            typeface = font
            filters = arrayOf(InputFilter.LengthFilter(maxLen))
            if (multiline) {
                minLines = 2
                maxLines = 4
            } else {
                isSingleLine = true
            }
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        parent.addView(et)
        return et
    }

    private fun bindControlState(state: AdminControlManager.ControlState) {
        isUpdatingFromSnapshot = true
        swAppEnabled.isChecked = state.appEnabled
        swWorkFbMaster.isChecked = state.workFacebookEnabled
        swWorkFbOld.isChecked = state.workFbOldEnabled
        swWorkFbNew.isChecked = state.workFbNewEnabled
        swWorkMeta.isChecked = state.workMetaEnabled
        swWorkMetaToIg.isChecked = state.workInstagramEnabled
        swWorkMetaAi.isChecked = state.workMetaAiEnabled
        swWorkMetaCreator.isChecked = state.workMetaCreatorEnabled
        swWorkMetaAiPaid.isChecked = state.workMetaAiPaidEnabled
        if (!etAppOffTitle.hasFocus()) etAppOffTitle.setText(state.appOffTitle)
        if (!etAppOffMsg.hasFocus()) etAppOffMsg.setText(state.appOffMessage)
        if (!etWorkOffMsg.hasFocus()) etWorkOffMsg.setText(state.workOffMessage)
        if (!etMinAppVersion.hasFocus()) etMinAppVersion.setText(state.minAppVersion)
        if (!etUpdateUrl.hasFocus()) etUpdateUrl.setText(state.updateUrl)
        if (!etUpdateMsg.hasFocus()) etUpdateMsg.setText(state.updateMessage)
        isUpdatingFromSnapshot = false
    }

    private fun pushControlChanges() {
        tvControlSyncStatus.text = "⏳ Syncing to Firestore..."
        tvControlSyncStatus.setTextColor(Color.parseColor("#FCD34D"))

        val updated = AdminControlManager.ControlState(
            appEnabled = swAppEnabled.isChecked,
            appOffTitle = etAppOffTitle.text.toString(),
            appOffMessage = etAppOffMsg.text.toString(),
            allWorksEnabled = true,
            workFacebookEnabled = swWorkFbMaster.isChecked,
            workFbOldEnabled = swWorkFbOld.isChecked,
            workFbNewEnabled = swWorkFbNew.isChecked,
            workMetaEnabled = swWorkMeta.isChecked,
            workInstagramEnabled = swWorkMetaToIg.isChecked,
            workMetaAiEnabled = swWorkMetaAi.isChecked,
            workMetaCreatorEnabled = swWorkMetaCreator.isChecked,
            workMetaAiPaidEnabled = swWorkMetaAiPaid.isChecked,
            workOffMessage = etWorkOffMsg.text.toString(),
            minAppVersion = etMinAppVersion.text.toString().trim(),
            updateMessage = etUpdateMsg.text.toString().trim(),
            updateUrl = etUpdateUrl.text.toString().trim()
        )
        AdminControlManager.saveControlConfig(this, updated) { res ->
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                res.onSuccess {
                    tvControlSyncStatus.text = "✅ Saved & Synced Live"
                    tvControlSyncStatus.setTextColor(Color.parseColor("#34D399"))
                    Toast.makeText(this, "Control আপডেট হয়েছে!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    bindControlState(AdminControlManager.currentState)
                    tvControlSyncStatus.text = "❌ Sync Error: ${err.localizedMessage}"
                    tvControlSyncStatus.setTextColor(Color.parseColor("#FDA4AF"))
                    Toast.makeText(this, err.localizedMessage ?: "Control sync failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun renderPaidApprovals(d: Float) {
        val list = latestPaidApprovals
        tvApprovalsCount.text = "${list.size} Approved"
        if (list.isEmpty()) {
            tvApprovalsEmpty.text = "এখনো কোনো Email 5. Meta Ai Paid-এর জন্য অ্যাপ্রুভ করা হয়নি।"
            tvApprovalsEmpty.setTextColor(Color.parseColor("#94A3B8"))
            tvApprovalsEmpty.visibility = View.VISIBLE
            paidApprovalsListView.visibility = View.GONE
            paidApprovalsAdapter?.updateData(emptyList())
            return
        }

        tvApprovalsEmpty.visibility = View.GONE
        paidApprovalsListView.visibility = View.VISIBLE
        val targetHeight = when {
            list.size == 1 -> (165 * d).toInt()
            list.size == 2 -> (320 * d).toInt()
            else -> (380 * d).toInt()
        }
        val lp = paidApprovalsListView.layoutParams
        if (lp != null && lp.height != targetHeight) {
            lp.height = targetHeight
            paidApprovalsListView.layoutParams = lp
        }
        paidApprovalsAdapter?.updateData(list)
    }

    private fun renderUsers(d: Float) {
        val users = latestUsers
        val q = userSearchQuery.trim().lowercase(Locale.getDefault())
        val filtered = if (q.isEmpty()) {
            users
        } else {
            users.filter { u ->
                u.displayName.lowercase(Locale.getDefault()).contains(q) ||
                    u.email.lowercase(Locale.getDefault()).contains(q) ||
                    u.uid.lowercase(Locale.getDefault()).contains(q)
            }
        }
        tvUsersCount.text = if (q.isEmpty()) {
            "${users.size} Users"
        } else {
            "${filtered.size}/${users.size} Users"
        }

        if (filtered.isEmpty()) {
            tvUsersEmpty.text = if (users.isEmpty()) {
                "এখনো কোনো ইউজার সাইন ইন করেনি।"
            } else {
                "\"$userSearchQuery\" এর সাথে কোনো ইউজার মেলেনি।"
            }
            tvUsersEmpty.setTextColor(Color.parseColor("#94A3B8"))
            tvUsersEmpty.visibility = View.VISIBLE
            usersListView.visibility = View.GONE
            usersAdapter?.updateData(emptyList())
            return
        }

        tvUsersEmpty.visibility = View.GONE
        usersListView.visibility = View.VISIBLE
        val targetHeight = when {
            filtered.size == 1 -> (150 * d).toInt()
            filtered.size == 2 -> (300 * d).toInt()
            else -> (380 * d).toInt()
        }
        val lp = usersListView.layoutParams
        if (lp != null && lp.height != targetHeight) {
            lp.height = targetHeight
            usersListView.layoutParams = lp
        }
        usersAdapter?.updateData(filtered)
    }

    private inner class PaidApprovalsAdapter(
        private val d: Float,
        private val sansFont: Typeface?,
        private val monoFont: Typeface?
    ) : BaseAdapter() {
        private var items: List<AdminControlManager.MetaPaidApprovalRecord> = emptyList()

        fun updateData(newItems: List<AdminControlManager.MetaPaidApprovalRecord>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size
        override fun getItem(position: Int): AdminControlManager.MetaPaidApprovalRecord = items[position]
        override fun getItemId(position: Int): Long = items[position].email.hashCode().toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val holder: ApprovalHolder
            val row: LinearLayout
            if (convertView == null) {
                row = LinearLayout(this@AdminPanelActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    background = flatCardDrawable("#101D2A", "#1C4F42", 10f)
                    elevation = 0f
                    outlineProvider = null
                    setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
                }
                val tvEmailName = TextView(this@AdminPanelActivity).apply {
                    textSize = 12.5f
                    setTextColor(Color.parseColor("#FFFFFF"))
                    setTypeface(sansFont, Typeface.BOLD)
                }
                val tvQuota = TextView(this@AdminPanelActivity).apply {
                    textSize = 11f
                    setTextColor(Color.parseColor("#34D399"))
                    typeface = monoFont
                    setPadding(0, (3 * d).toInt(), 0, 0)
                }
                val tvDuration = TextView(this@AdminPanelActivity).apply {
                    textSize = 11f
                    setTextColor(Color.parseColor("#93C5FD"))
                    typeface = monoFont
                    setPadding(0, (2 * d).toInt(), 0, (8 * d).toInt())
                }
                val btnRow = LinearLayout(this@AdminPanelActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val btnToggleStop = Button(this@AdminPanelActivity).apply {
                    text = "⏸️ Stop"
                    textSize = 11f
                    setTypeface(sansFont, Typeface.BOLD)
                    stateListAnimator = null
                    elevation = 0f
                    outlineProvider = null
                    isAllCaps = false
                    minimumHeight = (48 * d).toInt()
                    setPadding((6 * d).toInt(), 0, (6 * d).toInt(), 0)
                    layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply {
                        marginEnd = (5 * d).toInt()
                    }
                }
                val btnEdit = Button(this@AdminPanelActivity).apply {
                    text = "🔄 New Limit"
                    textSize = 11f
                    setTextColor(Color.parseColor("#93C5FD"))
                    background = flatCardDrawable("#13203A", "#254073", 10f)
                    setTypeface(sansFont, Typeface.BOLD)
                    stateListAnimator = null
                    elevation = 0f
                    outlineProvider = null
                    isAllCaps = false
                    minimumHeight = (48 * d).toInt()
                    setPadding((6 * d).toInt(), 0, (6 * d).toInt(), 0)
                    layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1.15f).apply {
                        marginEnd = (5 * d).toInt()
                    }
                }
                val btnRevoke = Button(this@AdminPanelActivity).apply {
                    text = "🗑️ Delete"
                    textSize = 11f
                    setTextColor(Color.parseColor("#FDA4AF"))
                    background = flatCardDrawable("#26111B", "#6B1D35", 10f)
                    setTypeface(sansFont, Typeface.BOLD)
                    stateListAnimator = null
                    elevation = 0f
                    outlineProvider = null
                    isAllCaps = false
                    minimumHeight = (48 * d).toInt()
                    setPadding((6 * d).toInt(), 0, (6 * d).toInt(), 0)
                    layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f)
                }
                btnRow.addView(btnToggleStop)
                btnRow.addView(btnEdit)
                btnRow.addView(btnRevoke)
                row.addView(tvEmailName)
                row.addView(tvQuota)
                row.addView(tvDuration)
                row.addView(btnRow)

                holder = ApprovalHolder(tvEmailName, tvQuota, tvDuration, btnToggleStop, btnEdit, btnRevoke)
                row.tag = holder
            } else {
                row = convertView as LinearLayout
                holder = row.tag as ApprovalHolder
            }

            val rec = items[position]
            val nowMs = AdminControlManager.currentTrustedTimeMs()
            val valid = rec.isValidToRun(nowMs)
            val statusTag = when {
                !rec.active -> "⏸️ STOPPED"
                !rec.isTimeValid(nowMs) -> "⌛ EXPIRED"
                rec.remainingAccounts() <= 0 -> "⛔ LIMIT FULL"
                else -> "🟢 ACTIVE"
            }
            holder.tvEmailName.text = if (rec.userName.isNotBlank()) {
                "$statusTag • ${rec.userName} (${rec.email})"
            } else {
                "$statusTag • ${rec.email}"
            }
            holder.tvQuota.text =
                "Accounts: ${rec.accountsUsed} / ${rec.accountLimit} (বাকি: ${rec.remainingAccounts()})"
            holder.tvQuota.setTextColor(
                Color.parseColor(if (rec.remainingAccounts() > 0 && valid) "#34D399" else "#FDA4AF")
            )
            holder.tvDuration.text =
                "Plan: ${rec.grantedDurationLabel()} • ${rec.remainingTimeLabel(nowMs)}"

            if (rec.active) {
                holder.btnToggleStop.text = "⏸️ Stop"
                holder.btnToggleStop.setTextColor(Color.parseColor("#FCD34D"))
                holder.btnToggleStop.background = flatCardDrawable("#261D0B", "#785312", 10f)
            } else {
                holder.btnToggleStop.text = "▶️ Start"
                holder.btnToggleStop.setTextColor(Color.parseColor("#34D399"))
                holder.btnToggleStop.background = flatCardDrawable("#0B241E", "#155E4B", 10f)
            }
            holder.btnToggleStop.isEnabled = true
            holder.btnToggleStop.setOnClickListener { btn ->
                val targetActive = !rec.active
                btn.isEnabled = false
                AdminControlManager.setMetaPaidApprovalActive(
                    context = this@AdminPanelActivity,
                    rawEmail = rec.email,
                    active = targetActive
                ) { res ->
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        btn.isEnabled = true
                        res.onSuccess {
                            Toast.makeText(
                                this@AdminPanelActivity,
                                if (targetActive) "▶️ ${rec.email} পুনরায় চালু হয়েছে!" else "⏸️ ${rec.email} Stop করা হয়েছে!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                this@AdminPanelActivity,
                                err.localizedMessage ?: "Failed",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }

            holder.btnEdit.setOnClickListener {
                etApprovalEmail.setText(rec.email)
                etApprovalName.setText(rec.userName)
                etApprovalLimit.setText(rec.accountLimit.toString())
                selectDurationUnit(rec.durationUnit)
                if (!rec.isLifetime && rec.durationValue > 0) {
                    etApprovalDuration.setText(rec.durationValue.toString())
                }
                mainScrollView.post {
                    mainScrollView.smoothScrollTo(0, paidApprovalCard.top)
                    etApprovalLimit.requestFocus()
                    etApprovalLimit.selectAll()
                }
                Toast.makeText(
                    this@AdminPanelActivity,
                    "🔄 ${rec.email} লোড হয়েছে — নতুন লিমিট ও সময় দিয়ে Approve চাপুন!",
                    Toast.LENGTH_SHORT
                ).show()
            }

            holder.btnRevoke.setOnClickListener {
                AlertDialog.Builder(this@AdminPanelActivity)
                    .setTitle("অ্যাপ্রুভাল ডিলিট করবেন?")
                    .setMessage("${rec.email}-এর Meta Ai Paid অ্যাপ্রুভাল মুছে ফেলতে চান?")
                    .setPositiveButton("Delete করুন") { _, _ ->
                        AdminControlManager.deleteMetaPaidApproval(this@AdminPanelActivity, rec.email) { res ->
                            runOnUiThread {
                                res.onSuccess {
                                    Toast.makeText(
                                        this@AdminPanelActivity,
                                        "🗑️ ${rec.email} ডিলিট করা হয়েছে!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        this@AdminPanelActivity,
                                        err.localizedMessage ?: "Failed",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                    .setNegativeButton("বাতিল", null)
                    .show()
            }

            return row
        }
    }

    private class ApprovalHolder(
        val tvEmailName: TextView,
        val tvQuota: TextView,
        val tvDuration: TextView,
        val btnToggleStop: Button,
        val btnEdit: Button,
        val btnRevoke: Button
    )

    private inner class UsersAdapter(
        private val d: Float,
        private val sansFont: Typeface?,
        private val monoFont: Typeface?
    ) : BaseAdapter() {
        private var items: List<AdminControlManager.UserRecord> = emptyList()
        private val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        private val currentAdminUid = Firebase.auth.currentUser?.uid

        fun updateData(newItems: List<AdminControlManager.UserRecord>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size
        override fun getItem(position: Int): AdminControlManager.UserRecord = items[position]
        override fun getItemId(position: Int): Long = items[position].uid.hashCode().toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val holder: UserHolder
            val row: LinearLayout
            if (convertView == null) {
                row = LinearLayout(this@AdminPanelActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    background = flatCardDrawable("#10192E", "#1F3052", 10f)
                    elevation = 0f
                    outlineProvider = null
                    setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
                }
                val tvTitle = TextView(this@AdminPanelActivity).apply {
                    textSize = 13f
                    setTextColor(Color.parseColor("#FFFFFF"))
                    setTypeface(sansFont, Typeface.BOLD)
                }
                val tvEmailSeen = TextView(this@AdminPanelActivity).apply {
                    textSize = 11f
                    setTextColor(Color.parseColor("#93C5FD"))
                    typeface = monoFont
                    setPadding(0, (2 * d).toInt(), 0, (8 * d).toInt())
                }
                val actRow = LinearLayout(this@AdminPanelActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val btnApprovePaid = Button(this@AdminPanelActivity).apply {
                    text = "✅ Paid Approve"
                    textSize = 11f
                    setTextColor(Color.parseColor("#34D399"))
                    background = flatCardDrawable("#0B241E", "#155E4B", 10f)
                    setTypeface(sansFont, Typeface.BOLD)
                    stateListAnimator = null
                    elevation = 0f
                    outlineProvider = null
                    isAllCaps = false
                    minimumHeight = (48 * d).toInt()
                    setPadding((10 * d).toInt(), 0, (10 * d).toInt(), 0)
                    layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1.2f).apply {
                        marginEnd = (6 * d).toInt()
                    }
                }
                val btnDelete = Button(this@AdminPanelActivity).apply {
                    textSize = 11f
                    setTypeface(sansFont, Typeface.BOLD)
                    stateListAnimator = null
                    elevation = 0f
                    outlineProvider = null
                    isAllCaps = false
                    minimumHeight = (48 * d).toInt()
                    setPadding((10 * d).toInt(), 0, (10 * d).toInt(), 0)
                    layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f)
                }
                actRow.addView(btnApprovePaid)
                actRow.addView(btnDelete)
                row.addView(tvTitle)
                row.addView(tvEmailSeen)
                row.addView(actRow)

                holder = UserHolder(tvTitle, tvEmailSeen, btnApprovePaid, btnDelete)
                row.tag = holder
            } else {
                row = convertView as LinearLayout
                holder = row.tag as UserHolder
            }

            val user = items[position]
            holder.tvTitle.text = "${user.displayName} (v${user.appVersion})"
            val seenStr = if (user.lastSeenAt > 0L) fmt.format(Date(user.lastSeenAt)) else "—"
            holder.tvEmailSeen.text = "${user.email.ifBlank { user.uid }} • $seenStr"

            val hasEmail = user.email.isNotBlank()
            holder.btnApprovePaid.isEnabled = hasEmail
            holder.btnApprovePaid.alpha = if (hasEmail) 1f else 0.45f
            holder.btnApprovePaid.setOnClickListener {
                etApprovalEmail.setText(user.email)
                etApprovalName.setText(user.displayName)
                mainScrollView.post {
                    mainScrollView.smoothScrollTo(0, paidApprovalCard.top)
                    etApprovalLimit.requestFocus()
                }
                Toast.makeText(
                    this@AdminPanelActivity,
                    "🔑 ${user.email} সেট হয়েছে — লিমিট ও সময় দিয়ে Approve করুন!",
                    Toast.LENGTH_SHORT
                ).show()
            }

            val isSelfAdmin = user.uid == currentAdminUid ||
                user.email.equals(AdminControlManager.ADMIN_EMAIL, ignoreCase = true)
            holder.btnDelete.text = if (isSelfAdmin) "👑 Admin" else "🗑️ Delete"
            holder.btnDelete.contentDescription = "Delete user ${user.email.ifBlank { user.displayName }}"
            holder.btnDelete.isEnabled = !isSelfAdmin
            holder.btnDelete.alpha = if (isSelfAdmin) 0.65f else 1f
            holder.btnDelete.setTextColor(Color.parseColor(if (isSelfAdmin) "#CBD5E1" else "#FDA4AF"))
            holder.btnDelete.background = if (isSelfAdmin) {
                flatCardDrawable("#161F33", "#324466", 10f)
            } else {
                flatCardDrawable("#26111B", "#6B1D35", 10f)
            }
            holder.btnDelete.setOnClickListener {
                val label = user.email.ifBlank { user.displayName }
                AlertDialog.Builder(this@AdminPanelActivity)
                    .setTitle("ইউজার ডিলিট করবেন?")
                    .setMessage("$label কে Signed-In Users লিস্ট (Firestore) থেকে মুছে ফেলতে চান?")
                    .setPositiveButton("ডিলিট করুন") { _, _ ->
                        AdminControlManager.deleteUserForAdmin(this@AdminPanelActivity, user.uid) { res ->
                            runOnUiThread {
                                res.onSuccess {
                                    latestUsers = latestUsers.filterNot { it.uid == user.uid }
                                    renderUsers(d)
                                    Toast.makeText(
                                        this@AdminPanelActivity,
                                        "🗑️ $label মুছে ফেলা হয়েছে!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        this@AdminPanelActivity,
                                        err.localizedMessage ?: "Failed",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                    .setNegativeButton("বাতিল", null)
                    .show()
            }

            return row
        }
    }

    private class UserHolder(
        val tvTitle: TextView,
        val tvEmailSeen: TextView,
        val btnApprovePaid: Button,
        val btnDelete: Button
    )
}
