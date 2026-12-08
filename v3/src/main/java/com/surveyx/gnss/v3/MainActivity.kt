package com.surveyx.gnss.v3
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.view.WindowCompat
import com.surveyx.gnss.v3.core.Appearance
import com.surveyx.gnss.v3.ui.*
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: FoundationViewModel = viewModel()
            val appearance by vm.appearance.collectAsStateWithLifecycle()
            val introSeen by vm.introSeen.collectAsStateWithLifecycle()
            val error by vm.error.collectAsStateWithLifecycle()
            val dark = appearance == Appearance.DARK || (appearance == Appearance.SYSTEM && isSystemInDarkTheme())
            SideEffect {
                WindowCompat.getInsetsController(window,window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            SurveyTheme(appearance) { SurveyShell(appearance,vm.position,vm::setAppearance,!introSeen,vm::finishIntro,error,vm::clearError) }
        }
    }
}
