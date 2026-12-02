package com.mamm.mammapps

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.mamm.mammapps.data.di.IsTVQualifier
import com.mamm.mammapps.navigation.AppNavigation
import com.mamm.mammapps.ui.component.DeviceProvider
import com.mamm.mammapps.ui.theme.MammAppsTheme
import com.mamm.mammapps.util.isTablet
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject


@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    @IsTVQualifier
    @JvmField
    var isTV: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val splashScreen = installSplashScreen()

        val isDeviceTablet = isTablet()

        // Establecer la orientación deseada
        // - Móvil: Solo retrato (portrait).
        // - Tablet: Rotación libre según el sensor.
        requestedOrientation = if (isDeviceTablet || isTV) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        // Todos los flavors usan tema oscuro: iconos de las barras del sistema siempre claros
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MammAppsTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DeviceProvider(isTV = isTV) {
                        AppNavigation()
                    }
                }
            }
        }
    }
}

