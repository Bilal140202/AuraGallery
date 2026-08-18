package com.auragallery.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.auragallery.app.ui.components.PermissionGate
import com.auragallery.app.ui.navigation.AuraGalleryApp
import com.auragallery.app.ui.theme.AuraGalleryTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep splash visible until first photo frame is ready (avoid cold-start jank).
        splash.setKeepOnScreenCondition { false }

        setContent {
            AuraGalleryTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PermissionGate {
                        AuraGalleryApp()
                    }
                }
            }
        }
    }
}
