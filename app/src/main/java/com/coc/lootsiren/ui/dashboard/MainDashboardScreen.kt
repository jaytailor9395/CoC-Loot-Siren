package com.coc.lootsiren.ui.dashboard

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.coc.lootsiren.data.LootConfig
import com.coc.lootsiren.data.LootHistoryStore
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.service.LootScannerService
import com.coc.lootsiren.ui.about.AboutLegalScreen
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
    var showAboutScreen by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }

    if (showAboutScreen) {
        BackHandler { showAboutScreen = false }
        AboutLegalScreen(
            onBack = { showAboutScreen = false },
            onCheckUpdate = {
                scope.launch {
                    Toast.makeText(context, "Checking for updates...", Toast.LENGTH_SHORT).show()
                    updateInfo = AppUpdater.checkForUpdate()
                }
            }
        )
        updateInfo?.let { info ->
            UpdateAvailableDialog(
                info = info,
                onDismiss = { updateInfo = null },
                onDirectInstall = {
                    AppUpdater.downloadAndInstallDirect(context, info.apkDownloadUrl)
                    updateInfo = null
                },
                onOpenWeb = {
                    AppUpdater.openWebsite(context, info.websiteUrl)
                    updateInfo = null
                }
            )
        }
        return
    }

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
            com.coc.lootsiren.ui.overlay.GlobalHudHolder.showImmediately(context)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) context.startForegroundService(svcIntent) else context.startService(svcIntent)

            val launched = AppUtils.launchCoCOnly(context)
            if (!launched) {
                Toast.makeText(context, "Clash of Clans is not installed! Opening Play Store...", Toast.LENGTH_LONG).show()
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(ClashGold, ClashGoldDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("LOOTSIREN CoC", color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, letterSpacing = 0.6.sp)
                        Text("v${AppUpdater.CURRENT_VERSION} • Tactical Loot Radar", color = ClashGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ObsidianCard)
                            .border(1.dp, ClashGold.copy(alpha = 0.35f), CircleShape)
                            .clickable { showHelpSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Help Guide", tint = ClashGold, modifier = Modifier.size(20.dp))
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (menuExpanded) ClashGold.copy(alpha = 0.22f) else ObsidianCard)
                                .border(1.dp, if (menuExpanded) ClashGold else Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable { menuExpanded = !menuExpanded },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = if (menuExpanded) ClashGold else TextPrimary, modifier = Modifier.size(20.dp))
                        }

                        if (menuExpanded) {
                            PremiumOverflowPopupMenu(
                                onDismiss = { menuExpanded = false },
                                onCheckUpdate = {
                                    menuExpanded = false
                                    scope.launch {
                                        Toast.makeText(context, "Checking for updates...", Toast.LENGTH_SHORT).show()
                                        updateInfo = AppUpdater.checkForUpdate()
                                    }
                                },
                                onOpenWebsite = {
                                    menuExpanded = false
                                    AppUpdater.openWebsite(context)
                                },
                                onSharePreset = {
                                    menuExpanded = false
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("CoC Preset", config.toShareCode()))
                                    Toast.makeText(context, "Copied: ${config.toShareCode()}", Toast.LENGTH_SHORT).show()
                                },
                                onImportPreset = {
                                    menuExpanded = false
                                    showImportDialog = true
                                },
                                onReplayTour = {
                                    menuExpanded = false
                                    scope.launch { prefs.setOnboardingDone(false) }
                                },
                                onAbout = {
                                    menuExpanded = false
                                    showAboutScreen = true
                                }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.96f), ObsidianBg)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (!AppUtils.hasOverlayPermission(context)) {
                            AppUtils.openOverlaySettings(context)
                            return@Button
                        }
                        if (!AppUtils.isCoCInstalled(context)) {
                            Toast.makeText(context, "Clash of Clans not found on device!", Toast.LENGTH_SHORT).show()
                            AppUtils.launchCoCOnly(context)
                            return@Button
                        }
                        projectionLauncher.launch(AppUtils.createFullScreenCaptureIntent(context))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = EmeraldGreen, spotColor = EmeraldGreen),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(EmeraldGreen, Color(0xFF27AE60)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("START LOOT & LAUNCH CLASH OF CLANS", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = ObsidianBg, letterSpacing = 0.4.sp)
                        }
                    }
                }

                PremiumFloatingBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "tabTransition"
        ) { tab ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tab) {
                    0 -> RadarTabContent(config, prefs, onPickCustomAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) })
                    1 -> StatsTabContent(scannedCount, logs, config.thLevel)
                    2 -> ProSettingsTabContent(config, prefs)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    updateInfo?.let { info ->
        UpdateAvailableDialog(
            info = info,
            onDismiss = { updateInfo = null },
            onDirectInstall = {
                AppUpdater.downloadAndInstallDirect(context, info.apkDownloadUrl)
                updateInfo = null
            },
            onOpenWeb = {
                AppUpdater.openWebsite(context, info.websiteUrl)
                updateInfo = null
            }
        )
    }

    if (showImportDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Import Clanmate Preset", color = ClashGold, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    placeholder = { Text("COC#800000#800000#6000#25#0") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val ok = prefs.importShareCode(codeInput)
                            Toast.makeText(context, if (ok) "Preset Applied!" else "Invalid Code", Toast.LENGTH_SHORT).show()
                            if (ok) showImportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClashGold)
                ) { Text("Apply", color = ObsidianBg, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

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
                HelpStepCard("2. Calibrate Green Scan Box", "In CoC attack search, tap the top-center radar pill -> 'Set Crop Box'. Drag & resize the green box over Gold/Elixir numbers and tap SAVE.")
                HelpStepCard("3. Xiaomi / Vivo / Oppo Fix", "Go to Pro Settings -> 'Open App Permissions' -> enable 'Display pop-up windows while running in background'.")
                HelpStepCard("4. In-App & Website Updates", "Tap the top-right ⋮ menu -> 'Check for Updates' to update directly inside the app or from the official release website.")
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun UpdateAvailableDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit,
    onDirectInstall: () -> Unit,
    onOpenWeb: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Text(
                if (info.hasUpdate) "🚀 New Update v${info.latestVersion} Available!" else "✅ Up to Date (v${AppUpdater.CURRENT_VERSION})",
                color = ClashGold,
                fontWeight = FontWeight.Bold
            )
        },
        text = { Text(info.releaseNotes, color = TextPrimary, fontSize = 13.sp) },
        confirmButton = {
            if (info.hasUpdate) {
                Button(
                    onClick = onDirectInstall,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) { Text("Direct Update (In-App)", color = ObsidianBg, fontWeight = FontWeight.Bold) }
            } else {
                TextButton(onClick = onDismiss) { Text("OK", color = ClashGold) }
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenWeb) {
                Text("Download via Website", color = ClashGold)
            }
        }
    )
}

@Composable
private fun PremiumOverflowPopupMenu(
    onDismiss: () -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenWebsite: () -> Unit,
    onSharePreset: () -> Unit,
    onImportPreset: () -> Unit,
    onReplayTour: () -> Unit,
    onAbout: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Popup(
        alignment = Alignment.TopEnd,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f, animationSpec = tween(140))
        ) {
            Surface(
                modifier = Modifier
                    .padding(top = 50.dp, end = 4.dp)
                    .width(268.dp)
                    .shadow(24.dp, RoundedCornerShape(22.dp))
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(ClashGold.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f))),
                        RoundedCornerShape(22.dp)
                    ),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xF8111722)
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        "COMMAND MENU",
                        color = ClashGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    OverflowMenuItemRow(Icons.Default.SystemUpdate, "Check for Updates", "Direct in-app APK updater", EmeraldGreen, onCheckUpdate)
                    OverflowMenuItemRow(Icons.Default.Language, "Open Official Website", "Download from release portal", ClashGold, onOpenWebsite)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(vertical = 4.dp))
                    OverflowMenuItemRow(Icons.Default.Share, "Copy Preset Share Code", "Share loot config with clan", ElixirPurple, onSharePreset)
                    OverflowMenuItemRow(Icons.Default.Download, "Import Preset Code", "Load clanmate loot targets", DarkElixirBlue, onImportPreset)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(vertical = 4.dp))
                    OverflowMenuItemRow(Icons.Default.Slideshow, "Replay App Tour", "View onboarding walkthrough", TextSecondary, onReplayTour)
                    OverflowMenuItemRow(Icons.Default.VerifiedUser, "About & Legal", "App info, developer & policies", ClashGold, onAbout)
                }
            }
        }
    }
}

@Composable
private fun OverflowMenuItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextSecondary, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun PremiumFloatingBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    data class NavTab(val label: String, val icon: ImageVector)
    val tabs = listOf(
        NavTab("Radar", Icons.Default.Radar),
        NavTab("Stats & Logs", Icons.Default.BarChart),
        NavTab("Pro Settings", Icons.Default.Tune)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(28.dp))
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(ClashGold.copy(alpha = 0.45f), Color.White.copy(alpha = 0.1f), ClashGold.copy(alpha = 0.45f))),
                RoundedCornerShape(28.dp)
            ),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xF6121822)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedTab == index
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.03f else 0.97f,
                    animationSpec = tween(200),
                    label = "tabScale"
                )

                Row(
                    modifier = Modifier
                        .weight(if (selected) 1.25f else 1f)
                        .heightIn(min = 44.dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (selected) Brush.horizontalGradient(listOf(ClashGold.copy(alpha = 0.25f), ClashGoldDark.copy(alpha = 0.18f)))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) ClashGold.copy(alpha = 0.65f) else Color.Transparent,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(index) }
                        .padding(vertical = 10.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) ClashGold else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selected) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tab.label,
                            color = ClashGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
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
                onClick = { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🛡️ Enable Anti-Game-Booster Overlay Shield (100% Force On Top)", color = com.coc.lootsiren.ui.theme.EmeraldGreen)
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
