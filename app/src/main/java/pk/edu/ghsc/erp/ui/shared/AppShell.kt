@file:OptIn(ExperimentalMaterial3Api::class)

package pk.edu.ghsc.erp.ui.shared

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Badge as BadgeIcon
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.Route
import pk.edu.ghsc.erp.data.Role
import pk.edu.ghsc.erp.data.SCHOOL_NAME
import pk.edu.ghsc.erp.data.SCHOOL_NAME_UR
import pk.edu.ghsc.erp.data.Session
import pk.edu.ghsc.erp.ui.admin.AdminAcademicsScreen
import pk.edu.ghsc.erp.ui.admin.AdminAttendanceScreen
import pk.edu.ghsc.erp.ui.admin.AdminCertificatesScreen
import pk.edu.ghsc.erp.ui.admin.AdminCredentialsScreen
import pk.edu.ghsc.erp.ui.admin.AdminDashboardScreen
import pk.edu.ghsc.erp.ui.admin.AdminHrScreen
import pk.edu.ghsc.erp.ui.admin.AdminStudentsScreen
import pk.edu.ghsc.erp.ui.components.Avatar
import pk.edu.ghsc.erp.ui.components.EmptyState
import pk.edu.ghsc.erp.ui.components.LocalToast
import pk.edu.ghsc.erp.ui.components.SearchBox
import pk.edu.ghsc.erp.ui.components.StatusChip
import pk.edu.ghsc.erp.ui.parent.ParentConnectScreen
import pk.edu.ghsc.erp.ui.parent.ParentDiaryScreen
import pk.edu.ghsc.erp.ui.parent.ParentHomeScreen
import pk.edu.ghsc.erp.ui.parent.ParentRequestsScreen
import pk.edu.ghsc.erp.ui.parent.ParentResultsScreen
import pk.edu.ghsc.erp.ui.student.StudentDownloadsScreen
import pk.edu.ghsc.erp.ui.student.StudentExamsScreen
import pk.edu.ghsc.erp.ui.student.StudentHomeScreen
import pk.edu.ghsc.erp.ui.student.StudentHomeworkScreen
import pk.edu.ghsc.erp.ui.student.StudentLibraryScreen
import pk.edu.ghsc.erp.ui.student.StudentResultsScreen
import pk.edu.ghsc.erp.ui.student.StudentTimetableScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherAttendanceScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherDiaryScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherDownloadsScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherExamsScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherHomeScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherInboxScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherStudentsScreen
import pk.edu.ghsc.erp.ui.teacher.TeacherTimetableScreen
import pk.edu.ghsc.erp.ui.theme.Indigo700
import pk.edu.ghsc.erp.ui.theme.Indigo900
import pk.edu.ghsc.erp.ui.theme.LocalDarkTheme
import pk.edu.ghsc.erp.ui.theme.Tone
import pk.edu.ghsc.erp.util.fmtClock

data class NavItem(val route: Route, val en: String, val ur: String, val icon: ImageVector)

private fun bottomItems(role: Role): List<NavItem> = when (role) {
    Role.ADMIN -> listOf(
        NavItem(Route("home"), "Dashboard", "ڈیش بورڈ", Icons.Filled.Dashboard),
        NavItem(Route("students"), "Students", "طلباء", Icons.Filled.People),
        NavItem(Route("attendance"), "Attendance", "حاضری", Icons.Filled.HowToReg),
        NavItem(Route("certs"), "Certificates", "سرٹیفکیٹ", Icons.Filled.Verified),
        NavItem(Route("hr"), "Staff & HR", "عملہ", Icons.Filled.BadgeIcon)
    )
    Role.TEACHER -> listOf(
        NavItem(Route("home"), "Home", "کمانڈ سینٹر", Icons.Filled.Dashboard),
        NavItem(Route("attendance"), "Attendance", "حاضری", Icons.Filled.HowToReg),
        NavItem(Route("diary"), "Diary", "ڈائری", Icons.Filled.MenuBook),
        NavItem(Route("exams"), "Exams", "امتحانات", Icons.Filled.Quiz),
        NavItem(Route("students"), "Students", "طلباء", Icons.Filled.People)
    )
    Role.STUDENT -> listOf(
        NavItem(Route("home"), "Home", "میرا ڈیش بورڈ", Icons.Filled.Dashboard),
        NavItem(Route("homework"), "Homework", "ہوم ورک", Icons.Filled.Assignment),
        NavItem(Route("exams"), "Exams", "امتحانات", Icons.Filled.Quiz),
        NavItem(Route("timetable"), "Timetable", "ٹائم ٹیبل", Icons.Filled.Schedule),
        NavItem(Route("results"), "Results", "نتائج", Icons.Filled.FactCheck)
    )
    Role.PARENT -> listOf(
        NavItem(Route("home"), "Overview", "جائزہ", Icons.Filled.Dashboard),
        NavItem(Route("diary"), "Diary", "ڈائری", Icons.Filled.MenuBook),
        NavItem(Route("results"), "Results", "نتائج", Icons.Filled.FactCheck),
        NavItem(Route("requests"), "Requests", "درخواستیں", Icons.Filled.Description),
        NavItem(Route("connect"), "Connect", "رابطہ", Icons.Filled.Forum)
    )
}

private fun drawerItems(role: Role): List<NavItem> = when (role) {
    Role.ADMIN -> listOf(
        NavItem(Route("home"), "Analytics & Exam Dashboard", "ڈیش بورڈ و امتحانات", Icons.Filled.Dashboard),
        NavItem(Route("students"), "Student Directory", "طلباء", Icons.Filled.People),
        NavItem(Route("students", 1), "Bulk Admission Import", "داخلہ امپورٹ", Icons.Filled.Download),
        NavItem(Route("students", 2), "Front Desk Register", "فرنٹ ڈیسک", Icons.Filled.BadgeIcon),
        NavItem(Route("students", 3), "Gate-Pass Verification", "گیٹ پاس", Icons.Filled.DirectionsBus),
        NavItem(Route("attendance"), "Smart Attendance & WhatsApp", "حاضری و واٹس ایپ", Icons.Filled.HowToReg),
        NavItem(Route("certs"), "Mark Sheets & Certificates", "مارک شیٹ و سرٹیفکیٹ", Icons.Filled.Verified),
        NavItem(Route("hr"), "Faculty & Support Staff", "اساتذہ و عملہ", Icons.Filled.Group),
        NavItem(Route("hr", 2), "HR Leave Queue", "چھٹیاں", Icons.Filled.Event),
        NavItem(Route("hr", 3), "Task Management", "ٹاسک", Icons.Filled.AssignmentTurnedIn),
        NavItem(Route("creds"), "Credentials & Access Control", "لاگ اِن و رسائی", Icons.Filled.Key),
        NavItem(Route("acad"), "Master Timetable", "ٹائم ٹیبل", Icons.Filled.Schedule),
        NavItem(Route("acad", 1), "Academic Calendar", "تعلیمی کیلنڈر", Icons.Filled.CalendarMonth),
        NavItem(Route("acad", 2), "Download Center", "ڈاؤن لوڈ سینٹر", Icons.Filled.Campaign),
        NavItem(Route("acad", 3), "Complaints Helpdesk", "شکایات", Icons.Filled.SupportAgent)
    )
    Role.TEACHER -> listOf(
        NavItem(Route("home"), "Command Center", "کمانڈ سینٹر", Icons.Filled.Dashboard),
        NavItem(Route("attendance"), "Smart Attendance", "حاضری", Icons.Filled.HowToReg),
        NavItem(Route("diary"), "Daily Student Diary", "روزانہ ڈائری", Icons.Filled.MenuBook),
        NavItem(Route("exams"), "Online Exams", "آن لائن امتحانات", Icons.Filled.Quiz),
        NavItem(Route("exams", 1), "Mark Sheet Entry", "مارک شیٹ", Icons.Filled.FactCheck),
        NavItem(Route("students"), "Assigned Student Profiles", "طلباء", Icons.Filled.People),
        NavItem(Route("timetable"), "My Timetable", "ٹائم ٹیبل", Icons.Filled.Schedule),
        NavItem(Route("downloads"), "LMS Download Center", "ڈاؤن لوڈ سینٹر", Icons.Filled.Campaign),
        NavItem(Route("inbox"), "Parent Inbox", "والدین کا ان باکس", Icons.Filled.Inbox),
        NavItem(Route("inbox", 1), "Student Leave Applications", "طلباء کی چھٹی", Icons.Filled.Event)
    )
    Role.STUDENT -> listOf(
        NavItem(Route("home"), "My Dashboard", "میرا ڈیش بورڈ", Icons.Filled.Dashboard),
        NavItem(Route("homework"), "Homework Hub", "ہوم ورک", Icons.Filled.Assignment),
        NavItem(Route("exams"), "Online Exams", "آن لائن ٹیسٹ", Icons.Filled.Quiz),
        NavItem(Route("exams", 1), "BISE Past Papers", "گزشتہ پرچے", Icons.Filled.Description),
        NavItem(Route("exams", 2), "Recorded Video Lectures", "ویڈیو لیکچرز", Icons.Filled.Today),
        NavItem(Route("timetable"), "Timetable", "ٹائم ٹیبل", Icons.Filled.Schedule),
        NavItem(Route("timetable", 1), "Academic Calendar", "کیلنڈر", Icons.Filled.CalendarMonth),
        NavItem(Route("results"), "Official Mark Sheet", "مارک شیٹ", Icons.Filled.FactCheck),
        NavItem(Route("results", 1), "Exam Hall Ticket", "رول نمبر سلپ", Icons.Filled.BadgeIcon),
        NavItem(Route("results", 2), "Bonafide Certificate", "بونافائیڈ سرٹیفکیٹ", Icons.Filled.Verified),
        NavItem(Route("downloads"), "LMS Download Center", "ڈاؤن لوڈ سینٹر", Icons.Filled.Campaign),
        NavItem(Route("library"), "Library Book Loans", "لائبریری", Icons.Filled.LibraryBooks)
    )
    Role.PARENT -> listOf(
        NavItem(Route("home"), "Child 360° Overview", "بچے کا جائزہ", Icons.Filled.Dashboard),
        NavItem(Route("diary"), "Daily Diary", "روزانہ ڈائری", Icons.Filled.MenuBook),
        NavItem(Route("diary", 1), "Library Records", "لائبریری", Icons.Filled.LibraryBooks),
        NavItem(Route("results"), "Mark Sheet & Report Card", "مارک شیٹ", Icons.Filled.FactCheck),
        NavItem(Route("results", 1), "Character Certificate", "کریکٹر سرٹیفکیٹ", Icons.Filled.Verified),
        NavItem(Route("requests"), "Student Leave Application", "چھٹی کی درخواست", Icons.Filled.Event),
        NavItem(Route("requests", 1), "Certificate Requests", "سرٹیفکیٹ", Icons.Filled.Description),
        NavItem(Route("requests", 2), "Complaints Helpdesk", "شکایات", Icons.Filled.Report),
        NavItem(Route("requests", 3), "Download Center", "ڈاؤن لوڈ سینٹر", Icons.Filled.Campaign),
        NavItem(Route("connect"), "Teacher Connect", "اساتذہ سے رابطہ", Icons.Filled.Chat),
        NavItem(Route("connect", 1), "PTM Slot Booking", "پی ٹی ایم", Icons.Filled.Event),
        NavItem(Route("connect", 2), "Transport Gate-Pass", "گیٹ پاس", Icons.Filled.DirectionsBus)
    )
}

@Composable
fun AppShell(vm: AppViewModel, session: Session) {
    val route by vm.route.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val searchOpen by vm.searchOpen.collectAsStateWithLifecycle()
    val noticesOpen by vm.noticesOpen.collectAsStateWithLifecycle()
    val notices = rememberNotices(vm, session)
    val seen by vm.seenNotices.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.toasts.collect { m ->
            snack.currentSnackbarData?.dismiss()
            launch { snack.showSnackbar(m) }
        }
    }
    BackHandler(enabled = drawerState.isOpen || route.id != "home") {
        if (drawerState.isOpen) scope.launch { drawerState.close() } else vm.go("home")
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                DrawerBody(vm, session, route) { scope.launch { drawerState.close() } }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopChrome(
                    vm = vm,
                    session = session,
                    unseen = notices.count { it.id !in seen },
                    onMenu = { scope.launch { drawerState.open() } }
                )
            },
            bottomBar = {
                NavigationBar {
                    bottomItems(session.role).forEach { item ->
                        NavigationBarItem(
                            selected = route.id == item.route.id,
                            onClick = { vm.go(item.route) },
                            icon = { Icon(item.icon, item.en) },
                            label = { Text(item.en, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            alwaysShowLabel = true
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snack) },
            containerColor = MaterialTheme.colorScheme.background
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize()) {
                if (session.role == Role.PARENT) ChildSwitcher(vm)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    androidx.compose.runtime.key(route) { RoleRouter(vm, session.role, route) }
                }
            }
        }
    }

    if (searchOpen) GlobalSearchSheet(vm, session)
    if (noticesOpen) NoticesSheet(vm, notices, seen)
}

@Composable
private fun RoleRouter(vm: AppViewModel, role: Role, r: Route) {
    when (role) {
        Role.ADMIN -> when (r.id) {
            "students" -> AdminStudentsScreen(vm, r.tab)
            "attendance" -> AdminAttendanceScreen(vm, r.tab)
            "certs" -> AdminCertificatesScreen(vm, r.tab)
            "hr" -> AdminHrScreen(vm, r.tab)
            "creds" -> AdminCredentialsScreen(vm)
            "acad" -> AdminAcademicsScreen(vm, r.tab)
            else -> AdminDashboardScreen(vm)
        }
        Role.TEACHER -> when (r.id) {
            "attendance" -> TeacherAttendanceScreen(vm)
            "diary" -> TeacherDiaryScreen(vm)
            "exams" -> TeacherExamsScreen(vm, r.tab)
            "students" -> TeacherStudentsScreen(vm)
            "timetable" -> TeacherTimetableScreen(vm)
            "downloads" -> TeacherDownloadsScreen(vm)
            "inbox" -> TeacherInboxScreen(vm, r.tab)
            else -> TeacherHomeScreen(vm)
        }
        Role.STUDENT -> when (r.id) {
            "homework" -> StudentHomeworkScreen(vm)
            "exams" -> StudentExamsScreen(vm, r.tab)
            "timetable" -> StudentTimetableScreen(vm, r.tab)
            "results" -> StudentResultsScreen(vm, r.tab)
            "downloads" -> StudentDownloadsScreen(vm)
            "library" -> StudentLibraryScreen(vm)
            else -> StudentHomeScreen(vm)
        }
        Role.PARENT -> when (r.id) {
            "diary" -> ParentDiaryScreen(vm, r.tab)
            "results" -> ParentResultsScreen(vm, r.tab)
            "requests" -> ParentRequestsScreen(vm, r.tab)
            "connect" -> ParentConnectScreen(vm, r.tab)
            else -> ParentHomeScreen(vm)
        }
    }
}

// ------------------------------------------------------------------------- top bar
@Composable
private fun TopChrome(vm: AppViewModel, session: Session, unseen: Int, onMenu: () -> Unit) {
    val dark = LocalDarkTheme.current
    val systemDark = isSystemInDarkTheme()
    val lastSync by vm.repo.lastSync.collectAsStateWithLifecycle()
    val toast = LocalToast.current
    val bg = if (dark) MaterialTheme.colorScheme.surface else Indigo700
    val fg = if (dark) MaterialTheme.colorScheme.onSurface else Color.White
    var confirmSwitch by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().background(bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 10.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, "Open menu", tint = fg) }
            Column(Modifier.weight(1f)) {
                Text("GHSC Rahim Yar Khan", color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    session.role.label + " · " + session.name,
                    color = fg.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = { confirmSwitch = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Filled.SwapHoriz, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Switch Role", fontSize = 12.sp, maxLines = 1)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(50)).background(fg.copy(alpha = 0.14f))
                    .clickable { vm.setSearchOpen(true) }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, null, tint = fg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Search Roll # / student", color = fg.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            SyncBadge(fg, fmtClock(lastSync)) { toast("All changes synced at ${fmtClock(lastSync)}") }
            IconButton(onClick = { vm.setNoticesOpen(true) }, modifier = Modifier.size(40.dp)) {
                BadgedBox(badge = { if (unseen > 0) Badge { Text(unseen.coerceAtMost(9).toString()) } }) {
                    Icon(Icons.Filled.Notifications, "Notifications", tint = fg)
                }
            }
            IconButton(onClick = { vm.toggleDark(systemDark) }, modifier = Modifier.size(40.dp)) {
                Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, "Toggle theme", tint = fg)
            }
        }
    }

    if (confirmSwitch) {
        pk.edu.ghsc.erp.ui.components.ConfirmDialog(
            title = "Switch account / role?",
            text = "You will be signed out of ${session.role.label} and returned to the login screen, where you can pick another role or a demo account.",
            confirmText = "Switch",
            onConfirm = { confirmSwitch = false; vm.logout() },
            onDismiss = { confirmSwitch = false }
        )
    }
}

@Composable
private fun SyncBadge(fg: Color, time: String, onClick: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "sync")
    val a by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "dot"
    )
    Row(
        Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).alpha(a).clip(CircleShape).background(Color(0xFF34D399)))
        Spacer(Modifier.width(4.dp))
        Column {
            Text("Live", color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, lineHeight = 11.sp)
            Text(time, color = fg.copy(alpha = 0.8f), fontSize = 9.sp, lineHeight = 10.sp)
        }
    }
}

// ------------------------------------------------------------------------- drawer
@Composable
private fun DrawerBody(vm: AppViewModel, session: Session, route: Route, close: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Indigo900, Indigo700)))
                .statusBarsPadding()
                .padding(18.dp)
        ) {
            Column {
                Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.School, null, tint = Color.White)
                }
                Spacer(Modifier.height(10.dp))
                Text(SCHOOL_NAME, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(SCHOOL_NAME_UR, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(session.name, diameter = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(session.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(session.role.label + " · " + session.subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        drawerItems(session.role).forEach { item ->
            NavigationDrawerItem(
                label = {
                    Column {
                        Text(item.en, fontSize = 14.sp)
                        Text(item.ur, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                selected = route.id == item.route.id && route.tab == item.route.tab,
                onClick = { vm.go(item.route); close() },
                icon = { Icon(item.icon, null) },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
            )
        }
        Divider(Modifier.padding(vertical = 8.dp))
        NavigationDrawerItem(
            label = { Text("Switch Account / Role") },
            selected = false,
            onClick = { close(); vm.logout() },
            icon = { Icon(Icons.Filled.SwapHoriz, null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            label = { Text("Sign out") },
            selected = false,
            onClick = { close(); vm.logout() },
            icon = { Icon(Icons.Filled.Logout, null) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        Text(
            "100% free public education · No fees, challans or payment gateways.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

// ------------------------------------------------------------------------- parent: multi-child switcher
@Composable
private fun ChildSwitcher(vm: AppViewModel) {
    val kids = rememberChildren(vm)
    val focus = rememberFocusStudent(vm)
    val toast = LocalToast.current
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text("My children · میرے بچے", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kids.forEach { k ->
                FilterChip(
                    selected = k.id == focus?.id,
                    onClick = { vm.setActiveChild(k.id); toast("Showing ${k.name}") },
                    label = { Text(k.name.substringBefore(' ') + " · " + k.className, fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Filled.Person, null, Modifier.size(16.dp)) }
                )
            }
        }
    }
    Divider()
}

// ------------------------------------------------------------------------- global search & notices
@Composable
private fun GlobalSearchSheet(vm: AppViewModel, session: Session) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pool = rememberSearchableStudents(vm)
    var q by remember { mutableStateOf("") }
    var profileId by remember { mutableStateOf<String?>(null) }
    val results = remember(q, pool) {
        val t = q.trim().lowercase()
        if (t.length < 2) emptyList() else pool.asSequence().filter {
            it.rollNo.startsWith(t) || it.id.lowercase().contains(t) || it.name.lowercase().contains(t) || it.fatherName.lowercase().contains(t)
        }.take(40).toList()
    }
    ModalBottomSheet(onDismissRequest = { vm.setSearchOpen(false) }, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text("Global search · عالمی تلاش", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                when (session.role) {
                    Role.ADMIN -> "Searching all ${pool.size} students"
                    Role.TEACHER -> "Searching ${pool.size} students in your assigned sections"
                    Role.PARENT -> "Searching your linked children"
                    Role.STUDENT -> "Searching your own record"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            SearchBox(q, { q = it }, "Roll #, student ID, name or father's name")
            Spacer(Modifier.height(8.dp))
            if (q.trim().length < 2) {
                EmptyState("Type at least 2 characters (e.g. 1001 or Ahmed)", icon = Icons.Filled.Search)
            } else if (results.isEmpty()) {
                EmptyState("No matching student in your scope.")
            } else {
                LazyColumn(Modifier.height(380.dp)) {
                    items(results, key = { it.id }) { s ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                when (session.role) {
                                    Role.ADMIN, Role.TEACHER -> profileId = s.id
                                    Role.PARENT -> { vm.setActiveChild(s.id); vm.go("home"); vm.setSearchOpen(false) }
                                    Role.STUDENT -> { vm.go("home"); vm.setSearchOpen(false) }
                                }
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(s.name)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.name, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
                                Text("Roll ${s.rollNo} · ${s.classLabel} · S/o ${s.fatherName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (!s.active) StatusChip("Withdrawn", Tone.Rose)
                        }
                    }
                }
            }
        }
    }
    val pid = profileId
    if (pid != null) StudentProfileSheet(vm, pid, session.role) { profileId = null }
}

@Composable
private fun NoticesSheet(vm: AppViewModel, notices: List<Notice>, seen: Set<String>) {
    val toast = LocalToast.current
    ModalBottomSheet(onDismissRequest = { vm.setNoticesOpen(false) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Notifications · اطلاعات", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Live from your portal — updates as data changes", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { vm.markSeen(notices.map { it.id }); toast("All notifications marked as read") }) { Text("Mark all read") }
            }
            Spacer(Modifier.height(8.dp))
            if (notices.isEmpty()) EmptyState("You're all caught up.")
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                notices.forEach { n ->
                    val isNew = n.id !in seen
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (isNew) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                vm.markSeen(listOf(n.id))
                                n.route?.let { vm.go(it) }
                                vm.setNoticesOpen(false)
                            }.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        StatusChip(if (isNew) "New" else "Read", n.tone)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(n.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (n.body.isNotBlank()) Text(n.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
