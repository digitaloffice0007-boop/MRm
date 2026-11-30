const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  return {
    userId: uid,
    displayName: "Alice Coder",
    username: "alice_dev",
    email: "alice@example.com",
    interfaceLanguage: "en",
    selectedCourseId: "python_beg",
    skillLevel: "beginner",
    xp: 0,
    weeklyXp: 0,
    gems: 50,
    hearts: 5,
    maxHearts: 5,
    streakDays: 1,
    streakFreezes: 1,
    dailyGoalXp: 50,
    dailyXpEarned: 0,
    lessonsCompletedCount: 0,
    questionsSolvedCount: 0,
    debugSolvedCount: 0,
    perfectLessonsCount: 0,
    earnedBadges: [],
    leagueTier: "Bronze",
    isPublicLeaderboard: true,
    notificationsEnabled: true,
    dailyReminderEnabled: true,
    streakReminderEnabled: true,
    darkModePreference: "system",
    isSuspended: false,
    role: "learner",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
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

test("Unauthenticated user cannot read or write profiles or leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard").where("isPublic", "==", true).get());
  await assertFails(unauthDb.collection("courses").where("isPublished", "==", true).get());
});

test("Authenticated owner can create and update own profile, cannot escalate role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  // Reject role escalation
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "admin" }));

  // Reject ghost field
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ ghostField: true }));

  // Allow valid XP/gems update
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    xp: 20,
    weeklyXp: 20,
    gems: 60,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Cross-user isolation: Bob cannot read or write Alice's profile or progress", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("progress").doc("py_1").set({
      userId: ALICE_UID,
      courseId: "python_beg",
      lessonId: "py_1",
      completed: true,
      bestScore: 100,
      xpEarned: 15,
      updatedAt: new Date(Date.now() - 1000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("progress").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_code").doc("s1").set({
    userId: BOB_UID,
    title: "Hack",
    language: "python",
    code: "print(1)",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Leaderboard query alignment: filtered isPublic query succeeds, unfiltered query fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_dev",
      weeklyXp: 100,
      totalXp: 250,
      leagueTier: "Silver",
      streakDays: 3,
      isPublic: true,
      updatedAt: new Date(Date.now() - 1000),
    });
    await db.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      username: "bob_dev",
      weeklyXp: 80,
      totalXp: 120,
      leagueTier: "Bronze",
      streakDays: 1,
      isPublic: false,
      updatedAt: new Date(Date.now() - 1000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("leaderboard").where("isPublic", "==", true).get());
  await assertFails(aliceDb.collection("leaderboard").get());
  await assertFails(aliceDb.collection("leaderboard").doc(BOB_UID).get());
});

test("Email spoofing test: unverified admin email is rejected; verified admin succeeds", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "jionews0@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(spoofDb.collection("courses").doc("custom_rust").set({
    courseId: "custom_rust",
    title: "Rust Basics",
    level: "beginner",
    languageKey: "rust",
    isPublished: true,
    orderIndex: 1,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "jionews0@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(adminDb.collection("courses").doc("custom_rust").set({
    courseId: "custom_rust",
    title: "Rust Basics",
    level: "beginner",
    languageKey: "rust",
    isPublished: true,
    orderIndex: 1,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("AI lessons, chat history, usage, analytics, and settings enforce ownership and admin RBAC", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "jionews0@gmail.com", email_verified: true }).firestore();

  const ts = new Date(Date.now() - 1000);

  // Alice can create her own AI lesson and chat message
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_lessons").doc("ai_py_1").set({
      userId: ALICE_UID,
      lessonId: "ai_py_1",
      courseId: "python_beg",
      title: "Loops Deep Dive",
      topicTag: "for loops",
      difficultyLevel: "beginner",
      languageCode: "bn",
      intro: "Intro text",
      explanation: "Detailed explanation",
      lineByLineBreakdown: ["Line 1: prints items"],
      codeExample: "for i in range(3):\n  print(i)",
      expectedOutput: "0\n1\n2",
      questions: [{ prompt: "Output?", correctAnswer: "0" }],
      orderIndex: 100,
      xpReward: 20,
      gemsReward: 8,
      modelUsed: "gemini-3.8-flash",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_history").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      courseId: "python_beg",
      languageCode: "en",
      messageText: "Explain list comprehension",
      codeSnippet: "",
      modelUsed: "gemini-3.8-flash",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("learning_analytics").doc("summary").set({
      userId: ALICE_UID,
      weakTopics: ["Recursion"],
      masteredTopics: ["Variables"],
      coveredLessonTitles: ["Loops Deep Dive"],
      totalAttempts: 3,
      totalCorrect: 12,
      totalWrong: 3,
      averageAccuracyPct: 80,
      learningPace: "steady",
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_usage").doc("2026-11-17").set({
      userId: ALICE_UID,
      dateKey: "2026-11-17",
      lessonsGeneratedToday: 1,
      quizzesGeneratedToday: 0,
      chatMessagesToday: 1,
      debugRequestsToday: 0,
      totalCallsToday: 2,
      lastModelUsed: "gemini-3.8-flash",
      lastError: "",
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("ai_usage_logs").doc("log_1").set({
      userId: ALICE_UID,
      feature: "lesson_gen",
      modelUsed: "gemini-3.8-flash",
      courseId: "python_beg",
      languageCode: "bn",
      success: true,
      latencyMs: 1400,
      estimatedTokens: 650,
      errorMessage: "",
      createdAt: ts,
    })
  );

  // Bob cannot read Alice's AI lessons, chat, or usage logs
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_lessons").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chat_history").get());
  await assertFails(bobDb.collection("ai_usage_logs").doc("log_1").get());
  await assertFails(bobDb.collection("ai_usage_logs").get());

  // Bob CAN query his own logs
  await assertSucceeds(bobDb.collection("ai_usage_logs").where("userId", "==", BOB_UID).get());

  // Non-admin Alice cannot write global AI settings, Admin can, and Alice can read
  const settingsPayload = {
    aiProvider: "firebase_ai_logic_gemini",
    defaultModel: "gemini-3.8-flash",
    aiEnabled: true,
    dailyLessonLimitPerUser: 15,
    dailyChatLimitPerUser: 40,
    dailyQuizLimitPerUser: 20,
    adaptiveDifficultyEnabled: true,
    updatedBy: ADMIN_UID,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("ai_settings").doc("global").set(settingsPayload));
  await assertSucceeds(adminDb.collection("ai_settings").doc("global").set(settingsPayload));
  await assertSucceeds(aliceDb.collection("ai_settings").doc("global").get());
  await assertSucceeds(adminDb.collection("ai_usage_logs").get());
});

