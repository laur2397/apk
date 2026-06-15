package com.research.moneromobile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.research.moneromobile.data.MiningRepository
import com.research.moneromobile.mining.MiningService
import com.research.moneromobile.ui.DashboardScreen

class MainActivity : ComponentActivity() {

    private val notifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* rezultatul nu blocheaza mineritul, doar notificarea */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        requestIgnoreBatteryOptimizations()

        setContent {
            androidx.compose.material3.MaterialTheme {
                DashboardScreen(
                    onStart = { config ->
                        MiningRepository.updateConfig(config)
                        val intent = Intent(this, MiningService::class.java).apply {
                            action = MiningService.ACTION_START
                        }
                        ContextCompat.startForegroundService(this, intent)
                    },
                    onStop = {
                        val intent = Intent(this, MiningService::class.java).apply {
                            action = MiningService.ACTION_STOP
                        }
                        startService(intent)
                    }
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /**
     * Cere scutirea de la optimizarea bateriei, ca sistemul sa nu opreasca
     * serviciul de minerit cand aplicatia ruleaza in fundal cu ecranul stins.
     */
    private fun requestIgnoreBatteryOptimizations() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            try {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:$packageName"))
                )
            } catch (_: Exception) {
                // Pe unele dispozitive dialogul nu este disponibil; se poate face manual din Setări.
            }
        }
    }
}
