package com.coc.lootsiren.ui.dashboard

import android.app.Activity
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
import com.coc.lootsiren.utils.AppUtils
import com.coc.lootsiren.utils.SirenAudioEngine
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
    var showHelpSheet by remember { mutableStateOf(false) }
    var sirenMode by remember { mutableIntStateOf(1) }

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
                    Toast.makeText(context, "Overlay started! Open Clash of Clans manually.", Toast.LENGTH_LONG).show()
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CoC LOOT SIREN", color = ClashGold, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text("Scanned: $scannedCount Bases • Jackpots: ${logs.size}", color = EmeraldGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(
                    onClick = { showHelpSheet = true },
                    modifier = Modifier.background(ObsidianCard, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.HelpOutline, contentDescription = "Help Guide", tint = ClashGold)
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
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
                        .height(58.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg)
                    Spacer(Modifier.width(8.dp))
                    Text("START LOOT & LAUNCH OVERLAY", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = ObsidianBg)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Quick Presets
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

            // Loot Thresholds Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Trigger Mode: ${if (config.useOrLogic) "ANY (OR)" else "BOTH (AND)"}", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("OR = Any 1 resource hits target", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = config.useOrLogic,
                            onCheckedChange = {
                                scope.launch { prefs.updateTargets(config.minGold, config.minElixir, config.minDark, config.minTrophies, it) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = ClashGold)
                        )
                    }
                }
            }

            // Siren Sound & Alert Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Siren Tone & Alerts", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                        TextButton(onClick = {
                            scope.launch {
                                val tester = SirenAudioEngine(context)
                                tester.startSiren(sirenMode, false)
                                delay(1500)
                                tester.stopSiren()
                            }
                        }) {
                            Text("🔊 Test Siren", color = ClashGold, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(selected = sirenMode == 1, onClick = { sirenMode = 1 }, label = { Text("Police Siren") })
                        FilterChip(selected = sirenMode == 2, onClick = { sirenMode = 2 }, label = { Text("Nuclear") })
                        FilterChip(selected = sirenMode == 0, onClick = { sirenMode = 0 }, label = { Text("Alarm") })
                    }

                    ToggleRow("Voice Announcer (TTS)", "Speaks exact Gold & Elixir amount", config.ttsEnabled) {
                        scope.launch { prefs.updateAlerts(it, config.flashEnabled, config.vibrateEnabled, config.headphoneOnly, config.scanIntervalMs) }
                    }
                    ToggleRow("Camera Flashlight Blink", "Flashes LED torch on jackpot base", config.flashEnabled) {
                        scope.launch { prefs.updateAlerts(config.ttsEnabled, it, config.vibrateEnabled, config.headphoneOnly, config.scanIntervalMs) }
                    }
                    ToggleRow("Headphone-Only Siren", "Plays alarm only when earphones connected", config.headphoneOnly) {
                        scope.launch { prefs.updateAlerts(config.ttsEnabled, config.flashEnabled, config.vibrateEnabled, it, config.scanIntervalMs) }
                    }
                }
            }

            // Recent Jackpot History Log
            if (logs.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recent Jackpot Bases", fontWeight = FontWeight.Bold, color = ClashGold, fontSize = 15.sp)
                        logs.take(5).forEach { log ->
                            Text(
                                "${log.timestamp}  •  G: ${AppUtils.formatCompact(log.gold)} | E: ${AppUtils.formatCompact(log.elixir)} | D: ${AppUtils.formatCompact(log.dark)}",
                                color = TextPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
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
                Text("📖 Quick Setup & Help Guide", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = ClashGold)
                HelpStepCard("1. Start Loot Button", "If Clash of Clans is already open, the floating bubble appears immediately. If closed, the app opens CoC automatically.")
                HelpStepCard("2. Calibrate the Scan Box", "In CoC multiplayer search, tap the floating 🎯 icon -> 'Set Crop Box'. Drag the green box directly over the top-left Gold/Elixir numbers and tap SAVE.")
                HelpStepCard("3. Live HUD Controls", "Tap the floating bubble anytime during attack searching to raise/lower limits by +1L/-1L or pause scanning.")
                HelpStepCard("4. Stop Siren Fast", "When a jackpot base appears, tap the red top banner to silence the alarm immediately.")
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PresetChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ClashGold)
    ) {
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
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
