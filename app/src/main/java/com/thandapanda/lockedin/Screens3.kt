package com.thandapanda.lockedin

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

// ================================================================== MORE (menu + sub pages)
private data class MenuItem(val icon: I, val title: String, val key: String, val sub: String)

@Composable
fun MoreScreen(tick: Int) {
    var page by remember { mutableStateOf("menu") }
    BackHandler(enabled = page != "menu") { page = "menu" }
    val c = LocalContext.current

    if (page == "menu") {
        val menu = listOf(
            MenuItem(I.Chart, "Insights", "insights", "Screen time, focus score, weekly charts, replay"),
            MenuItem(I.Sparkle, "AI notes and coach", "ai", "Short notes with a diagram, plus a study coach"),
            MenuItem(I.Leaf, "Garden and bosses", "garden", "Grow plants, defeat bosses, earn XP"),
            MenuItem(I.Pen, "Marks tracker", "marks", "Log test scores and see your trend"),
            MenuItem(I.Mail, "Future self", "future", "Write to yourself, read it in 7, 30 or 90 days"),
            MenuItem(I.Gear, "Settings", "settings", "Strict mode, PIN lock, goals, permissions")
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("More", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.enter(0))
            Glass(Modifier.enter(1)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PandaLogo(60.dp)
                    Column {
                        val xp = Store.xp(c)
                        Text("Level ${xp / 100 + 1}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("$xp XP  -  ${Store.streak(c)} day streak", color = Mist, fontSize = 13.sp)
                    }
                }
                Bar((Store.xp(c) % 100) / 100f)
            }
            menu.forEachIndexed { i, m ->
                Glass(Modifier.enter(i + 2), onClick = { page = m.key }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        IconBadge(m.icon, 44.dp)
                        Column(Modifier.weight(1f)) {
                            Text(m.title, fontWeight = FontWeight.SemiBold)
                            Text(m.sub, color = Mist, fontSize = 12.sp)
                        }
                        Ico(I.Back, 18.dp, Mist, 2f, Modifier.graphicsRotate(180f))
                    }
                }
            }
        }
    } else {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.press { page = "menu" }.padding(end = 12.dp, top = 6.dp, bottom = 6.dp)) {
                    Ico(I.Back, 26.dp, Snow, 2f)
                }
                Text(
                    when (page) {
                        "insights" -> "Insights"
                        "ai" -> "AI notes and coach"
                        "garden" -> "Garden and bosses"
                        "marks" -> "Marks tracker"
                        "future" -> "Future self"
                        else -> "Settings"
                    },
                    fontSize = 24.sp, fontWeight = FontWeight.Bold
                )
            }
            when (page) {
                "insights" -> InsightsPage(tick)
                "ai" -> AiPage()
                "garden" -> GardenPage(tick)
                "marks" -> MarksPage()
                "future" -> FuturePage()
                else -> SettingsPage(tick)
            }
        }
    }
}

// ================================================================== INSIGHTS
@Composable
fun MiniBars(values: List<Long>, labels: List<String>) {
    val max = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    Row(
        Modifier.fillMaxWidth().height(130.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        values.forEachIndexed { i, v ->
            val h by androidx.compose.animation.core.animateFloatAsState(
                if (go) (0.8f * v / max).coerceAtLeast(0.03f) else 0.03f,
                androidx.compose.animation.core.tween(700 + i * 60, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                label = "mb"
            )
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(h)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (i == values.lastIndex) SilverBrush else androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x1AFFFFFF))))
                )
                Text(labels[i], fontSize = 10.sp, color = Mist)
            }
        }
    }
}

@Composable
fun InsightsPage(tick: Int) {
    val c = LocalContext.current
    val usageOn = Usage.hasAccess(c)
    val usage = remember(tick / 20, usageOn) { if (usageOn) Usage.today(c) else null }
    val week = remember(tick / 60, usageOn) { if (usageOn) Usage.week(c) else emptyList() }
    val hist = remember(tick / 10) { Store.history(c) }
    val study = hist.filter { it.mode == "study" }
    val today = LocalDate.now()
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val labels = days.map { it.dayOfWeek.name.take(1) }
    val focusWeek = days.map { d -> study.filter { dayOf(it.startMs) == d }.sumOf { it.minutes }.toLong() }
    val byHour = HashMap<Int, Int>()
    study.forEach { s ->
        val h = java.time.Instant.ofEpochMilli(s.startMs).atZone(java.time.ZoneId.systemDefault()).hour
        byHour[h] = (byHour[h] ?: 0) + s.minutes
    }
    val best = byHour.maxByOrNull { it.value }?.key
    val todays = hist.filter { dayOf(it.startMs) == today }.sortedBy { it.startMs }

    if (usage != null) {
        val score = if (usage.study + usage.distract == 0L) 100 else (usage.study * 100 / (usage.study + usage.distract)).toInt()
        Glass(Modifier.enter(0)) {
            SectionTitle(I.Phone, "Today", "Screen time and focus score")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(fmtMin(usage.total), fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("screen time", color = Mist, fontSize = 12.sp)
                }
                Ring(score / 100f, 84.dp, 8.dp) {
                    Text("${animInt(score)}%", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50))) {
                Box(Modifier.weight(usage.study.coerceAtLeast(1L).toFloat()).fillMaxHeight().background(Color.White))
                Box(Modifier.weight(usage.other.coerceAtLeast(1L).toFloat()).fillMaxHeight().background(Color(0x88FFFFFF)))
                Box(Modifier.weight(usage.distract.coerceAtLeast(1L).toFloat()).fillMaxHeight().background(Danger))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Study ${fmtMin(usage.study)}", fontSize = 11.sp, color = Snow)
                Text("Other ${fmtMin(usage.other)}", fontSize = 11.sp, color = Mist)
                Text("Distract ${fmtMin(usage.distract)}", fontSize = 11.sp, color = Danger)
            }
            Text("Focus score = study time / (study + distracting time).", color = Mist, fontSize = 11.sp)
        }
        Glass(Modifier.enter(1)) {
            SectionTitle(I.Chart, "Screen time", "Last 7 days")
            MiniBars(week, labels)
        }
    } else {
        Glass(Modifier.enter(0)) {
            SectionTitle(I.Eye, "Screen time", "Allow usage access to see it")
            PillButton("Allow usage access", Modifier.fillMaxWidth()) {
                c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    Glass(Modifier.enter(2)) {
        SectionTitle(I.Bolt, "Focus minutes", "Last 7 days")
        MiniBars(focusWeek, labels)
        Row {
            Column(Modifier.weight(1f)) {
                val tot = study.sumOf { it.minutes }
                Text("${tot / 60}h ${tot % 60}m", fontWeight = FontWeight.Bold)
                Text("total focus", color = Mist, fontSize = 11.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(if (study.isEmpty()) "-" else "${study.sumOf { it.minutes } / study.size} min", fontWeight = FontWeight.Bold)
                Text("avg session", color = Mist, fontSize = 11.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (best == null) "-" else "%d %s".format(if (best % 12 == 0) 12 else best % 12, if (best < 12) "AM" else "PM"),
                    fontWeight = FontWeight.Bold
                )
                Text("best focus hour", color = Mist, fontSize = 11.sp)
            }
        }
    }

    Glass(Modifier.enter(3)) {
        SectionTitle(I.Clock, "Today's replay", "Every session you finished")
        if (todays.isEmpty()) Text("No finished sessions yet today.", color = Mist, fontSize = 13.sp)
        todays.forEach { p ->
            val t = java.time.Instant.ofEpochMilli(p.startMs).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("%02d:%02d".format(t.hour, t.minute), color = Mist)
                Ico(if (p.mode == "rest") I.Moon else I.Book, 18.dp, Snow)
                Text(if (p.mode == "rest") "Rest" else p.tag.ifEmpty { "Study" }, Modifier.weight(1f))
                Text(
                    "${p.minutes} min" + if (p.mode == "study" && !p.done) "  (quit early)" else "",
                    color = if (p.mode == "study" && !p.done) Danger else Mist, fontSize = 13.sp
                )
            }
        }
    }
}

// ================================================================== AI NOTES + COACH
@Composable
fun HtmlView(html: String, modifier: Modifier = Modifier) {
    val page = "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'>" +
        "<style>body{background:transparent;color:#F5F6F8;font-family:sans-serif;padding:12px;line-height:1.5}" +
        "h2{color:#FFFFFF;font-size:18px}svg{max-width:100%;height:auto}</style></head><body>" + html + "</body></html>"
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(0x00000000)
                settings.javaScriptEnabled = false
            }
        },
        update = { it.loadDataWithBaseURL(null, page, "text/html", "utf-8", null) }
    )
}

@Composable
fun AiPage() {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var key by remember { mutableStateOf(Store.apiKey(c)) }
    var subject by remember { mutableStateOf("") }
    var chapter by remember { mutableStateOf("") }
    var html by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var coachQ by remember { mutableStateOf("") }
    var coachA by remember { mutableStateOf("") }
    val pending = remember { Store.chapters(c).filter { !it.done } }
    val saved = remember { mutableStateOf(Store.notes(c)) }

    Segmented(listOf("Notes + diagram", "Pando coach"), tab) { tab = it }
    Glass(Modifier.enter(0)) {
        SectionTitle(I.Lock, "Your Anthropic API key", "Stored only on this phone")
        GField(key, { key = it; Store.setApiKey(c, it) }, "API key", password = true)
        Text("Needed for notes and coach. Usage is billed to your own key.", color = Mist, fontSize = 11.sp)
    }

    if (tab == 0) {
        Glass(Modifier.enter(1)) {
            SectionTitle(I.Sparkle, "Short notes with a diagram", "Pick a pending chapter or type one")
            if (pending.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pending.take(40)) { ch ->
                        Chip(ch.name, chapter == ch.name) {
                            subject = ch.subject
                            chapter = ch.name
                            html = saved.value[ch.subject + "|" + ch.name] ?: ""
                        }
                    }
                }
            }
            GField(subject, { subject = it }, "Subject")
            GField(chapter, { chapter = it }, "Chapter")
            PillButton(
                if (loading) "Writing notes..." else "Make notes",
                Modifier.fillMaxWidth(), icon = I.Sparkle,
                enabled = !loading && key.isNotBlank() && chapter.isNotBlank()
            ) {
                loading = true
                error = ""
                html = ""
                scope.launch {
                    val sub = subject.ifBlank { "Class 10" }
                    val r = withContext(Dispatchers.IO) { AiNotes.generate(key.trim(), sub, chapter.trim()) }
                    r.onSuccess {
                        html = it
                        Store.saveNote(c, "$sub|${chapter.trim()}", it)
                        saved.value = Store.notes(c)
                    }.onFailure { error = it.message ?: "Something went wrong" }
                    loading = false
                }
            }
            if (loading) Bar(0.5f)
            if (error.isNotEmpty()) Text(error, color = Danger, fontSize = 13.sp)
        }
        if (html.isNotEmpty()) {
            Glass(pad = 4.dp) { HtmlView(html, Modifier.fillMaxWidth().height(560.dp)) }
        }
        if (saved.value.isNotEmpty()) {
            Glass {
                SectionTitle(I.Book, "Saved notes", "Work offline")
                saved.value.keys.reversed().forEach { k ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .press {
                                subject = k.substringBefore("|")
                                chapter = k.substringAfter("|")
                                html = saved.value[k] ?: ""
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Ico(I.Pen, 16.dp, Mist)
                        Text(k.replace("|", ": "))
                    }
                }
            }
        }
    } else {
        Glass(Modifier.enter(1)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PandaLogo(44.dp)
                Column {
                    Text("Ask Pando", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Knows your streak, weak chapters and goals", color = Mist, fontSize = 12.sp)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Plan my day", "I feel lazy, help", "Revision plan for boards", "Which chapters first?")) { q ->
                    Chip(q, false) { coachQ = q }
                }
            }
            GField(coachQ, { coachQ = it }, "Your question")
            PillButton(
                if (loading) "Thinking..." else "Ask Pando",
                Modifier.fillMaxWidth(), icon = I.Sparkle,
                enabled = !loading && key.isNotBlank() && coachQ.isNotBlank()
            ) {
                loading = true
                error = ""
                scope.launch {
                    val weak = Store.chapters(c).filter { it.weak && !it.done }.take(6).joinToString { it.name }
                    val ctx = "Name: ${Store.getStr(c, "name", "student")}. Days to boards: " +
                        (Store.daysUntil(Store.date(c, "board"))?.toString() ?: "unknown") +
                        ". Streak: ${Store.streak(c)} days. Studied today: ${studiedTodayMin(c)} min. " +
                        "Pending goals: ${Store.todaySummary(c)}. Weak chapters: ${weak.ifEmpty { "none marked" }}. " +
                        "Chapters left: ${Store.chapters(c).count { !it.done }}."
                    val sys = "You are Pando, a friendly but firm study coach for a Class 10 student in India preparing for board exams. " +
                        "Be practical and brief (under 150 words), use short bullet points, no long lectures. Student context: $ctx"
                    val r = withContext(Dispatchers.IO) { AiNotes.ask(key.trim(), sys, coachQ.trim()) }
                    r.onSuccess { coachA = it }.onFailure { error = it.message ?: "Something went wrong" }
                    loading = false
                }
            }
            if (error.isNotEmpty()) Text(error, color = Danger, fontSize = 13.sp)
        }
        if (coachA.isNotEmpty()) Glass(Modifier.enter(0)) { Text(coachA) }
    }
}

// ================================================================== GARDEN + BOSSES
@Composable
fun GardenPage(tick: Int) {
    val c = LocalContext.current
    val hist = remember(tick / 10) { Store.history(c) }
    val grown = hist.count { it.mode == "study" && it.done && it.minutes >= 10 }
    val plants = listOf("Sprout" to 0, "Fern" to 3, "Bonsai" to 8, "Sakura" to 15, "Oak" to 25, "Cactus king" to 40)
    val bosses = listOf("Lazy Slime" to 30, "Procrastination Goblin" to 45, "Distraction Dragon" to 60)
    val live = Store.live(c)
    val xp = Store.xp(c)

    Glass(Modifier.enter(0)) {
        SectionTitle(I.Leaf, "Focus garden", "Every finished study session (10+ min) grows it. $grown so far")
        plants.forEach { (n, need) ->
            val open = grown >= need
            val p = if (need == 0) 1f else (grown.toFloat() / need).coerceIn(0f, 1f)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.height(64.dp).padding(end = 4.dp), contentAlignment = Alignment.Center) {
                    Plant(p, 56.dp, if (open) Snow else Mist)
                }
                Column(Modifier.weight(1f)) {
                    Text(n, fontWeight = FontWeight.SemiBold, color = if (open) Snow else Mist)
                    Text(if (open) "Unlocked" else "$grown / $need sessions", color = Mist, fontSize = 12.sp)
                    if (!open) Bar(p, Modifier.padding(top = 4.dp))
                }
                if (!open) Ico(I.Lock, 18.dp, Mist)
            }
        }
    }

    Glass(Modifier.enter(1)) {
        SectionTitle(I.Crown, "Boss battles", "Finish a full locked timer without quitting")
        bosses.forEach { (n, min) ->
            val beaten = hist.any { it.done && it.tag == "Boss: $n" }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(if (beaten) I.Trophy else I.Bolt, 44.dp, if (beaten) Good else Snow)
                Column(Modifier.weight(1f)) {
                    Text(n, fontWeight = FontWeight.SemiBold)
                    Text(if (beaten) "Defeated" else "$min min focus", color = if (beaten) Good else Mist, fontSize = 12.sp)
                }
                PillButton(if (beaten) "Again" else "Fight", filled = !beaten, enabled = live == null) {
                    startFocus(c, "study", "countdown", min, "Boss: $n")
                }
            }
        }
    }

    Glass(Modifier.enter(2)) {
        SectionTitle(I.Trophy, "Level ${xp / 100 + 1}", "$xp XP")
        Bar((xp % 100) / 100f)
        Text("1 XP per study minute, 10 XP per finished goal.", color = Mist, fontSize = 12.sp)
    }
}

// ================================================================== MARKS TRACKER
@Composable
fun MarksPage() {
    val c = LocalContext.current
    var items by remember { mutableStateOf(Store.list(c, "marks")) }
    var subject by remember { mutableStateOf("") }
    var score by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("100") }
    val subjects = remember { Store.chapters(c).map { it.subject }.distinct() }

    // "date|subject|score|total"
    val rows = items.mapNotNull {
        val p = it.split("|")
        if (p.size == 4) {
            val s = p[2].toFloatOrNull()
            val t = p[3].toFloatOrNull()
            if (s != null && t != null && t > 0f) listOf(p[0], p[1], p[2], p[3], (s / t * 100f).toString()) else null
        } else null
    }
    val bySubject = rows.groupBy { it[1] }.mapValues { e -> e.value.map { it[4].toFloat() }.average().toFloat() }

    Glass(Modifier.enter(0)) {
        SectionTitle(I.Pen, "Add a test score", "Pre-boards, PETs, school tests")
        if (subjects.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subjects) { s -> Chip(s, subject == s) { subject = s } }
            }
        }
        GField(subject, { subject = it }, "Subject")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GField(score, { score = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) }, "Marks", Modifier.weight(1f), number = true)
            GField(total, { total = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) }, "Out of", Modifier.weight(1f), number = true)
        }
        PillButton(
            "Save score", Modifier.fillMaxWidth(), icon = I.Check,
            enabled = subject.isNotBlank() && score.toFloatOrNull() != null && (total.toFloatOrNull() ?: 0f) > 0f
        ) {
            items = items + "${LocalDate.now()}|${subject.trim().replace("|", " ")}|$score|$total"
            Store.setList(c, "marks", items)
            score = ""
        }
    }

    if (bySubject.isNotEmpty()) {
        Glass(Modifier.enter(1)) {
            SectionTitle(I.Chart, "Average by subject", "Weakest first - revise those")
            bySubject.entries.sortedBy { it.value }.forEach { (s, avg) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s, Modifier.weight(1f))
                    Text("${avg.toInt()}%", color = if (avg < 60f) Danger else Snow, fontWeight = FontWeight.SemiBold)
                }
                Bar(avg / 100f, danger = avg < 60f)
            }
        }
    }

    Glass(Modifier.enter(2)) {
        SectionTitle(I.Trophy, "History", "${rows.size} score${if (rows.size == 1) "" else "s"}")
        if (rows.isEmpty()) Text("No scores yet.", color = Mist, fontSize = 13.sp)
        items.reversed().forEach { raw ->
            val p = raw.split("|")
            if (p.size == 4) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p[1], fontWeight = FontWeight.SemiBold)
                        Text(p[0], color = Mist, fontSize = 11.sp)
                    }
                    Text("${p[2]} / ${p[3]}")
                    CloseX {
                        items = items - raw
                        Store.setList(c, "marks", items)
                    }
                }
            }
        }
    }
}

// ================================================================== FUTURE SELF
@Composable
fun FuturePage() {
    val c = LocalContext.current
    var items by remember { mutableStateOf(Store.list(c, "future")) }
    var txt by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(30) }

    Glass(Modifier.enter(0)) {
        SectionTitle(I.Mail, "Write to your future self", "Hidden until the day you pick, then shown on Home")
        GField(txt, { txt = it }, "Dear future me...")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 30, 90).forEach { d -> Chip("$d days", days == d) { days = d } }
        }
        PillButton("Seal message", Modifier.fillMaxWidth(), icon = I.Lock, enabled = txt.isNotBlank()) {
            val open = LocalDate.now().plusDays(days.toLong()).toString()
            items = items + (open + "|" + txt.trim().replace("\n", " "))
            Store.setList(c, "future", items)
            txt = ""
        }
    }
    Glass(Modifier.enter(1)) {
        SectionTitle(I.Clock, "Your messages")
        if (items.isEmpty()) Text("Nothing sealed yet.", color = Mist, fontSize = 13.sp)
        items.sortedBy { it.substringBefore("|") }.forEach { it0 ->
            val date = it0.substringBefore("|")
            val open = date <= Store.today()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ico(if (open) I.Mail else I.Lock, 18.dp, Mist)
                Column(Modifier.weight(1f)) {
                    Text(if (open) it0.substringAfter("|") else "Opens on $date")
                    if (open) Text("Sealed for $date", color = Mist, fontSize = 11.sp)
                }
                CloseX {
                    items = items - it0
                    Store.setList(c, "future", items)
                }
            }
        }
    }
}

// ================================================================== SETTINGS
@Composable
fun StatusRow(label: String, on: Boolean, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Ico(if (on) I.Check else I.Close, 18.dp, if (on) Good else Danger, 2.4f)
        Text(label, Modifier.weight(1f))
        if (!on) PillButton(action, filled = false, onClick = onAction)
    }
}

@Composable
fun SettingsPage(tick: Int) {
    val c = LocalContext.current
    val locked = Store.locked(c)
    var strict by remember { mutableStateOf(Store.strict(c)) }
    var every by remember { mutableStateOf(Store.restEvery(c)) }
    var target by remember { mutableStateOf(Store.getInt(c, "target", 120)) }
    var wallet by remember { mutableStateOf(Store.getInt(c, "wallet", 60)) }
    var name by remember { mutableStateOf(Store.getStr(c, "name", "")) }
    var pin by remember { mutableStateOf(Store.getStr(c, "pin", "")) }
    var pinNew by remember { mutableStateOf("") }
    var pinMsg by remember { mutableStateOf("") }
    val accessOn = Perms.accessibilityOn(c)
    val usageOn = Usage.hasAccess(c)
    val notifOn = NotificationManagerCompat.from(c).areNotificationsEnabled()
    val dpm = c.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    val admin = ComponentName(c, AdminReceiver::class.java)
    val adminOn = dpm.isAdminActive(admin)

    if (locked) {
        Glass(Modifier.enter(0)) { SectionTitle(I.Lock, "Locked", "Some settings are locked until your session ends") }
    }

    Glass(Modifier.enter(1)) {
        SectionTitle(I.Shield, "Strict mode", "No easy way out of a session")
        ToggleRow(
            "Strict mode", "Stopping or pausing needs a wait or your PIN, and the Settings app is blocked during focus.",
            strict, !locked && pin.isEmpty()
        ) {
            strict = it
            Store.setStrict(c, it)
        }
        if (pin.isNotEmpty()) Text("Strict mode stays on while a PIN is set.", color = Mist, fontSize = 11.sp)
    }

    Glass(Modifier.enter(2)) {
        SectionTitle(I.Lock, "Parent / friend PIN", "Give the PIN to someone else so only they can end a session")
        if (pin.isEmpty()) {
            GField(pinNew, { pinNew = it.filter { ch -> ch.isDigit() }.take(6); pinMsg = "" }, "New PIN (4 to 6 digits)", password = true, number = true, enabled = !locked)
            PillButton("Set PIN", Modifier.fillMaxWidth(), icon = I.Check, enabled = !locked && pinNew.length >= 4) {
                Store.setStr(c, "pin", pinNew)
                Store.setStrict(c, true)
                strict = true
                pin = pinNew
                pinNew = ""
                pinMsg = "PIN set. Now hand the phone to your parent to change it, or forget it yourself."
            }
        } else {
            Text("PIN is ON. Stopping or pausing a session asks for it.", color = Good, fontSize = 13.sp)
            GField(pinNew, { pinNew = it.filter { ch -> ch.isDigit() }.take(6); pinMsg = "" }, "Enter current PIN to remove", password = true, number = true, enabled = !locked)
            PillButton("Remove PIN", Modifier.fillMaxWidth(), filled = false, enabled = !locked && pinNew.isNotEmpty()) {
                if (pinNew == pin) {
                    Store.setStr(c, "pin", "")
                    pin = ""
                    pinMsg = "PIN removed."
                } else {
                    pinMsg = "Wrong PIN."
                }
                pinNew = ""
            }
        }
        if (pinMsg.isNotEmpty()) Text(pinMsg, color = Mist, fontSize = 12.sp)
    }

    Glass(Modifier.enter(3)) {
        SectionTitle(I.Bell, "Reminders", "While you rest")
        Text("Rest reminder every", color = Mist, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15).forEach { m ->
                Chip("$m min", every == m, enabled = !locked) {
                    every = m
                    Store.setRestEvery(c, m)
                }
            }
        }
        FlagRow("quotes", "Daily motivation notifications", "About twice a day.", false, true)
    }

    Glass(Modifier.enter(4)) {
        SectionTitle(I.Target, "Goals and wallet")
        Text("Daily focus target", color = Mist, fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(60, 120, 180, 240, 360)) { m ->
                Chip("${m / 60}h", target == m) {
                    target = m
                    Store.setInt(c, "target", m)
                }
            }
        }
        Text("Time wallet (distracting apps per day)", color = Mist, fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(0, 30, 60, 90, 120)) { m ->
                Chip(if (m == 0) "Off" else "$m min", wallet == m, enabled = !locked) {
                    wallet = m
                    Store.setInt(c, "wallet", m)
                }
            }
        }
        GField(name, { name = it; Store.setStr(c, "name", it.trim()) }, "Your name")
    }

    Glass(Modifier.enter(5)) {
        SectionTitle(I.Shield, "Permissions", "LockedIn needs these to work")
        StatusRow("App blocker (Accessibility)", accessOn, "Open") {
            c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        StatusRow("Screen time (Usage access)", usageOn, "Open") {
            c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        StatusRow("Notifications", notifOn, "Open") {
            c.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    Glass(Modifier.enter(6)) {
        SectionTitle(I.Lock, "Uninstall protection", "Device-admin lock for LockedIn")
        Text(
            "While on, LockedIn can't be uninstalled until you switch this off. Switching off is blocked during strict focus sessions.",
            color = Mist, fontSize = 12.sp
        )
        StatusRow("Protection", adminOn, "Turn on") {
            c.startActivity(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Prevents LockedIn from being uninstalled during your study time.")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        if (adminOn) PillButton("Turn off protection", Modifier.fillMaxWidth(), filled = false, enabled = !locked) {
            dpm.removeActiveAdmin(admin)
        }
    }

    Glass(Modifier.enter(7)) {
        SectionTitle(I.Eye, "Privacy")
        Text(
            "Everything stays on your phone. LockedIn reads which app, website or YouTube/Reels page is open only to apply your rules. " +
                "It never saves or uploads your screen. Your API key is sent only to Anthropic when you ask for notes or coach.",
            color = Mist, fontSize = 12.sp
        )
    }

    Text("LockedIn 3.0", color = Mist, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
}
