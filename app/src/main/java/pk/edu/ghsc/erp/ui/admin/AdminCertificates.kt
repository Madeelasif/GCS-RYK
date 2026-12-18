@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.admin

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.CertType
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.components.AppField
import pk.edu.ghsc.erp.ui.components.AppTabs
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.HtmlPaper
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.ModuleHeader
import pk.edu.ghsc.erp.ui.components.SearchBox
import pk.edu.ghsc.erp.ui.components.SectionTitle
import pk.edu.ghsc.erp.ui.components.SelectChips
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.shared.HtmlPreviewDialog
import pk.edu.ghsc.erp.ui.shared.certHtml
import pk.edu.ghsc.erp.ui.shared.rememberPrinter
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.fmtIso

@Composable
fun AdminCertificatesScreen(vm: AppViewModel, initialTab: Int) {
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            ModuleHeader("Mark Sheets & Certificates", "مارک شیٹ و سرٹیفکیٹ")
        }
        AppTabs(listOf("Generator" to "تیار کریں", "Requests" to "درخواستیں", "Issued Register" to "رجسٹر"), tab) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> GeneratorTab(vm)
                1 -> RequestsTab(vm)
                else -> RegisterTab(vm)
            }
        }
    }
}

@Composable
private fun GeneratorTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val print = rememberPrinter()
    val students by repo.students.collectAsStateWithLifecycle()
    val map by repo.studentMap.collectAsStateWithLifecycle()
    val marks by repo.marks.collectAsStateWithLifecycle()
    var q by remember { mutableStateOf("") }
    var selId by remember { mutableStateOf<String?>(null) }
    var type by remember { mutableStateOf(CertType.CHARACTER) }
    var term by remember { mutableStateOf(Term.MID) }
    var reason by remember { mutableStateOf("") }
    var serial by remember(selId, type) { mutableStateOf<String?>(null) }
    var full by remember { mutableStateOf(false) }

    val matches = remember(q, students) {
        val t = q.trim().lowercase()
        if (t.length < 2) emptyList() else students.filter {
            it.rollNo.startsWith(t) || it.name.lowercase().contains(t) || it.id.lowercase().contains(t)
        }.take(6)
    }
    val sel = selId?.let { map[it] }
    val html = remember(sel, type, term, reason, serial, marks) {
        if (sel == null) "" else certHtml(vm, type, sel, serial ?: "DRAFT — not issued", reason, term)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard {
            SectionTitle("1 · Choose student", ur = "طالب علم")
            Spacer(Modifier.height(6.dp))
            if (sel == null) {
                SearchBox(q, { q = it }, "Roll # or name (min 2 chars)")
                matches.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().clickable { selId = s.id; q = "" }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(s.name, diameter = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Roll ${s.rollNo} · ${s.classLabel}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (q.trim().length >= 2 && matches.isEmpty()) Text("No match.", fontSize = 12.sp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(sel.name)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sel.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Roll ${sel.rollNo} · ${sel.classLabel} · B-Form ${sel.bForm}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { selId = null }) { Text("Change") }
                }
            }
        }
        if (sel != null) {
            AppCard {
                SectionTitle("2 · Document type", ur = "قسم")
                Spacer(Modifier.height(6.dp))
                SelectChips(CertType.values().toList(), type, { it.label }, { type = it })
                if (type == CertType.MARKSHEET) {
                    Spacer(Modifier.height(8.dp))
                    SelectChips(Term.values().toList(), term, { it.short }, { term = it })
                }
                if (type == CertType.BONAFIDE || type == CertType.SLC) {
                    Spacer(Modifier.height(8.dp))
                    AppField(reason, { reason = it }, if (type == CertType.SLC) "Reason for leaving" else "Purpose (optional)")
                }
            }
            AppCard {
                SectionTitle("3 · Preview, issue & print", ur = "پیش منظر")
                Text("Official header: Government High School Comprehensive, Rahim Yar Khan", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                HtmlPaper(html, Modifier.fillMaxWidth().height(430.dp))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (serial == null) {
                        Button(onClick = {
                            val c = repo.issueCertificate(sel.id, type, "Principal Office")
                            serial = c.serial
                            toast("Issued ${c.serial}")
                        }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Verified, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Issue official copy")
                        }
                    } else StatusChip("Issued · $serial", Tone.Emerald)
                    OutlinedButton(onClick = { print("${type.label} ${sel.rollNo}", html) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Print, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Print / PDF")
                    }
                }
                TextButton(onClick = { full = true }) { Text("Open full-screen preview") }
            }
        }
    }
    if (full && sel != null) HtmlPreviewDialog("${type.label} — ${sel.name}", html) { full = false }
}

@Composable
private fun RequestsTab(vm: AppViewModel) {
    val repo = vm.repo
    val toast = LocalToast.current
    val reqs by repo.certRequests.collectAsStateWithLifecycle()
    val map by repo.studentMap.collectAsStateWithLifecycle()
    val sorted = remember(reqs) { reqs.sortedBy { if (it.status == "Pending") 0 else 1 } }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("${reqs.count { it.status == "Pending" }} pending requests from parents", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (sorted.isEmpty()) item { EmptyState("No certificate requests.") }
        items(sorted, key = { it.id }) { r ->
            val s = map[r.studentId]
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.type.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${s?.name ?: r.studentId} · ${s?.classLabel ?: ""}", fontSize = 12.sp)
                    }
                    StatusChip(r.status, when (r.status) { "Pending" -> Tone.Amber; "Issued" -> Tone.Emerald; else -> Tone.Rose })
                }
                Text("Reason: ${r.reason}  ·  ${fmtIso(r.requestedOn)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (r.status == "Pending") {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val c = repo.issueCertificate(r.studentId, r.type, "Principal Office", r.id)
                            toast("Issued ${c.serial} — parent can now print it")
                        }) { Text("Approve & issue") }
                        OutlinedButton(onClick = { repo.declineCertRequest(r.id); toast("Request declined") }) { Text("Decline") }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterTab(vm: AppViewModel) {
    val repo = vm.repo
    val print = rememberPrinter()
    val issued by repo.issuedCerts.collectAsStateWithLifecycle()
    val map by repo.studentMap.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("${issued.size} documents issued this session", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (issued.isEmpty()) item { EmptyState("Nothing issued yet. Use the Generator tab to issue a certificate.") }
        items(issued, key = { it.serial }) { c ->
            val s = map[c.studentId]
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.serial, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${c.type.label} · ${s?.name ?: c.studentId}", fontSize = 12.sp)
                        Text("${fmtIso(c.issuedOn)} · ${c.issuedBy}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (s != null) TextButton(onClick = { print("${c.type.label} ${s.rollNo}", certHtml(vm, c.type, s, c.serial)) }) { Text("Reprint") }
                }
            }
        }
    }
}
