package com.example

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.data.qr.QrCodeHelper
import com.example.data.qr.QrScanResult
import com.example.nfc.TablicsNfcManager
import com.example.ui.NavTab
import com.example.ui.ScheduleViewModel
import com.example.ui.TablicsApp
import com.example.ui.theme.TablicsTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ScheduleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle intent from notification or widget
        val navToDay = intent?.getIntExtra("EXTRA_NAV_TO_DAY", -1) ?: -1
        if (navToDay in 1..7) {
            viewModel.selectDay(navToDay)
            viewModel.selectTab(NavTab.SCHEDULE)
        }

        // Handle incoming HTTPS App Link from ChatGPT OAuth 2.1 flow
        handleOAuthIntent(intent)

        // Handle NFC Intent if app was launched by tapping an NFC tag
        handleNfcIntent(intent)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val activeSkin by viewModel.currentSkin.collectAsState()

            TablicsTheme(
                themeMode = themeMode,
                activeSkin = activeSkin
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TablicsApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Enable NFC Reader mode whenever app is in foreground to receive schedules on touch
        TablicsNfcManager.enableReaderMode(this) { payload ->
            handleNfcPayload(payload)
        }
    }

    override fun onPause() {
        super.onPause()
        TablicsNfcManager.disableReaderMode(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        com.example.data.billing.RuStoreBillingManager.handleDeeplink(intent)
        handleOAuthIntent(intent)
        handleNfcIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val data = intent.data ?: return
        if (viewModel.handleOAuthAppLink(data)) {
            intent.data = null
        }
    }

    private fun handleNfcIntent(intent: Intent?) {
        val payload = TablicsNfcManager.extractPayloadFromIntent(intent)
        if (!payload.isNullOrBlank()) {
            handleNfcPayload(payload)
        }
    }

    private fun handleNfcPayload(payload: String) {
        when (val result = QrCodeHelper.parseScannedPayload(payload)) {
            is QrScanResult.DirectSchedule -> {
                vibrateSuccess()
                viewModel.setNfcIncomingLessons(result.lessons)
            }
            is QrScanResult.CloudSyncCode -> {
                vibrateSuccess()
                viewModel.downloadFromCloud(result.syncId)
            }
            is QrScanResult.StudentIdCard -> {
                // NFC handler only imports schedules
            }
            is QrScanResult.Error -> {
                // Ignore unrecognized NFC tags
            }
        }
    }

    private fun vibrateSuccess() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 120), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 120), -1)
                )
            }
        } catch (_: Exception) {}
    }
}
