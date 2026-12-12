package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.QuizQuestion

@Composable
fun CreateReadingDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, summary: String, body: String, minutes: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Tambah Materi Bacaan") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Judul Modul") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reading_title_input")
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { if (it.length <= 300) summary = it },
                    label = { Text("Ringkasan Singkat") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Estimasi Waktu Baca (menit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= 10000) body = it },
                    label = { Text("Isi Materi Pembelajaran") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reading_body_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = (minutesText.toIntOrNull() ?: 10).coerceIn(1, 300)
                    onCreate(title, summary, body, mins)
                },
                enabled = !isBusy && title.trim().length >= 2 && body.trim().isNotEmpty(),
                modifier = Modifier.testTag("submit_reading_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Terbitkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

private class EditableQuestionState(
    prompt: String = "",
    optionA: String = "",
    optionB: String = "",
    optionC: String = "",
    optionD: String = "",
    correctIndex: Int = 0,
    explanation: String = ""
) {
    var prompt by mutableStateOf(prompt)
    var optionA by mutableStateOf(optionA)
    var optionB by mutableStateOf(optionB)
    var optionC by mutableStateOf(optionC)
    var optionD by mutableStateOf(optionD)
    var correctIndex by mutableIntStateOf(correctIndex)
    var explanation by mutableStateOf(explanation)

    fun isValid(): Boolean =
        prompt.trim().isNotEmpty() &&
            optionA.trim().isNotEmpty() &&
            optionB.trim().isNotEmpty() &&
            optionC.trim().isNotEmpty() &&
            optionD.trim().isNotEmpty()

    fun toQuizQuestion(): QuizQuestion = QuizQuestion(
        prompt = prompt.trim(),
        options = listOf(optionA.trim(), optionB.trim(), optionC.trim(), optionD.trim()),
        correctIndex = correctIndex.coerceIn(0, 3),
        explanation = explanation.trim()
    )
}

@Composable
fun CreateQuizDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, summary: String, questions: List<QuizQuestion>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    val questions = remember { mutableStateListOf(EditableQuestionState()) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Buat Kuis Pilihan Ganda") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Judul Kuis") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_title_input")
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { if (it.length <= 300) summary = it },
                    label = { Text("Deskripsi / Cakupan Materi") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                questions.forEachIndexed { idx, qState ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Soal #${idx + 1}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (questions.size > 1) {
                                    IconButton(onClick = { questions.removeAt(idx) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus soal"
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = qState.prompt,
                                onValueChange = { qState.prompt = it },
                                label = { Text("Pertanyaan") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            val labels = listOf("A", "B", "C", "D")
                            val getters = listOf(
                                { qState.optionA },
                                { qState.optionB },
                                { qState.optionC },
                                { qState.optionD }
                            )
                            val setters = listOf<(String) -> Unit>(
                                { qState.optionA = it },
                                { qState.optionB = it },
                                { qState.optionC = it },
                                { qState.optionD = it }
                            )
                            labels.forEachIndexed { optIdx, optLabel ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    RadioButton(
                                        selected = qState.correctIndex == optIdx,
                                        onClick = { qState.correctIndex = optIdx }
                                    )
                                    OutlinedTextField(
                                        value = getters[optIdx](),
                                        onValueChange = setters[optIdx],
                                        label = {
                                            Text(
                                                if (qState.correctIndex == optIdx) "Opsi $optLabel (Kunci)"
                                                else "Opsi $optLabel"
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = qState.explanation,
                                onValueChange = { qState.explanation = it },
                                label = { Text("Pembahasan Singkat (Opsional)") },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (questions.size < 25) {
                    OutlinedButton(
                        onClick = { questions.add(EditableQuestionState()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Soal (${questions.size}/25)")
                    }
                }
            }
        },
        confirmButton = {
            val allValid = title.trim().length >= 2 && questions.isNotEmpty() && questions.all { it.isValid() }
            Button(
                onClick = { onCreate(title, summary, questions.map { it.toQuizQuestion() }) },
                enabled = !isBusy && allValid,
                modifier = Modifier.testTag("submit_create_quiz_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Terbitkan Kuis")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
fun CreateAssignmentDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, summary: String, instructions: String, dueLabel: String, maxScore: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var dueLabel by remember { mutableStateOf("") }
    var maxScoreText by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Buat Tugas Baru") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Judul Tugas") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assignment_title_input")
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { if (it.length <= 300) summary = it },
                    label = { Text("Ringkasan Tugas") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueLabel,
                    onValueChange = { if (it.length <= 60) dueLabel = it },
                    label = { Text("Tenggat Waktu (mis. Jumat, 18:00)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = maxScoreText,
                    onValueChange = { maxScoreText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Skor Maksimal (1–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { if (it.length <= 4000) instructions = it },
                    label = { Text("Instruksi Pengerjaan") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assignment_instructions_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val maxScore = (maxScoreText.toIntOrNull() ?: 100).coerceIn(1, 100)
                    onCreate(title, summary, instructions, dueLabel, maxScore)
                },
                enabled = !isBusy && title.trim().length >= 2 && instructions.trim().isNotEmpty(),
                modifier = Modifier.testTag("submit_create_assignment_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Terbitkan Tugas")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
fun CreateAnnouncementDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, body: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Buat Pengumuman Kelas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Judul Pengumuman") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= 3000) body = it },
                    label = { Text("Isi Pengumuman") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_body_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, body) },
                enabled = !isBusy && title.trim().length >= 2 && body.trim().isNotEmpty(),
                modifier = Modifier.testTag("submit_announcement_button")
            ) {
                Text(if (isBusy) "Mengirim..." else "Kirim Pengumuman")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}
