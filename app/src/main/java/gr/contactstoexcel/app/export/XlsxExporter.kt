package gr.contactstoexcel.app.export

import gr.contactstoexcel.app.model.ContactRecord
import gr.contactstoexcel.app.model.ExportField
import gr.contactstoexcel.app.model.ExportOptions
import gr.contactstoexcel.app.model.ExportSummary
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin generator for styled Office Open XML (.xlsx) files.
 *
 * Uses inline string cells (`t="inlineStr"`) so Greek characters, leading zeros,
 * and phone numbers starting with `+30` are preserved verbatim in Excel, Google Sheets,
 * and LibreOffice Calc without heavy external dependencies.
 */
object XlsxExporter {

    private const val SHEET_NAME = "Επαφές"
    private const val MIN_COL_WIDTH = 12.0
    private const val MAX_COL_WIDTH = 48.0

    fun exportToBytes(contacts: List<ContactRecord>, options: ExportOptions): Pair<ByteArray, ExportSummary> {
        val out = ByteArrayOutputStream()
        val summary = export(contacts, options, out)
        return out.toByteArray() to summary
    }

    fun export(
        contacts: List<ContactRecord>,
        options: ExportOptions,
        outputStream: OutputStream
    ): ExportSummary {
        val filteredContacts = if (options.onlyWithPhone) {
            contacts.filter { it.phones.isNotEmpty() }
        } else {
            contacts
        }

        val activeFields = ExportField.entries.filter { it in options.selectedFields }
            .ifEmpty { listOf(ExportField.DISPLAY_NAME, ExportField.PHONES) }

        val maxPhones = if (options.splitPhonesIntoColumns && ExportField.PHONES in activeFields) {
            filteredContacts.maxOfOrNull { it.phones.size }?.coerceAtLeast(1) ?: 1
        } else {
            0
        }

        val headers = mutableListOf<String>()
        for (field in activeFields) {
            if (field == ExportField.PHONES && options.splitPhonesIntoColumns) {
                if (maxPhones == 1) {
                    headers.add("Τηλέφωνο")
                } else {
                    for (i in 1..maxPhones) {
                        headers.add("Τηλέφωνο $i")
                    }
                }
            } else {
                headers.add(field.headerLabel)
            }
        }

        val rows = filteredContacts.map { contact ->
            val values = mutableListOf<String>()
            for (field in activeFields) {
                when (field) {
                    ExportField.FIRST_NAME -> values.add(contact.firstName)
                    ExportField.LAST_NAME -> values.add(contact.lastName)
                    ExportField.DISPLAY_NAME -> values.add(contact.effectiveName)
                    ExportField.PHONES -> {
                        if (options.splitPhonesIntoColumns) {
                            for (i in 0 until maxPhones) {
                                values.add(contact.phones.getOrElse(i) { "" })
                            }
                        } else {
                            values.add(contact.phones.joinToString(" | "))
                        }
                    }
                    ExportField.EMAILS -> values.add(contact.emails.joinToString(" | "))
                    ExportField.COMPANY -> values.add(contact.company)
                    ExportField.JOB_TITLE -> values.add(contact.jobTitle)
                    ExportField.ADDRESS -> values.add(contact.address)
                    ExportField.NOTES -> values.add(contact.notes)
                }
            }
            values
        }

        val columnWidths = computeColumnWidths(headers, rows)
        val createdIso = isoUtcNow()

        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "docProps/app.xml", appPropsXml())
            writeZipEntry(zip, "docProps/core.xml", corePropsXml(createdIso))
            writeZipEntry(zip, "xl/workbook.xml", workbookXml())
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", worksheetXml(headers, rows, columnWidths))
        }

        return ExportSummary(rowCount = rows.size, columnCount = headers.size)
    }

    private fun computeColumnWidths(headers: List<String>, rows: List<List<String>>): List<Double> {
        return headers.indices.map { col ->
            val headerLen = headers[col].length
            val maxCellLen = rows.maxOfOrNull { row ->
                row.getOrElse(col) { "" }
                    .split('\n')
                    .maxOfOrNull { it.length } ?: 0
            } ?: 0
            val padded = maxOf(headerLen + 4, maxCellLen + 3) * 1.12
            padded.coerceIn(MIN_COL_WIDTH, MAX_COL_WIDTH)
        }
    }

    internal fun columnIndexToLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    internal fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length + 8)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\n', '\r', '\t' -> sb.append(ch)
                else -> {
                    // Strip illegal XML 1.0 control characters so Excel never reports corruption
                    val code = ch.code
                    if (code in 0x20..0xD7FF || code in 0xE000..0xFFFD) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun isoUtcNow(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
  <Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>"""

    private fun appPropsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties">
  <Application>Επαφές σε Excel</Application>
</Properties>"""

    private fun corePropsXml(createdIso: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties"
                   xmlns:dc="http://purl.org/dc/elements/1.1/"
                   xmlns:dcterms="http://purl.org/dc/terms/"
                   xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <dc:title>Επαφές</dc:title>
  <dc:creator>Επαφές σε Excel</dc:creator>
  <dcterms:created xsi:type="dcterms:W3CDTF">$createdIso</dcterms:created>
  <dcterms:modified xsi:type="dcterms:W3CDTF">$createdIso</dcterms:modified>
</cp:coreProperties>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(SHEET_NAME)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    /**
     * Styles matching the app's light-blue and emerald-green palette:
     * - xf 0: default
     * - xf 1: header (sky-teal #0284C7 fill, bold white text, bottom emerald accent border)
     * - xf 2: regular data row (white fill, subtle teal border, text format)
     * - xf 3: alternating zebra row (soft mint-blue #EAF7F4 fill, subtle teal border, text format)
     */
    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font>
      <sz val="11"/>
      <color rgb="FF0F2937"/>
      <name val="Calibri"/>
    </font>
    <font>
      <b/>
      <sz val="11"/>
      <color rgb="FFFFFFFF"/>
      <name val="Calibri"/>
    </font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill>
      <patternFill patternType="solid">
        <fgColor rgb="FF0284C7"/>
        <bgColor indexed="64"/>
      </patternFill>
    </fill>
    <fill>
      <patternFill patternType="solid">
        <fgColor rgb="FFEAF7F4"/>
        <bgColor indexed="64"/>
      </patternFill>
    </fill>
  </fills>
  <borders count="3">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FF0EA5E9"/></left>
      <right style="thin"><color rgb="FF0EA5E9"/></right>
      <top style="thin"><color rgb="FF0284C7"/></top>
      <bottom style="medium"><color rgb="FF059669"/></bottom>
      <diagonal/>
    </border>
    <border>
      <left style="thin"><color rgb="FFC5E3EA"/></left>
      <right style="thin"><color rgb="FFC5E3EA"/></right>
      <top style="thin"><color rgb="FFC5E3EA"/></top>
      <bottom style="thin"><color rgb="FFC5E3EA"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="49" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1">
      <alignment horizontal="left" vertical="center" wrapText="1"/>
    </xf>
    <xf numFmtId="49" fontId="0" fillId="0" borderId="2" xfId="0" applyFont="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1">
      <alignment horizontal="left" vertical="center" wrapText="1"/>
    </xf>
    <xf numFmtId="49" fontId="0" fillId="3" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1">
      <alignment horizontal="left" vertical="center" wrapText="1"/>
    </xf>
  </cellXfs>
  <cellStyles count="1">
    <cellStyle name="Normal" xfId="0" builtinId="0"/>
  </cellStyles>
</styleSheet>"""

    private fun worksheetXml(
        headers: List<String>,
        rows: List<List<String>>,
        columnWidths: List<Double>
    ): String {
        val lastColLetter = columnIndexToLetter((headers.size - 1).coerceAtLeast(0))
        val lastRowNumber = rows.size + 1
        val dimensionRef = "A1:$lastColLetter$lastRowNumber"

        val sb = StringBuilder(4096 + rows.size * 256)
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append('\n')
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<dimension ref="$dimensionRef"/>""")
        sb.append("""<sheetViews><sheetView workbookViewId="0">""")
        sb.append("""<pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/>""")
        sb.append("""</sheetView></sheetViews>""")
        sb.append("""<sheetFormatPr defaultRowHeight="20"/>""")

        sb.append("<cols>")
        columnWidths.forEachIndexed { idx, width ->
            val colNum = idx + 1
            val formattedWidth = String.format(Locale.US, "%.2f", width)
            sb.append("""<col min="$colNum" max="$colNum" width="$formattedWidth" customWidth="1"/>""")
        }
        sb.append("</cols>")

        sb.append("<sheetData>")
        // Header row
        sb.append("""<row r="1" ht="26" customHeight="1">""")
        headers.forEachIndexed { colIdx, text ->
            val ref = "${columnIndexToLetter(colIdx)}1"
            sb.append(inlineStringCell(ref, styleIndex = 1, value = text))
        }
        sb.append("</row>")

        // Data rows
        rows.forEachIndexed { rowIdx, rowValues ->
            val excelRow = rowIdx + 2
            val styleIdx = if (rowIdx % 2 == 1) 3 else 2
            sb.append("""<row r="$excelRow">""")
            rowValues.forEachIndexed { colIdx, value ->
                val ref = "${columnIndexToLetter(colIdx)}$excelRow"
                sb.append(inlineStringCell(ref, styleIndex = styleIdx, value = value))
            }
            sb.append("</row>")
        }
        sb.append("</sheetData>")

        sb.append("""<autoFilter ref="$dimensionRef"/>""")
        sb.append("""<pageMargins left="0.5" right="0.5" top="0.7" bottom="0.7" header="0.3" footer="0.3"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun inlineStringCell(ref: String, styleIndex: Int, value: String): String {
        val escaped = escapeXml(value)
        val preserveSpace = if (value.startsWith(" ") || value.endsWith(" ") || value.contains("\n")) {
            """ xml:space="preserve""""
        } else {
            ""
        }
        return """<c r="$ref" s="$styleIndex" t="inlineStr"><is><t$preserveSpace>$escaped</t></is></c>"""
    }
}
