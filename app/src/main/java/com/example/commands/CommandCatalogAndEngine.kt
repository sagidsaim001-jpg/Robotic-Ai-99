package com.example.commands

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.example.service.ControlService
import java.net.URLEncoder

enum class FixAction {
    ACCESSIBILITY,
    MIC,
    CONTACTS,
    WRITE_SETTINGS,
    DND,
    NOTIFICATIONS,
    API_KEYS
}

data class CommandResult(
    val handledLocally: Boolean,
    val ok: Boolean,
    val message: String,
    val fixAction: FixAction? = null
)

data class QuickHelpCategory(
    val title: String,
    val phrases: List<String>
)

object CommandCatalog {
    val helpCategories: List<QuickHelpCategory> = listOf(
        QuickHelpCategory(
            title = "Apps & Search",
            phrases = listOf(
                "YouTube kholo",
                "YouTube par lo-fi music search karo",
                "Maps par Lahore search karo",
                "Chrome kholo",
                "Play Store kholo"
            )
        ),
        QuickHelpCategory(
            title = "Phone Control",
            phrases = listOf(
                "Back karo",
                "Home jao",
                "Scroll neeche karo",
                "Notifications dikhao",
                "Screenshot lo"
            )
        ),
        QuickHelpCategory(
            title = "Sound, Light & Torch",
            phrases = listOf(
                "Torch on karo",
                "Torch off karo",
                "Volume badhao",
                "Phone silent karo",
                "Brightness 70 karo"
            )
        ),
        QuickHelpCategory(
            title = "Media & Settings",
            phrases = listOf(
                "Music pause karo",
                "Next song lagao",
                "Wi-Fi settings kholo",
                "Bluetooth settings kholo",
                "Device info batao"
            )
        ),
        QuickHelpCategory(
            title = "Productivity & Comm",
            phrases = listOf(
                "Timer 5 minute lagao",
                "Alarm 7 baje lagao",
                "Camera kholo",
                "Gallery kholo",
                "Clipboard read karo"
            )
        )
    )
}

class CommandEngine(private val context: Context) {

    fun executeLocal(rawInput: String): CommandResult {
        val text = rawInput.trim()
        val low = text.lowercase()
        if (low.isEmpty()) {
            return CommandResult(true, false, "failed. Command khali hai.")
        }

        // 1. Ringer mode FIRST so "phone silent karo" never gets confused with calling a contact
        when {
            low.contains("silent") || low.contains("mute") || low.contains("chup") ->
                return setRingerMode(AudioManager.RINGER_MODE_SILENT, "silent")
            low.contains("vibrate") || low.contains("vibration") ->
                return setRingerMode(AudioManager.RINGER_MODE_VIBRATE, "vibrate")
            low.contains("normal mode") || low.contains("ring mode") || low.contains("unmute") ->
                return setRingerMode(AudioManager.RINGER_MODE_NORMAL, "normal")
        }

        // 2. Torch / Flashlight
        if (low.contains("torch") || low.contains("flashlight") || low.contains("light on") || low.contains("light off")) {
            val turnOn = low.contains("on") || low.contains("jalao") || low.contains("kholo")
            return setTorch(turnOn)
        }

        // 3. Volume controls
        if (low.contains("volume") || low.contains("awaz")) {
            val percent = Regex("(\\d{1,3})").find(low)?.groupValues?.get(1)?.toIntOrNull()
            return adjustVolume(low, percent)
        }

        // 4. Brightness
        if (low.contains("brightness") || low.contains("roshni")) {
            val pct = Regex("(\\d{1,3})").find(low)?.groupValues?.get(1)?.toIntOrNull() ?: 60
            return setBrightness(pct.coerceIn(5, 100))
        }

        // 5. Screen rotation / DND / Device info / Keyboard
        if (low.contains("device info") || low.contains("phone info") || low.contains("mobile info")) {
            return CommandResult(true, true, "ok. ${deviceInfoSummary()}")
        }
        if (low.contains("dnd") || low.contains("do not disturb")) {
            return openSettingsPage(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, "DND Settings")
        }
        if (low.contains("rotation") || low.contains("rotate")) {
            return openSettingsPage(Settings.ACTION_DISPLAY_SETTINGS, "Display/Rotation Settings")
        }
        if (low.contains("keyboard")) {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            @Suppress("DEPRECATION")
            imm?.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0)
            return CommandResult(true, true, "ok. Keyboard toggle kiya.")
        }

        // 6. Media controls
        when {
            low.contains("next song") || low.contains("agla") || low == "next" ->
                return sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Next track")
            low.contains("previous") || low.contains("pichla") ->
                return sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous track")
            low.contains("pause") || low.contains("music roko") || low.contains("gaana roko") ->
                return sendMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE, "Media pause")
            low.contains("play music") || low.contains("music chalao") || low == "play" ->
                return sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY, "Media play")
        }

        // 7. Accessibility & System actions
        when {
            low.contains("screenshot") || low.contains("screen shot") -> return takeScreenshot()
            low.contains("screen record") -> return openSettingsPage(Settings.ACTION_SETTINGS, "Quick Settings se Screen Record chalao")
            low.contains("notification") -> return globalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Notifications khol di")
            low.contains("quick setting") -> return globalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "Quick settings khol di")
            low.contains("power menu") -> return globalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, "Power menu khola")
            low.contains("lock screen") || low == "lock" ->
                return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    globalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, "Screen lock ki")
                } else {
                    CommandResult(true, false, "failed. Lock screen Android 9+ par chalti hai.")
                }
            low.contains("split screen") -> return globalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN, "Split screen toggle")
            low == "back" || low.contains("back karo") || low.contains("peeche") ->
                return globalAction(AccessibilityService.GLOBAL_ACTION_BACK, "Back kiya")
            low == "home" || low.contains("home jao") ->
                return globalAction(AccessibilityService.GLOBAL_ACTION_HOME, "Home par aaya")
            low.contains("recent") ->
                return globalAction(AccessibilityService.GLOBAL_ACTION_RECENTS, "Recents khole")
            low.contains("scroll down") || low.contains("scroll neeche") || low.contains("neeche jao") ->
                return scroll(true)
            low.contains("scroll up") || low.contains("scroll upar") || low.contains("upar jao") ->
                return scroll(false)
            low.startsWith("tap ") ->
                return tapByText(text.substring(4).trim())
            low.startsWith("type ") ->
                return typeText(text.substring(5).trim())
        }

        // 8. Settings pages
        val settingsAction = when {
            low.contains("wifi") || low.contains("wi-fi") -> Settings.ACTION_WIFI_SETTINGS to "Wi-Fi Settings"
            low.contains("bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth Settings"
            low.contains("hotspot") || low.contains("tether") -> Settings.ACTION_WIRELESS_SETTINGS to "Hotspot/Network Settings"
            low.contains("battery") -> Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery Saver Settings"
            low.contains("airplane") || low.contains("flight mode") -> Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane Mode Settings"
            low.contains("display setting") -> Settings.ACTION_DISPLAY_SETTINGS to "Display Settings"
            low.contains("sound setting") -> Settings.ACTION_SOUND_SETTINGS to "Sound Settings"
            low.contains("app setting") || low.contains("apps setting") -> Settings.ACTION_APPLICATION_SETTINGS to "Apps Settings"
            low.contains("storage") -> Settings.ACTION_INTERNAL_STORAGE_SETTINGS to "Storage Settings"
            low.contains("date") || low.contains("time setting") -> Settings.ACTION_DATE_SETTINGS to "Date & Time Settings"
            low.contains("language") -> Settings.ACTION_LOCALE_SETTINGS to "Language Settings"
            low.contains("accessibility") -> Settings.ACTION_ACCESSIBILITY_SETTINGS to "Accessibility Settings"
            low.contains("developer") -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS to "Developer Options"
            low == "settings" || low.contains("settings kholo") -> Settings.ACTION_SETTINGS to "Settings"
            else -> null
        }
        if (settingsAction != null) {
            return openSettingsPage(settingsAction.first, settingsAction.second)
        }

        // 9. Timers, Alarms, Calendar
        if (low.contains("timer")) {
            val mins = Regex("(\\d+)").find(low)?.groupValues?.get(1)?.toIntOrNull() ?: 1
            val secs = if (low.contains("second") || low.contains("sec")) mins else mins * 60
            return setTimer(secs, if (low.contains("second")) "$mins sec" else "$mins min")
        }
        if (low.contains("alarm")) {
            val hour = Regex("(\\d{1,2})").find(low)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
            return setAlarm(hour, 0)
        }
        if (low.contains("calendar") || low.contains("event")) {
            return addCalendarEvent(text)
        }

        // 10. Clipboard
        if (low.contains("clipboard")) {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            return if (low.contains("read") || low.contains("parho") || low.contains("dikhao")) {
                val clipText = cb?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                if (clipText.isNullOrBlank()) CommandResult(true, false, "failed. Clipboard khali hai.")
                else CommandResult(true, true, "ok. Clipboard: ${clipText.take(120)}")
            } else {
                val value = text.substringAfter("clipboard", "").trim().ifBlank { "SAJI Voice" }
                cb?.setPrimaryClip(ClipData.newPlainText("saji", value))
                CommandResult(true, true, "ok. Clipboard mein copy kiya.")
            }
        }

        // 11. In-app Search & Maps Navigate
        if (low.contains("search")) {
            val query = text
                .replace(Regex("(?i)(youtube|maps|chrome|google|play\\s*store|par|mein|on|search|karo|dhoondo)"), "")
                .trim()
                .ifBlank { "music" }
            val encoded = URLEncoder.encode(query, "UTF-8")
            return when {
                low.contains("youtube") -> openUri("https://www.youtube.com/results?search_query=$encoded", "YouTube search: $query")
                low.contains("map") -> openUri("geo:0,0?q=$encoded", "Maps search: $query")
                low.contains("play") -> openUri("market://search?q=$encoded", "Play Store search: $query")
                else -> openUri("https://www.google.com/search?q=$encoded", "Google search: $query")
            }
        }
        if (low.startsWith("navigate") || low.contains("rasta")) {
            val dest = text.replace(Regex("(?i)(navigate|to|rasta|batao|maps)"), "").trim().ifBlank { "nearest market" }
            return openUri("google.navigation:q=${URLEncoder.encode(dest, "UTF-8")}", "Navigation: $dest")
        }

        // 12. Camera & Gallery
        if (low.contains("video camera") || (low.contains("video") && low.contains("record"))) {
            return startIntent(Intent(MediaStore.ACTION_VIDEO_CAPTURE), "Video camera khol diya")
        }
        if (low.contains("camera") || low.contains("photo")) {
            return startIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera khol diya")
        }
        if (low.contains("gallery") || low.contains("photos")) {
            val intent = Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
            return startIntent(intent, "Gallery khol di")
        }

        // 13. WhatsApp, Dial & Call Contact
        if (low.contains("whatsapp")) {
            val digits = Regex("\\d{7,15}").find(low)?.value
            return if (digits != null) {
                openUri("https://wa.me/$digits", "WhatsApp chat kholi")
            } else {
                launchPackage("com.whatsapp", "WhatsApp")
            }
        }
        if (low.startsWith("dial ") || low.startsWith("call ")) {
            val digits = Regex("\\+?\\d{4,15}").find(low)?.value
            if (digits != null) {
                return startIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")), "Dialer khola: $digits")
            }
            val contactName = text.replace(Regex("(?i)^(call|dial)\\s+"), "").trim()
            return callContactByName(contactName)
        }

        // 14. Common apps launch
        val appTargets = mapOf(
            "youtube" to ("com.google.android.youtube" to "YouTube"),
            "chrome" to ("com.android.chrome" to "Chrome"),
            "maps" to ("com.google.android.apps.maps" to "Maps"),
            "play store" to ("com.android.vending" to "Play Store"),
            "playstore" to ("com.android.vending" to "Play Store"),
            "instagram" to ("com.instagram.android" to "Instagram"),
            "gmail" to ("com.google.android.gm" to "Gmail"),
            "clock" to ("com.google.android.deskclock" to "Clock"),
            "calculator" to ("com.google.android.calculator" to "Calculator")
        )
        if (low.contains("kholo") || low.startsWith("open ")) {
            val matched = appTargets.entries.firstOrNull { (k, _) -> low.contains(k) }
            if (matched != null) return launchPackage(matched.value.first, matched.value.second)
        }

        // Not matched locally -> let AI client answer
        return CommandResult(false, false, "")
    }

    fun deviceInfoSummary(): String {
        val model = "${Build.MANUFACTURER} ${Build.MODEL}"
        val os = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        return "$model • $os • ABI $abi"
    }

    private fun setRingerMode(mode: Int, label: String): CommandResult {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return CommandResult(true, false, "failed. Audio service available nahi.")
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (mode == AudioManager.RINGER_MODE_SILENT && nm != null && !nm.isNotificationPolicyAccessGranted) {
            return CommandResult(
                true, false,
                "failed. Silent mode ke liye DND Access permission chahiye.",
                fixAction = FixAction.DND
            )
        }
        return runCatching {
            am.ringerMode = mode
            CommandResult(true, true, "ok. Phone $label mode par kar diya.")
        }.getOrElse {
            CommandResult(true, false, "failed. Ringer mode change nahi ho saka.", FixAction.DND)
        }
    }

    private fun setTorch(on: Boolean): CommandResult {
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull { cid ->
                cm.getCameraCharacteristics(cid).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return CommandResult(true, false, "failed. Is phone mein flash light nahi mili.")
            cm.setTorchMode(id, on)
            CommandResult(true, true, if (on) "ok. Torch ON kar di." else "ok. Torch OFF kar di.")
        }.getOrElse { e ->
            CommandResult(true, false, "failed. Torch error: ${e.localizedMessage ?: "supported nahi"}")
        }
    }

    private fun adjustVolume(low: String, percent: Int?): CommandResult {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return CommandResult(true, false, "failed. Audio service nahi mili.")
        val stream = AudioManager.STREAM_MUSIC
        val max = am.getStreamMaxVolume(stream)
        return when {
            percent != null -> {
                val target = (max * percent.coerceIn(0, 100) / 100f).toInt().coerceIn(0, max)
                am.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI)
                CommandResult(true, true, "ok. Volume ${percent.coerceIn(0, 100)}% kar diya.")
            }
            low.contains("down") || low.contains("kam") || low.contains("decrease") -> {
                am.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                CommandResult(true, true, "ok. Volume kam kar diya.")
            }
            else -> {
                am.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                CommandResult(true, true, "ok. Volume badha diya.")
            }
        }
    }

    private fun setBrightness(percent: Int): CommandResult {
        if (!Settings.System.canWrite(context)) {
            return CommandResult(
                true, false,
                "failed. Brightness ke liye Write Settings permission chahiye.",
                fixAction = FixAction.WRITE_SETTINGS
            )
        }
        val value = (percent * 255 / 100).coerceIn(10, 255)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
        return CommandResult(true, true, "ok. Brightness $percent% kar di.")
    }

    private fun sendMediaKey(keyCode: Int, label: String): CommandResult {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return CommandResult(true, false, "failed. Media service available nahi.")
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return CommandResult(true, true, "ok. $label bheja.")
    }

    private fun globalAction(actionId: Int, okMsg: String): CommandResult {
        val svc = ControlService.instance
            ?: return CommandResult(
                true, false,
                "failed. Control service ON nahi hai. Accessibility enable karo.",
                fixAction = FixAction.ACCESSIBILITY
            )
        return if (svc.performSystemAction(actionId)) {
            CommandResult(true, true, "ok. $okMsg.")
        } else {
            CommandResult(true, false, "failed. Action run nahi ho saka.")
        }
    }

    private fun takeScreenshot(): CommandResult {
        val svc = ControlService.instance
            ?: return CommandResult(
                true, false,
                "failed. Screenshot ke liye Accessibility ON karo.",
                fixAction = FixAction.ACCESSIBILITY
            )
        return if (svc.takeScreenshotAction()) {
            CommandResult(true, true, "ok. Screenshot le liya.")
        } else {
            CommandResult(true, false, "failed. Screenshot Android 9+ par support hota hai.")
        }
    }

    private fun scroll(down: Boolean): CommandResult {
        val svc = ControlService.instance
            ?: return CommandResult(
                true, false,
                "failed. Scroll ke liye Accessibility ON karo.",
                fixAction = FixAction.ACCESSIBILITY
            )
        return if (svc.scrollScreen(down)) {
            CommandResult(true, true, if (down) "ok. Neeche scroll kiya." else "ok. Upar scroll kiya.")
        } else {
            CommandResult(true, false, "failed. Screen scroll nahi ho saki.")
        }
    }

    private fun tapByText(target: String): CommandResult {
        val svc = ControlService.instance
            ?: return CommandResult(
                true, false,
                "failed. Tap ke liye Accessibility ON karo.",
                fixAction = FixAction.ACCESSIBILITY
            )
        return if (svc.tapByText(target)) {
            CommandResult(true, true, "ok. '$target' par tap kiya.")
        } else {
            CommandResult(true, false, "failed. Screen par '$target' nahi mila.")
        }
    }

    private fun typeText(value: String): CommandResult {
        val svc = ControlService.instance
            ?: return CommandResult(
                true, false,
                "failed. Type ke liye Accessibility ON karo.",
                fixAction = FixAction.ACCESSIBILITY
            )
        return if (svc.typeText(value)) {
            CommandResult(true, true, "ok. Text type kar diya.")
        } else {
            CommandResult(true, false, "failed. Pehle kisi text box ko focus karo.")
        }
    }

    private fun setTimer(seconds: Int, label: String): CommandResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, "SAJI Voice Timer")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startIntent(intent, "Timer $label set kiya")
    }

    private fun setAlarm(hour: Int, minute: Int): CommandResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, "SAJI Voice Alarm")
        }
        return startIntent(intent, "Alarm $hour:00 set kiya")
    }

    private fun addCalendarEvent(raw: String): CommandResult {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, raw.take(60))
        }
        return startIntent(intent, "Calendar event khol diya")
    }

    private fun callContactByName(name: String): CommandResult {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return CommandResult(
                true, false,
                "failed. Contact call ke liye Contacts permission chahiye.",
                fixAction = FixAction.CONTACTS
            )
        }
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val cursor = context.contentResolver.query(
            uri, projection,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                val foundName = it.getString(0)
                val number = it.getString(1)
                return startIntent(
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")),
                    "Dialer khola: $foundName"
                )
            }
        }
        return CommandResult(true, false, "failed. Contact '$name' nahi mila.")
    }

    private fun launchPackage(pkg: String, label: String): CommandResult {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            ?: return CommandResult(true, false, "failed. $label installed nahi hai.")
        return startIntent(intent, "$label khol diya")
    }

    private fun openUri(uriStr: String, label: String): CommandResult {
        return startIntent(Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)), label)
    }

    private fun openSettingsPage(action: String, label: String): CommandResult {
        return startIntent(Intent(action), "$label khol diya")
    }

    private fun startIntent(intent: Intent, okLabel: String): CommandResult {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            CommandResult(true, true, "ok. $okLabel.")
        }.getOrElse {
            CommandResult(true, false, "failed. Yeh screen open nahi ho saki.")
        }
    }
}
