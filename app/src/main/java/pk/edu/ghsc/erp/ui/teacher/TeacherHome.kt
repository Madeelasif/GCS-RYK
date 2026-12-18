@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.teacher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Class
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
import pk.edu.ghsc.erp.data.Circular
import pk.edu.ghsc.erp.data.DAYS
import pk.edu.ghsc.erp.data.ReqStatus
import pk.edu.ghsc.erp.data.TTEntry
import pk.edu.ghsc.erp.data.periodLabel
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.FormDialog
import pk.edu.ghsc.erp.ui.components.KpiCard
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.reqTone
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.rememberTeacher
import pk.edu.ghsc.erp.ui.shared.rememberTeacherStudents
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.fmtIso
import pk.edu.ghsc.erp.util.parseIso
import java.time.LocalDate

/** One period in a teacher's weekly timetable. */
data class TeacherSlot(val cls: String, val day: Int, val period: Int, val subject: String)

/** Extracts the periods taught by [teacherId] from the master timetable (keys look like "10-A|2|4"). */
fun teacherSlots(tt: Map<String, TTEntry>, teacherId: String): List<TeacherSlot> =
    tt.entries.asSequence()
        .filter { it.value.teacherId == teacherId }
        .mapNotNull { (k, v) ->
            val p = k.split("|")
            val d = p.getOrNull(1)?.toIntOrNull()
            val per = p.getOrNull(2)?.toIntOrNull()
            if (p.size == 3 && d != null && per != null) TeacherSlot(p[0], d, per, v.subject) else null
        }
        .sortedWith(compareBy({ it.day }, { it.period }))
        .toList()

@Composable
fun TeacherHomeScreen(vm: AppViewModel) {
    val t = rememberTeacher(vm)
    if (t == null) {
        CenteredNote("Teacher profile not found.")
        return
    }
    val repo = vm.repo
    val toast = LocalToast.current
    val att by repo.staffAtt.collectAsStateWithLifecycle()
    val tasks by repo.tasks.collectAsStateWithLifecycle()
    val leaves by repo.leaves.collectAsStateWithLifecycle()
    val msgs by repo.messages.collectAsStateWithLifecycle()
    val tt by repo.timetable.collectAsStateWithLifecycle()
    val students = rememberTeacherStudents(vm, t)

    var leaveDialog by remember { mutableStateOf(false) }
    var broadcast by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val dayIdx = today.dayOfWeek.value - 1 // Monday = 0 … Sunday = 6
    val slots = remember(tt, t.id) { teacherSlots(tt, t.id) }
    val todaySlots = remember(slots, dayIdx) { slots.filter { it.day == dayIdx } }
    val myTasks = remember(tasks, t.id) { tasks.filter { it.assigneeId == t.id }.sortedBy { it.done } }
    val myLeaves = remember(leaves, t.id) { leaves.filter { it.teacherId == t.id }.take(5) }
    val unanswered = msgs.count { it.teacherId == t.id && it.reply == null }

    val a = att[t.id]
    val inTime = a?.inTime
    val outTime = a?.outTime

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ModuleHeader("Command Center", "کمانڈ سینٹر", sub = "${t.name} · ${t.subject} · BPS-${t.bps}")
        }

        // ------------------------------------------------------------ self check-in / out
        item {
            AppCard {
                SectionTitle("Faculty attendance", ur = "اساتذہ حاضری")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                inTime == null -> "Not checked in yet"
                                outTime == null -> "Checked in at $inTime"
                                else -> "In $inTime · Out $outTime"
                            },
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Biometric / self check-in · ${fmtIso(today.toString())}",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when {
                        inTime == null -> Button(onClick = {
                            repo.teacherCheckIn(t.id)
                            toast("Checked in — the Principal's attendance register is updated")
                        }) {
                            Icon(Icons.Filled.Login, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Check in")
                        }
                        outTime == null -> OutlinedButton(onClick = {
                            repo.teacherCheckOut(t.id)
                            toast("Checked out — have a good evening")
                        }) {
                            Icon(Icons.Filled.Logout, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Check out")
                        }
                        else -> StatusChip("Day complete", Tone.Emerald)
                    }
                }
            }
        }

        // ------------------------------------------------------------ KPI strip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("My sections", t.sections.size.toString(), Icons.Filled.Class, Tone.Indigo, Modifier.weight(1f))
                KpiCard("My students", students.size.toString(), Icons.Filled.Groups, Tone.Sky, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Open tasks", myTasks.count { !it.done }.toString(), Icons.Filled.Checklist, if (myTasks.any { !it.done }) Tone.Amber else Tone.Emerald, Modifier.weight(1f))
                KpiCard("Parent messages", unanswered.toString(), Icons.Filled.Mail, if (unanswered > 0) Tone.Rose else Tone.Emerald, Modifier.weight(1f), caption = "awaiting reply")
            }
        }

        // ------------------------------------------------------------ quick actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { leaveDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.EventBusy, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Apply for leave", fontSize = 13.sp)
                }
                OutlinedButton(onClick = { broadcast = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Campaign, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Class broadcast", fontSize = 13.sp)
                }
            }
        }

        // ------------------------------------------------------------ today's classes
        item { SectionTitle(if (dayIdx in 0..5) "Today's classes · ${DAYS[dayIdx]}" else "Today's classes", ur = "آج کی کلاسیں") }
        if (todaySlots.isEmpty()) item { EmptyState(if (dayIdx > 5) "Sunday — no classes." else "No periods assigned today.") }
        items(todaySlots, key = { "${it.cls}|${it.day}|${it.period}" }) { s ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Class ${s.cls} · ${s.subject}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(periodLabel(s.period), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip("P${s.period + 1}", Tone.Indigo)
                }
            }
        }

        // ------------------------------------------------------------ assigned tasks
        item { SectionTitle("Tasks from the Principal", ur = "ذمہ داریاں") }
        if (myTasks.isEmpty()) item { EmptyState("No tasks assigned to you.") }
        items(myTasks, key = { it.id }) { task ->
            val due = parseIso(task.due)
            val overdue = !task.done && due != null && due.isBefore(today)
            AppCard(padding = 8.dp) {
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = task.done, onCheckedChange = {
                        repo.toggleTask(task.id)
                        toast(if (!task.done) "Marked done — the Principal can see it" else "Task re-opened")
                    })
                    Column(Modifier.weight(1f).padding(top = 10.dp)) {
                        Text(task.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (task.detail.isNotBlank()) Text(task.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Due ${fmtIso(task.due)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (task.done) StatusChip("Done", Tone.Emerald)
                        else if (overdue) StatusChip("Overdue", Tone.Rose)
                        else StatusChip(task.priority.label, if (task.priority == pk.edu.ghsc.erp.data.Priority.HIGH) Tone.Rose else Tone.Amber)
                    }
                }
            }
        }

        // ------------------------------------------------------------ my leave requests
        item { SectionTitle("My leave requests", ur = "میری چھٹیاں") }
        if (myLeaves.isEmpty()) item { EmptyState("You have not applied for leave.") }
        items(myLeaves, key = { it.id }) { l ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(l.type, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${fmtIso(l.from)} → ${fmtIso(l.to)}", fontSize = 12.sp)
                        Text(l.reason, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(l.status.label, reqTone(l.status))
                }
            }
        }
    }

    if (leaveDialog) {
        var type by remember { mutableStateOf("Casual Leave") }
        var from by remember { mutableStateOf(today.plusDays(1).toString()) }
        var to by remember { mutableStateOf(today.plusDays(1).toString()) }
        var reason by remember { mutableStateOf("") }
        val f = parseIso(from)
        val e = parseIso(to)
        val datesOk = f != null && e != null && !e.isBefore(f) && !f.isBefore(today)
        FormDialog(
            title = "Apply for leave",
            onDismiss = { leaveDialog = false },
            onConfirm = {
                repo.applyLeave(t.id, type, from.trim(), to.trim(), reason)
                leaveDialog = false
                toast("Leave request sent to the Principal — status: ${ReqStatus.PENDING.label}")
            },
            confirmText = "Submit",
            confirmEnabled = datesOk && reason.isNotBlank()
        ) {
            DropdownField("Leave type", listOf("Casual Leave", "Medical Leave", "Earned Leave", "Official Duty"), type, { it }, { type = it })
            AppField(from, { from = it }, "From (yyyy-MM-dd)", keyboard = KeyboardType.Number, isError = f == null || f.isBefore(today))
            AppField(to, { to = it }, "To (yyyy-MM-dd)", keyboard = KeyboardType.Number, isError = e == null || (f != null && e.isBefore(f)))
            AppField(reason, { reason = it }, "Reason", singleLine = false, minLines = 2)
        }
    }

    if (broadcast) {
        var sec by remember { mutableStateOf(t.sections.firstOrNull() ?: "") }
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        FormDialog(
            title = "Quick class broadcast",
            onDismiss = { broadcast = false },
            onConfirm = {
                val g = sec.substringBefore('-').toIntOrNull()
                val c = sec.substringAfter('-', "").firstOrNull()
                if (g != null && c != null) {
                    repo.publishCircular(
                        Circular(
                            repo.newId("CIR"), title.trim(), "Notice", body.trim(), today.toString(), "ALL", g, c,
                            "", 0, t.name, t.id
                        )
                    )
                    toast("Broadcast sent to Class $sec — students and parents see it in Downloads")
                }
                broadcast = false
            },
            confirmText = "Send",
            confirmEnabled = sec.isNotBlank() && title.isNotBlank() && body.isNotBlank()
        ) {
            DropdownField("Class / section", t.sections, sec, { "Class $it" }, { sec = it })
            AppField(title, { title = it }, "Headline")
            AppField(body, { body = it }, "Message", singleLine = false, minLines = 3)
        }
    }
}
