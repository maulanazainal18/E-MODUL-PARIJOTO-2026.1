package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ModulKelasRepository
import com.example.data.model.Announcement
import com.example.data.model.Classroom
import com.example.data.model.ClassroomMember
import com.example.data.model.LearningItem
import com.example.data.model.QuizQuestion
import com.example.data.model.StudentSubmission
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "ModulKelasVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

private fun <T> Flow<T>.toUiStateFlow(
    scope: kotlinx.coroutines.CoroutineScope,
    fallbackError: String
): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(VM_TAG, fallbackError, root)
            emit(UiState.Error(root.localizedMessage ?: fallbackError))
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

class ProfileViewModel(
    private val repository: ModulKelasRepository,
    currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow(viewModelScope, "Gagal memuat profil pengguna.")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun saveRoleProfile(displayName: String, role: UserRole, photoUrl: String?) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            val result = repository.createUserProfile(displayName, role, photoUrl)
            result.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal menyimpan peran akun."
            }
            _isSaving.value = false
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

class HomeViewModel(
    private val repository: ModulKelasRepository,
    currentUserId: String,
    userRole: UserRole
) : ViewModel() {

    val classroomsState: StateFlow<UiState<List<Classroom>>> =
        repository.observeClassrooms(currentUserId, userRole)
            .toUiStateFlow(viewModelScope, "Gagal memuat daftar kelas.")

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBannerError = MutableStateFlow(false)
    val isBannerError: StateFlow<Boolean> = _isBannerError.asStateFlow()

    fun createClassroom(
        teacherName: String,
        className: String,
        subject: String,
        description: String,
        onCreated: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createClassroom(teacherName, className, subject, description)
            result.onSuccess { code ->
                _isBannerError.value = false
                _bannerMessage.value = "Kelas berhasil dibuat! Kode kelas: $code"
                onCreated(code)
            }.onFailure { err ->
                _isBannerError.value = true
                _bannerMessage.value = err.localizedMessage ?: "Gagal membuat kelas."
            }
            _isSubmitting.value = false
        }
    }

    fun joinClassroom(
        rawCode: String,
        studentName: String,
        onJoined: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.joinClassroomByCode(rawCode, studentName)
            result.onSuccess { classId ->
                _isBannerError.value = false
                _bannerMessage.value = "Berhasil terhubung ke kelas!"
                onJoined(classId)
            }.onFailure { err ->
                _isBannerError.value = true
                _bannerMessage.value = err.localizedMessage ?: "Gagal bergabung dengan kelas."
            }
            _isSubmitting.value = false
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }
}

data class ClassroomBundle(
    val classroom: Classroom,
    val members: List<ClassroomMember>,
    val items: List<LearningItem>,
    val submissions: List<StudentSubmission>,
    val announcements: List<Announcement>
)

class ClassroomDetailViewModel(
    private val repository: ModulKelasRepository,
    private val classId: String,
    private val currentUserId: String,
    private val userRole: UserRole
) : ViewModel() {

    private var lastSyncedSignature: String = ""

    val detailState: StateFlow<UiState<ClassroomBundle?>> = combine(
        repository.observeClassroom(currentUserId, classId),
        repository.observeMembers(currentUserId, classId, userRole),
        repository.observeLearningItems(currentUserId, classId, userRole),
        repository.observeSubmissions(currentUserId, classId, userRole),
        repository.observeAnnouncements(currentUserId, classId, userRole)
    ) { classroom, members, items, submissions, announcements ->
        if (classroom == null) return@combine null
        if (userRole == UserRole.STUDENT) {
            val missingItems = classroom.itemIds.any { id -> items.none { it.id == id } }
            val missingAnns = classroom.announcementIds.any { id -> announcements.none { it.id == id } }
            val sig = "${classroom.itemIds.size}_${classroom.announcementIds.size}"
            if ((missingItems || missingAnns) && sig != lastSyncedSignature) {
                lastSyncedSignature = sig
                viewModelScope.launch {
                    repository.syncStudentMembershipOnClassroomContent(currentUserId, classroom)
                }
            }
        }
        ClassroomBundle(
            classroom = classroom,
            members = members,
            items = items,
            submissions = submissions,
            announcements = announcements
        )
    }.toUiStateFlow(viewModelScope, "Gagal memuat data kelas secara real-time.")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun createReading(
        classroom: Classroom,
        title: String,
        summary: String,
        contentBody: String,
        estimatedMinutes: Int,
        orderIndex: Int,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createReadingItem(classroom, title, summary, contentBody, estimatedMinutes, orderIndex)
                .onSuccess {
                    _feedbackMessage.value = "Materi bacaan berhasil diterbitkan."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal menerbitkan materi." }
            _isBusy.value = false
        }
    }

    fun createQuiz(
        classroom: Classroom,
        title: String,
        summary: String,
        questions: List<QuizQuestion>,
        orderIndex: Int,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createQuizItem(classroom, title, summary, questions, orderIndex)
                .onSuccess {
                    _feedbackMessage.value = "Kuis berhasil diterbitkan."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal membuat kuis." }
            _isBusy.value = false
        }
    }

    fun createAssignment(
        classroom: Classroom,
        title: String,
        summary: String,
        instructions: String,
        dueLabel: String,
        maxScore: Int,
        orderIndex: Int,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createAssignmentItem(classroom, title, summary, instructions, dueLabel, maxScore, orderIndex)
                .onSuccess {
                    _feedbackMessage.value = "Tugas berhasil diterbitkan."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal menerbitkan tugas." }
            _isBusy.value = false
        }
    }

    fun createAnnouncement(
        classroom: Classroom,
        authorName: String,
        title: String,
        body: String,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createAnnouncement(classroom, authorName, title, body)
                .onSuccess {
                    _feedbackMessage.value = "Pengumuman berhasil dikirim ke kelas."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal mengirim pengumuman." }
            _isBusy.value = false
        }
    }

    fun markReadingCompleted(
        item: LearningItem,
        studentName: String,
        alreadyExists: Boolean
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.markReadingCompleted(item, studentName, alreadyExists)
                .onSuccess { _feedbackMessage.value = "Progres materi ditandai selesai!" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal menyimpan progres." }
            _isBusy.value = false
        }
    }

    fun submitQuiz(
        item: LearningItem,
        studentName: String,
        selectedAnswers: List<Int>,
        alreadyExists: Boolean,
        onScored: (Int) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitQuizAttempt(item, studentName, selectedAnswers, alreadyExists)
                .onSuccess { score ->
                    _feedbackMessage.value = "Kuis dinilai otomatis! Skor Anda: $score"
                    onScored(score)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal mengirim jawaban kuis." }
            _isBusy.value = false
        }
    }

    fun submitAssignment(
        item: LearningItem,
        studentName: String,
        submissionText: String,
        submissionLink: String,
        alreadyExists: Boolean,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitAssignment(item, studentName, submissionText, submissionLink, alreadyExists)
                .onSuccess {
                    _feedbackMessage.value = "Tugas berhasil dikumpulkan."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal mengumpulkan tugas." }
            _isBusy.value = false
        }
    }

    fun gradeAssignment(
        submission: StudentSubmission,
        score: Int,
        feedback: String,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.gradeAssignment(submission, score, feedback)
                .onSuccess {
                    _feedbackMessage.value = "Nilai tugas berhasil disimpan."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal menyimpan nilai." }
            _isBusy.value = false
        }
    }

    fun postReply(
        announcement: Announcement,
        authorName: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.addAnnouncementReply(announcement, authorName, userRole, message)
                .onSuccess { onSuccess() }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Gagal mengirim balasan." }
            _isBusy.value = false
        }
    }
}
