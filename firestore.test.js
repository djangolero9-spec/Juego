const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_uid_1";
const GUEST_UID = "guest_uid_2";
const STRANGER_UID = "stranger_uid_9";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function baseRoom(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode: "FC86A4",
    roomName: "Refugio Central",
    hostUid: HOST_UID,
    memberUids: [HOST_UID],
    memberNames: ["Vela"],
    status: "WAITING",
    betrayalEnabled: false,
    snapshotJson: "{}",
    revision: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot access rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("rooms").doc("FC86A4").get());
  await assertFails(unauth.collection("rooms").doc("FC86A4").set(baseRoom()));
});

test("Host creates room, guest joins, host updates snapshot, stranger cannot mutate", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(hostDb.collection("rooms").doc("FC86A4").set(baseRoom()));

  // Guest joins waiting room
  await assertSucceeds(
    guestDb.collection("rooms").doc("FC86A4").update({
      memberUids: [HOST_UID, GUEST_UID],
      memberNames: ["Vela", "Nuria"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Guest cannot hijack snapshotJson
  await assertFails(
    guestDb.collection("rooms").doc("FC86A4").update({
      snapshotJson: "{\"hack\":true}",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Host advances game state
  await assertSucceeds(
    hostDb.collection("rooms").doc("FC86A4").update({
      status: "IN_PROGRESS",
      snapshotJson: "{\"night\":1}",
      revision: 1,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Stranger cannot list rooms without matching memberUids or mutate room
  await assertFails(strangerDb.collection("rooms").get());
  await assertSucceeds(hostDb.collection("rooms").where("memberUids", "array-contains", HOST_UID).get());
  await assertFails(strangerDb.collection("rooms").doc("FC86A4").update({ status: "FINISHED" }));
});

test("Actions queue enforces room membership and host-only processing", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(hostDb.collection("rooms").doc("FC86A4").set(baseRoom()));
  await assertSucceeds(
    guestDb.collection("rooms").doc("FC86A4").update({
      memberUids: [HOST_UID, GUEST_UID],
      memberNames: ["Vela", "Nuria"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const actionPayload = {
    senderUid: GUEST_UID,
    senderName: "Nuria",
    hostUid: HOST_UID,
    actionType: "EXPLORE_SOLO",
    payloadJson: "{\"zoneId\":\"hospital\"}",
    processed: false,
    createdAt: new Date(Date.now() - 400),
  };

  await assertSucceeds(
    guestDb.collection("rooms").doc("FC86A4").collection("actions").doc("act_1").set(actionPayload)
  );
  await assertFails(
    strangerDb.collection("rooms").doc("FC86A4").collection("actions").doc("act_bad").set({
      ...actionPayload,
      senderUid: STRANGER_UID,
    })
  );
  await assertFails(
    guestDb.collection("rooms").doc("FC86A4").collection("actions").doc("act_1").update({ processed: true })
  );
  await assertSucceeds(
    hostDb.collection("rooms").doc("FC86A4").collection("actions").doc("act_1").update({ processed: true })
  );
});
