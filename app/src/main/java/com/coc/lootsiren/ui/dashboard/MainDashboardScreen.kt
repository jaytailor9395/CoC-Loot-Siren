package com.coc.lootsiren.ui.dashboard

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.lootsiren.data.LootConfig
import com.coc.lootsiren.data.LootHistoryStore
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.service.LootScannerService
import com.coc.lootsiren.ui.theme.*
import com.coc.lootsiren.utils.AppUpdater
import com.coc.lootsiren.utils.AppUtils
import com.coc.lootsiren.utils.SirenAudioEngine
import com.coc.lootsiren.utils.UpdateInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(prefs: PrefsManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config by prefs.configFlow.collectAsState(initial = LootConfig())
    val logs by LootHistoryStore.logs.collectAsState()
    val scannedCount by LootHistoryStore.basesScanned.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            scope.launch {
                prefs.setCustomSiren(uri.toString())
                prefs.updateAlerts(3, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly)
            }
            Toast.makeText(context, "Custom MP3 Siren Selected!", Toast.LENGTH_SHORT).show()
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val svcIntent = Intent(context, LootScannerService::class.java).apply {
                action = LootScannerService.ACTION_START
                putExtra(LootScannerService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(LootScannerService.EXTRA_DATA, result.data)
            }
            context.startForegroundService(svcIntent)

            if (!AppUtils.isCoCRunningForeground(context)) {
                val launched = AppUtils.launchCoCIfInstalled(context)
                if (!launched) {
                    Toast.makeText(context, "Overlay active! Open Clash of Clans manually.", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            Toast.makeText(context, "Screen Capture permission required.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = ObsidianBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CoC LOOT SIREN", color = ClashGold, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text("v${AppUpdater.CURRENT_VERSION} • Pro Optical HUD", color = TextSecondary, fontSize = 11.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showHelpSheet = true }) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Help", tint = ClashGold)
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = TextPrimary)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(ObsidianCard)
                        ) {
                            DropdownMenuItem(
                                text = { Text("🔄 Check for Updates", color = TextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    scope.launch {
                                        Toast.makeText(context, "Checking for updates...", Toast.LENGTH_SHORT).show()
                                        updateInfo = AppUpdater.checkForUpdate()
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🌐 Open Official Website", color = TextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    AppUpdater.openWebsite(context)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📤 Copy Preset Share Code", color = TextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("CoC Preset", config.toShareCode()))
                                    Toast.makeText(context, "Copied: ${config.toShareCode()}", Toast.LENGTH_SHORT).show()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📥 Import Preset Code", color = TextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    showImportDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🎬 Replay App Tour", color = TextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    scope.launch { prefs.setOnboardingDone(false) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("ℹ️ About & Legal", color = TextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    showAboutDialog = true
                                }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.background(ObsidianBg)) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Button(
                        onClick = {
                            if (!AppUtils.hasOverlayPermission(context)) {
                                AppUtils.openOverlaySettings(context)
                                return@Button
                            }
                            val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                            projectionLauncher.launch(mpm.createScreenCaptureIntent())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg)
                        Spacer(Modifier.width(8.dp))
                        Text("START LOOT & LAUNCH OVERLAY", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = ObsidianBg)
                    }
                }
                NavigationBar(containerColor = ObsidianSurface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Radar, contentDescription = "Radar") },
                        label = { Text("Radar") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.BarChart, contentDescription = "Stats") },
                        label = { Text("Stats & Logs") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Tune, contentDescription = "Pro Settings") },
                        label = { Text("Pro Settings") }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> RadarTabContent(config, prefs, onPickCustomAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) })
                1 -> StatsTabContent(scannedCount, logs, config.thLevel)
                2 -> ProSettingsTabContent(config, prefs)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // DUAL UPDATER DIALOG (In-App Direct Download + Website Download)
    updateInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { updateInfo = null },
            containerColor = ObsidianCard,
            title = {
                Text(
                    if (info.hasUpdate) "🚀 New Update v${info.latestVersion} Available!" else "✅ Up to Date (v${AppUpdater.CURRENT_VERSION})",
                    color = ClashGold,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(info.releaseNotes, color = TextPrimary, fontSize = 13.sp)
            },
            confirmButton = {
                if (info.hasUpdate) {
                    Button(
                        onClick = {
                            AppUpdater.downloadAndInstallDirect(context, info.apkDownloadUrl)
                            updateInfo = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Text("Direct Update (In-App)", color = ObsidianBg, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(onClick = { updateInfo = null }) { Text("OK", color = ClashGold) }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppUpdater.openWebsite(context, info.websiteUrl)
                    updateInfo = null
                }) {
                    Text("Download via Website", color = ClashGold)
                }
            }
        )
    }

    // PRESET IMPORT DIALOG
    if (showImportDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Import Clanmate Preset", color = ClashGold) },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    placeholder = { Text("COC#800000#800000#6000#25#0") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val ok = prefs.importShareCode(codeInput)
                        Toast.makeText(context, if (ok) "Preset Applied!" else "Invalid Code", Toast.LENGTH_SHORT).show()
                        if (ok) showImportDialog = false
                    }
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    // ABOUT DIALOG
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = ObsidianCard,
            title = { Text("CoC Loot Siren v${AppUpdater.CURRENT_VERSION}", color = ClashGold) },
            text = {
                Text(
                    "100% Fair-Play Visual OCR Radar for Clash of Clans.\n• Zero game file modification\n• Offline on-device ML Kit recognition\n• Developed by jaytailor9395",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close", color = ClashGold) }
            }
        )
    }

    // HELP BOTTOM SHEET
    if (showHelpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHelpSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("📖 Pro Setup & Troubleshooting Guide", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = ClashGold)
                HelpStepCard("1. Quick Tile Shortcut (Inside Game)", "Pull down your Android notification control panel -> tap Edit -> drag 'CoC Loot HUD' to the top. Tap it anytime inside CoC to show/hide overlay!")
                HelpStepCard("2. Calibrate Green Scan Box", "In CoC attack search, tap 🎯 -> 'Set Crop Box'. Drag & resize the green box over Gold/Elixir numbers and tap SAVE.")
                HelpStepCard("3. Xiaomi / Vivo / Oppo Fix", "Go to Pro Settings -> 'OEM Pop-up Permission' -> enable 'Display pop-up windows while running in background'.")
                HelpStepCard("4. In-App & Website Updates", "Tap the top-right ⋮ menu -> 'Check for Updates' to update directly inside the app or from the official release website.")
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RadarTabContent(config: LootConfig, prefs: PrefsManager, onPickCustomAudio: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        PresetChip("Farming (8L+)", Modifier.weight(1f)) {
            scope.launch { prefs.updateTargets(800000, 800000, 5000, 20, false) }
        }
        PresetChip("Mega (12L+)", Modifier.weight(1f)) {
            scope.launch { prefs.updateTargets(1200000, 1200000, 8000, 25, false) }
        }
        PresetChip("Dark Rush", Modifier.weight(1f)) {
            scope.launch { prefs.updateTargets(400000, 400000, 10000, 15, true) }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Minimum Loot Thresholds", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
            LootSliderItem("Min Gold", config.minGold, 100000..2000000, ClashGold) {
                scope.launch { prefs.updateTargets(it, config.minElixir, config.minDark, config.minTrophies, config.useOrLogic) }
            }
            LootSliderItem("Min Elixir", config.minElixir, 100000..2000000, ElixirPurple) {
                scope.launch { prefs.updateTargets(config.minGold, it, config.minDark, config.minTrophies, config.useOrLogic) }
            }
            LootSliderItem("Min Dark Elixir", config.minDark, 1000..20000, DarkElixirBlue) {
                scope.launch { prefs.updateTargets(config.minGold, config.minElixir, it, config.minTrophies, config.useOrLogic) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Trigger Mode: ${if (config.useOrLogic) "ANY (OR)" else "BOTH (AND)"}", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("OR = Any 1 resource hits target", color = TextSecondary, fontSize = 11.sp)
                }
                Switch(
                    checked = config.useOrLogic,
                    onCheckedChange = { scope.launch { prefs.updateTargets(config.minGold, config.minElixir, config.minDark, config.minTrophies, it) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = ClashGold)
                )
            }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Siren Tone & Alerts", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                TextButton(onClick = {
                    scope.launch {
                        val tester = SirenAudioEngine(context)
                        tester.startSiren(config.sirenMode, false, config.customSirenUri)
                        delay(1500)
                        tester.stopSiren()
                    }
                }) { Text("🔊 Test", color = ClashGold, fontWeight = FontWeight.Bold) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = config.sirenMode == 1, onClick = {
                    scope.launch { prefs.updateAlerts(1, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
                }, label = { Text("Police", fontSize = 12.sp) })
                FilterChip(selected = config.sirenMode == 2, onClick = {
                    scope.launch { prefs.updateAlerts(2, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
                }, label = { Text("Nuclear", fontSize = 12.sp) })
                FilterChip(selected = config.sirenMode == 3, onClick = onPickCustomAudio, label = {
                    Text(if (config.customSirenUri.isNotBlank()) "MP3 ✓" else "Pick MP3", fontSize = 12.sp)
                })
            }

            ToggleRow("Voice Announcer (TTS)", "Speaks Gold & Elixir numbers", config.ttsEnabled) {
                scope.launch { prefs.updateAlerts(config.sirenMode, it, config.flashEnabled, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
            }
            ToggleRow("Camera Flashlight Blink", "Flashes LED torch on jackpot", config.flashEnabled) {
                scope.launch { prefs.updateAlerts(config.sirenMode, config.ttsEnabled, it, config.vibrateEnabled, config.vibePattern, config.headphoneOnly) }
            }
            ToggleRow("Headphone-Only Mode", "Plays alarm only in earphones", config.headphoneOnly) {
                scope.launch { prefs.updateAlerts(config.sirenMode, config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, config.vibePattern, it) }
            }
        }
    }
}

@Composable
private fun StatsTabContent(scannedCount: Int, logs: List<com.coc.lootsiren.data.LootLogEntry>, thLevel: Int) {
    val goldSpent = scannedCount * AppUtils.searchCostForTH(thLevel)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatBox("Bases Scanned", scannedCount.toString(), ClashGold, Modifier.weight(1f))
        StatBox("Jackpots Found", logs.size.toString(), EmeraldGreen, Modifier.weight(1f))
        StatBox("Search Gold", AppUtils.formatCompact(goldSpent), ElixirPurple, Modifier.weight(1f))
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Jackpot History Log", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                TextButton(onClick = { LootHistoryStore.resetSession() }) { Text("Reset", color = AlertRed) }
            }
            if (logs.isEmpty()) {
                Text("No jackpot bases recorded in this session yet.", color = TextSecondary, fontSize = 13.sp)
            } else {
                logs.forEach { log ->
                    Text(
                        "${log.timestamp}  •  G: ${AppUtils.formatCompact(log.gold)} | E: ${AppUtils.formatCompact(log.elixir)} | D: ${AppUtils.formatCompact(log.dark)}",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ProSettingsTabContent(config: LootConfig, prefs: PrefsManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Device & Background Guards", fontWeight = FontWeight.Bold, color = ClashGold, fontSize = 16.sp)

            OutlinedButton(
                onClick = { AppUtils.requestIgnoreBatteryOptimization(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (AppUtils.isBatteryOptimizedIgnored(context)) "✅ Battery Optimization Whitelisted" else "⚡ Allow Unrestricted Background Battery",
                    color = TextPrimary
                )
            }

            OutlinedButton(
                onClick = { AppUtils.openAppDetailsSettings(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📱 Open App Permissions (Xiaomi/Vivo Pop-up)", color = TextPrimary)
            }

            OutlinedButton(
                onClick = {
                    scope.launch { prefs.resetCropDefault() }
                    Toast.makeText(context, "Crop Box Reset to Default!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🎯 Reset Crop Box Coordinates", color = ClashGold)
            }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Automation & HUD Tuning", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)

            Text("Town Hall Level (Search Cost): TH ${config.thLevel}", color = TextSecondary, fontSize = 13.sp)
            Slider(
                value = config.thLevel.toFloat(),
                onValueChange = { scope.launch { prefs.updateProSettings(config.scanIntervalMs, it.toInt(), config.autoScreenshot, config.afkTimeoutMin, config.bubbleAlpha) } },
                valueRange = 8f..17f
            )

            Text("Floating Bubble Opacity: ${(config.bubbleAlpha * 100).toInt()}%", color = TextSecondary, fontSize = 13.sp)
            Slider(
                value = config.bubbleAlpha,
                onValueChange = { scope.launch { prefs.updateProSettings(config.scanIntervalMs, config.thLevel, config.autoScreenshot, config.afkTimeoutMin, it) } },
                valueRange = 0.25f..1.0f
            )

            ToggleRow("Auto-Screenshot on Jackpot", "Saves base photo in Pictures/CoCLootSiren", config.autoScreenshot) {
                scope.launch { prefs.updateProSettings(config.scanIntervalMs, config.thLevel, it, config.afkTimeoutMin, config.bubbleAlpha) }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = ObsidianCard), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(label, color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PresetChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = ClashGold)) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LootSliderItem(title: String, value: Int, range: IntRange, accent: Color, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = TextSecondary, fontSize = 13.sp)
            Text(AppUtils.formatCompact(value), color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange((it.toInt() / 50000) * 50000) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(sub, color = TextSecondary, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChecked, colors = SwitchDefaults.colors(checkedThumbColor = ClashGold))
    }
}

@Composable
private fun HelpStepCard(title: String, desc: String) {
    Card(colors = CardDefaults.cardColors(containerColor = ObsidianCard), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = EmeraldGreen, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(desc, color = TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}
