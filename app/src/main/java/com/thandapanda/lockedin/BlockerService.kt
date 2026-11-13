package com.thandapanda.lockedin

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

// The brain of LockedIn. It watches which app / page is open and enforces your rules.
// It never records, stores or uploads what is on your screen.
class BlockerService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastLock = 0L
    private var lastScan = 0L
    private var lastToast = 0L
    private var curPkg = ""
    private var curSince = 0L
    private var ytBadSince = 0L
    private var sessionKey = 0L
    private var lastBucket = 0L
    private var lastPhase = ""
    private var lastOngoing = 0L
    private var usage: Map<String, Long> = emptyMap()
    private var usageAt = 0L
    private var ownDay = ""
    private val own = HashMap<String, Long>()

    private val ticker = object : Runnable {
        override fun run() {
            try {
                tickSession()
                enforceCurrent()
            } catch (_: Exception) {
            }
            handler.postDelayed(this, 5000)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Notifier.createChannels(this)
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null) return
        val pkg = e.packageName?.toString() ?: return
        when (e.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> onWindow(pkg)
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> if (pkg == curPkg) scanContent(pkg)
        }
    }

    // ------------------------------------------------------------------ windows

    private fun onWindow(pkg: String) {
        if (pkg == packageName || pkg in SYSTEM) return
        val home = homePkg()
        if (pkg == home) {
            flushCurrent()
            curPkg = ""
            return
        }
        if (pkg == keyboardPkg() || pkg == dialerPkg()) return
        if (pkg != curPkg) {
            flushCurrent()
            curPkg = pkg
            curSince = System.currentTimeMillis()
        }
        val mode = Store.blocking(this)
        if (mode != "none" && !allowedInMode(pkg, mode)) {
            block(
                if (mode == "rest") "You're resting. Nothing else right now"
                else "Study focus is on. That app is blocked"
            )
            return
        }
        if (overLimit(pkg)) {
            block("Daily limit reached for ${labelOf(pkg)} (${Store.limits(this)[pkg]} min)")
            return
        }
        scanContent(pkg)
    }

    private fun allowedInMode(pkg: String, mode: String): Boolean {
        if (pkg == "com.android.settings" || pkg in INSTALLERS) return !Store.strict(this)
        return mode == "study" && pkg in Store.studyApps(this)
    }

    private fun block(reason: String) {
        val now = System.currentTimeMillis()
        if (now - lastLock < 1500) return
        lastLock = now
        Store.addBlock(this)
        performGlobalAction(GLOBAL_ACTION_HOME)
        try {
            startActivity(
                Intent(this, LockActivity::class.java)
                    .putExtra("reason", reason)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------------ usage / limits

    private fun flushCurrent() {
        if (curPkg.isEmpty()) return
        val today = Store.today()
        if (ownDay != today) {
            own.clear()
            ownDay = today
        }
        own[curPkg] = (own[curPkg] ?: 0L) + (System.currentTimeMillis() - curSince)
        curSince = System.currentTimeMillis()
    }

    private fun usedMs(pkg: String): Long {
        val now = System.currentTimeMillis()
        if (now - usageAt > 20_000) {
            usage = if (Usage.hasAccess(this)) Usage.todayMap(this) else emptyMap()
            usageAt = now
        }
        val live = if (pkg == curPkg) now - curSince else 0L
        return maxOf(usage[pkg] ?: 0L, (own[pkg] ?: 0L) + live)
    }

    private fun overLimit(pkg: String): Boolean {
        val lim = Store.limits(this)[pkg] ?: return false
        return usedMs(pkg) >= lim * 60_000L
    }

    private fun labelOf(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }

    // ------------------------------------------------------------------ page content (best effort)

    private fun scanContent(pkg: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastScan < 700) return
        val shortsOn = when (pkg) {
            YT -> Store.flag(this, "yt")
            IG -> Store.flag(this, "ig")
            SNAP -> Store.flag(this, "snap")
            FB -> Store.flag(this, "fb")
            else -> false
        }
        val urlId = URL_IDS[pkg]
        val ytStudy = pkg == YT && Store.blocking(this) == "study" && Store.flag(this, "ytonly") &&
            Store.list(this, "ytChannels").isNotEmpty()
        if (!shortsOn && urlId == null && !ytStudy) return
        lastScan = now
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        if (shortsOn && isShorts(pkg, root)) {
            Store.addBlock(this)
            performGlobalAction(GLOBAL_ACTION_BACK)
            toastOnce("Shorts / Reels blocked")
            return
        }
        if (urlId != null) {
            checkBrowser(root, urlId)
            return
        }
        if (ytStudy) checkYoutube(root)
    }

    private fun isShorts(pkg: String, root: AccessibilityNodeInfo): Boolean {
        val tokens = when (pkg) {
            YT -> listOf("reel_player_page_container", "reel_recycler", "shorts_player")
            IG -> listOf("clips_viewer", "clips_swipe_refresh", "reel_viewer")
            SNAP -> listOf("spotlight")
            else -> listOf("reels_viewer", "reel_viewer", "fb_reels")
        }
        val q = ArrayDeque<AccessibilityNodeInfo>()
        q.add(root)
        var n = 0
        while (q.isNotEmpty() && n < 600) {
            val node = q.removeFirst()
            n++
            val id = node.viewIdResourceName
            if (id != null && tokens.any { id.contains(it, ignoreCase = true) }) return true
            for (i in 0 until node.childCount) node.getChild(i)?.let { q.add(it) }
        }
        return false
    }

    private fun checkBrowser(root: AccessibilityNodeInfo, urlId: String) {
        val adult = Store.flag(this, "adult")
        val bl = Store.list(this, "webBlock")
        val study = Store.blocking(this) == "study" && Store.flag(this, "webstudy")
        val al = Store.list(this, "webAllow")
        if (!adult && bl.isEmpty() && !(study && al.isNotEmpty())) return
        val node = root.findAccessibilityNodeInfosByViewId(urlId).firstOrNull() ?: return
        if (node.isFocused) return
        val host = hostOf(node.text?.toString() ?: return)
        if (host.isEmpty() || !host.contains('.')) return
        when {
            adult && ADULT.any { host.contains(it) } -> block("Adult site blocked")
            bl.any { matches(host, it) } -> block("$host is blocked")
            study && al.isNotEmpty() && al.none { matches(host, it) } -> block("$host isn't on your study sites")
        }
    }

    private fun checkYoutube(root: AccessibilityNodeInfo) {
        val channels = Store.list(this, "ytChannels")
        val texts = ArrayList<String>()
        var watch = false
        val q = ArrayDeque<AccessibilityNodeInfo>()
        q.add(root)
        var n = 0
        while (q.isNotEmpty() && n < 500) {
            val node = q.removeFirst()
            n++
            val id = node.viewIdResourceName
            if (id != null && (id.contains("watch_while") || id.contains("watch_player") || id.contains("player_view"))) watch = true
            node.text?.toString()?.let { texts.add(it) }
            node.contentDescription?.toString()?.let { texts.add(it) }
            for (i in 0 until node.childCount) node.getChild(i)?.let { q.add(it) }
        }
        if (!watch || texts.size < 25) {
            ytBadSince = 0L
            return
        }
        val ok = channels.any { ch -> texts.any { it.contains(ch, ignoreCase = true) } }
        if (ok) {
            ytBadSince = 0L
            return
        }
        val now = System.currentTimeMillis()
        if (ytBadSince == 0L) {
            ytBadSince = now
        } else if (now - ytBadSince > 2500) {
            ytBadSince = 0L
            block("This channel isn't on your study list")
        }
    }

    private fun hostOf(raw: String): String {
        val s = raw.trim().lowercase()
        if (s.contains(' ')) return ""
        return s.removePrefix("https://").removePrefix("http://")
            .substringBefore('/').substringBefore('?').removePrefix("www.").removePrefix("m.")
    }

    private fun matches(host: String, domain: String): Boolean {
        val d = domain.trim().lowercase().removePrefix("www.")
        return d.isNotEmpty() && (host == d || host.endsWith(".$d"))
    }

    private fun toastOnce(msg: String) {
        val now = System.currentTimeMillis()
        if (now - lastToast < 3000) return
        lastToast = now
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    // ------------------------------------------------------------------ session ticker

    private fun tickSession() {
        val pm = getSystemService(PowerManager::class.java)
        if (pm != null && !pm.isInteractive && curPkg.isNotEmpty()) {
            flushCurrent() // screen is off: stop counting app time
        }
        val lv = Store.live(this)
        if (lv == null) {
            if (lastOngoing != 0L) {
                Notifier.clearOngoing(this)
                lastOngoing = 0L
            }
            return
        }
        val now = System.currentTimeMillis()
        val key = Store.startMs(this)
        if (key != sessionKey) {
            sessionKey = key
            lastBucket = lv.elapsed / (Store.restEvery(this) * 60_000L)
            lastPhase = ""
            lastOngoing = 0L
        }

        if (lv.type == "countdown" && lv.remaining <= 0 && !lv.paused) {
            val mins = (lv.elapsed / 60000).toInt()
            Store.finishSession(this, true)
            Notifier.clearOngoing(this)
            lastOngoing = 0L
            Notifier.show(this, 4, Notifier.CH_REST, "Session complete", "$mins min done. Great work - take a short break!")
            return
        }

        if (lv.type == "pomodoro") {
            val k = "${lv.phase}${lv.rounds}"
            if (k != lastPhase) {
                if (lastPhase.isNotEmpty()) {
                    val (t, b) = when (lv.phase) {
                        "break" -> "Break time" to "Phone is free for a few minutes."
                        "long" -> "Long break" to "You earned it. Stretch and drink water."
                        else -> "Back to focus" to "Round ${lv.round} of 4 - apps are locked again."
                    }
                    Notifier.show(this, 5, Notifier.CH_REST, t, b)
                }
                lastPhase = k
            }
        }

        if (lv.mode == "rest" && !lv.paused && !lv.tag.startsWith("Bedtime")) {
            val bucket = lv.elapsed / (Store.restEvery(this) * 60_000L)
            if (bucket > lastBucket) {
                lastBucket = bucket
                val mins = lv.elapsed / 60000
                Notifier.show(
                    this, 10, Notifier.CH_REST, "You've been resting $mins min",
                    Quotes.nudge(mins.toInt()) + "\nToday: " + Store.todaySummary(this)
                )
            }
        }

        if (now - lastOngoing > 30_000) {
            lastOngoing = now
            val label = when {
                lv.paused -> "Paused"
                lv.mode == "rest" -> "Resting " + (lv.elapsed / 60000) + " min"
                lv.type == "pomodoro" -> (if (lv.phase == "focus") "Focus" else "Break") + " - round ${lv.round}/4"
                lv.remaining >= 0 -> ((lv.remaining / 60000) + 1).toString() + " min left"
                else -> "Focus " + (lv.elapsed / 60000) + " min"
            }
            Notifier.ongoing(this, "LockedIn • $label", Store.todaySummary(this))
        }
    }

    // Catches the case where a session starts (e.g. scheduled) while you are already inside an app,
    // and apps that cross their daily limit while open.
    private fun enforceCurrent() {
        if (curPkg.isEmpty()) return
        val pm = getSystemService(PowerManager::class.java)
        if (pm != null && !pm.isInteractive) return
        val mode = Store.blocking(this)
        if (mode != "none" && !allowedInMode(curPkg, mode)) {
            block(
                if (mode == "rest") "You're resting. Nothing else right now"
                else "Study focus is on. That app is blocked"
            )
            return
        }
        if (overLimit(curPkg)) block("Daily limit reached for ${labelOf(curPkg)} (${Store.limits(this)[curPkg]} min)")
    }

    // ------------------------------------------------------------------ helpers

    private fun homePkg(): String? =
        packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
        )?.activityInfo?.packageName

    private fun dialerPkg(): String? = try {
        getSystemService(TelecomManager::class.java)?.defaultDialerPackage
    } catch (_: Exception) {
        null
    }

    private fun keyboardPkg(): String? =
        Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore("/")

    companion object {
        private const val YT = "com.google.android.youtube"
        private const val IG = "com.instagram.android"
        private const val SNAP = "com.snapchat.android"
        private const val FB = "com.facebook.katana"

        private val SYSTEM = setOf(
            "android", "com.android.systemui", "com.android.phone", "com.android.incallui",
            "com.samsung.android.incallui", "com.android.emergency",
            "com.google.android.permissioncontroller", "com.android.permissioncontroller"
        )

        private val INSTALLERS = setOf(
            "com.android.packageinstaller", "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller"
        )

        private val URL_IDS = mapOf(
            "com.android.chrome" to "com.android.chrome:id/url_bar",
            "com.brave.browser" to "com.brave.browser:id/url_bar",
            "com.microsoft.emmx" to "com.microsoft.emmx:id/url_bar",
            "org.mozilla.firefox" to "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.sec.android.app.sbrowser" to "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "com.opera.browser" to "com.opera.browser:id/url_field",
            "com.duckduckgo.mobile.android" to "com.duckduckgo.mobile.android:id/omnibarTextInput"
        )

        private val ADULT = listOf(
            "porn", "xvideos", "xnxx", "xhamster", "redtube", "youporn", "onlyfans",
            "brazzers", "xxx", "hentai", "chaturbate", "stripchat", "spankbang"
        )
    }
}
