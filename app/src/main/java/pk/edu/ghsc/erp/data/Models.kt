package pk.edu.ghsc.erp.data

import java.time.LocalDate

const val SCHOOL_NAME = "Government High School Comprehensive, Rahim Yar Khan"
const val SCHOOL_NAME_UR = "گورنمنٹ ہائی سکول کمپری ہینسو رحیم یار خان"
const val SCHOOL_DISTRICT = "Rahim Yar Khan, Punjab — Bahawalpur Division"
const val DEMO_PASSWORD = "demo123"

enum class Role(val label: String, val urdu: String) {
    ADMIN("Principal / Admin", "پرنسپل"),
    TEACHER("Teacher", "استاد"),
    STUDENT("Student", "طالب علم"),
    PARENT("Parent", "والدین")
}

enum class AttStatus(val label: String, val urdu: String) {
    PRESENT("Present", "حاضر"),
    ABSENT("Absent", "غیر حاضر"),
    LATE("Late", "تاخیر"),
    EXCUSED("Excused", "رخصت")
}

enum class ReqStatus(val label: String) { PENDING("Pending"), APPROVED("Approved"), DECLINED("Declined") }

enum class TicketStatus(val label: String) {
    PENDING("Pending"), IN_REVIEW("In Review"), RESOLVED("Resolved")
}

enum class CertType(val label: String, val urdu: String, val code: String) {
    CHARACTER("Character Certificate", "کریکٹر سرٹیفکیٹ", "CC"),
    BONAFIDE("Bonafide Certificate", "بونافائیڈ سرٹیفکیٹ", "BC"),
    SLC("School Leaving Certificate", "اسکول لیونگ سرٹیفکیٹ", "SLC"),
    MARKSHEET("Term Mark Sheet", "مارک شیٹ", "MS"),
    ADMIT_CARD("Admit Card / Hall Ticket", "رول نمبر سلپ", "AC")
}

enum class Term(val label: String, val short: String) {
    FIRST("First Term Examination 2026", "First Term"),
    MID("Mid-Term Examination 2026", "Mid-Term")
}

enum class VisitorType(val label: String) {
    VISITOR("Campus Visitor"), INQUIRY("Admission Inquiry"), PARENT("Parent Meeting"), OFFICIAL("Official / Dept.")
}

enum class AuditType { WHATSAPP, ATTENDANCE, SCAN, SYSTEM }

enum class Priority(val label: String) { HIGH("High"), MEDIUM("Medium"), LOW("Low") }

data class Session(
    val role: Role,
    val userId: String,
    val name: String,
    val subtitle: String
)

data class Student(
    val id: String,
    val rollNo: String,
    val name: String,
    val fatherName: String,
    val grade: Int,
    val section: Char,
    val classRoll: Int,
    val bForm: String,
    val parentId: String,
    val dob: String,
    val address: String,
    val loginId: String,
    val password: String,
    val textbookIssued: Boolean,
    val peefEligible: Boolean,
    val active: Boolean,
    val admissionYear: Int
) {
    val className: String get() = "$grade-$section"
    val classLabel: String get() = "Class $grade-$section"
    val sectionKey: String get() = secKey(grade, section)
}

data class Parent(
    val id: String,
    val name: String,
    val phone: String,
    val cnic: String,
    val loginId: String,
    val password: String
)

data class Teacher(
    val id: String,
    val name: String,
    val cnic: String,
    val phone: String,
    val bps: Int,
    val designation: String,
    val qualification: String,
    val subject: String,
    val slot: Int,
    val sections: List<String>,
    val loginId: String,
    val password: String
)

data class SupportStaff(
    val id: String,
    val name: String,
    val designation: String,
    val bps: Int,
    val cnic: String,
    val phone: String,
    val shift: String
)

data class TTEntry(val subject: String, val teacherId: String?)

data class LeaveRequest(
    val id: String,
    val teacherId: String,
    val teacherName: String,
    val type: String,
    val from: String,
    val to: String,
    val reason: String,
    val status: ReqStatus
)

data class StaffTask(
    val id: String,
    val title: String,
    val detail: String,
    val assigneeId: String,
    val assigneeName: String,
    val due: String,
    val priority: Priority,
    val done: Boolean
)

data class Visitor(
    val id: String,
    val name: String,
    val cnic: String,
    val mobile: String,
    val type: VisitorType,
    val purpose: String,
    val meeting: String,
    val checkIn: String,
    val checkOut: String?
)

data class DiaryEntry(
    val id: String,
    val grade: Int,
    val section: Char,
    val subject: String,
    val classwork: String,
    val homework: String,
    val date: String,
    val teacherId: String,
    val teacherName: String
)

data class StudentLeave(
    val id: String,
    val studentId: String,
    val from: String,
    val to: String,
    val reason: String,
    val status: ReqStatus,
    val submittedOn: String
)

data class CertRequest(
    val id: String,
    val studentId: String,
    val type: CertType,
    val reason: String,
    val requestedOn: String,
    val status: String // Pending / Issued / Declined
)

data class IssuedCert(
    val serial: String,
    val studentId: String,
    val type: CertType,
    val issuedOn: String,
    val issuedBy: String
)

data class Complaint(
    val id: String,
    val studentId: String,
    val parentName: String,
    val subject: String,
    val body: String,
    val status: TicketStatus,
    val date: String,
    val response: String
)

data class Circular(
    val id: String,
    val title: String,
    val category: String,
    val body: String,
    val date: String,
    val audience: String, // ALL, TEACHERS, STUDENTS, PARENTS
    val grade: Int?,      // null = whole school
    val section: Char?,
    val fileName: String,
    val sizeKb: Int,
    val uploadedBy: String,
    val teacherId: String?
)

data class CalEvent(val id: String, val date: LocalDate, val title: String, val type: String)

data class McqQuestion(
    val text: String,
    val options: List<String>,
    val correct: Int,
    val explanation: String
)

data class OnlineExam(
    val id: String,
    val title: String,
    val subject: String,
    val grade: Int,
    val section: Char?,
    val teacherId: String,
    val teacherName: String,
    val minutes: Int,
    val questions: List<McqQuestion>,
    val createdOn: String
)

data class ExamAttempt(
    val examId: String,
    val studentId: String,
    val score: Int,
    val total: Int,
    val answers: List<Int>,
    val takenOn: String
)

data class PastPaper(
    val id: String,
    val board: String,
    val year: Int,
    val grade: Int,
    val subject: String,
    val session: String,
    val pages: Int
)

data class VideoLecture(
    val id: String,
    val title: String,
    val subject: String,
    val grade: Int,
    val teacher: String,
    val minutes: Int
)

data class LibraryLoan(
    val id: String,
    val studentId: String,
    val title: String,
    val author: String,
    val issued: LocalDate,
    val due: LocalDate,
    val returned: Boolean
)

data class AuditEntry(
    val id: String,
    val time: Long,
    val type: AuditType,
    val actor: String,
    val text: String,
    val studentId: String?
)

data class PtmSlot(
    val id: String,
    val teacherId: String,
    val teacherName: String,
    val subject: String,
    val date: LocalDate,
    val time: String,
    val bookedStudentId: String?
)

data class ParentMessage(
    val id: String,
    val studentId: String,
    val parentName: String,
    val teacherId: String,
    val teacherName: String,
    val subject: String,
    val body: String,
    val time: String,
    val reply: String?
)

data class GatePass(
    val id: String,
    val studentId: String,
    val reason: String,
    val mode: String,
    val pickupPerson: String,
    val date: String,
    val time: String,
    val code: String,
    val status: String // Active / Used / Cancelled
)

data class LedgerMonth(val label: String, val admissions: Int, val withdrawals: Int)

data class AttStats(val present: Int, val absent: Int, val late: Int, val excused: Int, val pct: Int)

data class SubjectMark(val subject: String, val obtained: Int, val total: Int = 100) {
    val pct: Int get() = obtained * 100 / total
}

data class ImportRow(
    val line: Int,
    val name: String,
    val father: String,
    val grade: String,
    val section: String,
    val bForm: String,
    val mobile: String,
    val errors: List<String>
) {
    val valid: Boolean get() = errors.isEmpty()
}

fun secKey(grade: Int, section: Char): String = "$grade-$section"

val DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
val DAYS_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
const val PERIODS = 8

/** Period start/end in minutes since midnight. Break sits between P4 and P5. */
val PERIOD_TIMES: List<Pair<Int, Int>> = listOf(
    480 to 520, 520 to 560, 560 to 600, 600 to 640,
    660 to 700, 700 to 740, 740 to 780, 780 to 820
)

fun periodLabel(p: Int): String {
    val (s, e) = PERIOD_TIMES[p]
    return "P${p + 1}  %02d:%02d–%02d:%02d".format(s / 60, s % 60, e / 60, e % 60)
}

fun hhmm(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

val SUBJECTS_JUNIOR = listOf(
    "English", "Urdu", "Mathematics", "General Science",
    "Islamiat", "Social Studies", "Computer Studies", "Drawing & Arts"
)
val SUBJECTS_SENIOR = listOf(
    "English", "Urdu", "Mathematics", "Physics",
    "Chemistry", "Biology", "Islamiat & Pak Studies", "Computer Science"
)
const val ACTIVITY_LIBRARY = "Library Period"
const val ACTIVITY_GAMES = "Sports & Activities"

fun subjectsFor(grade: Int): List<String> = if (grade <= 8) SUBJECTS_JUNIOR else SUBJECTS_SENIOR
val ALL_SUBJECT_NAMES: List<String> = (SUBJECTS_JUNIOR + SUBJECTS_SENIOR).distinct()
