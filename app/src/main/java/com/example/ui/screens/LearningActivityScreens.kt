package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.LearningItem
import com.example.data.model.StudentSubmission
import com.example.data.model.SubmissionStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingDetailView(
    item: LearningItem,
    isTeacher: Boolean,
    existingSubmission: StudentSubmission?,
    isBusy: Boolean,
    onMarkCompleted: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val isCompleted = existingSubmission?.statusEnum == SubmissionStatus.COMPLETED

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = { Text("Materi Bacaan") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${item.estimatedMinutes ?: 10} menit baca",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (!isTeacher && isCompleted) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Selesai Dibaca",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (item.summary.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.contentBody ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(18.dp)
                    )
                }

                Spacer(Modifier.height(24.dp))

                if (!isTeacher) {
                    Button(
                        onClick = onMarkCompleted,
                        enabled = !isBusy && !isCompleted,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCompleted) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("mark_reading_done_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isCompleted) "Materi Sudah Ditandai Selesai"
                            else if (isBusy) "Menyimpan progres..."
                            else "Tandai Sudah Dibaca"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizDetailView(
    item: LearningItem,
    isTeacher: Boolean,
    existingSubmission: StudentSubmission?,
    allSubmissionsForItem: List<StudentSubmission>,
    isBusy: Boolean,
    onSubmitQuiz: (List<Int>) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val questions = item.questions.orEmpty()
    val hasSubmittedBefore = existingSubmission != null
    var isRetaking by remember { mutableStateOf(!hasSubmittedBefore) }

    val selectedAnswers = remember(item.id, isRetaking) {
        mutableStateListOf<Int>().apply {
            repeat(questions.size) { idx ->
                add(existingSubmission?.selectedAnswers?.getOrNull(idx) ?: -1)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = { Text("Kuis Pilihan Ganda") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (item.summary.isNotBlank()) {
                    Text(
                        text = item.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!isTeacher && existingSubmission != null && !isRetaking) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Hasil Penilaian Otomatis",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Skor Anda: ${existingSubmission.score}/100",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Benar ${existingSubmission.correctCount ?: 0} dari ${existingSubmission.totalQuestions ?: questions.size} soal",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { isRetaking = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Kerjakan Ulang Kuis")
                            }
                        }
                    }
                }

                questions.forEachIndexed { qIdx, question ->
                    val chosen = selectedAnswers.getOrElse(qIdx) { -1 }
                    val showReview = isTeacher || (!isRetaking && existingSubmission != null)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${qIdx + 1}. ${question.prompt}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            question.options.forEachIndexed { optIdx, optText ->
                                val isSelected = chosen == optIdx
                                val isCorrectOpt = question.correctIndex == optIdx
                                val borderColor = when {
                                    showReview && isCorrectOpt -> MaterialTheme.colorScheme.tertiary
                                    showReview && isSelected && !isCorrectOpt -> MaterialTheme.colorScheme.error
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                }

                                Surface(
                                    onClick = {
                                        if (!isTeacher && isRetaking) {
                                            selectedAnswers[qIdx] = optIdx
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(if (isSelected || (showReview && isCorrectOpt)) 1.5.dp else 1.dp, borderColor),
                                    color = when {
                                        showReview && isCorrectOpt -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = {
                                                if (!isTeacher && isRetaking) {
                                                    selectedAnswers[qIdx] = optIdx
                                                }
                                            },
                                            enabled = !isTeacher && isRetaking
                                        )
                                        Text(
                                            text = optText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (showReview && question.explanation.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Pembahasan: ${question.explanation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isTeacher && isRetaking && questions.isNotEmpty()) {
                    val allAnswered = selectedAnswers.none { it < 0 }
                    Button(
                        onClick = {
                            onSubmitQuiz(selectedAnswers.toList())
                            isRetaking = false
                        },
                        enabled = !isBusy && allAnswered,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_quiz_button")
                    ) {
                        Text(
                            if (isBusy) "Menghitung Skor..."
                            else if (!allAnswered) "Jawab Semua Soal Terlebih Dahulu"
                            else "Kirim & Nilai Otomatis"
                        )
                    }
                }

                if (isTeacher) {
                    HorizontalDivider()
                    Text(
                        text = "Nilai Siswa (${allSubmissionsForItem.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (allSubmissionsForItem.isEmpty()) {
                        Text(
                            text = "Belum ada siswa yang mengerjakan kuis ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        allSubmissionsForItem.forEach { sub ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(sub.studentName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Benar ${sub.correctCount ?: 0}/${sub.totalQuestions ?: questions.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${sub.score}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentDetailView(
    item: LearningItem,
    isTeacher: Boolean,
    existingSubmission: StudentSubmission?,
    allSubmissionsForItem: List<StudentSubmission>,
    isBusy: Boolean,
    onSubmitAssignment: (text: String, link: String) -> Unit,
    onGradeSubmission: (submission: StudentSubmission, score: Int, feedback: String, onDone: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var answerText by remember(existingSubmission?.id) {
        mutableStateOf(existingSubmission?.submissionText.orEmpty())
    }
    var answerLink by remember(existingSubmission?.id) {
        mutableStateOf(existingSubmission?.submissionLink.orEmpty())
    }
    var gradingTarget by remember { mutableStateOf<StudentSubmission?>(null) }

    val isGraded = existingSubmission?.statusEnum == SubmissionStatus.GRADED

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = { Text("Detail Tugas") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!item.dueLabel.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Tenggat: ${item.dueLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Skor Maks: ${item.maxScore ?: 100}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Instruksi Pengerjaan", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.instructions ?: item.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!isTeacher) {
                    if (isGraded && existingSubmission != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Tugas Sudah Dinilai Guru",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Nilai: ${existingSubmission.score}/${item.maxScore ?: 100}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                if (!existingSubmission.teacherFeedback.isNullOrBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Catatan Guru: ${existingSubmission.teacherFeedback}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = answerText,
                        onValueChange = { if (!isGraded && it.length <= 5000) answerText = it },
                        label = { Text("Jawaban Tugas") },
                        enabled = !isGraded,
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assignment_answer_input")
                    )

                    OutlinedTextField(
                        value = answerLink,
                        onValueChange = { if (!isGraded && it.length <= 500) answerLink = it },
                        label = { Text("Tautan Dokumen / Karya (Opsional)") },
                        enabled = !isGraded,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!isGraded) {
                        Button(
                            onClick = { onSubmitAssignment(answerText, answerLink) },
                            enabled = !isBusy && (answerText.trim().isNotEmpty() || answerLink.trim().isNotEmpty()),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_assignment_button")
                        ) {
                            Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when {
                                    isBusy -> "Mengirim Tugas..."
                                    existingSubmission != null -> "Perbarui Jawaban Tugas"
                                    else -> "Kumpulkan Tugas"
                                }
                            )
                        }
                    }
                } else {
                    HorizontalDivider()
                    Text(
                        text = "Kiriman Siswa (${allSubmissionsForItem.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (allSubmissionsForItem.isEmpty()) {
                        Text(
                            text = "Belum ada siswa yang mengumpulkan tugas ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        allSubmissionsForItem.forEach { sub ->
                            val graded = sub.statusEnum == SubmissionStatus.GRADED
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(sub.studentName, style = MaterialTheme.typography.titleSmall)
                                        Surface(
                                            color = if (graded) MaterialTheme.colorScheme.tertiaryContainer
                                            else MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (graded) "Nilai: ${sub.score}" else "Menunggu Nilai",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (graded) MaterialTheme.colorScheme.onTertiaryContainer
                                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (!sub.submissionText.isNullOrBlank()) {
                                        Text(
                                            text = sub.submissionText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (!sub.submissionLink.isNullOrBlank()) {
                                        Text(
                                            text = "Tautan: ${sub.submissionLink}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (!sub.teacherFeedback.isNullOrBlank()) {
                                        Text(
                                            text = "Catatan Anda: ${sub.teacherFeedback}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        TextButton(
                                            onClick = { gradingTarget = sub },
                                            modifier = Modifier.testTag("grade_submission_button_${sub.studentId}")
                                        ) {
                                            Icon(Icons.Rounded.EditNote, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (graded) "Ubah Nilai" else "Beri Nilai")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    gradingTarget?.let { target ->
        GradeSubmissionDialog(
            submission = target,
            maxScore = item.maxScore ?: 100,
            isBusy = isBusy,
            onDismiss = { gradingTarget = null },
            onSave = { score, feedback ->
                onGradeSubmission(target, score, feedback) {
                    gradingTarget = null
                }
            }
        )
    }
}

@Composable
private fun GradeSubmissionDialog(
    submission: StudentSubmission,
    maxScore: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (score: Int, feedback: String) -> Unit
) {
    var scoreText by remember(submission.id) {
        mutableStateOf(if (submission.statusEnum == SubmissionStatus.GRADED) submission.score.toString() else "")
    }
    var feedback by remember(submission.id) {
        mutableStateOf(submission.teacherFeedback.orEmpty())
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Nilai Tugas ${submission.studentName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = scoreText,
                    onValueChange = { scoreText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Nilai (0–$maxScore)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grade_score_input")
                )
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { if (it.length <= 1000) feedback = it },
                    label = { Text("Umpan Balik untuk Siswa") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grade_feedback_input")
                )
            }
        },
        confirmButton = {
            val parsed = scoreText.toIntOrNull()
            Button(
                onClick = { onSave((parsed ?: 0).coerceIn(0, maxScore), feedback) },
                enabled = !isBusy && parsed != null && parsed in 0..maxScore,
                modifier = Modifier.testTag("save_grade_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Simpan Nilai")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}
