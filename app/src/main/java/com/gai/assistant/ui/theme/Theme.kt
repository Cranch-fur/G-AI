package com.gai.assistant.ui.theme

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import com.gai.assistant.data.AppSettings
import com.gai.assistant.ui.glass.LocalBlurSupported
import com.gai.assistant.util.findActivity

@Composable
fun GAiTheme(settings: AppSettings, content: @Composable (dark: Boolean) -> Unit) {
    val context = LocalContext.current
    val dynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= 31
    GAiThemeCore(
        settings = settings,
        platformScheme = { dark ->
            if (dynamic && Build.VERSION.SDK_INT >= 31) {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else null
        },
    ) { dark ->
        CompositionLocalProvider(LocalBlurSupported provides (Build.VERSION.SDK_INT >= 31)) { content(dark) }
    }
}

/** Keeps status/navigation bar icons readable for the app's own light/dark choice. */
@Composable
fun SystemBarsEffect(dark: Boolean) {
    val activity = LocalContext.current.findActivity() as? ComponentActivity ?: return
    DisposableEffect(dark) {
        val style = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose { }
    }
}
