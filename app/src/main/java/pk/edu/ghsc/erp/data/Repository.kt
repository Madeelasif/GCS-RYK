package pk.edu.ghsc.erp.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import pk.edu.ghsc.erp.util.normalizeMobile
import java.security.SecureRandom
import java.time.LocalDate

sealed class AuthResult {
    data class Ok(val session: Session) : AuthResult()
    data class Fail(val message: String) : AuthResult()
}

data class StaffAtt(val inTime: String?, val outTime: String?)
data class ImportResult(val created: Int, val firstId: String, val lastId: String)

const val DEFAULT_WA_TEMPLATE =
    "Assalam o Alaikum {parent_name},\n" +
        "Your child {student_name} (Roll # {roll_no}) of {class_name} is marked {status} on {date}. " +
        "Please contact the school office if this is incorrect.\n" +
        "— $SCHOOL_NAME"

/**
 * Single source of truth. Every collection is a StateFlow so each screen (and each role portal)
 * observes the same data and updates instantly after any mutation.
 */
class SchoolRepository(seed: Seed) {
    val admin = seed.admin
    val demoStudentId = seed.demoStudentId
    val demoParentId = seed.demoParentId
    val demoTeacherId = seed.demoTeacherId

    private val _students = MutableStateFlow(seed.students)
    val students: StateFlow<List<Student>> = _students.asStateFlow()
    private val _studentMap = MutableStateFlow(seed.students.associateBy { it.id })
    val studentMap: StateFlow<Map<String, Student>> = _studentMap.asStateFlow()

    private val _parents = MutableStateFlow(seed.parents.associateBy { it.id })
    val parents: StateFlow<Map<String, Parent>> = _parents.asStateFlow()

    private val _teachers = MutableStateFlow(seed.teachers)
    val teachers: StateFlow<List<Teacher>> = _teachers.asStateFlow()
    private val _staff = MutableStateFlow(seed.staff)
    val staff: StateFlow<List<SupportStaff>> = _staff.asStateFlow()

    private val _timetable = MutableStateFlow(seed.timetable)
    val timetable: StateFlow<Map<String, TTEntry>> = _timetable.asStateFlow()

    private val _attendance = MutableStateFlow(seed.attendance)
    val attendance: StateFlow<Map<String, AttStatus>> = _attendance.asStateFlow()

    private val _staffAtt = MutableStateFlow(
        seed.teachers.mapIndexed { i, t ->
            t.id to (if (t.id == seed.demoTeacherId) StaffAtt(null, null)
            else if (stableHash(t.id, "in") % 10 < 9) StaffAtt("07:%02d".format(35 + stableHash(t.id) % 20), null)
            else StaffAtt(null, null))
        }.toMap()
    )
    val staffAtt: StateFlow<Map<String, StaffAtt>> = _staffAtt.asStateFlow()

    private val _diary = MutableStateFlow(seed.diary)
    val diary: StateFlow<List<DiaryEntry>> = _diary.asStateFlow()
    private val _visitors = MutableStateFlow(seed.visitors)
    val visitors: StateFlow<List<Visitor>> = _visitors.asStateFlow()
    private val _leaves = MutableStateFlow(seed.leaves)
    val leaves: StateFlow<List<LeaveRequest>> = _leaves.asStateFlow()
    private val _tasks = MutableStateFlow(seed.tasks)
    val tasks: StateFlow<List<StaffTask>> = _tasks.asStateFlow()
    private val _loans = MutableStateFlow(seed.loans)
    val loans: StateFlow<List<LibraryLoan>> = _loans.asStateFlow()
    private val _circulars = MutableStateFlow(seed.circulars)
    val circulars: StateFlow<List<Circular>> = _circulars.asStateFlow()
    private val _events = MutableStateFlow(seed.events)
    val events: StateFlow<List<CalEvent>> = _events.asStateFlow()
    private val _exams = MutableStateFlow(seed.exams)
    val exams: StateFlow<List<OnlineExam>> = _exams.asStateFlow()
    private val _attempts = MutableStateFlow<List<ExamAttempt>>(emptyList())
    val attempts: StateFlow<List<ExamAttempt>> = _attempts.asStateFlow()
    val papers: List<PastPaper> = seed.papers
    val videos: List<VideoLecture> = seed.videos
    private val _audit = MutableStateFlow(seed.audit.sortedByDescending { it.time })
    val audit: StateFlow<List<AuditEntry>> = _audit.asStateFlow()
    private val _ptm = MutableStateFlow(seed.ptm)
    val ptm: StateFlow<List<PtmSlot>> = _ptm.asStateFlow()
    private val _complaints = MutableStateFlow(seed.complaints)
    val complaints: StateFlow<List<Complaint>> = _complaints.asStateFlow()
    private val _studentLeaves = MutableStateFlow(seed.studentLeaves)
    val studentLeaves: StateFlow<List<StudentLeave>> = _studentLeaves.asStateFlow()
    private val _certRequests = MutableStateFlow(seed.certRequests)
    val certRequests: StateFlow<List<CertRequest>> = _certRequests.asStateFlow()
    private val _issued = MutableStateFlow<List<IssuedCert>>(emptyList())
    val issuedCerts: StateFlow<List<IssuedCert>> = _issued.asStateFlow()
    private val _messages = MutableStateFlow(seed.messages)
    val messages: StateFlow<List<ParentMessage>> = _messages.asStateFlow()
    private val _ledger = MutableStateFlow(seed.ledger)
    val ledger: StateFlow<List<LedgerMonth>> = _ledger.asStateFlow()
    private val _marks = MutableStateFlow<Map<String, Int>>(emptyMap())
    val marks: StateFlow<Map<String, Int>> = _marks.asStateFlow()
    private val _gatePasses = MutableStateFlow<List<GatePass>>(emptyList())
    val gatePasses: StateFlow<List<GatePass>> = _gatePasses.asStateFlow()
    private val _waTemplate = MutableStateFlow(DEFAULT_WA_TEMPLATE)
    val waTemplate: StateFlow<String> = _waTemplate.asStateFlow()
    private val _teacherFullAccess = MutableStateFlow(true)
    val teacherFullAccess: StateFlow<Boolean> = _teacherFullAccess.asStateFlow()
    private val _sync = MutableStateFlow(System.currentTimeMillis())
    val lastSync: StateFlow<Long> = _sync.asStateFlow()

    private var counter = 5000
    private fun nextId(prefix: String) = "$prefix-${counter++}"
    private fun touch() { _sync.value = System.currentTimeMillis() }
    private fun <T> MutableStateFlow<T>.upd(f: (T) -> T) { update(f); touch() }
    private fun today(): String = LocalDate.now().toString()

    private fun setStudents(list: List<Student>) {
        _students.value = list
        _studentMap.value = list.associateBy { it.id }
        touch()
    }

    // ------------------------------------------------------------------ auth
    fun authenticate(role: Role, identifier: String, password: String): AuthResult {
        val id = identifier.trim()
        if (id.isEmpty() || password.isEmpty()) return AuthResult.Fail("Enter your login details and password.")
        return when (role) {
            Role.ADMIN -> if (id.equals(admin.loginId, true) && password == admin.password)
                AuthResult.Ok(Session(Role.ADMIN, admin.id, admin.name, admin.designation))
            else AuthResult.Fail("Incorrect Login ID or password.")

            Role.TEACHER -> {
                val t = _teachers.value.firstOrNull { it.loginId.equals(id, true) }
                if (t != null && t.password == password)
                    AuthResult.Ok(Session(Role.TEACHER, t.id, t.name, "${t.subject} · BPS-${t.bps}"))
                else AuthResult.Fail("Incorrect Login ID or password.")
            }

            Role.STUDENT -> {
                val s = _students.value.firstOrNull {
                    it.loginId.equals(id, true) || it.rollNo == id || it.id.equals(id, true)
                }
                when {
                    s == null || s.password != password -> AuthResult.Fail("Incorrect Login ID / Roll Number or password.")
                    !s.active -> AuthResult.Fail("This student account is withdrawn. Contact the school office.")
                    else -> AuthResult.Ok(Session(Role.STUDENT, s.id, s.name, "${s.classLabel} · Roll ${s.rollNo}"))
                }
            }

            Role.PARENT -> {
                val mob = normalizeMobile(id)
                val p = _parents.value.values.firstOrNull { it.loginId.equals(id, true) || (mob.length == 11 && normalizeMobile(it.phone) == mob) }
                if (p != null && p.password == password) AuthResult.Ok(Session(Role.PARENT, p.id, p.name, "Parent / Guardian"))
                else AuthResult.Fail("Incorrect Login ID / WhatsApp number or password.")
            }
        }
    }

    fun demoCredentials(role: Role): Pair<String, String> = when (role) {
        Role.ADMIN -> admin.loginId to admin.password
        Role.TEACHER -> _teachers.value.first { it.id == demoTeacherId }.loginId to DEMO_PASSWORD
        // Current passwords, so the 1-click demo chips keep working after an admin bulk reset.
        Role.STUDENT -> _students.value.first { it.id == demoStudentId }.let { it.loginId to it.password }
        Role.PARENT -> _parents.value.getValue(demoParentId).let { it.loginId to it.password }
    }

    // ------------------------------------------------------------------ lookups
    fun parentOf(s: Student): Parent? = _parents.value[s.parentId]
    fun teacherById(id: String): Teacher? = _teachers.value.firstOrNull { it.id == id }
    fun teacherOfSection(sectionKey: String, slot: Int): Teacher? =
        _teachers.value.firstOrNull { it.slot == slot && sectionKey in it.sections }

    // ------------------------------------------------------------------ attendance
    fun setAttendance(studentId: String, status: AttStatus) {
        _attendance.upd { it + (studentId to status) }
    }

    fun setSectionAttendance(sectionKey: String, status: AttStatus) {
        val ids = _students.value.filter { it.sectionKey == sectionKey && it.active }.map { it.id }
        _attendance.upd { m -> m + ids.associateWith { status } }
    }

    fun submitAttendance(actor: String, sectionKey: String) {
        val ids = _students.value.filter { it.sectionKey == sectionKey && it.active }.map { it.id }
        val missing = ids.filter { _attendance.value[it] == null }
        if (missing.isNotEmpty()) _attendance.upd { m -> m + missing.associateWith { AttStatus.PRESENT } }
        addAudit(AuditType.ATTENDANCE, actor, "Attendance submitted for Class $sectionKey", null)
    }

    /** Biometric / card scan simulation. Returns a human readable result. */
    fun scanCard(rollNo: String, actor: String): String {
        val s = _students.value.firstOrNull { it.rollNo == rollNo.trim() || it.id.equals(rollNo.trim(), true) }
            ?: return "No student found for \"$rollNo\"."
        if (!s.active) return "${s.name} is withdrawn — scan rejected."
        val now = java.time.LocalTime.now()
        val status = if (now.hour * 60 + now.minute > 8 * 60 + 15) AttStatus.LATE else AttStatus.PRESENT
        _attendance.upd { it + (s.id to status) }
        addAudit(AuditType.SCAN, actor, "Card scan: ${s.name} (Roll ${s.rollNo}) marked ${status.label}", s.id)
        return "${s.name} · ${s.classLabel} marked ${status.label}"
    }

    fun addAudit(type: AuditType, actor: String, text: String, studentId: String?) {
        _audit.upd { listOf(AuditEntry(nextId("AUD"), System.currentTimeMillis(), type, actor, text, studentId)) + it }
    }

    fun logWhatsApp(actor: String, s: Student) {
        val p = parentOf(s)
        addAudit(AuditType.WHATSAPP, actor, "Absence alert opened for ${p?.name ?: s.fatherName} (${p?.phone ?: "—"}) — ${s.name}, ${s.classLabel}", s.id)
    }

    fun setWaTemplate(t: String) { _waTemplate.upd { t } }
    fun setTeacherFullAccess(b: Boolean) { _teacherFullAccess.upd { b } }

    // ------------------------------------------------------------------ students / admissions
    fun importStudents(rows: List<ImportRow>): ImportResult {
        val valid = rows.filter { it.valid }
        if (valid.isEmpty()) return ImportResult(0, "", "")
        val list = _students.value.toMutableList()
        val parents = _parents.value.toMutableMap()
        var num = (list.maxOfOrNull { it.rollNo.toIntOrNull() ?: 0 } ?: 1000) + 1
        val perClass = list.groupingBy { it.sectionKey }.eachCount().toMutableMap()
        val first = "STU-$num"
        val rnd = SecureRandom()
        for (r in valid) {
            val mob = normalizeMobile(r.mobile)
            var parent = parents.values.firstOrNull { normalizeMobile(it.phone) == mob && it.name.equals(r.father, true) }
            if (parent == null) {
                val pn = parents.size + 1
                parent = Parent("PAR-%04d".format(pn + 5000), r.father, mob, "", "par${6000 + pn}", genPassword(rnd))
                parent = parent.copy(cnic = "31202-%07d-%d".format(rnd.nextInt(10_000_000), 1 + rnd.nextInt(9)))
                parents[parent.id] = parent
            }
            val g = r.grade.trim().toInt()
            val sec = r.section.trim().uppercase()[0]
            val key = secKey(g, sec)
            val roll = (perClass[key] ?: 0) + 1
            perClass[key] = roll
            list.add(
                Student(
                    "STU-$num", num.toString(), r.name.trim(), r.father.trim(), g, sec, roll, r.bForm.trim(), parent.id,
                    "", "Rahim Yar Khan", "stu$num", genPassword(rnd), false, false, true, LocalDate.now().year
                )
            )
            num++
        }
        setStudents(list)
        _parents.upd { parents }
        _ledger.upd { l -> if (l.isEmpty()) l else l.dropLast(1) + l.last().copy(admissions = l.last().admissions + valid.size) }
        addAudit(AuditType.SYSTEM, "Admin", "Bulk admission import: ${valid.size} students added ($first – STU-${num - 1})", null)
        return ImportResult(valid.size, first, "STU-${num - 1}")
    }

    fun withdrawStudent(id: String) {
        val s = _studentMap.value[id] ?: return
        if (!s.active) return
        setStudents(_students.value.map { if (it.id == id) it.copy(active = false) else it })
        _ledger.upd { l -> if (l.isEmpty()) l else l.dropLast(1) + l.last().copy(withdrawals = l.last().withdrawals + 1) }
        addAudit(AuditType.SYSTEM, "Admin", "${s.name} (${s.id}) withdrawn from ${s.classLabel}", id)
    }

    fun readmitStudent(id: String) {
        val s = _studentMap.value[id] ?: return
        if (s.active) return
        setStudents(_students.value.map { if (it.id == id) it.copy(active = true) else it })
        _ledger.upd { l -> if (l.isEmpty()) l else l.dropLast(1) + l.last().copy(admissions = l.last().admissions + 1) }
        addAudit(AuditType.SYSTEM, "Admin", "${s.name} (${s.id}) re-admitted to ${s.classLabel}", id)
    }

    fun setTextbook(id: String, issued: Boolean) {
        setStudents(_students.value.map { if (it.id == id) it.copy(textbookIssued = issued) else it })
    }

    fun issueTextbooksForGrade(grade: Int): Int {
        var n = 0
        setStudents(_students.value.map {
            if (it.grade == grade && it.active && !it.textbookIssued) { n++; it.copy(textbookIssued = true) } else it
        })
        addAudit(AuditType.SYSTEM, "Store Section", "Free textbooks issued to $n pending students of Grade $grade", null)
        return n
    }

    fun setPeef(id: String, eligible: Boolean) {
        setStudents(_students.value.map { if (it.id == id) it.copy(peefEligible = eligible) else it })
    }

    // ------------------------------------------------------------------ credentials
    private val alphabet = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"
    fun genPassword(rnd: SecureRandom = SecureRandom()): String =
        (1..8).map { alphabet[rnd.nextInt(alphabet.length)] }.joinToString("")

    fun resetPassword(studentId: String): String {
        val pw = genPassword()
        setStudents(_students.value.map { if (it.id == studentId) it.copy(password = pw) else it })
        return pw
    }

    fun resetCredentials(ids: Collection<String>, includeParents: Boolean): Int {
        val set = ids.toSet()
        val rnd = SecureRandom()
        val parentIds = HashSet<String>()
        setStudents(_students.value.map {
            if (it.id in set) { parentIds.add(it.parentId); it.copy(password = genPassword(rnd)) } else it
        })
        if (includeParents) _parents.upd { m -> m.mapValues { (k, p) -> if (k in parentIds) p.copy(password = genPassword(rnd)) else p } }
        addAudit(AuditType.SYSTEM, "Admin", "Passwords regenerated for ${set.size} student accounts" + if (includeParents) " and linked parents" else "", null)
        return set.size
    }

    // ------------------------------------------------------------------ front desk & gate pass
    fun addVisitor(name: String, cnic: String, mobile: String, type: VisitorType, purpose: String, meeting: String) {
        val t = java.time.LocalTime.now()
        val v = Visitor(nextId("VIS"), name.trim(), cnic.trim(), mobile.trim(), type, purpose.trim(), meeting.trim(), "%02d:%02d".format(t.hour, t.minute), null)
        _visitors.upd { listOf(v) + it }
    }

    fun checkOutVisitor(id: String) {
        val t = java.time.LocalTime.now()
        _visitors.upd { l -> l.map { if (it.id == id) it.copy(checkOut = "%02d:%02d".format(t.hour, t.minute)) else it } }
    }

    fun createGatePass(studentId: String, reason: String, mode: String, person: String, date: String, time: String): GatePass {
        val rnd = SecureRandom()
        var code: String
        do { code = (100000 + rnd.nextInt(900000)).toString() } while (_gatePasses.value.any { it.code == code })
        val gp = GatePass(nextId("GP"), studentId, reason, mode, person, date, time, code, "Active")
        _gatePasses.upd { listOf(gp) + it }
        return gp
    }

    fun setGatePassStatus(id: String, status: String) {
        _gatePasses.upd { l -> l.map { if (it.id == id) it.copy(status = status) else it } }
    }

    // ------------------------------------------------------------------ HR
    fun addTeacher(name: String, cnic: String, phone: String, bps: Int, designation: String, subject: String, sections: List<String>): Teacher {
        val num = (_teachers.value.maxOf { it.id.removePrefix("TCH-").toIntOrNull() ?: 0 }) + 1
        val t = Teacher(
            "TCH-$num", name.trim(), cnic.trim(), phone.trim(), bps, designation, "—", subject,
            ALL_SUBJECT_NAMES.indexOf(subject), sections, "tch$num", genPassword()
        )
        _teachers.upd { it + t }
        return t
    }

    fun addStaff(name: String, designation: String, bps: Int, cnic: String, phone: String, shift: String) {
        val num = _staff.value.size + 201
        _staff.upd { it + SupportStaff("STF-$num", name.trim(), designation.trim(), bps, cnic.trim(), phone.trim(), shift) }
    }

    fun applyLeave(teacherId: String, type: String, from: String, to: String, reason: String) {
        val t = teacherById(teacherId) ?: return
        _leaves.upd { listOf(LeaveRequest(nextId("LV"), t.id, t.name, type, from, to, reason, ReqStatus.PENDING)) + it }
    }

    fun decideLeave(id: String, approve: Boolean) {
        _leaves.upd { l -> l.map { if (it.id == id) it.copy(status = if (approve) ReqStatus.APPROVED else ReqStatus.DECLINED) else it } }
    }

    fun addTask(title: String, detail: String, assigneeId: String, assigneeName: String, due: String, priority: Priority) {
        _tasks.upd { listOf(StaffTask(nextId("TSK"), title.trim(), detail.trim(), assigneeId, assigneeName, due, priority, false)) + it }
    }

    fun toggleTask(id: String) {
        _tasks.upd { l -> l.map { if (it.id == id) it.copy(done = !it.done) else it } }
    }

    fun teacherCheckIn(id: String) {
        val t = java.time.LocalTime.now()
        _staffAtt.upd { it + (id to StaffAtt("%02d:%02d".format(t.hour, t.minute), null)) }
    }

    fun teacherCheckOut(id: String) {
        val t = java.time.LocalTime.now()
        _staffAtt.upd { m -> m + (id to StaffAtt(m[id]?.inTime, "%02d:%02d".format(t.hour, t.minute))) }
    }

    // ------------------------------------------------------------------ timetable
    /** Returns a conflict description or null if the teacher is free (entry then saved). */
    fun checkTeacherConflict(grade: Int, section: Char, day: Int, period: Int, teacherId: String?): String? {
        if (teacherId == null) return null
        val tt = _timetable.value
        for (s in 0 until 48) {
            val g = s / 4 + 1
            val c = 'A' + s % 4
            if (g == grade && c == section) continue
            val e = tt[ttKey(g, c, day, period)] ?: continue
            if (e.teacherId == teacherId) {
                val name = teacherById(teacherId)?.name ?: teacherId
                return "$name is already teaching ${e.subject} in Class $g-$c on ${DAYS[day]} (P${period + 1})."
            }
        }
        return null
    }

    fun setTimetableEntry(grade: Int, section: Char, day: Int, period: Int, subject: String, teacherId: String?): String? {
        val conflict = checkTeacherConflict(grade, section, day, period, teacherId)
        if (conflict != null) return conflict
        _timetable.upd { it + (ttKey(grade, section, day, period) to TTEntry(subject, teacherId)) }
        return null
    }

    fun findConflicts(): List<String> {
        val seen = HashMap<String, String>()
        val out = ArrayList<String>()
        for ((k, e) in _timetable.value) {
            val tid = e.teacherId ?: continue
            val parts = k.split("|")
            val slotKey = "$tid|${parts[1]}|${parts[2]}"
            val prev = seen[slotKey]
            if (prev != null) {
                val name = teacherById(tid)?.name ?: tid
                out.add("$name double-booked on ${DAYS[parts[1].toInt()]} P${parts[2].toInt() + 1}: ${prev} and ${parts[0]}")
            } else seen[slotKey] = parts[0]
        }
        return out
    }

    // ------------------------------------------------------------------ diary
    fun postDiary(t: Teacher, grade: Int, section: Char, subject: String, classwork: String, homework: String) {
        val d = today()
        val entry = DiaryEntry(nextId("DRY"), grade, section, subject, classwork.trim(), homework.trim(), d, t.id, t.name)
        _diary.upd { l ->
            val rest = l.filterNot { it.date == d && it.grade == grade && it.section == section && it.subject == subject }
            listOf(entry) + rest
        }
    }

    // ------------------------------------------------------------------ marks & online exams
    fun setMark(studentId: String, subject: String, term: Term, mark: Int) {
        _marks.upd { it + (markKey(studentId, subject, term) to mark.coerceIn(0, 100)) }
    }

    fun publishExam(e: OnlineExam) { _exams.upd { listOf(e) + it } }
    fun deleteExam(id: String) { _exams.upd { l -> l.filterNot { it.id == id } } }

    fun submitAttempt(a: ExamAttempt) {
        _attempts.upd { l -> l.filterNot { it.examId == a.examId && it.studentId == a.studentId } + a }
    }

    // ------------------------------------------------------------------ circulars / events
    fun publishCircular(c: Circular) { _circulars.upd { listOf(c) + it } }
    fun deleteCircular(id: String) { _circulars.upd { l -> l.filterNot { it.id == id } } }
    fun newId(prefix: String) = nextId(prefix)

    fun addEvent(date: LocalDate, title: String, type: String) {
        _events.upd { l -> (l + CalEvent(nextId("EV"), date, title.trim(), type)).sortedBy { it.date } }
    }

    // ------------------------------------------------------------------ complaints & requests
    fun submitComplaint(studentId: String, parentName: String, subject: String, body: String) {
        _complaints.upd { listOf(Complaint(nextId("CMP"), studentId, parentName, subject.trim(), body.trim(), TicketStatus.PENDING, today(), "")) + it }
    }

    fun updateComplaint(id: String, status: TicketStatus, response: String) {
        _complaints.upd { l -> l.map { if (it.id == id) it.copy(status = status, response = response.ifBlank { it.response }) else it } }
    }

    fun submitStudentLeave(studentId: String, from: String, to: String, reason: String) {
        _studentLeaves.upd { listOf(StudentLeave(nextId("SL"), studentId, from, to, reason.trim(), ReqStatus.PENDING, today())) + it }
    }

    fun decideStudentLeave(id: String, approve: Boolean) {
        val l = _studentLeaves.value.firstOrNull { it.id == id } ?: return
        _studentLeaves.upd { list -> list.map { if (it.id == id) it.copy(status = if (approve) ReqStatus.APPROVED else ReqStatus.DECLINED) else it } }
        if (approve) {
            val now = LocalDate.now()
            val from = runCatching { LocalDate.parse(l.from) }.getOrNull()
            val to = runCatching { LocalDate.parse(l.to) }.getOrNull()
            if (from != null && to != null && !now.isBefore(from) && !now.isAfter(to)) setAttendance(l.studentId, AttStatus.EXCUSED)
        }
    }

    fun requestCertificate(studentId: String, type: CertType, reason: String) {
        _certRequests.upd { listOf(CertRequest(nextId("CRQ"), studentId, type, reason.trim(), today(), "Pending")) + it }
    }

    fun declineCertRequest(id: String) {
        _certRequests.upd { l -> l.map { if (it.id == id) it.copy(status = "Declined") else it } }
    }

    fun issueCertificate(studentId: String, type: CertType, issuedBy: String, requestId: String? = null): IssuedCert {
        val seq = _issued.value.size + 1
        val cert = IssuedCert("GHSC-${type.code}-${LocalDate.now().year}-%04d".format(seq), studentId, type, today(), issuedBy)
        _issued.upd { listOf(cert) + it }
        if (requestId != null) _certRequests.upd { l -> l.map { if (it.id == requestId) it.copy(status = "Issued") else it } }
        val s = _studentMap.value[studentId]
        addAudit(AuditType.SYSTEM, issuedBy, "${type.label} ${cert.serial} issued to ${s?.name ?: studentId}", studentId)
        return cert
    }

    // ------------------------------------------------------------------ PTM / messages
    fun bookPtm(slotId: String, studentId: String): String? {
        val slot = _ptm.value.firstOrNull { it.id == slotId } ?: return "Slot not found."
        if (slot.bookedStudentId != null) return "This slot has just been booked by someone else."
        if (_ptm.value.any { it.teacherId == slot.teacherId && it.bookedStudentId == studentId })
            return "You already have a slot with ${slot.teacherName}."
        _ptm.upd { l -> l.map { if (it.id == slotId) it.copy(bookedStudentId = studentId) else it } }
        return null
    }

    fun cancelPtm(slotId: String) {
        _ptm.upd { l -> l.map { if (it.id == slotId) it.copy(bookedStudentId = null) else it } }
    }

    fun sendMessage(studentId: String, parentName: String, t: Teacher, subject: String, body: String) {
        _messages.upd { listOf(ParentMessage(nextId("MSG"), studentId, parentName, t.id, t.name, subject.trim(), body.trim(), today(), null)) + it }
    }

    fun replyMessage(id: String, text: String) {
        _messages.upd { l -> l.map { if (it.id == id) it.copy(reply = text.trim()) else it } }
    }

    // ------------------------------------------------------------------ library
    fun returnLoan(id: String) { _loans.upd { l -> l.map { if (it.id == id) it.copy(returned = true) else it } } }

    fun issueLoan(studentId: String, title: String, author: String) {
        val now = LocalDate.now()
        _loans.upd { listOf(LibraryLoan(nextId("LN"), studentId, title.trim(), author.trim(), now, now.plusDays(14), false)) + it }
    }
}
