@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.AuditType
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.UPCOMING_EXAM
import pk.edu.ghsc.erp.data.attendanceStats
import pk.edu.ghsc.erp.data.buildDateSheet
import pk.edu.ghsc.erp.data.gpaOf
import pk.edu.ghsc.erp.data.gradeLetter
import pk.edu.ghsc.erp.data.marksFor
import pk.edu.ghsc.erp.data.percentOf
import pk.edu.ghsc.erp.data.positionInClass
import pk.edu.ghsc.erp.data.recentAttendance
import pk.edu.ghsc.erp.data.remarkFor
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.attTone
import pk.edu.ghsc.erp.ui.components.HBarChart
import pk.edu.ghsc.erp.ui.components.ProgressRing
import pk.edu.ghsc.erp.ui.components.TrendLine
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.rememberFocusStudent
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.ui.theme.toneColors
import pk.edu.ghsc.erp.util.fmtDateTime
import pk.edu.ghsc.erp.util.fmtLongDate
import java.time.format.DateTimeFormatter
import java.time.LocalDate

/** Child 360° overview. The active child is chosen with the switcher in the top bar. */
@Composable
fun ParentHomeScreen(vm: AppViewModel) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("No linked child found for this account.")
        return
    }
    val repo = vm.repo
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val marks by repo.marks.collectAsStateWithLifecycle()
    val students by repo.students.collectAsStateWithLifecycle()
    val audit by repo.audit.collectAsStateWithLifecycle()
    val teachers by repo.teachers.collectAsStateWithLifecycle()

    val today = attendance[s.id]
    val stats = remember(s.id, today) { attendanceStats(s.id, today) }
    val recent = remember(s.id, today) { recentAttendance(s.id, today, 10).reversed() }
    val dateSheet = remember(s.grade) { buildDateSheet(s.grade) }
    val midMarks = remember(marks, s) { marksFor(marks, s, Term.MID) }
    val firstMarks = remember(marks, s) { marksFor(marks, s, Term.FIRST) }
    val midPct = percentOf(midMarks)
    val firstPct = percentOf(firstMarks)
    val position = remember(marks, students, s) { positionInClass(marks, s, students, Term.MID) }
    val wa = remember(audit, s.id) { audit.filter { it.type == AuditType.WHATSAPP && it.studentId == s.id }.sortedByDescending { it.time }.take(6) }
    val classTeacher = remember(teachers, s) { (0..7).firstNotNullOfOrNull { repo.teacherOfSection(s.sectionKey, it) } }
    val best = midMarks.maxByOrNull { it.pct }
    val weakest = midMarks.minByOrNull { it.pct }
    val green = toneColors(Tone.Emerald).fg
    val amber = toneColors(Tone.Amber).fg
    val dayFmt = remember { DateTimeFormatter.ofPattern("d") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(s.name, diameter = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${s.classLabel} · Roll ${s.rollNo} · ${s.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ---- live attendance
        item {
            AppCard {
                SectionTitle("Attendance today", ur = "آج کی حاضری")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(stats.pct / 100f, 84.dp, 9.dp, if (stats.pct >= 85) green else amber, MaterialTheme.colorScheme.surfaceVariant) {
                        Text("${stats.pct}%", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusChip(today?.label ?: "Not marked yet", if (today == null) Tone.Slate else attTone(today))
                        Text("${stats.absent} absent · ${stats.late} late · ${stats.excused} excused this term", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Last 10 school days", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    recent.forEach { (d, st) ->
                        val c = if (st == null) toneColors(Tone.Slate).bg else toneColors(attTone(st)).fg
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(c))
                            Text(d.format(dayFmt), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // ---- next exam / date sheet
        item {
            AppCard {
                SectionTitle("Next exam · date sheet", ur = "ڈیٹ شیٹ")
                Spacer(Modifier.height(4.dp))
                Text(UPCOMING_EXAM, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                val first = dateSheet.firstOrNull()
                if (first != null) {
                    Text("First paper: ${first.subject}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("${fmtLongDate(first.date)} · ${first.time}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                dateSheet.forEach {
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(it.subject, Modifier.weight(1f), fontSize = 12.sp)
                        Text(it.date.format(DateTimeFormatter.ofPattern("EEE d MMM")), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("The hall ticket is available in the child's Student portal and from the school office.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ---- free government services
        item {
            AppCard {
                SectionTitle("Free education status", ur = "مفت تعلیم")
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Free Punjab Textbook Board books", Modifier.weight(1f), fontSize = 13.sp)
                    StatusChip(if (s.textbookIssued) "Issued" else "Pending", if (s.textbookIssued) Tone.Emerald else Tone.Amber)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("NADRA B-Form", Modifier.weight(1f), fontSize = 13.sp)
                    StatusChip(s.bForm, Tone.Indigo)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("PEEF merit stipend", Modifier.weight(1f), fontSize = 13.sp)
                    StatusChip(if (s.peefEligible) "Eligible" else "Not eligible", if (s.peefEligible) Tone.Emerald else Tone.Slate)
                }
                if (!s.textbookIssued) {
                    Text("Textbooks can be collected free of charge from the school store.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ---- exam progress
        item {
            AppCard {
                SectionTitle("Exam progress", ur = "امتحانی کارکردگی")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$midPct%", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    StatusChip("Grade ${gradeLetter(midPct)}", if (midPct >= 60) Tone.Emerald else if (midPct >= 40) Tone.Amber else Tone.Rose)
                    StatusChip("GPA ${"%.2f".format(gpaOf(midPct))}", Tone.Indigo)
                    StatusChip("Position $position", Tone.Sky)
                }
                Spacer(Modifier.height(8.dp))
                TrendLine(listOf(firstPct, midPct), listOf("First Term", "Mid-Term"), MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Text("Mid-Term, subject by subject", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                HBarChart(midMarks.map { it.subject to it.pct }, MaterialTheme.colorScheme.primary)
            }
        }

        // ---- teacher remarks
        item {
            AppCard {
                SectionTitle("Teacher remarks", ur = "اساتذہ کے ریمارکس")
                Spacer(Modifier.height(6.dp))
                Text(remarkFor(midPct), fontSize = 13.sp)
                if (best != null && weakest != null && best.subject != weakest.subject) {
                    Spacer(Modifier.height(4.dp))
                    Text("Strongest subject: ${best.subject} (${best.pct}%).", fontSize = 12.sp, color = green)
                    Text("Needs more attention: ${weakest.subject} (${weakest.pct}%).", fontSize = 12.sp, color = if (weakest.pct < 50) toneColors(Tone.Rose).fg else amber)
                }
                if (classTeacher != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("— ${classTeacher.name}, ${s.classLabel}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ---- WhatsApp alert history
        item {
            AppCard {
                SectionTitle("WhatsApp alert history", ur = "واٹس ایپ الرٹس")
                Spacer(Modifier.height(6.dp))
                if (wa.isEmpty()) {
                    Text("No absence alerts have been sent to your WhatsApp number.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                wa.forEach {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text(it.text, fontSize = 13.sp)
                        Text("${fmtDateTime(it.time)} · by ${it.actor}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { vm.go("results") }) { Text("Open mark sheet") }
                TextButton(onClick = { vm.go("requests") }) { Text("Requests & help desk") }
            }
        }
    }
}
