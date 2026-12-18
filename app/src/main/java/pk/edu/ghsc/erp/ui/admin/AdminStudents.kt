@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pk.edu.ghsc.erp.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.ImportResult
import pk.edu.ghsc.erp.data.ImportRow
import pk.edu.ghsc.erp.data.Role
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.VisitorType
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.FormDialog
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.PagerBar
import pk.edu.ghsc.erp.ui.components.SearchBox
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.attTone
import pk.edu.ghsc.erp.ui.components.rememberFilePicker
import pk.edu.ghsc.erp.ui.components.rememberFileSaver
import pk.edu.ghsc.erp.ui.shared.StudentProfileSheet
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.Importer
import pk.edu.ghsc.erp.util.Platform
import pk.edu.ghsc.erp.util.fmtNum
import pk.edu.ghsc.erp.util.fmtPhone
import pk.edu.ghsc.erp.util.validCnic
import pk.edu.ghsc.erp.util.validMobile

@Composable
fun AdminStudentsScreen(vm: AppViewModel, initialTab: Int) {
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Students, Admissions & Front Desk", "طلباء و فرنٹ ڈیسک")
        }
        AppTabs(
            listOf("Directory" to "طلباء", "Import Wizard" to "امپورٹ", "Front Desk" to "فرنٹ ڈیسک", "Gate Pass" to "گیٹ پاس"),
            tab
        ) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> DirectoryTab(vm)
                1 -> ImportTab(vm)
                2 -> FrontDeskTab(vm)
                else -> GatePassTab(vm)
            }
        }
    }
}

// ------------------------------------------------------------------------- directory (2,048+ rows, paginated)
@Composable
private fun DirectoryTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val students by repo.students.collectAsStateWithLifecycle()
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    var q by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf(0) }
    var section by remember { mutableStateOf("All") }
    var tb by remember { mutableStateOf("All") }
    var page by remember(q, grade, section, tb) { mutableStateOf(0) }
    var profile by remember { mutableStateOf<String?>(null) }
    var bulk by remember { mutableStateOf(false) }

    val filtered = remember(students, q, grade, section, tb) {
        val t = q.trim().lowercase()
        students.filter { s ->
            (grade == 0 || s.grade == grade) &&
                (section == "All" || s.section.toString() == section) &&
                (tb == "All" || (tb == "Issued") == s.textbookIssued) &&
                (t.isEmpty() || s.rollNo.startsWith(t) || s.id.lowercase().contains(t) ||
                    s.name.lowercase().contains(t) || s.fatherName.lowercase().contains(t))
        }
    }
    val pageSize = 25
    val pages = (filtered.size + pageSize - 1) / pageSize
    val p = page.coerceIn(0, (pages - 1).coerceAtLeast(0))
    val pageItems = remember(filtered, p) { filtered.drop(p * pageSize).take(pageSize) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SearchBox(q, { q = it }, "Roll #, name, father's name or ID") }
        item { SelectChips((0..12).toList(), grade, { if (it == 0) "All grades" else "Grade $it" }, { grade = it }) }
        item { SelectChips(listOf("All", "A", "B", "C", "D"), section, { if (it == "All") "All sections" else "Section $it" }, { section = it }) }
        item { SelectChips(listOf("All", "Issued", "Pending"), tb, { "Textbooks: $it" }, { tb = it }) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${fmtNum(filtered.size)} of ${fmtNum(students.size)} students", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { bulk = true }) { Text("Issue free textbooks", fontSize = 12.sp) }
            }
        }
        if (pageItems.isEmpty()) item { EmptyState("No students match these filters.") }
        items(pageItems, key = { it.id }) { s -> StudentRow(s, attendance[s.id]) { profile = s.id } }
        item { PagerBar(p, pages, filtered.size, { page = it }) }
    }

    val pid = profile
    if (pid != null) StudentProfileSheet(vm, pid, Role.ADMIN) { profile = null }
    if (bulk) {
        var g by remember { mutableStateOf(1) }
        val pending = students.count { it.grade == g && it.active && !it.textbookIssued }
        FormDialog(
            title = "Issue free Punjab Textbooks",
            onDismiss = { bulk = false },
            onConfirm = {
                val n = repo.issueTextbooksForGrade(g)
                bulk = false
                toast("Marked $n students of Grade $g as Issued")
            },
            confirmText = "Mark all Issued",
            confirmEnabled = pending > 0
        ) {
            Text("Marks every pending student of the chosen grade as Issued in the Textbook Board distribution register.", fontSize = 13.sp)
            DropdownField("Grade", (1..12).toList(), g, { "Grade $it" }, { g = it })
            Text("$pending students currently pending in Grade $g.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StudentRow(s: Student, today: pk.edu.ghsc.erp.data.AttStatus?, onClick: () -> Unit) {
    AppCard(onClick = onClick, padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(s.name)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("Roll ${s.rollNo} · ${s.classLabel} · S/o ${s.fatherName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (!s.active) StatusChip("Withdrawn", Tone.Rose) else StatusChip(today?.label ?: "Not marked", attTone(today))
                StatusChip(if (s.textbookIssued) "Books issued" else "Books pending", if (s.textbookIssued) Tone.Emerald else Tone.Amber)
            }
        }
    }
}

// ------------------------------------------------------------------------- bulk admission import wizard
@Composable
private fun ImportTab(vm: AppViewModel) {
    val repo = vm.repo
    val ctx = LocalContext.current
    val toast = LocalToast.current
    val students by repo.students.collectAsStateWithLifecycle()
    val parents by repo.parents.collectAsStateWithLifecycle()
    val existing = remember(students) { students.map { it.bForm }.toHashSet() }
    var rows by remember { mutableStateOf<List<ImportRow>>(emptyList()) }
    var source by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<ImportResult?>(null) }
    val save = rememberFileSaver("text/csv") { ok -> toast(if (ok) "File saved" else "Could not save the file") }
    val pick = rememberFilePicker { uri ->
        val bytes = Platform.readBytes(ctx, uri)
        if (bytes == null) toast("Could not read the selected file")
        else {
            val name = Platform.displayName(ctx, uri)
            val table = try { Importer.parseFile(bytes, name) } catch (e: Exception) { emptyList() }
            if (table.isEmpty()) toast("No readable rows found in $name")
            else {
                rows = Importer.validate(table, existing)
                source = name
                result = null
                toast("Parsed ${rows.size} rows from $name")
            }
        }
    }
    val valid = rows.count { it.valid }
    val invalid = rows.size - valid
    val created = remember(students, result) {
        val r = result
        if (r == null || r.created == 0) emptyList() else {
            val a = r.firstId.removePrefix("STU-").toIntOrNull() ?: 0
            val b = r.lastId.removePrefix("STU-").toIntOrNull() ?: 0
            students.filter { (it.rollNo.toIntOrNull() ?: 0) in a..b }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard {
            SectionTitle("Step 1 · Download the template", ur = "ٹیمپلیٹ")
            Text("Columns: student_name, father_name, grade (1–12), section (A–D), b_form (NADRA 13-digit), parent_mobile (WhatsApp).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { save("admission_template.csv", Importer.TEMPLATE_CSV) }) {
                Icon(Icons.Filled.Download, null)
                Spacer(Modifier.width(6.dp))
                Text("Download CSV template")
            }
        }
        AppCard {
            SectionTitle("Step 2 · Choose roster (.csv / .xlsx)", ur = "فائل منتخب کریں")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { pick() }) {
                    Icon(Icons.Filled.UploadFile, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Pick file")
                }
                OutlinedButton(onClick = {
                    rows = Importer.validate(Importer.SAMPLE_ROWS, existing)
                    source = "built-in sample roster"
                    result = null
                    toast("Loaded the sample roster (includes deliberate errors)")
                }) { Text("Use sample roster") }
            }
        }
        if (rows.isNotEmpty()) {
            AppCard {
                SectionTitle("Step 3 · Validation preview", ur = "جانچ")
                Text("Source: $source", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip("$valid valid", Tone.Emerald)
                    StatusChip("$invalid with errors", if (invalid == 0) Tone.Slate else Tone.Rose)
                }
                Spacer(Modifier.height(8.dp))
                rows.take(60).forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        StatusChip(if (r.valid) "OK" else "Fix", if (r.valid) Tone.Emerald else Tone.Rose)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${r.name.ifBlank { "(no name)" }} · Class ${r.grade}-${r.section}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("S/o ${r.father.ifBlank { "—" }} · ${r.bForm.ifBlank { "no B-Form" }} · ${if (r.mobile.length == 11) fmtPhone(r.mobile) else r.mobile}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!r.valid) Text("Line ${r.line}: " + r.errors.joinToString("; "), fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                if (rows.size > 60) Text("…and ${rows.size - 60} more rows.", fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Text("Login IDs (stu{roll}) and random 8-character passwords are generated automatically; parents are linked by mobile number.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val r = repo.importStudents(rows)
                        result = r
                        rows = emptyList()
                        toast("Imported ${r.created} students (${r.firstId} – ${r.lastId})")
                    },
                    enabled = valid > 0,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Import $valid valid students") }
                TextButton(onClick = { rows = emptyList(); toast("Import cancelled") }, modifier = Modifier.fillMaxWidth()) { Text("Discard preview") }
            }
        }
        val r = result
        if (r != null) {
            AppCard {
                SectionTitle("Import complete ✓", ur = "مکمل")
                Text("${r.created} students added (${r.firstId} – ${r.lastId}). They already appear in the directory, dashboard KPIs and the admissions chart.", fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                if (created.isNotEmpty()) {
                    OutlinedButton(onClick = { save("new_admission_credentials.csv", credentialsCsv(created, parents)) }) {
                        Icon(Icons.Filled.Download, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Export new login credentials")
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------- front desk visitor & inquiry register
@Composable
private fun FrontDeskTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val visitors by repo.visitors.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<VisitorType?>(null) }
    var add by remember { mutableStateOf(false) }
    val list = remember(visitors, filter) { visitors.filter { filter == null || it.type == filter } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip("${visitors.count { it.checkOut == null }} on campus", Tone.Amber)
                StatusChip("${visitors.size} logged today", Tone.Indigo)
                StatusChip("${visitors.count { it.type == VisitorType.INQUIRY }} inquiries", Tone.Sky)
            }
        }
        item {
            Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Log visitor / admission inquiry")
            }
        }
        item { SelectChips(listOf<VisitorType?>(null) + VisitorType.values().toList(), filter, { it?.label ?: "All" }, { filter = it }) }
        if (list.isEmpty()) item { EmptyState("No visitors in this category.") }
        items(list, key = { it.id }) { v ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(v.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("CNIC ${v.cnic} · ${fmtPhone(v.mobile)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(v.type.label, Tone.Indigo)
                }
                Spacer(Modifier.height(4.dp))
                Text("${v.purpose} · meeting: ${v.meeting}", fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("In ${v.checkIn}" + (v.checkOut?.let { " · Out $it" } ?: ""), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (v.checkOut == null) {
                        StatusChip("On campus", Tone.Amber)
                        TextButton(onClick = { repo.checkOutVisitor(v.id); toast("${v.name} checked out") }) { Text("Check out") }
                    } else StatusChip("Checked out", Tone.Emerald)
                }
            }
        }
    }

    if (add) {
        var name by remember { mutableStateOf("") }
        var cnic by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(VisitorType.VISITOR) }
        var purpose by remember { mutableStateOf("") }
        var meeting by remember { mutableStateOf("Principal") }
        val ok = name.trim().length >= 3 && validCnic(cnic) && validMobile(mobile) && purpose.isNotBlank()
        FormDialog(
            title = "Log visitor",
            onDismiss = { add = false },
            onConfirm = {
                repo.addVisitor(name, cnic, mobile.filter { it.isDigit() }, type, purpose, meeting)
                add = false
                toast("${name.trim()} checked in")
            },
            confirmText = "Check in",
            confirmEnabled = ok
        ) {
            AppField(name, { name = it }, "Visitor name")
            AppField(cnic, { cnic = it }, "CNIC (31202-1234567-1)", keyboard = KeyboardType.Number, isError = cnic.isNotEmpty() && !validCnic(cnic), supporting = if (cnic.isNotEmpty() && !validCnic(cnic)) "Format: 5 digits - 7 digits - 1 digit" else null)
            AppField(mobile, { mobile = it }, "Mobile (03XXXXXXXXX)", keyboard = KeyboardType.Phone, isError = mobile.isNotEmpty() && !validMobile(mobile))
            DropdownField("Visit type", VisitorType.values().toList(), type, { it.label }, { type = it })
            AppField(purpose, { purpose = it }, "Purpose of visit", singleLine = false, minLines = 2)
            AppField(meeting, { meeting = it }, "Meeting with")
        }
    }
}

// ------------------------------------------------------------------------- transport gate-pass verification
@Composable
private fun GatePassTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val passes by repo.gatePasses.collectAsStateWithLifecycle()
    val map by repo.studentMap.collectAsStateWithLifecycle()
    var code by remember { mutableStateOf("") }
    var foundId by remember { mutableStateOf<String?>(null) }
    val found = passes.firstOrNull { it.id == foundId }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard {
            SectionTitle("Verify a parent-generated gate pass", ur = "گیٹ پاس کی تصدیق")
            Text("Parents generate a 6-digit pass in their app. The gate guard enters the code before releasing a student.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            AppField(code, { code = it.filter { c -> c.isDigit() }.take(6) }, "6-digit pass code", keyboard = KeyboardType.Number)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val p = passes.firstOrNull { it.code == code.trim() }
                    foundId = p?.id
                    toast(if (p == null) "No gate pass found for code $code" else "Gate pass found")
                },
                enabled = code.length == 6
            ) { Text("Verify code") }
        }
        if (found != null) {
            val st = map[found.studentId]
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pass ${found.code}", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    StatusChip(found.status, when (found.status) { "Active" -> Tone.Emerald; "Used" -> Tone.Slate; else -> Tone.Rose })
                }
                Text("${st?.name ?: found.studentId} · ${st?.classLabel ?: ""}", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("Reason: ${found.reason}", fontSize = 12.sp)
                Text("Mode: ${found.mode} · Pickup by: ${found.pickupPerson}", fontSize = 12.sp)
                Text("Valid: ${found.date} at ${found.time}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (found.status == "Active") {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { repo.setGatePassStatus(found.id, "Used"); toast("Student released — pass marked Used") }) { Text("Release student") }
                        OutlinedButton(onClick = { repo.setGatePassStatus(found.id, "Cancelled"); toast("Gate pass cancelled") }) { Text("Cancel pass") }
                    }
                }
            }
        }
        SectionTitle("All gate passes (${passes.size})")
        if (passes.isEmpty()) EmptyState("No gate passes generated yet. Log in as the demo parent and create one from Connect → Gate-Pass.")
        passes.forEach { p ->
            val st = map[p.studentId]
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${st?.name ?: p.studentId} · ${p.date} ${p.time}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("${p.reason} · ${p.pickupPerson}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(p.status, when (p.status) { "Active" -> Tone.Emerald; "Used" -> Tone.Slate; else -> Tone.Rose })
                }
            }
        }
    }
}
