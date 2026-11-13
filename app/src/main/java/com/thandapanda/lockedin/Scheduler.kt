package com.thandapanda.lockedin

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.admin.DeviceAdminReceiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZoneId

// Weekly schedule: Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64 in Sched.days
object Scheduler {
    fun nextTrigger(s: Sched): Long? {
        val now = System.currentTimeMillis()
        for (off in 0..7) {
            val d = LocalDate.now().plusDays(off.toLong())
            val bit = 1 shl (d.dayOfWeek.value - 1)
            if ((s.days and bit) == 0) continue
            val t = d.atTime(s.hour, s.minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (t > now + 30_000) return t
        }
        return null
    }

    private fun pi(c: Context, id: Int): PendingIntent =
        PendingIntent.getBroadcast(
            c, id, Intent(c, ScheduleReceiver::class.java).putExtra("id", id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    fun cancel(c: Context, id: Int) {
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(c, id))
    }

    fun rescheduleAll(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        Store.schedules(c).forEach { s ->
            val t = if (s.on) nextTrigger(s) else null
            if (t != null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi(c, s.id))
            else am.cancel(pi(c, s.id))
        }
    }
}

class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getIntExtra("id", -1)
        val s = Store.schedules(c).firstOrNull { it.id == id && it.on }
        if (s != null && Store.live(c) == null) {
            Store.startSession(c, if (s.mode == "rest") "rest" else "study", "countdown", s.durMin, s.title)
            Notifier.createChannels(c)
            Notifier.show(c, 3, Notifier.CH_REST, if (s.mode == "rest") "Detox started" else "Scheduled focus started", "${s.title} - ${s.durMin} min")
        }
        Scheduler.rescheduleAll(c)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Scheduler.rescheduleAll(c)
    }
}

// Lets you turn on "uninstall protection": while this admin is active, the app can't be uninstalled
// until the admin is switched off in Settings (which is blocked during strict focus sessions).
class AdminReceiver : DeviceAdminReceiver()
