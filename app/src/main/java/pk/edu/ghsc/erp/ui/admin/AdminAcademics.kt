@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.admin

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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.ACTIVITY_GAMES
import pk.edu.ghsc.erp.data.ACTIVITY_LIBRARY
import pk.edu.ghsc.erp.data.Circular
import pk.edu.ghsc.erp.data.Complaint
import pk.edu.ghsc.erp.data.DAYS
import pk.edu.ghsc.erp.data.TicketStatus
import pk.edu.ghsc.erp.data.periodLabel
import pk.edu.ghsc.erp.data.secKey
import pk.edu.ghsc.erp.data.subjectsFor
import pk.edu.ghsc.erp.data.ttKey
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.ConfirmDialog
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.FormDialog
import pk.edu.ghsc.erp.ui.components.InfoDialog
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.rememberFilePicker
import pk.edu.ghsc.erp.ui.components.ticketTone
import pk.edu.ghsc.erp.ui.shared.CalendarList
import pk.edu.ghsc.erp.ui.shared.CircularCard
import pk.edu.ghsc.erp.ui.shared.TimetableGrid
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.Platform
import pk.edu.ghsc.erp.util.fmtIso
import pk.edu.ghsc.erp.util.parseIso
import java.time.LocalDate

@Composable
fun AdminAcademicsScreen(vm: AppViewModel, initialTab: Int) {
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Academics & Help Desk", "تعلیمی امور و شکایات")
        }
        AppTabs(
            listOf("Timetable" to "ٹائم ٹیبل", "Calendar" to "کیلنڈر", "Downloads" to "ڈاؤن لوڈ", "Complaints" to "شکایات"),
            tab
        ) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> TimetableTab(vm)
                1 -> CalendarTab(vm)
                2 -> DownloadsTab(vm)
                else -> ComplaintsTab(vm)
            }
        }
    }
}

// ------------------------------------------------------------------------- master timetable builder
@Composable
private fun TimetableTab(vm: AppViewModel) {
    val repo = vm.repo
    val tt by repo.timetable.collectAsStateWithLifecycle()
    val teachers by repo.teachers.collectAsStateWithLifecycle()
    var grade by remember { mutableStateOf(10) }
    var section by remember { mutableStateOf('A') }
    var edit by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var report by remember { mutableStateOf<List<String>?>(null) }
    val byId = remember(teachers) { teachers.associateBy { it.id } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                DropdownField("Grade", (1..12).toList(), grade, { "Grade $it" }, { grade = it }, Modifier.weight(1f))
                DropdownField("Section", listOf('A', 'B', 'C', 'D'), section, { "Section $it" }, { section = it }, Modifier.weight(1f))
            }
        }
        item {
            Text(
                "Class $grade-$section · tap any period to change its subject or teacher. A teacher who is already teaching another section in the same period is rejected.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            TimetableGrid(
                cell = { d, p ->
                    tt[ttKey(grade, section, d, p)]?.let { e -> e.subject to (e.teacherId?.let { id -> byId[id]?.name } ?: "") }
                },
                onCellClick = { d, p -> edit = d to p }
            )
        }
        item {
            OutlinedButton(onClick = { report = repo.findConflicts() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.FactCheck, null)
                Spacer(Modifier.width(6.dp))
                Text("Scan whole school for teacher clashes")
            }
        }
    }

    val e = edit
    if (e != null) CellEditor(vm, grade, section, e.first, e.second) { edit = null }
    val r = report
    if (r != null) {
        InfoDialog(
            "Timetable conflict scan",
            if (r.isEmpty()) "No clashes found. ${tt.size} periods across 48 sections were checked and no teacher is booked twice in the same period."
            else "${r.size} clash(es) found:\n\n" + r.take(8).joinToString("\n\n") + if (r.size > 8) "\n\n…and ${r.size - 8} more." else ""
        ) { report = null }
    }
}

@Composable
private fun CellEditor(vm: AppViewModel, grade: Int, section: Char, day: Int, period: Int, onClose: () -> Unit) {
    val repo = vm.repo
    val toast = LocalToast.current
    val tt by repo.timetable.collectAsStateWithLifecycle()
    val teachers by repo.teachers.collectAsStateWithLifecycle()
    val current = tt[ttKey(grade, section, day, period)]
    val baseSubjects = remember(grade) { subjectsFor(grade) }
    val subjects = remember(grade) { baseSubjects + listOf(ACTIVITY_LIBRARY, ACTIVITY_GAMES) }
    val key = secKey(grade, section)

    fun regularTeacher(subject: String): String? {
        val slot = baseSubjects.indexOf(subject)
        return if (slot < 0) null else repo.teacherOfSection(key, slot)?.id
    }

    var subject by remember { mutableStateOf(current?.subject ?: subjects.first()) }
    var teacher by remember { mutableStateOf(if (current != null) current.teacherId else regularTeacher(subjects.first())) }
    val isActivity = subject == ACTIVITY_LIBRARY || subject == ACTIVITY_GAMES
    val candidates = remember(subject, teachers) { teachers.filter { it.subject == subject } }
    val clash = if (isActivity) null else repo.checkTeacherConflict(grade, section, day, period, teacher)

    FormDialog(
        title = "Class $grade-$section · ${DAYS[day]}",
        onDismiss = onClose,
        onConfirm = {
            val err = repo.setTimetableEntry(grade, section, day, period, subject, if (isActivity) null else teacher)
            if (err == null) {
                toast("Saved: $subject, ${DAYS[day]} P${period + 1}")
                onClose()
            } else toast(err)
        },
        confirmText = "Save period",
        confirmEnabled = clash == null
    ) {
        Text(periodLabel(period), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DropdownField("Subject", subjects, subject, { it }, {
            subject = it
            teacher = if (it == ACTIVITY_LIBRARY || it == ACTIVITY_GAMES) null else regularTeacher(it)
        })
        if (!isActivity) {
            DropdownField(
                "Teacher",
                listOf<String?>(null) + candidates.map { it.id },
                teacher,
                { id -> if (id == null) "— none —" else (teachers.firstOrNull { it.id == id }?.let { "${it.name} (${it.id})" } ?: id) },
                { teacher = it }
            )
            if (clash != null) Text("⚠ $clash", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            else Text("✓ No clash — this teacher is free in this period.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text("Activity periods need no teacher.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ------------------------------------------------------------------------- academic calendar
@Composable
private fun CalendarTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val events by repo.events.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Add calendar event")
            }
        }
        item { CalendarList(events) }
    }

    if (add) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
        var type by remember { mutableStateOf("Event") }
        val parsed = parseIso(date)
        FormDialog(
            title = "New calendar event",
            onDismiss = { add = false },
            onConfirm = {
                if (parsed != null) {
                    repo.addEvent(parsed, title, type)
                    add = false
                    toast("Event added — visible in every portal")
                }
            },
            confirmText = "Add",
            confirmEnabled = title.isNotBlank() && parsed != null
        ) {
            AppField(title, { title = it }, "Event title")
            AppField(date, { date = it }, "Date (yyyy-MM-dd)", keyboard = KeyboardType.Number, isError = parsed == null)
            DropdownField("Type", listOf("Event", "Exam", "Holiday", "PTM"), type, { it }, { type = it })
        }
    }
}

// ------------------------------------------------------------------------- download center / circular publisher
private val CIRCULAR_CATEGORIES = listOf("Notice", "Exam", "Textbooks", "Scholarship", "Guidelines", "Event", "Class Material")
private val AUDIENCES = listOf("ALL", "STUDENTS", "PARENTS", "TEACHERS")

private fun audienceLabel(a: String) = when (a) {
    "ALL" -> "Everyone"
    "STUDENTS" -> "Students"
    "PARENTS" -> "Parents"
    else -> "Teachers"
}

@Composable
private fun DownloadsTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val ctx = LocalContext.current
    val circulars by repo.circulars.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("All") }
    var toDelete by remember { mutableStateOf<Circular?>(null) }
    var fileName by remember { mutableStateOf("") }
    var fileKb by remember { mutableStateOf(0) }
    val pick = rememberFilePicker { uri ->
        fileName = Platform.displayName(ctx, uri)
        fileKb = Platform.fileSizeKb(ctx, uri)
        toast("Attached $fileName")
    }
    val cats = remember(circulars) { listOf("All") + circulars.map { it.category }.distinct() }
    val shownFilter = if (filter in cats) filter else "All"
    val list = remember(circulars, shownFilter) { circulars.filter { shownFilter == "All" || it.category == shownFilter } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(onClick = { fileName = ""; fileKb = 0; add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Publish circular / document")
            }
        }
        item { SelectChips(cats, shownFilter, { it }, { filter = it }) }
        item { Text("${list.size} documents published", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (list.isEmpty()) item { EmptyState("Nothing published in this category.") }
        items(list, key = { it.id }) { c -> CircularCard(c, onDelete = { toDelete = c }) }
    }

    if (add) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(CIRCULAR_CATEGORIES.first()) }
        var audience by remember { mutableStateOf("ALL") }
        var grade by remember { mutableStateOf(0) }
        FormDialog(
            title = "Publish to Download Center",
            onDismiss = { add = false },
            onConfirm = {
                val slug = title.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40).ifEmpty { "circular" }
                repo.publishCircular(
                    Circular(
                        repo.newId("CIR"), title.trim(), category, body.trim(), LocalDate.now().toString(), audience,
                        if (grade == 0) null else grade, null,
                        fileName.ifBlank { "$slug.pdf" }, if (fileKb > 0) fileKb else 1, "Principal Office", null
                    )
                )
                add = false
                toast("Published to ${audienceLabel(audience)} — available in their Download Center now")
            },
            confirmText = "Publish",
            confirmEnabled = title.isNotBlank() && body.isNotBlank()
        ) {
            AppField(title, { title = it }, "Title")
            AppField(body, { body = it }, "Message / contents", singleLine = false, minLines = 3)
            DropdownField("Category", CIRCULAR_CATEGORIES, category, { it }, { category = it })
            DropdownField("Audience", AUDIENCES, audience, { audienceLabel(it) }, { audience = it })
            DropdownField("Grade", (0..12).toList(), grade, { if (it == 0) "Whole school" else "Grade $it only" }, { grade = it })
            OutlinedButton(onClick = pick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.AttachFile, null)
                Spacer(Modifier.width(6.dp))
                Text(if (fileName.isBlank()) "Attach a file (optional)" else "$fileName · $fileKb KB")
            }
        }
    }
    val d = toDelete
    if (d != null) {
        ConfirmDialog(
            "Remove document?", "\"${d.title}\" will disappear from every Download Center.", "Remove",
            onConfirm = { repo.deleteCircular(d.id); toDelete = null; toast("Document removed") },
            onDismiss = { toDelete = null }
        )
    }
}

// ------------------------------------------------------------------------- complaint & helpdesk queue
@Composable
private fun ComplaintsTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val complaints by repo.complaints.collectAsStateWithLifecycle()
    val studentMap by repo.studentMap.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<TicketStatus?>(null) }
    var respond by remember { mutableStateOf<Complaint?>(null) }
    val list = remember(complaints, filter) {
        complaints.filter { filter == null || it.status == filter }
            .sortedWith(compareBy<Complaint> { it.status.ordinal }.thenByDescending { it.date })
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TicketStatus.values().forEach { st ->
                    StatusChip("${st.label} ${complaints.count { it.status == st }}", ticketTone(st))
                }
            }
        }
        item {
            SelectChips<TicketStatus?>(listOf<TicketStatus?>(null) + TicketStatus.values().toList(), filter, { it?.label ?: "All" }, { filter = it })
        }
        if (list.isEmpty()) item { EmptyState("No complaints in this view.") }
        items(list, key = { it.id }) { c ->
            val s = studentMap[c.studentId]
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.subject, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${c.parentName} · ${s?.name ?: c.studentId}${if (s != null) " (${s.classLabel})" else ""} · ${fmtIso(c.date)}",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusChip(c.status.label, ticketTone(c.status))
                }
                Spacer(Modifier.height(6.dp))
                Text(c.body, fontSize = 13.sp)
                if (c.response.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("School response", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(c.response, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                if (c.status != TicketStatus.RESOLVED) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (c.status == TicketStatus.PENDING) {
                            OutlinedButton(onClick = {
                                repo.updateComplaint(c.id, TicketStatus.IN_REVIEW, "")
                                toast("Moved to In Review")
                            }) { Text("Start review") }
                        }
                        Button(onClick = { respond = c }) { Text("Respond") }
                    }
                }
            }
        }
    }

    val r = respond
    if (r != null) {
        var text by remember { mutableStateOf(r.response) }
        var resolve by remember { mutableStateOf(true) }
        FormDialog(
            title = "Respond to parent",
            onDismiss = { respond = null },
            onConfirm = {
                repo.updateComplaint(r.id, if (resolve) TicketStatus.RESOLVED else TicketStatus.IN_REVIEW, text)
                respond = null
                toast(if (resolve) "Complaint resolved — parent can see the response" else "Response sent, ticket stays In Review")
            },
            confirmText = "Send",
            confirmEnabled = text.isNotBlank()
        ) {
            Text(r.subject, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            AppField(text, { text = it }, "Your response", singleLine = false, minLines = 3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = resolve, onCheckedChange = { resolve = it })
                Text("Mark as Resolved", fontSize = 13.sp)
            }
        }
    }
}
