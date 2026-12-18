@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import pk.edu.ghsc.erp.data.Role
import pk.edu.ghsc.erp.data.SCHOOL_NAME
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.attendanceStats
import pk.edu.ghsc.erp.data.gradeLetter
import pk.edu.ghsc.erp.data.overallTermPct
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.ConfirmDialog
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.FormDialog
import pk.edu.ghsc.erp.ui.components.InfoDialog
import pk.edu.ghsc.erp.ui.components.LabeledValue
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.attTone
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.Platform
import pk.edu.ghsc.erp.util.fmtDate
import pk.edu.ghsc.erp.util.fmtIso
import pk.edu.ghsc.erp.util.fmtPhone
import pk.edu.ghsc.erp.util.maskId
import pk.edu.ghsc.erp.util.maskPhone
import java.time.LocalDate

/** Full student profile. Admin gets edit actions; teachers see a privacy-aware read-only view. */
@Composable
fun StudentProfileSheet(vm: AppViewModel, studentId: String, viewer: Role, onDismiss: () -> Unit) {
    val repo = vm.repo
    val ctx = LocalContext.current
    val toast = LocalToast.current
    val map by repo.studentMap.collectAsStateWithLifecycle()
    val parents by repo.parents.collectAsStateWithLifecycle()
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val fullAccess by repo.teacherFullAccess.collectAsStateWithLifecycle()
    val loans by repo.loans.collectAsStateWithLifecycle()
    val marks by repo.marks.collectAsStateWithLifecycle()

    var newPassword by remember { mutableStateOf<String?>(null) }
    var confirmWithdraw by remember { mutableStateOf(false) }
    var issueBook by remember { mutableStateOf(false) }

    val s = map[studentId]
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        if (s == null) {
            EmptyState("Student record not found.")
            return@ModalBottomSheet
        }
        val parent = parents[s.parentId]
        val restricted = viewer == Role.TEACHER && !fullAccess
        val today = attendance[s.id]
        val stats = attendanceStats(s.id, today)
        val pct = overallTermPct(marks, s, Term.MID)
        val myLoans = loans.filter { it.studentId == s.id }.sortedBy { it.returned }

        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(s.name, diameter = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Roll ${s.rollNo} · ${s.id} · ${s.classLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(if (s.active) "Active" else "Withdrawn", if (s.active) Tone.Emerald else Tone.Rose)
                StatusChip(if (s.textbookIssued) "Textbooks Issued" else "Textbooks Pending", if (s.textbookIssued) Tone.Emerald else Tone.Amber)
                StatusChip(if (s.peefEligible) "PEEF Eligible" else "PEEF: Not eligible", if (s.peefEligible) Tone.Indigo else Tone.Slate)
            }
            if (restricted) {
                StatusChip("Restricted Privacy Mode — sensitive fields hidden by the Principal", Tone.Amber)
            }
            Divider(Modifier.padding(vertical = 4.dp))

            LabeledValue("Father's name", s.fatherName)
            LabeledValue("NADRA B-Form", if (restricted) maskId(s.bForm) else s.bForm)
            LabeledValue("Date of birth", if (s.dob.isBlank()) "—" else fmtIso(s.dob))
            LabeledValue("Address", if (restricted) "Hidden (privacy mode)" else s.address)
            LabeledValue("Parent / WhatsApp", if (parent == null) "—" else if (restricted) "${parent.name} · ${maskPhone(parent.phone)}" else "${parent.name} · ${fmtPhone(parent.phone)}")
            if (viewer == Role.ADMIN) {
                LabeledValue("Student login", "${s.loginId}  /  password: ${s.password}")
                LabeledValue("Parent login", if (parent == null) "—" else "${parent.loginId}  /  password: ${parent.password}")
            }
            LabeledValue("Admitted", s.admissionYear.toString())
            LabeledValue("Today", today?.label ?: "Not marked")
            LabeledValue("Attendance", "${stats.pct}%  (${stats.absent} absent, ${stats.late} late in 60 days)")
            LabeledValue("Mid-Term result", "$pct%  ·  Grade ${gradeLetter(pct)}")

            Divider(Modifier.padding(vertical = 4.dp))
            if (parent != null && s.active) {
                Button(
                    onClick = {
                        val msg = "Assalam o Alaikum ${parent.name}, this is a message from $SCHOOL_NAME regarding ${s.name} (${s.classLabel}, Roll ${s.rollNo})."
                        if (Platform.openWhatsApp(ctx, parent.phone, msg)) toast("Opening WhatsApp for ${parent.name}")
                        else toast("WhatsApp is not installed on this device")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Chat, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Message parent on WhatsApp")
                }
            }

            if (viewer == Role.ADMIN) {
                SectionTitle("Admin actions", ur = "ایڈمن اختیارات", modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Free Punjab Textbooks issued", fontSize = 14.sp)
                        Text("Textbook Board distribution register", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = s.textbookIssued, onCheckedChange = {
                        repo.setTextbook(s.id, it)
                        toast(if (it) "Textbooks marked Issued for ${s.name}" else "Textbooks marked Pending for ${s.name}")
                    })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PEEF merit stipend eligible", fontSize = 14.sp)
                        Text("Punjab Educational Endowment Fund", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = s.peefEligible, onCheckedChange = {
                        repo.setPeef(s.id, it)
                        toast(if (it) "${s.name} marked PEEF eligible" else "PEEF eligibility removed")
                    })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { newPassword = repo.resetPassword(s.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Key, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Reset password", fontSize = 12.sp)
                    }
                    if (s.active) {
                        OutlinedButton(onClick = { confirmWithdraw = true }, modifier = Modifier.weight(1f)) { Text("Withdraw student", fontSize = 12.sp) }
                    } else {
                        OutlinedButton(onClick = { repo.readmitStudent(s.id); toast("${s.name} re-admitted") }, modifier = Modifier.weight(1f)) { Text("Re-admit", fontSize = 12.sp) }
                    }
                }

                SectionTitle("Library loans", ur = "لائبریری", modifier = Modifier.padding(top = 8.dp))
                if (myLoans.isEmpty()) Text("No library records.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                myLoans.take(6).forEach { l ->
                    val overdue = !l.returned && l.due.isBefore(LocalDate.now())
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(l.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text("Due ${fmtDate(l.due)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (l.returned) StatusChip("Returned", Tone.Emerald)
                        else {
                            StatusChip(if (overdue) "Overdue" else "Issued", if (overdue) Tone.Rose else Tone.Amber)
                            TextButton(onClick = { repo.returnLoan(l.id); toast("\"${l.title}\" marked returned") }) { Text("Return") }
                        }
                    }
                }
                OutlinedButton(onClick = { issueBook = true }, modifier = Modifier.fillMaxWidth()) { Text("Issue a library book") }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        }

        if (newPassword != null) {
            InfoDialog("Password reset", "New password for ${s.name} (${s.loginId}):\n\n$newPassword\n\nShare it with the student or parent securely.") { newPassword = null }
        }
        if (confirmWithdraw) {
            ConfirmDialog(
                "Withdraw ${s.name}?",
                "The student account will be deactivated and counted in this month's withdrawals. You can re-admit later.",
                "Withdraw",
                onConfirm = { repo.withdrawStudent(s.id); confirmWithdraw = false; toast("${s.name} withdrawn") },
                onDismiss = { confirmWithdraw = false }
            )
        }
        if (issueBook) {
            var title by remember { mutableStateOf("") }
            var author by remember { mutableStateOf("") }
            FormDialog(
                title = "Issue library book",
                onDismiss = { issueBook = false },
                onConfirm = {
                    repo.issueLoan(s.id, title, author.ifBlank { "Unknown" })
                    issueBook = false
                    toast("\"${title.trim()}\" issued to ${s.name} for 14 days")
                },
                confirmText = "Issue",
                confirmEnabled = title.isNotBlank()
            ) {
                AppField(title, { title = it }, "Book title")
                AppField(author, { author = it }, "Author")
            }
        }
    }
}
