package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Announcement
import com.example.data.model.ClassroomMember
import com.example.data.model.LearningItem
import com.example.data.model.LearningItemType
import com.example.data.model.StudentSubmission
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.state.ClassroomBundle
import com.example.ui.state.ClassroomDetailViewModel
import com.example.ui.state.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ClassroomTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassroomDetailScreen(
    profile: UserProfile,
    viewModel: ClassroomDetailViewModel,
    onBack: () -> Unit
) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isTeacher = profile.userRole == UserRole.TEACHER

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var activeItemId by rememberSaveable { mutableStateOf<String?>(null) }

    var showCreateReading by remember { mutableStateOf(false) }
    var showCreateQuiz by remember { mutableStateOf(false) }
    var showCreateAssignment by remember { mutableStateOf(false) }
    var showCreateAnnouncement by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val tabs = remember(isTeacher) {
        listOf(
            ClassroomTab("Materi & Kuis", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
            ClassroomTab("Tugas", Icons.Rounded.Assignment, Icons.Outlined.Assignment),
            ClassroomTab(
                if (isTeacher) "Dasbor Nilai" else "Progresku",
                Icons.Rounded.Analytics,
                Icons.Outlined.Analytics
            ),
            ClassroomTab("Pengumuman", Icons.Rounded.Campaign, Icons.Outlined.Campaign)
        )
    }

    when (val state = detailState) {
        is UiState.Loading -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                            }
                        },
                        title = { Text("Memuat Kelas...") }
                    )
                }
            ) { innerPadding ->
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        is UiState.Error -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                            }
                        },
                        title = { Text("Kelas") }
                    )
                }
            ) { innerPadding ->
                Box(Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        is UiState.Success -> {
            val bundle = state.data
            if (bundle == null) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            navigationIcon = {
                                IconButton(onClick = onBack) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                                }
                            },
                            title = { Text("Kelas Tidak Ditemukan") }
                        )
                    }
                ) { innerPadding ->
                    Box(Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("Kelas ini tidak tersedia atau Anda belum tergabung.")
                    }
                }
                return
            }

            val selectedItem = activeItemId?.let { id -> bundle.items.firstOrNull { it.id == id } }
            if (selectedItem != null) {
                val mySubmission = bundle.submissions.firstOrNull {
                    it.itemId == selectedItem.id && it.studentId == profile.userId
                }
                val itemSubmissions = bundle.submissions.filter { it.itemId == selectedItem.id }

                when (selectedItem.typeEnum) {
                    LearningItemType.READING -> ReadingDetailView(
                        item = selectedItem,
                        isTeacher = isTeacher,
                        existingSubmission = mySubmission,
                        isBusy = isBusy,
                        onMarkCompleted = {
                            viewModel.markReadingCompleted(
                                item = selectedItem,
                                studentName = profile.displayName,
                                alreadyExists = mySubmission != null
                            )
                        },
                        onBack = { activeItemId = null }
                    )
                    LearningItemType.QUIZ -> QuizDetailView(
                        item = selectedItem,
                        isTeacher = isTeacher,
                        existingSubmission = mySubmission,
                        allSubmissionsForItem = itemSubmissions,
                        isBusy = isBusy,
                        onSubmitQuiz = { answers ->
                            viewModel.submitQuiz(
                                item = selectedItem,
                                studentName = profile.displayName,
                                selectedAnswers = answers,
                                alreadyExists = mySubmission != null,
                                onScored = {}
                            )
                        },
                        onBack = { activeItemId = null }
                    )
                    LearningItemType.ASSIGNMENT -> AssignmentDetailView(
                        item = selectedItem,
                        isTeacher = isTeacher,
                        existingSubmission = mySubmission,
                        allSubmissionsForItem = itemSubmissions,
                        isBusy = isBusy,
                        onSubmitAssignment = { text, link ->
                            viewModel.submitAssignment(
                                item = selectedItem,
                                studentName = profile.displayName,
                                submissionText = text,
                                submissionLink = link,
                                alreadyExists = mySubmission != null,
                                onSuccess = {}
                            )
                        },
                        onGradeSubmission = { sub, score, feedback, onDone ->
                            viewModel.gradeAssignment(sub, score, feedback, onDone)
                        },
                        onBack = { activeItemId = null }
                    )
                }
                return
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("classroom_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali ke daftar kelas")
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        text = bundle.classroom.className,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${bundle.classroom.subject} • ${bundle.classroom.teacherName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                if (isTeacher) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Kode Kelas", bundle.classroom.classCode))
                                            Toast.makeText(context, "Kode ${bundle.classroom.classCode} disalin", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.padding(end = 12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = bundle.classroom.classCode,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Salin kode kelas",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                tabs.forEachIndexed { idx, tab ->
                                    val selected = selectedTab == idx
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectedTab = idx },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("classroom_tab_$idx")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                tabs.forEachIndexed { idx, tab ->
                                    val selected = selectedTab == idx
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTab = idx },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("classroom_rail_tab_$idx")
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when (selectedTab) {
                                0 -> ModulesAndQuizzesTab(
                                    bundle = bundle,
                                    isTeacher = isTeacher,
                                    currentUserId = profile.userId,
                                    onOpenItem = { activeItemId = it.id },
                                    onAddReading = { showCreateReading = true },
                                    onAddQuiz = { showCreateQuiz = true }
                                )
                                1 -> AssignmentsTab(
                                    bundle = bundle,
                                    isTeacher = isTeacher,
                                    currentUserId = profile.userId,
                                    onOpenItem = { activeItemId = it.id },
                                    onAddAssignment = { showCreateAssignment = true }
                                )
                                2 -> if (isTeacher) {
                                    TeacherDashboardTab(
                                        bundle = bundle,
                                        onOpenItem = { activeItemId = it.id }
                                    )
                                } else {
                                    StudentProgressTab(
                                        bundle = bundle,
                                        currentUserId = profile.userId,
                                        onOpenItem = { activeItemId = it.id }
                                    )
                                }
                                3 -> AnnouncementsTab(
                                    bundle = bundle,
                                    isTeacher = isTeacher,
                                    isBusy = isBusy,
                                    onAddAnnouncement = { showCreateAnnouncement = true },
                                    onSendReply = { ann, message, onSent ->
                                        viewModel.postReply(ann, profile.displayName, message, onSent)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (showCreateReading) {
                CreateReadingDialog(
                    isBusy = isBusy,
                    onDismiss = { showCreateReading = false },
                    onCreate = { title, summary, body, minutes ->
                        viewModel.createReading(
                            classroom = bundle.classroom,
                            title = title,
                            summary = summary,
                            contentBody = body,
                            estimatedMinutes = minutes,
                            orderIndex = bundle.items.size,
                            onSuccess = { showCreateReading = false }
                        )
                    }
                )
            }

            if (showCreateQuiz) {
                CreateQuizDialog(
                    isBusy = isBusy,
                    onDismiss = { showCreateQuiz = false },
                    onCreate = { title, summary, questions ->
                        viewModel.createQuiz(
                            classroom = bundle.classroom,
                            title = title,
                            summary = summary,
                            questions = questions,
                            orderIndex = bundle.items.size,
                            onSuccess = { showCreateQuiz = false }
                        )
                    }
                )
            }

            if (showCreateAssignment) {
                CreateAssignmentDialog(
                    isBusy = isBusy,
                    onDismiss = { showCreateAssignment = false },
                    onCreate = { title, summary, instructions, dueLabel, maxScore ->
                        viewModel.createAssignment(
                            classroom = bundle.classroom,
                            title = title,
                            summary = summary,
                            instructions = instructions,
                            dueLabel = dueLabel,
                            maxScore = maxScore,
                            orderIndex = bundle.items.size,
                            onSuccess = { showCreateAssignment = false }
                        )
                    }
                )
            }

            if (showCreateAnnouncement) {
                CreateAnnouncementDialog(
                    isBusy = isBusy,
                    onDismiss = { showCreateAnnouncement = false },
                    onCreate = { title, body ->
                        viewModel.createAnnouncement(
                            classroom = bundle.classroom,
                            authorName = profile.displayName,
                            title = title,
                            body = body,
                            onSuccess = { showCreateAnnouncement = false }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ModulesAndQuizzesTab(
    bundle: ClassroomBundle,
    isTeacher: Boolean,
    currentUserId: String,
    onOpenItem: (LearningItem) -> Unit,
    onAddReading: () -> Unit,
    onAddQuiz: () -> Unit
) {
    val moduleItems = remember(bundle.items) {
        bundle.items.filter {
            it.typeEnum == LearningItemType.READING || it.typeEnum == LearningItemType.QUIZ
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isTeacher) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onAddReading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("add_reading_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Materi Bacaan")
                    }
                    FilledTonalButton(
                        onClick = onAddQuiz,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("add_quiz_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kuis Soal")
                    }
                }
            }
        } else if (moduleItems.isNotEmpty()) {
            item {
                val completedCount = moduleItems.count { item ->
                    bundle.submissions.any { it.itemId == item.id && it.studentId == currentUserId }
                }
                val progress = completedCount.toFloat() / moduleItems.size.toFloat()
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Progres Belajar", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "$completedCount/${moduleItems.size} Selesai",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        if (moduleItems.isEmpty()) {
            item {
                EmptySectionMessage(
                    title = "Belum Ada Materi atau Kuis",
                    subtitle = if (isTeacher) "Tambahkan modul bacaan atau kuis pilihan ganda pertama untuk kelas ini."
                    else "Guru belum menerbitkan materi bacaan atau kuis di kelas ini."
                )
            }
        } else {
            items(moduleItems, key = { it.id }) { item ->
                val mySub = bundle.submissions.firstOrNull {
                    it.itemId == item.id && it.studentId == currentUserId
                }
                val isQuiz = item.typeEnum == LearningItemType.QUIZ

                Card(
                    onClick = { onOpenItem(item) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("learning_item_card_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isQuiz) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isQuiz) Icons.Rounded.Quiz else Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = if (isQuiz) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isQuiz) {
                                    "${item.questions?.size ?: 0} Soal Pilihan Ganda"
                                } else {
                                    item.summary.ifBlank { "${item.estimatedMinutes ?: 10} menit baca" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        if (!isTeacher) {
                            when {
                                isQuiz && mySub != null -> Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Skor: ${mySub.score}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                !isQuiz && mySub?.statusEnum == SubmissionStatus.COMPLETED -> Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Sudah dibaca",
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        } else {
                            val doneCount = bundle.submissions.count { it.itemId == item.id }
                            Text(
                                text = "$doneCount selesai",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignmentsTab(
    bundle: ClassroomBundle,
    isTeacher: Boolean,
    currentUserId: String,
    onOpenItem: (LearningItem) -> Unit,
    onAddAssignment: () -> Unit
) {
    val assignments = remember(bundle.items) {
        bundle.items.filter { it.typeEnum == LearningItemType.ASSIGNMENT }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isTeacher) {
            item {
                Button(
                    onClick = onAddAssignment,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_assignment_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Buat Tugas Baru")
                }
            }
        }

        if (assignments.isEmpty()) {
            item {
                EmptySectionMessage(
                    title = "Belum Ada Tugas",
                    subtitle = if (isTeacher) "Buat tugas agar siswa dapat mengumpulkan jawaban dan Anda dapat memberi nilai."
                    else "Belum ada tugas yang diberikan oleh guru pada kelas ini."
                )
            }
        } else {
            items(assignments, key = { it.id }) { item ->
                val mySub = bundle.submissions.firstOrNull {
                    it.itemId == item.id && it.studentId == currentUserId
                }
                val subCount = bundle.submissions.count { it.itemId == item.id }
                val pendingGradeCount = bundle.submissions.count {
                    it.itemId == item.id && it.statusEnum == SubmissionStatus.SUBMITTED
                }

                Card(
                    onClick = { onOpenItem(item) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assignment_card_${item.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )

                            if (!isTeacher) {
                                val (badgeText, badgeBg, badgeFg) = when {
                                    mySub == null -> Triple(
                                        "Belum Dikirim",
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    mySub.statusEnum == SubmissionStatus.GRADED -> Triple(
                                        "Nilai: ${mySub.score}",
                                        MaterialTheme.colorScheme.tertiaryContainer,
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    else -> Triple(
                                        "Terkumpul",
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    color = if (pendingGradeCount > 0) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (pendingGradeCount > 0) "$pendingGradeCount perlu dinilai"
                                        else "$subCount dikumpulkan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pendingGradeCount > 0) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = item.summary.ifBlank { item.instructions ?: "" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!item.dueLabel.isNullOrBlank()) {
                            Text(
                                text = "Tenggat: ${item.dueLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherDashboardTab(
    bundle: ClassroomBundle,
    onOpenItem: (LearningItem) -> Unit
) {
    val gradedScores = remember(bundle.submissions) {
        bundle.submissions.filter {
            it.statusEnum == SubmissionStatus.GRADED &&
                (it.itemTypeEnum == LearningItemType.QUIZ || it.itemTypeEnum == LearningItemType.ASSIGNMENT)
        }
    }
    val avgClassScore = remember(gradedScores) {
        if (gradedScores.isEmpty()) null else gradedScores.map { it.score }.average().toInt()
    }
    val pendingAssignments = remember(bundle.submissions) {
        bundle.submissions.filter {
            it.itemTypeEnum == LearningItemType.ASSIGNMENT && it.statusEnum == SubmissionStatus.SUBMITTED
        }
    }
    val totalLearningItems = bundle.items.size.coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatSummaryCard(
                    label = "Siswa Terhubung",
                    value = "${bundle.members.size}",
                    modifier = Modifier.weight(1f)
                )
                StatSummaryCard(
                    label = "Rata-rata Nilai",
                    value = avgClassScore?.toString() ?: "—",
                    modifier = Modifier.weight(1f)
                )
                StatSummaryCard(
                    label = "Perlu Dinilai",
                    value = "${pendingAssignments.size}",
                    highlight = pendingAssignments.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (pendingAssignments.isNotEmpty()) {
            item {
                Text(
                    text = "Tugas Menunggu Penilaian",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(pendingAssignments, key = { "pending_${it.id}" }) { sub ->
                val item = bundle.items.firstOrNull { it.id == sub.itemId }
                if (item != null) {
                    Surface(
                        onClick = { onOpenItem(item) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.studentName, style = MaterialTheme.typography.titleSmall)
                                Text(item.title, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = "Nilai Sekarang",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Pantau Nilai & Progres Siswa (Real-Time)",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (bundle.members.isEmpty()) {
            item {
                EmptySectionMessage(
                    title = "Belum Ada Siswa Bergabung",
                    subtitle = "Bagikan kode kelas ${bundle.classroom.classCode} kepada siswa Anda."
                )
            }
        } else {
            items(bundle.members, key = { it.studentId }) { member ->
                StudentOverviewRow(
                    member = member,
                    submissions = bundle.submissions.filter { it.studentId == member.studentId },
                    totalItems = totalLearningItems
                )
            }
        }
    }
}

@Composable
private fun StudentOverviewRow(
    member: ClassroomMember,
    submissions: List<StudentSubmission>,
    totalItems: Int
) {
    val completedCount = submissions.count {
        it.statusEnum == SubmissionStatus.COMPLETED || it.statusEnum == SubmissionStatus.GRADED
    }
    val gradedScores = submissions.filter {
        it.statusEnum == SubmissionStatus.GRADED &&
            (it.itemTypeEnum == LearningItemType.QUIZ || it.itemTypeEnum == LearningItemType.ASSIGNMENT)
    }
    val avg = if (gradedScores.isEmpty()) null else gradedScores.map { it.score }.average().toInt()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(member.studentName, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Progres: $completedCount/$totalItems item selesai",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = if (avg != null) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = avg?.toString() ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Rata-rata",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentProgressTab(
    bundle: ClassroomBundle,
    currentUserId: String,
    onOpenItem: (LearningItem) -> Unit
) {
    val mySubs = remember(bundle.submissions, currentUserId) {
        bundle.submissions.filter { it.studentId == currentUserId }
    }
    val graded = remember(mySubs) {
        mySubs.filter {
            it.statusEnum == SubmissionStatus.GRADED &&
                (it.itemTypeEnum == LearningItemType.QUIZ || it.itemTypeEnum == LearningItemType.ASSIGNMENT)
        }
    }
    val avg = remember(graded) {
        if (graded.isEmpty()) null else graded.map { it.score }.average().toInt()
    }
    val readingDone = mySubs.count { it.itemTypeEnum == LearningItemType.READING && it.statusEnum == SubmissionStatus.COMPLETED }
    val totalReadings = bundle.items.count { it.typeEnum == LearningItemType.READING }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatSummaryCard(
                    label = "Bacaan Selesai",
                    value = "$readingDone/$totalReadings",
                    modifier = Modifier.weight(1f)
                )
                StatSummaryCard(
                    label = "Rata-rata Nilai",
                    value = avg?.toString() ?: "—",
                    highlight = avg != null,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text("Riwayat Nilai Kuis & Tugas", style = MaterialTheme.typography.titleMedium)
        }

        val scoredOrSubmitted = mySubs.filter {
            it.itemTypeEnum == LearningItemType.QUIZ || it.itemTypeEnum == LearningItemType.ASSIGNMENT
        }
        if (scoredOrSubmitted.isEmpty()) {
            item {
                EmptySectionMessage(
                    title = "Belum Ada Nilai",
                    subtitle = "Kerjakan kuis atau kumpulkan tugas untuk melihat rekap nilai Anda di sini."
                )
            }
        } else {
            items(scoredOrSubmitted, key = { it.id }) { sub ->
                val item = bundle.items.firstOrNull { it.id == sub.itemId }
                Card(
                    onClick = { if (item != null) onOpenItem(item) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item?.title ?: sub.itemTypeEnum.labelId,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = sub.itemTypeEnum.labelId,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (sub.statusEnum == SubmissionStatus.GRADED) "${sub.score}/100"
                                else "Menunggu Nilai",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (sub.statusEnum == SubmissionStatus.GRADED) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (!sub.teacherFeedback.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Catatan Guru: ${sub.teacherFeedback}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementsTab(
    bundle: ClassroomBundle,
    isTeacher: Boolean,
    isBusy: Boolean,
    onAddAnnouncement: () -> Unit,
    onSendReply: (Announcement, String, onSent: () -> Unit) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isTeacher) {
            item {
                Button(
                    onClick = onAddAnnouncement,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_announcement_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Tulis Pengumuman Kelas")
                }
            }
        }

        if (bundle.announcements.isEmpty()) {
            item {
                EmptySectionMessage(
                    title = "Belum Ada Pengumuman",
                    subtitle = if (isTeacher) "Kirim pengumuman atau topik diskusi tanya jawab untuk kelas ini."
                    else "Guru belum memposting pengumuman pada kelas ini."
                )
            }
        } else {
            items(bundle.announcements, key = { it.id }) { ann ->
                AnnouncementCard(
                    announcement = ann,
                    isBusy = isBusy,
                    onSendReply = { msg, onSent -> onSendReply(ann, msg, onSent) }
                )
            }
        }
    }
}

@Composable
private fun AnnouncementCard(
    announcement: Announcement,
    isBusy: Boolean,
    onSendReply: (String, onSent: () -> Unit) -> Unit
) {
    var replyText by remember(announcement.id) { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")) }
    val dateLabel = announcement.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Baru saja"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = announcement.authorName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(announcement.authorName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(announcement.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = announcement.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "Tanya Jawab (${announcement.qaReplies.size}/30)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            announcement.qaReplies.forEach { reply ->
                val isTeacherReply = reply.authorRole == UserRole.TEACHER.value
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isTeacherReply) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reply.authorName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isTeacherReply) "• Guru" else "• Siswa",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isTeacherReply) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(reply.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (announcement.qaReplies.size < 30) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { if (it.length <= 1000) replyText = it },
                        placeholder = { Text("Tulis pertanyaan atau balasan...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qa_reply_input_${announcement.id}")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            onSendReply(replyText) { replyText = "" }
                        },
                        enabled = !isBusy && replyText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("send_qa_reply_button_${announcement.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Kirim balasan"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptySectionMessage(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
