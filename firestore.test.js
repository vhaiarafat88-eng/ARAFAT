const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_arafat_01";
const ADMIN_EMAIL = "arafatvhai64@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validControlPayload(overrides = {}) {
  return {
    appEnabled: true,
    appOffTitle: "APP TEMPORARILY OFF",
    appOffMessage: "App paused by admin",
    allWorksEnabled: true,
    workFacebookEnabled: true,
    workFbOldEnabled: true,
    workFbNewEnabled: true,
    workMetaEnabled: true,
    workInstagramEnabled: true,
    workMetaAiEnabled: true,
    workMetaCreatorEnabled: true,
    workMetaAiPaidEnabled: true,
    workOffMessage: "Work paused",
    updatedAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

function validNoticePayload(overrides = {}) {
  return {
    noticeId: "notice_001",
    title: "System Update",
    body: "All servers normal.",
    link: "https://example.com/update",
    active: true,
    sentAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

function validPaidApprovalPayload(email, overrides = {}) {
  const now = Date.now();
  return {
    email,
    userName: "Alice Vai",
    durationValue: 30,
    durationUnit: "MIN",
    isLifetime: false,
    accountLimit: 100,
    accountsUsed: 0,
    approvedAt: new Date(now - 2000),
    expiresAt: new Date(now + 30 * 60 * 1000),
    active: true,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_config").doc("control").get());
  await assertFails(unauthDb.collection("app_config").doc("notice").get());
  await assertFails(unauthDb.collection("app_config").get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("meta_paid_approvals").doc("alice@gmail.com").get());
  await assertFails(
    unauthDb.collection("app_config").doc("control").set(validControlPayload())
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      appVersion: "1.5",
      createdAt: new Date(Date.now() - 1000),
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );
});

test("Signed-in non-admin user: can get control & notice, denied write or list", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("app_config").doc("control").set(validControlPayload());
    await db.collection("app_config").doc("notice").set(validNoticePayload());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("app_config").doc("control").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("notice").get());

  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(aliceDb.collection("users").get());

  await assertFails(
    aliceDb.collection("app_config").doc("control").set(validControlPayload({ appEnabled: false }))
  );
  await assertFails(
    aliceDb.collection("app_config").doc("notice").set(validNoticePayload())
  );
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      email: "alice@gmail.com",
      role: "admin",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing attack: unverified admin email is denied", async () => {
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofAdminDb.collection("app_config").doc("control").set(validControlPayload())
  );
  await assertFails(
    spoofAdminDb.collection("app_config").doc("notice").set(validNoticePayload())
  );
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(spoofAdminDb.collection("meta_paid_approvals").get());
});

test("Verified bootstrapped admin: per-item control toggles and notice writes succeed; invalid payloads fail", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("app_config").doc("control").set(validControlPayload())
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("control").update({
      workMetaAiEnabled: false,
      workMetaAiPaidEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("notice").set(validNoticePayload())
  );
  await assertSucceeds(adminDb.collection("app_config").get());
  await assertSucceeds(adminDb.collection("users").get());

  await assertFails(
    adminDb.collection("app_config").doc("control").set(validControlPayload({ ghost: true }))
  );
  await assertFails(
    adminDb.collection("app_config").doc("control").set(
      validControlPayload({ updatedAt: new Date(Date.now() + 60000) })
    )
  );
  await assertFails(
    adminDb.collection("app_config").doc("notice").set(
      validNoticePayload({ link: "javascript:alert(1)" })
    )
  );
});

test("User session isolation: owner create/update works, cross-user read/write & escalation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@gmail.com",
      appVersion: "1.5",
      createdAt: created,
      lastSeenAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      lastSeenAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      lastSeenAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      appVersion: "1.5",
      role: "admin",
      createdAt: created,
      lastSeenAt: created,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      lastSeenAt: new Date(Date.now() - 500),
    })
  );
});

test("AI daily quota: owner can increment up to 30/day, cannot reset or exceed 30, Bob isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const dateKey = "2026-11-21";
  const quotaRef = aliceDb.collection("users").doc(ALICE_UID).collection("ai_quota").doc(dateKey);

  await assertSucceeds(
    quotaRef.set({
      dateKey,
      count: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    quotaRef.update({
      count: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    quotaRef.update({
      count: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    quotaRef.update({
      count: 4,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("ai_quota").doc(dateKey).set({
      dateKey,
      count: 30,
      updatedAt: new Date(Date.now() - 1000),
    });
  });

  await assertFails(
    quotaRef.update({
      count: 31,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ai_quota").doc(dateKey).get()
  );
});

test("Meta Ai Paid email approval: admin creates (MIN/HOUR/DAY/LIFETIME), verified owner increments strictly +1 up to limit, spoofing & cross-user & expired denied", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "Alice@Gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedAliceDb = testEnv.authenticatedContext("unverified_alice", {
    email: "alice@gmail.com",
    email_verified: false,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();

  const aliceEmail = "alice@gmail.com";
  const payload = validPaidApprovalPayload(aliceEmail, { accountLimit: 2 });

  // Non-admin cannot create, list, or delete
  await assertFails(aliceDb.collection("meta_paid_approvals").doc(aliceEmail).set(payload));
  await assertFails(aliceDb.collection("meta_paid_approvals").get());

  // Admin creates approval for alice@gmail.com
  await assertSucceeds(adminDb.collection("meta_paid_approvals").doc(aliceEmail).set(payload));
  await assertSucceeds(adminDb.collection("meta_paid_approvals").get());

  // Unverified email spoof cannot read or increment
  await assertFails(unverifiedAliceDb.collection("meta_paid_approvals").doc(aliceEmail).get());
  await assertFails(unverifiedAliceDb.collection("meta_paid_approvals").doc(aliceEmail).update({ accountsUsed: 1 }));

  // Bob cannot read or increment Alice's approval
  await assertFails(bobDb.collection("meta_paid_approvals").doc(aliceEmail).get());
  await assertFails(bobDb.collection("meta_paid_approvals").doc(aliceEmail).update({ accountsUsed: 1 }));

  // Verified Alice can read (even if token email has mixed case) and increment 0 -> 1 -> 2
  await assertSucceeds(aliceDb.collection("meta_paid_approvals").doc(aliceEmail).get());
  await assertSucceeds(aliceDb.collection("meta_paid_approvals").doc(aliceEmail).update({ accountsUsed: 1 }));
  await assertSucceeds(aliceDb.collection("meta_paid_approvals").doc(aliceEmail).update({ accountsUsed: 2 }));

  // Exceeding accountLimit fails
  await assertFails(aliceDb.collection("meta_paid_approvals").doc(aliceEmail).update({ accountsUsed: 3 }));

  // Tampering limit, resetting used, or changing lifetime fails
  await assertFails(
    aliceDb.collection("meta_paid_approvals").doc(aliceEmail).update({ accountLimit: 500, accountsUsed: 2 })
  );
  await assertFails(
    aliceDb.collection("meta_paid_approvals").doc(aliceEmail).update({ accountsUsed: 0 })
  );
  await assertFails(aliceDb.collection("meta_paid_approvals").doc(aliceEmail).delete());

  // Lifetime approval succeeds even with past-looking or fixed timestamp anchor when isLifetime == true
  const bobEmail = "bob@gmail.com";
  await assertSucceeds(
    adminDb.collection("meta_paid_approvals").doc(bobEmail).set(
      validPaidApprovalPayload(bobEmail, {
        durationValue: 0,
        durationUnit: "LIFETIME",
        isLifetime: true,
        accountLimit: 100,
        expiresAt: new Date(Date.now() - 10000),
      })
    )
  );
  await assertSucceeds(bobDb.collection("meta_paid_approvals").doc(bobEmail).update({ accountsUsed: 1 }));

  // Expired non-lifetime approval denies increment
  await assertSucceeds(
    adminDb.collection("meta_paid_approvals").doc("expired@gmail.com").set(
      validPaidApprovalPayload("expired@gmail.com", {
        approvedAt: new Date(Date.now() - 3600000),
        expiresAt: new Date(Date.now() - 1000),
        isLifetime: false,
      })
    )
  );
  const expiredDb = testEnv.authenticatedContext("exp_uid", {
    email: "expired@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    expiredDb.collection("meta_paid_approvals").doc("expired@gmail.com").update({ accountsUsed: 1 })
  );

  // Admin can Stop (active=false) -> user blocked; Admin can Start (active=true) -> user allowed
  await assertSucceeds(adminDb.collection("meta_paid_approvals").doc(bobEmail).update({ active: false }));
  await assertFails(bobDb.collection("meta_paid_approvals").doc(bobEmail).update({ accountsUsed: 2 }));
  await assertSucceeds(adminDb.collection("meta_paid_approvals").doc(bobEmail).update({ active: true }));
  await assertSucceeds(bobDb.collection("meta_paid_approvals").doc(bobEmail).update({ accountsUsed: 2 }));

  // Admin can set a New Limit (reset accountsUsed=0 & new accountLimit)
  await assertSucceeds(
    adminDb.collection("meta_paid_approvals").doc(bobEmail).set(
      validPaidApprovalPayload(bobEmail, { accountLimit: 250, accountsUsed: 0, active: true })
    )
  );
  await assertSucceeds(bobDb.collection("meta_paid_approvals").doc(bobEmail).update({ accountsUsed: 1 }));

  // Admin can delete approvals
  await assertSucceeds(adminDb.collection("meta_paid_approvals").doc("expired@gmail.com").delete());
});

test("Meta Ai Paid one-time 30 free trial per Gmail: strictly monotonic 0..30, cannot reset/delete/spoof", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "Alice@Gmail.com",
    email_verified: true,
  }).firestore();
  const aliceReinstalledDb = testEnv.authenticatedContext("alice_new_uid_reinstall", {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedDb = testEnv.authenticatedContext("unv_alice", {
    email: "alice@gmail.com",
    email_verified: false,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();

  const aliceEmail = "alice@gmail.com";
  const trialRef = aliceDb.collection("meta_paid_trials").doc(aliceEmail);

  // Unverified user or Bob cannot create/read Alice's trial
  await assertFails(unverifiedDb.collection("meta_paid_trials").doc(aliceEmail).get());
  await assertFails(bobDb.collection("meta_paid_trials").doc(aliceEmail).get());
  await assertFails(
    bobDb.collection("meta_paid_trials").doc(aliceEmail).set({
      email: aliceEmail,
      trialLimit: 30,
      trialUsed: 1,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified user cannot inflate trialLimit or start at 2
  await assertFails(
    trialRef.set({
      email: aliceEmail,
      trialLimit: 50,
      trialUsed: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    trialRef.set({
      email: aliceEmail,
      trialLimit: 30,
      trialUsed: 5,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified Alice creates trial on 1st success (trialUsed = 1) and increments strictly +1
  await assertSucceeds(
    trialRef.set({
      email: aliceEmail,
      trialLimit: 30,
      trialUsed: 1,
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    trialRef.update({
      trialUsed: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Resetting trialUsed back to 0 or jumping +2 or tampering trialLimit or deleting MUST fail
  await assertFails(
    trialRef.update({
      trialUsed: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    trialRef.update({
      trialUsed: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    trialRef.update({
      trialLimit: 100,
      trialUsed: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(trialRef.delete());

  // When trial reaches 30 (e.g. even after APK uninstall/reinstall with same Gmail), 31 fails & delete fails
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("meta_paid_trials").doc(aliceEmail).set({
      email: aliceEmail,
      trialLimit: 30,
      trialUsed: 30,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 1000),
    });
  });

  await assertFails(
    aliceReinstalledDb.collection("meta_paid_trials").doc(aliceEmail).update({
      trialUsed: 31,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceReinstalledDb.collection("meta_paid_trials").doc(aliceEmail).set({
      email: aliceEmail,
      trialLimit: 30,
      trialUsed: 0,
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(aliceReinstalledDb.collection("meta_paid_trials").doc(aliceEmail).delete());

  // Non-admin cannot list all trials; admin can list/delete
  await assertFails(aliceDb.collection("meta_paid_trials").get());
  await assertSucceeds(adminDb.collection("meta_paid_trials").get());
  await assertSucceeds(adminDb.collection("meta_paid_trials").doc(aliceEmail).delete());
});
