const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const FIRST_UID = "first_owner_111";
const SECOND_UID = "second_customer_222";
const THIRD_UID = "third_customer_333";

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

test("First user atomically claims Owner/Admin; second user is blocked from claiming Owner", async () => {
  const firstDb = testEnv.authenticatedContext(FIRST_UID).firestore();
  const secondDb = testEnv.authenticatedContext(SECOND_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // First user runs atomic batch: owner_claim + admins/{uid}
  const batch1 = firstDb.batch();
  batch1.set(firstDb.collection("app_settings").doc("owner_claim"), {
    ownerUid: FIRST_UID,
    claimedAt: now,
  });
  batch1.set(firstDb.collection("admins").doc(FIRST_UID), {
    enabled: true,
    isOwner: true,
    role: "OWNER",
    grantedBy: FIRST_UID,
    createdAt: now,
  });
  await assertSucceeds(batch1.commit());

  // Second user trying to claim owner_claim or admins must FAIL
  const batch2 = secondDb.batch();
  batch2.set(secondDb.collection("app_settings").doc("owner_claim"), {
    ownerUid: SECOND_UID,
    claimedAt: now,
  });
  batch2.set(secondDb.collection("admins").doc(SECOND_UID), {
    enabled: true,
    isOwner: true,
    role: "OWNER",
    grantedBy: SECOND_UID,
    createdAt: now,
  });
  await assertFails(batch2.commit());

  // Standalone self-promotion by second user must also FAIL
  await assertFails(
    secondDb.collection("admins").doc(SECOND_UID).set({
      enabled: true,
      isOwner: false,
      role: "ADMIN",
      grantedBy: SECOND_UID,
      createdAt: now,
    })
  );

  // Owner CAN promote Second User to Admin, and revoke Third User
  await assertSucceeds(
    firstDb.collection("admins").doc(SECOND_UID).set({
      enabled: true,
      isOwner: false,
      role: "ADMIN",
      grantedBy: FIRST_UID,
      createdAt: now,
    })
  );

  // Second user (non-owner Admin) cannot promote Third User
  await assertFails(
    secondDb.collection("admins").doc(THIRD_UID).set({
      enabled: true,
      isOwner: false,
      role: "ADMIN",
      grantedBy: SECOND_UID,
      createdAt: now,
    })
  );
});
