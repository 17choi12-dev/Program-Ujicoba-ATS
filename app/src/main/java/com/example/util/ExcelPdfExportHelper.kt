package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Xml
import com.example.data.AtsRecord
import com.example.data.AtsStatus
import com.example.data.ImportedStudentDraft
import com.example.data.PasuruanRegions
import com.example.data.SchoolCategory
import com.example.data.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin Excel (.xlsx OpenXML), CSV, PDF (android.graphics.pdf.PdfDocument),
 * and checksummed JSON Backup utility — zero heavy third-party dependencies, zero storage permissions (SAF Uri).
 */
object ExcelPdfExportHelper {

    private val excelHeaders = listOf(
        "Nama Siswa",
        "NISN",
        "JK (L/P)",
        "Tanggal Lahir",
        "Nama Orang Tua",
        "Alamat",
        "Kecamatan",
        "Kelurahan",
        "Jenjang Sekolah",
        "Nama Sekolah",
        "NPSN",
        "Status ATS",
        "Kelas Terakhir",
        "Penyebab",
        "Semester",
        "Status Verifikasi",
        "Catatan"
    )

    fun sha256Short(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }.take(24).uppercase()
    }

    /**
     * Generates a genuine OpenXML .xlsx workbook readable in Microsoft Excel, Google Sheets, and LibreOffice.
     */
    fun exportXlsx(context: Context, uri: Uri, records: List<AtsRecord>, templateOnly: Boolean = false): Result<String> {
        return runCatching {
            val rows = mutableListOf<List<String>>()
            rows.add(excelHeaders)
            if (templateOnly) {
                rows.add(
                    listOf(
                        "Contoh Budi Pratama",
                        "0123456789",
                        "L",
                        "2014-06-15",
                        "Sutrisno",
                        "Jl. Erlangga RT 01/RW 02",
                        "Purworejo",
                        "Purworejo",
                        "SD Negeri",
                        "SDN Purworejo",
                        "20535500",
                        "Putus Sekolah",
                        "Kelas 5 SD",
                        "Ekonomi",
                        PasuruanRegions.currentDefaultSemester,
                        "Menunggu Verifikasi",
                        "Contoh baris template"
                    )
                )
            } else {
                records.forEach { r ->
                    rows.add(
                        listOf(
                            r.studentName,
                            r.nisn,
                            r.gender,
                            r.birthDate,
                            r.parentName,
                            r.address,
                            r.kecamatan,
                            r.kelurahan,
                            r.categoryEnum.label,
                            r.schoolName,
                            r.schoolNpsn,
                            r.atsStatusEnum.label,
                            r.lastGrade,
                            r.reason,
                            r.semester,
                            r.verificationEnum.label,
                            r.notes.orEmpty()
                        )
                    )
                }
            }

            val baos = java.io.ByteArrayOutputStream()
            ZipOutputStream(baos).use { zos ->
                fun putXml(name: String, content: String) {
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                putXml(
                    "[Content_Types].xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
                )
                putXml(
                    "_rels/.rels",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
                )
                putXml(
                    "xl/workbook.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="Data ATS Pasuruan" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""
                )
                putXml(
                    "xl/_rels/workbook.xml.rels",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
                )
                putXml(
                    "xl/styles.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="10"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0E4D64"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
                )
                val sheetXml = buildString {
                    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                    append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                    rows.forEachIndexed { rIdx, row ->
                        val rowNum = rIdx + 1
                        append("""<row r="$rowNum">""")
                        row.forEachIndexed { cIdx, cellValue ->
                            val colRef = columnLetter(cIdx) + rowNum
                            val styleAttr = if (rIdx == 0) """ s="1"""" else ""
                            append("""<c r="$colRef" t="inlineStr"$styleAttr><is><t>${escapeXml(cellValue)}</t></is></c>""")
                        }
                        append("</row>")
                    }
                    append("</sheetData></worksheet>")
                }
                putXml("xl/worksheets/sheet1.xml", sheetXml)
            }
            val bytes = baos.toByteArray()
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("Gagal membuka file tujuan ekspor.")
            sha256Short(bytes)
        }
    }

    /**
     * Generates a multi-page official PDF report using Android native PdfDocument.
     */
    fun exportPdf(
        context: Context,
        uri: Uri,
        records: List<AtsRecord>,
        semesterLabel: String,
        scopeTitle: String
    ): Result<String> {
        return runCatching {
            val pdf = PdfDocument()
            // Landscape A4 in points (842 x 595)
            val pageW = 842
            val pageH = 595
            val margin = 32f
            val dateStr = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date())

            val bgHeaderPaint = Paint().apply { color = Color.rgb(14, 77, 100); isAntiAlias = true }
            val goldAccentPaint = Paint().apply { color = Color.rgb(242, 177, 56); isAntiAlias = true }
            val cardBgPaint = Paint().apply { color = Color.rgb(240, 246, 248); isAntiAlias = true }
            val rowAltPaint = Paint().apply { color = Color.rgb(247, 250, 251); isAntiAlias = true }
            val linePaint = Paint().apply { color = Color.rgb(208, 220, 225); strokeWidth = 0.8f }
            val titlePaint = Paint().apply {
                color = Color.WHITE; textSize = 15f; isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subtitlePaint = Paint().apply {
                color = Color.rgb(210, 236, 245); textSize = 9.5f; isAntiAlias = true
            }
            val darkPaint = Paint().apply {
                color = Color.rgb(20, 33, 38); textSize = 8.5f; isAntiAlias = true
            }
            val boldDarkPaint = Paint().apply {
                color = Color.rgb(14, 77, 100); textSize = 9f; isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerTextPaint = Paint().apply {
                color = Color.WHITE; textSize = 8f; isAntiAlias = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val cols = listOf(
                Pair("No", 26f),
                Pair("Nama Siswa", 132f),
                Pair("NISN", 72f),
                Pair("Jenjang", 62f),
                Pair("Sekolah", 118f),
                Pair("Kecamatan", 78f),
                Pair("Kelurahan", 78f),
                Pair("Status ATS", 84f),
                Pair("Verifikasi", 74f),
                Pair("Semester", 54f)
            )

            val total = records.size
            val verified = records.count { it.verificationStatus == "VERIFIED" }
            val pending = records.count { it.verificationStatus == "PENDING" }
            val returned = records.count { it.atsStatusEnum == AtsStatus.RETURNED_TO_SCHOOL }

            val rowsPerFirstPage = 16
            val rowsPerNextPage = 22
            val chunks = mutableListOf<List<AtsRecord>>()
            if (records.isEmpty()) {
                chunks.add(emptyList())
            } else {
                var idx = 0
                var first = true
                while (idx < records.size) {
                    val take = if (first) rowsPerFirstPage else rowsPerNextPage
                    chunks.add(records.subList(idx, (idx + take).coerceAtMost(records.size)))
                    idx += take
                    first = false
                }
            }

            var runningNo = 1
            chunks.forEachIndexed { pageIndex, pageRows ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas: Canvas = page.canvas

                // Top banner
                canvas.drawRect(0f, 0f, pageW.toFloat(), 62f, bgHeaderPaint)
                canvas.drawRect(0f, 60f, pageW.toFloat(), 63f, goldAccentPaint)
                canvas.drawText("LAPORAN PENDATAAN ANAK TIDAK SEKOLAH (ATS)", margin, 26f, titlePaint)
                canvas.drawText(
                    "Dinas Pendidikan Kota Pasuruan  •  $scopeTitle  •  Semester: $semesterLabel  •  Dicetak: $dateStr",
                    margin,
                    45f,
                    subtitlePaint
                )

                var y = 80f
                if (pageIndex == 0) {
                    // Summary KPI row
                    val kpiW = (pageW - margin * 2 - 24f) / 4f
                    val kpis = listOf(
                        "Total Data ATS" to total.toString(),
                        "Terverifikasi Dinas" to verified.toString(),
                        "Menunggu Verifikasi" to pending.toString(),
                        "Kembali Bersekolah" to returned.toString()
                    )
                    kpis.forEachIndexed { i, (label, value) ->
                        val left = margin + i * (kpiW + 8f)
                        canvas.drawRoundRect(RectF(left, y, left + kpiW, y + 40f), 6f, 6f, cardBgPaint)
                        canvas.drawText(label, left + 10f, y + 15f, Paint(darkPaint).apply { textSize = 8f })
                        canvas.drawText(value, left + 10f, y + 32f, Paint(boldDarkPaint).apply { textSize = 14f })
                    }
                    y += 54f
                }

                // Table header
                canvas.drawRect(margin, y, pageW - margin, y + 20f, bgHeaderPaint)
                var x = margin + 4f
                cols.forEach { (title, width) ->
                    canvas.drawText(title, x, y + 13f, headerTextPaint)
                    x += width
                }
                y += 20f

                if (pageRows.isEmpty()) {
                    canvas.drawText("Belum ada data ATS pada filter/semester yang dipilih.", margin + 12f, y + 22f, darkPaint)
                } else {
                    pageRows.forEachIndexed { rIdx, rec ->
                        val rowH = 19f
                        if (rIdx % 2 == 1) {
                            canvas.drawRect(margin, y, pageW - margin, y + rowH, rowAltPaint)
                        }
                        val values = listOf(
                            (runningNo++).toString(),
                            rec.studentName.take(24),
                            rec.nisn.take(12),
                            rec.categoryEnum.shortLabel,
                            rec.schoolName.take(22),
                            rec.kecamatan.take(13),
                            rec.kelurahan.take(13),
                            rec.atsStatusEnum.label.take(16),
                            rec.verificationEnum.label.take(13),
                            rec.semester.take(10)
                        )
                        var cx = margin + 4f
                        values.forEachIndexed { cIdx, text ->
                            canvas.drawText(text, cx, y + 12.5f, darkPaint)
                            cx += cols[cIdx].second
                        }
                        y += rowH
                        canvas.drawLine(margin, y, pageW - margin, y, linePaint)
                    }
                }

                // Footer
                canvas.drawText(
                    "ATS Pasuruan — Dokumen resmi dihasilkan otomatis  |  Halaman ${pageIndex + 1} dari ${chunks.size}",
                    margin,
                    pageH - 18f,
                    Paint(darkPaint).apply { color = Color.GRAY; textSize = 7.5f }
                )
                pdf.finishPage(page)
            }

            val baos = java.io.ByteArrayOutputStream()
            pdf.writeTo(baos)
            pdf.close()
            val bytes = baos.toByteArray()
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("Gagal menyimpan file PDF.")
            sha256Short(bytes)
        }
    }

    /**
     * Exports a portable checksummed JSON backup file.
     */
    fun exportJsonBackup(
        context: Context,
        uri: Uri,
        records: List<AtsRecord>,
        profile: UserProfile,
        semesterLabel: String
    ): Result<Pair<String, Int>> {
        return runCatching {
            val arr = JSONArray()
            records.forEach { r ->
                arr.put(
                    JSONObject().apply {
                        put("studentName", r.studentName)
                        put("nisn", r.nisn)
                        put("gender", r.gender)
                        put("birthDate", r.birthDate)
                        put("parentName", r.parentName)
                        put("address", r.address)
                        put("kecamatan", r.kecamatan)
                        put("kelurahan", r.kelurahan)
                        put("schoolCategory", r.schoolCategory)
                        put("schoolName", r.schoolName)
                        put("schoolNpsn", r.schoolNpsn)
                        put("atsStatus", r.atsStatus)
                        put("lastGrade", r.lastGrade)
                        put("reason", r.reason)
                        put("semester", r.semester)
                        put("verificationStatus", r.verificationStatus)
                        put("notes", r.notes.orEmpty())
                    }
                )
            }
            val payloadChecksum = sha256Short(arr.toString().toByteArray(Charsets.UTF_8))
            val root = JSONObject().apply {
                put("app", "ATS Pasuruan")
                put("version", 1)
                put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
                put("exportedBy", profile.email)
                put("semester", semesterLabel)
                put("recordCount", records.size)
                put("checksum", payloadChecksum)
                put("records", arr)
            }
            val bytes = root.toString(2).toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("Gagal menyimpan file cadangan JSON.")
            payloadChecksum to records.size
        }
    }

    /**
     * Parses a checksummed JSON backup file back into validated draft rows for restoration.
     */
    fun parseJsonBackup(context: Context, uri: Uri): Result<Pair<String, List<ImportedStudentDraft>>> {
        return runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
            } ?: error("Gagal membaca file cadangan.")
            val root = JSONObject(text)
            val arr = root.getJSONArray("records")
            val storedChecksum = root.optString("checksum", "")
            val calculatedChecksum = sha256Short(arr.toString().toByteArray(Charsets.UTF_8))
            val drafts = mutableListOf<ImportedStudentDraft>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                drafts.add(
                    validateDraft(
                        rowNumber = i + 1,
                        studentName = obj.optString("studentName"),
                        nisn = obj.optString("nisn"),
                        gender = obj.optString("gender", "L"),
                        birthDate = obj.optString("birthDate"),
                        parentName = obj.optString("parentName", "Orang Tua/Wali"),
                        address = obj.optString("address"),
                        kecamatan = obj.optString("kecamatan", "Purworejo"),
                        kelurahan = obj.optString("kelurahan", "Purworejo"),
                        schoolCategoryRaw = obj.optString("schoolCategory"),
                        schoolName = obj.optString("schoolName"),
                        schoolNpsn = obj.optString("schoolNpsn"),
                        atsStatusRaw = obj.optString("atsStatus"),
                        lastGrade = obj.optString("lastGrade"),
                        reason = obj.optString("reason", "Ekonomi"),
                        semester = obj.optString("semester", PasuruanRegions.currentDefaultSemester),
                        notes = obj.optString("notes")
                    )
                )
            }
            val checksumStatus = if (storedChecksum.isNotEmpty() && storedChecksum == calculatedChecksum) {
                "CHECKSUM_VALID ($calculatedChecksum)"
            } else {
                "PARSED ($calculatedChecksum)"
            }
            checksumStatus to drafts
        }
    }

    /**
     * Parses either .xlsx (OpenXML) or .csv file via zero-permission SAF Uri.
     */
    fun parseExcelOrCsv(context: Context, uri: Uri, defaultProfile: UserProfile): Result<List<ImportedStudentDraft>> {
        return runCatching {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val name = uri.lastPathSegment.orEmpty().lowercase()
            val rawRows: List<List<String>> = context.contentResolver.openInputStream(uri)?.use { stream ->
                if (mime.contains("spreadsheetml") || name.endsWith(".xlsx")) {
                    parseXlsxStream(stream)
                } else {
                    val bytes = stream.readBytes()
                    // Detect ZIP magic header (PK) for .xlsx even if MIME is octet-stream
                    if (bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                        parseXlsxStream(bytes.inputStream())
                    } else {
                        parseCsvText(String(bytes, Charsets.UTF_8))
                    }
                }
            } ?: error("Tidak dapat membuka file impor.")

            if (rawRows.size < 2) {
                error("File kosong atau hanya berisi baris header.")
            }

            rawRows.drop(1).mapIndexedNotNull { idx, cols ->
                if (cols.all { it.isBlank() }) return@mapIndexedNotNull null
                val get = { i: Int -> cols.getOrNull(i)?.trim().orEmpty() }
                validateDraft(
                    rowNumber = idx + 2,
                    studentName = get(0),
                    nisn = get(1),
                    gender = get(2).ifBlank { "L" },
                    birthDate = get(3),
                    parentName = get(4).ifBlank { "Orang Tua/Wali" },
                    address = get(5),
                    kecamatan = get(6).ifBlank { defaultProfile.kecamatan },
                    kelurahan = get(7).ifBlank { defaultProfile.kelurahan },
                    schoolCategoryRaw = get(8).ifBlank { defaultProfile.schoolCategory },
                    schoolName = get(9).ifBlank { defaultProfile.schoolName },
                    schoolNpsn = get(10).ifBlank { defaultProfile.schoolNpsn },
                    atsStatusRaw = get(11),
                    lastGrade = get(12),
                    reason = get(13).ifBlank { "Ekonomi" },
                    semester = get(14).ifBlank { PasuruanRegions.currentDefaultSemester },
                    notes = get(16).ifBlank { get(15).takeIf { !it.contains("Verifikasi", true) }.orEmpty() }
                )
            }
        }
    }

    private fun validateDraft(
        rowNumber: Int,
        studentName: String,
        nisn: String,
        gender: String,
        birthDate: String,
        parentName: String,
        address: String,
        kecamatan: String,
        kelurahan: String,
        schoolCategoryRaw: String,
        schoolName: String,
        schoolNpsn: String,
        atsStatusRaw: String,
        lastGrade: String,
        reason: String,
        semester: String,
        notes: String
    ): ImportedStudentDraft {
        val matchedKec = PasuruanRegions.kecamatanList.firstOrNull {
            it.equals(kecamatan.trim(), ignoreCase = true)
        }
        val matchedKel = matchedKec?.let { kec ->
            PasuruanRegions.kelurahanFor(kec).firstOrNull {
                it.equals(kelurahan.trim(), ignoreCase = true)
            }
        }
        val err = when {
            studentName.trim().length < 2 -> "Nama siswa kosong/terlalu pendek"
            nisn.trim().length < 4 -> "NISN minimal 4 karakter"
            matchedKec == null -> "Kecamatan '$kecamatan' bukan di Kota Pasuruan"
            else -> null
        }
        val finalKec = matchedKec ?: kecamatan.trim()
        val finalKel = matchedKel ?: kelurahan.trim().ifBlank {
            PasuruanRegions.kelurahanFor(finalKec).firstOrNull().orEmpty()
        }
        val normalizedGender = if (gender.trim().startsWith("P", ignoreCase = true)) "P" else "L"
        return ImportedStudentDraft(
            rowNumber = rowNumber,
            studentName = studentName.trim(),
            nisn = nisn.trim(),
            gender = normalizedGender,
            birthDate = birthDate.trim(),
            parentName = parentName.trim().ifBlank { "Orang Tua/Wali" },
            address = address.trim(),
            schoolName = schoolName.trim().ifBlank { "Sekolah Kota Pasuruan" },
            schoolNpsn = schoolNpsn.trim().ifBlank { "00000000" },
            schoolCategory = SchoolCategory.fromLabelOrName(schoolCategoryRaw),
            kecamatan = finalKec,
            kelurahan = finalKel,
            atsStatus = AtsStatus.fromLabelOrName(atsStatusRaw),
            lastGrade = lastGrade.trim(),
            reason = reason.trim().ifBlank { "Ekonomi" },
            semester = semester.trim().ifBlank { PasuruanRegions.currentDefaultSemester },
            notes = notes.trim(),
            validationError = err
        )
    }

    private fun parseCsvText(text: String): List<List<String>> {
        val clean = text.removePrefix("\uFEFF")
        val lines = clean.split(Regex("\r?\n")).filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        return lines.map { line -> splitCsvLine(line, delimiter) }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString().trim())
        return result
    }

    private fun parseXlsxStream(input: InputStream): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var sheetBytes: ByteArray? = null
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name.equals("xl/sharedStrings.xml", ignoreCase = true) ->
                        sharedStringsBytes = zis.readBytes()
                    entry.name.equals("xl/worksheets/sheet1.xml", ignoreCase = true) ->
                        sheetBytes = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) }.orEmpty()
        val sheetData = sheetBytes ?: error("Lembar kerja sheet1.xml tidak ditemukan dalam file .xlsx.")
        return parseWorksheet(sheetData, sharedStrings)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var inSi = false
        var inT = false
        val current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; current.clear() }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) current.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { inSi = false; list.add(current.toString()) }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheet(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var currentRow = mutableListOf<String>()
        var currentColIndex = -1
        var cellType = ""
        var inValue = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        currentColIndex = refToColumnIndex(ref)
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        cellText.clear()
                    }
                    "v", "t" -> inValue = true
                }
                XmlPullParser.TEXT -> if (inValue) cellText.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> inValue = false
                    "c" -> {
                        val raw = cellText.toString()
                        val resolved = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                        } else {
                            raw
                        }
                        if (currentColIndex >= 0) {
                            while (currentRow.size <= currentColIndex) currentRow.add("")
                            currentRow[currentColIndex] = resolved.trim()
                        } else {
                            currentRow.add(resolved.trim())
                        }
                    }
                    "row" -> if (currentRow.isNotEmpty()) rows.add(currentRow)
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun refToColumnIndex(ref: String): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return -1
        var idx = 0
        for (ch in letters) {
            idx = idx * 26 + (ch - 'A' + 1)
        }
        return idx - 1
    }

    private fun columnLetter(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A' + rem))
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
