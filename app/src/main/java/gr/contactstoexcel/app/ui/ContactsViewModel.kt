package gr.contactstoexcel.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import gr.contactstoexcel.app.data.ContactsReader
import gr.contactstoexcel.app.export.ExportFileManager
import gr.contactstoexcel.app.export.SavedExportFile
import gr.contactstoexcel.app.export.XlsxExporter
import gr.contactstoexcel.app.model.ContactRecord
import gr.contactstoexcel.app.model.ExportField
import gr.contactstoexcel.app.model.ExportOptions
import gr.contactstoexcel.app.model.ExportSummary
import gr.contactstoexcel.app.model.sanitizeXlsxFileName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportResultUi(
    val savedFile: SavedExportFile,
    val summary: ExportSummary
)

data class ContactsUiState(
    val hasPermission: Boolean = false,
    val permissionPermanentlyDenied: Boolean = false,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val contacts: List<ContactRecord> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
    val searchQuery: String = "",
    val options: ExportOptions = ExportOptions(),
    val showExportDialog: Boolean = false,
    val fileNameInput: String = defaultFileName(),
    val exportResult: ExportResultUi? = null,
    val errorMessage: String? = null
) {
    val visibleContacts: List<ContactRecord>
        get() = contacts.filter { contact ->
            val phoneOk = !options.onlyWithPhone || contact.phones.isNotEmpty()
            phoneOk && contact.matches(searchQuery)
        }

    val contactsWithPhoneCount: Int
        get() = contacts.count { it.phones.isNotEmpty() }

    val exportableSelectedContacts: List<ContactRecord>
        get() = contacts.filter { contact ->
            contact.id in selectedIds && (!options.onlyWithPhone || contact.phones.isNotEmpty())
        }
}

private fun defaultFileName(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return "epafes_${sdf.format(Date())}.xlsx"
}

class ContactsViewModel(application: Application) : AndroidViewModel(application) {

    private val reader = ContactsReader(application.contentResolver)

    private val _uiState = MutableStateFlow(ContactsUiState())
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    fun onPermissionStatus(granted: Boolean, permanentlyDenied: Boolean = false) {
        _uiState.update {
            it.copy(
                hasPermission = granted,
                permissionPermanentlyDenied = if (granted) false else permanentlyDenied
            )
        }
        if (granted && _uiState.value.contacts.isEmpty()) {
            loadContacts()
        }
    }

    fun loadContacts() {
        if (!_uiState.value.hasPermission) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val loaded = withContext(Dispatchers.IO) { reader.loadContacts() }
                _uiState.update { current ->
                    val newSelected = if (current.contacts.isEmpty()) {
                        loaded.map { it.id }.toSet()
                    } else {
                        val validIds = loaded.map { it.id }.toSet()
                        current.selectedIds.intersect(validIds).ifEmpty { validIds }
                    }
                    current.copy(
                        isLoading = false,
                        contacts = loaded,
                        selectedIds = newSelected
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Δεν ήταν δυνατή η ανάγνωση των επαφών: ${t.localizedMessage ?: "άγνωστο σφάλμα"}"
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleContact(id: Long) {
        _uiState.update { state ->
            val updated = state.selectedIds.toMutableSet()
            if (!updated.add(id)) updated.remove(id)
            state.copy(selectedIds = updated)
        }
    }

    fun selectAllVisible() {
        _uiState.update { state ->
            val ids = state.selectedIds + state.visibleContacts.map { it.id }
            state.copy(selectedIds = ids)
        }
    }

    fun clearVisibleSelection() {
        _uiState.update { state ->
            val visibleIds = state.visibleContacts.map { it.id }.toSet()
            state.copy(selectedIds = state.selectedIds - visibleIds)
        }
    }

    fun toggleField(field: ExportField) {
        _uiState.update { state ->
            val current = state.options.selectedFields.toMutableSet()
            if (field in current) {
                // Keep at least one field selected
                if (current.size > 1) current.remove(field)
            } else {
                current.add(field)
            }
            state.copy(options = state.options.copy(selectedFields = current))
        }
    }

    fun setSplitPhonesIntoColumns(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(options = state.options.copy(splitPhonesIntoColumns = enabled))
        }
    }

    fun setOnlyWithPhone(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(options = state.options.copy(onlyWithPhone = enabled))
        }
    }

    fun openExportDialog() {
        if (_uiState.value.exportableSelectedContacts.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Επίλεξε τουλάχιστον μία επαφή για εξαγωγή.")
            }
            return
        }
        _uiState.update { it.copy(showExportDialog = true, errorMessage = null) }
    }

    fun closeExportDialog() {
        _uiState.update { it.copy(showExportDialog = false) }
    }

    fun updateFileName(value: String) {
        _uiState.update { it.copy(fileNameInput = value) }
    }

    fun currentSafeFileName(): String = sanitizeXlsxFileName(_uiState.value.fileNameInput)

    fun saveToDownloads() {
        val state = _uiState.value
        val toExport = state.exportableSelectedContacts
        if (toExport.isEmpty()) return
        val fileName = sanitizeXlsxFileName(state.fileNameInput)

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            try {
                val result = withContext(Dispatchers.IO) {
                    val (bytes, summary) = XlsxExporter.exportToBytes(toExport, state.options)
                    val saved = ExportFileManager.saveToDownloads(getApplication(), fileName, bytes)
                    ExportResultUi(saved, summary)
                }
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        showExportDialog = false,
                        exportResult = result
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = t.localizedMessage ?: "Αποτυχία αποθήκευσης αρχείου Excel."
                    )
                }
            }
        }
    }

    fun saveToSelectedUri(uri: Uri) {
        val state = _uiState.value
        val toExport = state.exportableSelectedContacts
        if (toExport.isEmpty()) return
        val fileName = sanitizeXlsxFileName(state.fileNameInput)

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            try {
                val result = withContext(Dispatchers.IO) {
                    val (bytes, summary) = XlsxExporter.exportToBytes(toExport, state.options)
                    val saved = ExportFileManager.writeToUri(getApplication(), uri, fileName, bytes)
                    ExportResultUi(saved, summary)
                }
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        showExportDialog = false,
                        exportResult = result
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = t.localizedMessage ?: "Αποτυχία εγγραφής στον φάκελο."
                    )
                }
            }
        }
    }

    fun exportAndShare() {
        val state = _uiState.value
        val toExport = state.exportableSelectedContacts
        if (toExport.isEmpty()) return
        val fileName = sanitizeXlsxFileName(state.fileNameInput)

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            try {
                val saved = withContext(Dispatchers.IO) {
                    val (bytes, _) = XlsxExporter.exportToBytes(toExport, state.options)
                    ExportFileManager.saveToShareCache(getApplication(), fileName, bytes)
                }
                _uiState.update { it.copy(isExporting = false, showExportDialog = false) }
                ExportFileManager.shareXlsx(getApplication(), saved.uri, saved.displayName)
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = t.localizedMessage ?: "Αποτυχία προετοιμασίας κοινοποίησης."
                    )
                }
            }
        }
    }

    fun dismissExportResult() {
        _uiState.update { it.copy(exportResult = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
