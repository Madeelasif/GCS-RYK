package pk.edu.ghsc.erp.util

import pk.edu.ghsc.erp.data.AttStatus
import pk.edu.ghsc.erp.data.Parent
import pk.edu.ghsc.erp.data.Student
import java.time.LocalDate

val WA_PLACEHOLDERS = listOf("{parent_name}", "{student_name}", "{roll_no}", "{class_name}", "{status}", "{date}")

/** Fills the customisable WhatsApp absence template for one student. */
fun renderWaTemplate(tpl: String, s: Student, p: Parent?, status: AttStatus, date: LocalDate = LocalDate.now()): String =
    tpl.replace("{parent_name}", p?.name ?: s.fatherName)
        .replace("{student_name}", s.name)
        .replace("{roll_no}", s.rollNo)
        .replace("{class_name}", s.classLabel)
        .replace("{status}", status.label)
        .replace("{date}", fmtDate(date))
