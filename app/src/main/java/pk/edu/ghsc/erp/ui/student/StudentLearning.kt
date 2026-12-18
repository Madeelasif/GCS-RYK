@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.ExamAttempt
import pk.edu.ghsc.erp.data.OnlineExam
import pk.edu.ghsc.erp.data.PastPaper
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.VideoLecture
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.ConfirmDialog
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.ProgressBar
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.HtmlPreviewDialog
import pk.edu.ghsc.erp.ui.shared.rememberFocusStudent
import pk.edu.ghsc.erp.ui.shared.rememberPrinter
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.ui.theme.toneColors
import pk.edu.ghsc.erp.util.CertificateHtml
import pk.edu.ghsc.erp.util.fmtIso
import java.time.LocalDate

// ------------------------------------------------------------------------- homework hub
@Composable
fun StudentHomeworkScreen(vm: AppViewModel) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("Student profile not found.")
        return
    }
    val toast = LocalToast.current
    val diary by vm.repo.diary.collectAsStateWithLifecycle()
    val done by vm.homeworkDone.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("Pending") }

    val mine = remember(diary, s) {
        diary.filter { it.grade == s.grade && it.section == s.section }.sortedByDescending { it.date }.take(60)
    }
    val shown = mine.filter {
        when (filter) {
            "Pending" -> it.id !in done
            "Done" -> it.id in done
            else -> true
        }
    }
    val pending = mine.count { it.id !in done }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ModuleHeader("Homework Hub", "ہوم ورک", sub = "${s.classLabel} · $pending pending") }
        item { SelectChips(listOf("Pending", "Done", "All"), filter, { it }, { filter = it }) }
        if (shown.isEmpty()) item { EmptyState(if (filter == "Pending") "All caught up — no pending homework." else "Nothing here yet.") }
        items(shown, key = { it.id }) { e ->
            val isDone = e.id in done
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = isDone, onCheckedChange = {
                        vm.toggleHomework(e.id)
                        toast(if (!isDone) "Great — ${e.subject} homework marked done" else "Moved back to pending")
                    })
                    Column(Modifier.weight(1f).padding(top = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusChip(e.subject, Tone.Indigo)
                            Text(fmtIso(e.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Homework", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(e.homework, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text("Classwork: ${e.classwork}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("— ${e.teacherName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isDone) StatusChip("Done", Tone.Emerald)
                }
            }
        }
    }
}

// ------------------------------------------------------------------------- online exams & BISE prep hub
@Composable
fun StudentExamsScreen(vm: AppViewModel, initialTab: Int) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("Student profile not found.")
        return
    }
    var tab by remember { mutableStateOf(initialTab) }
    var running by remember { mutableStateOf<OnlineExam?>(null) }
    var reviewing by remember { mutableStateOf<OnlineExam?>(null) }
    val attempts by vm.repo.attempts.collectAsStateWithLifecycle()

    val run = running
    val rev = reviewing
    when {
        run != null -> ExamRunner(vm, run, s) { running = null; reviewing = run }
        rev != null -> {
            val attempt = attempts.firstOrNull { it.examId == rev.id && it.studentId == s.id }
            if (attempt != null) ExamReview(rev, attempt, onBack = { reviewing = null }, onRetake = { reviewing = null; running = rev })
            else LaunchedEffect(Unit) { reviewing = null }
        }
        else -> Column(Modifier.fillMaxSize()) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
                ModuleHeader("Online Tests & Papers", "آن لائن ٹیسٹ و پیپرز")
            }
            AppTabs(listOf("Online Exams" to "آن لائن", "BISE Papers" to "پرانے پرچے", "Video Lectures" to "ویڈیو"), tab) { tab = it }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> OnlineExamList(vm, s, onStart = { running = it }, onReview = { reviewing = it })
                    1 -> PastPapersTab(vm, s)
                    else -> VideosTab(vm, s)
                }
            }
        }
    }
}

@Composable
private fun OnlineExamList(vm: AppViewModel, s: Student, onStart: (OnlineExam) -> Unit, onReview: (OnlineExam) -> Unit) {
    val exams by vm.repo.exams.collectAsStateWithLifecycle()
    val attempts by vm.repo.attempts.collectAsStateWithLifecycle()
    // strict scoping: only tests published for this student's grade (and section, if the test is section-specific)
    val visible = remember(exams, s) { exams.filter { it.grade == s.grade && (it.section == null || it.section == s.section) } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                "Tests created by your teachers. You get instant scores and an explanation for every question.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (visible.isEmpty()) item { EmptyState("No online tests for ${s.classLabel} yet.") }
        items(visible, key = { it.id }) { e ->
            val a = attempts.firstOrNull { it.examId == e.id && it.studentId == s.id }
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${e.subject} · ${e.teacherName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${e.questions.size} questions · ${e.minutes} min", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (a == null) StatusChip("New", Tone.Amber)
                    else {
                        val p = a.score * 100 / a.total.coerceAtLeast(1)
                        StatusChip("${a.score}/${a.total} · $p%", if (p >= 50) Tone.Emerald else Tone.Rose)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (a == null) Button(onClick = { onStart(e) }, enabled = e.questions.isNotEmpty()) { Text("Start test") }
                    else {
                        Button(onClick = { onReview(e) }) { Text("Review answers") }
                        OutlinedButton(onClick = { onStart(e) }) { Text("Retake") }
                    }
                }
            }
        }
    }
}

private fun mmss(sec: Int): String = "%02d:%02d".format(sec.coerceAtLeast(0) / 60, sec.coerceAtLeast(0) % 60)

@Composable
private fun ExamRunner(vm: AppViewModel, exam: OnlineExam, s: Student, onDone: () -> Unit) {
    val toast = LocalToast.current
    val total = exam.questions.size
    val answers = remember { mutableStateListOf<Int>().apply { repeat(total) { add(-1) } } }
    var index by remember { mutableStateOf(0) }
    var secondsLeft by remember { mutableStateOf(exam.minutes * 60) }
    var finished by remember { mutableStateOf(false) }
    var confirmSubmit by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }

    fun finish(auto: Boolean) {
        if (finished) return
        finished = true
        val score = exam.questions.indices.count { answers[it] == exam.questions[it].correct }
        vm.repo.submitAttempt(ExamAttempt(exam.id, s.id, score, total, answers.toList(), LocalDate.now().toString()))
        toast(if (auto) "Time is up — test submitted. Score $score/$total" else "Submitted. Score $score/$total")
        onDone()
    }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0 && !finished) {
            delay(1000)
            secondsLeft -= 1
        }
        if (!finished) finish(true)
    }
    BackHandler { confirmExit = true }

    val q = exam.questions[index]
    val answered = answers.count { it >= 0 }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(exam.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("${exam.subject} · Question ${index + 1} of $total", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusChip(mmss(secondsLeft), if (secondsLeft < 60) Tone.Rose else Tone.Indigo)
        }
        ProgressBar(answered.toFloat() / total, Tone.Emerald)
        Text("$answered of $total answered", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppCard {
                Text(q.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            q.options.forEachIndexed { i, opt ->
                AppCard(onClick = { answers[index] = i }, padding = 6.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = answers[index] == i, onClick = { answers[index] = i })
                        Text("${"ABCD"[i]}.  $opt", fontSize = 14.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { index-- }, enabled = index > 0, modifier = Modifier.weight(1f)) { Text("Previous") }
            if (index < total - 1) Button(onClick = { index++ }, modifier = Modifier.weight(1f)) { Text("Next") }
            else Button(onClick = { confirmSubmit = true }, modifier = Modifier.weight(1f)) { Text("Submit test") }
        }
    }

    if (confirmSubmit) {
        ConfirmDialog(
            "Submit your test?",
            if (answered < total) "${total - answered} question(s) are unanswered and will score zero." else "All questions are answered.",
            "Submit",
            onConfirm = { confirmSubmit = false; finish(false) },
            onDismiss = { confirmSubmit = false }
        )
    }
    if (confirmExit) {
        ConfirmDialog(
            "Leave this test?", "Your answers so far will be lost and no score will be recorded.", "Leave test",
            onConfirm = { confirmExit = false; finished = true; onDone() },
            onDismiss = { confirmExit = false }
        )
    }
}

@Composable
private fun ExamReview(exam: OnlineExam, a: ExamAttempt, onBack: () -> Unit, onRetake: () -> Unit) {
    val pct = a.score * 100 / a.total.coerceAtLeast(1)
    val good = toneColors(Tone.Emerald).fg
    val bad = toneColors(Tone.Rose).fg
    BackHandler { onBack() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AppCard {
                Text(exam.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(exam.subject, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${a.score}/${a.total}", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    StatusChip("$pct%", if (pct >= 50) Tone.Emerald else Tone.Rose)
                    StatusChip(if (pct >= 50) "Passed" else "Keep practising", if (pct >= 50) Tone.Emerald else Tone.Amber)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRetake) { Text("Retake test") }
                    OutlinedButton(onClick = onBack) { Text("Back to tests") }
                }
            }
        }
        item { SectionTitle("Answers & explanations", ur = "جوابات") }
        items(exam.questions.size) { qi ->
            val q = exam.questions[qi]
            val chosen = a.answers.getOrElse(qi) { -1 }
            AppCard {
                Text("Q${qi + 1}. ${q.text}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                q.options.forEachIndexed { i, opt ->
                    val mark = when {
                        i == q.correct -> "✓ "
                        i == chosen -> "✗ "
                        else -> "    "
                    }
                    Text(
                        "$mark${"ABCD"[i]}. $opt",
                        fontSize = 13.sp,
                        fontWeight = if (i == q.correct || i == chosen) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            i == q.correct -> good
                            i == chosen -> bad
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                if (chosen < 0) Text("You did not answer this question.", fontSize = 11.sp, color = bad)
                Spacer(Modifier.height(6.dp))
                Text("Why: ${q.explanation}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ------------------------------------------------------------------------- BISE past papers
@Composable
private fun PastPapersTab(vm: AppViewModel, s: Student) {
    val papers = vm.repo.papers  // static seed content, not a flow
    val print = rememberPrinter()
    var grade by remember { mutableStateOf(if (s.grade in 9..10) s.grade else 10) }
    var year by remember { mutableStateOf(0) } // 0 = all five years
    var preview by remember { mutableStateOf<PastPaper?>(null) }
    val list = remember(papers, grade, year) {
        papers.filter { it.grade == grade && (year == 0 || it.year == year) }.sortedWith(compareBy({ -it.year }, { it.subject }))
    }
    fun html(p: PastPaper) = CertificateHtml.pastPaper(p.board, p.year, p.grade, p.subject, p.session, p.pages)

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(
                "Last five years of BISE Bahawalpur (Rahim Yar Khan centre) papers for the 9th and 10th class.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item { SelectChips(listOf(9, 10), grade, { "Class $it" }, { grade = it }) }
        item { SelectChips(listOf(0, 2026, 2025, 2024, 2023, 2022), year, { if (it == 0) "All years" else it.toString() }, { year = it }) }
        item { Text("${list.size} papers", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (list.isEmpty()) item { EmptyState("No papers match.") }
        items(list, key = { it.id }) { p ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${p.subject} — ${p.year}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${p.board} · ${p.session} · ${p.pages} pages", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { print("${p.subject} ${p.year}", html(p)) }) { Icon(Icons.Filled.Print, "Print / PDF") }
                    TextButton(onClick = { preview = p }) { Text("View") }
                }
            }
        }
    }
    val p = preview
    if (p != null) HtmlPreviewDialog("${p.subject} ${p.year}", html(p)) { preview = null }
}

// ------------------------------------------------------------------------- recorded video lectures (demo player)
@Composable
private fun VideosTab(vm: AppViewModel, s: Student) {
    val videos = vm.repo.videos  // static seed content, not a flow
    val watched by vm.watched.collectAsStateWithLifecycle()
    val toast = LocalToast.current
    var scope by remember { mutableStateOf("mine") }
    var playing by remember { mutableStateOf<VideoLecture?>(null) }
    val list = remember(videos, scope, s) { videos.filter { scope == "all" || it.grade == s.grade } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { SelectChips(listOf("mine", "all"), scope, { if (it == "mine") "My class (Grade ${s.grade})" else "All classes" }, { scope = it }) }
        item {
            Text(
                "Demo player: this build has no video files bundled. Playback is simulated so you can see the full flow.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (list.isEmpty()) item { EmptyState("No lectures for your class yet — switch to All classes.") }
        items(list, key = { it.id }) { v ->
            AppCard(onClick = { playing = v }, padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(v.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${v.subject} · Grade ${v.grade} · ${v.teacher} · ${v.minutes} min", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (v.id in watched) StatusChip("Watched", Tone.Emerald)
                    else Icon(Icons.Filled.PlayArrow, "Play")
                }
            }
        }
    }
    val v = playing
    if (v != null) {
        DemoPlayer(v, v.id in watched, onClose = { playing = null }, onWatched = {
            vm.markWatched(v.id)
            toast("Lecture completed — marked as watched")
        })
    }
}

@Composable
private fun DemoPlayer(v: VideoLecture, alreadyWatched: Boolean, onClose: () -> Unit, onWatched: () -> Unit) {
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(if (alreadyWatched) 1f else 0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying && progress < 1f) {
            delay(250)
            progress = (progress + 0.02f).coerceAtMost(1f)
        }
        if (isPlaying && progress >= 1f) {
            isPlaying = false
            if (!alreadyWatched) onWatched()
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(v.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color(0xFF0F172A)), contentAlignment = Alignment.Center) {
                    IconButton(onClick = { if (progress >= 1f) progress = 0f; isPlaying = !isPlaying }) {
                        Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (isPlaying) "Pause" else "Play", tint = Color.White)
                    }
                    Text("DEMO PLAYER", Modifier.align(Alignment.TopStart).padding(8.dp), color = Color(0xFFFCD34D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                ProgressBar(progress, Tone.Indigo)
                Text(
                    "${(progress * v.minutes).toInt()} / ${v.minutes} min · ${v.subject} · ${v.teacher}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        dismissButton = {
            if (!alreadyWatched && progress < 1f) TextButton(onClick = { progress = 1f; isPlaying = false; onWatched(); }) { Text("Mark as watched") }
        }
    )
}
