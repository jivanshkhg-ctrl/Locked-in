package com.thandapanda.lockedin

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

fun loadApps(c: Context): List<Pair<String, String>> {
    val pm = c.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        .filter { it.second != c.packageName }
        .distinctBy { it.second }
        .sortedBy { it.first.lowercase() }
}

fun appLabel(c: Context, pkg: String): String = try {
    c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString()
} catch (_: Exception) {
    pkg
}

// A glass dialog that matches the rest of the app (replaces the stock AlertDialog).
@Composable
fun GDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.linearGradient(listOf(Color(0xFF26272C), Color(0xFF0E0E10))))
                .border(1.dp, Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x11FFFFFF))), shape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                CloseX(onDismiss)
            }
            content()
        }
    }
}

@Composable
fun AppDialog(title: String, multi: Boolean, selected: Set<String>, onDone: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val c = LocalContext.current
    val apps = remember { loadApps(c) }
    var sel by remember { mutableStateOf(selected) }
    var q by remember { mutableStateOf("") }
    GDialog(title, onDismiss) {
        GField(q, { q = it }, "Search apps")
        LazyColumn(Modifier.heightIn(max = 340.dp)) {
            items(apps.filter { it.first.contains(q, ignoreCase = true) }, key = { it.second }) { (label, pkg) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .press {
                            if (multi) sel = if (pkg in sel) sel - pkg else sel + pkg
                            else onDone(setOf(pkg))
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (multi) GCheck(pkg in sel) { sel = if (it) sel + pkg else sel - pkg }
                    Text(label, Modifier.weight(1f).padding(start = if (multi) 4.dp else 8.dp))
                }
            }
        }
        if (multi) PillButton("Done (${sel.size} selected)", Modifier.fillMaxWidth(), icon = I.Check) { onDone(sel) }
    }
}

@Composable
fun ListEditor(key: String, hint: String, locked: Boolean) {
    val c = LocalContext.current
    var items by remember { mutableStateOf(Store.list(c, key)) }
    var txt by remember { mutableStateOf("") }
    items.forEach { item ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(item, Modifier.weight(1f))
            if (!locked) CloseX {
                items = items - item
                Store.setList(c, key, items)
            }
        }
    }
    if (!locked) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GField(txt, { txt = it }, hint, Modifier.weight(1f))
            PillButton("Add", icon = I.Plus, filled = false) {
                val v = txt.trim()
                if (v.isNotEmpty() && v !in items) {
                    items = items + v
                    Store.setList(c, key, items)
                }
                txt = ""
            }
        }
    }
}

// ================================================================== BLOCK
@Composable
fun BlockScreen(tick: Int) {
    val c = LocalContext.current
    val locked = Store.locked(c)
    var studyPick by remember { mutableStateOf(false) }
    var limitPick by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    var limits by remember { mutableStateOf(Store.limits(c)) }
    var studyApps by remember { mutableStateOf(Store.studyApps(c)) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Block", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.enter(0))
        if (locked) {
            Glass(Modifier.enter(0)) {
                SectionTitle(I.Lock, "Locked right now", "Lists and limits can't change until your session ends.")
            }
        }

        Glass(Modifier.enter(1)) {
            SectionTitle(I.Book, "Allowed in study focus", "${studyApps.size} apps allowed - everything else is blocked")
            studyApps.take(6).forEach { Text(appLabel(c, it), fontSize = 13.sp, color = Snow) }
            if (studyApps.size > 6) Text("+ ${studyApps.size - 6} more", color = Mist, fontSize = 12.sp)
            PillButton("Choose apps", Modifier.fillMaxWidth(), icon = I.Pen, filled = false, enabled = !locked) { studyPick = true }
        }

        Glass(Modifier.enter(2)) {
            SectionTitle(I.Hourglass, "Daily app limits", "When time is up the app is blocked until tomorrow")
            limits.forEach { (pkg, min) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(appLabel(c, pkg), Modifier.weight(1f))
                    Text("$min min", color = Mist)
                    if (!locked) CloseX {
                        limits = limits - pkg
                        Store.setLimits(c, limits)
                    }
                }
            }
            val p = pending
            if (p != null) {
                Text("Limit for ${appLabel(c, p)}:", color = Mist)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(10, 15, 30, 45, 60, 90, 120)) { m ->
                        Chip("$m min", false) {
                            limits = limits + (p to m)
                            Store.setLimits(c, limits)
                            pending = null
                        }
                    }
                }
            }
            PillButton("Add app limit", Modifier.fillMaxWidth(), icon = I.Plus, filled = false, enabled = !locked) { limitPick = true }
        }

        Glass(Modifier.enter(3)) {
            SectionTitle(I.Video, "Reels and Shorts blocker", "Blocks the feed, keeps the rest of the app usable")
            FlagRow("yt", "YouTube Shorts", "", locked)
            FlagRow("ig", "Instagram Reels", "", locked)
            FlagRow("snap", "Snapchat Spotlight", "", locked)
            FlagRow("fb", "Facebook Reels", "", locked)
            Text("Works best on updated apps; an app update can break detection.", color = Mist, fontSize = 11.sp)
        }

        Glass(Modifier.enter(4)) {
            SectionTitle(I.Play, "YouTube study mode", "Only the channels you trust")
            FlagRow("ytonly", "Only my study channels", "During study focus other channels are closed after a moment.", locked)
            Text("Channel names (as shown under the video)", color = Mist, fontSize = 12.sp)
            ListEditor("ytChannels", "e.g. Physics Wallah", locked)
        }

        Glass(Modifier.enter(5)) {
            SectionTitle(I.Globe, "Website blocker", "Chrome, Brave, Edge, Firefox, Samsung, Opera, DuckDuckGo")
            FlagRow("adult", "Block adult sites", "", locked)
            Text("Blocked sites", color = Mist, fontSize = 12.sp)
            ListEditor("webBlock", "e.g. instagram.com", locked)
        }

        Glass(Modifier.enter(6)) {
            SectionTitle(I.Eye, "Browser study mode", "Only your study websites")
            FlagRow("webstudy", "Only my study websites", "During study focus every other website is blocked.", locked)
            ListEditor("webAllow", "e.g. byjus.com", locked)
        }

        Glass(Modifier.enter(7)) {
            SectionTitle(I.Shield, "Block protection", "Strict mode, PIN and uninstall lock are in More > Settings")
        }
    }

    if (studyPick) {
        AppDialog("Allowed in study focus", true, studyApps, { sel ->
            studyApps = sel
            Store.setStudyApps(c, sel)
            studyPick = false
        }, { studyPick = false })
    }
    if (limitPick) {
        AppDialog("Pick an app", false, emptySet(), { sel ->
            pending = sel.firstOrNull()
            limitPick = false
        }, { limitPick = false })
    }
}

// ================================================================== PLAN
@Composable
fun SchedDialog(onSave: (Sched) -> Unit, onDismiss: () -> Unit) {
    val c = LocalContext.current
    var title by remember { mutableStateOf("") }
    var days by remember { mutableIntStateOf(31) }
    var hour by remember { mutableIntStateOf(17) }
    var minute by remember { mutableIntStateOf(0) }
    var dur by remember { mutableIntStateOf(60) }
    var kind by remember { mutableIntStateOf(0) }
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    GDialog("Schedule a session", onDismiss) {
        Segmented(listOf("Study focus", "Bedtime detox"), kind) { kind = it }
        GField(title, { title = it }, if (kind == 0) "Name (e.g. Maths revision)" else "Name (optional)")
        Text("Repeat on", color = Mist, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            letters.forEachIndexed { i, l ->
                Chip(l, (days and (1 shl i)) != 0) { days = days xor (1 shl i) }
            }
        }
        PillButton("Time  %02d:%02d".format(hour, minute), Modifier.fillMaxWidth(), icon = I.Clock, filled = false) {
            TimePickerDialog(c, { _, h, m ->
                hour = h
                minute = m
            }, hour, minute, false).show()
        }
        Text("Length (min)", color = Mist, fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(25, 45, 60, 90, 120, 180, 480)) { m -> Chip("$m", dur == m) { dur = m } }
        }
        if (kind == 1) Text("Bedtime detox locks every other app so you actually sleep. No rest reminders are sent.", color = Mist, fontSize = 11.sp)
        PillButton("Save", Modifier.fillMaxWidth(), icon = I.Check, enabled = days != 0) {
            val base = title.trim()
            val name = if (kind == 1) "Bedtime" + if (base.isEmpty()) "" else " - $base" else base.ifEmpty { "Study session" }
            onSave(
                Sched(
                    (System.currentTimeMillis() % 100000).toInt() + 1000,
                    name, days, hour, minute, dur, true, if (kind == 1) "rest" else "study"
                )
            )
        }
    }
}

@Composable
fun PlanScreen(tick: Int) {
    val c = LocalContext.current
    var goals by remember { mutableStateOf(Store.goals(c)) }
    var chapters by remember { mutableStateOf(Store.chapters(c)) }
    var schedules by remember { mutableStateOf(Store.schedules(c)) }
    var showSched by remember { mutableStateOf(false) }
    var newGoal by remember { mutableStateOf("") }
    var newSubject by remember { mutableStateOf("") }
    var newChapter by remember { mutableStateOf("") }
    var due by remember { mutableStateOf(Store.dueRevisions(c)) }
    val dates = remember {
        mutableStateMapOf(
            "board" to Store.date(c, "board"),
            "preboard" to Store.date(c, "preboard"),
            "pet" to Store.date(c, "pet")
        )
    }

    val todayGoals = goals.filter { it.date == Store.today() }
    val pending = chapters.filter { !it.done }
    val boardDays = Store.daysUntil(dates["board"] ?: "")
    val usable = if (boardDays != null && boardDays > 21) boardDays - 14 else boardDays
    val perDay = if (usable != null && usable > 0) maxOf(1, Math.ceil(pending.size.toDouble() / usable).toInt()) else 2
    val suggested = pending.sortedByDescending { it.weak }.take(perDay)
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun saveGoals(l: List<Goal>) {
        goals = l
        Store.saveGoals(c, l)
    }

    fun saveChapters(l: List<Chapter>) {
        chapters = l
        Store.saveChapters(c, l)
        due = Store.dueRevisions(c)
    }

    fun addGoal(t: String) {
        val title = t.trim()
        if (title.isNotEmpty() && todayGoals.none { it.title == title }) {
            saveGoals(goals + Goal(System.currentTimeMillis(), title, false, Store.today()))
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Plan", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.enter(0)) }

        item {
            Glass(Modifier.enter(1)) {
                SectionTitle(I.Calendar, "Exam countdown", "Type the dates from your official date sheet")
                listOf("board" to "Board exam starts", "preboard" to "Pre-board starts", "pet" to "PET starts").forEach { (k, label) ->
                    val d = Store.daysUntil(dates[k] ?: "")
                    GField(dates[k] ?: "", { dates[k] = it; Store.setDate(c, k, it) }, "$label (YYYY-MM-DD)")
                    if (d != null) Text(if (d >= 0) "$d days left" else "Started", color = Mist, fontSize = 12.sp)
                }
            }
        }

        if (due.isNotEmpty()) {
            item {
                Glass(Modifier.enter(1)) {
                    SectionTitle(I.Refresh, "Revise today", "Spaced revision - ${due.size} chapter${if (due.size == 1) "" else "s"} due")
                    due.forEach { ch ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ch.subject + ": " + ch.name, Modifier.weight(1f))
                            PillButton("Revised", icon = I.Check, filled = false) {
                                Store.markRevised(c, ch)
                                Store.markDoneToday(c)
                                chapters = Store.chapters(c)
                                due = Store.dueRevisions(c)
                            }
                        }
                    }
                }
            }
        }

        item {
            Glass(Modifier.enter(2)) {
                SectionTitle(I.Target, "Today's goals", "${todayGoals.count { it.done }} of ${todayGoals.size} done")
                if (todayGoals.isNotEmpty()) Bar(todayGoals.count { it.done }.toFloat() / todayGoals.size)
                todayGoals.forEach { g ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GCheck(g.done) {
                            saveGoals(goals.map { x -> if (x.id == g.id) x.copy(done = it) else x })
                            if (it) Store.markDoneToday(c)
                        }
                        Text(
                            g.title, Modifier.weight(1f),
                            color = if (g.done) Mist else Snow,
                            textDecoration = if (g.done) TextDecoration.LineThrough else null
                        )
                        CloseX { saveGoals(goals.filter { x -> x.id != g.id }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GField(newGoal, { newGoal = it }, "Add a goal", Modifier.weight(1f))
                    PillButton("Add", icon = I.Plus, filled = false) {
                        addGoal(newGoal)
                        newGoal = ""
                    }
                }
            }
        }

        item {
            Glass(Modifier.enter(3)) {
                SectionTitle(I.Sparkle, "Suggested for today", "$perDay chapter${if (perDay == 1) "" else "s"} - weak ones first")
                if (suggested.isEmpty()) Text("All chapters done. Revise and solve papers!")
                suggested.forEach { ch ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ch.subject + ": " + ch.name, Modifier.weight(1f), color = if (ch.weak) Danger else Snow)
                        PillButton("Goal", icon = I.Plus, filled = false) { addGoal(ch.subject + ": " + ch.name) }
                    }
                }
                if (boardDays == null) Text("Set the board date above for a smarter daily target.", color = Mist, fontSize = 12.sp)
            }
        }

        item {
            Glass(Modifier.enter(4)) {
                SectionTitle(I.Timer, "Auto schedule", "LockedIn starts a locked session by itself")
                schedules.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Ico(if (s.mode == "rest") I.Moon else I.Book, 20.dp, Mist)
                        Column(Modifier.weight(1f)) {
                            Text(s.title, fontWeight = FontWeight.SemiBold)
                            Text(
                                dayNames.filterIndexed { i, _ -> (s.days and (1 shl i)) != 0 }.joinToString(" ") +
                                    "  -  %02d:%02d  -  %d min".format(s.hour, s.minute, s.durMin),
                                color = Mist, fontSize = 12.sp
                            )
                        }
                        GSwitch(s.on) { v ->
                            schedules = schedules.map { x -> if (x.id == s.id) x.copy(on = v) else x }
                            Store.saveSchedules(c, schedules)
                            Scheduler.rescheduleAll(c)
                        }
                        CloseX {
                            Scheduler.cancel(c, s.id)
                            schedules = schedules.filter { x -> x.id != s.id }
                            Store.saveSchedules(c, schedules)
                        }
                    }
                }
                PillButton("Add session", Modifier.fillMaxWidth(), icon = I.Plus, filled = false) { showSched = true }
            }
        }

        item {
            Glass(Modifier.enter(5)) {
                SectionTitle(I.Book, "Chapters", "${chapters.count { it.done }} of ${chapters.size} done")
                if (chapters.isNotEmpty()) Bar(chapters.count { it.done }.toFloat() / chapters.size)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GField(newSubject, { newSubject = it }, "Subject", Modifier.weight(1f))
                    GField(newChapter, { newChapter = it }, "Chapter", Modifier.weight(1f))
                }
                PillButton("Add chapter", Modifier.fillMaxWidth(), icon = I.Plus, filled = false) {
                    val s = newSubject.trim()
                    val n = newChapter.trim()
                    if (s.isNotEmpty() && n.isNotEmpty() && chapters.none { it.subject == s && it.name == n }) {
                        saveChapters(chapters + Chapter(s, n, false, false))
                        newChapter = ""
                    }
                }
                Text("Tick when finished. Tap the flame to mark a chapter weak - weak ones are suggested first.", color = Mist, fontSize = 12.sp)
            }
        }

        chapters.groupBy { it.subject }.forEach { (subject, list) ->
            item(key = "h_$subject") {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(subject, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${list.count { it.done }}/${list.size}", color = Mist, fontSize = 13.sp)
                }
            }
            items(list, key = { "${it.subject}|${it.name}" }) { ch ->
                Glass(radius = 18.dp, pad = 6.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GCheck(ch.done) {
                            saveChapters(
                                chapters.map { x ->
                                    if (x == ch) x.copy(done = it, doneOn = if (it) Store.today() else "", rev = 0) else x
                                }
                            )
                            if (it) Store.markDoneToday(c)
                        }
                        Text(
                            ch.name, Modifier.weight(1f),
                            color = if (ch.done) Mist else Snow,
                            textDecoration = if (ch.done) TextDecoration.LineThrough else null
                        )
                        Box(
                            Modifier
                                .press { saveChapters(chapters.map { x -> if (x == ch) x.copy(weak = !x.weak) else x }) }
                                .padding(8.dp)
                        ) { Ico(I.Flame, 20.dp, if (ch.weak) Danger else Color(0x66FFFFFF), 2f) }
                        CloseX { saveChapters(chapters - ch) }
                    }
                }
            }
        }
    }

    if (showSched) {
        SchedDialog(
            onSave = { s ->
                schedules = schedules + s
                Store.saveSchedules(c, schedules)
                Scheduler.rescheduleAll(c)
                showSched = false
            },
            onDismiss = { showSched = false }
        )
    }
}
