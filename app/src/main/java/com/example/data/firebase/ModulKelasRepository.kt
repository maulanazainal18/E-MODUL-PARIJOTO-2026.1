package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.ClassCodeIndex
import com.example.data.model.Classroom
import com.example.data.model.ClassroomMember
import com.example.data.model.LearningItem
import com.example.data.model.LearningItemType
import com.example.data.model.QaReply
import com.example.data.model.QuizQuestion
import com.example.data.model.StudentSubmission
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.UUID

class ModulKelasRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun <T> safeSnapshotFlow(
        uid: String,
        path: String,
        operationType: OperationType,
        source: () -> Flow<T>
    ): Flow<T> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            throw IllegalStateException("Sesi pengguna belum aktif.")
        }
        emitAll(
            source().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, operationType, path)
                }
                throw error
            }
        )
    }

    // --- USER PROFILE ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        safeSnapshotFlow(uid, "users/$uid", OperationType.GET) {
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
        }

    suspend fun createUserProfile(
        displayName: String,
        role: UserRole,
        photoUrl: String?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Nama tampilan tidak boleh kosong." }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to cleanName,
                "role" to role.value,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoUrl?.trim()?.takeIf { it.isNotEmpty() && it.length <= 500 }?.let {
                payload["photoUrl"] = it
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- CLASSROOMS ---

    fun observeClassrooms(uid: String, role: UserRole): Flow<List<Classroom>> =
        safeSnapshotFlow(uid, "classrooms", OperationType.LIST) {
            val query = when (role) {
                UserRole.TEACHER -> db.collection("classrooms").whereEqualTo("teacherId", uid)
                UserRole.STUDENT -> db.collection("classrooms").whereArrayContains("studentIds", uid)
            }
            query.snapshots().map { snapshot ->
                snapshot.toObjects(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt }
            }
        }

    fun observeClassroom(uid: String, classId: String): Flow<Classroom?> =
        safeSnapshotFlow(uid, "classrooms/$classId", OperationType.GET) {
            db.collection("classrooms").document(classId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
        }

    private fun generateClassCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(chars[random.nextInt(chars.length)]) }
        }
    }

    suspend fun createClassroom(
        teacherName: String,
        className: String,
        subject: String,
        description: String
    ): Result<String> {
        var path = "classrooms"
        return try {
            val uid = requireUserId()
            val cleanClassName = className.trim()
            val cleanSubject = subject.trim()
            val cleanDescription = description.trim().take(400)
            val cleanTeacherName = teacherName.trim().ifEmpty { "Guru" }.take(60)

            require(cleanClassName.length in 2..80) { "Nama kelas harus 2–80 karakter." }
            require(cleanSubject.length in 2..60) { "Mata pelajaran harus 2–60 karakter." }

            var code = generateClassCode()
            // Avoid rare collision on classCodes
            for (attempt in 0..3) {
                val existingCode = db.collection("classCodes").document(code).get().await()
                if (!existingCode.exists()) break
                code = generateClassCode()
            }

            val classDocRef = db.collection("classrooms").document()
            val classId = classDocRef.id
            path = classDocRef.path
            val codeDocRef = db.collection("classCodes").document(code)

            val batch = db.batch()
            batch.set(
                codeDocRef,
                mapOf(
                    "classId" to classId,
                    "teacherId" to uid,
                    "teacherName" to cleanTeacherName,
                    "className" to cleanClassName,
                    "subject" to cleanSubject,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val classPayload = mutableMapOf<String, Any>(
                "teacherId" to uid,
                "teacherName" to cleanTeacherName,
                "className" to cleanClassName,
                "subject" to cleanSubject,
                "classCode" to code,
                "studentIds" to emptyList<String>(),
                "itemIds" to emptyList<String>(),
                "announcementIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanDescription.isNotEmpty()) {
                classPayload["description"] = cleanDescription
            }
            batch.set(classDocRef, classPayload)
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinClassroomByCode(rawCode: String, studentName: String): Result<String> {
        val code = rawCode.trim().uppercase()
        var path = "classCodes/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[A-Z0-9]{6}$"))) {
                "Kode kelas harus terdiri dari 6 huruf atau angka."
            }
            val cleanStudentName = studentName.trim().ifEmpty { "Siswa" }.take(60)

            val codeSnap = db.collection("classCodes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Kode kelas \"$code\" tidak ditemukan."))
            }
            val codeIndex = codeSnap.toObject(ClassCodeIndex::class.java)
                ?: return Result.failure(IllegalStateException("Data kode kelas tidak valid."))

            val classId = codeIndex.classId
            if (codeIndex.teacherId == uid) {
                return Result.failure(IllegalArgumentException("Anda adalah guru pemilik kelas ini."))
            }

            path = "classrooms/$classId/members/$uid"
            val memberRef = db.collection("classrooms").document(classId)
                .collection("members").document(uid)
            val existingMember = memberRef.get().await()

            if (!existingMember.exists()) {
                path = "classrooms/$classId"
                db.collection("classrooms").document(classId).update(
                    mapOf(
                        "studentIds" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                path = memberRef.path
                memberRef.set(
                    mapOf(
                        "studentId" to uid,
                        "teacherId" to codeIndex.teacherId,
                        "studentName" to cleanStudentName,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Sync studentIds onto existing learningItems and announcements so real-time list queries include them
            path = "classrooms/$classId"
            val classSnap = db.collection("classrooms").document(classId).get().await()
            val classroom = classSnap.toObject(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (classroom != null) {
                syncStudentMembershipOnClassroomContent(uid, classroom)
            }

            Result.success(classId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStudentMembershipOnClassroomContent(uid: String, classroom: Classroom) {
        val classRef = db.collection("classrooms").document(classroom.id)
        val batchOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
        classroom.itemIds.forEach { itemId ->
            if (itemId.isNotBlank()) {
                batchOps.add(
                    classRef.collection("learningItems").document(itemId) to
                        mapOf("studentIds" to FieldValue.arrayUnion(uid))
                )
            }
        }
        classroom.announcementIds.forEach { annId ->
            if (annId.isNotBlank()) {
                batchOps.add(
                    classRef.collection("announcements").document(annId) to
                        mapOf("studentIds" to FieldValue.arrayUnion(uid))
                )
            }
        }
        if (batchOps.isEmpty()) return

        batchOps.chunked(400).forEach { chunk ->
            try {
                val batch = db.batch()
                chunk.forEach { (ref, updateMap) -> batch.update(ref, updateMap) }
                batch.commit().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "classrooms/${classroom.id}")
            }
        }
    }

    // --- MEMBERS, ITEMS, SUBMISSIONS, ANNOUNCEMENTS ---

    fun observeMembers(uid: String, classId: String, role: UserRole): Flow<List<ClassroomMember>> =
        safeSnapshotFlow(uid, "classrooms/$classId/members", OperationType.LIST) {
            val base = db.collection("classrooms").document(classId).collection("members")
            val query = when (role) {
                UserRole.TEACHER -> base.whereEqualTo("teacherId", uid)
                UserRole.STUDENT -> base.whereEqualTo("studentId", uid)
            }
            query.snapshots().map { snapshot ->
                snapshot.toObjects(ClassroomMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.studentName.lowercase() }
            }
        }

    fun observeLearningItems(uid: String, classId: String, role: UserRole): Flow<List<LearningItem>> =
        safeSnapshotFlow(uid, "classrooms/$classId/learningItems", OperationType.LIST) {
            val base = db.collection("classrooms").document(classId).collection("learningItems")
            val query = when (role) {
                UserRole.TEACHER -> base.whereEqualTo("teacherId", uid)
                UserRole.STUDENT -> base.whereArrayContains("studentIds", uid)
            }
            query.snapshots().map { snapshot ->
                snapshot.toObjects(LearningItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
        }

    fun observeSubmissions(uid: String, classId: String, role: UserRole): Flow<List<StudentSubmission>> =
        safeSnapshotFlow(uid, "classrooms/$classId/submissions", OperationType.LIST) {
            val base = db.collection("classrooms").document(classId).collection("submissions")
            val query = when (role) {
                UserRole.TEACHER -> base.whereEqualTo("teacherId", uid)
                UserRole.STUDENT -> base.whereEqualTo("studentId", uid)
            }
            query.snapshots().map { snapshot ->
                snapshot.toObjects(StudentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt }
            }
        }

    fun observeAnnouncements(uid: String, classId: String, role: UserRole): Flow<List<Announcement>> =
        safeSnapshotFlow(uid, "classrooms/$classId/announcements", OperationType.LIST) {
            val base = db.collection("classrooms").document(classId).collection("announcements")
            val query = when (role) {
                UserRole.TEACHER -> base.whereEqualTo("teacherId", uid)
                UserRole.STUDENT -> base.whereArrayContains("studentIds", uid)
            }
            query.snapshots().map { snapshot ->
                snapshot.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt }
            }
        }

    // --- TEACHER CONTENT CREATION ---

    suspend fun createReadingItem(
        classroom: Classroom,
        title: String,
        summary: String,
        contentBody: String,
        estimatedMinutes: Int,
        orderIndex: Int
    ): Result<Unit> {
        var path = "classrooms/${classroom.id}/learningItems"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSummary = summary.trim().take(300)
            val cleanBody = contentBody.trim()
            require(cleanTitle.length in 2..120) { "Judul materi harus 2–120 karakter." }
            require(cleanBody.length in 1..10000) { "Isi materi tidak boleh kosong (maks 10.000 karakter)." }
            val safeMinutes = estimatedMinutes.coerceIn(1, 300)

            val classRef = db.collection("classrooms").document(classroom.id)
            val itemRef = classRef.collection("learningItems").document()
            path = itemRef.path

            val batch = db.batch()
            batch.set(
                itemRef,
                mapOf(
                    "classId" to classroom.id,
                    "teacherId" to uid,
                    "studentIds" to classroom.studentIds,
                    "itemType" to LearningItemType.READING.value,
                    "title" to cleanTitle,
                    "summary" to cleanSummary,
                    "orderIndex" to orderIndex.coerceIn(0, 1000),
                    "contentBody" to cleanBody,
                    "estimatedMinutes" to safeMinutes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                classRef,
                mapOf(
                    "itemIds" to FieldValue.arrayUnion(itemRef.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createQuizItem(
        classroom: Classroom,
        title: String,
        summary: String,
        questions: List<QuizQuestion>,
        orderIndex: Int
    ): Result<Unit> {
        var path = "classrooms/${classroom.id}/learningItems"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSummary = summary.trim().take(300)
            require(cleanTitle.length in 2..120) { "Judul kuis harus 2–120 karakter." }
            require(questions.isNotEmpty() && questions.size <= 25) { "Kuis harus memiliki 1–25 soal." }

            val classRef = db.collection("classrooms").document(classroom.id)
            val itemRef = classRef.collection("learningItems").document()
            path = itemRef.path

            val batch = db.batch()
            batch.set(
                itemRef,
                mapOf(
                    "classId" to classroom.id,
                    "teacherId" to uid,
                    "studentIds" to classroom.studentIds,
                    "itemType" to LearningItemType.QUIZ.value,
                    "title" to cleanTitle,
                    "summary" to cleanSummary,
                    "orderIndex" to orderIndex.coerceIn(0, 1000),
                    "questions" to questions.map { it.toMap() },
                    "maxScore" to 100,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                classRef,
                mapOf(
                    "itemIds" to FieldValue.arrayUnion(itemRef.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createAssignmentItem(
        classroom: Classroom,
        title: String,
        summary: String,
        instructions: String,
        dueLabel: String,
        maxScore: Int,
        orderIndex: Int
    ): Result<Unit> {
        var path = "classrooms/${classroom.id}/learningItems"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSummary = summary.trim().take(300)
            val cleanInstructions = instructions.trim()
            val cleanDue = dueLabel.trim().take(60)
            require(cleanTitle.length in 2..120) { "Judul tugas harus 2–120 karakter." }
            require(cleanInstructions.length in 1..4000) { "Instruksi tugas tidak boleh kosong." }
            val safeMax = maxScore.coerceIn(1, 100)

            val classRef = db.collection("classrooms").document(classroom.id)
            val itemRef = classRef.collection("learningItems").document()
            path = itemRef.path

            val payload = mutableMapOf<String, Any>(
                "classId" to classroom.id,
                "teacherId" to uid,
                "studentIds" to classroom.studentIds,
                "itemType" to LearningItemType.ASSIGNMENT.value,
                "title" to cleanTitle,
                "summary" to cleanSummary,
                "orderIndex" to orderIndex.coerceIn(0, 1000),
                "instructions" to cleanInstructions,
                "maxScore" to safeMax,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanDue.isNotEmpty()) {
                payload["dueLabel"] = cleanDue
            }

            val batch = db.batch()
            batch.set(itemRef, payload)
            batch.update(
                classRef,
                mapOf(
                    "itemIds" to FieldValue.arrayUnion(itemRef.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createAnnouncement(
        classroom: Classroom,
        authorName: String,
        title: String,
        body: String
    ): Result<Unit> {
        var path = "classrooms/${classroom.id}/announcements"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            val cleanAuthor = authorName.trim().ifEmpty { "Guru" }.take(60)
            require(cleanTitle.length in 2..120) { "Judul pengumuman harus 2–120 karakter." }
            require(cleanBody.length in 1..3000) { "Isi pengumuman tidak boleh kosong." }

            val classRef = db.collection("classrooms").document(classroom.id)
            val annRef = classRef.collection("announcements").document()
            path = annRef.path

            val batch = db.batch()
            batch.set(
                annRef,
                mapOf(
                    "classId" to classroom.id,
                    "teacherId" to uid,
                    "authorName" to cleanAuthor,
                    "studentIds" to classroom.studentIds,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "qaReplies" to emptyList<Map<String, Any>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                classRef,
                mapOf(
                    "announcementIds" to FieldValue.arrayUnion(annRef.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- STUDENT ACTIONS & TEACHER GRADING ---

    suspend fun markReadingCompleted(
        item: LearningItem,
        studentName: String,
        alreadyExists: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val subId = "${item.id}_$uid"
        val docRef = db.collection("classrooms").document(item.classId)
            .collection("submissions").document(subId)
        val cleanName = studentName.trim().ifEmpty { "Siswa" }.take(60)

        return try {
            if (alreadyExists) {
                docRef.update(
                    mapOf(
                        "status" to SubmissionStatus.COMPLETED.value,
                        "score" to 100,
                        "studentName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "classId" to item.classId,
                        "itemId" to item.id,
                        "itemType" to LearningItemType.READING.value,
                        "studentId" to uid,
                        "studentName" to cleanName,
                        "teacherId" to item.teacherId,
                        "status" to SubmissionStatus.COMPLETED.value,
                        "score" to 100,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitQuizAttempt(
        item: LearningItem,
        studentName: String,
        selectedAnswers: List<Int>,
        alreadyExists: Boolean
    ): Result<Int> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val questions = item.questions.orEmpty()
        if (questions.isEmpty()) {
            return Result.failure(IllegalStateException("Soal kuis belum tersedia."))
        }
        val total = questions.size
        val correct = questions.indices.count { idx ->
            selectedAnswers.getOrNull(idx) == questions[idx].correctIndex
        }
        val score = ((correct.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val subId = "${item.id}_$uid"
        val docRef = db.collection("classrooms").document(item.classId)
            .collection("submissions").document(subId)
        val cleanName = studentName.trim().ifEmpty { "Siswa" }.take(60)

        return try {
            if (alreadyExists) {
                docRef.update(
                    mapOf(
                        "selectedAnswers" to selectedAnswers,
                        "score" to score,
                        "correctCount" to correct,
                        "totalQuestions" to total,
                        "studentName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "classId" to item.classId,
                        "itemId" to item.id,
                        "itemType" to LearningItemType.QUIZ.value,
                        "studentId" to uid,
                        "studentName" to cleanName,
                        "teacherId" to item.teacherId,
                        "status" to SubmissionStatus.GRADED.value,
                        "score" to score,
                        "correctCount" to correct,
                        "totalQuestions" to total,
                        "selectedAnswers" to selectedAnswers,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(score)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitAssignment(
        item: LearningItem,
        studentName: String,
        submissionText: String,
        submissionLink: String,
        alreadyExists: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanText = submissionText.trim()
        val cleanLink = submissionLink.trim().take(500)
        if (cleanText.isEmpty() && cleanLink.isEmpty()) {
            return Result.failure(IllegalArgumentException("Isi jawaban atau tautan tugas terlebih dahulu."))
        }
        require(cleanText.length <= 5000) { "Jawaban tugas maksimal 5.000 karakter." }

        val subId = "${item.id}_$uid"
        val docRef = db.collection("classrooms").document(item.classId)
            .collection("submissions").document(subId)
        val cleanName = studentName.trim().ifEmpty { "Siswa" }.take(60)

        return try {
            if (alreadyExists) {
                val updateMap = mutableMapOf<String, Any>(
                    "status" to SubmissionStatus.SUBMITTED.value,
                    "score" to 0,
                    "submissionText" to cleanText,
                    "studentName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanLink.isNotEmpty()) {
                    updateMap["submissionLink"] = cleanLink
                }
                docRef.update(updateMap).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "classId" to item.classId,
                    "itemId" to item.id,
                    "itemType" to LearningItemType.ASSIGNMENT.value,
                    "studentId" to uid,
                    "studentName" to cleanName,
                    "teacherId" to item.teacherId,
                    "status" to SubmissionStatus.SUBMITTED.value,
                    "score" to 0,
                    "submissionText" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanLink.isNotEmpty()) {
                    payload["submissionLink"] = cleanLink
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun gradeAssignment(
        submission: StudentSubmission,
        score: Int,
        feedback: String
    ): Result<Unit> {
        var path = "classrooms/${submission.classId}/submissions/${submission.id}"
        return try {
            requireUserId()
            val safeScore = score.coerceIn(0, 100)
            val cleanFeedback = feedback.trim().take(1000)
            val docRef = db.collection("classrooms").document(submission.classId)
                .collection("submissions").document(submission.id)
            path = docRef.path

            val updateMap = mutableMapOf<String, Any>(
                "status" to SubmissionStatus.GRADED.value,
                "score" to safeScore,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanFeedback.isNotEmpty()) {
                updateMap["teacherFeedback"] = cleanFeedback
            }
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addAnnouncementReply(
        announcement: Announcement,
        authorName: String,
        authorRole: UserRole,
        message: String
    ): Result<Unit> {
        val docRef = db.collection("classrooms").document(announcement.classId)
            .collection("announcements").document(announcement.id)
        return try {
            val uid = requireUserId()
            val cleanMessage = message.trim()
            require(cleanMessage.length in 1..1000) { "Pesan balasan harus 1–1000 karakter." }
            require(announcement.qaReplies.size < 30) { "Batas maksimal 30 balasan pada pengumuman ini telah tercapai." }

            val newReply = QaReply(
                replyId = UUID.randomUUID().toString().take(24),
                authorId = uid,
                authorName = authorName.trim().ifEmpty { authorRole.labelId }.take(60),
                authorRole = authorRole.value,
                message = cleanMessage,
                createdAtMillis = System.currentTimeMillis()
            )
            val updatedReplies = announcement.qaReplies.map { it.toMap() } + newReply.toMap()
            docRef.update(
                mapOf(
                    "qaReplies" to updatedReplies,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
