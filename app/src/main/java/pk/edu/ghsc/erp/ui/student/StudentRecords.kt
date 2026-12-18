@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.student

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
import androidx.compose.material.icons.filled.Print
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.CertType
import pk.edu.ghsc.erp.data.IssuedCert
import pk.edu.ghsc.erp.data.ttKey
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.shared.CalendarList
import pk.edu.ghsc.erp.ui.shared.CenteredNote
import pk.edu.ghsc.erp.ui.shared.CircularCard
import pk.edu.ghsc.erp.ui.shared.HallTicketView
import pk.edu.ghsc.erp.ui.shared.HtmlPreviewDialog
import pk.edu.ghsc.erp.ui.shared.LibraryList
import pk.edu.ghsc.erp.ui.shared.MarkSheetView
import pk.edu.ghsc.erp.ui.shared.TimetableGrid
import pk.edu.ghsc.erp.ui.shared.certHtml
import pk.edu.ghsc.erp.ui.shared.draftSerial
import pk.edu.ghsc.erp.ui.shared.periodAt
import pk.edu.ghsc.erp.ui.shared.rememberFocusStudent
import pk.edu.ghsc.erp.ui.shared.rememberPrinter
import pk.edu.ghsc.erp.ui.shared.visibleCirculars
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.fmtIso
import java.time.LocalDate
import java.time.LocalTime

// ------------------------------------------------------------------------- timetable & academic calendar
@Composable
fun StudentTimetableScreen(vm: AppViewModel, initialTab: Int) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("Student profile not found.")
        return
    }
    var tab by remember { mutableStateOf(initialTab) }
    val tt by vm.repo.timetable.collectAsStateWithLifecycle()
    val teachers by vm.repo.teachers.collectAsStateWithLifecycle()
    val events by vm.repo.events.collectAsStateWithLifecycle()
    val byId = remember(teachers) { teachers.associateBy { it.id } }
    val now = LocalTime.now()
    val dayIdx = LocalDate.now().dayOfWeek.value - 1

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Timetable & Calendar", "ٹائم ٹیبل و کیلنڈر", sub = s.classLabel)
        }
        AppTabs(listOf("Timetable" to "ٹائم ٹیبل", "Academic Calendar" to "کیلنڈر"), tab) { tab = it }
        if (tab == 0) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TimetableGrid(
                    cell = { d, p ->
                        tt[ttKey(s.grade, s.section, d, p)]?.let { e ->
                            e.subject to (e.teacherId?.let { id -> byId[id]?.name?.substringAfter(' ') } ?: "")
                        }
                    },
                    highlightDay = dayIdx.takeIf { it in 0..5 },
                    highlightPeriod = periodAt(now.hour * 60 + now.minute)
                )
                Text("Today's column and the running period are highlighted.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp)) { item { CalendarList(events) } }
        }
    }
}

// ------------------------------------------------------------------------- mark sheet, hall ticket, bonafide
@Composable
fun StudentResultsScreen(vm: AppViewModel, initialTab: Int) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("Student profile not found.")
        return
    }
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Results & Certificates", "نتائج و اسناد")
        }
        AppTabs(listOf("Mark Sheet" to "مارک شیٹ", "Hall Ticket" to "رول نمبر سلپ", "Certificates" to "سرٹیفکیٹ"), tab) { tab = it }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (tab) {
                0 -> item { MarkSheetView(vm, s) }
                1 -> item { HallTicketView(vm, s) }
                else -> item { CertificatesPanel(vm, s) }
            }
        }
    }
}

private val BONAFIDE_PURPOSES = listOf(
    "General purpose",
    "Bank account opening",
    "PEEF stipend / scholarship application",
    "NADRA B-Form / CNIC application",
    "Passport application",
    "Transport / concession"
)

@Composable
private fun CertificatesPanel(vm: AppViewModel, s: pk.edu.ghsc.erp.data.Student) {
    val issued by vm.repo.issuedCerts.collectAsStateWithLifecycle()
    val print = rememberPrinter()
    var purpose by remember { mutableStateOf(BONAFIDE_PURPOSES.first()) }
    var preview by remember { mutableStateOf<Pair<String, String>?>(null) }
    val mine = remember(issued, s.id) { issued.filter { it.studentId == s.id } }
    val officialBonafide = mine.firstOrNull { it.type == CertType.BONAFIDE }
    val serial = officialBonafide?.serial ?: draftSerial(CertType.BONAFIDE, s)
    val html = certHtml(vm, CertType.BONAFIDE, s, serial, purpose)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppCard {
            Text("Bonafide Certificate · بونافائیڈ سرٹیفکیٹ", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Proof that you are a regular student of Government High School Comprehensive, Rahim Yar Khan. Free of charge.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            DropdownField("Purpose", BONAFIDE_PURPOSES, purpose, { it }, { purpose = it })
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(if (officialBonafide != null) "Official copy issued" else "Self-service copy", if (officialBonafide != null) Tone.Emerald else Tone.Amber)
                Text(serial, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { preview = "Bonafide Certificate" to html }, modifier = Modifier.weight(1f)) { Text("Preview") }
                Button(onClick = { print("Bonafide ${s.rollNo}", html) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Print, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Print / PDF")
                }
            }
            if (officialBonafide == null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Institutions may ask for the stamped copy — ask your parent to request it from Certificates in the Parent portal.",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SectionTitle("Issued by the school office", ur = "جاری شدہ اسناد")
        if (mine.isEmpty()) EmptyState("No certificates have been issued to you yet.")
        mine.forEach { c -> IssuedRow(vm, s, c, print) { t, h -> preview = t to h } }
    }

    val p = preview
    if (p != null) HtmlPreviewDialog(p.first, p.second) { preview = null }
}

@Composable
private fun IssuedRow(vm: AppViewModel, s: pk.edu.ghsc.erp.data.Student, c: IssuedCert, print: (String, String) -> Unit, onPreview: (String, String) -> Unit) {
    AppCard(padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(c.type.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${c.serial} · issued ${fmtIso(c.issuedOn)} by ${c.issuedBy}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusChip("Issued", Tone.Emerald)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onPreview(c.type.label, certHtml(vm, c.type, s, c.serial)) }) { Text("Preview") }
            Button(onClick = { print("${c.type.label} ${s.rollNo}", certHtml(vm, c.type, s, c.serial)) }) { Text("Print / PDF") }
        }
    }
}

// ------------------------------------------------------------------------- LMS download center
@Composable
fun StudentDownloadsScreen(vm: AppViewModel) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("Student profile not found.")
        return
    }
    val circulars by vm.repo.circulars.collectAsStateWithLifecycle()
    var cat by remember { mutableStateOf("All") }
    val mine = remember(circulars, s) { visibleCirculars(circulars, s, "STUDENTS") }
    val cats = remember(mine) { listOf("All") + mine.map { it.category }.distinct() }
    val shownCat = if (cat in cats) cat else "All"
    val list = mine.filter { shownCat == "All" || it.category == shownCat }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ModuleHeader("Download Center", "ڈاؤن لوڈ سینٹر", sub = "Circulars, notes and worksheets for ${s.classLabel}") }
        item { SelectChips(cats, shownCat, { it }, { cat = it }) }
        item { Text("${list.size} documents", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (list.isEmpty()) item { EmptyState("No documents in this category.") }
        items(list, key = { it.id }) { c -> CircularCard(c) }
    }
}

// ------------------------------------------------------------------------- library loans
@Composable
fun StudentLibraryScreen(vm: AppViewModel) {
    val s = rememberFocusStudent(vm)
    if (s == null) {
        CenteredNote("Student profile not found.")
        return
    }
    val loans by vm.repo.loans.collectAsStateWithLifecycle()
    val mine = remember(loans, s.id) { loans.filter { it.studentId == s.id } }
    val today = LocalDate.now()
    val out = mine.count { !it.returned }
    val overdue = mine.count { !it.returned && it.due.isBefore(today) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ModuleHeader("Library Loans", "لائبریری", sub = "Books are lent free of charge for 14 days") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip("$out borrowed", if (out > 0) Tone.Indigo else Tone.Slate)
                StatusChip("$overdue overdue", if (overdue > 0) Tone.Rose else Tone.Emerald)
                StatusChip("${mine.size - out} returned", Tone.Slate)
            }
        }
        item { LibraryList(mine) }
    }
}
