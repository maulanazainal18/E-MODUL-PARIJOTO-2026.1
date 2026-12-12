package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val value: String, val labelId: String) {
    TEACHER("teacher", "Guru"),
    STUDENT("student", "Siswa");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class LearningItemType(val value: String, val labelId: String) {
    READING("reading", "Materi Bacaan"),
    QUIZ("quiz", "Kuis"),
    ASSIGNMENT("assignment", "Tugas");

    companion object {
        fun fromRaw(raw: String?): LearningItemType =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: READING
    }
}

enum class SubmissionStatus(val value: String) {
    COMPLETED("completed"),
    SUBMITTED("submitted"),
    GRADED("graded");

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: SUBMITTED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = UserRole.STUDENT.value,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class ClassCodeIndex(
    @DocumentId val code: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val className: String = "",
    val subject: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Classroom(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val className: String = "",
    val subject: String = "",
    val description: String = "",
    val classCode: String = "",
    val studentIds: List<String> = emptyList(),
    val itemIds: List<String> = emptyList(),
    val announcementIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClassroomMember(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val studentName: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val prompt: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0,
    val explanation: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "prompt" to prompt,
        "options" to options,
        "correctIndex" to correctIndex,
        "explanation" to explanation
    )
}

@Keep
@IgnoreExtraProperties
data class LearningItem(
    @DocumentId val id: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val studentIds: List<String> = emptyList(),
    val itemType: String = LearningItemType.READING.value,
    val title: String = "",
    val summary: String = "",
    val orderIndex: Int = 0,
    val contentBody: String? = null,
    val estimatedMinutes: Int? = null,
    val questions: List<QuizQuestion>? = null,
    val instructions: String? = null,
    val dueLabel: String? = null,
    val maxScore: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: LearningItemType get() = LearningItemType.fromRaw(itemType)
}

@Keep
@IgnoreExtraProperties
data class StudentSubmission(
    @DocumentId val id: String = "",
    val classId: String = "",
    val itemId: String = "",
    val itemType: String = LearningItemType.ASSIGNMENT.value,
    val studentId: String = "",
    val studentName: String = "",
    val teacherId: String = "",
    val status: String = SubmissionStatus.SUBMITTED.value,
    val score: Int = 0,
    val correctCount: Int? = null,
    val totalQuestions: Int? = null,
    val selectedAnswers: List<Int>? = null,
    val submissionText: String? = null,
    val submissionLink: String? = null,
    val teacherFeedback: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: SubmissionStatus get() = SubmissionStatus.fromRaw(status)
    val itemTypeEnum: LearningItemType get() = LearningItemType.fromRaw(itemType)
}

@Keep
@IgnoreExtraProperties
data class QaReply(
    val replyId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = UserRole.STUDENT.value,
    val message: String = "",
    val createdAtMillis: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "replyId" to replyId,
        "authorId" to authorId,
        "authorName" to authorName,
        "authorRole" to authorRole,
        "message" to message,
        "createdAtMillis" to createdAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val authorName: String = "",
    val studentIds: List<String> = emptyList(),
    val title: String = "",
    val body: String = "",
    val qaReplies: List<QaReply> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
