@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.Parent
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.ConfirmDialog
import pk.edu.ghsc.erp.ui.components.DropdownField
import pk.edu.ghsc.erp.ui.components.InfoDialog
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SearchBox
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.components.rememberFileSaver
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.csvCell
import pk.edu.ghsc.erp.util.fmtNum

/** Credentials sheet for a set of students (and their linked parents). Used by the admission import and the generator. */
fun credentialsCsv(students: List<Student>, parents: Map<String, Parent>): String {
    val sb = StringBuilder()
    sb.append("roll_no,student_id,student_name,class,student_login,student_password,parent_name,parent_mobile,parent_login,parent_password\n")
    for (s in students) {
        val p = parents[s.parentId]
        val cells = listOf(
            s.rollNo, s.id, s.name, s.className, s.loginId, s.password,
            p?.name ?: s.fatherName, p?.phone ?: "", p?.loginId ?: "", p?.password ?: ""
        )
        sb.append(cells.joinToString(",") { csvCell(it) }).append('\n')
    }
    return sb.toString()
}

@Composable
fun AdminCredentialsScreen(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val students by repo.students.collectAsStateWithLifecycle()
    val parents by repo.parents.collectAsStateWithLifecycle()
    val fullAccess by repo.teacherFullAccess.collectAsStateWithLifecycle()

    var grade by remember { mutableStateOf(0) } // 0 = every grade
    var section by remember { mutableStateOf('*') } // '*' = every section
    var includeParents by remember { mutableStateOf(true) }
    var confirmReset by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf<Student?>(null) }
    var fresh by remember { mutableStateOf<Pair<Student, String>?>(null) }
    var lastRun by remember { mutableStateOf<String?>(null) }

    val inScope = remember(students, grade, section) {
        students.filter { it.active && (grade == 0 || it.grade == grade) && (section == '*' || it.section == section) }
    }
    val scopeLabel = remember(grade, section) {
        val g = if (grade == 0) "All grades" else "Grade $grade"
        val s = if (section == '*') "all sections" else "section $section"
        "$g · $s"
    }
    val hits = remember(students, query) {
        val t = query.trim().lowercase()
        if (t.length < 2) emptyList()
        else students.asSequence().filter {
            it.name.lowercase().contains(t) || it.rollNo.startsWith(t) || it.id.lowercase().contains(t) || it.loginId.lowercase().contains(t)
        }.take(8).toList()
    }
    val save = rememberFileSaver("text/csv") { ok -> toast(if (ok) "Credentials CSV saved" else "Could not save the file") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ModuleHeader("Login Credentials & Access", "لاگ ان اور رسائی") }

        // ------------------------------------------------------------ profile access control
        item {
            AppCard {
                SectionTitle("Teacher profile access", ur = "اساتذہ کی رسائی")
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (fullAccess) "Full Profile Access" else "Restricted Privacy Mode",
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (fullAccess) "Teachers see complete profiles of students in their own sections, including parent phone and B-Form."
                            else "Teachers still see their own students, but parent phone numbers and NADRA B-Form numbers are masked.",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = fullAccess, onCheckedChange = {
                        repo.setTeacherFullAccess(it)
                        toast(if (it) "Teachers now have full profile access" else "Privacy mode on — sensitive fields are masked for teachers")
                    })
                }
                Spacer(Modifier.height(6.dp))
                StatusChip(if (fullAccess) "Full access" else "Privacy mode", if (fullAccess) Tone.Amber else Tone.Emerald)
            }
        }

        // ------------------------------------------------------------ bulk generator
        item {
            AppCard {
                SectionTitle("Bulk credential generator", ur = "پاس ورڈ جنریٹر")
                Spacer(Modifier.height(8.dp))
                DropdownField("Grade", (0..12).toList(), grade, { if (it == 0) "All grades (1–12)" else "Grade $it" }, { grade = it })
                Spacer(Modifier.height(8.dp))
                SelectChips(listOf('*', 'A', 'B', 'C', 'D'), section, { if (it == '*') "All sections" else "Section $it" }, { section = it })
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeParents, onCheckedChange = { includeParents = it })
                    Text("Also regenerate linked parent passwords", fontSize = 13.sp)
                }
                Text(
                    "$scopeLabel — ${fmtNum(inScope.size)} active student accounts in scope.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = { confirmReset = true }, enabled = inScope.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Key, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Generate new passwords")
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val name = "credentials_" + (if (grade == 0) "all" else "grade$grade") + (if (section == '*') "" else "_$section") + ".csv"
                        save(name, credentialsCsv(inScope, parents))
                    },
                    enabled = inScope.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Export credentials CSV")
                }
                val msg = lastRun
                if (msg != null) {
                    Spacer(Modifier.height(8.dp))
                    StatusChip(msg, Tone.Emerald)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "The CSV contains plain-text passwords for printing and handing over to families. Store and share it securely.",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ------------------------------------------------------------ single student lookup / reset
        item {
            SectionTitle("Single student reset", ur = "ایک طالب علم")
            Spacer(Modifier.height(6.dp))
            SearchBox(query, { query = it }, "Search name, Roll #, STU- ID or login")
        }
        if (query.trim().length >= 2 && hits.isEmpty()) item { Text("No student found.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(hits, key = { it.id }) { s ->
            AppCard(padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.name)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("${s.classLabel} · Roll ${s.rollNo} · ${s.loginId}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    if (!s.active) StatusChip("Withdrawn", Tone.Slate)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { reveal = s }) { Text("Show login") }
                    TextButton(onClick = {
                        val pw = repo.resetPassword(s.id)
                        fresh = s to pw
                        toast("New password generated for ${s.name}")
                    }) { Text("Reset password") }
                }
            }
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Generate new passwords?",
            text = "This replaces the current passwords of ${fmtNum(inScope.size)} student accounts ($scopeLabel)" +
                (if (includeParents) " and their linked parents" else "") +
                ". Old passwords stop working immediately. Export the CSV afterwards to hand the new ones out.",
            confirmText = "Generate",
            onConfirm = {
                val n = repo.resetCredentials(inScope.map { it.id }, includeParents)
                confirmReset = false
                lastRun = "$n passwords regenerated just now"
                toast("$n accounts updated — export the CSV to distribute")
            },
            onDismiss = { confirmReset = false }
        )
    }
    val r = reveal
    if (r != null) {
        val p = parents[r.parentId]
        InfoDialog(
            "Login details — ${r.name}",
            "Student login: ${r.loginId}\nStudent password: ${r.password}\n\nParent login: ${p?.loginId ?: "—"}\nParent password: ${p?.password ?: "—"}"
        ) { reveal = null }
    }
    val f = fresh
    if (f != null) {
        InfoDialog(
            "New password generated",
            "${f.first.name} (${f.first.classLabel})\nLogin ID: ${f.first.loginId}\nNew password: ${f.second}\n\nShare it with the family securely."
        ) { fresh = null }
    }
}
