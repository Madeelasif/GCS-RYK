@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.teacher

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.AttStatus
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.ProgressBar
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.attTone
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.rememberTeacher
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.ui.theme.toneColors
import pk.edu.ghsc.erp.util.Platform
import pk.edu.ghsc.erp.util.fmtClock
import pk.edu.ghsc.erp.util.fmtIso
import pk.edu.ghsc.erp.util.fmtPhone
import pk.edu.ghsc.erp.util.renderWaTemplate
import java.time.LocalDate

// ------------------------------------------------------------------------- one-tap smart attendance
@Composable
fun TeacherAttendanceScreen(vm: AppViewModel) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    val repo = vm.repo
    val ctx = LocalContext.current
    val toast = LocalToast.current
    val students by repo.students.collectAsStateWithLifecycle()
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val parents by repo.parents.collectAsStateWithLifecycle()
    val template by repo.waTemplate.collectAsStateWithLifecycle()

    var sec by remember { mutableStateOf(t.sections.firstOrNull() ?: "") }
    var submitted by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var queue by remember { mutableStateOf<List<Student>?>(null) }
    var idx by remember { mutableStateOf(0) }
    var sent by remember { mutableStateOf(0) }

    // strict scoping: only students of the teacher's own sections can ever appear here
    val roster = remember(students, sec, t) {
        if (sec !in t.sections) emptyList()
        else students.filter { it.sectionKey == sec && it.active }.sortedBy { it.classRoll }
    }
    val counts = remember(roster, attendance) {
        val c = IntArray(AttStatus.values().size)
        var unmarked = 0
        for (s in roster) {
            val a = attendance[s.id]
            if (a == null) unmarked++ else c[a.ordinal]++
        }
        c to unmarked
    }
    val absent = remember(roster, attendance) { roster.filter { attendance[it.id] == AttStatus.ABSENT } }

    fun sendOne(s: Student): Boolean {
        val p = parents[s.parentId]
        if (p == null) {
            toast("No registered WhatsApp number for ${s.name}")
            return false
        }
        val ok = Platform.openWhatsApp(ctx, p.phone, renderWaTemplate(template, s, p, attendance[s.id] ?: AttStatus.ABSENT))
        if (ok) {
            repo.logWhatsApp(t.name, s)
            toast("WhatsApp opened for ${p.name}")
        } else toast("WhatsApp could not be opened on this device")
        return ok
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { ModuleHeader("Smart Attendance", "حاضری", sub = "Only your assigned sections are listed") }
        item { SelectChips(t.sections, sec, { "Class $it" }, { sec = it }) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AttStatus.values().forEach { StatusChip("${it.label} ${counts.first[it.ordinal]}", attTone(it)) }
            }
        }
        if (counts.second > 0) item { Text("${counts.second} not marked yet — unmarked students are saved as Present on submit.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    repo.setSectionAttendance(sec, AttStatus.PRESENT)
                    toast("All ${roster.size} students of Class $sec marked Present")
                }, modifier = Modifier.weight(1f), enabled = roster.isNotEmpty()) {
                    Icon(Icons.Filled.DoneAll, null)
                    Spacer(Modifier.width(4.dp))
                    Text("All present", fontSize = 13.sp)
                }
                Button(onClick = {
                    repo.submitAttendance(t.name, sec)
                    submitted = submitted + (sec to fmtClock(System.currentTimeMillis()))
                    toast("Attendance for Class $sec submitted — visible to the Principal, students and parents")
                }, modifier = Modifier.weight(1f), enabled = roster.isNotEmpty()) {
                    Icon(Icons.Filled.Send, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Submit", fontSize = 13.sp)
                }
            }
        }
        submitted[sec]?.let { at -> item { StatusChip("Submitted at $at", Tone.Emerald) } }
        item {
            Button(
                onClick = {
                    if (absent.isEmpty()) toast("Nobody is marked Absent in Class $sec")
                    else { queue = absent; idx = 0; sent = 0 }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Chat, null)
                Spacer(Modifier.width(6.dp))
                Text("Send WhatsApp to Absent (${absent.size})")
            }
        }
        if (roster.isEmpty()) item { EmptyState("No students found for this section.") }
        items(roster, key = { it.id }) { s ->
            val cur = attendance[s.id]
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.name, diameter = 36.dp, tone = if (cur == null) Tone.Slate else attTone(cur))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("Roll ${s.rollNo} · No. ${s.classRoll}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (cur == null) StatusChip("Not marked", Tone.Slate)
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AttStatus.values().forEach { st ->
                        val c = toneColors(attTone(st))
                        FilterChip(
                            selected = cur == st,
                            onClick = { repo.setAttendance(s.id, st) },
                            label = { Text(st.label, fontSize = 10.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.bg, selectedLabelColor = c.fg),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    val q = queue
    if (q != null) {
        val cur = q.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { queue = null },
            title = { Text("WhatsApp to absent parents", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProgressBar(idx.toFloat() / q.size, Tone.Emerald)
                    if (cur == null) {
                        Text("Finished. $sent of ${q.size} alerts were opened in WhatsApp and logged in the audit trail.")
                    } else {
                        val p = parents[cur.parentId]
                        Text("Parent ${idx + 1} of ${q.size}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${p?.name ?: "—"} · ${cur.name}", fontWeight = FontWeight.Medium)
                        Text(p?.let { fmtPhone(it.phone) } ?: "no registered number", fontSize = 12.sp)
                        Text(renderWaTemplate(template, cur, p, AttStatus.ABSENT), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Press send in WhatsApp, then return here for the next parent.", fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                if (cur != null) TextButton(onClick = { if (sendOne(cur)) sent++; idx++ }) { Text("Open WhatsApp") }
                else TextButton(onClick = { queue = null }) { Text("Done") }
            },
            dismissButton = {
                if (cur != null) Row {
                    TextButton(onClick = { idx++ }) { Text("Skip") }
                    TextButton(onClick = { queue = null; toast("Stopped after $sent alerts") }) { Text("Stop") }
                }
            }
        )
    }
}

// ------------------------------------------------------------------------- daily student diary
@Composable
fun TeacherDiaryScreen(vm: AppViewModel) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    val repo = vm.repo
    val toast = LocalToast.current
    val diary by repo.diary.collectAsStateWithLifecycle()
    var sec by remember { mutableStateOf(t.sections.firstOrNull() ?: "") }
    val today = LocalDate.now().toString()
    val grade = sec.substringBefore('-').toIntOrNull() ?: 0
    val section = sec.substringAfter('-', "A").firstOrNull() ?: 'A'

    val existing = remember(diary, sec, t.subject) {
        diary.firstOrNull { it.date == today && it.grade == grade && it.section == section && it.subject == t.subject }
    }
    var classwork by remember(sec, existing?.id) { mutableStateOf(existing?.classwork ?: "") }
    var homework by remember(sec, existing?.id) { mutableStateOf(existing?.homework ?: "") }
    val mine = remember(diary, t.id) { diary.filter { it.teacherId == t.id }.sortedByDescending { it.date }.take(12) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ModuleHeader("Daily Diary", "روزانہ ڈائری", sub = "Posts appear instantly in the Student and Parent portals") }
        item { SelectChips(t.sections, sec, { "Class $it" }, { sec = it }) }
        item {
            AppCard {
                SectionTitle("Today · ${fmtIso(today)}", ur = "آج")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(t.subject, Tone.Indigo)
                    Spacer(Modifier.width(8.dp))
                    StatusChip("Class $sec", Tone.Slate)
                    if (existing != null) {
                        Spacer(Modifier.width(8.dp))
                        StatusChip("Already posted — editing", Tone.Amber)
                    }
                }
                Spacer(Modifier.height(10.dp))
                AppField(classwork, { classwork = it }, "Classwork covered", singleLine = false, minLines = 3)
                Spacer(Modifier.height(8.dp))
                AppField(homework, { homework = it }, "Homework assigned", singleLine = false, minLines = 3)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        repo.postDiary(t, grade, section, t.subject, classwork, homework)
                        toast("Diary posted to Class $sec — students and parents can see it now")
                    },
                    enabled = classwork.isNotBlank() && homework.isNotBlank() && grade != 0,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (existing != null) "Update diary for Class $sec" else "Post diary to Class $sec") }
            }
        }
        item { SectionTitle("Your recent entries", ur = "حالیہ اندراجات") }
        if (mine.isEmpty()) item { EmptyState("You have not posted any diary entries yet.") }
        items(mine, key = { it.id }) { e ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip("Class ${e.grade}-${e.section}", Tone.Slate)
                    Spacer(Modifier.width(6.dp))
                    StatusChip(e.subject, Tone.Indigo)
                    Spacer(Modifier.weight(1f))
                    Text(fmtIso(e.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                Text("Classwork: ${e.classwork}", fontSize = 12.sp)
                Text("Homework: ${e.homework}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
