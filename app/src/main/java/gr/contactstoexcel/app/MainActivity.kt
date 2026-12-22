package gr.contactstoexcel.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gr.contactstoexcel.app.export.ExportFileManager
import gr.contactstoexcel.app.export.XLSX_MIME_TYPE
import gr.contactstoexcel.app.ui.ContactsScreen
import gr.contactstoexcel.app.ui.ContactsViewModel
import gr.contactstoexcel.app.ui.theme.ContactsToExcelTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ContactsViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val permanentlyDenied = !granted &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.READ_CONTACTS
            )
        viewModel.onPermissionStatus(granted = granted, permanentlyDenied = permanentlyDenied)
    }

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(XLSX_MIME_TYPE)
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.saveToSelectedUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        super.onCreate(savedInstanceState)

        syncPermissionState()

        setContent {
            ContactsToExcelTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                ContactsScreen(
                    state = state,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onOpenSettings = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", packageName, null)
                        }
                        startActivity(intent)
                    },
                    onRefresh = viewModel::loadContacts,
                    onSearchChange = viewModel::updateSearchQuery,
                    onToggleContact = viewModel::toggleContact,
                    onSelectAllVisible = viewModel::selectAllVisible,
                    onClearVisibleSelection = viewModel::clearVisibleSelection,
                    onToggleField = viewModel::toggleField,
                    onSplitPhonesChange = viewModel::setSplitPhonesIntoColumns,
                    onOnlyWithPhoneChange = viewModel::setOnlyWithPhone,
                    onOpenExportDialog = viewModel::openExportDialog,
                    onDismissExportDialog = viewModel::closeExportDialog,
                    onFileNameChange = viewModel::updateFileName,
                    onSaveDownloads = viewModel::saveToDownloads,
                    onChooseFolder = {
                        createDocumentLauncher.launch(viewModel.currentSafeFileName())
                    },
                    onShareExport = viewModel::exportAndShare,
                    onOpenSavedFile = { result ->
                        val opened = ExportFileManager.openXlsx(this, result.savedFile.uri)
                        if (!opened) {
                            Toast.makeText(
                                this,
                                "Δεν βρέθηκε εφαρμογή για άνοιγμα αρχείων .xlsx.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onShareSavedFile = { result ->
                        ExportFileManager.shareXlsx(
                            this,
                            result.savedFile.uri,
                            result.savedFile.displayName
                        )
                    },
                    onDismissResult = viewModel::dismissExportResult,
                    onDismissError = viewModel::dismissError
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check in case user granted permission from Android Settings
        if (!viewModel.uiState.value.hasPermission) {
            syncPermissionState()
        }
    }

    private fun syncPermissionState() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionStatus(granted = granted)
    }
}
