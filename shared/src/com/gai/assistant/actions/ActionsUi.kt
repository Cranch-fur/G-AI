package com.gai.assistant.actions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gai.assistant.ui.glass.GlassSurface
import com.gai.assistant.ui.theme.LocalDesign
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** String lookup by key (Android resources or the desktop string tables). */
typealias Tr = (String) -> String

private fun Tr.fmt(key: String, vararg args: Any): String = runCatching { String.format(this(key), *args) }.getOrDefault(this(key))

val ActionCategory.icon: ImageVector
    get() = when (this) {
        ActionCategory.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        ActionCategory.TIMER -> Icons.Rounded.Timer
        ActionCategory.ALARM -> Icons.Rounded.Alarm
        ActionCategory.ROUTE -> Icons.Rounded.Directions
        ActionCategory.MAP -> Icons.Rounded.Map
        ActionCategory.CALL -> Icons.Rounded.Call
        ActionCategory.MESSAGE -> Icons.Rounded.Sms
        ActionCategory.CALENDAR -> Icons.Rounded.Event
        ActionCategory.OPEN_APP -> Icons.Rounded.Apps
        ActionCategory.MUSIC -> Icons.Rounded.MusicNote
    }

/** Order shown in settings (matching order differs: flashlight is checked first). */
fun inSettingsOrder(available: Collection<ActionCategory>): List<ActionCategory> = listOf(
    ActionCategory.TIMER, ActionCategory.ALARM, ActionCategory.CALENDAR, ActionCategory.ROUTE, ActionCategory.MAP,
    ActionCategory.CALL, ActionCategory.MESSAGE, ActionCategory.MUSIC, ActionCategory.OPEN_APP, ActionCategory.FLASHLIGHT,
).filter { it in available }

fun ActionCategory.title(tr: Tr): String = tr("action_cat_$key")

fun durationText(seconds: Int, tr: Tr) = Durations.format(seconds, tr("unit_h"), tr("unit_min"), tr("unit_s"))

private val timeFmt = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** Short description of what will happen, e.g. "10 min" or "Ikea Khimki". */
fun Command.detail(tr: Tr, today: LocalDate = LocalDate.now()): String = when (this) {
    is Command.Timer -> durationText(seconds, tr)
    is Command.Alarm -> time.format(timeFmt)
    is Command.Route -> place
    is Command.MapSearch -> place
    is Command.Call -> contact
    is Command.Message -> if (text != null) "$contact · $text" else contact
    is Command.Event -> listOfNotNull(
        title,
        date?.let { d ->
            when (d) {
                today -> tr("action_today")
                today.plusDays(1) -> tr("action_tomorrow")
                else -> d.format(dateFmt)
            }
        },
        time?.format(timeFmt),
    ).joinToString(" · ")
    is Command.OpenApp -> app
    is Command.Music -> query
    is Command.Flashlight -> tr(when (on) { true -> "action_on"; false -> "action_off"; null -> "action_toggle" })
}

/* ================================================================== ask panel */

/** Shown above/below the ask bar while the text is a command. Send runs it. */
@Composable
fun ActionPreview(
    command: Command?,
    tr: Tr,
    onSearchInstead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keep the last command while animating out.
    var shown by remember { mutableStateOf(command) }
    if (command != null) shown = command
    AnimatedVisibility(
        visible = command != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        val c = shown ?: return@AnimatedVisibility
        GlassSurface(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = LocalDesign.current.bar) {
            Row(
                Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp).animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(c.category.icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        c.category.title(tr),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        c.detail(tr),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = onSearchInstead) {
                    Icon(Icons.Rounded.Search, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("action_search_instead"), maxLines = 1)
                }
            }
        }
    }
}

/* ================================================================== settings */

@Composable
fun ActionsGroup(title: String?, content: @Composable ColumnScope.() -> Unit) {
    if (title != null) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp),
        )
    } else Spacer(Modifier.height(12.dp))
    GlassSurface(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Column(content = content) }
}

@Composable
private fun RowDivider() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
)

@Composable
private fun SwitchLine(icon: ImageVector?, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val supporting: (@Composable () -> Unit)? = subtitle?.let { s -> { Text(s) } }
    val leading: (@Composable () -> Unit)? = icon?.let { i -> { Icon(i, null) } }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting,
        leadingContent = leading,
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    )
}

/**
 * Main "Actions" page: master switch, a phrase tester, and the categories.
 * [handlerName] = the chosen app's name for a category, or null for the default.
 */
@Composable
fun ActionsOverview(
    config: ActionsConfig,
    available: List<ActionCategory>,
    tr: Tr,
    matcher: CommandMatcher,
    handlerName: (ActionCategory) -> String?,
    onConfig: (ActionsConfig) -> Unit,
    onOpen: (ActionCategory) -> Unit,
) {
    var pickLanguages by remember { mutableStateOf(false) }
    ActionsGroup(null) {
        SwitchLine(null, tr("actions_enabled"), tr("actions_enabled_desc"), config.enabled) {
            onConfig(config.copy(enabled = it))
        }
        RowDivider()
        val names = config.activeLanguages.joinToString(", ") { PhraseLanguages.name(it) }
        ListItem(
            headlineContent = { Text(tr("action_languages")) },
            supportingContent = {
                Text(if (config.languages.isEmpty()) tr.fmt("action_languages_auto", names) else names, maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            leadingContent = { Icon(Icons.Rounded.Translate, null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable { pickLanguages = true },
        )
    }
    if (pickLanguages) LanguagesDialog(config, tr, onConfig) { pickLanguages = false }
    ActionsGroup(tr("action_try")) {
        var sample by remember { mutableStateOf("") }
        Column(Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = sample,
                onValueChange = { sample = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Science, null) },
                placeholder = { Text(tr("action_try_hint")) },
            )
            if (sample.isNotBlank()) {
                val cmd = remember(sample, matcher) { matcher.match(sample) }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        cmd?.category?.icon ?: Icons.Rounded.Search, null,
                        Modifier.size(20.dp),
                        tint = if (cmd != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (cmd != null) "${cmd.category.title(tr)} · ${cmd.detail(tr)}" else tr("action_try_none"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (cmd != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    ActionsGroup(tr("action_categories")) {
        available.forEachIndexed { i, c ->
            if (i > 0) RowDivider()
            val on = config.isOn(c)
            val parts = listOfNotNull(
                tr.fmt("action_phrases_count", config.phrasesFor(c).size),
                handlerName(c),
                tr("action_custom").takeIf { config.isCustom(c) },
                tr("action_off").takeIf { c in config.disabled },
            )
            ListItem(
                headlineContent = { Text(c.title(tr)) },
                supportingContent = { Text(parts.joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = {
                    Icon(c.icon, null, tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onOpen(c) },
            )
        }
    }
}

/** One category: on/off, which app handles it, and its phrases. [handlers] = id to name; "" = default. */
@Composable
fun ActionCategoryEditor(
    category: ActionCategory,
    config: ActionsConfig,
    tr: Tr,
    handlers: List<Pair<String, String>>,
    onConfig: (ActionsConfig) -> Unit,
) {
    var editing by remember(category) { mutableStateOf<Int?>(null) } // index, or -1 = new
    val phrases = config.phrasesFor(category)

    ActionsGroup(null) {
        SwitchLine(category.icon, tr("action_category_on"), tr("action_cat_${category.key}_example"), config.isOn(category)) {
            onConfig(config.withCategory(category, it).let { c -> if (it && !c.enabled) c.copy(enabled = true) else c })
        }
        if (handlers.size > 1) {
            RowDivider()
            var open by remember { mutableStateOf(false) }
            val current = handlers.firstOrNull { it.first == config.handler(category) }?.second ?: handlers.first().second
            Box {
                ListItem(
                    headlineContent = { Text(tr("action_handler")) },
                    supportingContent = { Text(current) },
                    leadingContent = { Icon(Icons.Rounded.OpenInNew, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { open = true },
                )
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    handlers.forEach { (id, name) ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    name,
                                    fontWeight = if (id == config.handler(category)) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (id == config.handler(category)) MaterialTheme.colorScheme.primary else Color.Unspecified,
                                )
                            },
                            onClick = { onConfig(config.withHandler(category, id)); open = false },
                        )
                    }
                }
            }
        }
    }

    ActionsGroup(tr("action_phrases")) {
        Text(
            tr.fmt("action_syntax_help", category.slots.joinToString(", ") { "{$it}" }),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        )
        phrases.forEachIndexed { i, p ->
            RowDivider()
            Row(
                Modifier.fillMaxWidth().clickable { editing = i }.padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    p,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                )
                IconButton(onClick = { editing = i }) { Icon(Icons.Rounded.Edit, tr("action_edit_phrase"), Modifier.size(20.dp)) }
                IconButton(
                    onClick = { onConfig(config.withPhrases(category, phrases.filterIndexed { k, _ -> k != i })) },
                ) { Icon(Icons.Rounded.Delete, tr("remove"), Modifier.size(20.dp)) }
            }
        }
        RowDivider()
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { editing = -1 }) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("action_add_phrase"))
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onConfig(config.withPhrases(category, null)) }, enabled = config.isCustom(category)) {
                Icon(Icons.Rounded.Restore, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("action_reset"))
            }
        }
    }

    editing?.let { idx ->
        PhraseDialog(
            category = category,
            initial = phrases.getOrNull(idx).orEmpty(),
            title = tr(if (idx < 0) "action_add_phrase" else "action_edit_phrase"),
            tr = tr,
            onDismiss = { editing = null },
            onSave = { p ->
                val list = if (idx < 0) phrases + p else phrases.mapIndexed { k, old -> if (k == idx) p else old }
                onConfig(config.withPhrases(category, list.distinct()))
                editing = null
            },
        )
    }
}

/** Which languages' built-in phrases are active. "Automatic" follows the app and device languages. */
@Composable
private fun LanguagesDialog(config: ActionsConfig, tr: Tr, onConfig: (ActionsConfig) -> Unit, onDismiss: () -> Unit) {
    val auto = config.languages.isEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("action_languages")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tr("action_languages_desc"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                CheckLine(tr("action_languages_automatic"), auto, true) { on ->
                    onConfig(config.copy(languages = if (on) emptySet() else PhraseLanguages.auto))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PhraseLanguages.names.forEach { (tag, name) ->
                    val on = tag in config.activeLanguages
                    CheckLine(name, on, !auto) { checked ->
                        val next = if (checked) config.languages + tag else config.languages - tag
                        // Keep at least one language.
                        if (next.isNotEmpty()) onConfig(config.copy(languages = next))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("action_done")) } },
    )
}

@Composable
private fun CheckLine(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PhraseDialog(
    category: ActionCategory,
    initial: String,
    title: String,
    tr: Tr,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val trimmed = text.trim().replace(Regex("\\s+"), " ")
    val error = if (trimmed.isEmpty()) null else PhraseTemplate.validate(trimmed, category)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    isError = error != null,
                    supportingText = {
                        Text(
                            if (error != null) tr.fmt(error.first, error.second)
                            else tr.fmt("action_slots", category.slots.joinToString(", ") { "{$it}" })
                        )
                    },
                )
                Spacer(Modifier.height(6.dp))
                Text(tr("action_syntax_short"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(trimmed) }, enabled = trimmed.isNotEmpty() && error == null) { Text(tr("action_save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("cancel")) } },
    )
}
