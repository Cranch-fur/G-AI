package com.gai.assistant.actions

import android.Manifest
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.gai.assistant.R
import java.time.ZoneId

/** Android side of [Command]s: which apps can run each category, and running them. */
object AndroidActions {
    val available: Set<ActionCategory> = ActionCategory.entries.toSet()

    /** "Automatic" phrase languages: English + the app language + the phone's languages. */
    fun refreshLanguages() {
        val system = android.content.res.Resources.getSystem().configuration.locales
        val tags = (0 until system.size()).map { system[it].language }
        PhraseLanguages.setAuto(com.gai.assistant.util.Languages.current(), *tags.toTypedArray())
    }

    fun matcher(context: Context, config: ActionsConfig) =
        CommandMatcher(config, available) { name -> InstalledApps.find(context, name) != null }

    /** "" = default, then the installed apps that can do it. */
    fun handlers(context: Context, c: ActionCategory): List<Pair<String, String>> {
        val default = "" to context.getString(R.string.action_handler_default)
        val probe = probe(c) ?: return listOf(default)
        val pm = context.packageManager
        val apps = runCatching { pm.queryIntentActivities(probe, 0) }.getOrDefault(emptyList())
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != context.packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
        return listOf(default) + apps
    }

    fun handlerName(context: Context, c: ActionCategory, id: String): String? {
        if (id.isEmpty()) return null
        return runCatching {
            context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(id, 0)).toString()
        }.getOrNull()
    }

    private fun probe(c: ActionCategory): Intent? = when (c) {
        ActionCategory.TIMER -> Intent(AlarmClock.ACTION_SET_TIMER)
        ActionCategory.ALARM -> Intent(AlarmClock.ACTION_SET_ALARM)
        ActionCategory.ROUTE, ActionCategory.MAP -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=test"))
        ActionCategory.CALL -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:123"))
        ActionCategory.MESSAGE -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:123"))
        ActionCategory.CALENDAR -> Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        ActionCategory.MUSIC -> Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
        ActionCategory.OPEN_APP, ActionCategory.FLASHLIGHT -> null
    }

    sealed interface Result {
        /** Done; [message] is shown as a toast. [leave] = another app opened, close the panel. */
        data class Done(val message: String?, val leave: Boolean = true) : Result
        data object NeedContacts : Result
        data class Failed(val message: String) : Result
    }

    fun run(context: Context, cmd: Command, config: ActionsConfig): Result {
        val pkg = config.handler(cmd.category).takeIf { it.isNotEmpty() && installed(context, it) }
        fun start(i: Intent, fallback: Intent? = null): Boolean {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pkg != null && i.`package` == null) i.setPackage(pkg)
            return try {
                context.startActivity(i); true
            } catch (e: ActivityNotFoundException) {
                fallback != null && runCatching { context.startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
            } catch (e: SecurityException) {
                false
            }
        }
        val noApp = Result.Failed(context.getString(R.string.action_no_app))
        val tr: Tr = { key -> stringByName(context, key) }

        return when (cmd) {
            is Command.Timer -> {
                val i = Intent(AlarmClock.ACTION_SET_TIMER)
                    .putExtra(AlarmClock.EXTRA_LENGTH, cmd.seconds)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                if (start(i)) Result.Done(context.getString(R.string.action_timer_set, durationText(cmd.seconds, tr))) else noApp
            }
            is Command.Alarm -> {
                val i = Intent(AlarmClock.ACTION_SET_ALARM)
                    .putExtra(AlarmClock.EXTRA_HOUR, cmd.time.hour)
                    .putExtra(AlarmClock.EXTRA_MINUTES, cmd.time.minute)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                if (start(i)) Result.Done(context.getString(R.string.action_alarm_set, cmd.detail(tr))) else noApp
            }
            is Command.Route -> {
                val q = Uri.encode(cmd.place)
                val i = when (pkg) {
                    null -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$q"))
                    GOOGLE_MAPS -> Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$q"))
                    "com.waze" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?q=$q&navigate=yes"))
                    "ru.yandex.yandexnavi" -> Intent(Intent.ACTION_VIEW, Uri.parse("yandexnavi://map_search?text=$q"))
                    else -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$q"))
                }
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$q"))
                if (start(i, web)) Result.Done(null) else noApp
            }
            is Command.MapSearch -> {
                val q = Uri.encode(cmd.place)
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$q"))
                if (start(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$q")), web)) Result.Done(null) else noApp
            }
            is Command.Call, is Command.Message -> {
                val who = if (cmd is Command.Call) cmd.contact else (cmd as Command.Message).contact
                val number = when {
                    who.count { it.isDigit() } >= 3 -> who.filter { it.isDigit() || it == '+' }
                    !hasContacts(context) -> return Result.NeedContacts
                    else -> Contacts.find(context, who) ?: return Result.Failed(context.getString(R.string.action_no_contact, who))
                }
                val i = if (cmd is Command.Call) Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
                else Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number)))
                    .putExtra("sms_body", (cmd as Command.Message).text.orEmpty())
                if (start(i)) Result.Done(null) else noApp
            }
            is Command.Event -> {
                val i = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.Events.TITLE, cmd.title)
                val zone = ZoneId.systemDefault()
                when {
                    cmd.date != null && cmd.time != null -> {
                        val begin = cmd.date.atTime(cmd.time).atZone(zone).toInstant().toEpochMilli()
                        i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + 3_600_000L)
                    }
                    cmd.date != null -> {
                        val begin = cmd.date.atStartOfDay(zone).toInstant().toEpochMilli()
                        i.putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                    }
                }
                val web = Intent(Intent.ACTION_VIEW, Uri.parse(WebLinks.googleCalendar(cmd)))
                if (start(i, web)) Result.Done(null) else noApp
            }
            is Command.Music -> {
                val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
                    .putExtra(SearchManager.QUERY, cmd.query)
                    .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=" + Uri.encode(cmd.query)))
                if (start(i, web)) Result.Done(null) else noApp
            }
            is Command.OpenApp -> {
                val c = InstalledApps.find(context, cmd.app) ?: return noApp
                val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(c)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                if (runCatching { context.startActivity(i) }.isSuccess) Result.Done(null) else noApp
            }
            is Command.Flashlight -> when (Torch.set(context, cmd.on)) {
                null -> Result.Failed(context.getString(R.string.action_no_flash))
                true -> Result.Done(context.getString(R.string.action_flash_on))
                false -> Result.Done(context.getString(R.string.action_flash_off))
            }
        }
    }

    private const val GOOGLE_MAPS = "com.google.android.apps.maps"

    private fun installed(context: Context, pkg: String) =
        runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess

    fun hasContacts(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
}

/** Resource string by name ("action_cat_timer"); the key itself if missing. */
fun stringByName(context: Context, key: String): String {
    val id = context.resources.getIdentifier(key, "string", context.packageName)
    return if (id == 0) key else context.getString(id)
}

/** [Tr] for shared composables, following the app language. */
@Composable
fun rememberTr(): Tr {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    return remember(context, config) { { key: String -> stringByName(context, key) } }
}

/**
 * Runs commands from an activity, asking for the contacts permission when a name has to be looked up.
 * Create it in onCreate (it registers an activity-result callback).
 */
class ActionRunner(private val activity: ComponentActivity) {
    private var pending: Pair<Command, ActionsConfig>? = null
    private var onDone: (Boolean) -> Unit = {}

    private val contacts: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val p = pending
            pending = null
            if (granted && p != null) run(p.first, p.second, onDone)
            else toast(activity.getString(R.string.action_need_contacts))
        }

    /** [done] gets true when the panel should close (another app took over). */
    fun run(cmd: Command, config: ActionsConfig, done: (leave: Boolean) -> Unit) {
        when (val r = AndroidActions.run(activity, cmd, config)) {
            is AndroidActions.Result.Done -> { r.message?.let(::toast); done(r.leave) }
            is AndroidActions.Result.Failed -> toast(r.message)
            AndroidActions.Result.NeedContacts -> {
                pending = cmd to config
                onDone = done
                contacts.launch(Manifest.permission.READ_CONTACTS)
            }
        }
    }

    private fun toast(s: String) = Toast.makeText(activity.applicationContext, s, Toast.LENGTH_SHORT).show()
}

/** Contact name → phone number, tolerant of Russian case endings ("маме" → "Мама"). */
object Contacts {
    fun find(context: Context, name: String): String? {
        val q = key(name)
        if (q.isEmpty()) return null
        val qStem = stem(q)
        var best: Pair<Int, String>? = null
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val display = c.getString(0) ?: continue
                    val number = c.getString(1) ?: continue
                    val n = key(display)
                    val words = n.split(' ')
                    val score = when {
                        n == q -> 100
                        words.any { it == q } -> 85
                        n.startsWith("$q ") -> 80
                        stem(n) == qStem -> 70
                        words.any { stem(it) == qStem } -> 60
                        else -> 0
                    }
                    if (score > (best?.first ?: 0)) best = score to number
                }
            }
        }
        return best?.second
    }

    private fun key(s: String) = s.lowercase().replace('ё', 'е').replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()

    /** Drops Russian case endings: маме/маму/мамы → мам. */
    private fun stem(s: String): String {
        var w = s
        while (w.length > 3 && w.last() in "аеиоуыэюяйь") w = w.dropLast(1)
        return w
    }
}

/** Launcher apps by name, cached briefly (matching runs while you type). */
object InstalledApps {
    private var cache: List<Pair<String, ComponentName>> = emptyList()
    private var cachedAt = 0L

    private fun list(context: Context): List<Pair<String, ComponentName>> {
        val now = System.currentTimeMillis()
        if (now - cachedAt > 60_000 || cache.isEmpty()) {
            val pm = context.packageManager
            cache = runCatching {
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .filter { it.activityInfo.packageName != context.packageName }
                    .map { norm(it.loadLabel(pm).toString()) to ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
            }.getOrDefault(emptyList())
            cachedAt = now
        }
        return cache
    }

    fun find(context: Context, name: String): ComponentName? {
        val q = norm(name)
        if (q.length < 2) return null
        val apps = list(context)
        apps.firstOrNull { it.first == q }?.let { return it.second }
        apps.firstOrNull { it.first.startsWith("$q ") }?.let { return it.second }
        // "телеграм" → "telegram", "ютуб" → "yutub" ≈ "youtube"
        val lat = Translit.latin(q)
        apps.firstOrNull { it.first == lat }?.let { return it.second }
        if (lat.length >= 5) {
            apps.filter { Translit.distance(it.first.replace(" ", ""), lat.replace(" ", "")) <= 2 }
                .minByOrNull { Translit.distance(it.first, lat) }?.let { return it.second }
        }
        return null
    }

    private fun norm(s: String) = s.lowercase().replace('ё', 'е').replace(Regex("[^\\p{L}\\p{N} ]"), "").replace(Regex("\\s+"), " ").trim()
}

/** Flashlight via the camera service (no permission needed). */
object Torch {
    @Volatile private var on = false
    private var registered = false

    /** Returns the new state, or null if there's no flash. */
    fun set(context: Context, want: Boolean?): Boolean? {
        val cm = context.getSystemService(CameraManager::class.java) ?: return null
        val id = runCatching {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull() ?: return null
        if (!registered) {
            registered = true
            cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { if (cameraId == id) on = enabled }
            }, Handler(Looper.getMainLooper()))
        }
        val target = want ?: !on
        return if (runCatching { cm.setTorchMode(id, target) }.isSuccess) target.also { on = it } else null
    }
}
