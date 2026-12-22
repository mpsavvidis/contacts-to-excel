package gr.contactstoexcel.app.model

import java.text.Normalizer
import java.util.Locale

data class ContactRecord(
    val id: Long,
    val displayName: String,
    val firstName: String = "",
    val lastName: String = "",
    val phones: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val company: String = "",
    val jobTitle: String = "",
    val address: String = "",
    val notes: String = ""
) {
    /** Display label falling back to phone/email if a contact has no name. */
    val effectiveName: String
        get() = when {
            displayName.isNotBlank() -> displayName.trim()
            firstName.isNotBlank() || lastName.isNotBlank() -> "$firstName $lastName".trim()
            phones.isNotEmpty() -> phones.first()
            emails.isNotEmpty() -> emails.first()
            else -> "Χωρίς όνομα"
        }

    /** Up to 2 uppercase initials for contact avatars. */
    val initials: String
        get() {
            val source = effectiveName.trim()
            if (source.isEmpty()) return "?"
            val parts = source.split(Regex("\\s+")).filter { it.isNotEmpty() }
            val letters = parts.mapNotNull { part ->
                part.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()
            }
            return when {
                letters.size >= 2 -> "${letters[0]}${letters[1]}"
                letters.size == 1 -> "${letters[0]}"
                else -> source.take(1).uppercase(Locale("el", "GR"))
            }
        }

    fun matches(query: String): Boolean {
        val needle = normalizeForSearch(query)
        if (needle.isEmpty()) return true
        val haystack = listOf(
            effectiveName,
            firstName,
            lastName,
            company,
            jobTitle,
            address,
            notes,
            phones.joinToString(" "),
            emails.joinToString(" ")
        ).joinToString(" ")
        if (normalizeForSearch(haystack).contains(needle)) return true

        // Also allow searching phone numbers ignoring spaces/dashes
        val phoneDigitsQuery = query.filter { it.isDigit() }
        if (phoneDigitsQuery.length >= 2) {
            return phones.any { phone -> phone.filter { it.isDigit() }.contains(phoneDigitsQuery) }
        }
        return false
    }
}

enum class ExportField(val headerLabel: String, val defaultEnabled: Boolean = true) {
    FIRST_NAME("Όνομα"),
    LAST_NAME("Επώνυμο"),
    DISPLAY_NAME("Πλήρες Όνομα"),
    PHONES("Τηλέφωνα"),
    EMAILS("Email"),
    COMPANY("Εταιρεία"),
    JOB_TITLE("Θέση", defaultEnabled = false),
    ADDRESS("Διεύθυνση"),
    NOTES("Σημειώσεις")
}

data class ExportOptions(
    val selectedFields: Set<ExportField> = ExportField.entries
        .filter { it.defaultEnabled }
        .toSet(),
    val splitPhonesIntoColumns: Boolean = true,
    val onlyWithPhone: Boolean = false
)

data class ExportSummary(
    val rowCount: Int,
    val columnCount: Int
)

fun normalizePhoneKey(raw: String): String {
    val trimmed = raw.trim()
    val hasPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    if (digits.isEmpty()) return trimmed.lowercase(Locale.ROOT)
    return if (hasPlus) "+$digits" else digits
}

fun normalizeForSearch(input: String): String {
    val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
    val stripped = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    return stripped.lowercase(Locale("el", "GR"))
}

fun sanitizeXlsxFileName(raw: String): String {
    val cleaned = raw
        .trim()
        .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_")
        .trim(' ', '.')
    val base = if (cleaned.isEmpty()) "epafes" else cleaned
    return if (base.lowercase(Locale.ROOT).endsWith(".xlsx")) base else "$base.xlsx"
}
