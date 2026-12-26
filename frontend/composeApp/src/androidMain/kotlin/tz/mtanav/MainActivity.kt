package tz.mtanav

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MtanavLocale
import tz.mtanav.ui.map.LocationNavigator

object AndroidLocationEvents {
    val permissionGrantedTick = mutableStateOf(0)
}

class MainActivity : ComponentActivity() {

    private val requestLocationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) {
            AndroidLocationEvents.permissionGrantedTick.value += 1
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("mtanav_prefs", MODE_PRIVATE)
        when (prefs.getString("mtanav_lang", null)) {
            "sw" -> MtanavLocale.current = AppLanguage.SW
            "en" -> MtanavLocale.current = AppLanguage.EN
        }
        MtanavLocale.onLanguageChanged = { lang ->
            prefs.edit().putString("mtanav_lang", if (lang == AppLanguage.SW) "sw" else "en").apply()
        }

        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            requestLocationPermission.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }

        val locationNavigator = LocationNavigator(this)
        setContent {
            App(locationNavigator = locationNavigator)
        }
    }
}
