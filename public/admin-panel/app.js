import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  createUserWithEmailAndPassword,
  getAuth,
  onAuthStateChanged,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut,
  updateProfile
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  Timestamp,
  collection,
  deleteDoc,
  doc,
  getFirestore,
  onSnapshot,
  serverTimestamp,
  setDoc,
  writeBatch
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

const firebaseConfig = {
  apiKey: "AIzaSyBmYhokfpCh-9qJIBywzIxC27-S4I-LsgI",
  authDomain: "smart-earning-z.firebaseapp.com",
  databaseURL: "https://smart-earning-z-default-rtdb.firebaseio.com",
  projectId: "smart-earning-z",
  storageBucket: "smart-earning-z.firebasestorage.app",
  messagingSenderId: "840735031462",
  appId: "1:840735031462:web:1b56976b93127ebaf73467",
  measurementId: "G-PFPXRETTN5"
};

const ADMIN_EMAIL = "arafatvhai64@gmail.com";
const DEFAULT_HOURS = 24;
const FIRESTORE_DATABASE_ID = "(default)";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = FIRESTORE_DATABASE_ID && FIRESTORE_DATABASE_ID !== "(default)"
  ? getFirestore(app, FIRESTORE_DATABASE_ID)
  : getFirestore(app);

const els = {
  headerSubtitle: document.getElementById("headerSubtitle"),
  headerActions: document.getElementById("headerActions"),
  syncPill: document.getElementById("syncPill"),
  btnHeaderRefresh: document.getElementById("btnHeaderRefresh"),
  btnSignOut: document.getElementById("btnSignOut"),

  authSection: document.getElementById("authSection"),
  tabSignIn: document.getElementById("tabSignIn"),
  tabSignUp: document.getElementById("tabSignUp"),
  authHeading: document.getElementById("authHeading"),
  authSubheading: document.getElementById("authSubheading"),
  authForm: document.getElementById("authForm"),
  nameGroup: document.getElementById("nameGroup"),
  authName: document.getElementById("authName"),
  authEmail: document.getElementById("authEmail"),
  authPassword: document.getElementById("authPassword"),
  btnTogglePassword: document.getElementById("btnTogglePassword"),
  authErrorBox: document.getElementById("authErrorBox"),
  btnAuthSubmit: document.getElementById("btnAuthSubmit"),
  btnForgotPassword: document.getElementById("btnForgotPassword"),

  verifyGateSection: document.getElementById("verifyGateSection"),
  verifyTitle: document.getElementById("verifyTitle"),
  verifyMessage: document.getElementById("verifyMessage"),
  btnSendVerifyEmail: document.getElementById("btnSendVerifyEmail"),
  btnRefreshVerify: document.getElementById("btnRefreshVerify"),
  btnVerifySignOut: document.getElementById("btnVerifySignOut"),

  dashboardSection: document.getElementById("dashboardSection"),
  globalDiagBanner: document.getElementById("globalDiagBanner"),

  swAppEnabled: document.getElementById("swAppEnabled"),
  swAllWorksEnabled: document.getElementById("swAllWorksEnabled"),
  swWorkFb: document.getElementById("swWorkFb"),
  swWorkMeta: document.getElementById("swWorkMeta"),
  swWorkIg: document.getElementById("swWorkIg"),
  etAppOffTitle: document.getElementById("etAppOffTitle"),
  etAppOffMsg: document.getElementById("etAppOffMsg"),
  etWorkOffMsg: document.getElementById("etWorkOffMsg"),
  controlLastUpdated: document.getElementById("controlLastUpdated"),
  controlSyncMsg: document.getElementById("controlSyncMsg"),
  btnSaveControls: document.getElementById("btnSaveControls"),
  btnEnableAll: document.getElementById("btnEnableAll"),
  btnLockApp: document.getElementById("btnLockApp"),

  approvalCard: document.getElementById("approvalCard"),
  approvalsCountBadge: document.getElementById("approvalsCountBadge"),
  etApproveUserName: document.getElementById("etApproveUserName"),
  etApproveDeviceId: document.getElementById("etApproveDeviceId"),
  etApproveAutoMailLimit: document.getElementById("etApproveAutoMailLimit"),
  etApproveHours: document.getElementById("etApproveHours"),
  btnApproveDevice: document.getElementById("btnApproveDevice"),
  btnDeleteExpired: document.getElementById("btnDeleteExpired"),
  searchApprovals: document.getElementById("searchApprovals"),
  approvalsList: document.getElementById("approvalsList"),

  noticeStatusBadge: document.getElementById("noticeStatusBadge"),
  etNoticeTitle: document.getElementById("etNoticeTitle"),
  etNoticeBody: document.getElementById("etNoticeBody"),
  etNoticeLink: document.getElementById("etNoticeLink"),
  btnSendNotice: document.getElementById("btnSendNotice"),
  btnClearNotice: document.getElementById("btnClearNotice"),

  usersCountBadge: document.getElementById("usersCountBadge"),
  searchUsers: document.getElementById("searchUsers"),
  usersList: document.getElementById("usersList"),
  toastContainer: document.getElementById("toastContainer")
};

const state = {
  isSignUpMode: false,
  isSubmittingAuth: false,
  isUpdatingFromSnapshot: false,
  control: {
    appEnabled: true,
    appOffTitle: "APP TEMPORARILY OFF",
    appOffMessage: "অ্যাডমিন সাময়িকভাবে অ্যাপটি বন্ধ রেখেছেন। চালু হলে অটোমেটিক খুলে যাবে।",
    allWorksEnabled: true,
    workFacebookEnabled: true,
    workMetaEnabled: true,
    workInstagramEnabled: true,
    workOffMessage: "এই কাজটি বর্তমানে অ্যাডমিন বন্ধ রেখেছেন।"
  },
  approvals: [],
  users: [],
  listenerErrors: new Map(),
  unsubs: []
};

function showToast(message, isError = false) {
  const toast = document.createElement("div");
  toast.className = `toast ${isError ? "toast-err" : "toast-ok"}`;
  toast.textContent = message;
  els.toastContainer.appendChild(toast);
  setTimeout(() => {
    toast.remove();
  }, 4200);
}

function mapAuthError(err) {
  const code = err?.code || "";
  switch (code) {
    case "auth/invalid-email":
      return "Email ফরম্যাট সঠিক নয়।";
    case "auth/wrong-password":
    case "auth/invalid-credential":
      return "Email বা Password ভুল হয়েছে।";
    case "auth/user-not-found":
      return "এই Email দিয়ে কোনো অ্যাকাউন্ট পাওয়া যায়নি। Create Account ট্যাবে গিয়ে সাইন আপ করুন।";
    case "auth/email-already-in-use":
      return "এই Email দিয়ে আগেই অ্যাকাউন্ট খোলা আছে। Sign In করুন।";
    case "auth/weak-password":
      return "Password কমপক্ষে ৬ অক্ষরের হতে হবে।";
    case "auth/operation-not-allowed":
      return "Firebase Console-এ Authentication → Sign-in method → Email/Password চালু (Enable) করুন।";
    case "auth/network-request-failed":
      return "ইন্টারনেট সংযোগ চেক করুন।";
    case "auth/too-many-requests":
      return "অনেকবার চেষ্টা করা হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।";
    default:
      return err?.message || "লগইন ব্যর্থ হয়েছে।";
  }
}

function mapFirestoreError(err) {
  const code = err?.code || "";
  if (code === "permission-denied") {
    return "Firestore Permission Denied: Firebase Console (smart-earning-z) → Firestore Database → Rules-এ আপনার firestore.rules পেস্ট করে Publish করুন।";
  }
  if (code === "not-found" || code === "failed-precondition") {
    return "Firestore Database পাওয়া যায়নি: Firebase Console-এ Firestore Database (default) তৈরি করুন।";
  }
  if (code === "unavailable") {
    return "Firestore সার্ভারে সংযোগ পাওয়া যাচ্ছে না।";
  }
  return err?.message || "Firestore ত্রুটি হয়েছে।";
}

function setListenerError(key, err) {
  if (!err) {
    state.listenerErrors.delete(key);
  } else {
    state.listenerErrors.set(key, mapFirestoreError(err));
  }
  const firstErr = state.listenerErrors.values().next().value;
  if (firstErr) {
    els.globalDiagBanner.textContent = `⚠️ ${firstErr}`;
    els.globalDiagBanner.classList.remove("hidden");
    els.syncPill.textContent = "❌ Sync Error";
    els.syncPill.className = "status-pill status-err";
  } else {
    els.globalDiagBanner.classList.add("hidden");
    els.syncPill.textContent = "● Firestore Connected";
    els.syncPill.className = "status-pill status-ok";
  }
}

function normalizeDeviceId(raw) {
  return String(raw || "").trim().toUpperCase().replace(/\s+/g, "");
}

function isValidDeviceId(id) {
  return id.length >= 6 && id.length <= 64 && /^[a-zA-Z0-9_\-]+$/.test(id);
}

function formatDateTime(ms) {
  if (!ms) return "—";
  try {
    return new Intl.DateTimeFormat("en-GB", {
      day: "2-digit",
      month: "short",
      hour: "2-digit",
      minute: "2-digit"
    }).format(new Date(ms));
  } catch {
    return new Date(ms).toLocaleString();
  }
}

function formatRemaining(expiresAtMs) {
  const rem = Math.max(0, expiresAtMs - Date.now());
  const totalMin = Math.floor(rem / 60000);
  const hrs = Math.floor(totalMin / 60);
  const mins = totalMin % 60;
  return `${hrs}h ${mins}m`;
}

function setAuthMode(register) {
  state.isSignUpMode = register;
  els.authErrorBox.classList.add("hidden");
  els.nameGroup.classList.toggle("hidden", !register);
  els.btnForgotPassword.classList.toggle("hidden", register);

  if (register) {
    els.tabSignUp.className = "btn btn-emerald";
    els.tabSignIn.className = "btn btn-muted";
    els.authHeading.textContent = "নতুন অ্যাডমিন অ্যাকাউন্ট তৈরি করুন";
    els.authSubheading.textContent = "নাম, অ্যাডমিন Email ও কমপক্ষে ৬ অক্ষরের Password দিন।";
    els.btnAuthSubmit.textContent = "Create Account";
  } else {
    els.tabSignIn.className = "btn btn-primary";
    els.tabSignUp.className = "btn btn-muted";
    els.authHeading.textContent = "অ্যাডমিন প্যানেলে লগইন করুন";
    els.authSubheading.innerHTML =
      "আপনার অ্যাডমিন Email (<code>arafatvhai64@gmail.com</code>) ও Password দিয়ে লগইন করুন।";
    els.btnAuthSubmit.textContent = "Sign In";
  }
}

function detachDashboardListeners() {
  state.unsubs.forEach((u) => {
    try {
      u();
    } catch {
      // ignore
    }
  });
  state.unsubs = [];
  state.listenerErrors.clear();
}

function bindControlInputs(ctl) {
  state.isUpdatingFromSnapshot = true;
  els.swAppEnabled.checked = Boolean(ctl.appEnabled);
  els.swAllWorksEnabled.checked = Boolean(ctl.allWorksEnabled);
  els.swWorkFb.checked = Boolean(ctl.workFacebookEnabled);
  els.swWorkMeta.checked = Boolean(ctl.workMetaEnabled);
  els.swWorkIg.checked = Boolean(ctl.workInstagramEnabled);

  if (document.activeElement !== els.etAppOffTitle) {
    els.etAppOffTitle.value = ctl.appOffTitle || "APP TEMPORARILY OFF";
  }
  if (document.activeElement !== els.etAppOffMsg) {
    els.etAppOffMsg.value = ctl.appOffMessage || "";
  }
  if (document.activeElement !== els.etWorkOffMsg) {
    els.etWorkOffMsg.value = ctl.workOffMessage || "";
  }
  state.isUpdatingFromSnapshot = false;
}

async function saveControls() {
  const payload = {
    appEnabled: els.swAppEnabled.checked,
    appOffTitle: (els.etAppOffTitle.value || "").trim().slice(0, 120) || "APP TEMPORARILY OFF",
    appOffMessage: (els.etAppOffMsg.value || "").trim().slice(0, 500),
    allWorksEnabled: els.swAllWorksEnabled.checked,
    workFacebookEnabled: els.swWorkFb.checked,
    workMetaEnabled: els.swWorkMeta.checked,
    workInstagramEnabled: els.swWorkIg.checked,
    workOffMessage: (els.etWorkOffMsg.value || "").trim().slice(0, 500),
    updatedAt: serverTimestamp()
  };

  els.controlSyncMsg.textContent = "⏳ Syncing to Firestore...";
  els.controlSyncMsg.style.color = "#fcd34d";

  try {
    await setDoc(doc(db, "app_config", "control"), payload);
    state.control = { ...payload };
    setListenerError("write_control", null);
    els.controlSyncMsg.textContent = "✅ Saved & Synced Live";
    els.controlSyncMsg.style.color = "#34d399";
    showToast("Control আপডেট হয়েছে!");
  } catch (err) {
    bindControlInputs(state.control);
    const msg = mapFirestoreError(err);
    setListenerError("write_control", err);
    els.controlSyncMsg.textContent = `❌ ${msg}`;
    els.controlSyncMsg.style.color = "#fda4af";
    showToast(msg, true);
  }
}

function renderApprovals() {
  const queryText = (els.searchApprovals.value || "").trim().toLowerCase();
  const now = Date.now();
  const activeCount = state.approvals.filter((r) => r.active && r.expiresAtMs > now).length;
  els.approvalsCountBadge.textContent = `${activeCount} Active / ${state.approvals.length}`;

  const filtered = state.approvals.filter((r) => {
    if (!queryText) return true;
    return (
      r.userName.toLowerCase().includes(queryText) ||
      r.deviceId.toLowerCase().includes(queryText)
    );
  });

  els.approvalsList.innerHTML = "";
  if (filtered.length === 0) {
    const empty = document.createElement("div");
    empty.className = "empty-state";
    empty.textContent = "কোনো Device Approval পাওয়া যায়নি।";
    els.approvalsList.appendChild(empty);
    return;
  }

  for (const rec of filtered) {
    const isValid = rec.active && rec.expiresAtMs > now;
    const remMail = Math.max(0, rec.autoMailLimit - rec.autoMailUsed);

    const row = document.createElement("div");
    row.className = "item-row";

    const top = document.createElement("div");
    top.className = "item-top";

    const title = document.createElement("span");
    title.className = "item-title";
    title.textContent = rec.userName || "User";

    const badge = document.createElement("span");
    badge.className = `badge ${isValid ? "badge-green" : "badge-rose"}`;
    badge.textContent = isValid ? `ACTIVE • ${formatRemaining(rec.expiresAtMs)}` : "EXPIRED";

    top.append(title, badge);

    const devText = document.createElement("div");
    devText.className = "item-mono";
    devText.textContent = `🆔 ${rec.deviceId}`;

    const mailText = document.createElement("div");
    mailText.className = "item-sub";
    mailText.textContent = `⚡ Auto Mail: ${remMail}/${rec.autoMailLimit} বাকি (Used: ${rec.autoMailUsed}) • ${rec.durationHours}h`;

    const actions = document.createElement("div");
    actions.className = "row-actions";

    const btnRenew = document.createElement("button");
    btnRenew.type = "button";
    btnRenew.className = "btn btn-primary";
    btnRenew.textContent = "🔄 Renew 24h";
    btnRenew.addEventListener("click", async () => {
      els.etApproveUserName.value = rec.userName;
      els.etApproveDeviceId.value = rec.deviceId;
      els.etApproveAutoMailLimit.value = String(rec.autoMailLimit);
      els.etApproveHours.value = String(DEFAULT_HOURS);
      await approveDevice(rec.deviceId, rec.userName, rec.autoMailLimit, DEFAULT_HOURS);
    });

    const btnDelete = document.createElement("button");
    btnDelete.type = "button";
    btnDelete.className = "btn btn-soft-rose";
    btnDelete.textContent = "🗑️ Delete";
    btnDelete.addEventListener("click", async () => {
      btnDelete.disabled = true;
      try {
        await deleteDoc(doc(db, "meta_ig_access", rec.deviceId));
        showToast(`🗑️ ডিলিট হয়েছে (${rec.deviceId})`);
      } catch (err) {
        showToast(mapFirestoreError(err), true);
      } finally {
        btnDelete.disabled = false;
      }
    });

    actions.append(btnRenew, btnDelete);
    row.append(top, devText, mailText, actions);
    els.approvalsList.appendChild(row);
  }
}

function renderUsers() {
  const queryText = (els.searchUsers.value || "").trim().toLowerCase();
  els.usersCountBadge.textContent = `${state.users.length} Users`;

  const filtered = state.users.filter((u) => {
    if (!queryText) return true;
    return (
      u.displayName.toLowerCase().includes(queryText) ||
      u.email.toLowerCase().includes(queryText) ||
      u.deviceId.toLowerCase().includes(queryText) ||
      u.uid.toLowerCase().includes(queryText)
    );
  });

  els.usersList.innerHTML = "";
  if (filtered.length === 0) {
    const empty = document.createElement("div");
    empty.className = "empty-state";
    empty.textContent = "এখনো কোনো ইউজার সাইন ইন করেনি।";
    els.usersList.appendChild(empty);
    return;
  }

  for (const user of filtered) {
    const row = document.createElement("div");
    row.className = "item-row";

    const top = document.createElement("div");
    top.className = "item-top";

    const title = document.createElement("span");
    title.className = "item-title";
    title.textContent = `${user.displayName} (v${user.appVersion})`;

    const seen = document.createElement("span");
    seen.className = "mono-meta";
    seen.textContent = formatDateTime(user.lastSeenAtMs);

    top.append(title, seen);

    const emailLine = document.createElement("div");
    emailLine.className = "item-mono";
    emailLine.textContent = user.email || user.uid;

    row.append(top, emailLine);

    if (user.deviceId) {
      const devIdLine = document.createElement("div");
      devIdLine.className = "item-mono";
      devIdLine.style.color = "#34d399";
      devIdLine.textContent = `🆔 ${user.deviceId}`;
      row.append(devIdLine);
    }

    const actions = document.createElement("div");
    actions.className = "row-actions";

    if (user.deviceId) {
      const btnFill = document.createElement("button");
      btnFill.type = "button";
      btnFill.className = "btn btn-emerald";
      btnFill.textContent = "⚡ Fill Approval";
      btnFill.addEventListener("click", () => {
        els.etApproveUserName.value = user.displayName;
        els.etApproveDeviceId.value = user.deviceId;
        els.approvalCard.scrollIntoView({ behavior: "smooth", block: "start" });
        showToast(`ফর্মে ${user.displayName}-এর Device ID বসানো হয়েছে!`);
      });
      actions.appendChild(btnFill);
    }

    const isSelfAdmin = (user.email || "").toLowerCase() === ADMIN_EMAIL.toLowerCase();
    const btnDeleteUser = document.createElement("button");
    btnDeleteUser.type = "button";
    btnDeleteUser.className = isSelfAdmin ? "btn btn-muted" : "btn btn-soft-rose";
    btnDeleteUser.disabled = isSelfAdmin;
    btnDeleteUser.textContent = isSelfAdmin ? "👑 Admin" : "🗑️ Delete";
    btnDeleteUser.addEventListener("click", async () => {
      const label = user.email || user.displayName || user.uid;
      if (!window.confirm(`${label} কে Signed-In Users লিস্ট থেকে ডিলিট করতে চান?`)) return;
      btnDeleteUser.disabled = true;
      try {
        await deleteDoc(doc(db, "users", user.uid));
        showToast(`🗑️ ${label} ডিলিট হয়েছে!`);
      } catch (err) {
        showToast(mapFirestoreError(err), true);
        btnDeleteUser.disabled = false;
      }
    });
    actions.appendChild(btnDeleteUser);
    row.appendChild(actions);

    els.usersList.appendChild(row);
  }
}

async function approveDevice(rawDeviceId, rawName, rawLimit, rawHours) {
  const cleanId = normalizeDeviceId(rawDeviceId);
  if (!isValidDeviceId(cleanId)) {
    showToast("সঠিক Device ID দিন (যেমন SEZ-XXXX-XXXX-XXXX)", true);
    return;
  }
  const cleanName = String(rawName || "").trim().slice(0, 80);
  if (!cleanName) {
    showToast("ইউজারের নাম লিখুন।", true);
    return;
  }
  const limit = Number.parseInt(rawLimit, 10);
  if (Number.isNaN(limit) || limit < 0 || limit > 100000) {
    showToast("সঠিক Auto Mail Limit দিন (0 - 100000)।", true);
    return;
  }
  const hours = Math.min(720, Math.max(1, Number.parseInt(rawHours, 10) || DEFAULT_HOURS));
  const expiresAt = Timestamp.fromMillis(Date.now() + hours * 3600 * 1000);

  const payload = {
    deviceId: cleanId,
    userName: cleanName,
    autoMailLimit: limit,
    autoMailUsed: 0,
    durationHours: hours,
    approvedAt: serverTimestamp(),
    expiresAt,
    active: true
  };

  els.btnApproveDevice.disabled = true;
  try {
    await setDoc(doc(db, "meta_ig_access", cleanId), payload);
    setListenerError("write_approval", null);
    showToast(`✅ ${cleanName} (${cleanId}) কে ${hours}h ও ${limit} Auto Mail লিমিটে অ্যাপ্রুভ করা হয়েছে!`);
  } catch (err) {
    const msg = mapFirestoreError(err);
    setListenerError("write_approval", err);
    showToast(msg, true);
  } finally {
    els.btnApproveDevice.disabled = false;
  }
}

function startDashboardListeners() {
  detachDashboardListeners();
  els.syncPill.textContent = "⏳ Connecting...";
  els.syncPill.className = "status-pill status-warn";

  // 1. app_config/control
  state.unsubs.push(
    onSnapshot(
      doc(db, "app_config", "control"),
      (snap) => {
        setListenerError("control", null);
        if (snap.exists()) {
          const data = snap.data();
          state.control = {
            appEnabled: data.appEnabled ?? true,
            appOffTitle: data.appOffTitle ?? "APP TEMPORARILY OFF",
            appOffMessage: data.appOffMessage ?? "",
            allWorksEnabled: data.allWorksEnabled ?? true,
            workFacebookEnabled: data.workFacebookEnabled ?? true,
            workMetaEnabled: data.workMetaEnabled ?? true,
            workInstagramEnabled: data.workInstagramEnabled ?? true,
            workOffMessage: data.workOffMessage ?? ""
          };
          const ts = data.updatedAt?.toMillis?.() || 0;
          els.controlLastUpdated.textContent = ts ? `Updated: ${formatDateTime(ts)}` : "Synced";
          bindControlInputs(state.control);
          els.controlSyncMsg.textContent = "● Firestore Real-time Connected";
          els.controlSyncMsg.style.color = "#34d399";
        } else {
          bindControlInputs(state.control);
          els.controlSyncMsg.textContent = "ℹ️ প্রথমবার Save চাপলে control ডকুমেন্ট তৈরি হবে।";
          els.controlSyncMsg.style.color = "#93c5fd";
        }
      },
      (err) => {
        setListenerError("control", err);
        els.controlSyncMsg.textContent = `❌ ${mapFirestoreError(err)}`;
        els.controlSyncMsg.style.color = "#fda4af";
      }
    )
  );

  // 2. app_config/notice
  state.unsubs.push(
    onSnapshot(
      doc(db, "app_config", "notice"),
      (snap) => {
        setListenerError("notice", null);
        if (snap.exists() && snap.data()?.active) {
          const data = snap.data();
          els.noticeStatusBadge.textContent = "ACTIVE";
          els.noticeStatusBadge.className = "badge badge-green";
          if (!els.etNoticeTitle.value.trim()) els.etNoticeTitle.value = data.title || "";
          if (!els.etNoticeBody.value.trim()) els.etNoticeBody.value = data.body || "";
          if (!els.etNoticeLink.value.trim()) els.etNoticeLink.value = data.link || "";
        } else {
          els.noticeStatusBadge.textContent = "INACTIVE";
          els.noticeStatusBadge.className = "badge badge-amber";
        }
      },
      (err) => {
        setListenerError("notice", err);
        els.noticeStatusBadge.textContent = "ERROR";
        els.noticeStatusBadge.className = "badge badge-rose";
      }
    )
  );

  // 3. meta_ig_access
  state.unsubs.push(
    onSnapshot(
      collection(db, "meta_ig_access"),
      (snap) => {
        setListenerError("approvals", null);
        state.approvals = snap.docs
          .map((d) => {
            const data = d.data();
            return {
              deviceId: data.deviceId || d.id,
              userName: data.userName || "",
              autoMailLimit: Number(data.autoMailLimit ?? 0),
              autoMailUsed: Number(data.autoMailUsed ?? 0),
              durationHours: Number(data.durationHours ?? DEFAULT_HOURS),
              approvedAtMs: data.approvedAt?.toMillis?.() || 0,
              expiresAtMs: data.expiresAt?.toMillis?.() || 0,
              active: Boolean(data.active)
            };
          })
          .sort((a, b) => b.approvedAtMs - a.approvedAtMs);
        renderApprovals();
      },
      (err) => {
        setListenerError("approvals", err);
        els.approvalsList.innerHTML = `<div class="alert alert-rose">${mapFirestoreError(err)}</div>`;
      }
    )
  );

  // 4. users
  state.unsubs.push(
    onSnapshot(
      collection(db, "users"),
      (snap) => {
        setListenerError("users", null);
        state.users = snap.docs
          .map((d) => {
            const data = d.data();
            return {
              uid: data.uid || d.id,
              displayName: data.displayName || "User",
              email: data.email || "",
              appVersion: data.appVersion || "1.5",
              deviceId: data.deviceId || "",
              lastSeenAtMs: data.lastSeenAt?.toMillis?.() || 0
            };
          })
          .sort((a, b) => b.lastSeenAtMs - a.lastSeenAtMs);
        renderUsers();
      },
      (err) => {
        setListenerError("users", err);
        els.usersList.innerHTML = `<div class="alert alert-rose">${mapFirestoreError(err)}</div>`;
      }
    )
  );
}

// Event bindings
els.tabSignIn.addEventListener("click", () => setAuthMode(false));
els.tabSignUp.addEventListener("click", () => setAuthMode(true));

els.btnTogglePassword.addEventListener("click", () => {
  const isPwd = els.authPassword.type === "password";
  els.authPassword.type = isPwd ? "text" : "password";
  els.btnTogglePassword.textContent = isPwd ? "HIDE" : "SHOW";
});

els.authForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  if (state.isSubmittingAuth) return;

  const name = els.authName.value.trim();
  const email = els.authEmail.value.trim();
  const password = els.authPassword.value;

  els.authErrorBox.classList.add("hidden");

  if (state.isSignUpMode && !name) {
    els.authErrorBox.textContent = "আপনার নাম লিখুন।";
    els.authErrorBox.classList.remove("hidden");
    return;
  }
  if (!email) {
    els.authErrorBox.textContent = "সঠিক Email লিখুন।";
    els.authErrorBox.classList.remove("hidden");
    return;
  }
  if (state.isSignUpMode && password.length < 6) {
    els.authErrorBox.textContent = "Password কমপক্ষে ৬ অক্ষরের হতে হবে।";
    els.authErrorBox.classList.remove("hidden");
    return;
  }

  state.isSubmittingAuth = true;
  els.btnAuthSubmit.disabled = true;
  els.btnAuthSubmit.textContent = state.isSignUpMode ? "Creating Account..." : "Signing in...";

  try {
    if (state.isSignUpMode) {
      const cred = await createUserWithEmailAndPassword(auth, email, password);
      if (cred.user) {
        await updateProfile(cred.user, { displayName: name.slice(0, 100) }).catch(() => {});
        await sendEmailVerification(cred.user).catch(() => {});
        showToast("অ্যাকাউন্ট তৈরি হয়েছে! ইনবক্সে ভেরিফিকেশন লিংক পাঠানো হয়েছে।");
      }
    } else {
      const cred = await signInWithEmailAndPassword(auth, email, password);
      await cred.user?.reload().catch(() => {});
      await cred.user?.getIdToken(true).catch(() => {});
    }
  } catch (err) {
    els.authErrorBox.textContent = mapAuthError(err);
    els.authErrorBox.classList.remove("hidden");
  } finally {
    state.isSubmittingAuth = false;
    els.btnAuthSubmit.disabled = false;
    els.btnAuthSubmit.textContent = state.isSignUpMode ? "Create Account" : "Sign In";
  }
});

els.btnForgotPassword.addEventListener("click", async () => {
  const email = els.authEmail.value.trim();
  if (!email) {
    els.authErrorBox.textContent = "Password রিসেট করতে আগে Email লিখুন।";
    els.authErrorBox.classList.remove("hidden");
    return;
  }
  els.btnForgotPassword.disabled = true;
  try {
    await sendPasswordResetEmail(auth, email);
    showToast("Password রিসেট লিংক Email-এ পাঠানো হয়েছে।");
  } catch (err) {
    els.authErrorBox.textContent = mapAuthError(err);
    els.authErrorBox.classList.remove("hidden");
  } finally {
    els.btnForgotPassword.disabled = false;
  }
});

els.btnSendVerifyEmail.addEventListener("click", async () => {
  const user = auth.currentUser;
  if (!user) return;
  els.btnSendVerifyEmail.disabled = true;
  try {
    await sendEmailVerification(user);
    showToast("ভেরিফিকেশন লিংক পাঠানো হয়েছে। ইনবক্স/স্প্যাম চেক করে Refresh Status চাপুন।");
  } catch (err) {
    showToast(mapAuthError(err), true);
  } finally {
    els.btnSendVerifyEmail.disabled = false;
  }
});

els.btnRefreshVerify.addEventListener("click", async () => {
  const user = auth.currentUser;
  if (!user) return;
  els.btnRefreshVerify.disabled = true;
  try {
    await user.reload();
    await user.getIdToken(true);
    handleAuthChange(auth.currentUser);
    if (auth.currentUser?.emailVerified) {
      showToast("✅ Email ভেরিফাই সম্পন্ন! Admin Panel আনলক হয়েছে।");
    } else {
      showToast("এখনো ভেরিফাই হয়নি। ইমেইলের লিংকে ক্লিক করে আবার চেষ্টা করুন।", true);
    }
  } catch (err) {
    showToast(mapAuthError(err), true);
  } finally {
    els.btnRefreshVerify.disabled = false;
  }
});

async function handleSignOut() {
  detachDashboardListeners();
  await signOut(auth);
  els.authPassword.value = "";
}

els.btnSignOut.addEventListener("click", handleSignOut);
els.btnVerifySignOut.addEventListener("click", handleSignOut);

els.btnHeaderRefresh.addEventListener("click", () => {
  startDashboardListeners();
  showToast("Firestore রিফ্রেশ হচ্ছে...");
});

[
  els.swAppEnabled,
  els.swAllWorksEnabled,
  els.swWorkFb,
  els.swWorkMeta,
  els.swWorkIg
].forEach((sw) => {
  sw.addEventListener("change", () => {
    if (!state.isUpdatingFromSnapshot) {
      saveControls();
    }
  });
});

els.btnSaveControls.addEventListener("click", saveControls);

els.btnEnableAll.addEventListener("click", () => {
  state.isUpdatingFromSnapshot = true;
  els.swAppEnabled.checked = true;
  els.swAllWorksEnabled.checked = true;
  els.swWorkFb.checked = true;
  els.swWorkMeta.checked = true;
  els.swWorkIg.checked = true;
  state.isUpdatingFromSnapshot = false;
  saveControls();
});

els.btnLockApp.addEventListener("click", () => {
  state.isUpdatingFromSnapshot = true;
  els.swAppEnabled.checked = false;
  state.isUpdatingFromSnapshot = false;
  saveControls();
});

els.btnApproveDevice.addEventListener("click", () => {
  approveDevice(
    els.etApproveDeviceId.value,
    els.etApproveUserName.value,
    els.etApproveAutoMailLimit.value,
    els.etApproveHours.value
  );
});

els.btnDeleteExpired.addEventListener("click", async () => {
  const now = Date.now();
  const expired = state.approvals.filter(
    (r) => !(r.active && r.expiresAtMs > now) && isValidDeviceId(r.deviceId)
  );
  if (expired.length === 0) {
    showToast("কোনো মেয়াদোত্তীর্ণ ডিভাইস নেই।");
    return;
  }
  els.btnDeleteExpired.disabled = true;
  try {
    const batch = writeBatch(db);
    expired.slice(0, 400).forEach((rec) => {
      batch.delete(doc(db, "meta_ig_access", rec.deviceId));
    });
    await batch.commit();
    showToast(`🧹 ${Math.min(expired.length, 400)} টি মেয়াদোত্তীর্ণ ডিভাইস ডিলিট হয়েছে!`);
  } catch (err) {
    showToast(mapFirestoreError(err), true);
  } finally {
    els.btnDeleteExpired.disabled = false;
  }
});

els.btnSendNotice.addEventListener("click", async () => {
  const title = (els.etNoticeTitle.value || "").trim().slice(0, 150);
  const body = (els.etNoticeBody.value || "").trim().slice(0, 1000);
  const link = (els.etNoticeLink.value || "").trim().slice(0, 500);

  if (!title && !body) {
    showToast("Notice Title বা Body লিখুন।", true);
    return;
  }
  if (link && !/^https?:\/\//i.test(link)) {
    showToast("Link অবশ্যই http:// বা https:// দিয়ে শুরু হতে হবে।", true);
    return;
  }

  const noticeId = `notice_${Date.now()}`;
  els.btnSendNotice.disabled = true;
  try {
    await setDoc(doc(db, "app_config", "notice"), {
      noticeId,
      title,
      body,
      link,
      active: true,
      sentAt: serverTimestamp()
    });
    showToast(`🚀 Notice পাঠানো হয়েছে (${noticeId})`);
  } catch (err) {
    showToast(mapFirestoreError(err), true);
  } finally {
    els.btnSendNotice.disabled = false;
  }
});

els.btnClearNotice.addEventListener("click", async () => {
  els.btnClearNotice.disabled = true;
  try {
    await setDoc(doc(db, "app_config", "notice"), {
      noticeId: "",
      title: "",
      body: "",
      link: "",
      active: false,
      sentAt: serverTimestamp()
    });
    showToast("🧹 Active Notice বন্ধ করা হয়েছে।");
  } catch (err) {
    showToast(mapFirestoreError(err), true);
  } finally {
    els.btnClearNotice.disabled = false;
  }
});

els.searchApprovals.addEventListener("input", renderApprovals);
els.searchUsers.addEventListener("input", renderUsers);

function handleAuthChange(user) {
  if (!user) {
    detachDashboardListeners();
    els.headerActions.classList.add("hidden");
    els.verifyGateSection.classList.add("hidden");
    els.dashboardSection.classList.add("hidden");
    els.authSection.classList.remove("hidden");
    els.headerSubtitle.textContent = "Web Admin Control Panel";
    return;
  }

  const email = (user.email || "").toLowerCase();
  const isAdminEmail = email === ADMIN_EMAIL.toLowerCase();
  const isVerified = Boolean(user.emailVerified);

  els.authSection.classList.add("hidden");
  els.headerActions.classList.remove("hidden");
  els.headerSubtitle.textContent = user.email || "Signed In";

  if (!isAdminEmail) {
    detachDashboardListeners();
    els.dashboardSection.classList.add("hidden");
    els.verifyGateSection.classList.remove("hidden");
    els.verifyTitle.textContent = "শুধুমাত্র অ্যাডমিন অ্যাক্সেস অনুমোদিত";
    els.verifyMessage.innerHTML =
      `আপনি <code>${user.email || user.uid}</code> দিয়ে লগইন করেছেন। Web Admin Panel ব্যবহার করতে <code>${ADMIN_EMAIL}</code> দিয়ে লগইন করুন।`;
    els.btnSendVerifyEmail.classList.add("hidden");
    els.btnRefreshVerify.classList.add("hidden");
    els.syncPill.textContent = "🔒 Non-Admin";
    els.syncPill.className = "status-pill status-err";
    return;
  }

  if (!isVerified) {
    detachDashboardListeners();
    els.dashboardSection.classList.add("hidden");
    els.verifyGateSection.classList.remove("hidden");
    els.verifyTitle.textContent = "অ্যাডমিন Email ভেরিফিকেশন প্রয়োজন";
    els.verifyMessage.innerHTML =
      `আপনার <code>${ADMIN_EMAIL}</code> অ্যাকাউন্ট এখনো ভেরিফাই করা হয়নি। Gmail ইনবক্সে যাওয়া ভেরিফিকেশন লিংকে ক্লিক করে <b>Refresh Status</b> চাপুন।`;
    els.btnSendVerifyEmail.classList.remove("hidden");
    els.btnRefreshVerify.classList.remove("hidden");
    els.syncPill.textContent = "⏳ Verify Email";
    els.syncPill.className = "status-pill status-warn";
    return;
  }

  els.verifyGateSection.classList.add("hidden");
  els.dashboardSection.classList.remove("hidden");
  startDashboardListeners();
}

setAuthMode(false);
onAuthStateChanged(auth, (user) => {
  handleAuthChange(user);
});
