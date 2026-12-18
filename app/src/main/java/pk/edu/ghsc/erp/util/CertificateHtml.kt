package pk.edu.ghsc.erp.util

import pk.edu.ghsc.erp.data.CertType
import pk.edu.ghsc.erp.data.ExamSlot
import pk.edu.ghsc.erp.data.Parent
import pk.edu.ghsc.erp.data.SCHOOL_DISTRICT
import pk.edu.ghsc.erp.data.SCHOOL_NAME
import pk.edu.ghsc.erp.data.SCHOOL_NAME_UR
import pk.edu.ghsc.erp.data.Student
import pk.edu.ghsc.erp.data.SubjectMark
import pk.edu.ghsc.erp.data.Term
import pk.edu.ghsc.erp.data.UPCOMING_EXAM
import pk.edu.ghsc.erp.data.gpaOf
import pk.edu.ghsc.erp.data.gradeLetter
import pk.edu.ghsc.erp.data.remarkFor
import java.time.LocalDate

/** Builds the official printable documents. One HTML source drives both the preview and Print / Save-as-PDF. */
object CertificateHtml {

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private const val CSS = """
        @page { size: A4; margin: 10mm; }
        * { box-sizing: border-box; }
        body { margin: 0; padding: 10px; background: #ffffff; color: #0f172a; font-family: 'Times New Roman', serif; }
        .paper { border: 6px double #3730a3; padding: 18px 20px; min-height: 96vh; position: relative; }
        .hdr { text-align: center; border-bottom: 2px solid #3730a3; padding-bottom: 10px; margin-bottom: 14px; }
        .crest { width: 54px; height: 54px; border-radius: 50%; background: #3730a3; color: #fff; display: inline-block;
                 line-height: 54px; font: bold 15px sans-serif; margin-bottom: 4px; }
        .gov { font: 11px sans-serif; letter-spacing: 1px; color: #475569; text-transform: uppercase; }
        .school { font-size: 19px; font-weight: bold; color: #1e1b4b; margin: 2px 0; }
        .ur { direction: rtl; font-size: 17px; color: #1e1b4b; margin: 2px 0; font-family: 'Noto Nastaliq Urdu','Noto Naskh Arabic',serif; }
        .dist { font: 11px sans-serif; color: #475569; }
        .title { text-align: center; font-size: 20px; font-weight: bold; letter-spacing: 1px; text-decoration: underline;
                 margin: 14px 0 4px; color: #3730a3; }
        .title-ur { text-align: center; direction: rtl; font-size: 15px; margin-bottom: 12px; color: #475569; }
        .meta { display: flex; justify-content: space-between; font: 12px sans-serif; margin-bottom: 14px; color: #334155; }
        p { font-size: 15px; line-height: 1.8; text-align: justify; margin: 8px 0; }
        table { width: 100%; border-collapse: collapse; margin: 8px 0; font: 12.5px sans-serif; }
        th, td { border: 1px solid #94a3b8; padding: 5px 7px; text-align: left; }
        th { background: #e0e7ff; color: #1e1b4b; }
        td.n, th.n { text-align: center; }
        .kv td { border: none; padding: 3px 4px; font-size: 13px; }
        .kv td.k { color: #475569; width: 34%; }
        .sig { display: flex; justify-content: space-between; margin-top: 46px; font: 12px sans-serif; text-align: center; }
        .sig div { border-top: 1px solid #0f172a; padding-top: 4px; width: 38%; }
        .foot { margin-top: 18px; font: 10.5px sans-serif; color: #64748b; text-align: center; }
        .badge { display: inline-block; padding: 2px 10px; border-radius: 12px; font: bold 12px sans-serif; }
        .pass { background: #d1fae5; color: #065f46; } .fail { background: #ffe4e6; color: #9f1239; }
        .note { font: 11.5px sans-serif; color: #475569; }
        ol { font: 12px sans-serif; color: #334155; padding-left: 18px; }
    """

    private fun page(body: String): String =
        "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">" +
            "<style>$CSS</style></head><body><div class=\"paper\">$body</div></body></html>"

    private fun header(title: String, titleUr: String, serial: String, date: String): String = """
        <div class="hdr">
          <div class="crest">GHSC</div>
          <div class="gov">Government of the Punjab · School Education Department</div>
          <div class="school">${esc(SCHOOL_NAME)}</div>
          <div class="ur">${esc(SCHOOL_NAME_UR)}</div>
          <div class="dist">${esc(SCHOOL_DISTRICT)}</div>
        </div>
        <div class="title">${esc(title.uppercase())}</div>
        <div class="title-ur">${esc(titleUr)}</div>
        <div class="meta"><span>Serial No: <b>${esc(serial)}</b></span><span>Date: <b>${esc(date)}</b></span></div>
    """

    private fun signatures(left: String = "Class Teacher / Clerk", right: String = "Principal") =
        "<div class=\"sig\"><div>${esc(left)}</div><div>${esc(right)}<br/><span style=\"font-size:10px\">$SCHOOL_NAME</span></div></div>" +
            "<div class=\"foot\">Computer generated document · Education at this school is provided free of cost by the Government of the Punjab · " +
            "Verify the serial number at the school office.</div>"

    private fun title(s: Student) = "${esc(s.name)} S/o ${esc(s.fatherName)}"

    fun build(
        type: CertType,
        s: Student,
        parent: Parent?,
        serial: String,
        issuedOn: String,
        marks: List<SubjectMark> = emptyList(),
        term: Term = Term.MID,
        position: Int = 0,
        dateSheet: List<ExamSlot> = emptyList(),
        reason: String = ""
    ): String = when (type) {
        CertType.CHARACTER -> character(s, serial, issuedOn)
        CertType.BONAFIDE -> bonafide(s, serial, issuedOn, reason)
        CertType.SLC -> slc(s, serial, issuedOn, reason)
        CertType.MARKSHEET -> markSheet(s, serial, issuedOn, marks, term, position)
        CertType.ADMIT_CARD -> admitCard(s, serial, issuedOn, dateSheet)
    }

    private fun character(s: Student, serial: String, date: String) = page(
        header("Character Certificate", "کریکٹر سرٹیفکیٹ", serial, date) +
            """
        <p>This is to certify that <b>${title(s)}</b>, Roll No. <b>${esc(s.rollNo)}</b>, B-Form No. <b>${esc(s.bForm)}</b>,
        has been a student of this institution since <b>${s.admissionYear}</b> and is presently studying in
        <b>${esc(s.classLabel)}</b>.</p>
        <p>During his stay at this school, his character and conduct have remained <b>good</b>. He is regular, disciplined and
        respectful towards teachers and fellow students. To the best of my knowledge, he bears a good moral character and has not
        been involved in any activity against school discipline.</p>
        <p>I wish him every success in life.</p>
        """ + signatures()
    )

    private fun bonafide(s: Student, serial: String, date: String, reason: String) = page(
        header("Bonafide Certificate", "بونافائیڈ سرٹیفکیٹ", serial, date) +
            """
        <p>It is certified that <b>${title(s)}</b>, holder of B-Form No. <b>${esc(s.bForm)}</b>, is a bonafide student of this school,
        currently enrolled in <b>${esc(s.classLabel)}</b> (Roll No. <b>${esc(s.rollNo)}</b>) for the session
        <b>${LocalDate.now().year}-${(LocalDate.now().year + 1) % 100}</b>.</p>
        <table class="kv">
          <tr><td class="k">Date of Birth</td><td>${esc(if (s.dob.isBlank()) "—" else fmtIso(s.dob))}</td></tr>
          <tr><td class="k">Student ID</td><td>${esc(s.id)}</td></tr>
          <tr><td class="k">Residence</td><td>${esc(s.address)}</td></tr>
        </table>
        <p>This certificate is issued on the request of the student's guardian${if (reason.isBlank()) "" else " for <b>" + esc(reason) + "</b>"}.
        The student receives free education and free Punjab Textbook Board books under Government of the Punjab policy; no dues are outstanding.</p>
        """ + signatures()
    )

    private fun slc(s: Student, serial: String, date: String, reason: String) = page(
        header("School Leaving Certificate", "اسکول لیونگ سرٹیفکیٹ", serial, date) +
            """
        <table class="kv">
          <tr><td class="k">Name of Student</td><td><b>${esc(s.name)}</b></td></tr>
          <tr><td class="k">Father's Name</td><td>${esc(s.fatherName)}</td></tr>
          <tr><td class="k">B-Form No. (NADRA)</td><td>${esc(s.bForm)}</td></tr>
          <tr><td class="k">Date of Birth</td><td>${esc(if (s.dob.isBlank()) "—" else fmtIso(s.dob))}</td></tr>
          <tr><td class="k">Year of Admission</td><td>${s.admissionYear}</td></tr>
          <tr><td class="k">Roll No. / Student ID</td><td>${esc(s.rollNo)} / ${esc(s.id)}</td></tr>
          <tr><td class="k">Class last attended</td><td>${esc(s.classLabel)}</td></tr>
          <tr><td class="k">Date of leaving</td><td>${esc(date)}</td></tr>
          <tr><td class="k">Reason for leaving</td><td>${esc(if (reason.isBlank()) "On parent's request" else reason)}</td></tr>
          <tr><td class="k">Conduct &amp; character</td><td>Good</td></tr>
          <tr><td class="k">Free textbooks (Punjab Textbook Board)</td><td>${if (s.textbookIssued) "Issued" else "Pending"}</td></tr>
        </table>
        <p>Certified that the above particulars are correct as per the school admission register. The student is allowed to
        take admission in another institution.</p>
        """ + signatures()
    )

    private fun markSheet(s: Student, serial: String, date: String, marks: List<SubjectMark>, term: Term, position: Int): String {
        val total = marks.sumOf { it.total }
        val got = marks.sumOf { it.obtained }
        val pct = if (total == 0) 0 else got * 100 / total
        val failed = marks.any { it.pct < 33 }
        val rows = marks.mapIndexed { i, m ->
            "<tr><td class=\"n\">${i + 1}</td><td>${esc(m.subject)}</td><td class=\"n\">${m.total}</td><td class=\"n\">${m.obtained}</td>" +
                "<td class=\"n\">${m.pct}%</td><td class=\"n\">${gradeLetter(m.pct)}</td></tr>"
        }.joinToString("")
        return page(
            header("Term Mark Sheet", "مارک شیٹ", serial, date) +
                """
            <table class="kv">
              <tr><td class="k">Student</td><td><b>${esc(s.name)}</b> (S/o ${esc(s.fatherName)})</td></tr>
              <tr><td class="k">Class / Roll No.</td><td>${esc(s.classLabel)} / ${esc(s.rollNo)} (${esc(s.id)})</td></tr>
              <tr><td class="k">Examination</td><td>${esc(term.label)}</td></tr>
            </table>
            <table>
              <tr><th class="n">#</th><th>Subject</th><th class="n">Total</th><th class="n">Obtained</th><th class="n">%</th><th class="n">Grade</th></tr>
              $rows
              <tr><th></th><th>Grand Total</th><th class="n">$total</th><th class="n">$got</th><th class="n">$pct%</th><th class="n">${gradeLetter(pct)}</th></tr>
            </table>
            <p class="note">GPA: <b>${"%.2f".format(gpaOf(pct))}</b> / 4.00 &nbsp;·&nbsp; Position in section: <b>${if (position > 0) position else "—"}</b>
            &nbsp;·&nbsp; Result: <span class="badge ${if (failed) "fail" else "pass"}">${if (failed) "NEEDS IMPROVEMENT" else "PASS"}</span></p>
            <p class="note"><b>Remarks:</b> ${esc(remarkFor(pct))}</p>
            """ + signatures("Class Teacher", "Principal")
        )
    }

    private fun admitCard(s: Student, serial: String, date: String, sheet: List<ExamSlot>): String {
        val rows = sheet.joinToString("") {
            "<tr><td>${esc(it.subject)}</td><td>${esc(fmtLongDate(it.date))}</td><td class=\"n\">${esc(it.time)}</td></tr>"
        }
        return page(
            header("Admit Card / Hall Ticket", "رول نمبر سلپ", serial, date) +
                """
            <p style="text-align:center;font:bold 14px sans-serif;margin:2px 0 10px">${esc(UPCOMING_EXAM)}</p>
            <table class="kv">
              <tr><td class="k">Candidate</td><td><b>${esc(s.name)}</b></td></tr>
              <tr><td class="k">Father's Name</td><td>${esc(s.fatherName)}</td></tr>
              <tr><td class="k">Class / Section</td><td>${esc(s.classLabel)}</td></tr>
              <tr><td class="k">Roll No.</td><td><b>${esc(s.rollNo)}</b></td></tr>
              <tr><td class="k">B-Form No.</td><td>${esc(s.bForm)}</td></tr>
            </table>
            <table>
              <tr><th>Subject</th><th>Date</th><th class="n">Time</th></tr>
              $rows
            </table>
            <ol>
              <li>Bring this hall ticket and the school ID card on every paper day.</li>
              <li>Reach the examination hall 15 minutes before the paper starts.</li>
              <li>Mobile phones and unfair means are strictly prohibited.</li>
            </ol>
            """ + signatures("Candidate's signature", "Principal")
        )
    }

    /** A general circular / notice used by the Download Center. */
    fun circular(title: String, category: String, body: String, date: String, from: String): String = page(
        header(category.ifBlank { "Circular" }, "سرکلر", "CIR", date) +
            """
        <p style="font:bold 16px sans-serif">${esc(title)}</p>
        <p>${esc(body).replace("\n", "<br/>")}</p>
        <p class="note">Issued by: ${esc(from)}</p>
        """ + signatures("Office Clerk", "Principal")
    )

    /** BISE past paper outline used when "downloading" a paper from the prep hub. */
    fun pastPaper(board: String, year: Int, grade: Int, subject: String, session: String, pages: Int): String = page(
        header("Past Paper — $subject", "گزشتہ پرچہ", "$year-$grade", year.toString()) +
            """
        <p style="text-align:center;font:bold 14px sans-serif">${esc(board)} · Class $grade · $year · ${esc(session)}</p>
        <table class="kv">
          <tr><td class="k">Time allowed</td><td>3 hours (Objective 20 min + Subjective 2 h 40 min)</td></tr>
          <tr><td class="k">Total marks</td><td>75 (Part-I MCQs: 15, Part-II: 60)</td></tr>
          <tr><td class="k">Pages</td><td>$pages</td></tr>
        </table>
        <p><b>Section A — Multiple Choice Questions.</b> Choose the correct option for each of the 15 questions.</p>
        <p><b>Section B — Short Questions.</b> Attempt any 12 of 18 short questions (2 marks each).</p>
        <p><b>Section C — Long Questions.</b> Attempt any 3 of 5 detailed questions (12 marks each).</p>
        <p class="note">Demo copy: the complete scanned paper is delivered from the school's resource server in production. This sheet shows the paper pattern for practice planning.</p>
        """ + signatures("Subject Teacher", "Controller of Examinations")
    )
}
