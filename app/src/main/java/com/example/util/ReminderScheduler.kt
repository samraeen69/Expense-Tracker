package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ReminderCategory
import com.example.data.ReminderEntity
import com.example.data.ReminderRepeat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

object ReminderScheduler {
    private const val CHANNEL_ID = "karobar_reminders"
    private const val CHANNEL_NAME = "Karobar Reminders"
    private const val CHANNEL_DESC = "Savings goals, bills, and custom Karobar reminders"

    private const val PREFS_NAME = "karobar_scheduled_reminders_cache"
    private const val KEY_REMINDERS_JSON = "active_reminders_json"
    private const val KEY_IS_NEPALI_MODE = "pref_is_nepali_mode"
    private const val KEY_USE_NEPALI_NUMBERING = "pref_use_nepali_numbering"

    internal const val EXTRA_ID = "extra_reminder_id"
    internal const val EXTRA_TITLE = "extra_reminder_title"
    internal const val EXTRA_NOTE = "extra_reminder_note"
    internal const val EXTRA_AMOUNT = "extra_reminder_amount"
    internal const val EXTRA_REPEAT = "extra_reminder_repeat"
    internal const val EXTRA_CATEGORY = "extra_reminder_category"
    internal const val EXTRA_TRIGGER_AT = "extra_reminder_trigger_at"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun schedule(context: Context, reminder: ReminderEntity) {
        if (reminder.id.isBlank()) return
        if (!reminder.active) {
            cancel(context, reminder.id)
            return
        }
        val nextTrigger = computeNextTriggerMillis(
            triggerAtMillis = reminder.triggerAtMillis,
            repeat = reminder.repeat,
            nowMillis = System.currentTimeMillis(),
        ) ?: run {
            removePersistedReminder(context, reminder.id)
            return
        }

        upsertPersistedReminder(
            context = context,
            id = reminder.id,
            title = reminder.title,
            note = reminder.note,
            amount = reminder.amount,
            repeat = reminder.repeat,
            category = reminder.reminderCategory,
            triggerAtMillis = nextTrigger,
        )

        scheduleRaw(
            context = context,
            id = reminder.id,
            title = reminder.title,
            note = reminder.note,
            amount = reminder.amount,
            repeat = reminder.repeat,
            category = reminder.reminderCategory,
            triggerAtMillis = nextTrigger,
        )
    }

    internal fun scheduleRaw(
        context: Context,
        id: String,
        title: String,
        note: String,
        amount: Double,
        repeat: ReminderRepeat,
        category: ReminderCategory,
        triggerAtMillis: Long,
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(appContext, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTE, note)
            putExtra(EXTRA_AMOUNT, amount)
            putExtra(EXTRA_REPEAT, repeat.name)
            putExtra(EXTRA_CATEGORY, category.name)
            putExtra(EXTRA_TRIGGER_AT, triggerAtMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCodeFor(id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    fun cancel(context: Context, reminderId: String) {
        if (reminderId.isBlank()) return
        val appContext = context.applicationContext
        removePersistedReminder(appContext, reminderId)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun syncAll(
        context: Context,
        reminders: List<ReminderEntity>,
        isNepaliMode: Boolean = false,
        useNepaliNumbering: Boolean = true,
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_NEPALI_MODE, isNepaliMode)
            .putBoolean(KEY_USE_NEPALI_NUMBERING, useNepaliNumbering)
            .apply()

        val activeIds = reminders.filter { it.active && it.id.isNotBlank() }.map { it.id }.toSet()
        // Remove stale persisted reminders that are no longer active
        val cached = readPersistedReminders(context)
        cached.keys.filterNot { it in activeIds }.forEach { staleId ->
            cancel(context, staleId)
        }
        reminders.forEach { reminder ->
            if (reminder.active) {
                schedule(context, reminder)
            } else {
                cancel(context, reminder.id)
            }
        }
    }

    internal fun isNepaliModeCached(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_NEPALI_MODE, false)

    internal fun useNepaliNumberingCached(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_USE_NEPALI_NUMBERING, true)

    fun restoreAllAfterBoot(context: Context) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val cached = readPersistedReminders(appContext)
        val updated = LinkedHashMap<String, PersistedReminder>()

        cached.values.forEach { item ->
            val next = computeNextTriggerMillis(
                triggerAtMillis = item.triggerAtMillis,
                repeat = item.repeat,
                nowMillis = now,
            )
            if (next != null) {
                val refreshed = item.copy(triggerAtMillis = next)
                updated[refreshed.id] = refreshed
                scheduleRaw(
                    context = appContext,
                    id = refreshed.id,
                    title = refreshed.title,
                    note = refreshed.note,
                    amount = refreshed.amount,
                    repeat = refreshed.repeat,
                    category = refreshed.category,
                    triggerAtMillis = next,
                )
            }
        }
        writePersistedReminders(appContext, updated)
    }

    internal fun upsertPersistedReminder(
        context: Context,
        id: String,
        title: String,
        note: String,
        amount: Double,
        repeat: ReminderRepeat,
        category: ReminderCategory,
        triggerAtMillis: Long,
    ) {
        val appContext = context.applicationContext
        val map = readPersistedReminders(appContext).toMutableMap()
        map[id] = PersistedReminder(
            id = id,
            title = title,
            note = note,
            amount = amount,
            repeat = repeat,
            category = category,
            triggerAtMillis = triggerAtMillis,
        )
        writePersistedReminders(appContext, map)
    }

    internal fun removePersistedReminder(context: Context, id: String) {
        val appContext = context.applicationContext
        val map = readPersistedReminders(appContext).toMutableMap()
        if (map.remove(id) != null) {
            writePersistedReminders(appContext, map)
        }
    }

    private fun readPersistedReminders(context: Context): Map<String, PersistedReminder> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_REMINDERS_JSON, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<String, PersistedReminder>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", "")
                if (id.isNotBlank()) {
                    map[id] = PersistedReminder(
                        id = id,
                        title = obj.optString("title", "Karobar Reminder"),
                        note = obj.optString("note", ""),
                        amount = obj.optDouble("amount", 0.0),
                        repeat = ReminderRepeat.fromName(obj.optString("repeat", ReminderRepeat.ONCE.name)),
                        category = ReminderCategory.fromName(obj.optString("category", ReminderCategory.SAVINGS.name)),
                        triggerAtMillis = obj.optLong("triggerAtMillis", 0L),
                    )
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun writePersistedReminders(context: Context, map: Map<String, PersistedReminder>) {
        val arr = JSONArray()
        map.values.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("note", item.note)
                    put("amount", item.amount)
                    put("repeat", item.repeat.name)
                    put("category", item.category.name)
                    put("triggerAtMillis", item.triggerAtMillis)
                },
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMINDERS_JSON, arr.toString())
            .apply()
    }

    fun computeNextTriggerMillis(
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        nowMillis: Long,
    ): Long? {
        if (triggerAtMillis > nowMillis) return triggerAtMillis
        return when (repeat) {
            ReminderRepeat.ONCE -> {
                if (nowMillis - triggerAtMillis <= 60_000L) nowMillis + 5_000L else null
            }
            ReminderRepeat.DAILY -> advanceUntilFuture(triggerAtMillis, Calendar.DAY_OF_YEAR, 1, nowMillis)
            ReminderRepeat.WEEKLY -> advanceUntilFuture(triggerAtMillis, Calendar.WEEK_OF_YEAR, 1, nowMillis)
            ReminderRepeat.MONTHLY -> advanceUntilFuture(triggerAtMillis, Calendar.MONTH, 1, nowMillis)
        }
    }

    private fun advanceUntilFuture(baseMillis: Long, field: Int, amount: Int, nowMillis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
        var guard = 0
        while (cal.timeInMillis <= nowMillis && guard < 500) {
            cal.add(field, amount)
            guard++
        }
        return cal.timeInMillis
    }

    internal fun requestCodeFor(id: String): Int = id.hashCode() and 0x7FFFFFFF

    internal fun channelId(): String = CHANNEL_ID

    private data class PersistedReminder(
        val id: String,
        val title: String,
        val note: String,
        val amount: Double,
        val repeat: ReminderRepeat,
        val category: ReminderCategory,
        val triggerAtMillis: Long,
    )
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ReminderScheduler.restoreAllAfterBoot(context)
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(ReminderScheduler.EXTRA_ID).orEmpty()
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
            .ifBlank { "Karobar Reminder" }
        val note = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE).orEmpty()
        val amount = intent.getDoubleExtra(ReminderScheduler.EXTRA_AMOUNT, 0.0)
        val repeat = ReminderRepeat.fromName(
            intent.getStringExtra(ReminderScheduler.EXTRA_REPEAT).orEmpty(),
        )
        val category = ReminderCategory.fromName(
            intent.getStringExtra(ReminderScheduler.EXTRA_CATEGORY).orEmpty(),
        )
        val triggerAt = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_AT, System.currentTimeMillis())

        ReminderScheduler.ensureChannel(context)

        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                ReminderScheduler.requestCodeFor(id),
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val isNepaliMode = ReminderScheduler.isNepaliModeCached(context)
            val useNepaliNumbering = ReminderScheduler.useNepaliNumberingCached(context)
            val amountPrefix = if (amount > 0.0) {
                NepaliCurrencyFormatter.formatRs(
                    amount = amount,
                    useNepaliGrouping = useNepaliNumbering,
                    isNepaliMode = isNepaliMode,
                )
            } else {
                ""
            }
            val bodyText = buildString {
                if (amountPrefix.isNotEmpty()) append(amountPrefix)
                if (note.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(note)
                }
                if (isEmpty()) {
                    if (isNepaliMode) {
                        append("KAROबार बाट ${category.neLabel} रिमाइन्डर")
                    } else {
                        append("${category.enLabel} reminder from KAROबार")
                    }
                }
            }

            val notification = NotificationCompat.Builder(context, ReminderScheduler.channelId())
                .setSmallIcon(R.drawable.ic_notification_karobar)
                .setContentTitle(title)
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context)
                    .notify(ReminderScheduler.requestCodeFor(id), notification)
            }
        }

        if (repeat != ReminderRepeat.ONCE && id.isNotBlank()) {
            val next = ReminderScheduler.computeNextTriggerMillis(
                triggerAtMillis = triggerAt,
                repeat = repeat,
                nowMillis = System.currentTimeMillis() + 1_000L,
            )
            if (next != null) {
                ReminderScheduler.upsertPersistedReminder(
                    context = context,
                    id = id,
                    title = title,
                    note = note,
                    amount = amount,
                    repeat = repeat,
                    category = category,
                    triggerAtMillis = next,
                )
                ReminderScheduler.scheduleRaw(
                    context = context,
                    id = id,
                    title = title,
                    note = note,
                    amount = amount,
                    repeat = repeat,
                    category = category,
                    triggerAtMillis = next,
                )
            }
        } else if (id.isNotBlank()) {
            ReminderScheduler.removePersistedReminder(context, id)
        }
    }
}
