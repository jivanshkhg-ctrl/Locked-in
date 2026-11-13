package com.thandapanda.lockedin
import androidx.compose.animation.core.animateFloat

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay

class LockActivity : ComponentActivity() {
    private var reason by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reason = intent?.getStringExtra("reason") ?: ""
        setContent {
            LiTheme {
                LockScreen(reason = reason, onHome = { goHome() }, onDone = { finish() })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        reason = intent.getStringExtra("reason") ?: ""
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }
}

@Composable
fun LockScreen(reason: String, onHome: () -> Unit, onDone: () -> Unit) {
    val c = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val lv = Store.live(c)
    val blocking = Store.blocking(c)
    // Nothing to enforce any more (session ended, paused or on a break): leave the lock screen,
    // unless this lock was shown for a daily app limit.
    val limitLock = reason.startsWith("Daily limit")
    LaunchedEffect(now) { if (blocking == "none" && !limitLock) onDone() }
    BackHandler { onHome() }

    Aurora {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val inf = rememberInfiniteTransition(label = "lock")
                val pulse by inf.animateFloat(
                    0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "p"
                )
                Box(Modifier.size(170.dp).enter(0), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2
                        for (k in 0..1) {
                            val t = (pulse + k * 0.5f) % 1f
                            drawCircle(
                                Color.White.copy(alpha = (1f - t) * 0.35f),
                                radius = r * (0.55f + 0.45f * t),
                                style = Stroke(2.dp.toPx())
                            )
                        }
                    }
                    PandaLogo(92.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(40.dp)
                            .clip(CircleShape).background(SilverBrush),
                        contentAlignment = Alignment.Center
                    ) { Ico(I.Lock, 20.dp, Ink, 2.2f) }
                }
                Text(
                    if (limitLock) "Limit reached" else if (lv?.mode == "rest") "You're on rest" else "Focus is ON",
                    fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.enter(1)
                )
                if (reason.isNotEmpty()) Text(reason, color = Mist, textAlign = TextAlign.Center, modifier = Modifier.enter(1))
                if (lv != null) {
                    val big = if (lv.remaining >= 0) fmtClock(lv.remaining) else fmtClock(lv.elapsed)
                    Text(big, fontSize = 56.sp, fontWeight = FontWeight.Bold, modifier = Modifier.enter(2))
                }
                Glass(Modifier.enter(3)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Ico(I.Target, 18.dp, Mist)
                        Text("Today you must finish", color = Mist, fontSize = 12.sp)
                    }
                    Text(Store.todaySummary(c))
                }
                Text(Quotes.today(), color = Mist, textAlign = TextAlign.Center, fontSize = 13.sp, modifier = Modifier.enter(4))
                PillButton("Back to home screen", Modifier.fillMaxWidth().enter(4), icon = I.Home) { onHome() }
                if (lv != null && blocking != "none") {
                    GatedButton("Stop focus", 120, danger = true) {
                        endFocus(c)
                        onDone()
                    }
                }
                Footer()
            }
        }
    }
}
