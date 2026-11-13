package com.thandapanda.lockedin

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

// Minutes of study focus today (finished sessions plus the one running now).
fun studiedTodayMin(c: android.content.Context): Int {
    val today = LocalDate.now()
    var m = Store.history(c).filter { it.mode == "study" && dayOf(it.startMs) == today }.sumOf { it.minutes }
    val lv = Store.live(c)
    if (lv != null && lv.mode == "study") m += (lv.elapsed / 60000).toInt()
    return m
}

@Composable
fun Tile(icon: I, value: String, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Glass(modifier, radius = 22.dp, pad = 12.dp, onClick = onClick) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Ico(icon, 22.dp, Snow)
            Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(label, color = Mist, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun Root() {
    val c = LocalContext.current
    var onboarded by remember { mutableStateOf(Store.flag(c, "onboarded")) }
    var tab by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    var summary by remember { mutableStateOf<List<String>?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            tick++
        }
    }
    LaunchedEffect(tick) {
        // A finished countdown closes itself here too (the blocker service does the same).
        val l = Store.live(c)
        if (l != null && l.type == "countdown" && l.remaining <= 0 && !l.paused) {
            Store.finishSession(c, true)
            Notifier.clearOngoing(c)
        }
        if (summary == null && onboarded) summary = Store.summary(c)
    }

    Aurora {
        if (!onboarded) {
            Welcome { name ->
                Store.setStr(c, "name", name.trim())
                Store.setFlag(c, "onboarded", true)
                onboarded = true
            }
        } else if (remember(tick) { Store.live(c) } != null) {
            LiveScreen()
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            (fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 16 }) togetherWith fadeOut(tween(120))
                        },
                        label = "tabs"
                    ) { t ->
                        when (t) {
                            0 -> HomeScreen(tick) { tab = it }
                            1 -> FocusScreen(tick)
                            2 -> BlockScreen(tick)
                            3 -> PlanScreen(tick)
                            else -> MoreScreen(tick)
                        }
                    }
                }
                GlassNav(tab) { tab = it }
                Footer()
            }
        }
    }

    val s = summary
    if (s != null) {
        SummaryDialog(s) {
            Store.clearSummary(c)
            summary = null
        }
    }
}

@Composable
fun SummaryDialog(parts: List<String>, onClose: () -> Unit) {
    val mode = parts.getOrElse(0) { "study" }
    val mins = parts.getOrElse(1) { "0" }.toIntOrNull() ?: 0
    val tag = parts.getOrElse(2) { "" }
    val done = parts.getOrElse(3) { "true" } == "true"
    val xp = parts.getOrElse(4) { "0" }.toIntOrNull() ?: 0
    val line = when {
        mode == "rest" -> "Rest over. Time to get back to the books."
        done -> "That plant just grew. Keep the streak alive."
        else -> "Ended early, so the plant wilted. Next one, finish it."
    }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Graphite,
        confirmButton = { PillButton("Nice", Modifier.fillMaxWidth()) { onClose() } },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Ring(if (done) 1f else (mins / 25f).coerceIn(0.1f, 0.9f), 120.dp, 9.dp) {
                    Ico(if (done) I.Check else I.Hourglass, 40.dp, Snow, 2.4f)
                }
                Text(
                    if (mode == "rest") "Rest finished" else if (done) "Session complete" else "Session ended early",
                    fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                Text("${animInt(mins)} min" + if (tag.isNotEmpty()) "  •  $tag" else "", color = Mist, textAlign = TextAlign.Center)
                if (xp > 0) Text("+${animInt(xp)} XP", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(line, color = Mist, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
    )
}

@Composable
fun Welcome(onStart: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PandaLogo(130.dp)
        Spacer(Modifier.height(16.dp))
        Text("LockedIn", fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.enter(1))
        Text(
            "Lock the distractions.\nUnlock your marks.",
            color = Mist, textAlign = TextAlign.Center, modifier = Modifier.enter(2)
        )
        Spacer(Modifier.height(28.dp))
        Column(Modifier.enter(3)) { GField(name, { name = it }, "Your name") }
        Spacer(Modifier.height(14.dp))
        PillButton("Go ahead", Modifier.fillMaxWidth().enter(4), icon = I.Play) { onStart(name.ifBlank { "Champ" }) }
        Spacer(Modifier.height(24.dp))
        Footer()
    }
}

// ================================================================== HOME
@Composable
fun HomeScreen(tick: Int, nav: (Int) -> Unit) {
    val c = LocalContext.current
    val lv = Store.live(c)
    val accessOn = Perms.accessibilityOn(c)
    val usageOn = Usage.hasAccess(c)
    val usage = remember(tick / 20, usageOn) { if (usageOn) Usage.today(c) else null }
    val goals = remember(tick / 3) { Store.goals(c).filter { it.date == Store.today() } }
    val due = remember(tick / 5) { Store.dueRevisions(c) }
    val next = remember(tick / 5) { Store.chapters(c).filter { !it.done }.sortedByDescending { it.weak }.firstOrNull() }
    val boardDays = Store.daysUntil(Store.date(c, "board"))
    val studied = studiedTodayMin(c)
    val target = Store.getInt(c, "target", 120)
    val wallet = Store.getInt(c, "wallet", 60)
    val name = Store.getStr(c, "name", "")
    val frac = if (target > 0) studied.toFloat() / target else 0f
    val hr = LocalTime.now().hour
    val greet = when {
        hr < 12 -> "Good morning"
        hr < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val future = remember(tick / 30) {
        Store.list(c, "future").filter { it.substringBefore("|") <= Store.today() }
    }
    var qi by remember { mutableIntStateOf(LocalDate.now().dayOfYear) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.enter(0), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greet, color = Mist)
                    Text(if (name.isEmpty()) "Hi there" else name, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                PandaLogo(56.dp)
            }
        }
        item {
            Glass(Modifier.enter(1)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Ring(frac, 140.dp, 10.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${animInt(studied)}", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            Text("min today", color = Mist, fontSize = 11.sp)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Daily focus goal", color = Mist, fontSize = 12.sp)
                        Text("${animInt((frac * 100).toInt())}% of ${target / 60}h", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Ico(I.Target, 18.dp, Mist)
                            Text("${goals.count { it.done }} of ${goals.size} goals", fontSize = 13.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Ico(I.Flame, 18.dp, Mist)
                            Text("${Store.streak(c)} day streak", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.enter(2), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(I.Calendar, if (boardDays != null && boardDays >= 0) "${animInt(boardDays)}" else "-", "days to boards", Modifier.weight(1f)) { nav(3) }
                Tile(I.Flame, "${animInt(Store.streak(c))}", "day streak", Modifier.weight(1f))
                Tile(I.Shield, "${animInt(Store.blocks(c))}", "blocked", Modifier.weight(1f))
            }
        }
        item {
            Glass(Modifier.enter(3)) {
                if (lv == null) {
                    Text("Start now", color = Mist, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton("Study", Modifier.weight(1f), icon = I.Book) {
                            startFocus(c, "study", "pomodoro", 25, "")
                        }
                        PillButton("Rest", Modifier.weight(1f), icon = I.Moon, filled = false) {
                            startFocus(c, "rest", "stopwatch", 0, "")
                        }
                    }
                    if (next != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Next up", color = Mist, fontSize = 11.sp)
                                Text(next.subject + ": " + next.name, fontWeight = FontWeight.SemiBold)
                            }
                            PillButton("25 min", filled = false, icon = I.Bolt) {
                                startFocus(c, "study", "pomodoro", 25, next.subject + ": " + next.name)
                            }
                        }
                    }
                } else {
                    val big = if (lv.remaining >= 0) fmtClock(lv.remaining) else fmtClock(lv.elapsed)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!lv.paused) PulseDot()
                        Text(
                            if (lv.paused) "Paused" else if (lv.mode == "rest") "Resting" else "Studying",
                            color = Mist
                        )
                    }
                    Text(big, fontSize = 46.sp, fontWeight = FontWeight.Bold)
                    PillButton("Open focus", Modifier.fillMaxWidth(), icon = I.Timer, filled = false) { nav(1) }
                }
            }
        }
        if (due.isNotEmpty()) {
            item {
                Glass(Modifier.enter(4), onClick = { nav(3) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconBadge(I.Refresh)
                        Column(Modifier.weight(1f)) {
                            Text("${due.size} chapter${if (due.size == 1) "" else "s"} to revise", fontWeight = FontWeight.Bold)
                            Text(due.first().subject + ": " + due.first().name, color = Mist, fontSize = 12.sp)
                        }
                        Ico(I.Back, 18.dp, Mist, 2f, Modifier.graphicsRotate())
                    }
                }
            }
        }
        item {
            Glass(Modifier.enter(5), onClick = { qi++ }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ico(I.Sparkle, 16.dp, Mist)
                    Text("Daily push", color = Mist, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    Ico(I.Refresh, 16.dp, Mist)
                }
                Crossfade(targetState = qi, label = "quote") { q ->
                    Text(Quotes.at(q), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        if (!accessOn || !usageOn) {
            item {
                Glass(Modifier.enter(6)) {
                    SectionTitle(I.Shield, "Finish setup", "Needed for blocking and screen time")
                    if (!accessOn) {
                        PillButton("Turn on blocker", Modifier.fillMaxWidth(), icon = I.Lock) {
                            c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                    if (!usageOn) {
                        PillButton("Allow usage access", Modifier.fillMaxWidth(), icon = I.Chart, filled = accessOn) {
                            c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                }
            }
        }
        if (usage != null) {
            item {
                Glass(Modifier.enter(6)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Ico(I.Wallet, 16.dp, Mist)
                                Text("Time wallet", color = Mist)
                            }
                            val left = if (wallet > 0) (wallet * 60_000L - usage.distract).coerceAtLeast(0L) else 0L
                            Text(
                                if (wallet > 0) fmtMin(left) + " left" else "Off",
                                fontSize = 24.sp, fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (wallet > 0) "Distracting apps today: ${fmtMin(usage.distract)} of ${wallet}m"
                                else "Set a daily budget in More > Settings",
                                color = Mist, fontSize = 12.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Screen time", color = Mist, fontSize = 12.sp)
                            Text(fmtMin(usage.total), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                    }
                    if (wallet > 0) Bar(usage.distract.toFloat() / (wallet * 60_000f), danger = usage.distract > wallet * 60_000L)
                }
            }
        }
        item {
            Glass(Modifier.enter(7), onClick = { nav(3) }) {
                SectionTitle(I.Target, "Today's goals")
                val pending = goals.filter { !it.done }
                if (goals.isEmpty()) Text("No goals yet. Tap to plan your day.", color = Mist)
                else if (pending.isEmpty()) Text("All goals done. Proud of you!")
                else pending.take(4).forEach {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Ico(I.Play, 10.dp, Mist)
                        Text(it.title)
                    }
                }
            }
        }
        if (future.isNotEmpty()) {
            item {
                Glass(Modifier.enter(8)) {
                    SectionTitle(I.Mail, "Message from your past self")
                    Text(future.first().substringAfter("|"))
                }
            }
        }
        if (usage != null && usage.top.isNotEmpty()) {
            item {
                Glass(Modifier.enter(8)) {
                    SectionTitle(I.Phone, "Most used today")
                    usage.top.forEach { (n, ms) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n)
                            Text(fmtMin(ms), color = Mist)
                        }
                    }
                }
            }
        }
    }
}

// Small helper: rotates the back-arrow icon so it points right ("go").
fun Modifier.graphicsRotate(deg: Float = 180f): Modifier = this.then(Modifier.graphicsLayer { rotationZ = deg })

// ================================================================== FOCUS
@Composable
fun FocusScreen(tick: Int) {
    val c = LocalContext.current
    val lv = Store.live(c)
    var mode by remember { mutableIntStateOf(0) }          // 0 study, 1 rest
    var type by remember { mutableIntStateOf(0) }          // 0 pomodoro, 1 countdown, 2 stopwatch
    var dur by remember { mutableIntStateOf(45) }
    var pf by remember { mutableIntStateOf(25) }
    var pb by remember { mutableIntStateOf(5) }
    var pl by remember { mutableIntStateOf(15) }
    var tag by remember { mutableStateOf("") }
    var restType by remember { mutableIntStateOf(0) }     // 0 stopwatch, 1 countdown
    var snd by remember { mutableStateOf(Sound.current) }
    val subjects = remember { Store.chapters(c).map { it.subject }.distinct() }
    val sounds = listOf("off" to "Off", "rain" to "Rain", "white" to "White noise", "brown" to "Brown", "space" to "Space", "binaural" to "Binaural")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(if (mode == 0) "Study timer" else "Rest timer", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.enter(0))

        if (lv == null) {
            val isStudy = mode == 0
            Column(Modifier.enter(1)) {
                Segmented(listOf("Study", "Rest"), mode) { mode = it }
            }
            Column(Modifier.enter(2)) {
                if (isStudy) Segmented(listOf("Pomodoro", "Countdown", "Stopwatch"), type) { type = it }
                else Segmented(listOf("Stopwatch", "Countdown"), restType) { restType = it }
            }
            Glass(Modifier.enter(3)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val shown = when {
                        !isStudy -> if (restType == 1) dur else 0
                        type == 0 -> pf
                        type == 1 -> dur
                        else -> 0
                    }
                    val ringP = when {
                        !isStudy -> if (restType == 1) dur / 180f else 0f
                        type == 0 -> pf / 90f
                        type == 1 -> dur / 180f
                        else -> 0f
                    }
                    Ring(ringP, 190.dp, 11.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (!isStudy && restType == 0) {
                                Ico(I.Moon, 52.dp, Snow, 1.6f)
                                Text("Rest stopwatch", color = Mist, fontSize = 13.sp)
                            } else if (!isStudy) {
                                Text("${animInt(shown)}", fontSize = 48.sp, fontWeight = FontWeight.Bold)
                                Text("minutes of rest", color = Mist, fontSize = 12.sp)
                            } else if (type == 2) {
                                Ico(I.Timer, 52.dp, Snow, 1.6f)
                                Text("Open ended", color = Mist, fontSize = 13.sp)
                            } else {
                                Text("${animInt(shown)}", fontSize = 48.sp, fontWeight = FontWeight.Bold)
                                Text("minutes", color = Mist, fontSize = 12.sp)
                            }
                        }
                    }
                }
                if (isStudy && type == 0) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(Triple(25, 5, 15), Triple(50, 10, 20), Triple(90, 15, 30))) { (f, b, l) ->
                            Chip("$f / $b / $l", pf == f && pb == b && pl == l) {
                                pf = f
                                pb = b
                                pl = l
                            }
                        }
                    }
                    LabeledSlider("Focus", pf, 10, 90, 5) { pf = it }
                    LabeledSlider("Short break", pb, 3, 20, 1) { pb = it }
                    LabeledSlider("Long break", pl, 10, 45, 5) { pl = it }
                    Text("4 rounds, then the long break.", color = Mist, fontSize = 12.sp)
                } else if (isStudy && type == 1) {
                    LabeledSlider("Length", dur, 5, 180, 5) { dur = it }
                } else if (!isStudy) {
                    if (restType == 1) LabeledSlider("Rest length", dur, 5, 180, 5) { dur = it }
                    Text(
                        "Every other app is blocked while you rest. I'll remind you every ${Store.restEvery(c)} minutes what is left to study.",
                        color = Mist, fontSize = 13.sp
                    )
                } else {
                    Text("Counts up until you stop.", color = Mist, fontSize = 13.sp)
                }
            }
            if (isStudy) {
                Glass(Modifier.enter(4)) {
                    SectionTitle(I.Book, "What are you studying?")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subjects) { s -> Chip(s, tag == s) { tag = if (tag == s) "" else s } }
                    }
                    GField(tag, { tag = it }, "Subject / chapter (optional)")
                }
            }
            Glass(Modifier.enter(5)) {
                SectionTitle(I.Bell, "Focus sound")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sounds) { (k, label) -> Chip(label, snd == k) { snd = k } }
                }
            }
            if (Store.strict(c)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Ico(I.Lock, 14.dp, Mist)
                    Text(
                        if (Store.getStr(c, "pin", "").isNotEmpty()) "Strict mode: stopping needs your parent's PIN."
                        else "Strict mode: stopping needs a 2-minute wait.",
                        color = Mist, fontSize = 12.sp
                    )
                }
            }
            SlideButton(if (isStudy) "Slide to start focus" else "Slide to start rest") {
                val ok = if (!isStudy) {
                    if (restType == 1) startFocus(c, "rest", "countdown", dur, "")
                    else startFocus(c, "rest", "stopwatch", 0, "")
                } else {
                    val t = listOf("pomodoro", "countdown", "stopwatch")[type]
                    startFocus(c, "study", t, dur, tag.trim(), pf, pb, pl)
                }
                if (ok && snd != "off") Sound.play(snd) else Sound.stop()
            }
        }
    }
}


// ================================================================== LIVE (nothing but the clock)
@Composable
fun LiveScreen() {
    val c = LocalContext.current
    var lv by remember { mutableStateOf(Store.live(c)) }
    LaunchedEffect(Unit) {
        while (true) {
            lv = Store.live(c)
            delay(200)
        }
    }
    val l = lv ?: return
    val rest = l.mode == "rest"
    val prog = when (l.type) {
        "countdown" -> l.elapsed.toFloat() / l.phaseTotal.coerceAtLeast(1L)
        "pomodoro" -> 1f - l.remaining.toFloat() / l.phaseTotal.coerceAtLeast(1L)
        else -> (l.elapsed % 60_000L).toFloat() / 60_000f
    }
    val big = if (l.remaining >= 0) fmtClock(l.remaining) else fmtClock(l.elapsed)
    val label = when {
        l.paused -> "PAUSED"
        rest -> "RESTING"
        l.type == "pomodoro" -> when (l.phase) {
            "focus" -> "FOCUS  -  ROUND ${l.round} OF 4"
            "break" -> "SHORT BREAK"
            else -> "LONG BREAK"
        }
        l.type == "countdown" -> "FOCUS"
        else -> "STUDY STOPWATCH"
    }
    val sub = when {
        l.remaining >= 0 -> "time left"
        else -> "time elapsed"
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!l.paused) PulseDot()
            Text(label, color = Mist, fontSize = 13.sp, letterSpacing = 2.sp)
        }
        Spacer(Modifier.height(18.dp))
        Ring(prog, 300.dp, 14.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(big, style = TextStyle(fontSize = 58.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"))
                Text(sub, color = Mist, fontSize = 13.sp)
            }
        }
        if (l.tag.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(l.tag, color = Mist, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (l.paused) {
                PillButton("Resume", Modifier.fillMaxWidth(), icon = I.Play) { Store.resume(c) }
            } else {
                GatedButton("Pause", 60) { Store.pause(c) }
            }
            GatedButton(if (rest) "End rest" else "Stop session", 120, danger = true) { endFocus(c) }
        }
    }
}
