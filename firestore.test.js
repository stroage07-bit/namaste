const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_founder_1";
const BOB_UID = "bob_dev_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user: denied read and write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@milkcode.ai",
      standardHourlyCredits: 100000,
      bonusMultiplier: 3,
      resetStreakCount: 0,
      maxHourlyCredits: 300000,
      creditsBalance: 300000,
      hourEpochIndex: 498000,
      planTier: "FREE_3X",
      redeemedCode: "",
      themePreference: "STARRY_NIGHT",
      lastResetAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("promo_drops").doc("harshit_123").get());
});

test("Authenticated owner: valid 300,000 initial grant, 4x compounding hourly reset (1.2M -> 4.8M), and cap enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // 1. Valid initial 300,000 credits (3x of 100,000 standard) wallet creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Developer",
      email: "alice@milkcode.ai",
      standardHourlyCredits: 100000,
      bonusMultiplier: 3,
      resetStreakCount: 0,
      maxHourlyCredits: 300000,
      creditsBalance: 300000,
      hourEpochIndex: 498000,
      planTier: "FREE_3X",
      redeemedCode: "",
      themePreference: "STARRY_NIGHT",
      lastResetAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. Valid prompt deduction update (e.g., Opus 5.5 costing 25,000 free credits -> 275,000 left)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 275000,
      updatedAt: updated,
    })
  );

  // 3. Valid 4x hourly reset #1: 300,000 * 4 = 1,200,000 credits (multiplier 3 * 4 = 12)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bonusMultiplier: 12,
      resetStreakCount: 1,
      maxHourlyCredits: 1200000,
      creditsBalance: 1200000,
      hourEpochIndex: 498001,
      lastResetAt: updated,
      updatedAt: updated,
    })
  );

  // 4. Valid 4x hourly reset #2: 1,200,000 * 4 = 4,800,000 credits (multiplier 12 * 4 = 48)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bonusMultiplier: 48,
      resetStreakCount: 2,
      maxHourlyCredits: 4800000,
      creditsBalance: 4800000,
      hourEpochIndex: 498002,
      lastResetAt: updated,
      updatedAt: updated,
    })
  );

  // 5. Reject minting creditsBalance above maxHourlyCredits
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 4800001,
      updatedAt: updated,
    })
  );

  // 6. Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice's profile, credit logs, or projects", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@milkcode.ai",
      standardHourlyCredits: 100000,
      bonusMultiplier: 3,
      resetStreakCount: 0,
      maxHourlyCredits: 300000,
      creditsBalance: 300000,
      hourEpochIndex: 498000,
      planTier: "FREE_3X",
      redeemedCode: "",
      themePreference: "STARRY_NIGHT",
      lastResetAt: created,
      createdAt: created,
      updatedAt: created,
    });
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set({
        userId: ALICE_UID,
        title: "Opus 5.5 Arcade",
        prompt: "Build a space shooter",
        modelId: "opus_5_5",
        modelDisplayName: "Opus 5.5",
        htmlCode: "<h1>Hello</h1>",
        cssCode: "body { color: #fff; }",
        jsCode: "console.log('ready');",
        summary: "Built with Opus 5.5",
        creditsSpent: 25000,
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      creditsBalance: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
});

test("Authenticated owner: CreditLog and WorkspaceProject creation, queries, and updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Credit log creation for 4x reset
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("credit_logs")
      .doc("log_1")
      .set({
        userId: ALICE_UID,
        delta: 1200000,
        balanceAfter: 1200000,
        reason: "4x Hourly Reset #1 (300,000 x 4 = 1,200,000 CR)",
        modelName: "SYSTEM_4X_RESET",
        hourEpochIndex: 498001,
        createdAt: created,
      })
  );

  // List credit logs query (mirrors repository observeCreditLogs)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("credit_logs")
      .get()
  );

  // Project creation (no 'id' key in document map)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set({
        userId: ALICE_UID,
        title: "Quantum Synth App",
        prompt: "Create an interactive synth with GPT Asta 6.2",
        modelId: "gpt_asta_6_2",
        modelDisplayName: "GPT Asta 6.2",
        htmlCode: "<div id='app'></div>",
        cssCode: "body { background: #0B0E17; }",
        jsCode: "console.log('synth');",
        summary: "Generated interactive synth workspace",
        creditsSpent: 20000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial project code update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .update({
        htmlCode: "<div id='app'>Updated</div>",
        updatedAt: updated,
      })
  );

  // List projects query (mirrors repository observeProjects)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
});

test("10-User Founder Promo Drop (Harshit@123): first user claims Founder #1, subsequent users increment up to 10", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("promo_drops").doc("harshit_123").set({
      code: "Harshit@123",
      maxRedemptions: 10,
      redeemedCount: 1,
      redeemedByUids: [ALICE_UID],
      firstRedeemerUid: ALICE_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("promo_drops").doc("harshit_123").update({
      redeemedCount: 2,
      redeemedByUids: [ALICE_UID, BOB_UID],
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("promo_drops").doc("harshit_123").update({
      redeemedCount: 3,
      redeemedByUids: [ALICE_UID, BOB_UID, BOB_UID],
      updatedAt: now,
    })
  );
});
