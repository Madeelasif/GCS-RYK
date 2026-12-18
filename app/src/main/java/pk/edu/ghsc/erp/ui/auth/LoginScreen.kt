@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.data.DEMO_PASSWORD
import pk.edu.ghsc.erp.data.Role
import pk.edu.ghsc.erp.data.SCHOOL_NAME
import pk.edu.ghsc.erp.data.SCHOOL_NAME_UR
import pk.edu.ghsc.erp.ui.components.AppCard
import pk.edu.ghsc.erp.ui.theme.Indigo700
import pk.edu.ghsc.erp.ui.theme.Indigo900

@Composable
fun LoginScreen(vm: AppViewModel) {
    var roleName by rememberSaveable { mutableStateOf(Role.STUDENT.name) }
    val role = Role.valueOf(roleName)
    var id by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        error = vm.login(role, id, pw)
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding().verticalScroll(rememberScrollState())
    ) {
        // ---- branded header
        Box(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Indigo900, Indigo700))).statusBarsPadding().padding(horizontal = 24.dp, vertical = 26.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.School, null, tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(SCHOOL_NAME, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(SCHOOL_NAME_UR, color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Smart School ERP · 2,048+ students · Grades 1–12",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppCard {
                Text("Sign in · سائن اِن", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Role.values().forEach { r ->
                        FilterChip(
                            selected = r == role,
                            onClick = { roleName = r.name; error = null },
                            label = { Text(r.label, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = {
                        Text(
                            when (role) {
                                Role.STUDENT -> "Login ID or Roll Number"
                                Role.PARENT -> "Login ID or WhatsApp mobile number"
                                else -> "Login ID"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Person, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Filled.Lock, null) },
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (show) "Hide password" else "Show password")
                        }
                    },
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } }
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { submit() }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text("Sign in as ${role.label}", fontSize = 15.sp)
                }
            }

            AppCard {
                Text("1-Click Demo Sign-In", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Try every role instantly with seeded demo accounts.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DemoChip("Principal / Admin", Icons.Filled.AdminPanelSettings) { vm.loginDemo(Role.ADMIN) }
                    DemoChip("Teacher", Icons.Filled.School) { vm.loginDemo(Role.TEACHER) }
                    DemoChip("Student", Icons.Filled.Person) { vm.loginDemo(Role.STUDENT) }
                    DemoChip("Parent", Icons.Filled.FamilyRestroom) { vm.loginDemo(Role.PARENT) }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Demo logins (password: $DEMO_PASSWORD)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Role.values().forEach { r ->
                    val (u, _) = vm.repo.demoCredentials(r)
                    Text("• ${r.label}: $u", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(
                "Free public education — this app contains no fees, challans, invoices or payment gateways. Track free Punjab Textbook Board books, NADRA B-Form data and PEEF stipend eligibility instead.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun DemoChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(label, fontSize = 12.sp) }, leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) })
}
