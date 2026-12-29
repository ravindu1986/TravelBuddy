package com.example.util

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object OfficeDocBuilder {

    fun fmtMoney(symbol: String, value: Double): String {
        val prefix = if (symbol.length > 1) "$symbol " else symbol
        return "$prefix${String.format(Locale.US, "%,.2f", value)}"
    }

    fun sanitizeFileName(name: String, fallback: String = "travel_buddy_export"): String {
        return name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { fallback }
    }

    fun escapeXml(text: String): String {
        val cleaned = buildString(text.length) {
            for (ch in text) {
                if (ch == '\t' || ch == '\n' || ch == '\r' || ch.code >= 0x20) {
                    append(ch)
                }
            }
        }
        return cleaned
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    fun getShareUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun buildShareIntent(
        context: Context,
        files: List<File>,
        mimeType: String,
        subject: String
    ): Intent {
        val safeFiles = files.filter { it.exists() }
        if (safeFiles.size <= 1) {
            val singleFile = safeFiles.firstOrNull() ?: files.first()
            val uri = getShareUri(context, singleFile)
            return Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                clipData = ClipData.newUri(context.contentResolver, subject, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val uris = ArrayList<Uri>(safeFiles.size)
        var clip: ClipData? = null
        safeFiles.forEach { file ->
            val uri = getShareUri(context, file)
            uris.add(uri)
            if (clip == null) {
                clip = ClipData.newUri(context.contentResolver, subject, uri)
            } else {
                clip!!.addItem(ClipData.Item(uri))
            }
        }
        return Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Saves one or more files into Downloads/TravelBuddy on Android 10+ (API 29+)
     * with zero storage permissions required. Returns number of files saved.
     */
    fun saveFilesToDownloads(
        context: Context,
        files: List<File>,
        mimeType: String
    ): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0
        val resolver = context.contentResolver
        var saved = 0
        files.forEach { file ->
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/TravelBuddy"
                )
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@forEach
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                saved++
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
            }
        }
        return saved
    }

    // =========================================================================
    // REAL OOXML EXCEL (.xlsx) MULTI-SHEET BUILDER
    // =========================================================================
    sealed interface XlsCell {
        data class Text(val value: String, val bold: Boolean = false) : XlsCell
        data class Num(val value: Double, val bold: Boolean = false) : XlsCell
    }

    data class XlsSheet(
        val name: String,
        val rows: List<List<XlsCell>>
    )

    private fun sanitizeSheetName(name: String, fallback: String): String {
        return name
            .replace(Regex("[\\\\/?*\\[\\]:]"), " ")
            .trim()
            .take(31)
            .ifBlank { fallback }
    }

    private fun colLetter(colIdx: Int): String {
        var idx = colIdx
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    fun writeXlsxWorkbook(file: File, sheets: List<XlsSheet>) {
        val safeSheets = sheets.ifEmpty { listOf(XlsSheet("Sheet1", emptyList())) }
        ZipOutputStream(FileOutputStream(file)).use { zip ->
            val overrides = safeSheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$overrides
</Types>"""
            val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            val sheetEntries = safeSheets.mapIndexed { i, s ->
                val name = escapeXml(sanitizeSheetName(s.name, "Sheet${i + 1}"))
                """    <sheet name="$name" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetEntries
  </sheets>
</workbook>"""
            val relEntries = safeSheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            val stylesRelId = safeSheets.size + 1
            val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$relEntries
  <Relationship Id="rId$stylesRelId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            val styles = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0"/>
  </cellXfs>
</styleSheet>"""

            writeZipEntry(zip, "[Content_Types].xml", contentTypes)
            writeZipEntry(zip, "_rels/.rels", rootRels)
            writeZipEntry(zip, "xl/workbook.xml", workbook)
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRels)
            writeZipEntry(zip, "xl/styles.xml", styles)
            safeSheets.forEachIndexed { i, sheet ->
                writeZipEntry(zip, "xl/worksheets/sheet${i + 1}.xml", buildWorksheetXml(sheet.rows))
            }
        }
    }

    private fun buildWorksheetXml(rows: List<List<XlsCell>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colLetter(cIdx)}$rNum"
                when (cell) {
                    is XlsCell.Text -> {
                        val style = if (cell.bold) """ s="1"""" else ""
                        sb.append("""<c r="$ref" t="inlineStr"$style><is><t xml:space="preserve">${escapeXml(cell.value)}</t></is></c>""")
                    }
                    is XlsCell.Num -> {
                        val style = if (cell.bold) """ s="1"""" else ""
                        val numText = if (cell.value.isFinite()) cell.value.toString() else "0"
                        sb.append("""<c r="$ref" t="n"$style><v>$numText</v></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    // =========================================================================
    // REAL OOXML WORD (.docx) DOCUMENT BUILDER
    // =========================================================================
    sealed interface DocBlock {
        data class Title(val text: String) : DocBlock
        data class Subtitle(val text: String) : DocBlock
        data class Heading(val text: String) : DocBlock
        data class Paragraph(val text: String, val bold: Boolean = false, val colorHex: String = "1E293B") : DocBlock
        data class Bullet(val label: String, val detail: String = "") : DocBlock
        data class Table(val headers: List<String>, val rows: List<List<String>>) : DocBlock
        data object Spacer : DocBlock
    }

    fun writeDocxDocument(file: File, blocks: List<DocBlock>) {
        val bodyXml = StringBuilder()
        blocks.forEach { block ->
            when (block) {
                is DocBlock.Title -> {
                    bodyXml.append(
                        docxParagraphXml(
                            text = block.text,
                            bold = true,
                            sizeHalfPts = 40,
                            colorHex = "0B2A4A",
                            spaceBefore = 0,
                            spaceAfter = 60
                        )
                    )
                }
                is DocBlock.Subtitle -> {
                    bodyXml.append(
                        docxParagraphXml(
                            text = block.text,
                            bold = false,
                            sizeHalfPts = 22,
                            colorHex = "0E7490",
                            spaceBefore = 0,
                            spaceAfter = 180
                        )
                    )
                }
                is DocBlock.Heading -> {
                    bodyXml.append(
                        """<w:p><w:pPr><w:spacing w:before="220" w:after="90"/><w:pBdr><w:bottom w:val="single" w:sz="8" w:space="4" w:color="0EA5E9"/></w:pBdr></w:pPr>""" +
                            """<w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:b/><w:color w:val="0B2A4A"/><w:sz w:val="26"/><w:szCs w:val="26"/></w:rPr>""" +
                            """<w:t xml:space="preserve">${escapeXml(block.text)}</w:t></w:r></w:p>"""
                    )
                }
                is DocBlock.Paragraph -> {
                    block.text.split("\n").forEach { line ->
                        bodyXml.append(
                            docxParagraphXml(
                                text = line,
                                bold = block.bold,
                                sizeHalfPts = 21,
                                colorHex = block.colorHex,
                                spaceBefore = 0,
                                spaceAfter = 60
                            )
                        )
                    }
                }
                is DocBlock.Bullet -> {
                    bodyXml.append("""<w:p><w:pPr><w:ind w:left="360" w:hanging="180"/><w:spacing w:before="0" w:after="60"/></w:pPr>""")
                    bodyXml.append(
                        """<w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:b/><w:color w:val="0EA5E9"/><w:sz w:val="21"/></w:rPr><w:t xml:space="preserve">• </w:t></w:r>"""
                    )
                    bodyXml.append(
                        """<w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:b/><w:color w:val="0F172A"/><w:sz w:val="21"/></w:rPr><w:t xml:space="preserve">${escapeXml(block.label)}</w:t></w:r>"""
                    )
                    if (block.detail.isNotBlank()) {
                        bodyXml.append(
                            """<w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:color w:val="475569"/><w:sz w:val="20"/></w:rPr><w:t xml:space="preserve"> — ${escapeXml(block.detail)}</w:t></w:r>"""
                        )
                    }
                    bodyXml.append("</w:p>")
                }
                is DocBlock.Table -> {
                    bodyXml.append(docxTableXml(block.headers, block.rows))
                    bodyXml.append(docxParagraphXml("", bold = false, sizeHalfPts = 12, colorHex = "64748B", spaceBefore = 0, spaceAfter = 80))
                }
                DocBlock.Spacer -> {
                    bodyXml.append(docxParagraphXml("", bold = false, sizeHalfPts = 12, colorHex = "64748B", spaceBefore = 0, spaceAfter = 100))
                }
            }
        }
        bodyXml.append(
            docxParagraphXml(
                text = "Generated by Travel Buddy",
                bold = false,
                sizeHalfPts = 18,
                colorHex = "64748B",
                spaceBefore = 240,
                spaceAfter = 0
            )
        )

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
$bodyXml
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="864" w:right="864" w:bottom="864" w:left="864" w:header="432" w:footer="432" w:gutter="0"/>
    </w:sectPr>
  </w:body>
</w:document>"""

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/>
        <w:sz w:val="21"/>
        <w:szCs w:val="21"/>
      </w:rPr>
    </w:rPrDefault>
  </w:docDefaults>
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
  </w:style>
</w:styles>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypes)
            writeZipEntry(zip, "_rels/.rels", rootRels)
            writeZipEntry(zip, "word/_rels/document.xml.rels", docRels)
            writeZipEntry(zip, "word/styles.xml", stylesXml)
            writeZipEntry(zip, "word/document.xml", documentXml)
        }
    }

    private fun docxParagraphXml(
        text: String,
        bold: Boolean,
        sizeHalfPts: Int,
        colorHex: String,
        spaceBefore: Int,
        spaceAfter: Int
    ): String {
        val boldTag = if (bold) "<w:b/>" else ""
        return """<w:p><w:pPr><w:spacing w:before="$spaceBefore" w:after="$spaceAfter"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/>$boldTag<w:color w:val="$colorHex"/>""" +
            """<w:sz w:val="$sizeHalfPts"/><w:szCs w:val="$sizeHalfPts"/></w:rPr>""" +
            """<w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""
    }

    private fun docxTableXml(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append(
            """<w:tbl><w:tblPr><w:tblW w:w="10178" w:type="dxa"/>""" +
                """<w:tblBorders>""" +
                """<w:top w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>""" +
                """<w:left w:val="none"/>""" +
                """<w:bottom w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>""" +
                """<w:right w:val="none"/>""" +
                """<w:insideH w:val="single" w:sz="4" w:space="0" w:color="E2E8F0"/>""" +
                """<w:insideV w:val="none"/>""" +
                """</w:tblBorders>""" +
                """<w:tblCellMar><w:top w:w="80" w:type="dxa"/><w:left w:w="100" w:type="dxa"/><w:bottom w:w="80" w:type="dxa"/><w:right w:w="100" w:type="dxa"/></w:tblCellMar>""" +
                """</w:tblPr>"""
        )
        // Header row
        sb.append("<w:tr>")
        headers.forEach { h ->
            sb.append(
                """<w:tc><w:tcPr><w:shd w:val="clear" w:color="auto" w:fill="0B2A4A"/></w:tcPr>""" +
                    """<w:p><w:pPr><w:spacing w:before="20" w:after="20"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:b/><w:color w:val="FFFFFF"/><w:sz w:val="19"/></w:rPr>""" +
                    """<w:t xml:space="preserve">${escapeXml(h)}</w:t></w:r></w:p></w:tc>"""
            )
        }
        sb.append("</w:tr>")
        // Data rows
        rows.forEachIndexed { rIdx, row ->
            val bg = if (rIdx % 2 == 1) "F8FAFC" else "FFFFFF"
            sb.append("<w:tr>")
            for (cIdx in headers.indices) {
                val cellText = row.getOrElse(cIdx) { "" }
                sb.append(
                    """<w:tc><w:tcPr><w:shd w:val="clear" w:color="auto" w:fill="$bg"/></w:tcPr>""" +
                        """<w:p><w:pPr><w:spacing w:before="20" w:after="20"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:color w:val="1E293B"/><w:sz w:val="19"/></w:rPr>""" +
                        """<w:t xml:space="preserve">${escapeXml(cellText)}</w:t></w:r></w:p></w:tc>"""
                )
            }
            sb.append("</w:tr>")
        }
        sb.append("</w:tbl>")
        return sb.toString()
    }

    // =========================================================================
    // MULTI-PAGE VISUAL CARD (.png) CANVAS (1080 × 1520 Twilight Glass Theme)
    // =========================================================================
    class PagedCardCanvas(
        private val dir: File,
        private val baseName: String,
        private val eyebrow: String,
        private val title: String,
        private val subtitle: String,
        private val footerLabel: String = "Travel Buddy"
    ) {
        private val width = 1080
        private val height = 1520
        private val pad = 52f
        private val contentWidth = width - pad * 2f
        private val footerReserve = 86f
        private val bottomLimit = height - footerReserve

        private val pages = mutableListOf<Bitmap>()
        private lateinit var currentBitmap: Bitmap
        private lateinit var canvas: Canvas
        private var y = 0f

        private val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 255, 255, 255)
        }
        private val glassStrongFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 255, 255)
        }
        private val glassBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(74, 255, 255, 255)
        }
        private val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val compactTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 23f
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
        }
        private val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 20f
        }
        private val kpiValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 20f
        }
        private val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(44, 255, 255, 255)
        }

        init {
            startNewPage(isFirst = true)
        }

        private fun startNewPage(isFirst: Boolean) {
            currentBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            pages.add(currentBitmap)
            canvas = Canvas(currentBitmap)

            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(
                        Color.parseColor("#081526"),
                        Color.parseColor("#0F2744"),
                        Color.parseColor("#113A58")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Aurora orbs
            val orb1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(44, 56, 189, 248) }
            canvas.drawCircle(width * 0.88f, 150f, 230f, orb1)
            val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(34, 52, 211, 153) }
            canvas.drawCircle(110f, height * 0.72f, 260f, orb2)

            if (isFirst) {
                y = 66f
                canvas.drawText(eyebrow.uppercase(Locale.US), pad, y, eyebrowPaint)
                y += 50f
                val titleLines = wrapText(title, titlePaint, contentWidth).take(2)
                titleLines.forEach { line ->
                    canvas.drawText(line, pad, y, titlePaint)
                    y += 50f
                }
                val subLines = wrapText(subtitle, subPaint, contentWidth).take(2)
                subLines.forEach { line ->
                    canvas.drawText(line, pad, y, subPaint)
                    y += 30f
                }
                y += 18f
            } else {
                y = 58f
                canvas.drawText(eyebrow.uppercase(Locale.US), pad, y, eyebrowPaint)
                y += 36f
                canvas.drawText(ellipsize(title, compactTitlePaint, contentWidth), pad, y, compactTitlePaint)
                y += 18f
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(60, 255, 255, 255)
                    strokeWidth = 2f
                }
                canvas.drawLine(pad, y, width - pad, y, divPaint)
                y += 28f
            }
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > bottomLimit && y > 180f) {
                startNewPage(isFirst = false)
            }
        }

        fun drawSpacer(px: Float = 18f) {
            y += px
        }

        fun drawKpiGrid(items: List<Triple<String, String, String?>>, columns: Int = 2) {
            if (items.isEmpty()) return
            val gap = 18f
            val cardW = (contentWidth - gap * (columns - 1)) / columns
            val cardH = 138f
            items.chunked(columns).forEach { row ->
                ensureSpace(cardH + 16f)
                row.forEachIndexed { idx, (label, value, sub) ->
                    val left = pad + idx * (cardW + gap)
                    val rect = RectF(left, y, left + cardW, y + cardH)
                    canvas.drawRoundRect(rect, 24f, 24f, glassStrongFill)
                    canvas.drawRoundRect(rect, 24f, 24f, glassBorder)
                    canvas.drawText(ellipsize(label.uppercase(Locale.US), kpiLabelPaint, cardW - 44f), left + 22f, y + 40f, kpiLabelPaint)
                    canvas.drawText(ellipsize(value, kpiValPaint, cardW - 44f), left + 22f, y + 86f, kpiValPaint)
                    if (!sub.isNullOrBlank()) {
                        canvas.drawText(ellipsize(sub, mutedPaint, cardW - 44f), left + 22f, y + 118f, mutedPaint)
                    }
                }
                y += cardH + 16f
            }
            y += 8f
        }

        fun drawSectionTitle(sectionTitle: String) {
            ensureSpace(120f)
            canvas.drawText(sectionTitle.uppercase(Locale.US), pad + 4f, y + 26f, sectionPaint)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 56, 189, 248)
                strokeWidth = 2f
            }
            canvas.drawLine(pad, y + 38f, width - pad, y + 38f, linePaint)
            y += 54f
        }

        fun drawProgressRow(
            label: String,
            rightLabel: String,
            percentage: Float,
            barColorHex: String
        ) {
            val rowH = 74f
            ensureSpace(rowH + 10f)
            val rect = RectF(pad, y, width - pad, y + rowH)
            canvas.drawRoundRect(rect, 18f, 18f, glassFill)
            canvas.drawRoundRect(rect, 18f, 18f, glassBorder)

            val rw = bodyBoldPaint.measureText(rightLabel)
            val maxLabelW = (contentWidth - 52f - rw - 16f).coerceAtLeast(160f)
            canvas.drawText(ellipsize(label, bodyPaint, maxLabelW), pad + 24f, y + 34f, bodyPaint)
            canvas.drawText(rightLabel, width - pad - 24f - rw, y + 34f, bodyBoldPaint)

            val barRect = RectF(pad + 24f, y + 48f, width - pad - 24f, y + 60f)
            canvas.drawRoundRect(barRect, 6f, 6f, barBgPaint)
            val fillW = (barRect.width() * percentage.coerceIn(0f, 1f)).coerceAtLeast(if (percentage > 0f) 10f else 0f)
            if (fillW > 0f) {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(barColorHex) }
                canvas.drawRoundRect(
                    RectF(barRect.left, barRect.top, barRect.left + fillW, barRect.bottom),
                    6f, 6f, fillPaint
                )
            }
            y += rowH + 10f
        }

        fun drawDetailRow(
            titleText: String,
            subText: String? = null,
            rightText: String? = null,
            rightColor: Int = Color.WHITE,
            accentHex: String? = null
        ) {
            val rightPaint = if (!rightText.isNullOrBlank()) {
                Paint(bodyBoldPaint).apply { color = rightColor }
            } else null
            val rightW = rightPaint?.measureText(rightText) ?: 0f
            val leftInset = if (accentHex != null) 38f else 24f
            val availW = (contentWidth - leftInset - 24f - if (rightW > 0f) rightW + 20f else 0f).coerceAtLeast(220f)
            val titleLines = wrapText(titleText, bodyBoldPaint, availW).take(2)
            val subLines = if (!subText.isNullOrBlank()) wrapText(subText, mutedPaint, contentWidth - leftInset - 24f).take(3) else emptyList()
            val rowH = 22f + titleLines.size * 28f + subLines.size * 25f + 16f

            ensureSpace(rowH + 10f)
            val rect = RectF(pad, y, width - pad, y + rowH)
            canvas.drawRoundRect(rect, 18f, 18f, glassFill)
            canvas.drawRoundRect(rect, 18f, 18f, glassBorder)

            if (accentHex != null) {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(accentHex) }
                canvas.drawRoundRect(RectF(pad + 14f, y + 18f, pad + 22f, y + rowH - 18f), 4f, 4f, dotPaint)
            }

            var ty = y + 36f
            titleLines.forEach { line ->
                canvas.drawText(line, pad + leftInset, ty, bodyBoldPaint)
                ty += 28f
            }
            if (rightPaint != null && !rightText.isNullOrBlank()) {
                canvas.drawText(rightText, width - pad - 24f - rightW, y + 36f, rightPaint)
            }
            subLines.forEach { line ->
                canvas.drawText(line, pad + leftInset, ty, mutedPaint)
                ty += 25f
            }
            y += rowH + 10f
        }

        fun drawCheckboxRow(
            checked: Boolean,
            titleText: String,
            metaText: String? = null
        ) {
            val leftInset = 72f
            val availW = contentWidth - leftInset - 24f
            val titleLines = wrapText(titleText, bodyBoldPaint, availW).take(2)
            val metaLines = if (!metaText.isNullOrBlank()) wrapText(metaText, mutedPaint, availW).take(2) else emptyList()
            val rowH = 20f + titleLines.size * 28f + metaLines.size * 24f + 16f

            ensureSpace(rowH + 10f)
            val rect = RectF(pad, y, width - pad, y + rowH)
            canvas.drawRoundRect(rect, 18f, 18f, glassFill)
            canvas.drawRoundRect(rect, 18f, 18f, glassBorder)

            val boxRect = RectF(pad + 22f, y + 20f, pad + 54f, y + 52f)
            if (checked) {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#34D399") }
                canvas.drawRoundRect(boxRect, 8f, 8f, fill)
                val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#082F49")
                    strokeWidth = 4f
                    strokeCap = Paint.Cap.ROUND
                    style = Paint.Style.STROKE
                }
                canvas.drawLine(boxRect.left + 7f, boxRect.top + 16f, boxRect.left + 13f, boxRect.top + 23f, checkPaint)
                canvas.drawLine(boxRect.left + 13f, boxRect.top + 23f, boxRect.left + 25f, boxRect.top + 9f, checkPaint)
            } else {
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(140, 186, 230, 253)
                    strokeWidth = 3f
                    style = Paint.Style.STROKE
                }
                canvas.drawRoundRect(boxRect, 8f, 8f, stroke)
            }

            val textPaint = if (checked) {
                Paint(bodyBoldPaint).apply {
                    color = Color.parseColor("#CBD5E1")
                    isStrikeThruText = true
                }
            } else bodyBoldPaint

            var ty = y + 40f
            titleLines.forEach { line ->
                canvas.drawText(line, pad + leftInset, ty, textPaint)
                ty += 28f
            }
            metaLines.forEach { line ->
                canvas.drawText(line, pad + leftInset, ty, mutedPaint)
                ty += 24f
            }
            y += rowH + 10f
        }

        fun drawTextCard(
            heading: String,
            body: String,
            badge: String? = null,
            accentHex: String = "#38BDF8"
        ) {
            val allBodyLines = body.split("\n").flatMap { raw ->
                if (raw.isBlank()) listOf("") else wrapText(raw, bodyPaint, contentWidth - 68f)
            }
            if (allBodyLines.isEmpty()) {
                drawDetailRow(heading, badge, accentHex = accentHex)
                return
            }

            var lineIdx = 0
            var chunkIndex = 0
            while (lineIdx < allBodyLines.size) {
                val headerH = if (chunkIndex == 0) 56f else 42f
                val minRoom = headerH + 34f + 22f
                ensureSpace(minRoom)
                val availableLines = (((bottomLimit - y) - headerH - 28f) / 30f).toInt().coerceAtLeast(1)
                val takeCount = minOf(availableLines, allBodyLines.size - lineIdx)
                val chunk = allBodyLines.subList(lineIdx, lineIdx + takeCount)
                val cardH = headerH + chunk.size * 30f + 24f

                val rect = RectF(pad, y, width - pad, y + cardH)
                canvas.drawRoundRect(rect, 20f, 20f, glassFill)
                canvas.drawRoundRect(rect, 20f, 20f, glassBorder)

                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(accentHex) }
                canvas.drawRoundRect(RectF(pad + 14f, y + 18f, pad + 22f, y + cardH - 18f), 4f, 4f, barPaint)

                val displayHeading = if (chunkIndex == 0) heading else "$heading (cont.)"
                val badgeW = if (chunkIndex == 0 && !badge.isNullOrBlank()) mutedPaint.measureText(badge) else 0f
                val headingW = (contentWidth - 68f - if (badgeW > 0f) badgeW + 16f else 0f).coerceAtLeast(200f)
                canvas.drawText(ellipsize(displayHeading, bodyBoldPaint, headingW), pad + 38f, y + 40f, bodyBoldPaint)
                if (chunkIndex == 0 && !badge.isNullOrBlank()) {
                    canvas.drawText(badge, width - pad - 24f - badgeW, y + 38f, mutedPaint)
                }

                var ly = y + headerH + 20f
                chunk.forEach { line ->
                    if (line.isNotEmpty()) {
                        canvas.drawText(line, pad + 38f, ly, bodyPaint)
                    }
                    ly += 30f
                }

                y += cardH + 14f
                lineIdx += takeCount
                chunkIndex++
            }
        }

        fun drawEmptyMessage(message: String) {
            ensureSpace(78f)
            val rect = RectF(pad, y, width - pad, y + 66f)
            canvas.drawRoundRect(rect, 18f, 18f, glassFill)
            canvas.drawRoundRect(rect, 18f, 18f, glassBorder)
            canvas.drawText(ellipsize(message, mutedPaint, contentWidth - 48f), pad + 24f, y + 40f, mutedPaint)
            y += 78f
        }

        fun finish(): List<File> {
            val total = pages.size
            val outFiles = mutableListOf<File>()
            pages.forEachIndexed { idx, bmp ->
                val c = Canvas(bmp)
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(54, 255, 255, 255)
                    strokeWidth = 1.5f
                }
                c.drawLine(pad, height - 60f, width - pad, height - 60f, linePaint)
                c.drawText(footerLabel, pad, height - 28f, footerPaint)
                val pageStr = "Page ${idx + 1} of $total"
                val pw = footerPaint.measureText(pageStr)
                c.drawText(pageStr, width - pad - pw, height - 28f, footerPaint)

                val fileName = if (total == 1) "$baseName.png" else "${baseName}_page_${idx + 1}.png"
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                bmp.recycle()
                outFiles.add(file)
            }
            return outFiles
        }

        private fun ellipsize(text: String, paint: Paint, maxW: Float): String {
            if (paint.measureText(text) <= maxW) return text
            var end = text.length
            while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxW) {
                end--
            }
            return text.substring(0, end).trimEnd() + "…"
        }

        private fun wrapText(text: String, paint: Paint, maxW: Float): List<String> {
            val clean = text.trim()
            if (clean.isEmpty()) return emptyList()
            val words = clean.split(Regex("\\s+"))
            val lines = mutableListOf<String>()
            var current = StringBuilder()

            fun flushCurrent() {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    current = StringBuilder()
                }
            }

            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxW) {
                    current = StringBuilder(candidate)
                } else {
                    flushCurrent()
                    if (paint.measureText(word) <= maxW) {
                        current = StringBuilder(word)
                    } else {
                        var start = 0
                        while (start < word.length) {
                            var end = start + 1
                            while (end < word.length && paint.measureText(word.substring(start, end + 1)) <= maxW) {
                                end++
                            }
                            lines.add(word.substring(start, end))
                            start = end
                        }
                    }
                }
            }
            flushCurrent()
            return lines
        }
    }
}
