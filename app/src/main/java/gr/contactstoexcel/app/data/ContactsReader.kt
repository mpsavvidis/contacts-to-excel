package gr.contactstoexcel.app.data

import android.content.ContentResolver
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import gr.contactstoexcel.app.model.ContactRecord
import gr.contactstoexcel.app.model.normalizePhoneKey
import java.text.Collator
import java.util.Locale

class ContactsReader(private val contentResolver: ContentResolver) {

    private class MutableContact(val id: Long) {
        var displayName: String = ""
        var firstName: String = ""
        var lastName: String = ""
        val phones = LinkedHashMap<String, String>() // normalized -> display
        val emails = LinkedHashMap<String, String>() // lowercase -> display
        var company: String = ""
        var jobTitle: String = ""
        var address: String = ""
        val notes = LinkedHashSet<String>()

        fun toRecord(): ContactRecord = ContactRecord(
            id = id,
            displayName = displayName,
            firstName = firstName,
            lastName = lastName,
            phones = phones.values.toList(),
            emails = emails.values.toList(),
            company = company,
            jobTitle = jobTitle,
            address = address,
            notes = notes.joinToString("\n")
        )
    }

    /**
     * Reads all contacts using a single bulk query on ContactsContract.Data for speed
     * and sorts them using Greek alphabetical collation.
     */
    fun loadContacts(): List<ContactRecord> {
        val contactsMap = LinkedHashMap<Long, MutableContact>()

        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.DISPLAY_NAME_PRIMARY,
            ContactsContract.Data.MIMETYPE,
            ContactsContract.Data.DATA1,
            ContactsContract.Data.DATA2,
            ContactsContract.Data.DATA3,
            ContactsContract.Data.DATA4
        )

        val mimeTypes = arrayOf(
            StructuredName.CONTENT_ITEM_TYPE,
            Phone.CONTENT_ITEM_TYPE,
            Email.CONTENT_ITEM_TYPE,
            Organization.CONTENT_ITEM_TYPE,
            StructuredPostal.CONTENT_ITEM_TYPE,
            Note.CONTENT_ITEM_TYPE
        )

        val placeholders = mimeTypes.joinToString(",") { "?" }
        val selection = "${ContactsContract.Data.MIMETYPE} IN ($placeholders)"

        contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            projection,
            selection,
            mimeTypes,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
            val displayIdx = cursor.getColumnIndex(ContactsContract.Data.DISPLAY_NAME_PRIMARY)
            val mimeIdx = cursor.getColumnIndex(ContactsContract.Data.MIMETYPE)
            val data1Idx = cursor.getColumnIndex(ContactsContract.Data.DATA1)
            val data2Idx = cursor.getColumnIndex(ContactsContract.Data.DATA2)
            val data3Idx = cursor.getColumnIndex(ContactsContract.Data.DATA3)
            val data4Idx = cursor.getColumnIndex(ContactsContract.Data.DATA4)

            while (cursor.moveToNext()) {
                val contactId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                val contact = contactsMap.getOrPut(contactId) { MutableContact(contactId) }

                if (contact.displayName.isBlank() && displayIdx >= 0) {
                    contact.displayName = cursor.getString(displayIdx).orEmpty().trim()
                }

                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else continue
                val data1 = if (data1Idx >= 0) cursor.getString(data1Idx).orEmpty().trim() else ""
                val data2 = if (data2Idx >= 0) cursor.getString(data2Idx).orEmpty().trim() else ""
                val data3 = if (data3Idx >= 0) cursor.getString(data3Idx).orEmpty().trim() else ""
                val data4 = if (data4Idx >= 0) cursor.getString(data4Idx).orEmpty().trim() else ""

                when (mime) {
                    StructuredName.CONTENT_ITEM_TYPE -> {
                        if (contact.displayName.isBlank() && data1.isNotBlank()) {
                            contact.displayName = data1
                        }
                        if (contact.firstName.isBlank() && data2.isNotBlank()) {
                            contact.firstName = data2
                        }
                        if (contact.lastName.isBlank() && data3.isNotBlank()) {
                            contact.lastName = data3
                        }
                    }

                    Phone.CONTENT_ITEM_TYPE -> {
                        if (data1.isNotBlank()) {
                            val key = normalizePhoneKey(data1)
                            contact.phones.putIfAbsent(key, data1.replace(Regex("\\s+"), " "))
                        }
                    }

                    Email.CONTENT_ITEM_TYPE -> {
                        if (data1.isNotBlank()) {
                            val key = data1.lowercase(Locale.ROOT)
                            contact.emails.putIfAbsent(key, data1)
                        }
                    }

                    Organization.CONTENT_ITEM_TYPE -> {
                        if (contact.company.isBlank() && data1.isNotBlank()) {
                            contact.company = data1
                        }
                        if (contact.jobTitle.isBlank() && data4.isNotBlank()) {
                            contact.jobTitle = data4
                        }
                    }

                    StructuredPostal.CONTENT_ITEM_TYPE -> {
                        if (contact.address.isBlank() && data1.isNotBlank()) {
                            contact.address = data1.replace(Regex("[\\r\\n]+"), ", ")
                        }
                    }

                    Note.CONTENT_ITEM_TYPE -> {
                        if (data1.isNotBlank()) {
                            contact.notes.add(data1)
                        }
                    }
                }
            }
        }

        val collator = Collator.getInstance(Locale("el", "GR")).apply {
            strength = Collator.PRIMARY
        }

        return contactsMap.values
            .map { it.toRecord() }
            .filter {
                it.displayName.isNotBlank() ||
                    it.firstName.isNotBlank() ||
                    it.lastName.isNotBlank() ||
                    it.phones.isNotEmpty() ||
                    it.emails.isNotEmpty()
            }
            .sortedWith { a, b -> collator.compare(a.effectiveName, b.effectiveName) }
    }
}
