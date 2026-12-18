package pk.edu.ghsc.erp.util

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import pk.edu.ghsc.erp.data.ImportRow
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/** CSV / XLSX roster reader plus row validation for the Bulk Admission Import Wizard. */
object Importer {

    const val TEMPLATE_HEADER = "student_name,father_name,grade,section,b_form,parent_mobile"

    val TEMPLATE_CSV: String = TEMPLATE_HEADER + "\n" +
        "Ahmed Raza,Muhammad Aslam Raza,6,A,31202-1234567-1,03001234567\n" +
        "Hamza Tariq,Tariq Mehmood,9,B,31202-7654321-3,03111234567\n"

    /** Built-in sample so the wizard can be tried without a file (includes deliberately bad rows). */
    val SAMPLE_ROWS: List<List<String>> = listOf(
        TEMPLATE_HEADER.split(","),
        listOf("Rayyan Ahmed", "Abdul Rehman Arain", "1", "A", "31202-4455667-1", "03001230001"),
        listOf("Zain Ul Abideen", "Muhammad Siddique", "6", "C", "31202-4455668-3", "03211230002"),
        listOf("Hassan Raza", "Ghulam Mustafa Baloch", "8", "B", "31202-4455669-5", "03331230003"),
        listOf("Talha Mahmood", "Nazir Ahmad", "9", "A", "31202-4455670-7", "03451230004"),
        listOf("Saad Ullah", "Bashir Ahmad", "10", "D", "31202-4455671-9", "03011230005"),
        listOf("Umar Farooq", "Muhammad Younas", "13", "A", "31202-4455672-1", "03021230006"),
        listOf("", "Abdul Latif", "7", "B", "31202-4455673-3", "03031230007"),
        listOf("Bilal Hussain", "Khuda Bakhsh", "5", "A", "31202-445", "0300123"),
        listOf("Faizan Ali", "Muhammad Nawaz", "11", "B", "3120244556751", "923041230009")
    )

    fun parseFile(bytes: ByteArray, fileName: String): List<List<String>> {
        val isZip = bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        return if (isZip || fileName.endsWith(".xlsx", true)) parseXlsx(bytes)
        else parseCsv(String(bytes, Charsets.UTF_8))
    }

    fun parseCsv(input: String): List<List<String>> {
        val text = input.removePrefix("﻿")
        val first = text.lineSequence().firstOrNull() ?: ""
        val delim = when {
            first.count { it == ';' } > first.count { it == ',' } -> ';'
            first.contains('\t') && !first.contains(',') -> '\t'
            else -> ','
        }
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        sb.append('"'); i++
                    } else inQuotes = false
                } else sb.append(c)
            } else if (c == '"') {
                inQuotes = true
            } else if (c == delim) {
                row.add(sb.toString().trim()); sb.setLength(0)
            } else if (c == '\n') {
                row.add(sb.toString().trim()); sb.setLength(0)
                rows.add(row); row = ArrayList()
            } else if (c != '\r') {
                sb.append(c)
            }
            i++
        }
        if (sb.isNotEmpty() || row.isNotEmpty()) {
            row.add(sb.toString().trim()); rows.add(row)
        }
        return rows.filter { r -> r.any { it.isNotBlank() } }
    }

    fun parseXlsx(bytes: ByteArray): List<List<String>> {
        var shared: List<String> = emptyList()
        var sheet: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (e.name == "xl/sharedStrings.xml") shared = parseShared(zis.readBytes())
                else if (e.name == "xl/worksheets/sheet1.xml") sheet = zis.readBytes()
                e = zis.nextEntry
            }
        }
        val s = sheet ?: return emptyList()
        return parseSheet(s, shared).filter { r -> r.any { it.isNotBlank() } }
    }

    private fun parseShared(bytes: ByteArray): List<String> {
        val out = ArrayList<String>()
        val p = Xml.newPullParser()
        p.setInput(ByteArrayInputStream(bytes), "UTF-8")
        val sb = StringBuilder()
        var inSi = false
        var inT = false
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                if (p.name == "si") { inSi = true; sb.setLength(0) } else if (p.name == "t") inT = true
            } else if (ev == XmlPullParser.TEXT) {
                if (inSi && inT) sb.append(p.text)
            } else if (ev == XmlPullParser.END_TAG) {
                if (p.name == "t") inT = false
                else if (p.name == "si") { out.add(sb.toString()); inSi = false }
            }
            ev = p.next()
        }
        return out
    }

    private fun colIndex(ref: String?): Int {
        if (ref == null) return 0
        val letters = ref.takeWhile { it.isLetter() }.uppercase()
        var n = 0
        for (ch in letters) n = n * 26 + (ch - 'A' + 1)
        return (n - 1).coerceAtLeast(0)
    }

    private fun parseSheet(bytes: ByteArray, shared: List<String>): List<List<String>> {
        val rows = ArrayList<List<String>>()
        val p = Xml.newPullParser()
        p.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var cells = HashMap<Int, String>()
        var col = 0
        var type: String? = null
        val text = StringBuilder()
        var capture = false
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "row" -> cells = HashMap()
                    "c" -> {
                        col = colIndex(p.getAttributeValue(null, "r"))
                        type = p.getAttributeValue(null, "t")
                        text.setLength(0)
                    }
                    "v", "t" -> capture = true
                }
            } else if (ev == XmlPullParser.TEXT) {
                if (capture) text.append(p.text)
            } else if (ev == XmlPullParser.END_TAG) {
                when (p.name) {
                    "v", "t" -> capture = false
                    "c" -> {
                        val raw = text.toString()
                        cells[col] = if (type == "s") shared.getOrElse(raw.trim().toIntOrNull() ?: -1) { "" } else raw
                    }
                    "row" -> {
                        val max = cells.keys.maxOrNull() ?: -1
                        rows.add((0..max).map { cells[it]?.trim() ?: "" })
                    }
                }
            }
            ev = p.next()
        }
        return rows
    }

    /** Validates rows (with or without a header row) and normalises B-Form / mobile numbers. */
    fun validate(rows: List<List<String>>, existingBForms: Set<String>): List<ImportRow> {
        if (rows.isEmpty()) return emptyList()
        val header = rows[0].map { it.lowercase().trim().replace(" ", "_") }
        val hasHeader = header.any { it.contains("name") || it.contains("grade") || it.contains("class") }
        fun find(def: Int, pred: (String) -> Boolean): Int {
            val i = header.indexOfFirst(pred)
            return if (hasHeader && i >= 0) i else def
        }
        val iName = find(0) { it.contains("student") || it == "name" || it == "full_name" }
        val iFather = find(1) { it.contains("father") || it.contains("guardian") }
        val iGrade = find(2) { it.contains("grade") || it.contains("class") }
        val iSection = find(3) { it.contains("section") }
        val iBForm = find(4) { it.contains("form") || it.contains("cnic") }
        val iMobile = find(5) { it.contains("mobile") || it.contains("phone") || it.contains("whatsapp") }

        val data = if (hasHeader) rows.drop(1) else rows
        val seen = HashSet<String>()
        return data.mapIndexed { idx, r ->
            val line = idx + if (hasHeader) 2 else 1
            fun cell(i: Int) = r.getOrElse(i) { "" }.trim()
            val errors = ArrayList<String>()
            val name = cell(iName)
            val father = cell(iFather)
            val gradeRaw = cell(iGrade)
            val secRaw = cell(iSection)
            if (name.length < 3) errors.add("Student name missing")
            if (father.length < 3) errors.add("Father name missing")
            val g = Regex("\\d+").find(gradeRaw)?.value?.toIntOrNull()
            if (g == null || g !in 1..12) errors.add("Grade must be 1–12")
            val sec = secRaw.trim().uppercase().firstOrNull()
            if (sec == null || sec !in 'A'..'D') errors.add("Section must be A–D")
            val digits = cell(iBForm).filter { it.isDigit() }
            val bForm = if (digits.length == 13) digits.take(5) + "-" + digits.substring(5, 12) + "-" + digits.last() else cell(iBForm)
            if (digits.length != 13) errors.add("B-Form must be 13 digits")
            else if (bForm in existingBForms) errors.add("B-Form already registered")
            else if (!seen.add(bForm)) errors.add("Duplicate B-Form in file")
            val mobile = normalizeMobile(cell(iMobile))
            if (!validMobile(mobile)) errors.add("Invalid mobile (03XXXXXXXXX)")
            ImportRow(line, name, father, g?.toString() ?: gradeRaw, sec?.toString() ?: secRaw, bForm, mobile, errors)
        }
    }
}
