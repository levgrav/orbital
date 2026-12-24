package com.levieby.orbital.data

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import com.levieby.orbital.MainActivity
import com.levieby.orbital.ReminderReceiver
import com.levieby.orbital.domain.*
import java.time.Instant

class AndroidAlarm(private val context: Context, private val prefs: SharedPreferences) : Alarm {
    override val due: Instant?
        get() = prefs.getLong("alarm", 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli)

    override fun replace(instant: Instant?) {
        val manager = requireNotNull(context.getSystemService(AlarmManager::class.java))
        val pending =
            PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, ReminderReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        // Reusing the same PendingIntent replaces an existing alarm without a cancellation gap.
        if (instant == null) manager.cancel(pending)
        else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, instant.toEpochMilli(), pending)
        check(prefs.edit().putLong("alarm", instant?.toEpochMilli() ?: 0L).commit())
    }
}

class AndroidNotifier(private val context: Context) : CelebrationNotifier {
    private val channel = "planet_anniversaries"
    private val manager = requireNotNull(context.getSystemService(NotificationManager::class.java))

    init {
        manager.createNotificationChannel(
            NotificationChannel(
                channel,
                "Planetary anniversaries",
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        )
    }

    override fun notify(anniversary: Anniversary) {
        if (
            Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
        )
            return
        val open =
            PendingIntent.getActivity(
                context,
                2,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        with(anniversary) {
            val notification =
                Notification.Builder(context, channel)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle(
                        if (basis == Basis.MEAN) "Time to celebrate! (mean estimate)"
                        else if (planet.small && basis == Basis.JPL)
                            "Time to celebrate! (Horizons estimate)"
                        else "Time to celebrate!"
                    )
                    .setVisibility(Notification.VISIBILITY_PRIVATE)
                    .setPublicVersion(
                        Notification.Builder(context, channel)
                            .setSmallIcon(android.R.drawable.ic_popup_reminder)
                            .setContentTitle("Orbital celebration")
                            .build()
                    )
                    .setContentText("${event.name} · ${planet.title} anniversary #$number")
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build()
            manager.notify("${event.id}-${planet.name}-$number".hashCode(), notification)
        }
    }
}
