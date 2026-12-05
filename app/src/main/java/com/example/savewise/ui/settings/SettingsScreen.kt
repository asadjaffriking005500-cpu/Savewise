package com.example.savewise.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.ThemePreference
import com.example.savewise.notifications.NotificationHelper
import com.example.savewise.ui.auth.onGoogleSignInClicked
import com.example.savewise.ui.components.PastelIconTile
import com.example.savewise.ui.components.PkrAmountTextField
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.DateUtils
import com.example.savewise.utils.MoneyFormatter
import com.example.savewise.utils.ReportExporter
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PastelMint
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: SaveWiseUiState,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onUpdateProfile: (fullName: String, salaryPaisa: Long, salaryDay: Int, savingsTargetPaisa: Long, openingBalancePaisa: Long) -> Unit,
    onUpdateNotifications: (budgetAlerts: Boolean, dueReminders: Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onOpenSalary: () -> Unit,
    onOpenBudgets: () -> Unit,
    onLinkGoogleSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val language = state.profile?.language ?: state.preferences.language
    val strings = StringsProvider.get(language)

    var fullName by remember(state.profile?.fullName) { mutableStateOf(state.profile?.fullName.orEmpty()) }
    var salaryInput by remember(state.profile?.monthlySalaryPaisa) {
        mutableStateOf(MoneyFormatter.paisaToInputString(state.profile?.monthlySalaryPaisa ?: 0L))
    }
    var salaryDay by remember(state.profile?.salaryDay) { mutableIntStateOf(state.profile?.salaryDay ?: 1) }
    var targetSavingsInput by remember(state.profile?.monthlySavingsTargetPaisa) {
        mutableStateOf(MoneyFormatter.paisaToInputString(state.profile?.monthlySavingsTargetPaisa ?: 0L))
    }
    var openingBalanceInput by remember(state.profile?.openingBalancePaisa) {
        mutableStateOf(MoneyFormatter.paisaToInputString(state.profile?.openingBalancePaisa ?: 0L))
    }

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) onShowMessage("Notification permission denied in system settings.")
    }

    val monthTransactions = state.transactions.filter { it.monthKey == state.selectedMonthKey }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PastelIconTile(
                    icon = Icons.Filled.Person,
                    containerColor = PastelMint,
                    contentDescription = strings.navSettings,
                    size = 44.dp,
                    cornerRadius = 14.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = fullName.ifBlank { "SaveWise User" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.isGuest) strings.offlineGuestLabel else (state.profile?.email ?: strings.navSettings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Account & Cloud Backup
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Account & Cloud Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (state.isGuest) {
                        Text(
                            text = "Mode: Offline Guest (Room Database). Link a Google account to enable Firestore Cloud Backup & cross-device restore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = onLinkGoogleSuccess,
                                    onAuthError = { onShowMessage(it) },
                                    scope = scope
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("settings_google_link")
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in with Google to Back Up")
                        }
                    } else {
                        Text("Signed in: ${state.profile?.email?.ifBlank { state.ownerScope } ?: state.ownerScope}", style = MaterialTheme.typography.bodySmall)
                        if (state.preferences.lastSyncTimeMillis > 0L) {
                            Text(
                                text = "Last backup: ${DateUtils.formatDateTime(state.preferences.lastSyncTimeMillis)} • ${state.preferences.lastSyncMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onSyncNow,
                            enabled = !state.isSyncing,
                            modifier = Modifier.fillMaxWidth().testTag("settings_sync_now")
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.isSyncing) "Syncing..." else strings.syncNow)
                        }
                    }
                }
            }
        }

        // Language & Theme
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${strings.languageSetting} & Currency (PKR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.EN,
                            onClick = { onSetLanguage(AppLanguage.EN) },
                            label = { Text("English") }
                        )
                        FilterChip(
                            selected = language == AppLanguage.UR_ROMAN,
                            onClick = { onSetLanguage(AppLanguage.UR_ROMAN) },
                            label = { Text("Roman Urdu") }
                        )
                    }
                    Text("Theme Preference", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { theme ->
                            FilterChip(
                                selected = state.preferences.themePreference == theme,
                                onClick = { onSetTheme(theme) },
                                label = { Text(theme.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }
        }

        // Profile & Salary Defaults
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Profile & Salary Defaults", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onOpenSalary) {
                            Icon(Icons.Filled.Payments, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Manage")
                        }
                    }
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; profileError = null },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PkrAmountTextField(
                        value = salaryInput,
                        onValueChange = { salaryInput = it; profileError = null },
                        label = "Monthly Salary (PKR)"
                    )
                    Text("Salary Day: $salaryDay", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = salaryDay.toFloat(),
                        onValueChange = { salaryDay = it.roundToInt().coerceIn(1, 31) },
                        valueRange = 1f..31f,
                        steps = 29
                    )
                    PkrAmountTextField(
                        value = targetSavingsInput,
                        onValueChange = { targetSavingsInput = it; profileError = null },
                        label = "Monthly Savings Target (PKR)"
                    )
                    PkrAmountTextField(
                        value = openingBalanceInput,
                        onValueChange = { openingBalanceInput = it; profileError = null },
                        label = "Opening Cash Balance (PKR)"
                    )
                    if (profileError != null) {
                        Text(
                            text = profileError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseCoral
                        )
                    }
                    Button(
                        onClick = {
                            val sal = if (salaryInput.isBlank()) 0L else MoneyFormatter.parseRupeesToPaisa(salaryInput)
                            val target = if (targetSavingsInput.isBlank()) 0L else MoneyFormatter.parseRupeesToPaisa(targetSavingsInput)
                            val opening = if (openingBalanceInput.isBlank()) 0L else MoneyFormatter.parseRupeesToPaisa(openingBalanceInput)
                            if (fullName.isBlank()) {
                                profileError = "Please enter your name."
                            } else if (sal == null || target == null || opening == null) {
                                profileError = "Enter valid PKR numbers for financial fields."
                            } else {
                                profileError = null
                                onUpdateProfile(fullName.trim(), sal, salaryDay, target, opening)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_save_profile")
                    ) {
                        Text("Save Profile")
                    }
                }
            }
        }

        // Notifications
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Notifications & Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onOpenBudgets) { Text("Budget Rules") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Budget Threshold Alerts")
                        Switch(
                            checked = state.preferences.budgetAlertsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !NotificationHelper.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onUpdateNotifications(enabled, state.preferences.dueRemindersEnabled)
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Udhar Due Reminders")
                        Switch(
                            checked = state.preferences.dueRemindersEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !NotificationHelper.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onUpdateNotifications(state.preferences.budgetAlertsEnabled, enabled)
                            }
                        )
                    }
                }
            }
        }

        // Data Export, Privacy, Logout & Delete
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data & Account Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (monthTransactions.isEmpty()) {
                                    onShowMessage("No transactions recorded in ${DateUtils.monthDisplayName(state.selectedMonthKey)} to export.")
                                } else {
                                    ReportExporter.exportCsvAndShare(context, state.selectedMonthKey, monthTransactions)
                                        .onSuccess { onShowMessage("CSV report ready to share") }
                                        .onFailure { onShowMessage("CSV export failed: ${it.localizedMessage}") }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.exportCsv) }
                        OutlinedButton(
                            onClick = {
                                ReportExporter.exportPdfAndShare(context, state.selectedMonthKey, state.summary, monthTransactions)
                                    .onSuccess { onShowMessage("PDF report ready to share") }
                                    .onFailure { onShowMessage("PDF export failed: ${it.localizedMessage}") }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.exportPdf) }
                    }
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Privacy & Security Information")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("settings_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isGuest) "Switch Account / Exit Guest Mode" else "Logout")
                    }
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral),
                        modifier = Modifier.fillMaxWidth().testTag("settings_delete_account")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Account & Data")
                    }
                }
            }
        }

        // About & Developer Attribution
        item {
            val developerName = stringResource(R.string.developer_name)
            val developerEmail = stringResource(R.string.developer_email)
            val appTagline = stringResource(R.string.app_tagline)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_developer_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PastelIconTile(
                            icon = Icons.Filled.Code,
                            containerColor = PastelLavender,
                            contentDescription = "Developer information",
                            size = 40.dp,
                            cornerRadius = 12.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SaveWise v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = appTagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Developed by $developerName",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pakistan Personal Finance & Smart Savings (PKR • English & Roman Urdu)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = "mailto:$developerEmail".toUri()
                                putExtra(Intent.EXTRA_SUBJECT, "SaveWise Support / Feedback")
                            }
                            runCatching { context.startActivity(mailIntent) }
                                .onFailure { onShowMessage("Contact: $developerEmail") }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_contact_developer")
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(developerEmail)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Data Security") },
            text = {
                Text(
                    "SaveWise stores your ledger offline-first on your device in Room Database. " +
                        "When signed in with Google, your records sync strictly under your own authenticated user path (/users/{yourUid}) protected by zero-trust Firestore Security Rules. " +
                        "AI Savings Coach analyzes only the summary metrics you choose to query via Firebase App Check attestation."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Data?") },
            text = {
                Text("This permanently deletes all local Room records" + (if (!state.isGuest) " and your Cloud Firestore backup" else "") + ". This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral)
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
