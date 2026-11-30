package com.my.apk

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.Keep
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

object AdminControlManager {

    const val WORK_FACEBOOK = "facebook"
    const val WORK_FB_OLD = "fb_old"
    const val WORK_FB_NEW = "fb_new"
    const val WORK_META = "meta"
    const val WORK_INSTAGRAM = "instagram"
    const val WORK_META_AI = "meta_ai"
    const val WORK_META_CREATOR = "meta_creator"
    const val WORK_META_AI_PAID = "meta_ai_paid"
    const val WORK_META_IG_ANY = "meta_ig_any"

    const val ADMIN_EMAIL = "arafatvhai64@gmail.com"
    const val ADMIN_TELEGRAM_ID = "@Arafat_bhai09"
    val TELEGRAM_CHANNEL_URL: String get() = SecureApiVault.telegramChannelUrl()

    private const val COLLECTION_CONFIG = "app_config"
    private const val DOC_CONTROL = "control"
    private const val DOC_NOTICE = "notice"
    private const val COLLECTION_USERS = "users"
    private const val COLLECTION_META_PAID_APPROVALS = "meta_paid_approvals"
    private const val COLLECTION_META_PAID_TRIALS = "meta_paid_trials"

    const val META_PAID_FREE_TRIAL_LIMIT = 30

    private val EMAIL_DOC_REGEX = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")
    private const val LIFETIME_EXPIRES_MS = 4102444800000L // 2100-01-01T00:00:00Z

    const val UNIT_MIN = "MIN"
    const val UNIT_HOUR = "HOUR"
    const val UNIT_DAY = "DAY"
    const val UNIT_LIFETIME = "LIFETIME"

    private const val PREFS_NAME = "smart_earning_z_admin_ctl_v2"
    private const val KEY_APP_ENABLED = "app_enabled"
    private const val KEY_APP_OFF_TITLE = "app_off_title"
    private const val KEY_APP_OFF_MSG = "app_off_msg"
    private const val KEY_ALL_WORKS_ENABLED = "all_works_enabled"
    private const val KEY_WORK_FB_ENABLED = "work_fb_enabled"
    private const val KEY_WORK_FB_OLD_ENABLED = "work_fb_old_enabled"
    private const val KEY_WORK_FB_NEW_ENABLED = "work_fb_new_enabled"
    private const val KEY_WORK_META_ENABLED = "work_meta_enabled"
    private const val KEY_WORK_IG_ENABLED = "work_ig_enabled"
    private const val KEY_WORK_META_AI_ENABLED = "work_meta_ai_enabled"
    private const val KEY_WORK_META_CREATOR_ENABLED = "work_meta_creator_enabled"
    private const val KEY_WORK_META_AI_PAID_ENABLED = "work_meta_ai_paid_enabled"
    private const val KEY_WORK_OFF_MSG = "work_off_msg"
    private const val KEY_MIN_APP_VERSION = "min_app_version"
    private const val KEY_UPDATE_MESSAGE = "update_message"
    private const val KEY_UPDATE_URL = "update_url"
    private const val KEY_LAST_NOTICE_ID = "last_delivered_notice_id"
    private const val KEY_SEEN_NOTICE_IDS = "seen_notice_ids_csv"

    const val DEFAULT_MIN_APP_VERSION = "1.0"
    const val DEFAULT_UPDATE_MESSAGE = "অ্যাপের নতুন ভার্সন এসেছে! কাজ চালিয়ে যেতে অনুগ্রহ করে নতুন APK ডাউনলোড করে ইনস্টল করুন।"

    private const val NOTICE_CHANNEL_ID = "smart_earning_z_admin_notices"
    private const val NOTICE_CHANNEL_NAME = "Admin Notices & Updates"

    @Keep
    data class ControlState(
        val appEnabled: Boolean = true,
        val appOffTitle: String = "APP TEMPORARILY OFF",
        val appOffMessage: String = "অ্যাডমিন সাময়িকভাবে অ্যাপটি বন্ধ রেখেছেন। চালু হলে অটোমেটিক খুলে যাবে।",
        val allWorksEnabled: Boolean = true,
        val workFacebookEnabled: Boolean = true,
        val workFbOldEnabled: Boolean = true,
        val workFbNewEnabled: Boolean = true,
        val workMetaEnabled: Boolean = true,
        val workInstagramEnabled: Boolean = true,
        val workMetaAiEnabled: Boolean = true,
        val workMetaCreatorEnabled: Boolean = true,
        val workMetaAiPaidEnabled: Boolean = true,
        val workOffMessage: String = "এই কাজটি বর্তমানে অ্যাডমিন বন্ধ রেখেছেন।",
        val minAppVersion: String = DEFAULT_MIN_APP_VERSION,
        val updateMessage: String = DEFAULT_UPDATE_MESSAGE,
        val updateUrl: String = "",
        val updatedAt: Long = 0L
    ) {
        fun isWorkAllowed(workKey: String): Boolean {
            if (!appEnabled || !allWorksEnabled) return false
            return when (workKey) {
                WORK_FACEBOOK -> workFacebookEnabled && (workFbOldEnabled || workFbNewEnabled)
                WORK_FB_OLD -> workFacebookEnabled && workFbOldEnabled
                WORK_FB_NEW -> workFacebookEnabled && workFbNewEnabled
                WORK_META -> workMetaEnabled
                WORK_INSTAGRAM -> workInstagramEnabled
                WORK_META_AI -> workMetaAiEnabled
                WORK_META_CREATOR -> workMetaCreatorEnabled
                WORK_META_AI_PAID -> workMetaAiPaidEnabled
                WORK_META_IG_ANY ->
                    workMetaEnabled || workInstagramEnabled || workMetaAiEnabled || workMetaCreatorEnabled || workMetaAiPaidEnabled
                else -> true
            }
        }
    }

    @Keep
    data class NoticeData(
        val noticeId: String = "",
        val title: String = "",
        val body: String = "",
        val link: String = "",
        val active: Boolean = false,
        val sentAt: Long = 0L
    )

    @Keep
    @IgnoreExtraProperties
    data class UserRecord(
        val uid: String = "",
        val displayName: String = "",
        val email: String = "",
        val appVersion: String = BuildConfig.VERSION_NAME,
        val deviceId: String = "",
        val lastSeenAt: Long = 0L
    )

    @Keep
    @IgnoreExtraProperties
    data class MetaPaidApprovalRecord(
        val email: String = "",
        val userName: String = "",
        val durationValue: Int = 0,
        val durationUnit: String = UNIT_HOUR,
        val isLifetime: Boolean = false,
        val accountLimit: Int = 0,
        val accountsUsed: Int = 0,
        val approvedAtMs: Long = 0L,
        val expiresAtMs: Long = 0L,
        val active: Boolean = false
    ) {
        fun isTimeValid(nowMs: Long = currentTrustedTimeMs()): Boolean {
            return active && email.isNotBlank() && (isLifetime || expiresAtMs > nowMs)
        }

        fun remainingAccounts(): Int = (accountLimit - accountsUsed).coerceAtLeast(0)

        fun isValidToRun(nowMs: Long = currentTrustedTimeMs()): Boolean {
            return isTimeValid(nowMs) && remainingAccounts() > 0
        }

        fun remainingTimeLabel(nowMs: Long = currentTrustedTimeMs()): String {
            if (!active) return "⏸️ Stopped"
            if (isLifetime) return "♾️ Lifetime"
            val rem = expiresAtMs - nowMs
            if (rem <= 0L) return "⌛ Expired"
            val totalMinutes = (rem / 60_000L).coerceAtLeast(1L)
            val days = totalMinutes / 1440L
            val hrs = (totalMinutes % 1440L) / 60L
            val mins = totalMinutes % 60L
            return when {
                days > 0 -> "${days}d ${hrs}h"
                hrs > 0 -> "${hrs}h ${mins}m"
                else -> "${mins}m"
            }
        }

        fun grantedDurationLabel(): String {
            return when (durationUnit) {
                UNIT_LIFETIME -> "Lifetime"
                UNIT_DAY -> "${durationValue}d"
                UNIT_HOUR -> "${durationValue}h"
                UNIT_MIN -> "${durationValue}m"
                else -> "${durationValue}h"
            }
        }
    }

    @Keep
    @IgnoreExtraProperties
    data class MetaPaidTrialRecord(
        val email: String = "",
        val trialLimit: Int = META_PAID_FREE_TRIAL_LIMIT,
        val trialUsed: Int = 0,
        val createdAtMs: Long = 0L,
        val updatedAtMs: Long = 0L
    ) {
        fun remainingTrialAccounts(): Int = (trialLimit - trialUsed).coerceIn(0, META_PAID_FREE_TRIAL_LIMIT)
        fun isExhausted(): Boolean = remainingTrialAccounts() <= 0
    }

    class GuardHandle internal constructor(
        private val listener: (ControlState) -> Unit,
        private val cleanup: () -> Unit
    ) {
        fun detach() {
            removeListener(listener)
            cleanup()
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<(ControlState) -> Unit>()
    private val paidApprovalListeners = CopyOnWriteArrayList<(MetaPaidApprovalRecord?) -> Unit>()
    private val firestoreErrorListeners = CopyOnWriteArrayList<(String?) -> Unit>()
    private val initialized = AtomicBoolean(false)
    private val syncLock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var firestoreDb: FirebaseFirestore? = null

    private var controlRegistration: ListenerRegistration? = null
    private var noticeRegistration: ListenerRegistration? = null
    private var paidApprovalRegistration: ListenerRegistration? = null
    private var paidTrialRegistration: ListenerRegistration? = null
    private var activeListeningUid: String? = null
    private var activeListeningEmail: String? = null
    private var syncedSessionUid: String? = null

    @Volatile
    private var serverClockAnchorMs: Long = 0L

    @Volatile
    private var elapsedAtAnchorMs: Long = 0L

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val ctx = appContext ?: return@AuthStateListener
        val user = firebaseAuth.currentUser
        if (user != null && user.uid.isNotBlank()) {
            startFirestoreListeners(ctx, user)
        } else {
            stopFirestoreListeners()
        }
    }

    @Volatile
    var currentState: ControlState = ControlState()
        private set

    @Volatile
    var currentDeviceId: String = ""
        private set

    @Volatile
    var currentMetaPaidApproval: MetaPaidApprovalRecord? = null
        private set

    @Volatile
    var currentMetaPaidTrial: MetaPaidTrialRecord? = null
        private set

    @Volatile
    var isMetaPaidTrialLoaded: Boolean = false
        private set

    private val listenerErrors = java.util.concurrent.ConcurrentHashMap<String, String>()

    @Volatile
    var lastFirestoreError: String? = null
        private set

    fun normalizeEmailKey(rawEmail: String?): String {
        return rawEmail?.trim()?.lowercase(Locale.US).orEmpty()
    }

    fun isValidEmailKey(emailLower: String): Boolean {
        return emailLower.length in 5..254 && EMAIL_DOC_REGEX.matches(emailLower)
    }

    fun formatFirestoreErrorMessage(err: Throwable): String {
        val code = (err as? com.google.firebase.firestore.FirebaseFirestoreException)?.code
        return when (code) {
            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firestore Permission Denied: Firebase Console → Firestore → Rules-এ আপডেটেড firestore.rules Publish করুন।"
            com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND,
            com.google.firebase.firestore.FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Firestore Database পাওয়া যায়নি: Firebase Console-এ Firestore Database Enable করুন।"
            com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Firestore সার্ভারে সংযোগ পাওয়া যাচ্ছে না (ইন্টারনেট চেক করুন)।"
            else -> err.localizedMessage ?: err.toString()
        }
    }

    private fun setListenerError(sourceKey: String, err: Throwable?) {
        if (err == null) {
            listenerErrors.remove(sourceKey)
        } else {
            listenerErrors[sourceKey] = formatFirestoreErrorMessage(err)
        }
        val next = listenerErrors.values.firstOrNull()
        if (lastFirestoreError != next) {
            lastFirestoreError = next
            mainHandler.post {
                for (l in firestoreErrorListeners) {
                    try { l(next) } catch (_: Exception) {}
                }
            }
        }
    }

    private fun clearAllListenerErrors() {
        listenerErrors.clear()
        if (lastFirestoreError != null) {
            lastFirestoreError = null
            mainHandler.post {
                for (l in firestoreErrorListeners) {
                    try { l(null) } catch (_: Exception) {}
                }
            }
        }
    }

    private fun updateServerClockAnchor(serverTimeMs: Long) {
        if (serverTimeMs <= 0L) return
        if (serverTimeMs > currentTrustedTimeMs()) {
            serverClockAnchorMs = serverTimeMs
            elapsedAtAnchorMs = SystemClock.elapsedRealtime()
        }
    }

    fun currentTrustedTimeMs(): Long {
        val sysNow = System.currentTimeMillis()
        val anchor = serverClockAnchorMs
        if (anchor > 0L) {
            val delta = (SystemClock.elapsedRealtime() - elapsedAtAnchorMs).coerceAtLeast(0L)
            return maxOf(anchor + delta, sysNow)
        }
        return sysNow
    }

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        getDatabase(ctx)
        if (initialized.compareAndSet(false, true)) {
            loadCachedState(ctx)
            ensureNoticeChannel(ctx)
            Firebase.auth.addAuthStateListener(authStateListener)
            val currentUser = Firebase.auth.currentUser
            if (currentUser != null && currentUser.uid.isNotBlank()) {
                startFirestoreListeners(ctx, currentUser)
            }
        }
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    fun getDatabase(context: Context): FirebaseFirestore {
        return firestoreDb ?: run {
            val dbId = context.applicationContext.getString(R.string.firestore_database_id).trim()
            if (dbId.isEmpty() || dbId == "(default)") {
                FirebaseFirestore.getInstance()
            } else {
                FirebaseFirestore.getInstance(dbId)
            }
        }.also { firestoreDb = it }
    }

    private fun startFirestoreListeners(context: Context, user: FirebaseUser) {
        val uid = user.uid
        if (uid.isBlank()) return
        val emailKey = normalizeEmailKey(user.email)
        val canListenPaidApproval = user.isEmailVerified && isValidEmailKey(emailKey)
        val db = getDatabase(context)

        synchronized(syncLock) {
            val alreadyListening =
                activeListeningUid == uid &&
                controlRegistration != null &&
                noticeRegistration != null &&
                (!canListenPaidApproval || (activeListeningEmail == emailKey && paidApprovalRegistration != null && paidTrialRegistration != null))
            if (alreadyListening) {
                return
            }
            stopFirestoreListenersLocked()
            activeListeningUid = uid

            val controlPath = "$COLLECTION_CONFIG/$DOC_CONTROL"
            controlRegistration = db.collection(COLLECTION_CONFIG).document(DOC_CONTROL)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        if (Firebase.auth.currentUser?.uid == uid) {
                            handleFirestoreError(error, OperationType.GET, controlPath)
                            setListenerError("control", error)
                        }
                        return@addSnapshotListener
                    }
                    setListenerError("control", null)
                    if (snapshot != null && snapshot.exists()) {
                        applyControlSnapshot(context, snapshot)
                    }
                }

            val noticePath = "$COLLECTION_CONFIG/$DOC_NOTICE"
            noticeRegistration = db.collection(COLLECTION_CONFIG).document(DOC_NOTICE)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        if (Firebase.auth.currentUser?.uid == uid) {
                            handleFirestoreError(error, OperationType.GET, noticePath)
                            setListenerError("notice", error)
                        }
                        return@addSnapshotListener
                    }
                    setListenerError("notice", null)
                    if (snapshot != null && snapshot.exists()) {
                        applyNoticeSnapshot(context, snapshot)
                    }
                }

            if (canListenPaidApproval) {
                activeListeningEmail = emailKey
                val paidPath = "$COLLECTION_META_PAID_APPROVALS/$emailKey"
                paidApprovalRegistration = db.collection(COLLECTION_META_PAID_APPROVALS)
                    .document(emailKey)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            if (Firebase.auth.currentUser?.uid == uid) {
                                handleFirestoreError(error, OperationType.GET, paidPath)
                            }
                            return@addSnapshotListener
                        }
                        applyPaidApprovalSnapshot(snapshot)
                    }

                val trialPath = "$COLLECTION_META_PAID_TRIALS/$emailKey"
                paidTrialRegistration = db.collection(COLLECTION_META_PAID_TRIALS)
                    .document(emailKey)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            if (Firebase.auth.currentUser?.uid == uid) {
                                handleFirestoreError(error, OperationType.GET, trialPath)
                            }
                            return@addSnapshotListener
                        }
                        applyPaidTrialSnapshot(snapshot)
                    }
            } else {
                activeListeningEmail = null
                currentMetaPaidApproval = null
                currentMetaPaidTrial = null
                isMetaPaidTrialLoaded = false
                notifyPaidApprovalListeners(null)
            }

            val myDevId = DeviceIdHelper.getDeviceIdForUser(context, uid)
            currentDeviceId = myDevId

            if (syncedSessionUid != uid) {
                syncUserSession(context, db, user, myDevId)
            }
        }
    }

    fun syncCurrentUserNow(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val user = Firebase.auth.currentUser ?: return
        val uid = user.uid
        if (uid.isBlank()) return
        val db = getDatabase(ctx)
        val myDevId = DeviceIdHelper.getDeviceIdForUser(ctx, uid)
        currentDeviceId = myDevId
        syncedSessionUid = null
        syncUserSession(ctx, db, user, myDevId)
    }

    fun restartFirestoreListeners(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val user = Firebase.auth.currentUser
        synchronized(syncLock) {
            stopFirestoreListenersLocked()
            if (user != null && user.uid.isNotBlank()) {
                startFirestoreListeners(ctx, user)
            }
        }
        notifyListeners(currentState)
    }

    fun stopFirestoreListeners() {
        synchronized(syncLock) {
            stopFirestoreListenersLocked()
        }
    }

    private fun stopFirestoreListenersLocked() {
        controlRegistration?.remove()
        controlRegistration = null
        noticeRegistration?.remove()
        noticeRegistration = null
        paidApprovalRegistration?.remove()
        paidApprovalRegistration = null
        paidTrialRegistration?.remove()
        paidTrialRegistration = null
        activeListeningUid = null
        activeListeningEmail = null
        syncedSessionUid = null
        currentDeviceId = ""
        currentMetaPaidApproval = null
        currentMetaPaidTrial = null
        isMetaPaidTrialLoaded = false
        clearAllListenerErrors()
        notifyPaidApprovalListeners(null)
    }

    private fun syncUserSession(
        context: Context,
        db: FirebaseFirestore,
        user: FirebaseUser,
        deviceId: String
    ) {
        val uid = user.uid
        if (uid.isBlank()) return
        val docPath = "$COLLECTION_USERS/$uid"
        val docRef = db.collection(COLLECTION_USERS).document(uid)
        val appVersion = try {
            val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            (pkgInfo.versionName ?: BuildConfig.VERSION_NAME).take(32)
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }
        val safeName = (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore('@')
            ?: "User").take(100)
        val safeEmail = user.email?.takeIf { it.isNotBlank() }?.take(254)
        val safeDeviceId = deviceId.takeIf { it.isNotBlank() }?.take(64)

        val writeUserDoc: (Boolean) -> Unit = { existsOnServer ->
            if (Firebase.auth.currentUser?.uid == uid) {
                if (existsOnServer) {
                    val updatePayload = buildMap<String, Any> {
                        put("uid", uid)
                        put("displayName", safeName)
                        if (safeEmail != null) put("email", safeEmail)
                        if (safeDeviceId != null) put("deviceId", safeDeviceId)
                        put("appVersion", appVersion)
                        put("lastSeenAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(updatePayload)
                        .addOnSuccessListener {
                            if (Firebase.auth.currentUser?.uid == uid) {
                                syncedSessionUid = uid
                                setListenerError("sync", null)
                            }
                        }
                        .addOnFailureListener { e ->
                            if (Firebase.auth.currentUser?.uid == uid) {
                                syncedSessionUid = null
                                handleFirestoreError(e, OperationType.UPDATE, docPath)
                                setListenerError("sync", e)
                            }
                        }
                } else {
                    val createPayload = buildMap<String, Any> {
                        put("uid", uid)
                        put("displayName", safeName)
                        if (safeEmail != null) put("email", safeEmail)
                        if (safeDeviceId != null) put("deviceId", safeDeviceId)
                        put("appVersion", appVersion)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("lastSeenAt", FieldValue.serverTimestamp())
                    }
                    docRef.set(createPayload)
                        .addOnSuccessListener {
                            if (Firebase.auth.currentUser?.uid == uid) {
                                syncedSessionUid = uid
                                setListenerError("sync", null)
                            }
                        }
                        .addOnFailureListener { e ->
                            if (Firebase.auth.currentUser?.uid == uid) {
                                syncedSessionUid = null
                                handleFirestoreError(e, OperationType.CREATE, docPath)
                                setListenerError("sync", e)
                            }
                        }
                }
            }
        }

        docRef.get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                if (Firebase.auth.currentUser?.uid != uid) return@addOnSuccessListener
                snapshot.getTimestamp("lastSeenAt")?.toDate()?.time?.let { updateServerClockAnchor(it) }
                writeUserDoc(snapshot.exists())
            }
            .addOnFailureListener { serverErr ->
                docRef.get()
                    .addOnSuccessListener { cachedSnapshot ->
                        if (Firebase.auth.currentUser?.uid != uid) return@addOnSuccessListener
                        cachedSnapshot.getTimestamp("lastSeenAt")?.toDate()?.time?.let { updateServerClockAnchor(it) }
                        writeUserDoc(cachedSnapshot.exists())
                    }
                    .addOnFailureListener { e ->
                        if (Firebase.auth.currentUser?.uid == uid) {
                            syncedSessionUid = null
                            handleFirestoreError(serverErr, OperationType.GET, docPath)
                            setListenerError("sync", e)
                        }
                    }
            }
    }

    // --- Admin Panel Firestore Actions (Strictly Verified by firestore.rules) ---

    fun saveControlConfig(
        context: Context,
        state: ControlState,
        onComplete: (Result<Unit>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can modify controls.")))
            return
        }
        val cleanMinVersion = normalizeVersionString(state.minAppVersion)
        if (cleanMinVersion.isEmpty()) {
            onComplete(Result.failure(IllegalArgumentException("সঠিক Minimum Version দিন (যেমন 1.0, 1.1, 1.2)।")))
            return
        }
        val rawUrl = state.updateUrl.trim().take(500)
        val cleanUrl = when {
            rawUrl.isEmpty() -> ""
            rawUrl.startsWith("https://", ignoreCase = true) || rawUrl.startsWith("http://", ignoreCase = true) -> rawUrl
            rawUrl.contains('.') && !rawUrl.contains(' ') -> "https://$rawUrl".take(500)
            else -> {
                onComplete(Result.failure(IllegalArgumentException("ডাউনলোড লিংক অবশ্যই http:// বা https:// দিয়ে শুরু হতে হবে।")))
                return
            }
        }
        val cleanUpdateMsg = state.updateMessage.trim().ifBlank { DEFAULT_UPDATE_MESSAGE }.take(500)
        val db = getDatabase(context)
        val docPath = "$COLLECTION_CONFIG/$DOC_CONTROL"
        val payload = mapOf(
            "appEnabled" to state.appEnabled,
            "appOffTitle" to state.appOffTitle.trim().ifBlank { "APP TEMPORARILY OFF" }.take(120),
            "appOffMessage" to state.appOffMessage.trim().take(500),
            "allWorksEnabled" to state.allWorksEnabled,
            "workFacebookEnabled" to state.workFacebookEnabled,
            "workFbOldEnabled" to state.workFbOldEnabled,
            "workFbNewEnabled" to state.workFbNewEnabled,
            "workMetaEnabled" to state.workMetaEnabled,
            "workInstagramEnabled" to state.workInstagramEnabled,
            "workMetaAiEnabled" to state.workMetaAiEnabled,
            "workMetaCreatorEnabled" to state.workMetaCreatorEnabled,
            "workMetaAiPaidEnabled" to state.workMetaAiPaidEnabled,
            "workOffMessage" to state.workOffMessage.trim().take(500),
            "minAppVersion" to cleanMinVersion,
            "updateMessage" to cleanUpdateMsg,
            "updateUrl" to cleanUrl,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection(COLLECTION_CONFIG).document(DOC_CONTROL)
            .set(payload)
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.WRITE, docPath)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    fun sendNotice(
        context: Context,
        title: String,
        body: String,
        link: String,
        onComplete: (Result<String>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can broadcast notices.")))
            return
        }
        val cleanTitle = title.trim().take(150)
        val cleanBody = body.trim().take(1000)
        val cleanLink = link.trim().take(500)
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) {
            onComplete(Result.failure(IllegalArgumentException("Notice Title বা Message লিখুন।")))
            return
        }
        if (cleanLink.isNotEmpty() && !cleanLink.startsWith("https://", true) && !cleanLink.startsWith("http://", true)) {
            onComplete(Result.failure(IllegalArgumentException("Link অবশ্যই http:// বা https:// দিয়ে শুরু হতে হবে।")))
            return
        }

        val noticeId = "notice_${System.currentTimeMillis()}"
        val docPath = "$COLLECTION_CONFIG/$DOC_NOTICE"
        val payload = mapOf(
            "noticeId" to noticeId,
            "title" to cleanTitle,
            "body" to cleanBody,
            "link" to cleanLink,
            "active" to true,
            "sentAt" to FieldValue.serverTimestamp()
        )
        getDatabase(context).collection(COLLECTION_CONFIG).document(DOC_NOTICE)
            .set(payload)
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(noticeId))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.WRITE, docPath)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    fun clearNotice(
        context: Context,
        onComplete: (Result<Unit>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can clear notices.")))
            return
        }
        val docPath = "$COLLECTION_CONFIG/$DOC_NOTICE"
        val payload = mapOf(
            "noticeId" to "",
            "title" to "",
            "body" to "",
            "link" to "",
            "active" to false,
            "sentAt" to FieldValue.serverTimestamp()
        )
        getDatabase(context).collection(COLLECTION_CONFIG).document(DOC_NOTICE)
            .set(payload)
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.WRITE, docPath)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    fun observeLatestNoticeForAdmin(
        context: Context,
        onUpdate: (NoticeData?) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        if (!isCurrentUserAdmin()) {
            onError("Admin access required.")
            return null
        }
        val docPath = "$COLLECTION_CONFIG/$DOC_NOTICE"
        return getDatabase(context).collection(COLLECTION_CONFIG).document(DOC_NOTICE)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (isCurrentUserAdmin()) {
                        handleFirestoreError(error, OperationType.GET, docPath)
                        setListenerError("admin_notice", error)
                    }
                    onError(formatFirestoreErrorMessage(error))
                    return@addSnapshotListener
                }
                setListenerError("admin_notice", null)
                if (snapshot == null || !snapshot.exists()) {
                    onUpdate(null)
                } else {
                    val sentAtMillis = snapshot.getTimestamp(
                        "sentAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L
                    onUpdate(
                        NoticeData(
                            noticeId = snapshot.getString("noticeId") ?: "",
                            title = snapshot.getString("title") ?: "",
                            body = snapshot.getString("body") ?: "",
                            link = snapshot.getString("link") ?: "",
                            active = snapshot.getBoolean("active") ?: false,
                            sentAt = sentAtMillis
                        )
                    )
                }
            }
    }

    fun observeUsersForAdmin(
        context: Context,
        onUpdate: (List<UserRecord>) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration? {
        if (!isCurrentUserAdmin()) {
            onError("Admin access required.")
            return null
        }
        return getDatabase(context).collection(COLLECTION_USERS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (isCurrentUserAdmin()) {
                        handleFirestoreError(error, OperationType.LIST, COLLECTION_USERS)
                        setListenerError("admin_users", error)
                    }
                    onError(formatFirestoreErrorMessage(error))
                    return@addSnapshotListener
                }
                setListenerError("admin_users", null)
                val users = snapshot?.documents?.map { doc ->
                    val seenMillis = doc.getTimestamp(
                        "lastSeenAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L
                    UserRecord(
                        uid = doc.getString("uid") ?: doc.id,
                        displayName = doc.getString("displayName") ?: "User",
                        email = doc.getString("email") ?: "",
                        appVersion = doc.getString("appVersion") ?: "1.0",
                        deviceId = doc.getString("deviceId") ?: "",
                        lastSeenAt = seenMillis
                    )
                }?.sortedByDescending { it.lastSeenAt } ?: emptyList()
                onUpdate(users)
            }
    }

    fun refreshUsersForAdmin(
        context: Context,
        onUpdate: (List<UserRecord>) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onError("Admin access required.")
            return
        }
        getDatabase(context).collection(COLLECTION_USERS)
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                setListenerError("admin_users", null)
                val users = snapshot.documents.map { doc ->
                    val seenMillis = doc.getTimestamp(
                        "lastSeenAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: 0L
                    UserRecord(
                        uid = doc.getString("uid") ?: doc.id,
                        displayName = doc.getString("displayName") ?: "User",
                        email = doc.getString("email") ?: "",
                        appVersion = doc.getString("appVersion") ?: "1.0",
                        deviceId = doc.getString("deviceId") ?: "",
                        lastSeenAt = seenMillis
                    )
                }.sortedByDescending { it.lastSeenAt }
                onUpdate(users)
            }
            .addOnFailureListener { error ->
                if (isCurrentUserAdmin()) {
                    handleFirestoreError(error, OperationType.LIST, COLLECTION_USERS)
                    setListenerError("admin_users", error)
                }
                onError(formatFirestoreErrorMessage(error))
            }
    }

    fun deleteUserForAdmin(
        context: Context,
        userId: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can delete users.")))
            return
        }
        val cleanUid = userId.trim()
        if (cleanUid.length < 6 || cleanUid.length > 128 || !cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            onComplete(Result.failure(IllegalArgumentException("Invalid User ID")))
            return
        }
        val docPath = "$COLLECTION_USERS/$cleanUid"
        getDatabase(context).collection(COLLECTION_USERS).document(cleanUid)
            .delete()
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, docPath)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    // --- Email-Based Approval System ONLY for 5. Meta Ai Paid ---

    fun approveEmailForMetaPaid(
        context: Context,
        rawEmail: String,
        userName: String,
        accountLimit: Int,
        durationValue: Int,
        durationUnit: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can approve Paid users.")))
            return
        }
        val cleanEmail = normalizeEmailKey(rawEmail)
        if (!isValidEmailKey(cleanEmail)) {
            onComplete(Result.failure(IllegalArgumentException("সঠিক Sign-Up Email লিখুন (যেমন user@gmail.com)")))
            return
        }
        val cleanName = userName.trim().ifBlank { cleanEmail.substringBefore('@') }.take(80)
        val safeLimit = accountLimit.coerceIn(1, 1_000_000)
        val cleanUnit = when (durationUnit.uppercase(Locale.US)) {
            UNIT_MIN, UNIT_HOUR, UNIT_DAY, UNIT_LIFETIME -> durationUnit.uppercase(Locale.US)
            else -> UNIT_HOUR
        }
        val isLifetime = cleanUnit == UNIT_LIFETIME
        val safeValue = if (isLifetime) 0 else durationValue.coerceIn(1, 100_000)

        val nowMs = currentTrustedTimeMs()
        val expiresAtMs = when (cleanUnit) {
            UNIT_MIN -> nowMs + safeValue.toLong() * 60_000L
            UNIT_HOUR -> nowMs + safeValue.toLong() * 3_600_000L
            UNIT_DAY -> nowMs + safeValue.toLong() * 86_400_000L
            else -> LIFETIME_EXPIRES_MS
        }

        val docPath = "$COLLECTION_META_PAID_APPROVALS/$cleanEmail"
        val payload = mapOf(
            "email" to cleanEmail,
            "userName" to cleanName,
            "durationValue" to safeValue,
            "durationUnit" to cleanUnit,
            "isLifetime" to isLifetime,
            "accountLimit" to safeLimit,
            "accountsUsed" to 0,
            "approvedAt" to FieldValue.serverTimestamp(),
            "expiresAt" to Timestamp(Date(expiresAtMs)),
            "active" to true
        )
        getDatabase(context).collection(COLLECTION_META_PAID_APPROVALS).document(cleanEmail)
            .set(payload)
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.WRITE, docPath)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    fun setMetaPaidApprovalActive(
        context: Context,
        rawEmail: String,
        active: Boolean,
        onComplete: (Result<Unit>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can stop or start approvals.")))
            return
        }
        val cleanEmail = normalizeEmailKey(rawEmail)
        if (!isValidEmailKey(cleanEmail)) {
            onComplete(Result.failure(IllegalArgumentException("Invalid Email")))
            return
        }
        val docPath = "$COLLECTION_META_PAID_APPROVALS/$cleanEmail"
        getDatabase(context).collection(COLLECTION_META_PAID_APPROVALS).document(cleanEmail)
            .update(mapOf("active" to active))
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    fun deleteMetaPaidApproval(
        context: Context,
        rawEmail: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can revoke approvals.")))
            return
        }
        val cleanEmail = normalizeEmailKey(rawEmail)
        if (!isValidEmailKey(cleanEmail)) {
            onComplete(Result.failure(IllegalArgumentException("Invalid Email")))
            return
        }
        val docPath = "$COLLECTION_META_PAID_APPROVALS/$cleanEmail"
        getDatabase(context).collection(COLLECTION_META_PAID_APPROVALS).document(cleanEmail)
            .delete()
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, docPath)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    fun deleteExpiredMetaPaidApprovals(
        context: Context,
        records: List<MetaPaidApprovalRecord>,
        onComplete: (Result<Int>) -> Unit
    ) {
        if (!isCurrentUserAdmin()) {
            onComplete(Result.failure(SecurityException("Only admin can clean up approvals.")))
            return
        }
        val nowMs = currentTrustedTimeMs()
        val expired = records.filter { !it.isTimeValid(nowMs) && isValidEmailKey(it.email) }
        if (expired.isEmpty()) {
            onComplete(Result.success(0))
            return
        }
        val db = getDatabase(context)
        val batch = db.batch()
        expired.take(400).forEach { rec ->
            batch.delete(db.collection(COLLECTION_META_PAID_APPROVALS).document(rec.email))
        }
        batch.commit()
            .addOnSuccessListener {
                setListenerError("write", null)
                onComplete(Result.success(expired.size.coerceAtMost(400)))
            }
            .addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, COLLECTION_META_PAID_APPROVALS)
                setListenerError("write", e)
                onComplete(Result.failure(IllegalStateException(formatFirestoreErrorMessage(e), e)))
            }
    }

    fun observeAllMetaPaidApprovalsForAdmin(
        context: Context,
        onUpdate: (List<MetaPaidApprovalRecord>) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration? {
        if (!isCurrentUserAdmin()) {
            onError("Admin access required.")
            return null
        }
        return getDatabase(context).collection(COLLECTION_META_PAID_APPROVALS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (isCurrentUserAdmin()) {
                        handleFirestoreError(error, OperationType.LIST, COLLECTION_META_PAID_APPROVALS)
                        setListenerError("admin_paid_approvals", error)
                    }
                    onError(formatFirestoreErrorMessage(error))
                    return@addSnapshotListener
                }
                setListenerError("admin_paid_approvals", null)
                val list = snapshot?.documents?.mapNotNull { parsePaidApprovalDoc(it) }
                    ?.sortedByDescending { it.approvedAtMs }
                    ?: emptyList()
                onUpdate(list)
            }
    }

    /**
     * Deducts/counts 1 successful account from Paid Approval (if active & valid) OR from the
     * one-time 30-account Free Trial stored per Gmail on Firestore (/meta_paid_trials/{email}).
     * Never called on failed/skipped accounts. Cannot be reset by APK reinstall.
     */
    fun consumeMetaPaidSuccessSlot(
        context: Context,
        onComplete: (Result<MetaPaidApprovalRecord?>) -> Unit = {}
    ) {
        if (isCurrentUserAdmin()) {
            onComplete(Result.success(currentMetaPaidApproval))
            return
        }
        val user = Firebase.auth.currentUser
        if (user == null || !user.isEmailVerified) {
            onComplete(Result.failure(IllegalStateException("Email verification required.")))
            return
        }
        val emailKey = normalizeEmailKey(user.email)
        if (!isValidEmailKey(emailKey)) {
            onComplete(Result.failure(IllegalStateException("Invalid user email.")))
            return
        }
        val db = getDatabase(context)
        val approvalRef = db.collection(COLLECTION_META_PAID_APPROVALS).document(emailKey)
        val trialRef = db.collection(COLLECTION_META_PAID_TRIALS).document(emailKey)
        val opPath = "$COLLECTION_META_PAID_APPROVALS/$emailKey"

        db.runTransaction { tx ->
            val approvalSnap = tx.get(approvalRef)
            val trialSnap = tx.get(trialRef)

            val parsedApproval = parsePaidApprovalDoc(approvalSnap)
            val nowMs = currentTrustedTimeMs()

            if (parsedApproval != null && !parsedApproval.active) {
                throw IllegalStateException("অ্যাডমিন আপনার অ্যাক্সেস Stop করেছেন।")
            }

            if (parsedApproval != null && parsedApproval.isValidToRun(nowMs)) {
                val nextUsed = parsedApproval.accountsUsed + 1
                tx.update(approvalRef, "accountsUsed", nextUsed)
                Pair(parsedApproval.copy(accountsUsed = nextUsed), parsePaidTrialDoc(trialSnap, emailKey))
            } else {
                val existingTrial = parsePaidTrialDoc(trialSnap, emailKey)
                val usedSoFar = existingTrial?.trialUsed ?: 0
                if (usedSoFar >= META_PAID_FREE_TRIAL_LIMIT) {
                    val reason = when {
                        parsedApproval != null && !parsedApproval.isTimeValid(nowMs) ->
                            "Approval expired."
                        parsedApproval != null && parsedApproval.remainingAccounts() <= 0 ->
                            "Account limit (${parsedApproval.accountLimit}) reached."
                        else ->
                            "Free trial ($META_PAID_FREE_TRIAL_LIMIT/$META_PAID_FREE_TRIAL_LIMIT) exhausted. Admin approval required."
                    }
                    throw IllegalStateException(reason)
                }

                val nextTrialUsed = usedSoFar + 1
                if (!trialSnap.exists()) {
                    tx.set(
                        trialRef,
                        mapOf(
                            "email" to emailKey,
                            "trialLimit" to META_PAID_FREE_TRIAL_LIMIT,
                            "trialUsed" to nextTrialUsed,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        trialRef,
                        mapOf(
                            "trialUsed" to nextTrialUsed,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val updatedTrial = MetaPaidTrialRecord(
                    email = emailKey,
                    trialLimit = META_PAID_FREE_TRIAL_LIMIT,
                    trialUsed = nextTrialUsed,
                    createdAtMs = existingTrial?.createdAtMs ?: nowMs,
                    updatedAtMs = nowMs
                )
                Pair(parsedApproval, updatedTrial)
            }
        }.addOnSuccessListener { (updatedApproval, updatedTrial) ->
            if (updatedApproval != null) {
                currentMetaPaidApproval = updatedApproval
            }
            if (updatedTrial != null) {
                currentMetaPaidTrial = updatedTrial
                isMetaPaidTrialLoaded = true
            }
            notifyPaidApprovalListeners(currentMetaPaidApproval)
            onComplete(Result.success(updatedApproval))
        }.addOnFailureListener { e ->
            handleFirestoreError(e, OperationType.UPDATE, opPath)
            onComplete(Result.failure(e))
        }
    }

    fun getOrComputeCurrentDeviceId(context: Context): String {
        val uid = Firebase.auth.currentUser?.uid ?: return ""
        return currentDeviceId.ifBlank {
            DeviceIdHelper.getDeviceIdForUser(context.applicationContext, uid).also {
                currentDeviceId = it
            }
        }
    }

    fun getRemainingTrialQuota(): Int {
        if (isCurrentUserAdmin()) return Int.MAX_VALUE
        val user = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return 0
        if (!user.isEmailVerified) return 0
        val emailKey = normalizeEmailKey(user.email)
        val trial = currentMetaPaidTrial
        val used = if (trial != null && trial.email == emailKey) trial.trialUsed else 0
        return (META_PAID_FREE_TRIAL_LIMIT - used).coerceIn(0, META_PAID_FREE_TRIAL_LIMIT)
    }

    fun getTrialUsedCount(): Int {
        if (isCurrentUserAdmin()) return 0
        val emailKey = normalizeEmailKey(Firebase.auth.currentUser?.email)
        val trial = currentMetaPaidTrial
        return if (trial != null && trial.email == emailKey) {
            trial.trialUsed.coerceIn(0, META_PAID_FREE_TRIAL_LIMIT)
        } else {
            0
        }
    }

    fun isPaidApprovalStoppedByAdmin(): Boolean {
        if (isCurrentUserAdmin()) return false
        val rec = currentMetaPaidApproval ?: return false
        return !rec.active
    }

    fun isUsingFreeTrialForMetaPaid(): Boolean {
        if (isCurrentUserAdmin()) return false
        if (isPaidApprovalStoppedByAdmin()) return false
        val rec = currentMetaPaidApproval
        if (rec != null && rec.isValidToRun()) return false
        return getRemainingTrialQuota() > 0
    }

    fun hasValidMetaPaidAccess(): Boolean {
        if (isCurrentUserAdmin()) return true
        val rec = currentMetaPaidApproval
        if (rec != null && !rec.active) return false
        if (rec != null && rec.isValidToRun()) return true
        return getRemainingTrialQuota() > 0
    }

    fun getRemainingMetaPaidQuota(): Int {
        if (isCurrentUserAdmin()) return Int.MAX_VALUE
        val rec = currentMetaPaidApproval
        if (rec != null && !rec.active) return 0
        if (rec != null && rec.isValidToRun()) return rec.remainingAccounts()
        return getRemainingTrialQuota()
    }

    fun addListener(listener: (ControlState) -> Unit) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
        val stateSnapshot = currentState
        mainHandler.post { listener(stateSnapshot) }
    }

    fun removeListener(listener: (ControlState) -> Unit) {
        listeners.remove(listener)
    }

    fun addMetaPaidApprovalListener(listener: (MetaPaidApprovalRecord?) -> Unit) {
        if (!paidApprovalListeners.contains(listener)) {
            paidApprovalListeners.add(listener)
        }
        val snapshot = currentMetaPaidApproval
        mainHandler.post { listener(snapshot) }
    }

    fun removeMetaPaidApprovalListener(listener: (MetaPaidApprovalRecord?) -> Unit) {
        paidApprovalListeners.remove(listener)
    }

    fun addFirestoreErrorListener(listener: (String?) -> Unit) {
        if (!firestoreErrorListeners.contains(listener)) {
            firestoreErrorListeners.add(listener)
        }
        val errSnapshot = lastFirestoreError
        mainHandler.post { listener(errSnapshot) }
    }

    fun removeFirestoreErrorListener(listener: (String?) -> Unit) {
        firestoreErrorListeners.remove(listener)
    }

    fun refreshNow() {
        val ctx = appContext ?: return
        val user = Firebase.auth.currentUser ?: return
        if (user.uid.isBlank()) return
        val db = getDatabase(ctx)

        val controlPath = "$COLLECTION_CONFIG/$DOC_CONTROL"
        db.collection(COLLECTION_CONFIG).document(DOC_CONTROL)
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                setListenerError("control", null)
                if (snapshot.exists()) {
                    applyControlSnapshot(ctx, snapshot)
                }
            }
            .addOnFailureListener { error ->
                if (Firebase.auth.currentUser?.uid == user.uid) {
                    handleFirestoreError(error, OperationType.GET, controlPath)
                    setListenerError("control", error)
                }
            }

        val noticePath = "$COLLECTION_CONFIG/$DOC_NOTICE"
        db.collection(COLLECTION_CONFIG).document(DOC_NOTICE)
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                setListenerError("notice", null)
                if (snapshot.exists()) {
                    applyNoticeSnapshot(ctx, snapshot)
                }
            }
            .addOnFailureListener { error ->
                if (Firebase.auth.currentUser?.uid == user.uid) {
                    handleFirestoreError(error, OperationType.GET, noticePath)
                    setListenerError("notice", error)
                }
            }

        val emailKey = normalizeEmailKey(user.email)
        if (user.isEmailVerified && isValidEmailKey(emailKey)) {
            db.collection(COLLECTION_META_PAID_APPROVALS).document(emailKey)
                .get(Source.SERVER)
                .addOnSuccessListener { snapshot ->
                    applyPaidApprovalSnapshot(snapshot)
                }
            db.collection(COLLECTION_META_PAID_TRIALS).document(emailKey)
                .get(Source.SERVER)
                .addOnSuccessListener { snapshot ->
                    applyPaidTrialSnapshot(snapshot)
                }
        }
    }

    fun getInstalledAppVersion(context: Context): String {
        val raw = try {
            val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pkgInfo.versionName ?: BuildConfig.VERSION_NAME
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }
        return normalizeVersionString(raw).ifEmpty { BuildConfig.VERSION_NAME }
    }

    fun normalizeVersionString(raw: String?): String {
        val cleaned = raw?.trim()?.removePrefix("v")?.removePrefix("V")?.trim().orEmpty()
        if (cleaned.isEmpty()) return ""
        val parts = cleaned.split('.').mapNotNull { seg ->
            val digits = seg.trim().takeWhile { it.isDigit() }
            if (digits.isEmpty()) null else digits.toIntOrNull()?.toString()
        }
        if (parts.isEmpty()) return ""
        return parts.joinToString(".").take(32)
    }

    fun compareVersions(v1: String, v2: String): Int {
        val p1 = normalizeVersionString(v1).split('.').mapNotNull { it.toIntOrNull() }
        val p2 = normalizeVersionString(v2).split('.').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(p1.size, p2.size)
        for (i in 0 until maxLen) {
            val a = if (i < p1.size) p1[i] else 0
            val b = if (i < p2.size) p2[i] else 0
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    fun isVersionSupported(installedVersion: String, minRequiredVersion: String): Boolean {
        val req = normalizeVersionString(minRequiredVersion)
        if (req.isEmpty()) return true
        val cur = normalizeVersionString(installedVersion)
        if (cur.isEmpty()) return true
        return compareVersions(cur, req) >= 0
    }

    fun isAppVersionAllowed(context: Context, state: ControlState = currentState): Boolean {
        return isVersionSupported(getInstalledAppVersion(context), state.minAppVersion)
    }

    fun isAppAllowed(): Boolean = currentState.appEnabled

    fun isWorkAllowed(workKey: String): Boolean = currentState.isWorkAllowed(workKey)

    fun attachActivityGuard(
        activity: Activity,
        workKey: String?,
        allowSwitchWork: Boolean
    ): GuardHandle {
        init(activity)
        val rootContent = activity.findViewById<ViewGroup>(android.R.id.content)
        val d = activity.resources.displayMetrics.density
        val sansFont = ResourcesCompat.getFont(activity, R.font.plus_jakarta_sans)
        val monoFont = ResourcesCompat.getFont(activity, R.font.jetbrains_mono)
        val installedVersion = getInstalledAppVersion(activity)

        val overlay = FrameLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#F5070B14"))
            isClickable = true
            isFocusable = true
            visibility = View.GONE
            elevation = 0f
            outlineProvider = null
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_card_blue)
            setPadding((22 * d).toInt(), (26 * d).toInt(), (22 * d).toInt(), (26 * d).toInt())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            ).apply {
                marginStart = (22 * d).toInt()
                marginEnd = (22 * d).toInt()
            }
        }

        val tvBadge = TextView(activity).apply {
            text = "ADMIN CONTROL"
            textSize = 11f
            setTextColor(Color.parseColor("#FDA4AF"))
            setBackgroundResource(R.drawable.bg_badge_rose)
            setTypeface(monoFont, Typeface.BOLD)
            setPadding((14 * d).toInt(), (6 * d).toInt(), (14 * d).toInt(), (6 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * d).toInt() }
        }
        card.addView(tvBadge)

        val tvTitle = TextView(activity).apply {
            text = "APP TEMPORARILY OFF"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FFFFFF"))
            setTypeface(sansFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (10 * d).toInt() }
        }
        card.addView(tvTitle)

        val tvMessage = TextView(activity).apply {
            text = "অ্যাডমিন সাময়িকভাবে অ্যাপটি বন্ধ রেখেছেন।"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#CBD5E1"))
            typeface = sansFont
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (18 * d).toInt() }
        }
        card.addView(tvMessage)

        val tvLiveHint = TextView(activity).apply {
            text = "● Firestore Real-time Sync • চালু হলে অটোমেটিক খুলে যাবে"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#60A5FA"))
            setTypeface(monoFont, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (16 * d).toInt() }
        }
        card.addView(tvLiveHint)

        val btnDownloadUpdate = Button(activity).apply {
            text = "⬇️ DOWNLOAD UPDATE APK"
            contentDescription = "Download updated APK"
            textSize = 13.5f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            ).apply { bottomMargin = (10 * d).toInt() }
            setOnClickListener {
                val url = currentState.updateUrl.trim()
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    try {
                        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (_: Exception) {
                        Toast.makeText(activity, "ডাউনলোড লিংক ওপেন করা যায়নি: $url", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(activity, "অ্যাডমিন এখনো ডাউনলোড লিংক সেট করেননি।", Toast.LENGTH_SHORT).show()
                }
            }
        }
        card.addView(btnDownloadUpdate)

        val btnSwitch = Button(activity).apply {
            text = "⇄ Switch Work"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_blue)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            ).apply { bottomMargin = (10 * d).toInt() }
            setOnClickListener {
                activity.startActivity(
                    Intent(activity, WorkSelectorActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
            }
        }
        card.addView(btnSwitch)

        val btnAdminPanel = Button(activity).apply {
            text = "🛡️ Open Admin Panel"
            contentDescription = "Open Admin Panel"
            textSize = 13f
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundResource(R.drawable.bg_btn_solid_violet)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            ).apply { bottomMargin = (10 * d).toInt() }
            setOnClickListener {
                if (isCurrentUserAdmin()) {
                    activity.startActivity(Intent(activity, AdminPanelActivity::class.java))
                }
            }
        }
        card.addView(btnAdminPanel)

        val btnRetry = Button(activity).apply {
            text = "↻ CHECK STATUS NOW"
            textSize = 12f
            setTextColor(Color.parseColor("#041E15"))
            setBackgroundResource(R.drawable.bg_btn_selected_emerald)
            setTypeface(sansFont, Typeface.BOLD)
            stateListAnimator = null
            elevation = 0f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            )
            setOnClickListener { refreshNow() }
        }
        card.addView(btnRetry)

        overlay.addView(card)
        rootContent.addView(overlay)

        val listener: (ControlState) -> Unit = { state ->
            if (!activity.isFinishing && !activity.isDestroyed) {
                btnAdminPanel.visibility = if (isCurrentUserAdmin()) View.VISIBLE else View.GONE
                val versionAllowed = isVersionSupported(installedVersion, state.minAppVersion)
                when {
                    !versionAllowed -> {
                        val minVer = normalizeVersionString(state.minAppVersion).ifEmpty { state.minAppVersion }
                        tvBadge.text = "UPDATE REQUIRED"
                        tvTitle.text = "নতুন আপডেট এসেছে (v$minVer)"
                        val customMsg = state.updateMessage.ifBlank { DEFAULT_UPDATE_MESSAGE }
                        tvMessage.text = "$customMsg\n\nআপনার ভার্সন: v$installedVersion  •  নতুন ভার্সন: v$minVer"
                        tvLiveHint.text = "● পুরোনো ভার্সন বন্ধ করা হয়েছে • নতুন APK ইনস্টল করলে চালু হবে"
                        val hasLink = state.updateUrl.trim().let {
                            it.startsWith("http://", true) || it.startsWith("https://", true)
                        }
                        btnDownloadUpdate.visibility = if (hasLink) View.VISIBLE else View.GONE
                        btnSwitch.visibility = View.GONE
                        overlay.visibility = View.VISIBLE
                        overlay.bringToFront()
                    }
                    !state.appEnabled -> {
                        tvBadge.text = "FULL APP OFF"
                        tvTitle.text = state.appOffTitle.ifBlank { "APP TEMPORARILY OFF" }
                        tvMessage.text = state.appOffMessage.ifBlank {
                            "অ্যাডমিন সাময়িকভাবে অ্যাপটি বন্ধ রেখেছেন। চালু হলে অটোমেটিক খুলে যাবে।"
                        }
                        tvLiveHint.text = "● Firestore Real-time Sync • চালু হলে অটোমেটিক খুলে যাবে"
                        btnDownloadUpdate.visibility = View.GONE
                        btnSwitch.visibility = View.GONE
                        overlay.visibility = View.VISIBLE
                        overlay.bringToFront()
                    }
                    workKey != null && !state.isWorkAllowed(workKey) -> {
                        tvBadge.text = if (!state.allWorksEnabled) "ALL WORK OFF" else "WORK OFF"
                        val workLabel = when (workKey) {
                            WORK_FACEBOOK -> "WORK FACEBOOK OFF"
                            WORK_FB_OLD -> "OLD FACEBOOK OFF"
                            WORK_FB_NEW -> "NEW FACEBOOK OFF"
                            WORK_META -> "META WORK OFF"
                            WORK_INSTAGRAM -> "META TO IG OFF"
                            WORK_META_AI -> "META AI OFF"
                            WORK_META_CREATOR -> "META CREATOR OFF"
                            WORK_META_AI_PAID -> "META AI PAID OFF"
                            WORK_META_IG_ANY -> "META & IG OFF"
                            else -> "WORK TEMPORARILY OFF"
                        }
                        tvTitle.text = if (!state.allWorksEnabled) "ALL WORKS PAUSED" else workLabel
                        tvMessage.text = state.workOffMessage.ifBlank {
                            "এই কাজটি বর্তমানে অ্যাডমিন বন্ধ রেখেছেন। চালু হলে অটোমেটিক খুলে যাবে।"
                        }
                        tvLiveHint.text = "● Firestore Real-time Sync • চালু হলে অটোমেটিক খুলে যাবে"
                        btnDownloadUpdate.visibility = View.GONE
                        btnSwitch.visibility = if (allowSwitchWork) View.VISIBLE else View.GONE
                        overlay.visibility = View.VISIBLE
                        overlay.bringToFront()
                    }
                    else -> {
                        btnDownloadUpdate.visibility = View.GONE
                        overlay.visibility = View.GONE
                    }
                }
            }
        }

        addListener(listener)
        return GuardHandle(listener) {
            mainHandler.post {
                try {
                    rootContent.removeView(overlay)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun applyControlSnapshot(context: Context, snapshot: DocumentSnapshot) {
        val prev = currentState
        val updatedAtMillis = snapshot.getTimestamp(
            "updatedAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )?.toDate()?.time ?: (snapshot.get("updatedAt") as? Number)?.toLong() ?: 0L
        updateServerClockAnchor(updatedAtMillis)

        val next = ControlState(
            appEnabled = snapshot.getBoolean("appEnabled") ?: true,
            appOffTitle = snapshot.getString("appOffTitle") ?: prev.appOffTitle,
            appOffMessage = snapshot.getString("appOffMessage") ?: prev.appOffMessage,
            allWorksEnabled = snapshot.getBoolean("allWorksEnabled") ?: true,
            workFacebookEnabled = snapshot.getBoolean("workFacebookEnabled") ?: true,
            workFbOldEnabled = snapshot.getBoolean("workFbOldEnabled") ?: true,
            workFbNewEnabled = snapshot.getBoolean("workFbNewEnabled") ?: true,
            workMetaEnabled = snapshot.getBoolean("workMetaEnabled") ?: true,
            workInstagramEnabled = snapshot.getBoolean("workInstagramEnabled") ?: true,
            workMetaAiEnabled = snapshot.getBoolean("workMetaAiEnabled") ?: true,
            workMetaCreatorEnabled = snapshot.getBoolean("workMetaCreatorEnabled") ?: true,
            workMetaAiPaidEnabled = snapshot.getBoolean("workMetaAiPaidEnabled") ?: true,
            workOffMessage = snapshot.getString("workOffMessage") ?: prev.workOffMessage,
            minAppVersion = snapshot.getString("minAppVersion")?.takeIf { it.isNotBlank() } ?: prev.minAppVersion,
            updateMessage = snapshot.getString("updateMessage") ?: prev.updateMessage,
            updateUrl = snapshot.getString("updateUrl") ?: prev.updateUrl,
            updatedAt = updatedAtMillis
        )

        if (next != prev) {
            currentState = next
            saveCachedState(context, next)
            enforceOverlayStopIfNeeded(context, next)
            notifyListeners(next)
        } else {
            enforceOverlayStopIfNeeded(context, next)
        }
    }

    private fun applyNoticeSnapshot(context: Context, snapshot: DocumentSnapshot) {
        val sentAtMillis = snapshot.getTimestamp(
            "sentAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )?.toDate()?.time ?: (snapshot.get("sentAt") as? Number)?.toLong() ?: 0L
        updateServerClockAnchor(sentAtMillis)

        val notice = NoticeData(
            noticeId = (snapshot.getString("noticeId") ?: "").trim(),
            title = (snapshot.getString("title") ?: "").trim(),
            body = (snapshot.getString("body") ?: "").trim(),
            link = (snapshot.getString("link") ?: "").trim(),
            active = snapshot.getBoolean("active") ?: false,
            sentAt = sentAtMillis
        )

        if (!notice.active || notice.noticeId.isEmpty()) return
        if (notice.title.isEmpty() && notice.body.isEmpty()) return

        deliverNoticeOncePerDevice(context, notice)
    }

    private fun enforceOverlayStopIfNeeded(context: Context, state: ControlState) {
        val versionAllowed = isAppVersionAllowed(context, state)
        if ((!versionAllowed || !state.isWorkAllowed(WORK_FB_OLD)) && BgOverlayService.isRunning) {
            try {
                val stopIntent = Intent(context, BgOverlayService::class.java).apply {
                    action = BgOverlayService.ACTION_STOP
                }
                context.startService(stopIntent)
            } catch (_: Exception) {
            }
        }
        if ((!versionAllowed || !state.isWorkAllowed(WORK_FB_NEW)) && NewFbOverlayService.isRunning) {
            try {
                val stopIntent = Intent(context, NewFbOverlayService::class.java).apply {
                    action = NewFbOverlayService.ACTION_STOP
                }
                context.startService(stopIntent)
            } catch (_: Exception) {
            }
        }
    }

    @Synchronized
    private fun deliverNoticeOncePerDevice(context: Context, notice: NoticeData) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastId = prefs.getString(KEY_LAST_NOTICE_ID, "") ?: ""
        if (lastId == notice.noticeId) return

        val seenCsv = prefs.getString(KEY_SEEN_NOTICE_IDS, "") ?: ""
        val seenList = seenCsv.split(",").filter { it.isNotBlank() }.toMutableList()
        if (seenList.contains(notice.noticeId)) return

        seenList.add(notice.noticeId)
        while (seenList.size > 100) {
            seenList.removeAt(0)
        }
        prefs.edit()
            .putString(KEY_LAST_NOTICE_ID, notice.noticeId)
            .putString(KEY_SEEN_NOTICE_IDS, seenList.joinToString(","))
            .commit()

        showTopBarNotification(context, notice)
    }

    private fun showTopBarNotification(context: Context, notice: NoticeData) {
        try {
            ensureNoticeChannel(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val clickIntent = if (
                notice.link.startsWith("https://", ignoreCase = true) ||
                notice.link.startsWith("http://", ignoreCase = true)
            ) {
                Intent(Intent.ACTION_VIEW, Uri.parse(notice.link)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(context, WorkSelectorActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                }
            }

            val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            val reqCode = (notice.noticeId.hashCode() and 0x7FFFFFFF)
            val pendingIntent = PendingIntent.getActivity(context, reqCode, clickIntent, piFlags)

            val largeIcon = try {
                BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher)
            } catch (_: Exception) {
                null
            }

            val title = notice.title.ifBlank { "SMART EARNING Z" }
            val text = notice.body.ifBlank { title }

            val builder = NotificationCompat.Builder(context, NOTICE_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setContentIntent(pendingIntent)

            if (largeIcon != null) {
                builder.setLargeIcon(largeIcon)
            }

            val notifId = 9000 + (reqCode % 50000)
            nm.notify(notifId, builder.build())
        } catch (_: Exception) {
        }
    }

    private fun ensureNoticeChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(NOTICE_CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    NOTICE_CHANNEL_ID,
                    NOTICE_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Important announcements and alerts from Smart Earning Z"
                    enableLights(true)
                    enableVibration(true)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun parsePaidApprovalDoc(snapshot: DocumentSnapshot?): MetaPaidApprovalRecord? {
        if (snapshot == null || !snapshot.exists()) return null
        val email = normalizeEmailKey(snapshot.getString("email") ?: snapshot.id)
        if (email.isEmpty()) return null
        val approvedAtMs = snapshot.getTimestamp(
            "approvedAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )?.toDate()?.time ?: 0L
        val expiresAtMs = snapshot.getTimestamp("expiresAt")?.toDate()?.time ?: 0L
        return MetaPaidApprovalRecord(
            email = email,
            userName = snapshot.getString("userName") ?: "",
            durationValue = (snapshot.get("durationValue") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            durationUnit = (snapshot.getString("durationUnit") ?: UNIT_HOUR).uppercase(Locale.US),
            isLifetime = snapshot.getBoolean("isLifetime") ?: false,
            accountLimit = (snapshot.get("accountLimit") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            accountsUsed = (snapshot.get("accountsUsed") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            approvedAtMs = approvedAtMs,
            expiresAtMs = expiresAtMs,
            active = snapshot.getBoolean("active") ?: false
        )
    }

    private fun applyPaidApprovalSnapshot(snapshot: DocumentSnapshot?) {
        val parsed = parsePaidApprovalDoc(snapshot)
        if (parsed != null && parsed.approvedAtMs > 0L && parsed.approvedAtMs > serverClockAnchorMs) {
            updateServerClockAnchor(parsed.approvedAtMs)
        }
        if (parsed != currentMetaPaidApproval) {
            currentMetaPaidApproval = parsed
            notifyPaidApprovalListeners(parsed)
        }
    }

    private fun parsePaidTrialDoc(snapshot: DocumentSnapshot?, fallbackEmail: String = ""): MetaPaidTrialRecord? {
        if (snapshot == null || !snapshot.exists()) return null
        val email = normalizeEmailKey(snapshot.getString("email") ?: snapshot.id.ifBlank { fallbackEmail })
        if (email.isEmpty()) return null
        val createdMs = snapshot.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )?.toDate()?.time ?: 0L
        val updatedMs = snapshot.getTimestamp(
            "updatedAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )?.toDate()?.time ?: 0L
        val limit = (snapshot.get("trialLimit") as? Number)?.toInt()?.coerceIn(1, META_PAID_FREE_TRIAL_LIMIT)
            ?: META_PAID_FREE_TRIAL_LIMIT
        val used = (snapshot.get("trialUsed") as? Number)?.toInt()?.coerceIn(0, limit) ?: 0
        return MetaPaidTrialRecord(
            email = email,
            trialLimit = limit,
            trialUsed = used,
            createdAtMs = createdMs,
            updatedAtMs = updatedMs
        )
    }

    private fun applyPaidTrialSnapshot(snapshot: DocumentSnapshot?) {
        val emailKey = normalizeEmailKey(Firebase.auth.currentUser?.email)
        val parsed = parsePaidTrialDoc(snapshot, emailKey)
        if (parsed != null && parsed.updatedAtMs > 0L && parsed.updatedAtMs > serverClockAnchorMs) {
            updateServerClockAnchor(parsed.updatedAtMs)
        }
        val changed = parsed != currentMetaPaidTrial || !isMetaPaidTrialLoaded
        currentMetaPaidTrial = parsed
        isMetaPaidTrialLoaded = true
        if (changed) {
            notifyPaidApprovalListeners(currentMetaPaidApproval)
        }
    }

    private fun notifyListeners(state: ControlState) {
        mainHandler.post {
            for (listener in listeners) {
                try {
                    listener(state)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun notifyPaidApprovalListeners(record: MetaPaidApprovalRecord?) {
        mainHandler.post {
            for (listener in paidApprovalListeners) {
                try {
                    listener(record)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun loadCachedState(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentState = ControlState(
            appEnabled = prefs.getBoolean(KEY_APP_ENABLED, true),
            appOffTitle = prefs.getString(KEY_APP_OFF_TITLE, "APP TEMPORARILY OFF") ?: "APP TEMPORARILY OFF",
            appOffMessage = prefs.getString(
                KEY_APP_OFF_MSG,
                "অ্যাডমিন সাময়িকভাবে অ্যাপটি বন্ধ রেখেছেন। চালু হলে অটোমেটিক খুলে যাবে।"
            ) ?: "অ্যাডমিন সাময়িকভাবে অ্যাপটি বন্ধ রেখেছেন। চালু হলে অটোমেটিক খুলে যাবে।",
            allWorksEnabled = prefs.getBoolean(KEY_ALL_WORKS_ENABLED, true),
            workFacebookEnabled = prefs.getBoolean(KEY_WORK_FB_ENABLED, true),
            workFbOldEnabled = prefs.getBoolean(KEY_WORK_FB_OLD_ENABLED, true),
            workFbNewEnabled = prefs.getBoolean(KEY_WORK_FB_NEW_ENABLED, true),
            workMetaEnabled = prefs.getBoolean(KEY_WORK_META_ENABLED, true),
            workInstagramEnabled = prefs.getBoolean(KEY_WORK_IG_ENABLED, true),
            workMetaAiEnabled = prefs.getBoolean(KEY_WORK_META_AI_ENABLED, true),
            workMetaCreatorEnabled = prefs.getBoolean(KEY_WORK_META_CREATOR_ENABLED, true),
            workMetaAiPaidEnabled = prefs.getBoolean(KEY_WORK_META_AI_PAID_ENABLED, true),
            workOffMessage = prefs.getString(
                KEY_WORK_OFF_MSG,
                "এই কাজটি বর্তমানে অ্যাডমিন বন্ধ রেখেছেন।"
            ) ?: "এই কাজটি বর্তমানে অ্যাডমিন বন্ধ রেখেছেন।",
            minAppVersion = prefs.getString(KEY_MIN_APP_VERSION, DEFAULT_MIN_APP_VERSION)
                ?.takeIf { it.isNotBlank() } ?: DEFAULT_MIN_APP_VERSION,
            updateMessage = prefs.getString(KEY_UPDATE_MESSAGE, DEFAULT_UPDATE_MESSAGE)
                ?: DEFAULT_UPDATE_MESSAGE,
            updateUrl = prefs.getString(KEY_UPDATE_URL, "") ?: ""
        )
    }

    private fun saveCachedState(context: Context, state: ControlState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_APP_ENABLED, state.appEnabled)
            .putString(KEY_APP_OFF_TITLE, state.appOffTitle)
            .putString(KEY_APP_OFF_MSG, state.appOffMessage)
            .putBoolean(KEY_ALL_WORKS_ENABLED, state.allWorksEnabled)
            .putBoolean(KEY_WORK_FB_ENABLED, state.workFacebookEnabled)
            .putBoolean(KEY_WORK_FB_OLD_ENABLED, state.workFbOldEnabled)
            .putBoolean(KEY_WORK_FB_NEW_ENABLED, state.workFbNewEnabled)
            .putBoolean(KEY_WORK_META_ENABLED, state.workMetaEnabled)
            .putBoolean(KEY_WORK_IG_ENABLED, state.workInstagramEnabled)
            .putBoolean(KEY_WORK_META_AI_ENABLED, state.workMetaAiEnabled)
            .putBoolean(KEY_WORK_META_CREATOR_ENABLED, state.workMetaCreatorEnabled)
            .putBoolean(KEY_WORK_META_AI_PAID_ENABLED, state.workMetaAiPaidEnabled)
            .putString(KEY_WORK_OFF_MSG, state.workOffMessage)
            .putString(KEY_MIN_APP_VERSION, state.minAppVersion)
            .putString(KEY_UPDATE_MESSAGE, state.updateMessage)
            .putString(KEY_UPDATE_URL, state.updateUrl)
            .apply()
    }
}
