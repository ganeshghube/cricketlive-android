const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function sampleSchedule(uid, ts) {
  return {
    userId: uid,
    title: "Blues vs Ramblers",
    teamA: "Blues",
    teamB: "Ramblers",
    scheduledAtMillis: Date.now() + 3600000,
    scheduledDateLabel: "2026-12-09",
    scheduledTimeLabel: "19:30",
    platform: "YOUTUBE",
    privacy: "PUBLIC",
    channelName: "Alice Cricket TV",
    status: "SCHEDULED",
    overlayEnabled: true,
    startedAtMillis: 0,
    endedAtMillis: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write profiles or stream schedules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("streamSchedules").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("streamSchedules").doc("sched_1").set(sampleSchedule(ALICE_UID, ts))
  );
});

test("Owner can create schedule, go LIVE, and end broadcast while terminal ENDED state locks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("streamSchedules").doc("sched_1");

  // Create SCHEDULED event
  await assertSucceeds(ref.set(sampleSchedule(ALICE_UID, created)));

  // Invalid jump directly from SCHEDULED -> ENDED must fail
  await assertFails(
    ref.update({
      status: "ENDED",
      endedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Transition SCHEDULED -> LIVE succeeds
  const startedAt = Date.now();
  await assertSucceeds(
    ref.update({
      status: "LIVE",
      startedAtMillis: startedAt,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Transition LIVE -> ENDED succeeds
  await assertSucceeds(
    ref.update({
      status: "ENDED",
      endedAtMillis: startedAt + 60000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Subsequent updates to ENDED schedule must fail
  await assertFails(
    ref.update({
      title: "Tampered Title",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Rejects @DocumentId id field injection, cross-user access, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Injecting 'id' breaks @DocumentId contract and must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("streamSchedules").doc("sched_bad").set({
      ...sampleSchedule(ALICE_UID, ts),
      id: "sched_bad",
    })
  );

  // Future timestamp > request.time rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("streamSchedules").doc("sched_future").set(
      sampleSchedule(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Create valid schedule for Alice, then verify Bob cannot list, read, or write it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("streamSchedules").doc("sched_alice").set(
      sampleSchedule(ALICE_UID, ts)
    )
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("streamSchedules").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("streamSchedules").doc("sched_alice").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("streamSchedules").doc("sched_alice").delete());

  // User profile create & partial update succeed for owner, fail for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      youtubeChannelTitle: "Alice Cricket TV",
      youtubeStreamKey: "yt-key-123",
      facebookPageName: "Alice Live",
      facebookConnected: true,
      facebookStreamKey: "fb-key-123",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      youtubeChannelTitle: "Alice Updated Studio",
      facebookConnected: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      youtubeChannelTitle: "Hijacked",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Owner can sync and update savedMatches while other users are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const matchRef = aliceDb.collection("users").doc(ALICE_UID).collection("savedMatches").doc("match_1");

  await assertSucceeds(
    matchRef.set({
      userId: ALICE_UID,
      title: "Blues vs Ramblers",
      venue: "Main Oval",
      dateLabel: "Dec 9, 2026",
      batTeam: "Blues",
      bowlTeam: "Ramblers",
      score: "142/3",
      overs: "15.2",
      maxOvers: 20,
      innings: 1,
      target: 0,
      resultSummary: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    matchRef.update({
      score: "156/4",
      overs: "17.0",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedMatches").doc("match_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedMatches").doc("match_1").delete()
  );
});

