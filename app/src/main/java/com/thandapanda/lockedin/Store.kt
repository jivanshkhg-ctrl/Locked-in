package com.thandapanda.lockedin

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Goal(val id: Long, val title: String, val done: Boolean, val date: String)
data class Chapter(val subject: String, val name: String, val done: Boolean, val weak: Boolean, val doneOn: String = "", val rev: Int = 0)
data class Past(val startMs: Long, val minutes: Int, val mode: String, val tag: String, val done: Boolean)
data class Sched(val id: Int, val title: String, val days: Int, val hour: Int, val minute: Int, val durMin: Int, val on: Boolean, val mode: String = "study")
data class Live(
    val mode: String,       // "rest" or "study"
    val type: String,       // "countdown", "stopwatch" or "pomodoro"
    val phase: String,      // "focus", "break" or "long"
    val elapsed: Long,
    val remaining: Long,    // -1 for stopwatch
    val phaseTotal: Long,
    val round: Int,
    val rounds: Int,
    val paused: Boolean,
    val tag: String
)

object Store {
    private fun sp(c: Context) = c.getSharedPreferences("lockedin", Context.MODE_PRIVATE)

    fun today(): String = LocalDate.now().toString()

    fun daysUntil(date: String): Int? = try {
        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(date.trim())).toInt()
    } catch (e: Exception) {
        null
    }

    // ---------- generic helpers ----------
    fun flag(c: Context, k: String, d: Boolean = false): Boolean = sp(c).getBoolean("f_$k", d)
    fun setFlag(c: Context, k: String, v: Boolean) {
        sp(c).edit().putBoolean("f_$k", v).apply()
    }

    fun getInt(c: Context, k: String, d: Int): Int = sp(c).getInt("i_$k", d)
    fun setInt(c: Context, k: String, v: Int) {
        sp(c).edit().putInt("i_$k", v).apply()
    }

    fun getStr(c: Context, k: String, d: String = ""): String = sp(c).getString("s_$k", d) ?: d
    fun setStr(c: Context, k: String, v: String) {
        sp(c).edit().putString("s_$k", v).apply()
    }

    fun list(c: Context, k: String): List<String> {
        val a = JSONArray(sp(c).getString("l_$k", "[]"))
        return (0 until a.length()).map { a.getString(it) }
    }
    fun setList(c: Context, k: String, v: List<String>) {
        sp(c).edit().putString("l_$k", JSONArray(v).toString()).apply()
    }

    // ---------- live session ----------
    fun mode(c: Context): String = sp(c).getString("mode", "none") ?: "none"

    fun startSession(
        c: Context, mode: String, type: String, durMin: Int, tag: String,
        pf: Int = 25, pb: Int = 5, pl: Int = 15
    ) {
        sp(c).edit()
            .putString("mode", mode).putString("timerType", type)
            .putLong("startMs", System.currentTimeMillis())
            .putInt("durMin", durMin).putString("tag", tag)
            .putInt("pf", pf).putInt("pb", pb).putInt("pl", pl)
            .putLong("pausedAt", 0L).putLong("pausedTotal", 0L)
            .apply()
    }

    fun startMs(c: Context): Long = sp(c).getLong("startMs", 0L)

    fun pause(c: Context) {
        sp(c).edit().putLong("pausedAt", System.currentTimeMillis()).apply()
    }

    fun resume(c: Context) {
        val s = sp(c)
        val p = s.getLong("pausedAt", 0L)
        if (p > 0) {
            s.edit()
                .putLong("pausedTotal", s.getLong("pausedTotal", 0L) + (System.currentTimeMillis() - p))
                .putLong("pausedAt", 0L).apply()
        }
    }

    fun live(c: Context): Live? {
        val s = sp(c)
        val mode = s.getString("mode", "none") ?: "none"
        if (mode == "none") return null
        val start = s.getLong("startMs", 0L)
        val pausedAt = s.getLong("pausedAt", 0L)
        val ref = if (pausedAt > 0) pausedAt else System.currentTimeMillis()
        val el = (ref - start - s.getLong("pausedTotal", 0L)).coerceAtLeast(0L)
        val type = s.getString("timerType", "stopwatch") ?: "stopwatch"
        val tag = s.getString("tag", "") ?: ""
        val paused = pausedAt > 0
        return when (type) {
            "countdown" -> {
                val total = s.getInt("durMin", 25) * 60000L
                Live(mode, type, "focus", el, (total - el).coerceAtLeast(0L), total, 0, 0, paused, tag)
            }
            "pomodoro" -> {
                val f = s.getInt("pf", 25) * 60000L
                val b = s.getInt("pb", 5) * 60000L
                val l = s.getInt("pl", 15) * 60000L
                val cycle = 4 * f + 3 * b + l
                var p = el % cycle
                var done = ((el / cycle) * 4).toInt()
                var phase = "focus"
                var rem = f
                var tot = f
                var round = 1
                for (r in 1..4) {
                    round = r
                    if (p < f) {
                        phase = "focus"; tot = f; rem = f - p
                        break
                    }
                    p -= f
                    done++
                    val br = if (r < 4) b else l
                    if (p < br) {
                        phase = if (r < 4) "break" else "long"
                        tot = br; rem = br - p
                        break
                    }
                    p -= br
                }
                Live(mode, type, phase, el, rem, tot, round, done, paused, tag)
            }
            else -> Live(mode, type, "focus", el, -1L, 0L, 0, 0, paused, tag)
        }
    }

    // What the blocker should enforce right now: "none", "rest" or "study".
    fun blocking(c: Context): String {
        val l = live(c) ?: return "none"
        if (l.paused || l.phase != "focus") return "none"
        if (l.type == "countdown" && l.remaining <= 0) return "none"
        return l.mode
    }

    // True while a strict session is running: blocking settings are locked.
    fun locked(c: Context): Boolean = strict(c) && blocking(c) != "none"

    fun finishSession(c: Context, completed: Boolean) {
        val l = live(c) ?: return
        val mins = (l.elapsed / 60000).toInt()
        if (mins >= 1) {
            addHistory(c, Past(startMs(c), mins, l.mode, l.tag, completed))
            if (l.mode == "study" && mins >= 10) markDoneToday(c)
            val gain = if (l.mode == "study") mins else 0
            sp(c).edit().putString("summary", "${l.mode}|$mins|${l.tag.replace("|", " ")}|$completed|$gain").apply()
        }
        sp(c).edit().putString("mode", "none").putLong("startMs", 0L)
            .putLong("pausedAt", 0L).putLong("pausedTotal", 0L).apply()
        Sound.stop()
    }

    // ---------- history ----------
    fun history(c: Context): List<Past> {
        val a = JSONArray(sp(c).getString("history", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Past(o.getLong("s"), o.getInt("m"), o.getString("mode"), o.getString("tag"), o.getBoolean("d"))
        }
    }
    private fun addHistory(c: Context, p: Past) {
        val a = JSONArray()
        (listOf(p) + history(c)).take(300).forEach {
            a.put(JSONObject().put("s", it.startMs).put("m", it.minutes).put("mode", it.mode).put("tag", it.tag).put("d", it.done))
        }
        sp(c).edit().putString("history", a.toString()).apply()
    }

    fun xp(c: Context): Int =
        history(c).filter { it.mode == "study" }.sumOf { it.minutes } + goals(c).count { it.done } * 10

    // ---------- settings ----------
    fun strict(c: Context): Boolean = sp(c).getBoolean("strict", true)
    fun setStrict(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("strict", v).apply()
    }

    fun restEvery(c: Context): Int = sp(c).getInt("restEvery", 5)
    fun setRestEvery(c: Context, v: Int) {
        sp(c).edit().putInt("restEvery", v).apply()
    }

    fun apiKey(c: Context): String = sp(c).getString("apiKey", "") ?: ""
    fun setApiKey(c: Context, v: String) {
        sp(c).edit().putString("apiKey", v).apply()
    }

    fun date(c: Context, key: String): String = sp(c).getString("d_$key", "") ?: ""
    fun setDate(c: Context, key: String, v: String) {
        sp(c).edit().putString("d_$key", v).apply()
    }

    fun studyApps(c: Context): Set<String> =
        sp(c).getStringSet("studyApps", setOf("com.google.android.youtube")) ?: emptySet()
    fun setStudyApps(c: Context, s: Set<String>) {
        sp(c).edit().putStringSet("studyApps", HashSet(s)).apply()
    }

    fun limits(c: Context): Map<String, Int> {
        val o = JSONObject(sp(c).getString("limits", "{}"))
        return o.keys().asSequence().associateWith { o.getInt(it) }
    }
    fun setLimits(c: Context, m: Map<String, Int>) {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        sp(c).edit().putString("limits", o.toString()).apply()
    }

    // ---------- distraction counter ----------
    fun addBlock(c: Context) {
        val k = "blk_" + today()
        sp(c).edit().putInt(k, sp(c).getInt(k, 0) + 1).apply()
    }
    fun blocks(c: Context): Int = sp(c).getInt("blk_" + today(), 0)

    // ---------- goals ----------
    fun goals(c: Context): List<Goal> {
        val a = JSONArray(sp(c).getString("goals", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Goal(o.getLong("id"), o.getString("title"), o.getBoolean("done"), o.getString("date"))
        }
    }
    fun saveGoals(c: Context, l: List<Goal>) {
        val a = JSONArray()
        l.takeLast(400).forEach {
            a.put(JSONObject().put("id", it.id).put("title", it.title).put("done", it.done).put("date", it.date))
        }
        sp(c).edit().putString("goals", a.toString()).apply()
    }

    // ---------- chapters ----------
    fun chapters(c: Context): List<Chapter> {
        val raw = sp(c).getString("chapters", null)
        if (raw == null) {
            val s = seed()
            saveChapters(c, s)
            return s
        }
        val a = JSONArray(raw)
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Chapter(o.getString("subject"), o.getString("name"), o.getBoolean("done"), o.getBoolean("weak"), o.optString("on", ""), o.optInt("rev", 0))
        }
    }
    fun saveChapters(c: Context, l: List<Chapter>) {
        val a = JSONArray()
        l.forEach {
            a.put(JSONObject().put("subject", it.subject).put("name", it.name).put("done", it.done).put("weak", it.weak).put("on", it.doneOn).put("rev", it.rev))
        }
        sp(c).edit().putString("chapters", a.toString()).apply()
    }

    // Starter list (CBSE-style). Edit freely in the Plan tab - boards and years differ.
    private fun seed(): List<Chapter> {
        val m = linkedMapOf(
            "Maths" to listOf(
                "Real Numbers", "Polynomials", "Pair of Linear Equations", "Quadratic Equations",
                "Arithmetic Progressions", "Triangles", "Coordinate Geometry", "Introduction to Trigonometry",
                "Some Applications of Trigonometry", "Circles", "Areas Related to Circles",
                "Surface Areas and Volumes", "Statistics", "Probability"
            ),
            "Science" to listOf(
                "Chemical Reactions and Equations", "Acids, Bases and Salts", "Metals and Non-metals",
                "Carbon and its Compounds", "Life Processes", "Control and Coordination",
                "How do Organisms Reproduce", "Heredity", "Light - Reflection and Refraction",
                "The Human Eye and the Colourful World", "Electricity", "Magnetic Effects of Electric Current",
                "Our Environment"
            ),
            "SST - History" to listOf(
                "Rise of Nationalism in Europe", "Nationalism in India", "Making of a Global World",
                "Age of Industrialisation", "Print Culture and the Modern World"
            ),
            "SST - Geography" to listOf(
                "Resources and Development", "Forest and Wildlife Resources", "Water Resources",
                "Agriculture", "Minerals and Energy Resources", "Manufacturing Industries",
                "Lifelines of National Economy"
            ),
            "SST - Civics" to listOf(
                "Power-sharing", "Federalism", "Gender, Religion and Caste", "Political Parties",
                "Outcomes of Democracy"
            ),
            "SST - Economics" to listOf(
                "Development", "Sectors of the Indian Economy", "Money and Credit",
                "Globalisation and the Indian Economy", "Consumer Rights"
            )
        )
        return m.flatMap { (s, l) -> l.map { Chapter(s, it, false, false) } }
    }

    // ---------- schedules ----------
    fun schedules(c: Context): List<Sched> {
        val a = JSONArray(sp(c).getString("schedules", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Sched(o.getInt("id"), o.getString("title"), o.getInt("days"), o.getInt("h"), o.getInt("m"), o.getInt("dur"), o.getBoolean("on"), o.optString("mode", "study"))
        }
    }
    fun saveSchedules(c: Context, l: List<Sched>) {
        val a = JSONArray()
        l.forEach {
            a.put(JSONObject().put("id", it.id).put("title", it.title).put("days", it.days)
                .put("h", it.hour).put("m", it.minute).put("dur", it.durMin).put("on", it.on).put("mode", it.mode))
        }
        sp(c).edit().putString("schedules", a.toString()).apply()
    }

    // ---------- saved AI notes ----------
    fun notes(c: Context): Map<String, String> {
        val o = JSONObject(sp(c).getString("notes", "{}"))
        return o.keys().asSequence().associateWith { o.getString(it) }
    }
    fun saveNote(c: Context, key: String, html: String) {
        val m = LinkedHashMap(notes(c))
        m.remove(key)
        m[key] = html
        while (m.size > 25) m.remove(m.keys.first())
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        sp(c).edit().putString("notes", o.toString()).apply()
    }

    // ---------- session summary (shown once after a session ends) ----------
    fun summary(c: Context): List<String>? {
        val v = sp(c).getString("summary", "") ?: ""
        return if (v.isEmpty()) null else v.split("|", limit = 5)
    }
    fun clearSummary(c: Context) {
        sp(c).edit().putString("summary", "").apply()
    }

    // ---------- spaced revision: 1, 3, 7, 15 and 30 days after a chapter is finished ----------
    val REV = listOf(1, 3, 7, 15, 30)

    fun dueRevisions(c: Context): List<Chapter> {
        val today = LocalDate.now()
        return chapters(c).filter {
            it.done && it.doneOn.isNotEmpty() && it.rev < REV.size &&
                try {
                    !LocalDate.parse(it.doneOn).plusDays(REV[it.rev].toLong()).isAfter(today)
                } catch (e: Exception) {
                    false
                }
        }
    }

    fun markRevised(c: Context, ch: Chapter) {
        saveChapters(c, chapters(c).map {
            if (it.subject == ch.subject && it.name == ch.name) it.copy(rev = it.rev + 1, doneOn = today()) else it
        })
    }

    // ---------- streak / summary ----------
    private fun doneDays(c: Context): Set<String> = sp(c).getStringSet("doneDays", emptySet()) ?: emptySet()
    fun markDoneToday(c: Context) {
        sp(c).edit().putStringSet("doneDays", HashSet(doneDays(c) + today())).apply()
    }
    fun streak(c: Context): Int {
        val days = doneDays(c)
        var d = LocalDate.now()
        if (d.toString() !in days) d = d.minusDays(1)
        var n = 0
        while (d.toString() in days) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    fun todaySummary(c: Context): String {
        val pending = goals(c).filter { it.date == today() && !it.done }.map { it.title }
        if (pending.isNotEmpty()) return pending.take(3).joinToString("  •  ")
        val ch = chapters(c).filter { !it.done }.sortedByDescending { it.weak }.take(2)
            .map { "${it.subject}: ${it.name}" }
        return if (ch.isEmpty()) "Add your goals in the Plan tab" else ch.joinToString("  •  ")
    }
}
