package com.gai.assistant.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.application
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.AssistStart
import com.gai.assistant.ui.theme.GAiThemeCore
import com.gai.assistant.ui.theme.accentScheme
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent

/** What's on screen. Plain Compose state, touched only from the AWT/Compose UI thread. */
class Controller {
    var popupVisible by mutableStateOf(false)
        private set
    /** Bumped each time voice input is requested, so the popup can react even if already open. */
    var voiceTicket by mutableIntStateOf(0)
        private set
    var settingsOpen by mutableStateOf(false)
    var actionsOpen by mutableStateOf(false)

    private var lastAutoHide = 0L

    fun show(voice: Boolean = false) {
        popupVisible = true
        if (voice) voiceTicket++
    }

    fun hide(auto: Boolean = false) {
        if (auto) lastAutoHide = System.currentTimeMillis()
        popupVisible = false
    }

    /** Tray left-click. Clicking the tray first deactivates the popup; don't reopen it right away. */
    fun toggle() {
        when {
            popupVisible -> hide()
            System.currentTimeMillis() - lastAutoHide > 400 -> show()
        }
    }
}

fun main(args: Array<String>) {
    val store = DesktopStore()
    val controller = Controller()
    val timers = DesktopTimers()
    if ("--tray" !in args) controller.show()

    // Ctrl+Alt+Space: type (default) or start voice typing right away, per Settings.
    Win.registerHotkey { controller.show(voice = store.settings.assistStart == AssistStart.VOICE) }

    application {
        val lang = remember(store.language) {
            // "Automatic" phrase languages for commands: English + app language + Windows language.
            com.gai.assistant.actions.PhraseLanguages.setAuto(store.language, java.util.Locale.getDefault().language)
            Lang(store.language)
        }
        // Timers and alarms run by G AI (see DesktopActions).
        LaunchedEffect(Unit) {
            while (true) {
                timers.tick()
                kotlinx.coroutines.delay(500)
            }
        }

        // Taskbar tray icon (bottom-right). Left click: ask. Right click: menu.
        DisposableEffect(lang) {
            val icon = installTray(lang, controller, onQuit = { exitApplication() })
            onDispose { icon?.let { runCatching { SystemTray.getSystemTray().remove(it) } } }
        }

        CompositionLocalProvider(
            LocalLang provides lang,
            LocalLayoutDirection provides if (lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            DesktopTheme(store.settings) { dark ->
                AskPopup(store, controller, dark, timers)
                if (controller.settingsOpen) {
                    SettingsWindow(
                        store, dark,
                        onClose = { controller.settingsOpen = false },
                        onPreviewPopup = { controller.hide(); controller.show() },
                        onOpenActions = { controller.actionsOpen = true },
                    )
                }
                if (controller.actionsOpen) {
                    ActionsWindow(store, dark, onClose = { controller.actionsOpen = false })
                }
                if (timers.ringing.isNotEmpty()) {
                    RingingWindow(timers, dark, store.settings.liquidGlass)
                }
            }
        }
    }
}

@Composable
fun DesktopTheme(settings: AppSettings, content: @Composable (dark: Boolean) -> Unit) {
    val accent = remember { Win.accentColor() }
    GAiThemeCore(
        settings = settings,
        platformScheme = { dark -> if (settings.dynamicColor && accent != null) accentScheme(accent, dark) else null },
        content = content,
    )
}

private fun installTray(lang: Lang, controller: Controller, onQuit: () -> Unit): TrayIcon? {
    if (!SystemTray.isSupported()) return null
    val image = Assets.image("gai_64.png") ?: return null
    val menu = PopupMenu().apply {
        add(MenuItem(lang["shortcut_ask"]).apply { addActionListener { controller.show() } })
        add(MenuItem(lang["shortcut_voice"]).apply { addActionListener { controller.show(voice = true) } })
        add(MenuItem(lang["settings"]).apply { addActionListener { controller.settingsOpen = true } })
        addSeparator()
        add(MenuItem(lang["tray_quit"]).apply { addActionListener { onQuit() } })
    }
    val icon = TrayIcon(image, "G AI  (${Win.HOTKEY_LABEL})", menu).apply {
        isImageAutoSize = true
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.button == MouseEvent.BUTTON1) controller.toggle()
            }
        })
    }
    return runCatching { SystemTray.getSystemTray().add(icon); icon }.getOrNull()
}
