package gr.contactstoexcel.app.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import gr.contactstoexcel.app.R
import gr.contactstoexcel.app.model.ContactRecord
import gr.contactstoexcel.app.model.ExportField
import gr.contactstoexcel.app.model.ExportOptions
import gr.contactstoexcel.app.ui.theme.AppBackground
import gr.contactstoexcel.app.ui.theme.CardBorder
import gr.contactstoexcel.app.ui.theme.CardSurface
import gr.contactstoexcel.app.ui.theme.EmeraldBright
import gr.contactstoexcel.app.ui.theme.EmeraldContainer
import gr.contactstoexcel.app.ui.theme.EmeraldGreen
import gr.contactstoexcel.app.ui.theme.EmeraldSoft
import gr.contactstoexcel.app.ui.theme.OnEmeraldContainer
import gr.contactstoexcel.app.ui.theme.OnSkyBlueContainer
import gr.contactstoexcel.app.ui.theme.SkyBlue
import gr.contactstoexcel.app.ui.theme.SkyBlueBright
import gr.contactstoexcel.app.ui.theme.SkyBlueContainer
import gr.contactstoexcel.app.ui.theme.SkyBlueSoft
import gr.contactstoexcel.app.ui.theme.SoftMintSurface
import gr.contactstoexcel.app.ui.theme.SoftSkySurface
import gr.contactstoexcel.app.ui.theme.TealBridge
import gr.contactstoexcel.app.ui.theme.TealContainer
import gr.contactstoexcel.app.ui.theme.TextPrimary
import gr.contactstoexcel.app.ui.theme.TextSecondary
import java.util.Locale

private val HeaderGradient = Brush.linearGradient(
    colors = listOf(SkyBlueBright, TealBridge, EmeraldBright)
)

private val CtaGradient = Brush.horizontalGradient(
    colors = listOf(SkyBlue, TealBridge, EmeraldGreen)
)

private val AvatarGradients = listOf(
    listOf(SkyBlueBright, SkyBlue),
    listOf(SkyBlueSoft, TealBridge),
    listOf(TealBridge, EmeraldGreen),
    listOf(EmeraldSoft, EmeraldGreen),
    listOf(SkyBlue, EmeraldBright)
)

@Composable
fun ContactsScreen(
    state: ContactsUiState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleContact: (Long) -> Unit,
    onSelectAllVisible: () -> Unit,
    onClearVisibleSelection: () -> Unit,
    onToggleField: (ExportField) -> Unit,
    onSplitPhonesChange: (Boolean) -> Unit,
    onOnlyWithPhoneChange: (Boolean) -> Unit,
    onOpenExportDialog: () -> Unit,
    onDismissExportDialog: () -> Unit,
    onFileNameChange: (String) -> Unit,
    onSaveDownloads: () -> Unit,
    onChooseFolder: () -> Unit,
    onShareExport: () -> Unit,
    onOpenSavedFile: (ExportResultUi) -> Unit,
    onShareSavedFile: (ExportResultUi) -> Unit,
    onDismissResult: () -> Unit,
    onDismissError: () -> Unit
) {
    var optionsExpanded by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HeroHeader(
                hasPermission = state.hasPermission,
                isLoading = state.isLoading,
                onRefresh = onRefresh
            )

            if (state.errorMessage != null) {
                ErrorBanner(
                    message = state.errorMessage,
                    onDismiss = onDismissError
                )
            }

            when {
                !state.hasPermission -> {
                    PermissionPromptCard(
                        permanentlyDenied = state.permissionPermanentlyDenied,
                        onRequestPermission = onRequestPermission,
                        onOpenSettings = onOpenSettings
                    )
                }

                state.isLoading && state.contacts.isEmpty() -> {
                    LoadingStateCard()
                }

                else -> {
                    Column(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 14.dp,
                                bottom = 104.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item("stats") {
                                StatsRow(
                                    totalCount = state.contacts.size,
                                    selectedCount = state.exportableSelectedContacts.size,
                                    withPhoneCount = state.contactsWithPhoneCount
                                )
                            }

                            item("search") {
                                SearchField(
                                    query = state.searchQuery,
                                    onQueryChange = onSearchChange
                                )
                            }

                            item("options") {
                                ExportOptionsCard(
                                    expanded = optionsExpanded,
                                    options = state.options,
                                    onToggleExpanded = { optionsExpanded = !optionsExpanded },
                                    onToggleField = onToggleField,
                                    onSplitPhonesChange = onSplitPhonesChange,
                                    onOnlyWithPhoneChange = onOnlyWithPhoneChange
                                )
                            }

                            item("selection_bar") {
                                SelectionHeaderBar(
                                    visibleCount = state.visibleContacts.size,
                                    allVisibleSelected = state.visibleContacts.isNotEmpty() &&
                                        state.visibleContacts.all { it.id in state.selectedIds },
                                    onSelectAll = onSelectAllVisible,
                                    onClear = onClearVisibleSelection
                                )
                            }

                            if (state.visibleContacts.isEmpty()) {
                                item("empty") {
                                    EmptyContactsCard(
                                        hasAnyContacts = state.contacts.isNotEmpty(),
                                        onClearSearch = { onSearchChange("") }
                                    )
                                }
                            } else {
                                itemsIndexed(
                                    items = state.visibleContacts,
                                    key = { _, contact -> contact.id }
                                ) { index, contact ->
                                    ContactItemCard(
                                        contact = contact,
                                        index = index,
                                        selected = contact.id in state.selectedIds,
                                        onClick = { onToggleContact(contact.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.hasPermission && state.contacts.isNotEmpty()) {
            BottomExportBar(
                selectedCount = state.exportableSelectedContacts.size,
                isExporting = state.isExporting,
                onExportClick = onOpenExportDialog,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (state.showExportDialog) {
        ExportActionDialog(
            fileName = state.fileNameInput,
            selectedCount = state.exportableSelectedContacts.size,
            isExporting = state.isExporting,
            canUseMediaStoreDownloads = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
            onFileNameChange = onFileNameChange,
            onSaveDownloads = onSaveDownloads,
            onChooseFolder = onChooseFolder,
            onShare = onShareExport,
            onDismiss = onDismissExportDialog
        )
    }

    if (state.exportResult != null) {
        ExportSuccessDialog(
            result = state.exportResult,
            onOpen = { onOpenSavedFile(state.exportResult) },
            onShare = { onShareSavedFile(state.exportResult) },
            onDismiss = onDismissResult
        )
    }
}

@Composable
private fun HeroHeader(
    hasPermission: Boolean,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(HeaderGradient)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_excel),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Επαφές σε Excel",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Εύκολη εξαγωγή επαφών σε αρχείο .xlsx",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }

                if (hasPermission) {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Ανανέωση επαφών",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shield_lock),
                    contentDescription = null,
                    tint = Color(0xFFD1FAE5),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Χωρίς internet • 100% τοπική επεξεργασία",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFFEE2E2),
        border = BorderStroke(1.dp, Color(0xFFFCA5A5))
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF991B1B),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Κλείσιμο",
                    tint = Color(0xFF991B1B),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionPromptCard(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(SkyBlueContainer, EmeraldContainer)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_contacts),
                        contentDescription = null,
                        tint = TealBridge,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Πρόσβαση στις επαφές σου",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Για να διαβάσει η εφαρμογή τις επαφές σου και να φτιάξει το αρχείο Excel (.xlsx), χρειάζεται μόνο άδεια ανάγνωσης επαφών.\n\nΤα δεδομένα δεν φεύγουν ποτέ από τη συσκευή σου.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Quick feature pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniBadge(text = "Ελληνικά UTF-8", container = SkyBlueContainer, content = OnSkyBlueContainer)
                    MiniBadge(text = "Αρχείο .xlsx", container = EmeraldContainer, content = OnEmeraldContainer)
                }

                Spacer(modifier = Modifier.height(22.dp))

                GradientPrimaryButton(
                    text = if (permanentlyDenied) "Άνοιγμα Ρυθμίσεων" else "Παροχή Άδειας Επαφών",
                    onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MiniBadge(text: String, container: Color, content: Color) {
    Surface(
        color = container,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun LoadingStateCard() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = TealBridge,
                trackColor = SkyBlueContainer,
                strokeWidth = 3.5.dp,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Ανάγνωση επαφών…",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun StatsRow(
    totalCount: Int,
    selectedCount: Int,
    withPhoneCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatCard(
            label = "Σύνολο",
            value = totalCount.toString(),
            background = SkyBlueContainer,
            accent = OnSkyBlueContainer,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            label = "Επιλεγμένες",
            value = selectedCount.toString(),
            background = EmeraldContainer,
            accent = OnEmeraldContainer,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            label = "Με τηλέφωνο",
            value = withPhoneCount.toString(),
            background = TealContainer,
            accent = Color(0xFF115E59),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    background: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = background
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent.copy(alpha = 0.82f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = "Αναζήτηση ονόματος, τηλεφώνου, email…",
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = SkyBlue
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Καθαρισμός αναζήτησης",
                        tint = TextSecondary
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CardSurface,
            unfocusedContainerColor = CardSurface,
            focusedBorderColor = SkyBlue,
            unfocusedBorderColor = CardBorder,
            cursorColor = TealBridge
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExportOptionsCard(
    expanded: Boolean,
    options: ExportOptions,
    onToggleExpanded: () -> Unit,
    onToggleField: (ExportField) -> Unit,
    onSplitPhonesChange: (Boolean) -> Unit,
    onOnlyWithPhoneChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SoftMintSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_tune),
                        contentDescription = null,
                        tint = EmeraldGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Στήλες & Ρυθμίσεις Excel",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${options.selectedFields.size} ενεργές στήλες" +
                            if (options.splitPhonesIntoColumns) " • Ξεχωριστά τηλέφωνα" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TealBridge
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(color = CardBorder.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Επίλεξε ποιες στήλες θα μπουν στο Excel:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExportField.entries.forEach { field ->
                            val selected = field in options.selectedFields
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleField(field) },
                                label = { Text(field.headerLabel, fontSize = 12.sp) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = SoftSkySurface,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = OnEmeraldContainer,
                                    selectedLeadingIconColor = EmeraldGreen
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = CardBorder,
                                    selectedBorderColor = EmeraldSoft
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OptionSwitchRow(
                        title = "Ξεχωριστή στήλη ανά τηλέφωνο",
                        subtitle = "Τηλέφωνο 1, Τηλέφωνο 2… αντί για ένα κελί",
                        checked = options.splitPhonesIntoColumns,
                        onCheckedChange = onSplitPhonesChange
                    )
                    OptionSwitchRow(
                        title = "Μόνο επαφές με τηλέφωνο",
                        subtitle = "Παράλειψη επαφών χωρίς αριθμό",
                        checked = options.onlyWithPhone,
                        onCheckedChange = onOnlyWithPhoneChange
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldGreen,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = CardBorder
            )
        )
    }
}

@Composable
private fun SelectionHeaderBar(
    visibleCount: Int,
    allVisibleSelected: Boolean,
    onSelectAll: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Λίστα επαφών ($visibleCount)",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = if (allVisibleSelected) onClear else onSelectAll,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (allVisibleSelected) "Καθαρισμός" else "Επιλογή όλων",
                color = SkyBlue,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ContactItemCard(
    contact: ContactRecord,
    index: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val avatarColors = AvatarGradients[index % AvatarGradients.size]
    val containerColor = if (selected) Color(0xFFF6FCFA) else CardSurface
    val borderColor = if (selected) EmeraldSoft else CardBorder.copy(alpha = 0.85f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.3.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(avatarColors)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.initials,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.effectiveName,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (contact.phones.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = contact.phones.first(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SkyBlue,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (contact.phones.size > 1) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = SkyBlueContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "+${contact.phones.size - 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                    color = OnSkyBlueContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Χωρίς τηλέφωνο",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary.copy(alpha = 0.7f)
                    )
                }

                val secondaryLine = when {
                    contact.emails.isNotEmpty() && contact.company.isNotBlank() ->
                        "${contact.emails.first()} • ${contact.company}"
                    contact.emails.isNotEmpty() -> contact.emails.first()
                    contact.company.isNotBlank() -> contact.company
                    else -> ""
                }
                if (secondaryLine.isNotBlank()) {
                    Text(
                        text = secondaryLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Checkbox(
                checked = selected,
                onCheckedChange = { onClick() },
                colors = CheckboxDefaults.colors(
                    checkedColor = EmeraldGreen,
                    uncheckedColor = CardBorder,
                    checkmarkColor = Color.White
                )
            )
        }
    }
}

@Composable
private fun EmptyContactsCard(
    hasAnyContacts: Boolean,
    onClearSearch: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (hasAnyContacts) "Δεν βρέθηκαν επαφές με αυτό το φίλτρο" else "Δεν βρέθηκαν αποθηκευμένες επαφές",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            if (hasAnyContacts) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearSearch,
                    border = BorderStroke(1.dp, SkyBlue)
                ) {
                    Text("Καθαρισμός αναζήτησης", color = SkyBlue)
                }
            }
        }
    }
}

@Composable
private fun BottomExportBar(
    selectedCount: Int,
    isExporting: Boolean,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CardSurface.copy(alpha = 0.98f),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(0.95f)) {
                Text(
                    text = "$selectedCount επαφές",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Έτοιμες για .xlsx",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldGreen,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            GradientPrimaryButton(
                text = if (isExporting) "Δημιουργία…" else "Εξαγωγή σε Excel",
                enabled = selectedCount > 0 && !isExporting,
                iconRes = R.drawable.ic_excel,
                onClick = onExportClick,
                modifier = Modifier.weight(1.45f)
            )
        }
    }
}

@Composable
private fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconRes: Int? = null
) {
    val bgBrush = if (enabled) {
        CtaGradient
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFF94A3B8)))
    }

    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExportActionDialog(
    fileName: String,
    selectedCount: Int,
    isExporting: Boolean,
    canUseMediaStoreDownloads: Boolean,
    onFileNameChange: (String) -> Unit,
    onSaveDownloads: () -> Unit,
    onChooseFolder: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isExporting) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Αποθήκευση Excel",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Θα εξαχθούν $selectedCount επαφές σε μορφή .xlsx",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = fileName,
                    onValueChange = onFileNameChange,
                    label = { Text("Όνομα αρχείου") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealBridge,
                        unfocusedBorderColor = CardBorder,
                        focusedLabelColor = TealBridge
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isExporting) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = EmeraldGreen,
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Δημιουργία αρχείου Excel…", color = TextPrimary)
                    }
                } else {
                    if (canUseMediaStoreDownloads) {
                        DialogActionButton(
                            text = "Αποθήκευση στα Downloads",
                            subtitle = "Γρήγορη αποθήκευση με 1 πάτημα",
                            iconRes = R.drawable.ic_download,
                            containerColor = EmeraldGreen,
                            contentColor = Color.White,
                            onClick = onSaveDownloads
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    DialogActionButton(
                        text = "Επιλογή φακέλου…",
                        subtitle = "Διάλεξε Google Drive ή άλλο φάκελο",
                        iconRes = R.drawable.ic_folder,
                        containerColor = SkyBlueContainer,
                        contentColor = OnSkyBlueContainer,
                        onClick = onChooseFolder
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onShare),
                        shape = RoundedCornerShape(16.dp),
                        color = SoftMintSurface,
                        border = BorderStroke(1.dp, EmeraldSoft)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Άμεση κοινοποίηση",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnEmeraldContainer
                                )
                                Text(
                                    text = "Email, WhatsApp, Viber, Drive κ.ά.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldGreen
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Ακύρωση", color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogActionButton(
    text: String,
    subtitle: String,
    iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ExportSuccessDialog(
    result: ExportResultUi,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizeKb = String.format(Locale("el", "GR"), "%.1f KB", result.savedFile.sizeBytes / 1024.0)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, EmeraldSoft)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = EmeraldGreen,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Έτοιμο το Excel!",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = result.savedFile.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SkyBlue,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${result.savedFile.locationLabel} • $sizeKb",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniBadge(
                        text = "${result.summary.rowCount} επαφές",
                        container = EmeraldContainer,
                        content = OnEmeraldContainer
                    )
                    MiniBadge(
                        text = "${result.summary.columnCount} στήλες",
                        container = SkyBlueContainer,
                        content = OnSkyBlueContainer
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SkyBlue)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = SkyBlue,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Κοινοπ.", color = SkyBlue)
                    }

                    Button(
                        onClick = onOpen,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Text("Άνοιγμα")
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = onDismiss) {
                    Text("Τέλος", color = TextSecondary)
                }
            }
        }
    }
}
