const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_scorer_1";
const BOB_UID = "bob_viewer_2";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validInnings(battingTeam = "Tigers", bowlingTeam = "Lions") {
  return {
    battingTeamName: battingTeam,
    bowlingTeamName: bowlingTeam,
    totalRuns: 48,
    wickets: 2,
    legalBalls: 24,
    wides: 2,
    noBalls: 1,
    byes: 0,
    legByes: 1,
    batters: [{ name: "Rohan", runs: 26, balls: 14, fours: 3, sixes: 1, out: false, dismissalText: "not out" }],
    bowlers: [{ name: "Karim", legalBalls: 12, runsConceded: 22, wickets: 1, maidens: 0, economy: 11.0 }],
    fallOfWickets: [{ wicketNumber: 1, batterName: "Ayan", scoreAtFall: 12, oversText: "1.2", dismissalText: "b Karim" }],
    recentBalls: ["1", "4", "6", "W", "0", "1Wd"],
    overSummaries: [{ overNumber: 1, bowlerName: "Karim", runs: 10, wickets: 1, isMaiden: false, ballLabels: ["1", "4", "W", "0", "4", "1"] }],
  };
}

function validUserMatch(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "Tigers vs Lions",
    venue: "Mirpur Arena",
    teamAName: "Tigers",
    teamBName: "Lions",
    oversLimit: 6,
    playersPerTeam: 11,
    tossWinner: "Tigers",
    tossDecision: "BAT",
    status: "LIVE",
    currentInnings: 1,
    resultText: "Tigers batting first",
    shareCode: "CRK7X2",
    sharingEnabled: true,
    innings1Summary: "48/2 (4.0)",
    innings2Summary: "",
    innings1: validInnings(),
    updatedAtMillis: Date.now() - 1000,
    createdAt: created,
    updatedAt: created,
  };
}

function validSharedMatch(ownerId, code = "CRK7X2", created = new Date(Date.now() - 5000)) {
  return {
    ownerId,
    shareCode: code,
    title: "Tigers vs Lions",
    venue: "Mirpur Arena",
    teamAName: "Tigers",
    teamBName: "Lions",
    oversLimit: 6,
    playersPerTeam: 11,
    tossWinner: "Tigers",
    tossDecision: "BAT",
    status: "LIVE",
    currentInnings: 1,
    resultText: "Tigers batting first",
    sharingEnabled: true,
    innings1: validInnings(),
    updatedAtMillis: Date.now() - 1000,
    createdAt: created,
    updatedAt: created,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles, matches, or shared matches", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(unauth.collection("shared_matches").doc("CRK7X2").get());
  await assertFails(unauth.collection("shared_matches").doc("CRK7X2").set(validSharedMatch(ALICE_UID)));
});

test("Owner can create, update, list, and delete their own matches; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = alice.collection("users").doc(ALICE_UID).collection("matches").doc("match_001");

  await assertSucceeds(ref.set(validUserMatch(ALICE_UID)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertSucceeds(
    ref.update({
      resultText: "Tigers 54/2 (4.2)",
      innings1Summary: "54/2 (4.2)",
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cross-user access denied
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("matches").doc("match_001").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("matches").doc("match_002").set(validUserMatch(BOB_UID)));

  // Reject ghost field / @DocumentId id field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("matches").doc("match_003").set({
      ...validUserMatch(ALICE_UID),
      id: "match_003",
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("matches").doc("match_004").set({
      ...validUserMatch(ALICE_UID, new Date(Date.now() + 60000)),
    })
  );
});

test("Shared matches: signed-in viewer can get by exact code, cannot list others or mutate", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const sharedRef = alice.collection("shared_matches").doc("CRK7X2");

  await assertSucceeds(sharedRef.set(validSharedMatch(ALICE_UID, "CRK7X2")));
  await assertSucceeds(bob.collection("shared_matches").doc("CRK7X2").get());
  await assertSucceeds(alice.collection("shared_matches").where("ownerId", "==", ALICE_UID).get());

  // Unfiltered list rejected
  await assertFails(bob.collection("shared_matches").get());
  // Non-owner update & delete rejected
  await assertFails(bob.collection("shared_matches").doc("CRK7X2").update({ resultText: "Hacked" }));
  await assertFails(bob.collection("shared_matches").doc("CRK7X2").delete());
  // Owner update allowed
  await assertSucceeds(
    sharedRef.update({
      resultText: "Tigers won by 10 runs!",
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
