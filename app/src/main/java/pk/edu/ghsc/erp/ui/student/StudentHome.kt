@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.student

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.PERIODS
import pk.edu.ghsc.erp.data.PERIOD_TIMES
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.TTEntry
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.attendanceStats
import pk.edu.ghsc.erp.data.gpaOf
import pk.edu.ghsc.erp.data.gradeLetter
import pk.edu.ghsc.erp.data.overallTermPct
import pk.edu.ghsc.erp.data.ttKey
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.ProgressRing
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.attTone
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.CircularCard
import pk.edu.ghsc.erp.ui.shared.DiaryFeed
import pk.edu.ghsc.erp.ui.shared.HallTicketView
import pk.edu.ghsc.erp.ui.shared.rememberFocusStudent
import pk.edu.ghsc.erp.ui.shared.visibleCirculars
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.ui.theme.toneColors
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

private data class UpNext(val subject: String, val teacher: String, val period: Int, val start: LocalDateTime, val end: LocalDateTime)

/** First period of the student's section that has not finished yet (today, otherwise the next school day). */
private fun findUpNext(s: Student, tt: Map<String, TTEntry>, teacherName: (String) -> String?, now: LocalDateTime): UpNext? {
    for (offset in 0..7) {
        val date = now.toLocalDate().plusDays(offset.toLong())
        val d = date.dayOfWeek.value - 1
        if (d > 5) continue
        for (p in 0 until PERIODS) {
            val (sm, em) = PERIOD_TIMES[p]
            val end = date.atTime(em / 60, em % 60)
            if (!end.isAfter(now)) continue
            val e = tt[ttKey(s.grade, s.section, d, p)] ?: continue
            val start = date.atTime(sm / 60, sm % 60)
            return UpNext(e.subject, e.teacherId?.let(teacherName) ?: "", p, start, end)
        }
    }
    return null
}

private fun clock(totalSeconds: Long): String {
    val t = totalSeconds.coerceAtLeast(0)
    val h = t / 3600
    val m = (t % 3600) / 60
    val sec = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

/** Live "Up Next" countdown. Owns its own one-second ticker so the rest of the dashboard is not recomposed. */
@Composable
fun UpNextCard(vm: AppViewModel, s: Student) {
    val repo = vm.repo
    val tt by repo.timetable.collectAsStateWithLifecycle()
    val teachers by repo.teachers.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = LocalDateTime.now()
        }
    }
    val byId = remember(teachers) { teachers.associateBy { it.id } }
    val next = remember(tt, s.grade, s.section, now) {
        findUpNext(s, tt, { id -> byId[id]?.name }, now)
    }

    AppCard {
        SectionTitle("Up next", ur = "اگلی کلاس")
        Spacer(Modifier.height(8.dp))
        if (next == null) {
            Text("No upcoming periods in the timetable.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val live = !now.isBefore(next.start)
            val secs = if (live) Duration.between(now, next.end).seconds else Duration.between(now, next.start).seconds
            val sameDay = next.start.toLocalDate() == LocalDate.now()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(next.subject, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        (if (next.teacher.isNotBlank()) next.teacher + " · " else "") + "P${next.period + 1}" +
                            if (!sameDay) " · ${next.start.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}" else "",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(clock(secs), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    StatusChip(if (live) "In progress · ends in" else "Starts in", if (live) Tone.Emerald else Tone.Amber)
                }
            }
        }
    }
}

@Composable
fun StudentHomeScreen(vm: AppViewModel) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("Student profile not found.")
        return
    }
    val repo = vm.repo
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val marks by repo.marks.collectAsStateWithLifecycle()
    val diary by repo.diary.collectAsStateWithLifecycle()
    val circulars by repo.circulars.collectAsStateWithLifecycle()

    val today = attendance[s.id]
    val stats = remember(s.id, today) { attendanceStats(s.id, today) }
    val pct = remember(marks, s) { overallTermPct(marks, s, Term.MID) }
    val todayIso = LocalDate.now().toString()
    val mySection = remember(diary, s) { diary.filter { it.grade == s.grade && it.section == s.section }.sortedByDescending { it.date } }
    val todays = remember(mySection) { mySection.filter { it.date == todayIso } }
    val shownDiary = if (todays.isNotEmpty()) todays else mySection.take(3)
    val docs = remember(circulars, s) { visibleCirculars(circulars, s, "STUDENTS").take(3) }
    val green = toneColors(Tone.Emerald).fg

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(s.name, diameter = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Assalam o Alaikum,", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(s.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${s.classLabel} · Roll ${s.rollNo} · ${s.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusChip(today?.label ?: "Not marked", if (today == null) Tone.Slate else attTone(today))
            }
        }
        item { UpNextCard(vm, s) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppCard(Modifier.weight(1f)) {
                    SectionTitle("Attendance", ur = "حاضری")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        ProgressRing(stats.pct / 100f, 92.dp, 10.dp, if (stats.pct >= 85) green else toneColors(Tone.Amber).fg, MaterialTheme.colorScheme.surfaceVariant) {
                            Text("${stats.pct}%", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${stats.absent} absent · ${stats.late} late", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AppCard(Modifier.weight(1f)) {
                    SectionTitle("GPA", ur = "جی پی اے")
                    Spacer(Modifier.height(8.dp))
                    Text("%.2f".format(gpaOf(pct)), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Mid-Term · $pct%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    StatusChip("Grade ${gradeLetter(pct)}", if (pct >= 60) Tone.Emerald else if (pct >= 40) Tone.Amber else Tone.Rose)
                }
            }
        }

        // ---- free public-education status (no fees anywhere in this app)
        item {
            AppCard {
                SectionTitle("Free education status", ur = "مفت تعلیم")
                Spacer(Modifier.height(8.dp))
                StatusRow("Free Punjab Textbook Board books", if (s.textbookIssued) "Issued" else "Pending", if (s.textbookIssued) Tone.Emerald else Tone.Amber)
                StatusRow("NADRA B-Form", s.bForm, Tone.Indigo)
                StatusRow("PEEF merit stipend", if (s.peefEligible) "Eligible" else "Not eligible", if (s.peefEligible) Tone.Emerald else Tone.Slate)
                if (!s.textbookIssued) {
                    Spacer(Modifier.height(4.dp))
                    Text("Collect your free textbooks from the school store with your school ID.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { SectionTitle(if (todays.isNotEmpty()) "Today's diary" else "Latest diary", ur = "روزانہ ڈائری") }
        item { DiaryFeed(shownDiary, "No diary has been posted for your class yet.") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { vm.go("homework") }) { Text("Open Homework Hub") }
            }
        }

        item { SectionTitle("Circulars & materials", ur = "ڈاؤن لوڈ سینٹر") }
        if (docs.isEmpty()) item { Text("No circulars for your class.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(docs, key = { it.id }) { c -> CircularCard(c) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { vm.go("downloads") }) { Text("Open Download Center") }
            }
        }

        item { SectionTitle("Hall ticket", ur = "رول نمبر سلپ") }
        item { HallTicketView(vm, s) }
    }
}

@Composable
private fun StatusRow(label: String, value: String, tone: Tone) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 13.sp)
        StatusChip(value, tone)
    }
}
