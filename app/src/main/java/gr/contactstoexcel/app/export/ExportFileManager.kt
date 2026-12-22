package gr.contactstoexcel.app.export

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

const val XLSX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

data class SavedExportFile(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val locationLabel: String
)

object ExportFileManager {

    /**
     * Saves the XLSX bytes to the public Downloads folder on Android 10+ using MediaStore
     * (no storage permission required).
     */
    fun saveToDownloads(context: Context, fileName: String, bytes: ByteArray): SavedExportFile {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, XLSX_MIME_TYPE)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Αποτυχία δημιουργίας αρχείου στα Downloads.")

            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(bytes)
                    stream.flush()
                } ?: throw IOException("Αποτυχία εγγραφής στο αρχείο.")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)

                val actualName = resolver.query(
                    uri,
                    arrayOf(MediaStore.Downloads.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: fileName

                return SavedExportFile(
                    uri = uri,
                    displayName = actualName,
                    sizeBytes = bytes.size.toLong(),
                    locationLabel = "Φάκελος Λήψεις (Downloads)"
                )
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        } else {
            throw IOException("Χρησιμοποίησε «Επιλογή φακέλου» σε αυτή την έκδοση Android.")
        }
    }

    /** Writes XLSX bytes to a user-selected Storage Access Framework URI. */
    fun writeToUri(context: Context, uri: Uri, fileName: String, bytes: ByteArray): SavedExportFile {
        context.contentResolver.openOutputStream(uri, "wt")?.use { stream ->
            stream.write(bytes)
            stream.flush()
        } ?: throw IOException("Δεν ήταν δυνατή η εγγραφή στον επιλεγμένο φάκελο.")

        return SavedExportFile(
            uri = uri,
            displayName = fileName,
            sizeBytes = bytes.size.toLong(),
            locationLabel = "Επιλεγμένος φάκελος"
        )
    }

    /** Writes XLSX bytes into app cache/exports and returns a FileProvider URI for sharing. */
    fun saveToShareCache(context: Context, fileName: String, bytes: ByteArray): SavedExportFile {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean old temporary exports so cache stays tiny
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 24 * 60 * 60 * 1000L) {
                old.delete()
            }
        }
        val file = File(dir, fileName)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return SavedExportFile(
            uri = uri,
            displayName = fileName,
            sizeBytes = bytes.size.toLong(),
            locationLabel = "Έτοιμο για κοινοποίηση"
        )
    }

    fun shareXlsx(context: Context, uri: Uri, fileName: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_TEXT, "Εξαγωγή επαφών σε Excel ($fileName)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Κοινοποίηση αρχείου Excel"))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openXlsx(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, XLSX_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Άνοιγμα με…"))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
