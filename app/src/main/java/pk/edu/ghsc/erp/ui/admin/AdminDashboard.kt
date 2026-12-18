@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import pk.edu.ghsc.erp.data.ReqStatus
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.TicketStatus
import pk.edu.ghsc.erp.data.gradeStats
import pk.edu.ghsc.erp.data.subjectAverages
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.GroupedBarChart
import pk.edu.ghsc.erp.ui.components.HBarChart
import pk.edu.ghsc.erp.ui.components.KpiCard
import pk.edu.ghsc.erp.ui.components.Legend
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.ui.theme.toneColors
import pk.edu.ghsc.erp.util.fmtClock
import pk.edu.ghsc.erp.util.fmtLongDate
import pk.edu.ghsc.erp.util.fmtNum
import java.time.LocalDate

@Composable
fun AdminDashboardScreen(vm: AppViewModel) {
    val repo = vm.repo
    val students by repo.students.collectAsStateWithLifecycle()
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val teachers by repo.teachers.collectAsStateWithLifecycle()
    val staff by repo.staff.collectAsStateWithLifecycle()
    val marks by repo.marks.collectAsStateWithLifecycle()
    val ledger by repo.ledger.collectAsStateWithLifecycle()
    val leaves by repo.leaves.collectAsStateWithLifecycle()
    val complaints by repo.complaints.collectAsStateWithLifecycle()
    val certReq by repo.certRequests.collectAsStateWithLifecycle()
    val audit by repo.audit.collectAsStateWithLifecycle()
    val toast = LocalToast.current

    var gradeSel by remember { mutableStateOf(9) }
    var monthSel by remember { mutableStateOf(ledger.size - 1) }
    var term by remember { mutableStateOf(Term.MID) }

    val active = remember(students) { students.count { it.active } }
    val gStats = remember(students, attendance) { gradeStats(students, attendance) }
    val markedTotal = gStats.sumOf { it.marked }
    val presentTotal = gStats.sumOf { it.present }
    val attPct = if (markedTotal == 0) 0 else presentTotal * 100 / markedTotal
    val issued = remember(students) { students.count { it.active && it.textbookIssued } }
    val subj = remember(students, marks, term) { subjectAverages(students, marks, term).sortedByDescending { it.second } }
    val sel = gStats.getOrNull(gradeSel)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleHeader("Analytics & Exam Dashboard", "ڈیش بورڈ و امتحانات", sub = fmtLongDate(LocalDate.now()) + " · Live from all portals")

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Enrolled students", fmtNum(active), Icons.Filled.People, Tone.Indigo, Modifier.weight(1f), "48 sections · Grades 1–12")
            KpiCard("Today's smart attendance", "$attPct%", Icons.Filled.HowToReg, if (attPct >= 90) Tone.Emerald else Tone.Amber, Modifier.weight(1f), "${fmtNum(presentTotal)} of ${fmtNum(markedTotal)} marked")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Teaching & support staff", (teachers.size + staff.size).toString(), Icons.Filled.Group, Tone.Sky, Modifier.weight(1f), "${teachers.size} teachers · ${staff.size} support")
            KpiCard("Free textbooks issued", fmtNum(issued), Icons.Filled.MenuBook, Tone.Emerald, Modifier.weight(1f), "${fmtNum(active - issued)} pending")
        }

        // ---- needs attention
        val pendLeaves = leaves.count { it.status == ReqStatus.PENDING }
        val openComplaints = complaints.count { it.status != TicketStatus.RESOLVED }
        val pendCerts = certReq.count { it.status == "Pending" }
        AppCard {
            SectionTitle("Needs your attention", ur = "فوری توجہ")
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { vm.go("hr", 2) }, label = { Text("$pendLeaves leave requests", fontSize = 12.sp) })
                AssistChip(onClick = { vm.go("acad", 3) }, label = { Text("$openComplaints complaints", fontSize = 12.sp) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { vm.go("certs", 1) }, label = { Text("$pendCerts certificate requests", fontSize = 12.sp) })
                AssistChip(onClick = { vm.go("students", 1) }, label = { Text("Import admissions", fontSize = 12.sp) })
            }
        }

        // ---- chart 1
        AppCard {
            SectionTitle("Grade-Wise Enrollment vs. Daily Attendance", ur = "گریڈ وار حاضری")
            Spacer(Modifier.height(6.dp))
            Legend(listOf("Enrolled" to MaterialTheme.colorScheme.primary, "Present today" to toneColors(Tone.Emerald).fg))
            Spacer(Modifier.height(8.dp))
            GroupedBarChart(
                labels = gStats.map { it.grade.toString() },
                a = gStats.map { it.enrolled },
                b = gStats.map { it.present },
                colorA = MaterialTheme.colorScheme.primary,
                colorB = toneColors(Tone.Emerald).fg,
                selected = gradeSel,
                onSelect = { gradeSel = it }
            )
            if (sel != null) {
                Text(
                    "Grade ${sel.grade}: ${sel.enrolled} enrolled · ${sel.present} present (${sel.pct}%) · ${sel.enrolled - sel.present} absent / excused",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // ---- chart 2
        AppCard {
            SectionTitle("Dashboard for Progress of Exams", ur = "امتحانی پیش رفت")
            Text("Subject-wise average percentage across the school", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            SelectChips(Term.values().toList(), term, { it.short }, { term = it })
            Spacer(Modifier.height(10.dp))
            HBarChart(subj, MaterialTheme.colorScheme.primary)
            if (subj.size >= 2) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip("Strongest: ${subj.first().first} ${subj.first().second}%", Tone.Emerald)
                    StatusChip("Weakest: ${subj.last().first} ${subj.last().second}%", Tone.Rose)
                }
            }
        }

        // ---- chart 3
        AppCard {
            SectionTitle("Students Admission vs. Withdrawal Summary", ur = "داخلہ و اخراج")
            Spacer(Modifier.height(6.dp))
            Legend(listOf("Admissions" to MaterialTheme.colorScheme.primary, "Withdrawals" to toneColors(Tone.Rose).fg))
            Spacer(Modifier.height(8.dp))
            GroupedBarChart(
                labels = ledger.map { it.label },
                a = ledger.map { it.admissions },
                b = ledger.map { it.withdrawals },
                colorA = MaterialTheme.colorScheme.primary,
                colorB = toneColors(Tone.Rose).fg,
                selected = monthSel,
                onSelect = { monthSel = it }
            )
            ledger.getOrNull(monthSel)?.let { m ->
                Text("${m.label}: ${m.admissions} admitted · ${m.withdrawals} withdrawn · net ${m.admissions - m.withdrawals}", fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
            }
            val adm = ledger.sumOf { it.admissions }
            val wd = ledger.sumOf { it.withdrawals }
            Text("Last 12 months: $adm admitted, $wd withdrawn (net ${adm - wd}).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // ---- live activity
        AppCard {
            SectionTitle("Live activity", ur = "تازہ سرگرمی")
            Spacer(Modifier.height(6.dp))
            audit.take(6).forEach {
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                    Text(fmtClock(it.time), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp))
                    Text(it.text, fontSize = 12.sp)
                }
            }
            AssistChip(onClick = { vm.go("attendance", 3); toast("Opening audit log") }, label = { Text("Open attendance & audit log", fontSize = 12.sp) })
        }
        Spacer(Modifier.height(8.dp))
    }
}
