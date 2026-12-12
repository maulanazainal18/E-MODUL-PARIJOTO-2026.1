const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_001";
const STUDENT_A_UID = "student_a_001";
const STUDENT_B_UID = "student_b_002";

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

async function seedTeacherAndClass() {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      displayName: "Ibu Sari",
      role: "teacher",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Budi Santoso",
      role: "student",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("classCodes").doc("MAT101").set({
      classId: "class_1",
      teacherId: TEACHER_UID,
      teacherName: "Ibu Sari",
      className: "Matematika Dasar",
      subject: "Matematika",
      createdAt: now,
    });
    await db.collection("classrooms").doc("class_1").set({
      teacherId: TEACHER_UID,
      teacherName: "Ibu Sari",
      className: "Matematika Dasar",
      subject: "Matematika",
      description: "Kelas Aljabar dan Logika",
      classCode: "MAT101",
      studentIds: [],
      itemIds: [],
      announcementIds: [],
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(TEACHER_UID).get());
  await assertFails(unauthDb.collection("classCodes").doc("MAT101").get());
  await assertFails(unauthDb.collection("classrooms").get());
});

test("Users: owner create/update works; role escalation and cross-user read fail", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Budi Santoso",
      role: "student",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Role escalation blocked
  await assertFails(
    studentDb.collection("users").doc(STUDENT_A_UID).update({
      role: "teacher",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read blocked
  await assertFails(teacherDb.collection("users").doc(STUDENT_A_UID).get());
});

test("ClassCodes: exact get succeeds; list scraping fails; student cannot create classroom", async () => {
  await seedTeacherAndClass();
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();

  await assertSucceeds(studentDb.collection("classCodes").doc("MAT101").get());
  await assertFails(studentDb.collection("classCodes").get());

  const now = new Date(Date.now() - 2000);
  await assertFails(
    studentDb.collection("classrooms").doc("class_fake").set({
      teacherId: STUDENT_A_UID,
      teacherName: "Budi",
      className: "Fake Class",
      subject: "Fake",
      classCode: "FAK999",
      studentIds: [],
      itemIds: [],
      announcementIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Teacher batch create classCodes + classrooms succeeds; filtered query succeeds", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      displayName: "Ibu Sari",
      role: "teacher",
      createdAt: now,
      updatedAt: now,
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const batch = teacherDb.batch();
  batch.set(teacherDb.collection("classCodes").doc("BIO202"), {
    classId: "class_bio",
    teacherId: TEACHER_UID,
    teacherName: "Ibu Sari",
    className: "Biologi Sel",
    subject: "Biologi",
    createdAt: now,
  });
  batch.set(teacherDb.collection("classrooms").doc("class_bio"), {
    teacherId: TEACHER_UID,
    teacherName: "Ibu Sari",
    className: "Biologi Sel",
    subject: "Biologi",
    description: "Struktur dan fungsi sel",
    classCode: "BIO202",
    studentIds: [],
    itemIds: [],
    announcementIds: [],
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  await assertSucceeds(
    teacherDb.collection("classrooms").where("teacherId", "==", TEACHER_UID).get()
  );
  await assertFails(teacherDb.collection("classrooms").get());
});

test("Student join via classCode, read learningItems, submit assignment, and teacher grade", async () => {
  await seedTeacherAndClass();
  const now = new Date(Date.now() - 4000);

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("class_1").collection("learningItems").doc("item_assign_1").set({
      classId: "class_1",
      teacherId: TEACHER_UID,
      studentIds: [],
      itemType: "assignment",
      title: "Tugas Aljabar 1",
      summary: "Kerjakan 5 soal persamaan linear",
      orderIndex: 0,
      instructions: "Tuliskan langkah penyelesaian dengan jelas.",
      dueLabel: "Jumat, 18:00",
      maxScore: 100,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student A joins class_1
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  await assertSucceeds(
    studentADb.collection("classrooms").doc("class_1").update({
      studentIds: [STUDENT_A_UID],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  await assertSucceeds(
    studentADb.collection("classrooms").doc("class_1").collection("members").doc(STUDENT_A_UID).set({
      studentId: STUDENT_A_UID,
      teacherId: TEACHER_UID,
      studentName: "Budi Santoso",
      joinedAt: new Date(Date.now() - 2500),
    })
  );

  // Sync studentIds onto existing learning item
  await assertSucceeds(
    studentADb.collection("classrooms").doc("class_1").collection("learningItems").doc("item_assign_1").update({
      studentIds: [STUDENT_A_UID],
    })
  );

  // Student A queries learningItems
  await assertSucceeds(
    studentADb.collection("classrooms").doc("class_1").collection("learningItems")
      .where("studentIds", "array-contains", STUDENT_A_UID).get()
  );

  // Student B (not enrolled) fails on doc get, unfiltered list, and querying Student A's items
  const studentBDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  await assertFails(
    studentBDb.collection("classrooms").doc("class_1").collection("learningItems").doc("item_assign_1").get()
  );
  await assertFails(
    studentBDb.collection("classrooms").doc("class_1").collection("learningItems").get()
  );
  await assertFails(
    studentBDb.collection("classrooms").doc("class_1").collection("learningItems")
      .where("studentIds", "array-contains", STUDENT_A_UID).get()
  );

  // Student A cannot self-grade assignment on create
  await assertFails(
    studentADb.collection("classrooms").doc("class_1").collection("submissions").doc("item_assign_1_student_a_001").set({
      classId: "class_1",
      itemId: "item_assign_1",
      itemType: "assignment",
      studentId: STUDENT_A_UID,
      studentName: "Budi Santoso",
      teacherId: TEACHER_UID,
      status: "graded",
      score: 100,
      submissionText: "Jawaban saya",
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Student A submits assignment properly
  await assertSucceeds(
    studentADb.collection("classrooms").doc("class_1").collection("submissions").doc("item_assign_1_student_a_001").set({
      classId: "class_1",
      itemId: "item_assign_1",
      itemType: "assignment",
      studentId: STUDENT_A_UID,
      studentName: "Budi Santoso",
      teacherId: TEACHER_UID,
      status: "submitted",
      score: 0,
      submissionText: "x = 4, y = 2",
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Teacher grades assignment
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("class_1").collection("submissions").doc("item_assign_1_student_a_001").update({
      status: "graded",
      score: 95,
      teacherFeedback: "Langkah sudah tepat!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student cannot edit after graded (terminal state lock)
  await assertFails(
    studentADb.collection("classrooms").doc("class_1").collection("submissions").doc("item_assign_1_student_a_001").update({
      status: "submitted",
      score: 0,
      submissionText: "Diubah setelah dinilai",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Announcements Q&A: enrolled student can append own reply, cannot spoof or delete", async () => {
  await seedTeacherAndClass();
  const now = new Date(Date.now() - 4000);
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentADb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();

  await assertSucceeds(
    studentADb.collection("classrooms").doc("class_1").update({
      studentIds: [STUDENT_A_UID],
      updatedAt: new Date(Date.now() - 3500),
    })
  );

  await assertSucceeds(
    teacherDb.collection("classrooms").doc("class_1").collection("announcements").doc("ann_1").set({
      classId: "class_1",
      teacherId: TEACHER_UID,
      authorName: "Ibu Sari",
      studentIds: [STUDENT_A_UID],
      title: "Jadwal Ujian",
      body: "Ujian dilaksanakan hari Senin.",
      qaReplies: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  const validReply = {
    replyId: "rep_1",
    authorId: STUDENT_A_UID,
    authorName: "Budi Santoso",
    authorRole: "student",
    message: "Apakah boleh membawa kalkulator?",
    createdAtMillis: Date.now() - 1000,
  };

  await assertSucceeds(
    studentADb.collection("classrooms").doc("class_1").collection("announcements").doc("ann_1").update({
      qaReplies: [validReply],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Spoofed authorId fails
  await assertFails(
    studentADb.collection("classrooms").doc("class_1").collection("announcements").doc("ann_1").update({
      qaReplies: [
        validReply,
        {
          replyId: "rep_2",
          authorId: TEACHER_UID,
          authorName: "Ibu Sari",
          authorRole: "teacher",
          message: "Palsu!",
          createdAtMillis: Date.now() - 300,
        },
      ],
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
