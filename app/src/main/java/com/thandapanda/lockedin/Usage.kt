package com.thandapanda.lockedin

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

object Perms {
    fun accessibilityOn(c: Context): Boolean {
        val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return s.contains(c.packageName) && s.contains("BlockerService")
    }
}

object Usage {
    data class Today(
        val total: Long,
        val study: Long,
        val distract: Long,
        val other: Long,
        val top: List<Pair<String, Long>>
    )

    @Suppress("DEPRECATION")
    fun hasAccess(c: Context): Boolean {
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val m = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        return m == AppOpsManager.MODE_ALLOWED
    }

    private fun homePkg(c: Context): String? =
        c.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
        )?.activityInfo?.packageName

    private fun startOfDay(d: LocalDate): Long =
        d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    // package -> foreground ms since midnight
    fun todayMap(c: Context): Map<String, Long> {
        val um = c.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        return um.queryAndAggregateUsageStats(startOfDay(LocalDate.now()), System.currentTimeMillis())
            .mapValues { it.value.totalTimeInForeground }
    }

    fun today(c: Context, top: Int = 6): Today {
        val pm = c.packageManager
        val home = homePkg(c)
        val allowed = Store.studyApps(c)
        val limits = Store.limits(c)
        val rows = todayMap(c)
            .filter { it.value > 0 && it.key != c.packageName && it.key != home }
            .entries.sortedByDescending { it.value }
        var study = 0L
        var dist = 0L
        var other = 0L
        rows.forEach { (pkg, ms) ->
            val cat = try {
                pm.getApplicationInfo(pkg, 0).category
            } catch (_: Exception) {
                -1
            }
            when {
                pkg in allowed -> study += ms
                cat == ApplicationInfo.CATEGORY_SOCIAL || cat == ApplicationInfo.CATEGORY_VIDEO ||
                    cat == ApplicationInfo.CATEGORY_GAME || pkg in limits -> dist += ms
                else -> other += ms
            }
        }
        val named = rows.take(top).map { (pkg, ms) ->
            val label = try {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            } catch (_: Exception) {
                pkg
            }
            label to ms
        }
        return Today(study + dist + other, study, dist, other, named)
    }

    // Screen time for the last 7 days (oldest first, today last).
    fun week(c: Context): List<Long> {
        val um = c.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val home = homePkg(c)
        return (6 downTo 0).map { back ->
            val day = LocalDate.now().minusDays(back.toLong())
            val start = startOfDay(day)
            val end = if (back == 0) System.currentTimeMillis() else startOfDay(day.plusDays(1))
            um.queryAndAggregateUsageStats(start, end).values
                .filter { it.packageName != c.packageName && it.packageName != home }
                .sumOf { it.totalTimeInForeground }
        }
    }
}
