@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.coc.lootsiren.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.coc.lootsiren.ui.theme.*
import com.coc.lootsiren.utils.AppUtils
import kotlinx.coroutines.launch

@Composable
fun OnboardingContainer(onFinishOnboarding: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = ObsidianBg
    ) {
        when (step) {
            0 -> PermissionWizardScreen(onAllGranted = { step = 1 })
            1 -> FeatureTourScreen(onComplete = { step = 2 })
            2 -> LegalConsentScreen(onAgree = onFinishOnboarding)
        }
    }
}

@Composable
fun PermissionWizardScreen(onAllGranted: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var overlayOk by remember { mutableStateOf(AppUtils.hasOverlayPermission(context)) }
    var notifOk by remember { mutableStateOf(AppUtils.hasNotificationPermission(context)) }
    var usageOk by remember { mutableStateOf(AppUtils.hasUsageStatsPermission(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notifOk = it }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                overlayOk = AppUtils.hasOverlayPermission(context)
                notifOk = AppUtils.hasNotificationPermission(context)
                usageOk = AppUtils.hasUsageStatsPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("STEP 1 OF 3", color = ClashGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Required Permissions", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Text(
                "Grant these permissions so the floating HUD and siren work smoothly over Clash of Clans.",
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            PermissionCard(
                title = "Display Over Other Apps",
                desc = "Shows the floating loot bubble, quick controls, and crop box above CoC.",
                icon = Icons.Default.Layers,
                granted = overlayOk,
                onClick = { AppUtils.openOverlaySettings(context) }
            )
            Spacer(Modifier.height(12.dp))
            PermissionCard(
                title = "Notifications & Foreground Alert",
                desc = "Keeps the live loot scanner active without Android killing it.",
                icon = Icons.Default.NotificationsActive,
                granted = notifOk,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
            PermissionCard(
                title = "App Usage Access (Smart Launch)",
                desc = "Detects whether Clash of Clans is already open or needs to be launched.",
                icon = Icons.Default.SportsEsports,
                granted = usageOk,
                onClick = { AppUtils.openUsageStatsSettings(context) }
            )
        }

        Button(
            onClick = onAllGranted,
            enabled = overlayOk && notifOk,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ClashGold)
        ) {
            Text("Continue to App Tour", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ObsidianBg)
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    desc: String,
    icon: ImageVector,
    granted: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (granted) EmeraldGreen else ClashGold.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (granted) EmeraldGreen.copy(0.2f) else ClashGold.copy(0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (granted) EmeraldGreen else ClashGold)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                Text(desc, fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (granted) "GRANTED" else "ALLOW",
                color = if (granted) EmeraldGreen else ClashGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun FeatureTourScreen(onComplete: () -> Unit) {
    data class TourSlide(val title: String, val desc: String, val icon: ImageVector)
    val slides = listOf(
        TourSlide("Live Optical Loot Reader", "Reads Gold, Elixir, Dark Elixir & Trophies directly from your screen using offline AI OCR.", Icons.Default.Visibility),
        TourSlide("Resizable Scan Crop Box", "Drag and resize the neon box over your loot numbers so it fits any notch or screen ratio.", Icons.Default.CropFree),
        TourSlide("Floating Tactical HUD", "Adjust limits (+1L/-1L), pause scanning, or stop sirens right inside Clash of Clans.", Icons.Default.Tune),
        TourSlide("Siren, Voice & Flash Alerts", "Get loud sirens, voice announcements, and flashlight blinks the moment a jackpot base appears.", Icons.Default.Campaign)
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("STEP 2 OF 3 • TOUR", color = ClashGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onComplete) {
                Text("Skip", color = TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val slide = slides[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(ObsidianCard)
                        .border(2.dp, ClashGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(slide.icon, contentDescription = null, tint = ClashGold, modifier = Modifier.size(54.dp))
                }
                Spacer(Modifier.height(28.dp))
                Text(slide.title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(slide.desc, fontSize = 15.sp, color = TextSecondary, textAlign = TextAlign.Center, lineHeight = 22.sp)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.padding(bottom = 20.dp)) {
                repeat(slides.size) { idx ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(if (pagerState.currentPage == idx) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == idx) ClashGold else TextSecondary.copy(0.4f))
                    )
                }
            }
            Button(
                onClick = {
                    if (pagerState.currentPage < slides.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onComplete()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ClashGold)
            ) {
                Text(
                    if (pagerState.currentPage == slides.lastIndex) "Next: Terms & Privacy" else "Next",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = ObsidianBg
                )
            }
        }
    }
}

@Composable
fun LegalConsentScreen(onAgree: () -> Unit) {
    var accepted by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("STEP 3 OF 3", color = ClashGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Terms & Privacy Policy", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Spacer(Modifier.height(14.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("1. 100% Fair Play & Visual OCR Only", fontWeight = FontWeight.Bold, color = ClashGold)
                    Text(
                        "CoC Loot Siren operates strictly as a visual screen-reading assistant. It does NOT modify game files, inject code, automate taps, or interact with Supercell servers.\n",
                        color = TextSecondary, fontSize = 13.sp
                    )
                    Text("2. Zero Data Collection (Offline Privacy)", fontWeight = FontWeight.Bold, color = ClashGold)
                    Text(
                        "All screen frames are processed locally in your device RAM via Google ML Kit and immediately discarded. No screenshots, account credentials, or personal data are uploaded anywhere.\n",
                        color = TextSecondary, fontSize = 13.sp
                    )
                    Text("3. User Responsibility", fontWeight = FontWeight.Bold, color = ClashGold)
                    Text(
                        "This utility is an independent fan-made helper tool and is not affiliated with, endorsed, or sponsored by Supercell.",
                        color = TextSecondary, fontSize = 13.sp
                    )
                }
            }
        }

        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = { accepted = it },
                    colors = CheckboxDefaults.colors(checkedColor = ClashGold)
                )
                Text(
                    "I have read and agree to the Terms & Conditions and Privacy Policy.",
                    color = TextPrimary,
                    fontSize = 13.sp
                )
            }
            Button(
                onClick = onAgree,
                enabled = accepted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
            ) {
                Text("Agree & Enter Dashboard", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ObsidianBg)
            }
        }
    }
}
