package pk.edu.ghsc.erp.ui.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.edu.ghsc.erp.AppViewModel
import pk.edu.ghsc.erp.Route
import pk.edu.ghsc.erp.data.AttStatus
import pk.edu.ghsc.erp.data.Circular
import pk.edu.ghsc.erp.data.ReqStatus
import pk.edu.ghsc.erp.data.Role
import pk.edu.ghsc.erp.data.Session
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.Teacher
import pk.edu.ghsc.erp.data.TicketStatus
import pk.edu.ghsc.erp.ui.theme.Tone
import java.time.LocalDate

// ------------------------------------------------------------------ strict role-based data scoping helpers

/** Students linked to the signed-in Student (self) or Parent (own children). Everyone else gets an empty list. */
@Composable
fun rememberChildren(vm: AppViewModel): List<Student> {
    val session by vm.session.collectAsStateWithLifecycle()
    val students by vm.repo.students.collectAsStateWithLifecycle()
    return remember(session, students) {
        val s = session
        when {
            s == null -> emptyList()
            s.role == Role.PARENT -> students.filter { it.parentId == s.userId }
            s.role == Role.STUDENT -> students.filter { it.id == s.userId }
            else -> emptyList()
        }
    }
}

/** The one student whose data is being shown: the student themself, or the parent's currently selected child. */
@Composable
fun rememberFocusStudent(vm: AppViewModel): Student? {
    val kids = rememberChildren(vm)
    val active by vm.activeChild.collectAsStateWithLifecycle()
    return remember(kids, active) { kids.firstOrNull { it.id == active } ?: kids.firstOrNull() }
}

@Composable
fun rememberTeacher(vm: AppViewModel): Teacher? {
    val session by vm.session.collectAsStateWithLifecycle()
    val teachers by vm.repo.teachers.collectAsStateWithLifecycle()
    return remember(session, teachers) {
        val s = session
        if (s != null && s.role == Role.TEACHER) teachers.firstOrNull { it.id == s.userId } else null
    }
}

/** Students in the teacher's assigned sections only. */
@Composable
fun rememberTeacherStudents(vm: AppViewModel, teacher: Teacher): List<Student> {
    val students by vm.repo.students.collectAsStateWithLifecycle()
    return remember(students, teacher) {
        val set = teacher.sections.toSet()
        students.filter { it.sectionKey in set && it.active }
    }
}

/** Students the current session is allowed to look up from the global search. */
@Composable
fun rememberSearchableStudents(vm: AppViewModel): List<Student> {
    val session by vm.session.collectAsStateWithLifecycle()
    val students by vm.repo.students.collectAsStateWithLifecycle()
    val teachers by vm.repo.teachers.collectAsStateWithLifecycle()
    return remember(session, students, teachers) {
        val s = session
        when {
            s == null -> emptyList()
            s.role == Role.ADMIN -> students
            s.role == Role.TEACHER -> {
                val t = teachers.firstOrNull { it.id == s.userId }
                val set = t?.sections?.toSet() ?: emptySet()
                students.filter { it.sectionKey in set }
            }
            s.role == Role.PARENT -> students.filter { it.parentId == s.userId }
            else -> students.filter { it.id == s.userId }
        }
    }
}

// ------------------------------------------------------------------ notifications (derived live from repository state)

data class Notice(val id: String, val title: String, val body: String, val tone: Tone, val route: Route?)

@Composable
fun rememberNotices(vm: AppViewModel, session: Session): List<Notice> {
    val repo = vm.repo
    val leaves by repo.leaves.collectAsStateWithLifecycle()
    val complaints by repo.complaints.collectAsStateWithLifecycle()
    val certReq by repo.certRequests.collectAsStateWithLifecycle()
    val tasks by repo.tasks.collectAsStateWithLifecycle()
    val msgs by repo.messages.collectAsStateWithLifecycle()
    val studentLeaves by repo.studentLeaves.collectAsStateWithLifecycle()
    val visitors by repo.visitors.collectAsStateWithLifecycle()
    val diary by repo.diary.collectAsStateWithLifecycle()
    val loans by repo.loans.collectAsStateWithLifecycle()
    val attendance by repo.attendance.collectAsStateWithLifecycle()
    val exams by repo.exams.collectAsStateWithLifecycle()
    val attempts by repo.attempts.collectAsStateWithLifecycle()
    val teachers by repo.teachers.collectAsStateWithLifecycle()
    val issued by repo.issuedCerts.collectAsStateWithLifecycle()
    val kids = rememberChildren(vm)

    return remember(session, leaves, complaints, certReq, tasks, msgs, studentLeaves, visitors, diary, loans, attendance, exams, attempts, teachers, issued, kids) {
        val out = ArrayList<Notice>()
        val today = LocalDate.now()
        when (session.role) {
            Role.ADMIN -> {
                val pl = leaves.count { it.status == ReqStatus.PENDING }
                if (pl > 0) out.add(Notice("adm-leave-$pl", "$pl teacher leave request(s) awaiting approval", "Open the HR leave queue to approve or decline.", Tone.Amber, Route("hr", 2)))
                val pc = complaints.count { it.status != TicketStatus.RESOLVED }
                if (pc > 0) out.add(Notice("adm-cmp-$pc", "$pc open parent complaint(s)", "Move tickets from Pending to In Review to Resolved.", Tone.Rose, Route("acad", 3)))
                val pr = certReq.count { it.status == "Pending" }
                if (pr > 0) out.add(Notice("adm-cert-$pr", "$pr certificate request(s) from parents", "Review and issue Character / Bonafide / SLC.", Tone.Amber, Route("certs", 1)))
                val inside = visitors.count { it.checkOut == null }
                if (inside > 0) out.add(Notice("adm-vis-$inside", "$inside visitor(s) currently on campus", "Check them out from the Front Desk register.", Tone.Indigo, Route("students", 2)))
                val td = tasks.count { !it.done }
                if (td > 0) out.add(Notice("adm-task-$td", "$td staff task(s) still open", "Track completion in Task Management.", Tone.Slate, Route("hr", 3)))
            }
            Role.TEACHER -> {
                val t = teachers.firstOrNull { it.id == session.userId }
                if (t != null) {
                    val mine = tasks.count { it.assigneeId == t.id && !it.done }
                    if (mine > 0) out.add(Notice("t-task-$mine", "$mine task(s) assigned by the Principal", "Mark them done from your Command Center.", Tone.Amber, Route("home")))
                    val unanswered = msgs.count { it.teacherId == t.id && it.reply == null }
                    if (unanswered > 0) out.add(Notice("t-msg-$unanswered", "$unanswered parent message(s) need a reply", "Open the Parent Inbox.", Tone.Rose, Route("inbox")))
                    val set = t.sections.toSet()
                    val studentIds = HashSet<String>()
                    // student leaves are scoped via the student map held by the repository
                    val pendingLeaves = studentLeaves.count { l ->
                        l.status == ReqStatus.PENDING && repo.studentMap.value[l.studentId]?.sectionKey in set
                    }
                    studentIds.clear()
                    if (pendingLeaves > 0) out.add(Notice("t-sl-$pendingLeaves", "$pendingLeaves student leave application(s) pending", "Approve or decline from the Parent Inbox.", Tone.Amber, Route("inbox", 1)))
                    leaves.filter { it.teacherId == t.id && it.status != ReqStatus.PENDING }.forEach {
                        out.add(Notice("t-lv-${it.id}-${it.status}", "Your ${it.type} was ${it.status.label.lowercase()}", "Requested for ${it.from} to ${it.to}.", if (it.status == ReqStatus.APPROVED) Tone.Emerald else Tone.Rose, Route("home")))
                    }
                }
            }
            Role.STUDENT, Role.PARENT -> {
                for (k in kids) {
                    val who = if (session.role == Role.PARENT) k.name.substringBefore(' ') + ": " else ""
                    val a = attendance[k.id]
                    if (a == AttStatus.ABSENT) out.add(Notice("k-abs-${k.id}-$today", who + "marked Absent today", "A WhatsApp alert may have been sent to the registered parent number.", Tone.Rose, Route("home")))
                    if (a == AttStatus.LATE) out.add(Notice("k-late-${k.id}-$today", who + "marked Late today", "Please reach school by 07:55 am.", Tone.Amber, Route("home")))
                    val dn = diary.count { it.grade == k.grade && it.section == k.section && it.date == today.toString() }
                    if (dn > 0) out.add(Notice("k-diary-${k.id}-$dn", who + "$dn diary entr${if (dn == 1) "y" else "ies"} posted today", "Classwork and homework are ready to view.", Tone.Indigo, Route("homework").takeIf { session.role == Role.STUDENT } ?: Route("diary")))
                    val overdue = loans.count { it.studentId == k.id && !it.returned && it.due.isBefore(today) }
                    if (overdue > 0) out.add(Notice("k-lib-${k.id}-$overdue", who + "$overdue library book(s) overdue", "Please return books to avoid restrictions.", Tone.Rose, if (session.role == Role.STUDENT) Route("library") else Route("diary", 1)))
                    val fresh = exams.count { e -> e.grade == k.grade && (e.section == null || e.section == k.section) && attempts.none { it.examId == e.id && it.studentId == k.id } }
                    if (fresh > 0 && session.role == Role.STUDENT) out.add(Notice("k-exam-${k.id}-$fresh", "$fresh online test(s) waiting for you", "Attempt them from Online Exams.", Tone.Amber, Route("exams")))
                    msgs.filter { it.studentId == k.id && it.reply != null }.forEach {
                        if (session.role == Role.PARENT) out.add(Notice("k-msg-${it.id}", "${it.teacherName} replied", it.reply ?: "", Tone.Emerald, Route("connect")))
                    }
                    studentLeaves.filter { it.studentId == k.id && it.status != ReqStatus.PENDING }.forEach {
                        if (session.role == Role.PARENT) out.add(Notice("k-sl-${it.id}-${it.status}", who + "leave ${it.status.label.lowercase()}", "${it.from} to ${it.to}", if (it.status == ReqStatus.APPROVED) Tone.Emerald else Tone.Rose, Route("requests")))
                    }
                    issued.filter { it.studentId == k.id }.forEach {
                        out.add(Notice("k-cert-${it.serial}", who + "${it.type.label} issued", "Serial ${it.serial} is ready to print.", Tone.Emerald, if (session.role == Role.STUDENT) Route("results", 2) else Route("requests", 1)))
                    }
                }
            }
        }
        out
    }
}

/** Download-center documents a student (audience = "STUDENTS") or parent (audience = "PARENTS") may see for [s]. */
fun visibleCirculars(all: List<Circular>, s: Student, audience: String): List<Circular> =
    all.filter {
        (it.audience == "ALL" || it.audience == audience) &&
            (it.grade == null || it.grade == s.grade) &&
            (it.section == null || it.section == s.section)
    }
