package com.levieby.orbital

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import java.time.Instant

object Reminders {
    const val CHANNEL = "planet_anniversaries"
    fun channel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Planetary anniversaries", NotificationManager.IMPORTANCE_DEFAULT))
    }
    private fun pending(context: Context) = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun restore(context: Context) {
        channel(context)
        val due = EventStore.alarmTime(context)
        val now = Instant.now().toEpochMilli()
        if (due in (now - 86_400_000)..now) {
            ReminderReceiver().onReceive(context, Intent())
        } else schedule(context)
    }
    fun schedule(context: Context, from: Instant = Instant.now().plusMillis(1)) {
        channel(context)
        val manager = context.getSystemService(AlarmManager::class.java)
        val pending = pending(context)
        manager.cancel(pending)
        val method = EventStore.method(context)
        val next = EventStore.load(context).flatMap { event ->
            event.reminders.map { method.next(event, it, from) }
        }.minByOrNull { it.instant }
        EventStore.setAlarmTime(context, next?.instant?.toEpochMilli() ?: 0L)
        if (next != null) manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.instant.toEpochMilli(), pending)
    }
}
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarm = EventStore.alarmTime(context)
        if (alarm <= 0) return
        val now = Instant.now()
        if (now.toEpochMilli() < alarm) { Reminders.schedule(context); return }
        val since = Instant.ofEpochMilli(alarm)
        val method = EventStore.method(context)
        val all = EventStore.load(context).flatMap { event ->
            method.between(listOf(event), event.reminders, since, now.plusMillis(1))
        }
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            val nm = context.getSystemService(NotificationManager::class.java)
            val open = PendingIntent.getActivity(context, 2, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            all.forEach {
                val body = "${it.event.name} · ${it.planet.title} anniversary #${it.number}"
                val n = Notification.Builder(context, Reminders.CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("Time to celebrate!")
                    .setContentText(body).setContentIntent(open).setAutoCancel(true).build()
                nm.notify("${it.event.id}-${it.planet.name}-${it.number}".hashCode(), n)
            }
        }
        Reminders.schedule(context, now.plusMillis(1))
    }
}
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Reminders.restore(context)
}


