package pk.edu.ghsc.erp.data

import java.time.LocalDate

fun markKey(studentId: String, subject: String, term: Term) = "$studentId|$subject|${term.name}"

fun markOf(overrides: Map<String, Int>, studentId: String, subject: String, term: Term): Int =
    overrides[markKey(studentId, subject, term)] ?: baseMark(studentId, subject, term)

fun marksFor(overrides: Map<String, Int>, student: Student, term: Term): List<SubjectMark> =
    subjectsFor(student.grade).map { SubjectMark(it, markOf(overrides, student.id, it, term)) }

fun percentOf(marks: List<SubjectMark>): Int {
    val total = marks.sumOf { it.total }
    return if (total == 0) 0 else marks.sumOf { it.obtained } * 100 / total
}

fun gradeLetter(pct: Int): String = when {
    pct >= 80 -> "A1"
    pct >= 70 -> "A"
    pct >= 60 -> "B"
    pct >= 50 -> "C"
    pct >= 40 -> "D"
    pct >= 33 -> "E"
    else -> "F"
}

fun gpaOf(pct: Int): Double = Math.round(pct / 25.0 * 100.0) / 100.0

fun remarkFor(pct: Int): String = when {
    pct >= 80 -> "Outstanding performance. Keep up the excellent work."
    pct >= 70 -> "Very good result. Aim higher with consistent revision."
    pct >= 60 -> "Good effort. Needs more practice in weaker subjects."
    pct >= 50 -> "Satisfactory. Regular homework and revision recommended."
    pct >= 33 -> "Needs improvement. Parents are advised to meet the class teacher."
    else -> "Unsatisfactory. Immediate attention and extra classes required."
}

fun positionInClass(overrides: Map<String, Int>, student: Student, all: List<Student>, term: Term): Int {
    val mine = percentOf(marksFor(overrides, student, term))
    var better = 0
    var total = 0
    for (s in all) {
        if (s.grade == student.grade && s.section == student.section && s.active) {
            total++
            if (percentOf(marksFor(overrides, s, term)) > mine) better++
        }
    }
    return better + 1
}

fun attendanceStats(studentId: String, today: AttStatus?): AttStats {
    val h = stableHash(studentId, "att")
    var absent = h % 8
    var late = (h / 8) % 5
    var excused = (h / 40) % 3
    var total = 60
    when (today) {
        AttStatus.ABSENT -> { absent++; total++ }
        AttStatus.LATE -> { late++; total++ }
        AttStatus.EXCUSED -> { excused++; total++ }
        AttStatus.PRESENT -> total++
        null -> {}
    }
    val present = (total - absent - late - excused).coerceAtLeast(0)
    val pct = (total - absent) * 100 / total
    return AttStats(present, absent, late, excused, pct)
}

/** Last school days of attendance. First element is today's live status (may be null = not marked). */
fun recentAttendance(studentId: String, today: AttStatus?, days: Int = 10): List<Pair<LocalDate, AttStatus?>> {
    val out = ArrayList<Pair<LocalDate, AttStatus?>>()
    val now = LocalDate.now()
    out.add(now to today)
    var d = now.minusDays(1)
    var i = 1
    while (out.size < days) {
        if (d.dayOfWeek != java.time.DayOfWeek.SUNDAY) {
            val h = stableHash(studentId, "recent", i)
            val st = when {
                h % 17 == 0 -> AttStatus.ABSENT
                h % 23 == 0 -> AttStatus.LATE
                h % 29 == 0 -> AttStatus.EXCUSED
                else -> AttStatus.PRESENT
            }
            out.add(d to st)
            i++
        }
        d = d.minusDays(1)
    }
    return out
}

data class GradeStat(val grade: Int, val enrolled: Int, val present: Int, val marked: Int) {
    val pct: Int get() = if (marked == 0) 0 else present * 100 / marked
}

fun gradeStats(students: List<Student>, attendance: Map<String, AttStatus>): List<GradeStat> {
    val enrolled = IntArray(13)
    val present = IntArray(13)
    val marked = IntArray(13)
    for (s in students) {
        if (!s.active) continue
        enrolled[s.grade]++
        val a = attendance[s.id] ?: continue
        marked[s.grade]++
        if (a == AttStatus.PRESENT || a == AttStatus.LATE) present[s.grade]++
    }
    return (1..12).map { GradeStat(it, enrolled[it], present[it], marked[it]) }
}

fun subjectAverages(students: List<Student>, overrides: Map<String, Int>, term: Term): List<Pair<String, Int>> {
    val sum = HashMap<String, Long>()
    val cnt = HashMap<String, Int>()
    for (s in students) {
        if (!s.active) continue
        for (sub in subjectsFor(s.grade)) {
            sum[sub] = (sum[sub] ?: 0L) + markOf(overrides, s.id, sub, term)
            cnt[sub] = (cnt[sub] ?: 0) + 1
        }
    }
    return ALL_SUBJECT_NAMES.mapNotNull { n ->
        val c = cnt[n] ?: 0
        if (c == 0) null else n to (sum.getValue(n) / c).toInt()
    }
}

fun overallTermPct(overrides: Map<String, Int>, student: Student, term: Term): Int =
    percentOf(marksFor(overrides, student, term))
