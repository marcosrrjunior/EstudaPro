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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any user collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("flashcards").doc("c1").set({
      front: "Q", back: "A", sourceTitle: "", sourcePage: 0, sourceKind: "manual",
      reviewCount: 0, lapses: 0, createdAt: ts, updatedAt: ts,
    })
  );
});

test("Owner can create, update, and list subjects, folders, pdfs, and annotations", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const ts2 = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").set({
      name: "Direito Constitucional", color: "#2D65E8", difficulty: 3, knowledge: 50,
      createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").update({
      knowledge: 65, updatedAt: ts2,
    })
  );
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("subjects").get());

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("folders").doc("fol_1").set({
      name: "Edital TRF", tone: "blue", createdAt: ts, updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("pdfs").doc("pdf_1").set({
      title: "Constituição Federal", originalName: "cf88.pdf", localFileName: "pdf_1.pdf",
      bytes: 120000, subjectId: "sub_1", folderId: "fol_1",
      currentPage: 1, totalPages: 120, favorite: false, createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("pdfs").doc("pdf_1").update({
      currentPage: 12, favorite: true, updatedAt: ts2,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("annotations").doc("ann_1").set({
      pdfId: "pdf_1", page: 12, kind: "highlight", color: "yellow",
      strokeWidth: 4.0, comment: "Art. 5º importante", pointsData: "0.1,0.2;0.5,0.2",
      createdAt: ts, updatedAt: ts,
    })
  );

  // Reject ghost `id` field
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_2").set({
      id: "sub_2", name: "Ghost", color: "#2D65E8", difficulty: 2, knowledge: 10,
      createdAt: ts, updatedAt: ts,
    })
  );
});

test("Owner can manage notebooks, notes, flashcards, sessions, questions, targets, and prefs", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const ts2 = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_1").set({
      title: "Caderno Constitucional", description: "Resumo e grifos", subjectId: "sub_1",
      tone: "teal", createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("notebookNotes").doc("nn_1").set({
      notebookId: "nb_1", pdfId: "pdf_1", page: 5, section: "Direitos Fundamentais",
      quote: "Todos são iguais perante a lei.", comment: "Princípio da isonomia",
      color: "yellow", reviewCount: 0, lapses: 0, createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("flashcards").doc("fc_1").set({
      front: "Qual o prazo do recurso?", back: "15 dias úteis.",
      sourceTitle: "CPC", sourcePage: 34, sourceKind: "manual",
      reviewCount: 0, lapses: 0, createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("flashcards").doc("fc_1").update({
      stability: 2.3065, difficulty: 4.9, lastReviewedAtMs: Date.now() - 1000,
      lastGrade: "good", lastResult: "remembered", reviewCount: 1, lapses: 0, updatedAt: ts2,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("sessions").doc("ses_1").set({
      activity: "theory", durationMs: 1800000, notes: "Capítulo 1", source: "timer",
      dayKey: "2026-12-22", startedAtMs: Date.now() - 1800000, createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("questions").doc("q_1").set({
      board: "CEBRASPE", total: 20, correct: 16, wrong: 3, blank: 1,
      seconds: 1200, dayKey: "2026-12-22", notes: "Bateria inicial",
      createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("targets").doc("t_1").set({
      title: "Ler CF/88 art. 1 a 17", unit: "pages", target: 30, progress: 10,
      dueDate: "2026-12-30", notes: "", completed: false, createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("preferences").doc("default").set({
      retention: 90, dailyHours: 3, weeklyHours: 18, pomodoroMinutes: 25, breakMinutes: 5,
      darkMode: false, controlsHidden: true, createdAt: ts, updatedAt: ts,
    })
  );
});

test("Cross-user isolation and immutable/validation guards are enforced", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const ts = new Date(Date.now() - 10000);
    await ctx.firestore().collection("users").doc(BOB_UID).collection("flashcards").doc("bob_fc").set({
      front: "Secret", back: "Answer", sourceTitle: "", sourcePage: 0, sourceKind: "manual",
      reviewCount: 0, lapses: 0, createdAt: ts, updatedAt: ts,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("flashcards").doc("bob_fc").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("flashcards").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("flashcards").doc("bob_fc").delete());

  // Reject invalid retention & future timestamp
  const future = new Date(Date.now() + 60000);
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("preferences").doc("default").set({
      retention: 77, dailyHours: 3, weeklyHours: 18, pomodoroMinutes: 25, breakMinutes: 5,
      darkMode: false, controlsHidden: true, createdAt: future, updatedAt: future,
    })
  );
  // Reject invalid question sum > total
  const now = new Date(Date.now() - 1000);
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("questions").doc("bad_q").set({
      board: "FGV", total: 5, correct: 4, wrong: 3, blank: 0,
      seconds: 300, dayKey: "2026-12-22", notes: "", createdAt: now, updatedAt: now,
    })
  );
});
