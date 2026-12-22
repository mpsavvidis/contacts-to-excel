package gr.contactstoexcel.app

import gr.contactstoexcel.app.export.XlsxExporter
import gr.contactstoexcel.app.model.ContactRecord
import gr.contactstoexcel.app.model.ExportField
import gr.contactstoexcel.app.model.ExportOptions
import gr.contactstoexcel.app.model.normalizePhoneKey
import gr.contactstoexcel.app.model.sanitizeXlsxFileName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class XlsxExporterTest {

    private val sampleContacts = listOf(
        ContactRecord(
            id = 1L,
            displayName = "Άννα Παπαδοπούλου",
            firstName = "Άννα",
            lastName = "Παπαδοπούλου",
            phones = listOf("+30 694 123 4567", "210 555 0123"),
            emails = listOf("anna@example.gr"),
            company = "Αιγαίο Τεχνολογίες & Σία",
            jobTitle = "Μηχανικός",
            address = "Πανεπιστημίου 10, Αθήνα",
            notes = "Συνάντηση <Τρίτη> 10:00\u0007!"
        ),
        ContactRecord(
            id = 2L,
            displayName = "Γιώργος Νικολάου",
            firstName = "Γιώργος",
            lastName = "Νικολάου",
            phones = listOf("06987654321"),
            emails = listOf("giorgos@example.gr", "g.nikolaou@work.gr"),
            company = "",
            address = "Τσιμισκή 45, Θεσσαλονίκη",
            notes = ""
        ),
        ContactRecord(
            id = 3L,
            displayName = "Μόνο Email Επαφή",
            firstName = "Μόνο",
            lastName = "Email",
            phones = emptyList(),
            emails = listOf("info@example.gr"),
            company = "Green Wave"
        )
    )

    @Test
    fun `exports valid styled xlsx with greek text and split phone columns`() {
        val options = ExportOptions(
            selectedFields = ExportField.entries.toSet(),
            splitPhonesIntoColumns = true,
            onlyWithPhone = false
        )

        val (bytes, summary) = XlsxExporter.exportToBytes(sampleContacts, options)
        assertEquals(3, summary.rowCount)
        // 8 non-phone fields + 2 phone columns = 10 columns
        assertEquals(10, summary.columnCount)

        // Save sample file for external verification
        val outFile = File("build/sample_epafes.xlsx")
        outFile.parentFile?.mkdirs()
        outFile.writeBytes(bytes)

        val entries = unzipEntries(bytes)
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))

        val sheetXml = entries.getValue("xl/worksheets/sheet1.xml")
        // Check XML parses cleanly with strict DOM parser
        entries.forEach { (_, xml) -> parseXmlStrict(xml) }

        assertTrue(sheetXml.contains("Άννα Παπαδοπούλου"))
        assertTrue(sheetXml.contains("+30 694 123 4567"))
        assertTrue(sheetXml.contains("06987654321"))
        assertTrue(sheetXml.contains("Τηλέφωνο 1"))
        assertTrue(sheetXml.contains("Τηλέφωνο 2"))
        assertTrue(sheetXml.contains("Αιγαίο Τεχνολογίες &amp; Σία"))
        assertTrue(sheetXml.contains("Συνάντηση &lt;Τρίτη&gt; 10:00!"))
        assertFalse("Control char should be stripped", sheetXml.contains("\u0007"))
    }

    @Test
    fun `onlyWithPhone filters contacts and joined phones use single column`() {
        val options = ExportOptions(
            selectedFields = setOf(ExportField.DISPLAY_NAME, ExportField.PHONES),
            splitPhonesIntoColumns = false,
            onlyWithPhone = true
        )

        val (bytes, summary) = XlsxExporter.exportToBytes(sampleContacts, options)
        assertEquals(2, summary.rowCount)
        assertEquals(2, summary.columnCount)

        val sheetXml = unzipEntries(bytes).getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheetXml.contains("+30 694 123 4567 | 210 555 0123"))
        assertFalse(sheetXml.contains("Μόνο Email Επαφή"))
    }

    @Test
    fun `columnIndexToLetter converts excel references accurately`() {
        assertEquals("A", XlsxExporter.columnIndexToLetter(0))
        assertEquals("Z", XlsxExporter.columnIndexToLetter(25))
        assertEquals("AA", XlsxExporter.columnIndexToLetter(26))
        assertEquals("AB", XlsxExporter.columnIndexToLetter(27))
    }

    @Test
    fun `phone normalization and filename sanitization work`() {
        assertEquals("+306941234567", normalizePhoneKey("+30 694-123 4567"))
        assertEquals("2105550123", normalizePhoneKey("(210) 555 0123"))
        assertEquals("επαφές_2026.xlsx", sanitizeXlsxFileName(" επαφές_2026 "))
        assertEquals("my_file.xlsx", sanitizeXlsxFileName("my:file.xlsx"))
        assertEquals("epafes.xlsx", sanitizeXlsxFileName("   "))
    }

    @Test
    fun `search matches greek without accents and phone digits ignoring spaces`() {
        val contact = sampleContacts.first()
        assertTrue(contact.matches("αννα"))
        assertTrue(contact.matches("694123"))
        assertTrue(contact.matches("αιγαιο"))
        assertEquals("ΆΠ", contact.initials)
        assertFalse(contact.matches("θεσσαλονικη"))
    }

    private fun unzipEntries(bytes: ByteArray): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                map[entry.name] = zis.readBytes().toString(StandardCharsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return map
    }

    private fun parseXmlStrict(xml: String) {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        val builder = factory.newDocumentBuilder()
        builder.parse(ByteArrayInputStream(xml.toByteArray(StandardCharsets.UTF_8)))
    }
}
