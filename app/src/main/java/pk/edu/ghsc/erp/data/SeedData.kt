package pk.edu.ghsc.erp.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Random

/** Deterministic, well-mixed hash (FNV-1a) used for repeatable marks / attendance history. */
fun stableHash(vararg parts: Any): Int {
    var h = 0x811C9DC5.toInt()
    for (part in parts) {
        for (c in part.toString()) {
            h = (h xor c.code) * 16777619
        }
        h = (h xor 0x7C) * 16777619
    }
    return h and 0x7fffffff
}

fun ttKey(grade: Int, section: Char, day: Int, period: Int) = "$grade-$section|$day|$period"

data class AdminUser(
    val id: String,
    val name: String,
    val designation: String,
    val loginId: String,
    val password: String
)

data class ExamSlot(val subject: String, val date: LocalDate, val time: String)

class Seed(
    val admin: AdminUser,
    val students: List<Student>,
    val parents: List<Parent>,
    val teachers: List<Teacher>,
    val staff: List<SupportStaff>,
    val timetable: Map<String, TTEntry>,
    val attendance: Map<String, AttStatus>,
    val diary: List<DiaryEntry>,
    val visitors: List<Visitor>,
    val leaves: List<LeaveRequest>,
    val tasks: List<StaffTask>,
    val loans: List<LibraryLoan>,
    val circulars: List<Circular>,
    val events: List<CalEvent>,
    val exams: List<OnlineExam>,
    val papers: List<PastPaper>,
    val videos: List<VideoLecture>,
    val audit: List<AuditEntry>,
    val ptm: List<PtmSlot>,
    val complaints: List<Complaint>,
    val studentLeaves: List<StudentLeave>,
    val certRequests: List<CertRequest>,
    val messages: List<ParentMessage>,
    val ledger: List<LedgerMonth>,
    val demoStudentId: String,
    val demoParentId: String,
    val demoTeacherId: String
)

fun baseMark(studentId: String, subject: String, term: Term): Int {
    val ability = 42 + stableHash(studentId) % 46
    val noise = (stableHash(studentId, subject) % 21) - 10
    val termNoise = (stableHash(studentId, subject, term.name) % 11) - 5
    val bias = if (term == Term.MID) 3 else 0
    return (ability + noise + termNoise + bias).coerceIn(12, 99)
}

fun nextSchoolDay(from: LocalDate): LocalDate {
    var d = from
    while (d.dayOfWeek == DayOfWeek.SUNDAY) d = d.plusDays(1)
    return d
}

const val UPCOMING_EXAM = "Pre-Annual Examination 2026-27"

fun buildDateSheet(grade: Int, today: LocalDate = LocalDate.now()): List<ExamSlot> {
    var d = nextSchoolDay(today.plusDays(7))
    val time = if (grade >= 9) "09:00 – 12:00" else "09:00 – 11:00"
    return subjectsFor(grade).map { subject ->
        val slot = ExamSlot(subject, d, time)
        d = nextSchoolDay(d.plusDays(1))
        slot
    }
}

private val FIRST = listOf(
    "Ahmed", "Ali", "Hassan", "Hussain", "Usman", "Bilal", "Hamza", "Zain", "Abdullah", "Umar",
    "Faizan", "Talha", "Saad", "Daniyal", "Rayyan", "Arslan", "Haris", "Shahzaib", "Awais", "Waqas",
    "Adeel", "Junaid", "Kashif", "Imran", "Irfan", "Noman", "Rizwan", "Shoaib", "Tayyab", "Yasir",
    "Zeeshan", "Adnan", "Faraz", "Fahad", "Danish", "Ammar", "Anas", "Hashir", "Huzaifa", "Ibrahim",
    "Ismail", "Moiz", "Owais", "Qasim", "Sameer", "Taha", "Uzair", "Wahab", "Younas", "Zubair",
    "Abubakar", "Ayaan", "Rohail", "Shayan", "Mubashir", "Rehan", "Sultan", "Fawad", "Haider", "Maaz"
)
private val FATHER_FIRST = listOf(
    "Abdul Rehman", "Muhammad Aslam", "Ghulam Mustafa", "Muhammad Iqbal", "Abdul Majeed", "Muhammad Younas",
    "Allah Ditta", "Ghulam Farid", "Muhammad Siddique", "Abdul Ghaffar", "Muhammad Ashraf", "Nazir Ahmad",
    "Bashir Ahmad", "Muhammad Sharif", "Abdul Latif", "Muhammad Ramzan", "Khuda Bakhsh", "Muhammad Nawaz",
    "Muhammad Akram", "Muhammad Yaqoob", "Abdul Waheed", "Ghulam Rasool", "Muhammad Arshad", "Liaquat Ali",
    "Muhammad Shafiq", "Muhammad Din", "Rab Nawaz", "Muhammad Saleem", "Abdul Hameed", "Muhammad Tufail"
)
private val SURNAMES = listOf(
    "Arain", "Bhatti", "Baloch", "Chaudhry", "Gill", "Joiya", "Khan", "Lashari", "Mahar", "Malik",
    "Mughal", "Qureshi", "Rajput", "Sheikh", "Siddiqui", "Tarar", "Warraich", "Ansari", "Dahar", "Khosa"
)
private val AREAS = listOf(
    "Model Town", "Gulshan-e-Iqbal", "Satellite Town", "Muslim Colony", "Abbasia Colony", "Railway Colony",
    "Shalimar Colony", "Mohalla Islam Pura", "Gulistan Colony", "Liaqatpur Road", "Allama Iqbal Colony",
    "Jinnah Colony", "Khanpur Road", "Chak 99-P", "Basti Hajipur"
)
private val TEACHER_FIRST = listOf(
    "Tariq Mehmood", "Shazia Parveen", "Naveed Akhtar", "Rukhsana Kausar", "Imtiaz Hussain", "Nasreen Akhtar",
    "Khalid Pervaiz", "Samina Kanwal", "Rashid Minhas", "Farzana Bibi", "Javed Iqbal", "Ayesha Siddiqa",
    "Mushtaq Ahmad", "Humaira Bashir", "Sajid Mehmood", "Tahira Naseem"
)
private val MOBILE_OPS = listOf("00", "01", "02", "03", "10", "11", "20", "21", "30", "31", "32", "40", "41", "42", "43", "44")

private fun <T> Random.pick(list: List<T>): T = list[nextInt(list.size)]
private fun mobile(r: Random) = "03" + MOBILE_OPS[r.nextInt(MOBILE_OPS.size)] + (1_000_000 + r.nextInt(9_000_000))
private fun cnic(r: Random) = "31202-%07d-%d".format(r.nextInt(10_000_000), 1 + r.nextInt(9))

private val DIARY_BANK: Map<String, List<Pair<String, String>>> = mapOf(
    "Mathematics" to listOf(
        "Factorisation and algebraic identities with solved examples" to "Exercise 4.2, Q1–Q10 in notebook",
        "Quadratic equations: completing the square method" to "Solve Q1–Q8 of Exercise 5.1 and revise formulas",
        "Fractions and decimals: operations and word problems" to "Complete worksheet 7 (both sides)"
    ),
    "English" to listOf(
        "Reading comprehension and active/passive voice drills" to "Write a 150-word paragraph on 'My School'",
        "Grammar: tenses revision and application writing" to "Learn spellings of Unit 6; write one application for leave"
    ),
    "Urdu" to listOf(
        "سبق کی خواندگی اور مشکل الفاظ کے معانی" to "سبق کے سوالات کے جوابات کاپی پر لکھیں",
        "مضمون نویسی: وطن سے محبت" to "پندرہ سطروں پر مشتمل مضمون لکھیں"
    ),
    "Physics" to listOf(
        "Equations of motion with numerical problems" to "Numericals 3.1 to 3.6 from the textbook",
        "Force, momentum and Newton's laws demonstration" to "Draw and label diagrams of Fig. 4.3 and 4.5"
    ),
    "Chemistry" to listOf(
        "Periodic table trends and electronic configuration" to "Memorise first 20 elements with configurations",
        "Chemical bonding: ionic and covalent compounds" to "Short questions 1–10 of Chapter 4"
    ),
    "Biology" to listOf(
        "Cell structure and function; plant vs animal cell" to "Draw a labelled diagram of an animal cell",
        "Nutrition in humans: digestive system" to "Answer all short questions of Chapter 5"
    ),
    "General Science" to listOf(
        "Living and non-living things; classification basics" to "Make a chart of five plants and five animals",
        "States of matter and their properties" to "Learn definitions and complete Exercise 3"
    ),
    "Islamiat" to listOf(
        "Pillars of Islam and their importance" to "Learn Surah Al-Asr with translation",
        "Life of the Holy Prophet (PBUH): early life" to "Write five lessons learnt from the Seerah"
    ),
    "Computer Science" to listOf(
        "Number systems: binary to decimal conversion" to "Convert 10 numbers from binary to decimal",
        "Introduction to algorithms and flowcharts" to "Draw a flowchart to find the largest of three numbers"
    ),
    "Social Studies" to listOf(
        "Geography of Pakistan: provinces and rivers" to "Mark five rivers on the outline map of Pakistan",
        "Our civic responsibilities as citizens" to "Write short answers 1–6 on page 52"
    )
)

class SeedBuilder {
    private val r = Random(2026L)
    private val today = LocalDate.now()

    fun build(): Seed {
        // ---------------------------------------------------------------- students & parents
        val students = ArrayList<Student>(2100)
        val parents = LinkedHashMap<String, Parent>()
        val perSec = IntArray(48)
        for (i in 0 until 2048) {
            val secIdx = i * 48 / 2048
            val grade = secIdx / 4 + 1
            val section = 'A' + secIdx % 4
            perSec[secIdx]++
            val num = 1001 + i
            val sibling = i >= 700 && i % 9 == 4
            val first = r.pick(FIRST)
            val parent: Parent
            val father: String
            val surname: String
            val address: String
            if (sibling) {
                val base = students[i - 700]
                parent = parents.getValue(base.parentId)
                father = base.fatherName
                surname = father.substringAfterLast(' ')
                address = base.address
            } else {
                surname = r.pick(SURNAMES)
                father = r.pick(FATHER_FIRST) + " " + surname
                address = "House ${1 + r.nextInt(240)}, ${r.pick(AREAS)}, Rahim Yar Khan"
                val pn = parents.size + 1
                parent = Parent(
                    id = "PAR-%04d".format(pn),
                    name = father,
                    phone = mobile(r),
                    cnic = cnic(r),
                    loginId = "par${1000 + pn}",
                    password = "pass" + (1000 + r.nextInt(9000))
                )
                parents[parent.id] = parent
            }
            val dobYear = today.year - (grade + 5) - r.nextInt(2)
            students.add(
                Student(
                    id = "STU-$num",
                    rollNo = num.toString(),
                    name = "$first $surname",
                    fatherName = father,
                    grade = grade,
                    section = section,
                    classRoll = perSec[secIdx],
                    bForm = cnic(r),
                    parentId = parent.id,
                    dob = "%04d-%02d-%02d".format(dobYear, 1 + r.nextInt(12), 1 + r.nextInt(28)),
                    address = address,
                    loginId = "stu$num",
                    password = "pass" + (1000 + r.nextInt(9000)),
                    textbookIssued = r.nextInt(100) < 88,
                    peefEligible = grade >= 5 && r.nextInt(100) < 14,
                    active = true,
                    admissionYear = today.year - r.nextInt(grade.coerceAtMost(6))
                )
            )
        }

        // Demo accounts: student in 10-A, parent with a second child in 6-B (multi-child switcher)
        val demoIdx = students.indexOfFirst { it.grade == 10 && it.section == 'A' }
        val demoParentId = students[demoIdx].parentId
        val child2Idx = students.indexOfFirst { it.grade == 6 && it.section == 'B' }
        val dp = parents.getValue(demoParentId)
        val c2 = students[child2Idx]
        students[child2Idx] = c2.copy(
            parentId = demoParentId,
            fatherName = dp.name,
            name = c2.name.substringBeforeLast(' ') + " " + dp.name.substringAfterLast(' '),
            address = students[demoIdx].address
        )
        students[demoIdx] = students[demoIdx].copy(password = DEMO_PASSWORD)
        parents[demoParentId] = dp.copy(password = DEMO_PASSWORD)
        val usedParents = students.map { it.parentId }.toSet()
        val parentList = parents.values.filter { it.id in usedParents }
        val demoStudentId = students[demoIdx].id

        // ---------------------------------------------------------------- teachers
        val bpsByJ = listOf(14, 14, 16, 16, 17, 18)
        val desigByJ = listOf(
            "Elementary School Educator", "Elementary School Educator", "Secondary School Educator",
            "Secondary School Educator", "Subject Specialist", "Subject Specialist (Sr.)"
        )
        val qualByJ = listOf("B.A., B.Ed.", "B.Sc., B.Ed.", "M.A., B.Ed.", "M.Sc., B.Ed.", "M.A./M.Sc., M.Ed.", "M.Phil., M.Ed.")
        val teachers = ArrayList<Teacher>(48)
        for (k in 0 until 8) for (j in 0 until 6) {
            val idx = k * 6 + j
            val grades = listOf(2 * j + 1, 2 * j + 2)
            val sections = grades.flatMap { g -> "ABCD".map { secKey(g, it) } }
            teachers.add(
                Teacher(
                    id = "TCH-${101 + idx}",
                    name = TEACHER_FIRST[idx % 16] + " " + SURNAMES[(idx / 16 * 5 + idx) % SURNAMES.size],
                    cnic = cnic(r),
                    phone = mobile(r),
                    bps = bpsByJ[j],
                    designation = desigByJ[j],
                    qualification = qualByJ[j],
                    subject = subjectsFor(grades[0])[k],
                    slot = k,
                    sections = sections,
                    loginId = "tch${101 + idx}",
                    password = "pass" + (1000 + r.nextInt(9000))
                )
            )
        }
        val demoTeacherIdx = 2 * 6 + 4 // Mathematics, grades 9–10
        teachers[demoTeacherIdx] = teachers[demoTeacherIdx].copy(password = DEMO_PASSWORD)
        val demoTeacherId = teachers[demoTeacherIdx].id

        fun teacherFor(grade: Int, subject: String): Teacher =
            teachers.first { it.subject == subject && it.sections.any { s -> s.startsWith("$grade-") } }

        val admin = AdminUser("ADM-001", "Prof. Khalid Mehmood Qureshi", "Principal (BPS-19)", "principal", DEMO_PASSWORD)

        // ---------------------------------------------------------------- support staff
        val staffDefs = listOf(
            "Muhammad Rafique" to ("Senior Clerk" to 16), "Shahid Mahmood" to ("Junior Clerk" to 11),
            "Naeem Akhtar" to ("Store Keeper" to 11), "Mrs. Bushra Anwar" to ("Librarian" to 16),
            "Zahid Hussain" to ("Lab Assistant (Science)" to 11), "Adnan Ghaffar" to ("Lab Assistant (Computer)" to 11),
            "Ghulam Abbas" to ("Naib Qasid" to 3), "Muhammad Ramzan" to ("Naib Qasid" to 3),
            "Allah Bachaya" to ("Naib Qasid" to 3), "Fazal Karim" to ("Chowkidar" to 3),
            "Dilawar Khan" to ("Chowkidar" to 3), "Bashir Masih" to ("Sanitary Worker" to 1),
            "Yaqoob Masih" to ("Sanitary Worker" to 1), "Muhammad Hanif" to ("Driver (School Van)" to 5)
        )
        val staff = staffDefs.mapIndexed { i, (n, d) ->
            SupportStaff("STF-${201 + i}", n, d.first, d.second, cnic(r), mobile(r), if (i % 3 == 0) "08:00 – 14:00" else "07:30 – 13:30")
        }

        // ---------------------------------------------------------------- timetable (conflict-free by construction)
        val tt = HashMap<String, TTEntry>(2400)
        for (s in 0 until 48) {
            val g = s / 4 + 1
            val c = 'A' + s % 4
            for (d in 0 until 6) for (p in 0 until PERIODS) {
                val slot = (p + d + s) % 10
                tt[ttKey(g, c, d, p)] = if (slot < 8) {
                    TTEntry(subjectsFor(g)[slot], teachers[slot * 6 + s / 8].id)
                } else {
                    TTEntry(if (slot == 8) ACTIVITY_LIBRARY else ACTIVITY_GAMES, null)
                }
            }
        }

        // ---------------------------------------------------------------- attendance (today)
        val att = HashMap<String, AttStatus>(2200)
        for (st in students) {
            val x = r.nextInt(100)
            att[st.id] = when {
                x < 90 -> AttStatus.PRESENT
                x < 95 -> AttStatus.ABSENT
                x < 98 -> AttStatus.LATE
                else -> AttStatus.EXCUSED
            }
        }

        // ---------------------------------------------------------------- diary
        val diary = ArrayList<DiaryEntry>()
        var dn = 1
        for (s in 0 until 48) {
            val g = s / 4 + 1
            val c = 'A' + s % 4
            for ((dayOffset, slots) in listOf(0 to listOf(0, 1, 2), 1 to listOf(3, 4))) {
                for (slot in slots) {
                    val subject = subjectsFor(g)[slot]
                    val t = teachers[slot * 6 + s / 8]
                    val bank = DIARY_BANK[subject]
                    val (cw, hw) = if (bank != null) bank[(s + slot + dayOffset) % bank.size]
                    else "Continued current chapter with examples and oral questions" to "Complete Exercise ${1 + (s + slot) % 6} in notebook"
                    diary.add(
                        DiaryEntry(
                            "DRY-${dn++}", g, c, subject, cw, hw,
                            today.minusDays(dayOffset.toLong()).toString(), t.id, t.name
                        )
                    )
                }
            }
        }

        // ---------------------------------------------------------------- visitors
        val vTypes = VisitorType.values()
        val purposes = listOf(
            "Enquiry about Class 6 admission", "Collecting character certificate", "Meeting regarding child's attendance",
            "Delivering official letter from District Education Authority", "Parent meeting with class teacher",
            "Admission inquiry for Class 9 (Science)", "Verification of B-Form documents", "Meeting with Principal"
        )
        val meet = listOf("Principal", "Admission Clerk", "Senior Clerk", "Class Teacher", "Principal", "Vice Principal Office")
        val visitors = (0 until 10).map { i ->
            val inH = 8 + i / 3
            val inM = (i * 7) % 60
            Visitor(
                "VIS-${1001 + i}", r.pick(FIRST) + " " + r.pick(SURNAMES), cnic(r), mobile(r),
                vTypes[i % vTypes.size], purposes[i % purposes.size], meet[i % meet.size],
                "%02d:%02d".format(inH, inM),
                if (i % 3 == 2) null else "%02d:%02d".format(inH, (inM + 25) % 60)
            )
        }

        // ---------------------------------------------------------------- HR
        val leaves = listOf(
            LeaveRequest("LV-001", teachers[3].id, teachers[3].name, "Casual Leave", today.plusDays(2).toString(), today.plusDays(3).toString(), "Family function out of town", ReqStatus.PENDING),
            LeaveRequest("LV-002", teachers[11].id, teachers[11].name, "Medical Leave", today.plusDays(1).toString(), today.plusDays(4).toString(), "Doctor advised bed rest (medical certificate attached)", ReqStatus.PENDING),
            LeaveRequest("LV-003", teachers[26].id, teachers[26].name, "Earned Leave", today.plusDays(10).toString(), today.plusDays(14).toString(), "Umrah travel plan", ReqStatus.PENDING),
            LeaveRequest("LV-004", teachers[demoTeacherIdx].id, teachers[demoTeacherIdx].name, "Casual Leave", today.minusDays(20).toString(), today.minusDays(20).toString(), "Personal work at district office", ReqStatus.APPROVED),
            LeaveRequest("LV-005", teachers[40].id, teachers[40].name, "Casual Leave", today.minusDays(9).toString(), today.minusDays(8).toString(), "Attending a cousin's wedding", ReqStatus.DECLINED)
        )
        val tasks = listOf(
            StaffTask("TSK-001", "Submit Mid-Term result gazette (Grades 9–10)", "Compile section-wise gazette and hand over to the Principal's office.", demoTeacherId, teachers[demoTeacherIdx].name, today.plusDays(2).toString(), Priority.HIGH, false),
            StaffTask("TSK-002", "Verify B-Form data of new admissions", "Cross-check NADRA B-Form numbers against admission register for Class 10-A.", demoTeacherId, teachers[demoTeacherIdx].name, today.plusDays(5).toString(), Priority.MEDIUM, false),
            StaffTask("TSK-003", "Invigilation roster for Pre-Annual exams", "Prepare the invigilation roster for Grades 9–10.", demoTeacherId, teachers[demoTeacherIdx].name, today.minusDays(3).toString(), Priority.LOW, true),
            StaffTask("TSK-004", "Update free textbook distribution register", "Record issued/pending books for all sections.", staff[2].id, staff[2].name, today.plusDays(3).toString(), Priority.HIGH, false),
            StaffTask("TSK-005", "Repaint and clean the Science Laboratory", "Coordinate with the sanitary staff before inspection.", staff[4].id, staff[4].name, today.plusDays(7).toString(), Priority.MEDIUM, false),
            StaffTask("TSK-006", "Monthly SIS data entry on PMIU portal", "Update student and teacher attendance data for the month.", staff[0].id, staff[0].name, today.plusDays(1).toString(), Priority.HIGH, false),
            StaffTask("TSK-007", "Arrange anti-dengue awareness assembly", "Prepare banners and speakers for Monday assembly.", teachers[5].id, teachers[5].name, today.plusDays(4).toString(), Priority.LOW, false),
            StaffTask("TSK-008", "Catalogue new library books", "Enter 120 donated books in the library register.", staff[3].id, staff[3].name, today.minusDays(1).toString(), Priority.MEDIUM, true)
        )

        // ---------------------------------------------------------------- library
        val books = listOf(
            "Bang-e-Dra" to "Allama Muhammad Iqbal", "Zarb-e-Kaleem" to "Allama Muhammad Iqbal",
            "Tom Sawyer" to "Mark Twain", "Oliver Twist" to "Charles Dickens", "Alif Laila" to "Folk Tales",
            "Stories of the Prophets" to "Ibn Kathir (abridged)", "A Brief History of Pakistan" to "Dr. Ikram Ali",
            "Wonders of Science" to "N. Sharma", "Gulliver's Travels" to "Jonathan Swift",
            "Pakistan Movement" to "Dr. Safdar Mahmood", "My Dictionary (Eng–Urdu)" to "Ferozsons",
            "Treasure Island" to "R. L. Stevenson", "Heidi" to "Johanna Spyri", "Nahjul Balagha Selections" to "Compiled",
            "Mathematics Made Easy" to "A. Hameed", "Computer Basics" to "Punjab Text Book Board"
        )
        val loans = ArrayList<LibraryLoan>()
        for (n in 0 until 700) {
            val st = students[r.nextInt(students.size)]
            val b = r.pick(books)
            val issued = today.minusDays(r.nextInt(40).toLong())
            loans.add(LibraryLoan("LN-${1000 + n}", st.id, b.first, b.second, issued, issued.plusDays(14), r.nextInt(100) < 55))
        }
        loans.add(LibraryLoan("LN-D1", demoStudentId, "Mathematics Made Easy", "A. Hameed", today.minusDays(18), today.minusDays(4), false))
        loans.add(LibraryLoan("LN-D2", demoStudentId, "Zarb-e-Kaleem", "Allama Muhammad Iqbal", today.minusDays(11), today.plusDays(3), false))
        loans.add(LibraryLoan("LN-D3", demoStudentId, "Tom Sawyer", "Mark Twain", today.minusDays(40), today.minusDays(26), true))
        loans.add(LibraryLoan("LN-D4", students[child2Idx].id, "Heidi", "Johanna Spyri", today.minusDays(6), today.plusDays(8), false))

        // ---------------------------------------------------------------- circulars / downloads
        val circulars = listOf(
            Circular("CIR-001", "Winter Vacations Notice", "Notice", "Winter vacations will commence after the Pre-Annual Examinations. The school will reopen as per the Punjab School Education Department calendar. Students are advised to complete their vacation homework.", today.minusDays(2).toString(), "ALL", null, null, "winter_vacations_notice.pdf", 142, "Principal Office", null),
            Circular("CIR-002", "Pre-Annual Examination Date Sheet", "Exam", "The date sheet for the Pre-Annual Examination 2026-27 has been published. Students must carry their hall ticket and school ID card on every paper day.", today.minusDays(1).toString(), "ALL", null, null, "pre_annual_datesheet.pdf", 218, "Principal Office", null),
            Circular("CIR-003", "Free Textbooks Distribution — Pending Students", "Textbooks", "Students whose free Punjab Textbook Board books are marked Pending should collect them from the school store between 10:00 and 12:00 with their school ID.", today.minusDays(5).toString(), "STUDENTS", null, null, "free_textbooks_pending.pdf", 96, "Store Section", null),
            Circular("CIR-004", "PEEF Educational Stipend Information", "Scholarship", "Parents of eligible students are requested to keep the child's B-Form and a recent result card ready for PEEF merit stipend verification.", today.minusDays(8).toString(), "PARENTS", null, null, "peef_stipend_info.pdf", 174, "Principal Office", null),
            Circular("CIR-005", "Smart Attendance and Uniform Guidelines", "Guidelines", "All students must reach school by 07:55 am in complete uniform. Absence alerts are sent to parents' registered WhatsApp numbers every day.", today.minusDays(12).toString(), "ALL", null, null, "attendance_uniform_guidelines.pdf", 120, "Principal Office", null),
            Circular("CIR-006", "Parent-Teacher Meeting (PTM)", "Event", "A Parent-Teacher Meeting is scheduled. Parents can book their preferred slot from the Teacher Connect section of the app.", today.minusDays(3).toString(), "PARENTS", null, null, "ptm_notice.pdf", 88, "Principal Office", null),
            Circular("CIR-007", "Class 10-A Mathematics — Algebraic Identities Notes", "Class Material", "Chapter 4 notes with solved examples. Practise the exercise questions at the end of the notes.", today.minusDays(1).toString(), "STUDENTS", 10, 'A', "math_ch4_algebra_notes.pdf", 612, teachers[demoTeacherIdx].name, demoTeacherId),
            Circular("CIR-008", "Class 9 Mathematics — Practice Worksheet 5", "Class Material", "Worksheet on number systems for Class 9. Attempt before the next class.", today.minusDays(4).toString(), "STUDENTS", 9, null, "math_9_worksheet5.pdf", 301, teachers[demoTeacherIdx].name, demoTeacherId)
        )

        // ---------------------------------------------------------------- calendar
        fun ev(id: Int, d: LocalDate, title: String, type: String) = CalEvent("EV-$id", d, title, type)
        val ds = buildDateSheet(10, today)
        val events = listOf(
            ev(1, today.plusDays(3), "Anti-Dengue Awareness Walk", "Event"),
            ev(2, today.plusDays(5), "Mid-Term Result Declaration", "Event"),
            ev(3, ds.first().date, "Pre-Annual Examination begins", "Exam"),
            ev(4, ds.last().date, "Pre-Annual Examination ends", "Exam"),
            ev(5, today.plusDays(9), "Parent-Teacher Meeting (PTM)", "PTM"),
            ev(6, LocalDate.of(today.year, 12, 25), "Quaid-e-Azam Day (Public Holiday)", "Holiday"),
            ev(7, ds.last().date.plusDays(2), "Winter Vacations begin", "Holiday"),
            ev(8, today.plusDays(14), "Annual Sports Day Trials", "Event"),
            ev(9, today.plusDays(20), "Science Exhibition", "Event"),
            ev(10, LocalDate.of(today.year + 1, 2, 5), "Kashmir Solidarity Day (Holiday)", "Holiday"),
            ev(11, LocalDate.of(today.year + 1, 3, 23), "Pakistan Day (Holiday)", "Holiday"),
            ev(12, today.minusDays(6), "Mid-Term Examination concluded", "Exam"),
            ev(13, today.plusDays(1), "Staff Meeting — Result Review", "Event")
        ).sortedBy { it.date }

        // ---------------------------------------------------------------- online exams
        fun mk(subject: String, grade: Int, title: String, bank: String, minutes: Int): OnlineExam {
            val t = teacherFor(grade, subject)
            return OnlineExam("EXM-${subject.take(3).uppercase()}$grade", title, subject, grade, null, t.id, t.name, minutes, QuestionBank.get(bank), today.minusDays(2).toString())
        }
        val exams = listOf(
            mk("Mathematics", 10, "Algebra & Quadratic Equations Quiz", "MATH", 10),
            mk("Mathematics", 9, "Number Systems Quick Test", "MATH", 10),
            mk("Physics", 9, "Motion & Force MCQs", "PHYSICS", 10),
            mk("English", 10, "Grammar & Vocabulary Test", "ENGLISH", 8),
            mk("General Science", 6, "Living Things Quiz", "SCIENCE", 8),
            mk("Computer Science", 10, "Computing Basics Quiz", "COMPUTER", 8),
            mk("Urdu", 6, "اردو قواعد ٹیسٹ", "URDU", 8),
            mk("Islamiat", 6, "Pillars of Islam Quiz", "ISLAMIAT", 6)
        )

        // ---------------------------------------------------------------- BISE past papers & videos
        val papers = ArrayList<PastPaper>()
        val paperSubjects = SUBJECTS_SENIOR
        for (year in 2022..2026) for (g in 9..10) for ((i, sub) in paperSubjects.withIndex()) {
            papers.add(PastPaper("PP-$year-$g-$i", "BISE Bahawalpur (RYK Centre)", year, g, sub, if (g == 9) "Annual — Part-I" else "Annual — Part-II", 4 + (year + i) % 5))
        }
        val videos = listOf(
            VideoLecture("VID-1", "Quadratic Equations — Complete Chapter", "Mathematics", 10, teachers[demoTeacherIdx].name, 42),
            VideoLecture("VID-2", "Factorisation Techniques", "Mathematics", 9, teachers[demoTeacherIdx].name, 31),
            VideoLecture("VID-3", "Newton's Laws of Motion", "Physics", 9, teacherFor(9, "Physics").name, 38),
            VideoLecture("VID-4", "Chemical Bonding Explained", "Chemistry", 10, teacherFor(10, "Chemistry").name, 35),
            VideoLecture("VID-5", "Human Digestive System", "Biology", 10, teacherFor(10, "Biology").name, 29),
            VideoLecture("VID-6", "English Grammar: Tenses Revision", "English", 10, teacherFor(10, "English").name, 27),
            VideoLecture("VID-7", "Binary Numbers and Conversions", "Computer Science", 10, teacherFor(10, "Computer Science").name, 24),
            VideoLecture("VID-8", "Plant and Animal Cell", "General Science", 6, teacherFor(6, "General Science").name, 22),
            VideoLecture("VID-9", "Fractions Made Easy", "Mathematics", 6, teacherFor(6, "Mathematics").name, 26),
            VideoLecture("VID-10", "Past Paper Solving Session — Mathematics 2025", "Mathematics", 10, teachers[demoTeacherIdx].name, 55)
        )

        // ---------------------------------------------------------------- PTM slots & messages
        val ptmDate = nextSchoolDay(today.plusDays(9))
        val ptmTimes = listOf("09:00", "09:15", "09:30", "09:45", "10:00", "10:15")
        val byClass = students.groupBy { it.sectionKey }
        val ptm = ArrayList<PtmSlot>()
        for (t in teachers) for ((i, tm) in ptmTimes.withIndex()) {
            val booked = if (r.nextInt(100) < 25) byClass.getValue(t.sections[r.nextInt(t.sections.size)]).pickRandom(r).id else null
            ptm.add(PtmSlot("PTM-${t.id}-$i", t.id, t.name, t.subject, ptmDate, tm, booked))
        }
        val demoChild = students[demoIdx]
        val engT = teacherFor(10, "English")
        val matT = teachers[demoTeacherIdx]
        val messages = listOf(
            ParentMessage("MSG-1", demoChild.id, dp.name, matT.id, matT.name, "Extra practice for Mathematics", "Assalam o Alaikum. Please suggest extra practice material for ${demoChild.name} before the Pre-Annual exams.", today.minusDays(3).toString(), "Wa Alaikum Assalam. Please ask him to solve past papers of BISE Bahawalpur (last 5 years). I have also uploaded Chapter 4 notes in the Download Center."),
            ParentMessage("MSG-2", demoChild.id, dp.name, engT.id, engT.name, "Spelling improvement", "Kindly guide how my son can improve his English writing.", today.minusDays(1).toString(), null)
        )

        // ---------------------------------------------------------------- complaints / requests
        val complaints = listOf(
            Complaint("CMP-001", demoChild.id, dp.name, "Classroom fan not working", "The ceiling fans in Class 10-A are not working properly; students are facing difficulty in the afternoon.", TicketStatus.IN_REVIEW, today.minusDays(4).toString(), "Maintenance request has been forwarded to the school council."),
            Complaint("CMP-002", students[200].id, parents.getValue(students[200].parentId).name, "Textbook not received", "My child has not received the free Science textbook yet.", TicketStatus.PENDING, today.minusDays(1).toString(), ""),
            Complaint("CMP-003", students[900].id, parents.getValue(students[900].parentId).name, "Drinking water cooler", "Water cooler near Block B needs repair.", TicketStatus.PENDING, today.toString(), ""),
            Complaint("CMP-004", students[1500].id, parents.getValue(students[1500].parentId).name, "Wrong date of birth in record", "DOB in school record differs from the B-Form.", TicketStatus.RESOLVED, today.minusDays(10).toString(), "Record corrected after verifying the B-Form.")
        )
        val studentLeaves = listOf(
            StudentLeave("SL-001", demoChild.id, today.minusDays(10).toString(), today.minusDays(9).toString(), "Fever and flu", ReqStatus.APPROVED, today.minusDays(11).toString()),
            StudentLeave("SL-002", students[400].id, today.plusDays(1).toString(), today.plusDays(2).toString(), "Family wedding in Multan", ReqStatus.PENDING, today.toString()),
            StudentLeave("SL-003", students[1000].id, today.toString(), today.toString(), "Hospital appointment", ReqStatus.PENDING, today.toString())
        )
        val certRequests = listOf(
            CertRequest("CRQ-001", students[300].id, CertType.CHARACTER, "Required for admission in college", today.minusDays(2).toString(), "Pending"),
            CertRequest("CRQ-002", students[1200].id, CertType.SLC, "Family is shifting to Lahore", today.minusDays(1).toString(), "Pending"),
            CertRequest("CRQ-003", students[1700].id, CertType.BONAFIDE, "For PEEF stipend application", today.toString(), "Pending")
        )

        // ---------------------------------------------------------------- audit log (WhatsApp / attendance)
        val now = System.currentTimeMillis()
        val absents = students.filter { att[it.id] == AttStatus.ABSENT }.take(8)
        val audit = ArrayList<AuditEntry>()
        absents.forEachIndexed { i, s ->
            val p = parents.getValue(s.parentId)
            audit.add(AuditEntry("AUD-W$i", now - (i + 1) * 17 * 60_000L, AuditType.WHATSAPP, "Office (Smart Attendance)", "Absence alert opened for ${p.name} (${p.phone}) — ${s.name}, ${s.classLabel}", s.id))
        }
        audit.add(AuditEntry("AUD-Y1", now - 26 * 3_600_000L, AuditType.WHATSAPP, matT.name, "Absence alert opened for ${dp.name} (${dp.phone}) — ${demoChild.name}, ${demoChild.classLabel}", demoChild.id))
        audit.add(AuditEntry("AUD-A1", now - 3 * 3_600_000L, AuditType.ATTENDANCE, teachers[20].name, "Attendance submitted for Class 5-A", null))
        audit.add(AuditEntry("AUD-A2", now - 2 * 3_600_000L, AuditType.ATTENDANCE, teachers[31].name, "Attendance submitted for Class 7-C", null))
        audit.add(AuditEntry("AUD-S1", now - 90 * 60_000L, AuditType.SCAN, "Gate Card Reader", "Card scan: ${students[10].name} (Roll ${students[10].rollNo}) marked Present", students[10].id))

        val monthAdm = intArrayOf(18, 12, 9, 64, 38, 10, 7, 22, 11, 8, 9, 6)
        val monthWd = intArrayOf(3, 2, 4, 6, 5, 9, 14, 7, 3, 4, 5, 12)
        val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val ledger = (11 downTo 0).map { back ->
            val m = today.minusMonths(back.toLong())
            LedgerMonth(monthNames[m.monthValue - 1], monthAdm[m.monthValue - 1], monthWd[m.monthValue - 1])
        }

        return Seed(
            admin, students, parentList, teachers, staff, tt, att, diary, visitors, leaves, tasks, loans, circulars,
            events, exams, papers, videos, audit, ptm, complaints, studentLeaves, certRequests, messages, ledger,
            demoStudentId, demoParentId, demoTeacherId
        )
    }
}

private fun <T> List<T>.pickRandom(r: Random): T = this[r.nextInt(size)]
