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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import pk.edu.ghsc.erp.data.Circular
import pk.edu.ghsc.erp.data.ParentMessage
import pk.edu.ghsc.erp.data.ReqStatus
import pk.edu.ghsc.erp.data.Role
import pk.edu.ghsc.erp.data.Teacher
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.ConfirmDialog
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.FormDialog
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SearchBox
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.attTone
import pk.edu.ghsc.erp.ui.components.reqTone
import pk.edu.ghsc.erp.ui.components.rememberFilePicker
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.CircularCard
import pk.edu.ghsc.erp.ui.shared.StudentProfileSheet
import pk.edu.ghsc.erp.ui.shared.TimetableGrid
import pk.edu.ghsc.erp.ui.shared.periodAt
import pk.edu.ghsc.erp.ui.shared.rememberTeacher
import pk.edu.ghsc.erp.ui.shared.rememberTeacherStudents
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.Platform
import pk.edu.ghsc.erp.util.fmtDate
import pk.edu.ghsc.erp.util.fmtIso
import java.time.LocalDate
import java.time.LocalTime

// ------------------------------------------------------------------------- assigned student profiles
@Composable
fun TeacherStudentsScreen(vm: AppViewModel) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    val repo = vm.repo
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val fullAccess by repo.teacherFullAccess.collectAsStateWithLifecycle()
    val mine = rememberTeacherStudents(vm, t)
    var sec by remember { mutableStateOf("All") }
    var q by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }

    val list = remember(mine, sec, q) {
        val term = q.trim().lowercase()
        mine.filter {
            (sec == "All" || it.sectionKey == sec) &&
                (term.isEmpty() || it.name.lowercase().contains(term) || it.rollNo.startsWith(term) || it.id.lowercase().contains(term))
        }.sortedWith(compareBy({ it.grade }, { it.section }, { it.classRoll }))
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { ModuleHeader("My Students", "میرے طلباء", sub = "${mine.size} students in ${t.sections.size} sections") }
        if (!fullAccess) item { StatusChip("Privacy mode: parent phone and B-Form numbers are masked", Tone.Amber) }
        item { SearchBox(q, { q = it }, "Search name, Roll # or STU- ID") }
        item { SelectChips(listOf("All") + t.sections, sec, { if (it == "All") "All sections" else "Class $it" }, { sec = it }) }
        item { Text("${list.size} shown", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (list.isEmpty()) item { EmptyState("No student matches.") }
        items(list, key = { it.id }) { s ->
            val a = attendance[s.id]
            AppCard(onClick = { open = s.id }, padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.name, diameter = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("${s.classLabel} · Roll ${s.rollNo}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(a?.label ?: "Not marked", if (a == null) Tone.Slate else attTone(a))
                }
            }
        }
    }
    val id = open
    if (id != null) StudentProfileSheet(vm, id, Role.TEACHER) { open = null }
}

// ------------------------------------------------------------------------- my timetable
@Composable
fun TeacherTimetableScreen(vm: AppViewModel) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    val tt by vm.repo.timetable.collectAsStateWithLifecycle()
    val slots = remember(tt, t.id) { teacherSlots(tt, t.id) }
    val grid = remember(slots) { slots.associateBy { it.day * 100 + it.period } }
    val now = LocalTime.now()
    val dayIdx = LocalDate.now().dayOfWeek.value - 1
    val period = periodAt(now.hour * 60 + now.minute)
    val total = 6 * 8

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModuleHeader("My Timetable", "میرا ٹائم ٹیبل")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip("${slots.size} periods / week", Tone.Indigo)
            StatusChip("${total - slots.size} free", Tone.Emerald)
        }
        TimetableGrid(
            cell = { d, p -> grid[d * 100 + p]?.let { "Class ${it.cls}" to it.subject } },
            highlightDay = dayIdx.takeIf { it in 0..5 },
            highlightPeriod = period
        )
        Text(
            "Your timetable is read from the Principal's master timetable, which blocks any double-booking of a teacher.",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ------------------------------------------------------------------------- LMS download center uploader
@Composable
fun TeacherDownloadsScreen(vm: AppViewModel) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    val repo = vm.repo
    val toast = LocalToast.current
    val ctx = LocalContext.current
    val circulars by repo.circulars.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Circular?>(null) }
    var fileName by remember { mutableStateOf("") }
    var fileKb by remember { mutableStateOf(0) }
    val pick = rememberFilePicker { uri ->
        fileName = Platform.displayName(ctx, uri)
        fileKb = Platform.fileSizeKb(ctx, uri)
        toast("Attached $fileName")
    }
    val mine = remember(circulars, t.id) { circulars.filter { it.teacherId == t.id } }
    val school = remember(circulars) { circulars.filter { it.teacherId == null && (it.audience == "ALL" || it.audience == "TEACHERS") } }
    val targets = remember(t) { targetsForUpload(t) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ModuleHeader("Download Center", "ڈاؤن لوڈ سینٹر") }
        item {
            Button(onClick = { fileName = ""; fileKb = 0; add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.CloudUpload, null)
                Spacer(Modifier.width(6.dp))
                Text("Upload class material")
            }
        }
        item { SectionTitle("Uploaded by you (${mine.size})", ur = "میری اپ لوڈز") }
        if (mine.isEmpty()) item { EmptyState("Notes, worksheets and past papers you upload go straight to your students.") }
        items(mine, key = { it.id }) { c -> CircularCard(c, onDelete = { toDelete = c }) }
        item { SectionTitle("School circulars", ur = "سکول سرکلر") }
        if (school.isEmpty()) item { EmptyState("No circulars.") }
        items(school, key = { "s-" + it.id }) { c -> CircularCard(c) }
    }

    if (add) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var target by remember { mutableStateOf(targets.first()) }
        FormDialog(
            title = "Upload class material",
            onDismiss = { add = false },
            onConfirm = {
                val slug = title.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40).ifEmpty { "material" }
                repo.publishCircular(
                    Circular(
                        repo.newId("CIR"), title.trim(), "Class Material", note.trim(), LocalDate.now().toString(), "STUDENTS",
                        target.first, target.second, fileName.ifBlank { "$slug.pdf" }, if (fileKb > 0) fileKb else 1, t.name, t.id
                    )
                )
                add = false
                toast("Uploaded for ${targetLabel(target)} — visible in their Download Center")
            },
            confirmText = "Upload",
            confirmEnabled = title.isNotBlank() && note.isNotBlank()
        ) {
            AppField(title, { title = it }, "Title")
            AppField(note, { note = it }, "Description / instructions", singleLine = false, minLines = 3)
            DropdownField("For", targets, target, { targetLabel(it) }, { target = it })
            OutlinedButton(onClick = pick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.AttachFile, null)
                Spacer(Modifier.width(6.dp))
                Text(if (fileName.isBlank()) "Choose a file" else "$fileName · $fileKb KB")
            }
            Text(
                "Demo build: the file name and size are recorded and the description is what students download. File contents are not uploaded to a server.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    val d = toDelete
    if (d != null) {
        ConfirmDialog(
            "Remove upload?", "\"${d.title}\" will disappear from your students' Download Center.", "Remove",
            onConfirm = { repo.deleteCircular(d.id); toDelete = null; toast("Upload removed") },
            onDismiss = { toDelete = null }
        )
    }
}

private fun targetsForUpload(t: Teacher): List<Pair<Int, Char?>> {
    val secs = t.sections.mapNotNull {
        val g = it.substringBefore('-').toIntOrNull()
        val c = it.substringAfter('-', "").firstOrNull()
        if (g != null && c != null) g to (c as Char?) else null
    }
    val grades = secs.map { it.first }.distinct().map { it to (null as Char?) }
    return secs + grades
}

private fun targetLabel(p: Pair<Int, Char?>) = if (p.second == null) "Grade ${p.first} (all sections)" else "Class ${p.first}-${p.second}"

// ------------------------------------------------------------------------- parent inbox, student leave, PTM
@Composable
fun TeacherInboxScreen(vm: AppViewModel, initialTab: Int) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Parent Inbox", "والدین کا ان باکس")
        }
        AppTabs(listOf("Messages" to "پیغامات", "Student Leave" to "رخصت", "PTM Bookings" to "ملاقات"), tab) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> MessagesTab(vm, t)
                1 -> LeaveTab(vm, t)
                else -> PtmTab(vm, t)
            }
        }
    }
}

@Composable
private fun MessagesTab(vm: AppViewModel, t: Teacher) {
    val repo = vm.repo
    val toast = LocalToast.current
    val messages by repo.messages.collectAsStateWithLifecycle()
    val studentMap by repo.studentMap.collectAsStateWithLifecycle()
    var reply by remember { mutableStateOf<ParentMessage?>(null) }
    val mine = remember(messages, t.id) { messages.filter { it.teacherId == t.id }.sortedBy { if (it.reply == null) 0 else 1 } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("${mine.count { it.reply == null }} awaiting your reply", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (mine.isEmpty()) item { EmptyState("No messages from parents yet.") }
        items(mine, key = { it.id }) { m ->
            val s = studentMap[m.studentId]
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.subject, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${m.parentName} · parent of ${s?.name ?: m.studentId}${if (s != null) " (${s.classLabel})" else ""}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(if (m.reply == null) "Needs reply" else "Replied", if (m.reply == null) Tone.Amber else Tone.Emerald)
                }
                Spacer(Modifier.height(6.dp))
                Text(m.body, fontSize = 13.sp)
                val r = m.reply
                if (r != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Your reply", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(r, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                } else {
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = { reply = m }) { Text("Reply") }
                }
            }
        }
    }

    val m = reply
    if (m != null) {
        var text by remember { mutableStateOf("") }
        FormDialog(
            title = "Reply to ${m.parentName}",
            onDismiss = { reply = null },
            onConfirm = {
                repo.replyMessage(m.id, text)
                reply = null
                toast("Reply sent — the parent is notified")
            },
            confirmText = "Send reply",
            confirmEnabled = text.isNotBlank()
        ) {
            Text(m.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppField(text, { text = it }, "Your reply", singleLine = false, minLines = 3)
        }
    }
}

@Composable
private fun LeaveTab(vm: AppViewModel, t: Teacher) {
    val repo = vm.repo
    val toast = LocalToast.current
    val leaves by repo.studentLeaves.collectAsStateWithLifecycle()
    val studentMap by repo.studentMap.collectAsStateWithLifecycle()
    // strict scoping: only leave applications of students in this teacher's sections
    val mine = remember(leaves, studentMap, t) {
        leaves.filter { studentMap[it.studentId]?.sectionKey in t.sections }
            .sortedWith(compareBy<pk.edu.ghsc.erp.data.StudentLeave> { if (it.status == ReqStatus.PENDING) 0 else 1 }.thenByDescending { it.submittedOn })
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("${mine.count { it.status == ReqStatus.PENDING }} pending applications from your sections", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (mine.isEmpty()) item { EmptyState("No student leave applications.") }
        items(mine, key = { it.id }) { l ->
            val s = studentMap[l.studentId]
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s?.name ?: l.studentId, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${s?.classLabel ?: ""} · ${fmtIso(l.from)} → ${fmtIso(l.to)}", fontSize = 12.sp)
                    }
                    StatusChip(l.status.label, reqTone(l.status))
                }
                Text(l.reason, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (l.status == ReqStatus.PENDING) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { repo.decideStudentLeave(l.id, true); toast("Leave approved for ${s?.name ?: "student"}") }) { Text("Approve") }
                        OutlinedButton(onClick = { repo.decideStudentLeave(l.id, false); toast("Leave declined") }) { Text("Decline") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PtmTab(vm: AppViewModel, t: Teacher) {
    val repo = vm.repo
    val toast = LocalToast.current
    val slots by repo.ptm.collectAsStateWithLifecycle()
    val studentMap by repo.studentMap.collectAsStateWithLifecycle()
    var cancel by remember { mutableStateOf<String?>(null) }
    val mine = remember(slots, t.id) { slots.filter { it.teacherId == t.id }.sortedWith(compareBy({ it.date }, { it.time })) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(
                "${mine.count { it.bookedStudentId != null }} booked · ${mine.count { it.bookedStudentId == null }} open",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (mine.isEmpty()) item { EmptyState("No PTM slots are scheduled for you.") }
        items(mine, key = { it.id }) { s ->
            val st = s.bookedStudentId?.let { studentMap[it] }
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${fmtDate(s.date)} · ${s.time}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (s.bookedStudentId == null) "Open slot" else "Parent of ${st?.name ?: s.bookedStudentId}${if (st != null) " (${st.classLabel})" else ""}",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (s.bookedStudentId == null) StatusChip("Open", Tone.Slate)
                    else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusChip("Booked", Tone.Emerald)
                        OutlinedButton(onClick = { cancel = s.id }) { Text("Cancel") }
                    }
                }
            }
        }
    }
    val c = cancel
    if (c != null) {
        ConfirmDialog(
            "Cancel this booking?", "The slot becomes available for other parents to book.", "Cancel booking",
            onConfirm = { repo.cancelPtm(c); cancel = null; toast("Booking cancelled — slot is open again") },
            onDismiss = { cancel = null }
        )
    }
}
