package com.surveyx.gnss.v3
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
            val gnss by vm.gnssState.collectAsStateWithLifecycle()
            val bluetoothPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if(granted) vm.receiver.paired() else vm.bluetoothDenied() }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
                if(result[Manifest.permission.ACCESS_FINE_LOCATION]==true) vm.startGnss() else vm.permissionDenied()
            }
            DisposableEffect(vm) {
                val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_STOP) vm.stopGnss() }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer); vm.stopGnss() }
            }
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
            SurveyTheme(appearance) { SurveyShell(appearance,gnss.position,vm::setAppearance,!introSeen,vm::finishIntro,error,vm::clearError,gnss,
                onStartGnss={
                    if(ContextCompat.checkSelfPermission(this@MainActivity,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED) vm.startGnss()
                    else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
                },onStopGnss=vm::stopGnss,collection=vm.collection,receiver=vm.receiver,onPrepareReceiver=vm::prepareReceiver,onPaired={ if(vm.receiver.permitted()) vm.receiver.paired() else bluetoothPermission.launch(Manifest.permission.BLUETOOTH_CONNECT) }) }
        }
    }
}
