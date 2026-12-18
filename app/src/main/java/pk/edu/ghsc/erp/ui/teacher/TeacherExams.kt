@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.teacher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.McqQuestion
import pk.edu.ghsc.erp.data.OnlineExam
import pk.edu.ghsc.erp.data.QuestionBank
import pk.edu.ghsc.erp.data.Teacher
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.gradeLetter
import pk.edu.ghsc.erp.data.markOf
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.ConfirmDialog
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.FormDialog
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.rememberTeacher
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.fmtIso
import java.time.LocalDate

@Composable
fun TeacherExamsScreen(vm: AppViewModel, initialTab: Int) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Exams & Mark Sheet", "آن لائن امتحانات")
        }
        AppTabs(listOf("Online Tests" to "آن لائن ٹیسٹ", "Mark Sheet Entry" to "نتیجہ اندراج"), tab) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == 0) OnlineTestsTab(vm, t) else MarksTab(vm, t)
        }
    }
}

// ------------------------------------------------------------------------- online MCQ tests
private data class ExamTarget(val grade: Int, val section: Char?) {
    val label: String get() = if (section == null) "Grade $grade · all sections" else "Class $grade-$section"
}

private fun bankFor(subject: String): String? = when {
    subject.contains("Math") -> "MATH"
    subject.contains("Physics") -> "PHYSICS"
    subject.contains("English") -> "ENGLISH"
    subject.contains("Computer") -> "COMPUTER"
    subject.contains("Urdu") -> "URDU"
    subject.contains("Islamiat") -> "ISLAMIAT"
    subject.contains("Science") || subject.contains("Chemistry") || subject.contains("Biology") -> "SCIENCE"
    else -> null
}

/** Targets the teacher may publish to: each assigned section, and each assigned grade as a whole. */
private fun targetsFor(t: Teacher): List<ExamTarget> {
    val secs = t.sections.mapNotNull {
        val g = it.substringBefore('-').toIntOrNull()
        val c = it.substringAfter('-', "").firstOrNull()
        if (g != null && c != null) ExamTarget(g, c) else null
    }
    val grades = secs.map { it.grade }.distinct().map { ExamTarget(it, null) }
    return secs + grades
}

@Composable
private fun OnlineTestsTab(vm: AppViewModel, t: Teacher) {
    val repo = vm.repo
    val toast = LocalToast.current
    val exams by repo.exams.collectAsStateWithLifecycle()
    val attempts by repo.attempts.collectAsStateWithLifecycle()
    val studentMap by repo.studentMap.collectAsStateWithLifecycle()
    var create by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<OnlineExam?>(null) }
    var toDelete by remember { mutableStateOf<OnlineExam?>(null) }
    val mine = remember(exams, t.id) { exams.filter { it.teacherId == t.id } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(onClick = { create = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Create online MCQ test")
            }
        }
        item {
            Text(
                "Tests you publish appear instantly under Online Exams for the selected class, with automatic scoring and explanations.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (mine.isEmpty()) item { EmptyState("You have not published any online tests yet.") }
        items(mine, key = { it.id }) { e ->
            val att = attempts.filter { it.examId == e.id }
            val avg = if (att.isEmpty()) 0 else att.sumOf { it.score * 100 / it.total.coerceAtLeast(1) } / att.size
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${e.subject} · ${if (e.section == null) "Grade ${e.grade}" else "Class ${e.grade}-${e.section}"} · ${e.questions.size} questions · ${e.minutes} min",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("Published ${fmtIso(e.createdOn)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { toDelete = e }) { Icon(Icons.Filled.Delete, "Delete test") }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip("${att.size} attempt${if (att.size == 1) "" else "s"}", if (att.isEmpty()) Tone.Slate else Tone.Indigo)
                    if (att.isNotEmpty()) StatusChip("Average $avg%", if (avg >= 50) Tone.Emerald else Tone.Amber)
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = { results = e }) { Text("Results") }
                }
            }
        }
    }

    if (create) ExamCreator(vm, t) { create = false }

    val r = results
    if (r != null) {
        val rows = attempts.filter { it.examId == r.id }.sortedByDescending { it.score }
        FormDialog(title = "Results — ${r.title}", onDismiss = { results = null }, onConfirm = { results = null }, confirmText = "Close") {
            if (rows.isEmpty()) Text("No student has attempted this test yet.", fontSize = 13.sp)
            rows.forEach { a ->
                val s = studentMap[a.studentId]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s?.name ?: a.studentId, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("${s?.classLabel ?: ""} · ${fmtIso(a.takenOn)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val p = a.score * 100 / a.total.coerceAtLeast(1)
                    StatusChip("${a.score}/${a.total} · $p%", if (p >= 50) Tone.Emerald else Tone.Rose)
                }
            }
        }
    }
    val d = toDelete
    if (d != null) {
        ConfirmDialog(
            "Delete this test?", "\"${d.title}\" will be removed from the student portal.", "Delete",
            onConfirm = { repo.deleteExam(d.id); toDelete = null; toast("Test deleted") },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
private fun ExamCreator(vm: AppViewModel, t: Teacher, onClose: () -> Unit) {
    val repo = vm.repo
    val toast = LocalToast.current
    val targets = remember(t) { targetsFor(t) }
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf(targets.firstOrNull()) }
    var minutes by remember { mutableStateOf("15") }
    val questions = remember { mutableStateListOf<McqQuestion>() }
    // question builder
    var qText by remember { mutableStateOf("") }
    val opts = remember { mutableStateListOf("", "", "", "") }
    var correct by remember { mutableStateOf(0) }
    var why by remember { mutableStateOf("") }

    val mins = minutes.toIntOrNull()
    val builderOk = qText.isNotBlank() && opts.all { it.isNotBlank() }
    val canPublish = title.isNotBlank() && target != null && mins != null && mins in 1..180 && questions.isNotEmpty()
    val bank = bankFor(t.subject)

    FormDialog(
        title = "New online MCQ test",
        onDismiss = onClose,
        onConfirm = {
            val tg = target
            if (tg != null && mins != null) {
                repo.publishExam(
                    OnlineExam(
                        repo.newId("EXM"), title.trim(), t.subject, tg.grade, tg.section, t.id, t.name, mins,
                        questions.toList(), LocalDate.now().toString()
                    )
                )
                toast("Test published to ${tg.label} — students can attempt it now")
                onClose()
            }
        },
        confirmText = "Publish",
        confirmEnabled = canPublish
    ) {
        AppField(title, { title = it }, "Test title")
        DropdownField("Publish to", targets, target ?: targets.first(), { it.label }, { target = it })
        AppField(minutes, { minutes = it.filter { c -> c.isDigit() }.take(3) }, "Time limit (minutes)", keyboard = KeyboardType.Number, isError = mins == null || mins !in 1..180)

        Text("Questions (${questions.size})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        questions.forEachIndexed { i, q ->
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("${i + 1}. ${q.text}", fontSize = 12.sp)
                    Text("Answer: ${"ABCD"[q.correct]}. ${q.options[q.correct]}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { questions.removeAt(i) }) { Icon(Icons.Filled.Delete, "Remove question") }
            }
        }
        if (bank != null) {
            OutlinedButton(onClick = {
                val sample = QuestionBank.get(bank)
                questions.addAll(sample)
                toast("Added ${sample.size} sample ${t.subject} questions — edit or remove as needed")
            }, modifier = Modifier.fillMaxWidth()) { Text("Add 5 sample ${t.subject} questions") }
        }

        Text("Add a question", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        AppField(qText, { qText = it }, "Question", singleLine = false, minLines = 2)
        listOf("A", "B", "C", "D").forEachIndexed { i, l ->
            AppField(opts[i], { opts[i] = it }, "Option $l")
        }
        Text("Correct answer", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectChips(listOf(0, 1, 2, 3), correct, { "ABCD"[it].toString() }, { correct = it })
        AppField(why, { why = it }, "Explanation shown after answering", singleLine = false, minLines = 2)
        TextButton(
            onClick = {
                questions.add(McqQuestion(qText.trim(), opts.map { it.trim() }, correct, why.trim().ifEmpty { "Option ${"ABCD"[correct]} is correct." }))
                qText = ""
                for (i in 0 until 4) opts[i] = ""
                correct = 0
                why = ""
                toast("Question added (${questions.size} total)")
            },
            enabled = builderOk
        ) { Text("+ Add this question") }
    }
}

// ------------------------------------------------------------------------- official mark sheet entry
@Composable
private fun MarksTab(vm: AppViewModel, t: Teacher) {
    val repo = vm.repo
    val toast = LocalToast.current
    val students by repo.students.collectAsStateWithLifecycle()
    val marks by repo.marks.collectAsStateWithLifecycle()
    var sec by remember { mutableStateOf(t.sections.firstOrNull() ?: "") }
    var term by remember { mutableStateOf(Term.MID) }
    val subject = t.subject

    val roster = remember(students, sec, t) {
        if (sec !in t.sections) emptyList() else students.filter { it.sectionKey == sec && it.active }.sortedBy { it.classRoll }
    }
    val edits = remember(sec, term) { mutableStateMapOf<String, String>() }
    val invalid = roster.count { s -> edits[s.id]?.let { v -> v.toIntOrNull().let { n -> n == null || n !in 0..100 } } ?: false }
    val avg = if (roster.isEmpty()) 0 else roster.sumOf { markOf(marks, it.id, subject, term) } / roster.size

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { SelectChips(t.sections, sec, { "Class $it" }, { sec = it }) }
        item { SelectChips(Term.values().toList(), term, { it.short }, { term = it }) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusChip(subject, Tone.Indigo)
                StatusChip("Class average $avg%", if (avg >= 50) Tone.Emerald else Tone.Amber)
                if (edits.isNotEmpty()) StatusChip("${edits.size} unsaved", Tone.Amber)
            }
        }
        item {
            Button(
                onClick = {
                    var n = 0
                    roster.forEach { s ->
                        val v = edits[s.id]?.toIntOrNull()
                        if (v != null && v in 0..100) { repo.setMark(s.id, subject, term, v); n++ }
                    }
                    edits.clear()
                    toast("$n marks saved — mark sheets, GPA and parent views are updated")
                },
                enabled = edits.isNotEmpty() && invalid == 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (invalid > 0) "Fix $invalid invalid mark(s) (0–100)" else "Save marks for Class $sec") }
        }
        if (roster.isEmpty()) item { EmptyState("No students in this section.") }
        items(roster, key = { it.id }) { s ->
            val saved = markOf(marks, s.id, subject, term)
            val text = edits[s.id] ?: saved.toString()
            val n = text.toIntOrNull()
            val bad = n == null || n !in 0..100
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("Roll ${s.rollNo} · saved $saved/100", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(if (bad) "—" else gradeLetter(n ?: 0), if (bad) Tone.Rose else if ((n ?: 0) >= 40) Tone.Emerald else Tone.Amber)
                    Spacer(Modifier.width(8.dp))
                    AppField(
                        text,
                        { v ->
                            val clean = v.filter { it.isDigit() }.take(3)
                            if (clean == saved.toString()) edits.remove(s.id) else edits[s.id] = clean
                        },
                        "Marks",
                        modifier = Modifier.width(92.dp),
                        keyboard = KeyboardType.Number,
                        isError = bad
                    )
                }
            }
        }
    }
}
