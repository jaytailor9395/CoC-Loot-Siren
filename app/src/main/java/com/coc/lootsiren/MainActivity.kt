package com.coc.lootsiren

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.ui.dashboard.MainDashboardScreen
import com.coc.lootsiren.ui.onboarding.OnboardingContainer
import com.coc.lootsiren.ui.theme.CoCLootSirenTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val prefs = PrefsManager(this)

        setContent {
            CoCLootSirenTheme {
                val config by prefs.configFlow.collectAsState(initial = null)
                val scope = rememberCoroutineScope()

                config?.let { current ->
                    if (!current.onboardingDone) {
                        OnboardingContainer(
                            onFinishOnboarding = {
                                scope.launch { prefs.setOnboardingDone(true) }
                            }
                        )
                    } else {
                        MainDashboardScreen(prefs = prefs)
                    }
                }
            }
        }
    }
}
