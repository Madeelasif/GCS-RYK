@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.ACTIVITY_GAMES
import pk.edu.ghsc.erp.data.ACTIVITY_LIBRARY
import pk.edu.ghsc.erp.data.CalEvent
import pk.edu.ghsc.erp.data.CertType
import pk.edu.ghsc.erp.data.Circular
import pk.edu.ghsc.erp.data.DAYS_SHORT
import pk.edu.ghsc.erp.data.DiaryEntry
import pk.edu.ghsc.erp.data.LibraryLoan
import pk.edu.ghsc.erp.data.PERIODS
import pk.edu.ghsc.erp.data.PERIOD_TIMES
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.UPCOMING_EXAM
import pk.edu.ghsc.erp.data.buildDateSheet
import pk.edu.ghsc.erp.data.gpaOf
import pk.edu.ghsc.erp.data.gradeLetter
import pk.edu.ghsc.erp.data.hhmm
import pk.edu.ghsc.erp.data.marksFor
import pk.edu.ghsc.erp.data.percentOf
import pk.edu.ghsc.erp.data.positionInClass
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.HBarChart
import pk.edu.ghsc.erp.ui.components.HtmlPaper
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.CertificateHtml
import pk.edu.ghsc.erp.util.Platform
import pk.edu.ghsc.erp.util.fmtDate
import pk.edu.ghsc.erp.util.fmtIso
import pk.edu.ghsc.erp.util.fmtLongDate
import pk.edu.ghsc.erp.util.fmtShortDate
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// ------------------------------------------------------------------------- printing & previews
/** Hands generated HTML to the Android Print Framework (print or "Save as PDF"). */
@Composable
fun rememberPrinter(): (String, String) -> Unit {
    val ctx = LocalContext.current
    val toast = LocalToast.current
    return remember(ctx) {
        { job: String, html: String ->
            if (Platform.printHtml(ctx, job, html)) toast("Preparing \"$job\" — choose Save as PDF or a printer")
            else toast("Printing is not available on this device")
        }
    }
}

@Composable
fun HtmlPreviewDialog(title: String, html: String, onDismiss: () -> Unit) {
    val print = rememberPrinter()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(10.dp), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                HtmlPaper(html, Modifier.fillMaxWidth().height(480.dp))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { print(title, html) }) {
                        Icon(Icons.Filled.Print, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Print / Save PDF")
                    }
                }
            }
        }
    }
}

fun draftSerial(type: CertType, s: Student) = "GHSC-${type.code}-${LocalDate.now().year}-${s.rollNo}"

/** Builds the printable HTML for any certificate type using live repository data. */
fun certHtml(vm: AppViewModel, type: CertType, s: Student, serial: String, reason: String = "", term: Term = Term.MID): String {
    val repo = vm.repo
    val parent = repo.parentOf(s)
    val marks = repo.marks.value
    val list = if (type == CertType.MARKSHEET) marksFor(marks, s, term) else emptyList()
    val pos = if (type == CertType.MARKSHEET) positionInClass(marks, s, repo.students.value, term) else 0
    val sheet = if (type == CertType.ADMIT_CARD) buildDateSheet(s.grade) else emptyList()
    return CertificateHtml.build(type, s, parent, serial, fmtDate(LocalDate.now()), list, term, pos, sheet, reason)
}

// ------------------------------------------------------------------------- timetable grid
@Composable
fun TimetableGrid(
    cell: (Int, Int) -> Pair<String, String>?,
    modifier: Modifier = Modifier,
    highlightDay: Int? = null,
    highlightPeriod: Int? = null,
    onCellClick: ((Int, Int) -> Unit)? = null
) {
    Column(modifier.horizontalScroll(rememberScrollState())) {
        Row {
            Box(Modifier.width(44.dp))
            for (p in 0 until PERIODS) {
                Column(Modifier.width(98.dp).padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("P${p + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    val (s, e) = PERIOD_TIMES[p]
                    Text("${hhmm(s)}–${hhmm(e)}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (p == 3) Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                    Text("Break", fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        for (d in 0 until DAYS_SHORT.size) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
                    Text(
                        DAYS_SHORT[d],
                        fontSize = 12.sp,
                        fontWeight = if (d == highlightDay) FontWeight.Bold else FontWeight.Medium,
                        color = if (d == highlightDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                for (p in 0 until PERIODS) {
                    val c = cell(d, p)
                    val isNow = d == highlightDay && p == highlightPeriod
                    val activity = c != null && (c.first == ACTIVITY_LIBRARY || c.first == ACTIVITY_GAMES)
                    val bg = when {
                        isNow -> MaterialTheme.colorScheme.primaryContainer
                        c == null -> MaterialTheme.colorScheme.surfaceVariant
                        activity -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        d == highlightDay -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Box(
                        Modifier.padding(2.dp).width(94.dp).height(54.dp).clip(RoundedCornerShape(8.dp)).background(bg)
                            .let { if (onCellClick != null) it.clickable { onCellClick(d, p) } else it }
                            .padding(6.dp)
                    ) {
                        if (c != null) {
                            Column {
                                Text(c.first, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 13.sp)
                                if (c.second.isNotEmpty()) Text(c.second, fontSize = 9.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else Text("—", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                    }
                    if (p == 3) Box(Modifier.width(22.dp))
                }
            }
        }
    }
}

/** Index of the current / next period for the given moment (0..7), or null outside school hours. */
fun periodAt(minutesOfDay: Int): Int? {
    for (i in 0 until PERIODS) if (minutesOfDay >= PERIOD_TIMES[i].first && minutesOfDay < PERIOD_TIMES[i].second) return i
    return null
}

// ------------------------------------------------------------------------- diary
@Composable
fun DiaryFeed(entries: List<DiaryEntry>, emptyText: String = "No diary entries yet.") {
    if (entries.isEmpty()) {
        EmptyState(emptyText)
        return
    }
    val today = LocalDate.now()
    val grouped = entries.groupBy { it.date }.toSortedMap(compareByDescending { it })
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        grouped.forEach { (date, list) ->
            val d = runCatching { LocalDate.parse(date) }.getOrNull()
            val label = when (d) {
                today -> "Today · ${fmtDate(today)}"
                today.minusDays(1) -> "Yesterday · ${fmtDate(today.minusDays(1))}"
                null -> date
                else -> fmtLongDate(d)
            }
            SectionTitle(label)
            list.forEach { e ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(e.subject, Tone.Indigo)
                        Spacer(Modifier.width(8.dp))
                        Text(e.teacherName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Classwork covered", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(e.classwork, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Homework assigned", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(e.homework, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// ------------------------------------------------------------------------- calendar
fun eventTone(type: String): Tone = when (type) {
    "Exam" -> Tone.Rose
    "Holiday" -> Tone.Emerald
    "PTM" -> Tone.Amber
    else -> Tone.Indigo
}

@Composable
fun CalendarList(events: List<CalEvent>) {
    if (events.isEmpty()) {
        EmptyState("No events in the calendar.")
        return
    }
    val today = LocalDate.now()
    val grouped = events.sortedBy { it.date }.groupBy { it.date.year * 100 + it.date.monthValue }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        grouped.forEach { (_, list) ->
            val first = list.first().date
            SectionTitle(first.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + first.year)
            AppCard(padding = 8.dp) {
                list.forEachIndexed { i, e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier.width(48.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(e.date.dayOfMonth.toString(), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(e.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            val days = java.time.temporal.ChronoUnit.DAYS.between(today, e.date)
                            Text(
                                when {
                                    days == 0L -> "Today"
                                    days == 1L -> "Tomorrow"
                                    days > 1 -> "In $days days"
                                    else -> "${-days} days ago"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusChip(e.type, eventTone(e.type))
                    }
                    if (i < list.lastIndex) androidx.compose.material3.Divider()
                }
            }
        }
    }
}

// ------------------------------------------------------------------------- circulars / download center
@Composable
fun CircularCard(c: Circular, onDelete: (() -> Unit)? = null) {
    val print = rememberPrinter()
    val toast = LocalToast.current
    var open by remember { mutableStateOf(false) }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(c.category, if (c.category == "Class Material") Tone.Sky else Tone.Indigo)
            Spacer(Modifier.width(6.dp))
            StatusChip(
                when {
                    c.grade != null && c.section != null -> "Class ${c.grade}-${c.section}"
                    c.grade != null -> "Grade ${c.grade}"
                    else -> c.audience.lowercase().replaceFirstChar { it.uppercase() }
                },
                Tone.Slate
            )
            Spacer(Modifier.weight(1f))
            Text(fmtIso(c.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Text(c.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(c.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
        Spacer(Modifier.height(4.dp))
        Text(
            (if (c.fileName.isNotBlank()) "${c.fileName} · ${c.sizeKb} KB · " else "") + "By ${c.uploadedBy}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { open = true }) {
                Icon(Icons.Filled.Visibility, null)
                Spacer(Modifier.width(6.dp))
                Text("View")
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                toast("Downloading ${c.fileName.ifBlank { c.title }}")
                print(c.title, CertificateHtml.circular(c.title, c.category, c.body, fmtIso(c.date), c.uploadedBy))
            }) {
                Icon(Icons.Filled.Download, null)
                Spacer(Modifier.width(6.dp))
                Text("Download")
            }
            Spacer(Modifier.weight(1f))
            if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete") }
        }
    }
    if (open) HtmlPreviewDialog(c.title, CertificateHtml.circular(c.title, c.category, c.body, fmtIso(c.date), c.uploadedBy)) { open = false }
}

// ------------------------------------------------------------------------- mark sheet / hall ticket
@Composable
fun MarkSheetView(vm: AppViewModel, student: Student) {
    val repo = vm.repo
    val marks by repo.marks.collectAsStateWithLifecycle()
    val students by repo.students.collectAsStateWithLifecycle()
    val print = rememberPrinter()
    var term by remember { mutableStateOf(Term.MID) }
    var preview by remember { mutableStateOf(false) }
    val list = remember(marks, student, term) { marksFor(marks, student, term) }
    val pct = percentOf(list)
    val pos = remember(marks, students, student, term) { positionInClass(marks, student, students, term) }
    val failed = list.any { it.pct < 33 }

    AppCard {
        Text("Official Mark Sheet · مارک شیٹ", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("${student.name} · ${student.classLabel} · Roll ${student.rollNo}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        SelectChips(Term.values().toList(), term, { it.short }, { term = it })
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("$pct%", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Overall", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip("Grade ${gradeLetter(pct)}", if (pct >= 60) Tone.Emerald else if (pct >= 40) Tone.Amber else Tone.Rose)
                    StatusChip("GPA ${"%.2f".format(gpaOf(pct))}", Tone.Indigo)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip("Position $pos", Tone.Sky)
                    StatusChip(if (failed) "Needs improvement" else "Pass", if (failed) Tone.Rose else Tone.Emerald)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        HBarChart(list.map { it.subject to it.pct }, MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        list.forEach { m ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(m.subject, Modifier.weight(1f), fontSize = 13.sp)
                Text("${m.obtained}/${m.total}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(8.dp))
                StatusChip(gradeLetter(m.pct), if (m.pct >= 60) Tone.Emerald else if (m.pct >= 40) Tone.Amber else Tone.Rose)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { preview = true }, modifier = Modifier.weight(1f)) { Text("Preview") }
            Button(
                onClick = { print("Mark Sheet ${student.rollNo}", certHtml(vm, CertType.MARKSHEET, student, draftSerial(CertType.MARKSHEET, student), term = term)) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Print, null)
                Spacer(Modifier.width(6.dp))
                Text("Print / PDF")
            }
        }
    }
    if (preview) HtmlPreviewDialog("Mark Sheet — ${student.name}", certHtml(vm, CertType.MARKSHEET, student, draftSerial(CertType.MARKSHEET, student), term = term)) { preview = false }
}

@Composable
fun HallTicketView(vm: AppViewModel, student: Student) {
    val print = rememberPrinter()
    var preview by remember { mutableStateOf(false) }
    val sheet = remember(student.grade) { buildDateSheet(student.grade) }
    AppCard {
        Text("Exam Hall Ticket · رول نمبر سلپ", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(UPCOMING_EXAM, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text("${student.name} · ${student.classLabel} · Roll ${student.rollNo}", fontSize = 13.sp)
        Text("B-Form: ${student.bForm}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        sheet.forEach {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(it.subject, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(fmtLongDate(it.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(it.time, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { preview = true }, modifier = Modifier.weight(1f)) { Text("View ticket") }
            Button(
                onClick = { print("Admit Card ${student.rollNo}", certHtml(vm, CertType.ADMIT_CARD, student, draftSerial(CertType.ADMIT_CARD, student))) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Print, null)
                Spacer(Modifier.width(6.dp))
                Text("Print / PDF")
            }
        }
    }
    if (preview) HtmlPreviewDialog("Admit Card — ${student.name}", certHtml(vm, CertType.ADMIT_CARD, student, draftSerial(CertType.ADMIT_CARD, student))) { preview = false }
}

// ------------------------------------------------------------------------- library
@Composable
fun LibraryList(loans: List<LibraryLoan>, onReturn: ((LibraryLoan) -> Unit)? = null) {
    if (loans.isEmpty()) {
        EmptyState("No library records.")
        return
    }
    val today = LocalDate.now()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        loans.sortedWith(compareBy<LibraryLoan> { it.returned }.thenBy { it.due }).forEach { l ->
            val left = java.time.temporal.ChronoUnit.DAYS.between(today, l.due)
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(l.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(l.author, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Issued ${fmtShortDate(l.issued)} · Due ${fmtShortDate(l.due)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    when {
                        l.returned -> StatusChip("Returned", Tone.Emerald)
                        left < 0 -> StatusChip("Overdue ${-left}d", Tone.Rose)
                        left <= 3 -> StatusChip("Due soon · ${left}d", Tone.Amber)
                        else -> StatusChip("${left} days left", Tone.Indigo)
                    }
                }
                if (!l.returned && onReturn != null) {
                    TextButton(onClick = { onReturn(l) }) { Text("Mark returned") }
                }
            }
        }
    }
}

@Composable
fun CenteredNote(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(8.dp), textAlign = TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
