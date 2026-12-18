@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.parent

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
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.CertType
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.Teacher
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.marksFor
import pk.edu.ghsc.erp.data.percentOf
import pk.edu.ghsc.erp.data.remarkFor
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
import pk.edu.ghsc.erp.ui.components.reqTone
import pk.edu.ghsc.erp.ui.components.ticketTone
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.CircularCard
import pk.edu.ghsc.erp.ui.shared.DiaryFeed
import pk.edu.ghsc.erp.ui.shared.HtmlPreviewDialog
import pk.edu.ghsc.erp.ui.shared.LibraryList
import pk.edu.ghsc.erp.ui.shared.MarkSheetView
import pk.edu.ghsc.erp.ui.shared.certHtml
import pk.edu.ghsc.erp.ui.shared.draftSerial
import pk.edu.ghsc.erp.ui.shared.rememberFocusStudent
import pk.edu.ghsc.erp.ui.shared.rememberPrinter
import pk.edu.ghsc.erp.ui.shared.visibleCirculars
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.fmtDate
import pk.edu.ghsc.erp.util.fmtIso
import pk.edu.ghsc.erp.util.parseIso
import java.time.LocalDate

@Composable
private fun ParentFrame(title: String, titleUr: String, tabs: List<Pair<String, String>>, initialTab: Int, body: @Composable (Int) -> Unit) {
    var tab by remember { mutableStateOf(initialTab.coerceIn(0, tabs.size - 1)) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) { ModuleHeader(title, titleUr) }
        AppTabs(tabs, tab) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) { body(tab) }
    }
}

// ------------------------------------------------------------------------- daily diary & library
@Composable
fun ParentDiaryScreen(vm: AppViewModel, initialTab: Int) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("No linked child found for this account.")
        return
    }
    ParentFrame("Diary & Library", "ڈائری و لائبریری", listOf("Daily Diary" to "ڈائری", "Library" to "لائبریری"), initialTab) { tab ->
        if (tab == 0) DiaryTab(vm, s) else LibraryTab(vm, s)
    }
}

@Composable
private fun DiaryTab(vm: AppViewModel, s: Student) {
    val diary by vm.repo.diary.collectAsStateWithLifecycle()
    var range by remember { mutableStateOf("Last 7 days") }
    val today = LocalDate.now()
    val entries = remember(diary, s, range) {
        val cutoff = when (range) {
            "Today" -> today
            "Last 7 days" -> today.minusDays(6)
            else -> null
        }
        diary.filter { it.grade == s.grade && it.section == s.section }
            .filter { e -> cutoff == null || parseIso(e.date)?.let { d -> !d.isBefore(cutoff) } ?: false }
            .sortedByDescending { it.date }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("${s.name} · ${s.classLabel}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        item { SelectChips(listOf("Today", "Last 7 days", "All"), range, { it }, { range = it }) }
        item { DiaryFeed(entries, "No diary entries for this period.") }
    }
}

@Composable
private fun LibraryTab(vm: AppViewModel, s: Student) {
    val loans by vm.repo.loans.collectAsStateWithLifecycle()
    val mine = remember(loans, s.id) { loans.filter { it.studentId == s.id } }
    val today = LocalDate.now()
    val out = mine.count { !it.returned }
    val overdue = mine.count { !it.returned && it.due.isBefore(today) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip("$out borrowed", if (out > 0) Tone.Indigo else Tone.Slate)
                StatusChip("$overdue overdue", if (overdue > 0) Tone.Rose else Tone.Emerald)
            }
        }
        item { LibraryList(mine) }
    }
}

// ------------------------------------------------------------------------- mark sheet, report card, character certificate
@Composable
fun ParentResultsScreen(vm: AppViewModel, initialTab: Int) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("No linked child found for this account.")
        return
    }
    ParentFrame("Results & Certificates", "نتائج و اسناد", listOf("Mark Sheet" to "مارک شیٹ", "Character Certificate" to "کریکٹر سرٹیفکیٹ"), initialTab) { tab ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (tab == 0) {
                item { MarkSheetView(vm, s) }
                item { ReportCardRemarks(vm, s) }
            } else item { CharacterPanel(vm, s) }
        }
    }
}

@Composable
private fun ReportCardRemarks(vm: AppViewModel, s: Student) {
    val marks by vm.repo.marks.collectAsStateWithLifecycle()
    val pct = remember(marks, s) { percentOf(marksFor(marks, s, Term.MID)) }
    AppCard {
        SectionTitle("Report card remarks", ur = "رپورٹ کارڈ ریمارکس")
        Spacer(Modifier.height(4.dp))
        Text(remarkFor(pct), fontSize = 13.sp)
    }
}

@Composable
private fun CharacterPanel(vm: AppViewModel, s: Student) {
    val issued by vm.repo.issuedCerts.collectAsStateWithLifecycle()
    val print = rememberPrinter()
    var preview by remember { mutableStateOf(false) }
    val official = remember(issued, s.id) { issued.lastOrNull { it.studentId == s.id && it.type == CertType.CHARACTER } }
    val serial = official?.serial ?: draftSerial(CertType.CHARACTER, s)
    val html = certHtml(vm, CertType.CHARACTER, s, serial)
    AppCard {
        Text("Character Certificate · کریکٹر سرٹیفکیٹ", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("${s.name} · ${s.classLabel} · Roll ${s.rollNo}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusChip(if (official != null) "Official copy issued" else "Provisional copy", if (official != null) Tone.Emerald else Tone.Amber)
            Text(serial, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { preview = true }, modifier = Modifier.weight(1f)) { Text("Preview") }
            Button(onClick = { print("Character Certificate ${s.rollNo}", html) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Print, null)
                Spacer(Modifier.width(6.dp))
                Text("Print / PDF")
            }
        }
        if (official == null) {
            Spacer(Modifier.height(6.dp))
            Text(
                "For a stamped and signed copy, request it under Requests → Certificates. It is free of charge.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (preview) HtmlPreviewDialog("Character Certificate — ${s.name}", html) { preview = false }
}

// ------------------------------------------------------------------------- leave, certificates, complaints, downloads
@Composable
fun ParentRequestsScreen(vm: AppViewModel, initialTab: Int) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("No linked child found for this account.")
        return
    }
    ParentFrame(
        "Requests & Help Desk", "درخواستیں و شکایات",
        listOf("Leave" to "رخصت", "Certificates" to "سرٹیفکیٹ", "Complaints" to "شکایات", "Downloads" to "ڈاؤن لوڈ"),
        initialTab
    ) { tab ->
        when (tab) {
            0 -> LeaveTab(vm, s)
            1 -> CertificatesTab(vm, s)
            2 -> ComplaintsTab(vm, s)
            else -> DownloadsTab(vm, s)
        }
    }
}

@Composable
private fun LeaveTab(vm: AppViewModel, s: Student) {
    val repo = vm.repo
    val toast = LocalToast.current
    val leaves by repo.studentLeaves.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    val mine = remember(leaves, s.id) { leaves.filter { it.studentId == s.id }.sortedByDescending { it.submittedOn } }
    val today = LocalDate.now()

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Apply for ${s.name.substringBefore(' ')}'s leave")
            }
        }
        if (mine.isEmpty()) item { EmptyState("No leave applications yet.") }
        items(mine, key = { it.id }) { l ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${fmtIso(l.from)} → ${fmtIso(l.to)}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(l.reason, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Applied ${fmtIso(l.submittedOn)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(l.status.label, reqTone(l.status))
                }
            }
        }
    }

    if (add) {
        var from by remember { mutableStateOf(today.plusDays(1).toString()) }
        var to by remember { mutableStateOf(today.plusDays(1).toString()) }
        var reason by remember { mutableStateOf("") }
        val f = parseIso(from)
        val e = parseIso(to)
        val ok = f != null && e != null && !f.isBefore(today) && !e.isBefore(f) && reason.isNotBlank()
        FormDialog(
            title = "Leave application",
            onDismiss = { add = false },
            onConfirm = {
                repo.submitStudentLeave(s.id, from.trim(), to.trim(), reason.trim())
                add = false
                toast("Application sent to the class teacher of ${s.classLabel}")
            },
            confirmText = "Submit",
            confirmEnabled = ok
        ) {
            Text("${s.name} · ${s.classLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppField(from, { from = it }, "From (yyyy-MM-dd)", keyboard = KeyboardType.Number, isError = f == null || f.isBefore(today))
            AppField(to, { to = it }, "To (yyyy-MM-dd)", keyboard = KeyboardType.Number, isError = e == null || (f != null && e.isBefore(f)))
            AppField(reason, { reason = it }, "Reason", singleLine = false, minLines = 3)
        }
    }
}

@Composable
private fun CertificatesTab(vm: AppViewModel, s: Student) {
    val repo = vm.repo
    val toast = LocalToast.current
    val requests by repo.certRequests.collectAsStateWithLifecycle()
    val issued by repo.issuedCerts.collectAsStateWithLifecycle()
    val print = rememberPrinter()
    var add by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Pair<String, String>?>(null) }
    val mine = remember(requests, s.id) { requests.filter { it.studentId == s.id }.sortedByDescending { it.requestedOn } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Request a certificate")
            }
        }
        item {
            Text(
                "Character, Bonafide and School Leaving certificates are issued free of charge by the school office.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (mine.isEmpty()) item { EmptyState("No certificate requests yet.") }
        items(mine, key = { it.id }) { r ->
            val cert = if (r.status == "Issued") issued.lastOrNull { it.studentId == s.id && it.type == r.type } else null
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.type.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(r.reason, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Requested ${fmtIso(r.requestedOn)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(r.status, when (r.status) { "Issued" -> Tone.Emerald; "Declined" -> Tone.Rose; else -> Tone.Amber })
                }
                if (cert != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Serial ${cert.serial} · issued ${fmtIso(cert.issuedOn)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { preview = r.type.label to certHtml(vm, cert.type, s, cert.serial) }) { Text("Preview") }
                        Button(onClick = { print("${cert.type.label} ${s.rollNo}", certHtml(vm, cert.type, s, cert.serial)) }) { Text("Print / PDF") }
                    }
                }
            }
        }
    }

    if (add) {
        var type by remember { mutableStateOf(CertType.CHARACTER) }
        var reason by remember { mutableStateOf("") }
        FormDialog(
            title = "Request a certificate",
            onDismiss = { add = false },
            onConfirm = {
                repo.requestCertificate(s.id, type, reason.trim())
                add = false
                toast("Request sent to the Principal's office — you will be notified when it is issued")
            },
            confirmText = "Send request",
            confirmEnabled = reason.isNotBlank()
        ) {
            Text("For ${s.name} · ${s.classLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            DropdownField("Certificate", listOf(CertType.CHARACTER, CertType.BONAFIDE, CertType.SLC), type, { it.label }, { type = it })
            AppField(reason, { reason = it }, "Purpose", singleLine = false, minLines = 2)
            if (type == CertType.SLC) {
                Text(
                    "A School Leaving Certificate ends the child's enrolment once issued.",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
    val p = preview
    if (p != null) HtmlPreviewDialog(p.first, p.second) { preview = null }
}

@Composable
private fun ComplaintsTab(vm: AppViewModel, s: Student) {
    val repo = vm.repo
    val toast = LocalToast.current
    val session by vm.session.collectAsStateWithLifecycle()
    val complaints by repo.complaints.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    val mine = remember(complaints, s.id) { complaints.filter { it.studentId == s.id }.sortedByDescending { it.date } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("New complaint / help request")
            }
        }
        if (mine.isEmpty()) item { EmptyState("No complaints raised for ${s.name.substringBefore(' ')}.") }
        items(mine, key = { it.id }) { c ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.subject, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(fmtIso(c.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(c.status.label, ticketTone(c.status))
                }
                Spacer(Modifier.height(4.dp))
                Text(c.body, fontSize = 13.sp)
                if (c.response.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("School response", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(c.response, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    if (add) {
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        FormDialog(
            title = "Help desk",
            onDismiss = { add = false },
            onConfirm = {
                repo.submitComplaint(s.id, session?.name ?: "Parent", subject.trim(), body.trim())
                add = false
                toast("Submitted — status: Pending. The Principal's office will respond here.")
            },
            confirmText = "Submit",
            confirmEnabled = subject.isNotBlank() && body.isNotBlank()
        ) {
            Text("About ${s.name} · ${s.classLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppField(subject, { subject = it }, "Subject")
            AppField(body, { body = it }, "Details", singleLine = false, minLines = 4)
        }
    }
}

@Composable
private fun DownloadsTab(vm: AppViewModel, s: Student) {
    val circulars by vm.repo.circulars.collectAsStateWithLifecycle()
    val list = remember(circulars, s) { visibleCirculars(circulars, s, "PARENTS") }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("${list.size} school circulars for ${s.classLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (list.isEmpty()) item { EmptyState("No circulars yet.") }
        items(list, key = { it.id }) { c -> CircularCard(c) }
    }
}

// ------------------------------------------------------------------------- teacher connect, PTM, gate pass
@Composable
fun ParentConnectScreen(vm: AppViewModel, initialTab: Int) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("No linked child found for this account.")
        return
    }
    val teachers by vm.repo.teachers.collectAsStateWithLifecycle()
    // strict scoping: only teachers who actually teach the child's section
    val mine = remember(teachers, s.sectionKey) { (0..7).mapNotNull { vm.repo.teacherOfSection(s.sectionKey, it) } }
    ParentFrame(
        "Teacher Connect", "اساتذہ سے رابطہ",
        listOf("Teachers" to "اساتذہ", "PTM Slots" to "ملاقات", "Gate Pass" to "گیٹ پاس"),
        initialTab
    ) { tab ->
        when (tab) {
            0 -> TeachersTab(vm, s, mine)
            1 -> PtmTab(vm, s, mine)
            else -> GatePassTab(vm, s)
        }
    }
}

@Composable
private fun TeachersTab(vm: AppViewModel, s: Student, teachers: List<Teacher>) {
    val repo = vm.repo
    val toast = LocalToast.current
    val session by vm.session.collectAsStateWithLifecycle()
    val messages by repo.messages.collectAsStateWithLifecycle()
    var compose by remember { mutableStateOf<Teacher?>(null) }
    val thread = remember(messages, s.id) { messages.filter { it.studentId == s.id }.sortedByDescending { it.time } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { SectionTitle("Teachers of ${s.classLabel}", ur = "اساتذہ") }
        items(teachers, key = { it.id }) { t ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${t.subject} · ${t.designation}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { compose = t }) { Text("Message") }
                }
            }
        }
        item { SectionTitle("Conversations", ur = "پیغامات") }
        if (thread.isEmpty()) item { EmptyState("You have not written to any teacher yet.") }
        items(thread, key = { it.id }) { m ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.subject, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("To ${m.teacherName} · ${fmtIso(m.time)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(if (m.reply == null) "Awaiting reply" else "Replied", if (m.reply == null) Tone.Amber else Tone.Emerald)
                }
                Spacer(Modifier.height(4.dp))
                Text(m.body, fontSize = 13.sp)
                val r = m.reply
                if (r != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("${m.teacherName} replied", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(r, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    val t = compose
    if (t != null) {
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        FormDialog(
            title = "Message ${t.name}",
            onDismiss = { compose = null },
            onConfirm = {
                repo.sendMessage(s.id, session?.name ?: "Parent", t, subject.trim(), body.trim())
                compose = null
                toast("Message sent to ${t.name} (${t.subject})")
            },
            confirmText = "Send",
            confirmEnabled = subject.isNotBlank() && body.isNotBlank()
        ) {
            Text("Regarding ${s.name} · ${s.classLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppField(subject, { subject = it }, "Subject")
            AppField(body, { body = it }, "Message", singleLine = false, minLines = 4)
        }
    }
}

@Composable
private fun PtmTab(vm: AppViewModel, s: Student, teachers: List<Teacher>) {
    val repo = vm.repo
    val toast = LocalToast.current
    val slots by repo.ptm.collectAsStateWithLifecycle()
    var cancel by remember { mutableStateOf<String?>(null) }
    val ids = remember(teachers) { teachers.map { it.id }.toSet() }
    // open slots of this child's teachers, plus slots this child has already booked
    val visible = remember(slots, ids, s.id) {
        slots.filter { it.teacherId in ids && (it.bookedStudentId == null || it.bookedStudentId == s.id) }
            .sortedWith(compareBy({ it.date }, { it.time }))
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(
                "Book a Parent–Teacher Meeting with any of ${s.name.substringBefore(' ')}'s teachers. One slot per teacher.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (visible.isEmpty()) item { EmptyState("No PTM slots are open right now.") }
        items(visible, key = { it.id }) { p ->
            val mineBooked = p.bookedStudentId == s.id
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${fmtDate(p.date)} · ${p.time}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${p.teacherName} · ${p.subject}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (mineBooked) {
                        StatusChip("Booked", Tone.Emerald)
                        Spacer(Modifier.width(6.dp))
                        TextButton(onClick = { cancel = p.id }) { Text("Cancel") }
                    } else {
                        Button(onClick = {
                            val err = repo.bookPtm(p.id, s.id)
                            toast(err ?: "Slot booked with ${p.teacherName} on ${fmtDate(p.date)} at ${p.time}")
                        }) { Text("Book") }
                    }
                }
            }
        }
    }
    val c = cancel
    if (c != null) {
        ConfirmDialog(
            "Cancel this meeting?", "The slot will be released for other parents.", "Cancel booking",
            onConfirm = { repo.cancelPtm(c); cancel = null; toast("Booking cancelled") },
            onDismiss = { cancel = null }
        )
    }
}

private val GATE_REASONS = listOf("Medical appointment", "Family emergency", "Transport arrangement", "Religious / family function", "Other")
private val GATE_MODES = listOf("Parent pickup", "Authorised relative", "School van", "Walk home with sibling")
private val TIME_RE = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

@Composable
private fun GatePassTab(vm: AppViewModel, s: Student) {
    val repo = vm.repo
    val toast = LocalToast.current
    val passes by repo.gatePasses.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf<pk.edu.ghsc.erp.data.GatePass?>(null) }
    val mine = remember(passes, s.id) { passes.filter { it.studentId == s.id } }
    val today = LocalDate.now()

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Generate gate pass")
            }
        }
        item {
            Text(
                "Show the 6-digit code at the main gate. The guard will only release ${s.name.substringBefore(' ')} to the person named on the pass.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (mine.isEmpty()) item { EmptyState("No gate passes yet.") }
        items(mine, key = { it.id }) { g ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Code ${g.code}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("${fmtIso(g.date)} · ${g.time} · ${g.mode}", fontSize = 12.sp)
                        Text("Pick-up: ${g.pickupPerson} · ${g.reason}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(g.status, when (g.status) { "Active" -> Tone.Emerald; "Used" -> Tone.Slate; else -> Tone.Rose })
                }
                if (g.status == "Active") {
                    TextButton(onClick = { repo.setGatePassStatus(g.id, "Cancelled"); toast("Gate pass ${g.code} cancelled") }) { Text("Cancel pass") }
                }
            }
        }
    }

    if (add) {
        var reason by remember { mutableStateOf(GATE_REASONS.first()) }
        var mode by remember { mutableStateOf(GATE_MODES.first()) }
        var person by remember { mutableStateOf(s.fatherName) }
        var date by remember { mutableStateOf(today.toString()) }
        var time by remember { mutableStateOf("12:30") }
        val d = parseIso(date)
        val timeOk = TIME_RE.matches(time.trim())
        FormDialog(
            title = "Gate pass for ${s.name.substringBefore(' ')}",
            onDismiss = { add = false },
            onConfirm = {
                created = repo.createGatePass(s.id, reason, mode, person.trim(), date.trim(), time.trim())
                add = false
                toast("Gate pass generated")
            },
            confirmText = "Generate",
            confirmEnabled = person.isNotBlank() && d != null && !d.isBefore(today) && timeOk
        ) {
            DropdownField("Reason", GATE_REASONS, reason, { it }, { reason = it })
            DropdownField("Transport / pick-up", GATE_MODES, mode, { it }, { mode = it })
            AppField(person, { person = it }, "Person collecting the child")
            AppField(date, { date = it }, "Date (yyyy-MM-dd)", keyboard = KeyboardType.Number, isError = d == null || d.isBefore(today))
            AppField(time, { time = it }, "Time (HH:mm, 24-hour)", keyboard = KeyboardType.Number, isError = !timeOk)
        }
    }
    val g = created
    if (g != null) {
        InfoDialog(
            "Gate pass ready",
            "Show this code at the main gate:\n\n${g.code}\n\n${s.name} · ${s.classLabel}\n${fmtIso(g.date)} at ${g.time}\nCollected by: ${g.pickupPerson}"
        ) { created = null }
    }
}
