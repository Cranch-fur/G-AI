package com.gai.assistant.ui

import com.gai.assistant.data.MotionLevel
import com.gai.assistant.data.PopupAnimation
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Translate

import com.gai.assistant.data.OpenSound
import com.gai.assistant.util.OpenSoundPlayer
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gai.assistant.BuildConfig
import com.gai.assistant.R
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.AssistStart
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.data.Keys
import com.gai.assistant.data.OpenMode
import com.gai.assistant.data.SettingsRepository
import com.gai.assistant.data.ThemeMode
import com.gai.assistant.ui.components.GAiLogo
import com.gai.assistant.ui.glass.GlassSurface
import com.gai.assistant.ui.glass.LocalGlass
import com.gai.assistant.ui.theme.AutoTheme
import com.gai.assistant.ui.theme.LocalDesign
import com.gai.assistant.ui.components.StylePreview
import com.gai.assistant.util.AppIcons
import com.gai.assistant.util.AssistantRole
import com.gai.assistant.util.Languages
import com.gai.assistant.util.toast
import kotlinx.coroutines.launch

private enum class Picker { THEME, LANGUAGE, OPEN_MODE, ASSIST_START, OPEN_SOUND, MOTION, POPUP_ANIM, VOICE_LANG }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: AppSettings, repo: SettingsRepository, onBack: () -> Unit, onOpenActions: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    var isDefaultAssistant by remember { mutableStateOf(AssistantRole.isDefault(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isDefaultAssistant = AssistantRole.isDefault(context) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val glassOn = LocalGlass.current != null
    val bg = MaterialTheme.colorScheme.background

    val themeLabels = mapOf(
        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
        ThemeMode.LIGHT to stringResource(R.string.theme_light),
        ThemeMode.DARK to stringResource(R.string.theme_dark),
        ThemeMode.OLED to stringResource(R.string.theme_oled),
        ThemeMode.AUTO to stringResource(R.string.theme_auto),
    )
    val autoHint = stringResource(
        R.string.theme_auto_desc,
        AutoTheme.label(AutoTheme.DARK_FROM),
        AutoTheme.label(AutoTheme.DARK_UNTIL),
    )
    val openLabels = mapOf(
        OpenMode.TAB to stringResource(R.string.open_tab),
        OpenMode.SHEET to stringResource(R.string.open_sheet),
        OpenMode.BROWSER to stringResource(R.string.open_browser),
    )
    val assistLabels = mapOf(
        AssistStart.KEYBOARD to stringResource(R.string.assistant_start_keyboard),
        AssistStart.VOICE to stringResource(R.string.assistant_start_voice),
    )
    val soundLabels = mapOf(
        OpenSound.OFF to stringResource(R.string.sound_off),
        OpenSound.CHIME to stringResource(R.string.sound_chime),
        OpenSound.BUBBLE to stringResource(R.string.sound_bubble),
        OpenSound.SPARKLE to stringResource(R.string.sound_sparkle),
        OpenSound.SOFT to stringResource(R.string.sound_soft),
    )
    val motionLabels = mapOf(
        MotionLevel.FULL to stringResource(R.string.motion_full),
        MotionLevel.REDUCED to stringResource(R.string.motion_reduced),
        MotionLevel.OFF to stringResource(R.string.motion_off),
    )
    val popupLabels = mapOf(
        PopupAnimation.RISE to stringResource(R.string.popup_rise),
        PopupAnimation.POP to stringResource(R.string.popup_pop),
        PopupAnimation.UNFOLD to stringResource(R.string.popup_unfold),
        PopupAnimation.SLIDE to stringResource(R.string.popup_slide),
        PopupAnimation.FADE to stringResource(R.string.popup_fade),
    )
    val voiceAuto = stringResource(R.string.voice_language_auto)
    val voiceLabel = Languages.all.firstOrNull { it.tag == settings.voiceLanguage }?.nativeName ?: voiceAuto
    val systemDefault = stringResource(R.string.theme_system)
    val currentLanguage = Languages.current()
    val languageLabel = Languages.all.firstOrNull { it.tag == currentLanguage }?.nativeName ?: systemDefault

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = bg.copy(alpha = if (glassOn) 0.82f else 1f),
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding(), bottom = 24.dp),
        ) {
            // Appearance
            item {
                SettingsGroup(stringResource(R.string.section_appearance)) {
                    DesignStylePicker(settings.designStyle) { style ->
                        scope.launch { repo.setEnum(Keys.designStyle, style) }
                    }
                    Divider()
                    ClickRow(
                        Icons.Rounded.DarkMode,
                        stringResource(R.string.theme),
                        themeLabels[settings.themeMode] +
                            if (settings.themeMode == ThemeMode.AUTO) " · $autoHint" else "",
                    ) { picker = Picker.THEME }
                    if (settings.themeMode == ThemeMode.SYSTEM || settings.themeMode == ThemeMode.AUTO) {
                        Divider()
                        SwitchRow(
                            Icons.Rounded.Contrast,
                            stringResource(R.string.pure_black),
                            stringResource(R.string.pure_black_desc),
                            checked = settings.pureBlack,
                        ) { scope.launch { repo.set(Keys.pureBlack, it) } }
                    }
                    Divider()
                    val dynamicSupported = Build.VERSION.SDK_INT >= 31
                    SwitchRow(
                        Icons.Rounded.Palette,
                        stringResource(R.string.dynamic_color),
                        stringResource(if (dynamicSupported) R.string.dynamic_color_desc else R.string.dynamic_color_unsupported),
                        checked = settings.dynamicColor && dynamicSupported,
                        enabled = dynamicSupported,
                    ) { scope.launch { repo.set(Keys.dynamicColor, it) } }
                    Divider()
                    SwitchRow(
                        Icons.Rounded.Fullscreen,
                        stringResource(R.string.edge_to_edge),
                        stringResource(R.string.edge_to_edge_desc),
                        checked = settings.edgeToEdge,
                    ) { scope.launch { repo.set(Keys.edgeToEdge, it) } }
                    Divider()
                    ClickRow(
                        Icons.Rounded.Animation,
                        stringResource(R.string.animations),
                        motionLabels[settings.motion],
                    ) { picker = Picker.MOTION }
                    if (settings.motion != MotionLevel.OFF) {
                        Divider()
                        ClickRow(
                            Icons.Rounded.OpenInFull,
                            stringResource(R.string.popup_animation),
                            popupLabels[settings.popupAnimation],
                        ) { picker = Picker.POPUP_ANIM }
                    }
                    Divider()
                    IconPicker(settings.iconVariant) { id ->
                        if (id != settings.iconVariant) {
                            AppIcons.apply(context, id)
                            scope.launch { repo.set(Keys.icon, id) }
                            context.toast(R.string.app_icon_note)
                        }
                    }
                }
            }
            // Language
            item {
                SettingsGroup(stringResource(R.string.section_language)) {
                    ClickRow(Icons.Rounded.Language, stringResource(R.string.section_language), languageLabel) {
                        picker = Picker.LANGUAGE
                    }
                }
            }
            // Assistant
            item {
                SettingsGroup(stringResource(R.string.section_assistant)) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.assistant_default)) },
                        supportingContent = {
                            Text(stringResource(if (isDefaultAssistant) R.string.assistant_is_default else R.string.assistant_not_default))
                        },
                        leadingContent = { Icon(Icons.Rounded.Assistant, null) },
                        trailingContent = {
                            if (isDefaultAssistant) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { AssistantRole.openSettings(context) },
                    )
                    Divider()
                    ClickRow(
                        Icons.Rounded.Keyboard,
                        stringResource(R.string.assistant_start),
                        assistLabels[settings.assistStart],
                    ) { picker = Picker.ASSIST_START }
                    Divider()
                    ClickRow(
                        if (settings.openSound == OpenSound.OFF) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        stringResource(R.string.open_sound),
                        soundLabels[settings.openSound],
                    ) { picker = Picker.OPEN_SOUND }
                }
            }
            // Actions (timer, route, …)
            item {
                SettingsGroup(stringResource(R.string.actions)) {
                    ClickRow(
                        Icons.Rounded.Bolt,
                        stringResource(R.string.actions),
                        if (settings.actions.enabled) stringResource(R.string.actions_desc) else stringResource(R.string.action_off),
                    ) { onOpenActions() }
                }
            }
            // Voice & answers
            item {
                SettingsGroup(stringResource(R.string.section_voice)) {
                    SwitchRow(
                        Icons.Rounded.RecordVoiceOver,
                        stringResource(R.string.auto_send),
                        stringResource(R.string.auto_send_desc),
                        checked = settings.autoSendVoice,
                    ) { scope.launch { repo.set(Keys.autoSend, it) } }
                    Divider()
                    ClickRow(
                        Icons.Rounded.Translate,
                        stringResource(R.string.voice_language),
                        voiceLabel,
                    ) { picker = Picker.VOICE_LANG }
                    Divider()
                    ClickRow(
                        Icons.Rounded.OpenInBrowser,
                        stringResource(R.string.open_in),
                        openLabels[settings.openMode],
                    ) { picker = Picker.OPEN_MODE }
                }
            }
            // General
            item {
                SettingsGroup(stringResource(R.string.section_general)) {
                    SwitchRow(
                        Icons.Rounded.History,
                        stringResource(R.string.save_history),
                        null,
                        checked = settings.saveHistory,
                    ) { on ->
                        scope.launch {
                            repo.set(Keys.saveHistory, on)
                            if (!on) repo.clearHistory()
                        }
                    }
                    Divider()
                    ClickRow(Icons.Rounded.DeleteSweep, stringResource(R.string.clear_history), null) {
                        scope.launch { repo.clearHistory() }
                        context.toast(R.string.history_cleared)
                    }
                    Divider()
                    SwitchRow(
                        Icons.Rounded.Vibration,
                        stringResource(R.string.haptics),
                        null,
                        checked = settings.haptics,
                    ) { scope.launch { repo.set(Keys.haptics, it) } }
                }
            }
            // About
            item {
                SettingsGroup(stringResource(R.string.section_about)) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.app_name)) },
                        supportingContent = { Text(stringResource(R.string.version, BuildConfig.VERSION_NAME)) },
                        leadingContent = { GAiLogo(settings.iconVariant, 40.dp) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                    Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                        Icon(
                            Icons.Rounded.Info,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            stringResource(R.string.disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }

    when (picker) {
        Picker.THEME -> ChoiceDialog(
            title = stringResource(R.string.theme),
            options = ThemeMode.entries.map {
                it to (if (it == ThemeMode.AUTO) "${themeLabels.getValue(it)}\n$autoHint" else themeLabels.getValue(it))
            },
            selected = settings.themeMode,
            onDismiss = { picker = null },
        ) { scope.launch { repo.setEnum(Keys.theme, it) } }

        Picker.OPEN_MODE -> ChoiceDialog(
            title = stringResource(R.string.open_in),
            options = OpenMode.entries.map { it to openLabels.getValue(it) },
            selected = settings.openMode,
            onDismiss = { picker = null },
        ) { scope.launch { repo.setEnum(Keys.openMode, it) } }

        Picker.ASSIST_START -> ChoiceDialog(
            title = stringResource(R.string.assistant_start),
            options = AssistStart.entries.map { it to assistLabels.getValue(it) },
            selected = settings.assistStart,
            onDismiss = { picker = null },
        ) { scope.launch { repo.setEnum(Keys.assistStart, it) } }

        Picker.OPEN_SOUND -> ChoiceDialog(
            title = stringResource(R.string.open_sound),
            options = OpenSound.entries.map { it to soundLabels.getValue(it) },
            selected = settings.openSound,
            onDismiss = { picker = null },
        ) {
            OpenSoundPlayer.play(context, it, force = true) // preview the choice
            scope.launch { repo.setEnum(Keys.openSound, it) }
        }

        Picker.MOTION -> ChoiceDialog(
            title = stringResource(R.string.animations),
            options = MotionLevel.entries.map { it to motionLabels.getValue(it) },
            selected = settings.motion,
            onDismiss = { picker = null },
        ) { scope.launch { repo.setEnum(Keys.motion, it) } }

        Picker.POPUP_ANIM -> ChoiceDialog(
            title = stringResource(R.string.popup_animation),
            options = PopupAnimation.entries.map { it to popupLabels.getValue(it) },
            selected = settings.popupAnimation,
            onDismiss = { picker = null },
        ) { style ->
            scope.launch {
                repo.setEnum(Keys.popupAnimation, style)
                // Show it: open the assistant panel with the new style.
                context.startActivity(
                    android.content.Intent(context, AssistActivity::class.java)
                        .setAction(AssistActivity.ACTION_ASK)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        Picker.VOICE_LANG -> ChoiceDialog(
            title = stringResource(R.string.voice_language),
            options = listOf("" to voiceAuto) + Languages.all.map { it.tag to it.nativeName },
            selected = settings.voiceLanguage,
            onDismiss = { picker = null },
        ) { scope.launch { repo.set(Keys.voiceLanguage, it) } }

        Picker.LANGUAGE -> ChoiceDialog(
            title = stringResource(R.string.section_language),
            options = listOf<Pair<String?, String>>(null to systemDefault) +
                Languages.all.map { it.tag to it.nativeName },
            selected = currentLanguage,
            onDismiss = { picker = null },
        ) { Languages.set(it) }

        null -> Unit
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) = Column {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp),
    )
    GlassSurface(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(content = content)
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(
        Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val supporting: (@Composable () -> Unit)? = subtitle?.let { t -> { Text(t) } }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting,
        leadingContent = { Icon(icon, null) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    )
}

@Composable
private fun ClickRow(icon: ImageVector, title: String, value: String?, onClick: () -> Unit) {
    val supporting: (@Composable () -> Unit)? = value?.let { t -> { Text(t) } }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting,
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconPicker(selected: String, onPick: (String) -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Apps, null)
            Spacer(Modifier.width(16.dp))
            Text(stringResource(R.string.app_icon), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(14.dp))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIcons.variants.forEach { v ->
                val isSel = v.id == selected
                Column(
                    Modifier
                        .clickable { onPick(v.id) }
                        .padding(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .then(
                                if (isSel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                                else Modifier
                            )
                            .padding(5.dp)
                    ) {
                        GAiLogo(v.id, 50.dp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        v.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (value, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = value == selected, role = Role.RadioButton) {
                                onSelect(value)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Spacer(Modifier.width(16.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun DesignStylePicker(selected: DesignStyle, onPick: (DesignStyle) -> Unit) {
    val options = listOf(
        Triple(DesignStyle.MATERIAL, R.string.style_material, R.string.style_material_desc),
        Triple(DesignStyle.GLASS, R.string.liquid_glass, R.string.liquid_glass_desc),
        Triple(DesignStyle.MINIMAL, R.string.style_minimal, R.string.style_minimal_desc),
    )
    val current = options.first { it.first == selected }
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Style, null)
            Spacer(Modifier.width(16.dp))
            Text(stringResource(R.string.design_style), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { (style, label, _) ->
                val isSel = style == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .selectable(selected = isSel, role = Role.RadioButton) { onPick(style) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StylePreview(
                        style,
                        Modifier
                            .fillMaxWidth()
                            .then(
                                if (isSel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                                else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            )
                            .padding(4.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(label),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(current.third),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
