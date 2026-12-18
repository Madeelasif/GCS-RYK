@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pk.edu.ghsc.erp.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import pk.edu.ghsc.erp.data.AttStatus
import pk.edu.ghsc.erp.data.AuditType
import pk.edu.ghsc.erp.data.DEFAULT_WA_TEMPLATE
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.secKey
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.ConfirmDialog
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.ProgressBar
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.attTone
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.Platform
import pk.edu.ghsc.erp.util.WA_PLACEHOLDERS
import pk.edu.ghsc.erp.util.fmtClock
import pk.edu.ghsc.erp.util.fmtPhone
import pk.edu.ghsc.erp.util.renderWaTemplate

@Composable
fun AdminAttendanceScreen(vm: AppViewModel, initialTab: Int = 0) {
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Smart Attendance & WhatsApp", "حاضری و واٹس ایپ")
        }
        AppTabs(
            listOf("Absence Dispatcher" to "واٹس ایپ", "Smart Scan" to "کارڈ / بائیو", "Template" to "ٹیمپلیٹ", "Audit Log" to "آڈٹ لاگ"),
            tab
        ) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> DispatcherTab(vm)
                1 -> ScanTab(vm)
                2 -> TemplateTab(vm)
                else -> AuditTab(vm)
            }
        }
    }
}

// ------------------------------------------------------------------------- absence dispatcher
@Composable
private fun DispatcherTab(vm: AppViewModel) {
    val repo = vm.repo
    val ctx = LocalContext.current
    val toast = LocalToast.current
    val students by repo.students.collectAsStateWithLifecycle()
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val parents by repo.parents.collectAsStateWithLifecycle()
    val template by repo.waTemplate.collectAsStateWithLifecycle()

    var grade by remember { mutableStateOf(0) }
    var section by remember { mutableStateOf("All") }
    var status by remember { mutableStateOf(AttStatus.ABSENT) }
    var bulk by remember { mutableStateOf<List<Student>?>(null) }
    var idx by remember { mutableStateOf(0) }
    var sent by remember { mutableStateOf(0) }

    val counts = remember(students, attendance) {
        val c = IntArray(AttStatus.values().size)
        for (s in students) if (s.active) attendance[s.id]?.let { c[it.ordinal]++ }
        c
    }
    val targets = remember(students, attendance, grade, section, status) {
        students.filter {
            it.active && attendance[it.id] == status &&
                (grade == 0 || it.grade == grade) && (section == "All" || it.section.toString() == section)
        }
    }

    fun sendOne(s: Student): Boolean {
        val p = parents[s.parentId]
        if (p == null) { toast("No registered WhatsApp number for ${s.name}"); return false }
        val msg = renderWaTemplate(template, s, p, attendance[s.id] ?: status)
        val ok = Platform.openWhatsApp(ctx, p.phone, msg)
        if (ok) { repo.logWhatsApp("Admin Office", s); toast("WhatsApp opened for ${p.name}") }
        else toast("WhatsApp could not be opened on this device")
        return ok
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AttStatus.values().forEach { StatusChip("${it.label} ${counts[it.ordinal]}", attTone(it)) }
            }
        }
        item { SelectChips((0..12).toList(), grade, { if (it == 0) "All grades" else "Grade $it" }, { grade = it }) }
        item { SelectChips(listOf("All", "A", "B", "C", "D"), section, { if (it == "All") "All sections" else "Section $it" }, { section = it }) }
        item { SelectChips(listOf(AttStatus.ABSENT, AttStatus.LATE), status, { "Alert for: ${it.label}" }, { status = it }) }
        item {
            Button(
                onClick = {
                    if (targets.isEmpty()) toast("No students to alert in this selection")
                    else { bulk = targets; idx = 0; sent = 0 }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Send, null)
                Spacer(Modifier.width(8.dp))
                Text("Bulk dispatch to ${targets.size} parents (sequential)")
            }
        }
        if (targets.isEmpty()) item { EmptyState("Nobody is marked ${status.label} in this selection.") }
        items(targets.take(100), key = { it.id }) { s ->
            val p = parents[s.parentId]
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.name, tone = Tone.Rose)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("${s.classLabel} · Roll ${s.rollNo}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${p?.name ?: "—"} · ${p?.let { fmtPhone(it.phone) } ?: "no number"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    IconButton(onClick = { sendOne(s) }) { Icon(Icons.Filled.Chat, "Send WhatsApp", tint = MaterialTheme.colorScheme.primary) }
                }
            }
        }
        if (targets.size > 100) item { Text("Showing first 100 of ${targets.size}. Narrow the grade / section filter to see the rest.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }

    val queue = bulk
    if (queue != null) {
        val cur = queue.getOrNull(idx)
        AlertDialog(
            onDismissRequest = { bulk = null },
            title = { Text("Bulk WhatsApp dispatch", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProgressBar(idx.toFloat() / queue.size, Tone.Emerald)
                    if (cur == null) {
                        Text("Finished. $sent of ${queue.size} alerts were opened in WhatsApp and recorded in the audit log.")
                    } else {
                        val p = parents[cur.parentId]
                        Text("Parent ${idx + 1} of ${queue.size}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${p?.name ?: "—"} · ${cur.name} (${cur.classLabel})", fontWeight = FontWeight.Medium)
                        Text(renderWaTemplate(template, cur, p, attendance[cur.id] ?: status), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tap “Open WhatsApp”, press send, then return to this app for the next parent.", fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                if (cur != null) TextButton(onClick = { if (sendOne(cur)) sent++; idx++ }) { Text("Open WhatsApp") }
                else TextButton(onClick = { bulk = null }) { Text("Done") }
            },
            dismissButton = {
                if (cur != null) Row {
                    TextButton(onClick = { idx++ }) { Text("Skip") }
                    TextButton(onClick = { bulk = null; toast("Bulk dispatch stopped after $sent alerts") }) { Text("Stop") }
                }
            }
        )
    }
}

// ------------------------------------------------------------------------- biometric / card smart attendance
@Composable
private fun ScanTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val students by repo.students.collectAsStateWithLifecycle()
    val audit by repo.audit.collectAsStateWithLifecycle()
    var roll by remember { mutableStateOf("") }
    var last by remember { mutableStateOf<String?>(null) }
    var g by remember { mutableStateOf(1) }
    var sec by remember { mutableStateOf("A") }
    var pending by remember { mutableStateOf<AttStatus?>(null) }
    val scans = remember(audit) { audit.filter { it.type == AuditType.SCAN }.take(8) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard {
            SectionTitle("Card / biometric scan", ur = "کارڈ اسکین")
            Text("Enter or scan a Roll # (card UID). The student is marked Present — or Late after 08:15 — and the dashboard updates instantly.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            AppField(roll, { roll = it }, "Roll # or Student ID", keyboard = KeyboardType.Number)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    last = repo.scanCard(roll, "Gate Card Reader")
                    toast(last ?: "")
                    roll = ""
                }, enabled = roll.isNotBlank()) { Text("Scan") }
                OutlinedButton(onClick = {
                    val s = students.filter { it.active }.random()
                    last = repo.scanCard(s.rollNo, "Gate Card Reader")
                    toast(last ?: "")
                }) { Text("Simulate random card tap") }
            }
            val l = last
            if (l != null) {
                Spacer(Modifier.height(8.dp))
                StatusChip(l, if (l.startsWith("No student") || l.contains("rejected")) Tone.Rose else Tone.Emerald)
            }
        }
        AppCard {
            SectionTitle("Mark a whole section", ur = "پورا سیکشن")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownField("Grade", (1..12).toList(), g, { "Grade $it" }, { g = it }, Modifier.weight(1f))
                DropdownField("Section", listOf("A", "B", "C", "D"), sec, { it }, { sec = it }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AttStatus.values().forEach { st -> AssistChip(onClick = { pending = st }, label = { Text("All ${st.label}") }) }
            }
        }
        AppCard {
            SectionTitle("Recent scans", ur = "حالیہ اسکین")
            if (scans.isEmpty()) Text("No scans yet.", fontSize = 12.sp)
            scans.forEach {
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text(fmtClock(it.time), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
                    Text(it.text, fontSize = 12.sp)
                }
            }
        }
    }
    val p = pending
    if (p != null) {
        ConfirmDialog(
            "Mark Class $g-$sec as ${p.label}?",
            "This overwrites today's attendance for every active student in the section.",
            "Apply",
            onConfirm = {
                repo.setSectionAttendance(secKey(g, sec[0]), p)
                pending = null
                toast("Class $g-$sec marked ${p.label}")
            },
            onDismiss = { pending = null }
        )
    }
}

// ------------------------------------------------------------------------- template editor
@Composable
private fun TemplateTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val template by repo.waTemplate.collectAsStateWithLifecycle()
    val students by repo.students.collectAsStateWithLifecycle()
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val parents by repo.parents.collectAsStateWithLifecycle()
    var text by remember(template) { mutableStateOf(template) }
    val sample = remember(students, attendance) { students.firstOrNull { attendance[it.id] == AttStatus.ABSENT } ?: students.first() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard {
            SectionTitle("Absence message template", ur = "پیغام کا سانچہ")
            Text("Tap a placeholder to insert it. It is replaced for each parent when the alert is sent.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            AppField(text, { text = it }, "Template", singleLine = false, minLines = 5)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WA_PLACEHOLDERS.forEach { ph -> AssistChip(onClick = { text += ph }, label = { Text(ph, fontSize = 11.sp) }) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { repo.setWaTemplate(text); toast("Template saved — used by every WhatsApp alert") }, enabled = text.isNotBlank()) { Text("Save template") }
                OutlinedButton(onClick = { text = DEFAULT_WA_TEMPLATE; toast("Default template restored (tap Save to apply)") }) { Text("Reset") }
            }
        }
        AppCard {
            SectionTitle("Live preview", ur = "پیش منظر")
            Text("Sample: ${sample.name}, ${sample.classLabel}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(renderWaTemplate(text, sample, parents[sample.parentId], AttStatus.ABSENT), fontSize = 13.sp)
        }
    }
}

// ------------------------------------------------------------------------- audit log
@Composable
private fun AuditTab(vm: AppViewModel) {
    val audit by vm.repo.audit.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<AuditType?>(null) }
    val list = remember(audit, filter) { audit.filter { filter == null || it.type == filter }.take(120) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { SelectChips(listOf<AuditType?>(null) + AuditType.values().toList(), filter, { it?.name?.lowercase()?.replaceFirstChar { c -> c.uppercase() } ?: "All" }, { filter = it }) }
        item { Text("Live audit log · ${audit.size} events", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (list.isEmpty()) item { EmptyState("No events recorded.") }
        items(list, key = { it.id }) { a ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(
                        a.type.name.lowercase().replaceFirstChar { it.uppercase() },
                        when (a.type) {
                            AuditType.WHATSAPP -> Tone.Emerald
                            AuditType.ATTENDANCE -> Tone.Indigo
                            AuditType.SCAN -> Tone.Sky
                            AuditType.SYSTEM -> Tone.Slate
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    Text("${fmtClock(a.time)} · ${a.actor}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Text(a.text, fontSize = 12.sp)
            }
        }
    }
}
