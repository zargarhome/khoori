package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.SyncStatus
import com.example.data.prefs.UserSettings
import com.example.data.sync.CpanelPingResult
import com.example.data.sync.CpanelStorageBackendStats
import com.example.data.sync.CpanelStorageStatusResult
import com.example.data.sync.storageModeLabelFa
import com.example.ui.theme.SuccessJade
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WEEK_DAYS = listOf(6 to "ش", 0 to "ی", 1 to "د", 2 to "س", 3 to "چ", 4 to "پ", 5 to "ج")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    syncStatus: SyncStatus,
    isSyncing: Boolean,
    cpanelPingInfo: CpanelPingResult?,
    cpanelServerStatus: CpanelStorageStatusResult?,
    onBack: () -> Unit,
    onUpdateReminder: (Boolean, Int, Int, Int, String) -> Unit,
    onSendTestNotification: () -> Unit,
    onUpdateDarkTheme: (Int) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onSaveCpanel: (String, String, String, Boolean, String) -> Unit,
    onUpdateStorageMode: (String) -> Unit,
    onTestCpanel: (String, String) -> Unit,
    onAuthCpanel: (String, String, String, Boolean, String) -> Unit,
    onPushSync: () -> Unit,
    onPullSync: () -> Unit,
    onFetchServerStatus: (String, String) -> Unit,
    onSetServerStorageMode: (String, String, String) -> Unit,
    onMigrateServerStorage: (String, String, String) -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportJson: (Uri) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onImportCsv: (Uri) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onRemoveDuplicates: () -> Unit,
    onResetSeed: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showGuideDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showStorageAdmin by remember { mutableStateOf(false) }

    var reminderHour by remember(settings.reminderHour) { mutableIntStateOf(settings.reminderHour) }
    var reminderMinute by remember(settings.reminderMinute) { mutableIntStateOf(settings.reminderMinute) }
    var dailyCount by remember(settings.reminderDailyCount) { mutableIntStateOf(settings.reminderDailyCount) }
    var selectedDays by remember(settings.reminderDaysCsv) {
        mutableStateOf(settings.reminderDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet())
    }

    var cpanelUrl by remember(settings.cpanelBaseUrl) { mutableStateOf(settings.cpanelBaseUrl) }
    var cpanelEmail by remember(settings.cpanelEmail) { mutableStateOf(settings.cpanelEmail) }
    var cpanelPassword by remember { mutableStateOf("") }
    var cpanelToken by remember(settings.cpanelApiToken) { mutableStateOf(settings.cpanelApiToken) }
    var autoSync by remember(settings.autoSyncOnLaunch) { mutableStateOf(settings.autoSyncOnLaunch) }
    var storageMode by remember(settings.cpanelStorageMode) { mutableStateOf(settings.cpanelStorageMode) }
    // Strictly in-memory admin key; never persisted or logged.
    var adminKey by remember { mutableStateOf("") }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateReminder(true, reminderHour, reminderMinute, dailyCount, selectedDays.sorted().joinToString(","))
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportJson(uri)
    }
    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportJson(uri)
    }
    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportCsv(uri)
    }
    val importCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportCsv(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنظیمات و همگام‌سازی", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(onClick = { showGuideDialog = true }) {
                        Icon(Icons.Filled.HelpOutline, contentDescription = "راهنمای نصب و استفاده")
                    }
                },
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Admin Panel Shortcut
            item {
                Surface(
                    onClick = onOpenAdminPanel,
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_admin"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("پنل مدیریت محتوا و صف تأیید", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("مدیریت واژگان، داستان‌ها، گرامر و ورود CSV/JSON", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // cPanel Shared Hosting Cloud Sync Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (syncStatus.isCloudConnected) SuccessJade else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (syncStatus.isCloudConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = if (syncStatus.isCloudConnected) SuccessJade else MaterialTheme.colorScheme.secondary,
                                )
                                Text("همگام‌سازی هاست اشتراکی cPanel", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            if (isSyncing) CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp), strokeWidth = 2.dp)
                        }

                        Text(syncStatus.statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (syncStatus.lastCloudSyncAt != null) {
                            val fmt = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(syncStatus.lastCloudSyncAt))
                            Text("آخرین همگام‌سازی ابری: $fmt", style = MaterialTheme.typography.labelSmall, color = SuccessJade)
                        }

                        OutlinedTextField(
                            value = cpanelUrl,
                            onValueChange = { cpanelUrl = it },
                            label = { Text("آدرس HTTPS سرور (مثال: https://example.ir/api)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("cpanel_url_input"),
                        )
                        OutlinedTextField(
                            value = cpanelEmail,
                            onValueChange = { cpanelEmail = it },
                            label = { Text("ایمیل حساب کاربری") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("cpanel_email_input"),
                        )
                        OutlinedTextField(
                            value = cpanelPassword,
                            onValueChange = { cpanelPassword = it },
                            label = { Text("رمز عبور (برای ورود یا ثبت‌نام)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onTestCpanel(cpanelUrl, storageMode) },
                                modifier = Modifier.weight(1f).testTag("cpanel_test_btn"),
                            ) { Text("آزمایش اتصال") }
                            Button(
                                onClick = { onAuthCpanel(cpanelUrl, cpanelEmail, cpanelPassword, false, storageMode) },
                                modifier = Modifier.weight(1f).testTag("cpanel_login_btn"),
                            ) { Text("ورود") }
                            OutlinedButton(
                                onClick = { onAuthCpanel(cpanelUrl, cpanelEmail, cpanelPassword, true, storageMode) },
                                modifier = Modifier.weight(1f).testTag("cpanel_register_btn"),
                            ) { Text("ثبت‌نام") }
                        }

                        HorizontalDivider()

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("حالت ذخیره‌سازی سرور (MySQL یا بدون دیتابیس)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                "auto" to "خودکار",
                                "mysql" to "دیتابیس MySQL",
                                "file" to "فایل JSON",
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = storageMode == mode,
                                    onClick = {
                                        storageMode = mode
                                        onUpdateStorageMode(mode)
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("cpanel_mode_$mode"),
                                )
                            }
                        }

                        if (cpanelPingInfo != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("cpanel_ping_summary"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        "حالت فعال سرور: ${storageModeLabelFa(cpanelPingInfo.activeMode)} (تنظیم سرور: ${storageModeLabelFa(cpanelPingInfo.configuredMode)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "MySQL: ${if (cpanelPingInfo.mysqlAvailable) "در دسترس" else "غیرفعال"}  •  فایل JSON: ${if (cpanelPingInfo.fileStorageWritable) "قابل نوشتن" else "غیرقابل دسترس"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    val policyNote = when {
                                        cpanelPingInfo.modeLocked -> "تغییر حالت از راه دور توسط سرور قفل شده است."
                                        cpanelPingInfo.allowClientModeSwitch -> "انتخاب حالت توسط کاربر مجاز است."
                                        else -> "حالت پیش‌فرض سرور اعمال می‌شود."
                                    }
                                    Text(
                                        policyNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cpanelPingInfo.modeLocked) MaterialTheme.colorScheme.secondary else SuccessJade,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("همگام‌سازی خودکار هنگام باز شدن برنامه", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = autoSync,
                                onCheckedChange = {
                                    autoSync = it
                                    onSaveCpanel(cpanelUrl, cpanelEmail, cpanelToken, it, storageMode)
                                },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onPushSync,
                                enabled = syncStatus.isCloudConnected && !isSyncing,
                                modifier = Modifier.weight(1f).testTag("cpanel_push_btn"),
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ارسال (${syncStatus.pendingChangesCount})")
                            }
                            OutlinedButton(
                                onClick = onPullSync,
                                enabled = syncStatus.isCloudConnected && !isSyncing,
                                modifier = Modifier.weight(1f).testTag("cpanel_pull_btn"),
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("دریافت از سرور")
                            }
                        }

                        HorizontalDivider()

                        Surface(
                            onClick = { showStorageAdmin = !showStorageAdmin },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().testTag("cpanel_admin_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        "مدیریت سرور و انتقال داده (File ↔ MySQL)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Icon(
                                    imageVector = if (showStorageAdmin) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (showStorageAdmin) "بستن مدیریت سرور" else "باز کردن مدیریت سرور",
                                )
                            }
                        }

                        if (showStorageAdmin) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = adminKey,
                                    onValueChange = { adminKey = it },
                                    label = { Text("کلید مدیریت سرور (فقط در حافظه موقت)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("cpanel_admin_key_input"),
                                )
                                OutlinedButton(
                                    onClick = { onFetchServerStatus(cpanelUrl, adminKey) },
                                    enabled = cpanelUrl.isNotBlank() && adminKey.isNotBlank() && !isSyncing,
                                    modifier = Modifier.fillMaxWidth().testTag("cpanel_admin_status_btn"),
                                ) {
                                    Icon(Icons.Filled.Storage, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بررسی آمار سرور")
                                }

                                if (cpanelServerStatus != null) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth().testTag("cpanel_admin_stats_card"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                "حالت ثبت‌شده روی سرور: ${storageModeLabelFa(cpanelServerStatus.configuredMode)} (فعال: ${storageModeLabelFa(cpanelServerStatus.activeMode)})",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            BackendStatsRow("MySQL", cpanelServerStatus.mysqlAvailable, cpanelServerStatus.mysqlStats)
                                            BackendStatsRow("فایل JSON", cpanelServerStatus.fileStorageWritable, cpanelServerStatus.fileStats)
                                            if (cpanelServerStatus.modeLocked) {
                                                Text(
                                                    "حالت ذخیره‌سازی در فایل config.php سرور قفل شده است.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                    }
                                }

                                Text("تغییر دائم حالت ذخیره‌سازی سرور:", style = MaterialTheme.typography.labelMedium)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    listOf(
                                        "auto" to "خودکار",
                                        "mysql" to "MySQL",
                                        "file" to "فایل JSON",
                                    ).forEach { (mode, label) ->
                                        val isCurrentServerMode = cpanelServerStatus?.configuredMode == mode
                                        FilterChip(
                                            selected = isCurrentServerMode,
                                            enabled = cpanelUrl.isNotBlank() && adminKey.isNotBlank() && !isSyncing && cpanelServerStatus?.modeLocked != true,
                                            onClick = { onSetServerStorageMode(cpanelUrl, adminKey, mode) },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("cpanel_server_mode_$mode"),
                                        )
                                    }
                                }

                                Text("انتقال داده بین فایل JSON و دیتابیس MySQL:", style = MaterialTheme.typography.labelMedium)
                                val canMigrate = cpanelUrl.isNotBlank() &&
                                    adminKey.isNotBlank() &&
                                    !isSyncing &&
                                    (cpanelServerStatus?.mysqlAvailable ?: cpanelPingInfo?.mysqlAvailable ?: false) &&
                                    (cpanelServerStatus?.fileStorageWritable ?: cpanelPingInfo?.fileStorageWritable ?: false)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onMigrateServerStorage(cpanelUrl, adminKey, "file_to_mysql") },
                                        enabled = canMigrate,
                                        modifier = Modifier.weight(1f).testTag("cpanel_migrate_file_to_mysql"),
                                    ) { Text("از فایل به MySQL") }
                                    OutlinedButton(
                                        onClick = { onMigrateServerStorage(cpanelUrl, adminKey, "mysql_to_file") },
                                        enabled = canMigrate,
                                        modifier = Modifier.weight(1f).testTag("cpanel_migrate_mysql_to_file"),
                                    ) { Text("از MySQL به فایل") }
                                }
                            }
                        }
                    }
                }
            }

            // Smart Offline Notifications Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("یادآور هوشمند آفلاین", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Switch(
                                checked = settings.reminderEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateReminder(enabled, reminderHour, reminderMinute, dailyCount, selectedDays.sorted().joinToString(","))
                                    }
                                },
                                modifier = Modifier.testTag("reminder_switch"),
                            )
                        }

                        Text("ساعت شروع: %02d:%02d".format(reminderHour, reminderMinute), style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = reminderHour.toFloat(),
                            onValueChange = { reminderHour = it.toInt() },
                            valueRange = 6f..22f,
                            steps = 15,
                        )

                        Text("تعداد یادآور در روز:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3).forEach { cnt ->
                                FilterChip(
                                    selected = dailyCount == cnt,
                                    onClick = { dailyCount = cnt },
                                    label = { Text("$cnt بار") },
                                )
                            }
                        }

                        Text("روزهای هفته:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WEEK_DAYS.forEach { (idx, lbl) ->
                                val isOn = idx in selectedDays
                                FilterChip(
                                    selected = isOn,
                                    onClick = {
                                        selectedDays = if (isOn && selectedDays.size > 1) selectedDays - idx else selectedDays + idx
                                    },
                                    label = { Text(lbl) },
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateReminder(true, reminderHour, reminderMinute, dailyCount, selectedDays.sorted().joinToString(","))
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("ذخیره برنامه یادآور") }
                            OutlinedButton(onClick = onSendTestNotification) { Text("آزمایش") }
                        }
                    }
                }
            }

            // Theme & Daily Goal
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ظاهر و هدف روزانه", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "سیستم", 1 to "روشن", 2 to "تاریک").forEach { (mode, label) ->
                                FilterChip(
                                    selected = settings.darkThemeOverride == mode,
                                    onClick = { onUpdateDarkTheme(mode) },
                                    label = { Text(label) },
                                )
                            }
                        }
                        Text("هدف روزانه فلش‌کارت: ${settings.dailyGoalCards} کارت", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.dailyGoalCards.toFloat(),
                            onValueChange = { onUpdateDailyGoal(it.toInt()) },
                            valueRange = 5f..40f,
                            steps = 6,
                        )
                    }
                }
            }

            // Local JSON / CSV Backup
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("پشتیبان‌گیری محلی (JSON / CSV)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { exportJsonLauncher.launch("khori_backup.json") }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ذخیره JSON")
                            }
                            OutlinedButton(onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بازیابی JSON")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { exportCsvLauncher.launch("khori_words.csv") }, modifier = Modifier.weight(1f)) {
                                Text("خروجی اکسل CSV")
                            }
                            OutlinedButton(onClick = { importCsvLauncher.launch(arrayOf("text/*", "application/csv")) }, modifier = Modifier.weight(1f)) {
                                Text("ورود CSV")
                            }
                        }
                        TextButton(
                            onClick = onRemoveDuplicates,
                            modifier = Modifier.testTag("settings_remove_duplicates_btn"),
                        ) {
                            Icon(Icons.Filled.CleaningServices, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("پاک‌سازی کلمات تکراری دیتابیس")
                        }
                        TextButton(onClick = { showResetConfirm = true }) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازگردانی به واژه‌نامه اصلی کتاب")
                        }
                    }
                }
            }
        }
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text("راهنمای نصب و استفاده خوری‌آموز") },
            text = {
                Text(
                    "۱. اپلیکیشن به‌صورت ۱۰۰٪ آفلاین کار می‌کند و همه واژگان از کتاب «واژه‌نامه خوری» بهرام فره‌وشی استخراج شده‌اند.\n\n" +
                        "۲. برای همگام‌سازی بین چند دستگاه روی هاست اشتراکی cPanel، سرور به‌صورت دوحالته از هر دو روش دیتابیس MySQL و فایل‌های JSON بدون نیاز به دیتابیس پشتیبانی می‌کند. فایل‌های پوشه cpanel_backend (شامل api.php، config.example.php و .htaccess) را طبق README_CPANEL.md روی هاست آپلود کنید و حالت دلخواه (خودکار / MySQL / فایل) را در همین صفحه انتخاب نمایید.\n\n" +
                        "۳. برای داشتن صدای اصیل گویشور خوری، فایل‌های MP3/WAV/M4A خود را در «استودیو صدا» وارد کرده و به‌عنوان مرجع علامت بزنید."
                )
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) { Text("متوجه شدم") }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("بازگردانی داده‌ها") },
            text = { Text("آیا مطمئن هستید که واژه‌نامه به داده‌های اصلی کتاب بازگردانده شود؟") },
            confirmButton = {
                TextButton(onClick = { showResetConfirm = false; onResetSeed() }) {
                    Text("بله", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun BackendStatsRow(
    title: String,
    available: Boolean,
    stats: CpanelStorageBackendStats?,
) {
    val detail = when {
        !available -> "غیرفعال / غیرقابل دسترس"
        stats == null -> "در دسترس"
        else -> {
            val kb = "%.1f".format(Locale.US, stats.sizeBytes / 1024.0)
            "${stats.users} کاربر · ${stats.snapshots} نسخه · $kb KB"
        }
    }
    Text(
        text = "$title: $detail",
        style = MaterialTheme.typography.labelSmall,
        color = if (available) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
    )
}
