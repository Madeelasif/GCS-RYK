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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.ALL_SUBJECT_NAMES
import pk.edu.ghsc.erp.data.Priority
import pk.edu.ghsc.erp.data.ReqStatus
import pk.edu.ghsc.erp.data.Teacher
import pk.edu.ghsc.erp.data.secKey
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.FormDialog
import pk.edu.ghsc.erp.ui.components.InfoDialog
import pk.edu.ghsc.erp.ui.components.LabeledValue
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SearchBox
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.priorityTone
import pk.edu.ghsc.erp.ui.components.reqTone
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.fmtIso
import pk.edu.ghsc.erp.util.fmtPhone
import pk.edu.ghsc.erp.util.parseIso
import pk.edu.ghsc.erp.util.validCnic
import pk.edu.ghsc.erp.util.validMobile
import java.time.LocalDate

@Composable
fun AdminHrScreen(vm: AppViewModel, initialTab: Int) {
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("HR, Faculty & Task Management", "اساتذہ و عملہ")
        }
        AppTabs(listOf("Faculty" to "اساتذہ", "Support Staff" to "غیر تدریسی", "Leave Queue" to "چھٹیاں", "Tasks" to "ٹاسک"), tab) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> FacultyTab(vm)
                1 -> StaffTab(vm)
                2 -> LeaveTab(vm)
                else -> TasksTab(vm)
            }
        }
    }
}

// ------------------------------------------------------------------------- teaching faculty
@Composable
private fun FacultyTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val teachers by repo.teachers.collectAsStateWithLifecycle()
    val att by repo.staffAtt.collectAsStateWithLifecycle()
    var q by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<Teacher?>(null) }
    var add by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf<Teacher?>(null) }
    val list = remember(teachers, q) {
        val t = q.trim().lowercase()
        teachers.filter { t.isEmpty() || it.name.lowercase().contains(t) || it.subject.lowercase().contains(t) || it.id.lowercase().contains(t) }
    }
    val present = teachers.count { att[it.id]?.inTime != null }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusChip("Checked in $present / ${teachers.size}", if (present * 10 >= teachers.size * 8) Tone.Emerald else Tone.Amber)
                StatusChip("${teachers.size} faculty", Tone.Indigo)
            }
        }
        item { SearchBox(q, { q = it }, "Search name, subject or ID") }
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Add teacher (auto-generate login)")
            }
        }
        if (list.isEmpty()) item { EmptyState("No teacher matches.") }
        items(list, key = { it.id }) { t ->
            AppCard(onClick = { detail = t }, padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(t.name, tone = Tone.Sky)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("${t.designation} · BPS-${t.bps}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("${t.subject} · ${t.sections.size} sections", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val a = att[t.id]
                    StatusChip(if (a?.outTime != null) "Out ${a.outTime}" else if (a?.inTime != null) "In ${a.inTime}" else "Not in", if (a?.inTime != null) Tone.Emerald else Tone.Rose)
                }
            }
        }
    }

    val d = detail
    if (d != null) {
        val a = att[d.id]
        FormDialog(title = d.name, onDismiss = { detail = null }, onConfirm = { detail = null }, confirmText = "Close") {
            LabeledValue("Teacher ID", d.id)
            LabeledValue("Designation", "${d.designation} (BPS-${d.bps})")
            LabeledValue("Qualification", d.qualification)
            LabeledValue("Subject", d.subject)
            LabeledValue("CNIC", d.cnic)
            LabeledValue("Mobile", fmtPhone(d.phone))
            LabeledValue("Assigned sections", d.sections.joinToString(", "))
            LabeledValue("Login ID", d.loginId)
            LabeledValue("Password", d.password)
            LabeledValue("Today", a?.let { "In ${it.inTime ?: "—"} · Out ${it.outTime ?: "—"}" } ?: "Not checked in")
        }
    }
    if (add) {
        var name by remember { mutableStateOf("") }
        var cnic by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var bps by remember { mutableStateOf(16) }
        var desig by remember { mutableStateOf("Secondary School Educator") }
        var subject by remember { mutableStateOf(ALL_SUBJECT_NAMES.first()) }
        var grade by remember { mutableStateOf(6) }
        val ok = name.trim().length >= 3 && validCnic(cnic) && validMobile(mobile)
        FormDialog(
            title = "Add teaching faculty",
            onDismiss = { add = false },
            onConfirm = {
                val t = repo.addTeacher(name, cnic, mobile.filter { it.isDigit() }, bps, desig, subject, "ABCD".map { secKey(grade, it) })
                add = false
                created = t
                toast("${t.name} added with login ${t.loginId}")
            },
            confirmText = "Create",
            confirmEnabled = ok
        ) {
            AppField(name, { name = it }, "Full name")
            AppField(cnic, { cnic = it }, "CNIC (31202-1234567-1)", keyboard = KeyboardType.Number, isError = cnic.isNotEmpty() && !validCnic(cnic))
            AppField(mobile, { mobile = it }, "Mobile (03XXXXXXXXX)", keyboard = KeyboardType.Phone, isError = mobile.isNotEmpty() && !validMobile(mobile))
            DropdownField("BPS scale", (11..19).toList(), bps, { "BPS-$it" }, { bps = it })
            DropdownField(
                "Designation",
                listOf("Elementary School Educator", "Secondary School Educator", "Senior School Educator", "Subject Specialist", "Subject Specialist (Sr.)"),
                desig, { it }, { desig = it }
            )
            DropdownField("Subject", ALL_SUBJECT_NAMES, subject, { it }, { subject = it })
            DropdownField("Assigned grade (sections A–D)", (1..12).toList(), grade, { "Grade $it" }, { grade = it })
        }
    }
    val c = created
    if (c != null) InfoDialog("Login created", "Teacher: ${c.name}\nLogin ID: ${c.loginId}\nPassword: ${c.password}\n\nShare these credentials securely.") { created = null }
}

// ------------------------------------------------------------------------- non-teaching support staff
@Composable
private fun StaffTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val staff by repo.staff.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Add support staff member")
            }
        }
        items(staff, key = { it.id }) { s ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.name, tone = Tone.Slate)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${s.designation} · BPS-${s.bps}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("CNIC ${s.cnic} · ${fmtPhone(s.phone)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(s.shift, Tone.Indigo)
                }
            }
        }
    }
    if (add) {
        var name by remember { mutableStateOf("") }
        var desig by remember { mutableStateOf("Naib Qasid") }
        var bps by remember { mutableStateOf(3) }
        var cnic by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var shift by remember { mutableStateOf("07:30 – 13:30") }
        val ok = name.trim().length >= 3 && validCnic(cnic) && validMobile(mobile)
        FormDialog(
            title = "Add support staff",
            onDismiss = { add = false },
            onConfirm = {
                repo.addStaff(name, desig, bps, cnic, mobile.filter { it.isDigit() }, shift)
                add = false
                toast("${name.trim()} added to support staff")
            },
            confirmText = "Add",
            confirmEnabled = ok
        ) {
            AppField(name, { name = it }, "Full name")
            DropdownField(
                "Designation",
                listOf("Senior Clerk", "Junior Clerk", "Store Keeper", "Librarian", "Lab Assistant", "Naib Qasid", "Chowkidar", "Sanitary Worker", "Driver", "Gardener"),
                desig, { it }, { desig = it }
            )
            DropdownField("BPS scale", (1..16).toList(), bps, { "BPS-$it" }, { bps = it })
            AppField(cnic, { cnic = it }, "CNIC (31202-1234567-1)", keyboard = KeyboardType.Number, isError = cnic.isNotEmpty() && !validCnic(cnic))
            AppField(mobile, { mobile = it }, "Mobile (03XXXXXXXXX)", keyboard = KeyboardType.Phone, isError = mobile.isNotEmpty() && !validMobile(mobile))
            DropdownField("Shift", listOf("07:30 – 13:30", "08:00 – 14:00", "13:00 – 19:00"), shift, { it }, { shift = it })
        }
    }
}

// ------------------------------------------------------------------------- HR leave approval queue
@Composable
private fun LeaveTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val leaves by repo.leaves.collectAsStateWithLifecycle()
    val sorted = remember(leaves) { leaves.sortedBy { if (it.status == ReqStatus.PENDING) 0 else 1 } }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("${leaves.count { it.status == ReqStatus.PENDING }} pending teacher leave requests", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (sorted.isEmpty()) item { EmptyState("No leave requests.") }
        items(sorted, key = { it.id }) { l ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(l.teacherName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${l.type} · ${fmtIso(l.from)} → ${fmtIso(l.to)}", fontSize = 12.sp)
                    }
                    StatusChip(l.status.label, reqTone(l.status))
                }
                Text(l.reason, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (l.status == ReqStatus.PENDING) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { repo.decideLeave(l.id, true); toast("Leave approved for ${l.teacherName}") }) { Text("Approve") }
                        OutlinedButton(onClick = { repo.decideLeave(l.id, false); toast("Leave declined for ${l.teacherName}") }) { Text("Decline") }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------- task management
@Composable
private fun TasksTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val tasks by repo.tasks.collectAsStateWithLifecycle()
    val teachers by repo.teachers.collectAsStateWithLifecycle()
    val staff by repo.staff.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("Open") }
    val today = LocalDate.now()
    val list = remember(tasks, filter) {
        tasks.filter { filter == "All" || (filter == "Open") != it.done }.sortedWith(compareBy({ it.done }, { it.due }))
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Assign new task")
            }
        }
        item { SelectChips(listOf("Open", "Done", "All"), filter, { it }, { filter = it }) }
        item { Text("${tasks.count { !it.done }} open · ${tasks.count { it.done }} completed", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (list.isEmpty()) item { EmptyState("No tasks in this view.") }
        items(list, key = { it.id }) { t ->
            val due = parseIso(t.due)
            val overdue = !t.done && due != null && due.isBefore(today)
            AppCard {
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = t.done, onCheckedChange = { repo.toggleTask(t.id); toast(if (!t.done) "Task completed" else "Task re-opened") })
                    Column(Modifier.weight(1f)) {
                        Text(t.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (t.detail.isNotBlank()) Text(t.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text("Assigned to ${t.assigneeName} · due ${fmtIso(t.due)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        StatusChip(t.priority.label, priorityTone(t.priority))
                        if (t.done) StatusChip("Done", Tone.Emerald) else if (overdue) StatusChip("Overdue", Tone.Rose) else StatusChip("Due soon", Tone.Amber)
                    }
                }
            }
        }
    }

    if (add) {
        val people = remember(teachers, staff) { teachers.map { it.id to "${it.name} (Teacher)" } + staff.map { it.id to "${it.name} (${it.designation})" } }
        var title by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        var who by remember { mutableStateOf(people.first()) }
        var due by remember { mutableStateOf(today.plusDays(3).toString()) }
        var pr by remember { mutableStateOf(Priority.MEDIUM) }
        val ok = title.isNotBlank() && parseIso(due) != null
        FormDialog(
            title = "Assign task",
            onDismiss = { add = false },
            onConfirm = {
                repo.addTask(title, detail, who.first, who.second.substringBefore(" ("), due.trim(), pr)
                add = false
                toast("Task assigned to ${who.second.substringBefore(" (")}")
            },
            confirmText = "Assign",
            confirmEnabled = ok
        ) {
            AppField(title, { title = it }, "Task title")
            AppField(detail, { detail = it }, "Details", singleLine = false, minLines = 2)
            DropdownField("Assign to", people, who, { it.second }, { who = it })
            AppField(due, { due = it }, "Due date (yyyy-MM-dd)", isError = parseIso(due) == null, keyboard = KeyboardType.Number)
            SelectChips(Priority.values().toList(), pr, { it.label }, { pr = it })
        }
    }
}
