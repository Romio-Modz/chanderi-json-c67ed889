// language: Kotlin, file: MainActivity.kt, target: Android (edge-to-edge Compose host)
package com.romio.remotecontrol

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.romio.remotecontrol.security.ShaikhCheck
import com.romio.remotecontrol.ui.navigation.RomioNav
import com.romio.remotecontrol.ui.theme.RomioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Second guard check: keeps working even if the Application hook is patched.
        ShaikhCheck.verify(this)
        enableEdgeToEdge()
        val container = (application as RomioApp).container
        setContent {
            val settings by container.settings.state.collectAsState()
            val dark = settings.darkTheme

            LaunchedEffect(dark) {
                val statusStyle = if (dark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                this@MainActivity.enableEdgeToEdge(
                    statusBarStyle = statusStyle,
                    navigationBarStyle = statusStyle
                )
            }

            RomioTheme(darkTheme = dark) {
                RomioNav(container)
            }
        }
    }
}
