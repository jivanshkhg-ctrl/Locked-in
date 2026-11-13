package com.thandapanda.lockedin

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------------------------------------------------------------- palette (black & white glass)
val Ink = Color(0xFF050505)
val Graphite = Color(0xFF17181C)
val Snow = Color(0xFFF5F6F8)
val Mist = Color(0xFF9AA0AA)
val GlassTop = Color(0x2EFFFFFF)
val GlassBot = Color(0x0AFFFFFF)
val Danger = Color(0xFFFF7A7A)
val Good = Color(0xFF8CF0B0)
val SilverBrush = Brush.linearGradient(listOf(Color.White, Color(0xFFC3C7CF)))

@Composable
fun LiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Snow,
            onPrimary = Ink,
            background = Ink,
            surface = Graphite,
            onSurface = Snow,
            onBackground = Snow,
            secondary = Mist
        ),
        content = content
    )
}

// ---------------------------------------------------------------- animated black/white aurora
@Composable
fun Aurora(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "a"
    )
    val b by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(23000, easing = LinearEasing), RepeatMode.Reverse),
        label = "b"
    )
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF121317), Ink, Color(0xFF0C0C0F))))
            .drawBehind {
                val w = size.width
                val h = size.height
                val c1 = Offset(w * (0.1f + 0.6f * a), h * (0.08f + 0.1f * b))
                val c2 = Offset(w * (0.95f - 0.7f * a), h * (0.55f + 0.12f * b))
                val c3 = Offset(w * (0.2f + 0.3f * b), h * 0.95f)
                drawCircle(Brush.radialGradient(listOf(Color(0x40FFFFFF), Color.Transparent), c1, w * 0.85f), w * 0.85f, c1)
                drawCircle(Brush.radialGradient(listOf(Color(0x26FFFFFF), Color.Transparent), c2, w * 0.8f), w * 0.8f, c2)
                drawCircle(Brush.radialGradient(listOf(Color(0x1FFFFFFF), Color.Transparent), c3, w * 0.7f), w * 0.7f, c3)
            },
        content = content
    )
}

// ---------------------------------------------------------------- motion helpers
// Squashes slightly while pressed and springs back. Put it FIRST in a modifier chain so the whole card scales.
@Composable
fun Modifier.press(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = 0.45f, stiffness = 600f),
        label = "press"
    )
    return this
        .graphicsLayer {
            scaleX = sc
            scaleY = sc
        }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

// Fade + rise entrance. Give each card a rising index for a staggered reveal.
@Composable
fun Modifier.enter(i: Int): Modifier {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(55L * i.coerceAtMost(8))
        shown = true
    }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(450, easing = FastOutSlowInEasing), label = "enter")
    return this.graphicsLayer {
        alpha = a
        translationY = (1f - a) * 44f
    }
}

// Counts up from 0 the first time it is shown, then follows the value.
@Composable
fun animInt(target: Int): Int {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val v by animateIntAsState(if (go) target else 0, tween(900, easing = FastOutSlowInEasing), label = "count")
    return v
}

// ---------------------------------------------------------------- glass card
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    pad: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    var m = modifier.fillMaxWidth()
    if (onClick != null) m = m.press(onClick = onClick)
    m = m
        .clip(shape)
        .background(Brush.linearGradient(listOf(GlassTop, GlassBot)))
        .border(1.dp, Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x0FFFFFFF))), shape)
    Column(m.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun IconBadge(icon: I, size: Dp = 38.dp, tint: Color = Snow) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0x40FFFFFF), Color(0x0DFFFFFF))))
            .border(1.dp, Color(0x33FFFFFF), CircleShape),
        contentAlignment = Alignment.Center
    ) { Ico(icon, size * 0.55f, tint) }
}

@Composable
fun SectionTitle(icon: I, text: String, sub: String = "") {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(icon)
        Column {
            Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            if (sub.isNotEmpty()) Text(sub, color = Mist, fontSize = 12.sp)
        }
    }
}

@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: I? = null,
    filled: Boolean = true,
    danger: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val hap = LocalHapticFeedback.current
    val shape = RoundedCornerShape(50)
    val fg = if (filled || danger) Ink else Snow
    val bg = when {
        danger -> Brush.linearGradient(listOf(Color(0xFFFF9A9A), Color(0xFFFF6B6B)))
        filled -> SilverBrush
        else -> Brush.linearGradient(listOf(GlassTop, GlassBot))
    }
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .press(enabled) {
                hap.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, Color(0x40FFFFFF), shape)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Ico(icon, 18.dp, fg, 2f)
            Text(text, color = fg, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, enabled: Boolean = true, icon: I? = null, onClick: () -> Unit) {
    val hap = LocalHapticFeedback.current
    val shape = RoundedCornerShape(50)
    val fg by animateColorAsState(if (selected) Ink else Snow, tween(200), label = "chipfg")
    Box(
        Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .press(enabled) {
                hap.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .clip(shape)
            .background(if (selected) SilverBrush else Brush.linearGradient(listOf(GlassTop, GlassBot)))
            .border(1.dp, Color(0x33FFFFFF), shape)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) Ico(icon, 15.dp, fg, 2f)
            Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// ---------------------------------------------------------------- toggles, checkbox, fields
@Composable
fun GSwitch(on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (on) 20.dp else 0.dp, spring(dampingRatio = 0.55f, stiffness = 600f), label = "swx")
    val bg by animateColorAsState(if (on) Snow else Color(0x33FFFFFF), tween(200), label = "swbg")
    val knob by animateColorAsState(if (on) Ink else Mist, tween(200), label = "swk")
    Box(
        Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
            .clickable(enabled = enabled) { onChange(!on) }
            .padding(3.dp)
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(22.dp)
                .clip(CircleShape)
                .background(knob)
        )
    }
}

@Composable
fun ToggleRow(title: String, sub: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (sub.isNotEmpty()) Text(sub, color = Mist, fontSize = 12.sp)
        }
        GSwitch(checked, enabled, onChange)
    }
}

@Composable
fun FlagRow(key: String, title: String, sub: String, locked: Boolean, def: Boolean = false) {
    val c = LocalContext.current
    var on by remember { mutableStateOf(Store.flag(c, key, def)) }
    ToggleRow(title, sub, on, !locked) {
        on = it
        Store.setFlag(c, key, it)
    }
}

@Composable
fun GCheck(checked: Boolean, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    val bg by animateColorAsState(if (checked) Snow else Color.Transparent, tween(180), label = "cb")
    val sc by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "cs")
    Box(
        Modifier
            .press { onChange(!checked) }
            .padding(6.dp)
            .size(24.dp)
            .clip(shape)
            .background(bg)
            .border(1.6.dp, if (checked) Snow else Mist, shape),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.graphicsLayer {
            scaleX = sc
            scaleY = sc
        }) { Ico(I.Check, 16.dp, Ink, 2.8f) }
    }
}

@Composable
fun CloseX(onClick: () -> Unit) {
    Box(Modifier.press(onClick = onClick).padding(8.dp)) { Ico(I.Close, 16.dp, Mist, 2f) }
}

@Composable
fun GField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    password: Boolean = false,
    number: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Snow,
            unfocusedBorderColor = Color(0x44FFFFFF),
            focusedLabelColor = Snow,
            unfocusedLabelColor = Mist,
            cursorColor = Snow,
            focusedTextColor = Snow,
            unfocusedTextColor = Snow
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun LabeledSlider(label: String, value: Int, min: Int, max: Int, step: Int, unit: String = "min", onChange: (Int) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Mist, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("$value $unit", fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(((it / step).roundToInt() * step).coerceIn(min, max)) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Snow,
                activeTrackColor = Snow,
                inactiveTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}

// ---------------------------------------------------------------- progress visuals
@Composable
fun Bar(p: Float, modifier: Modifier = Modifier, danger: Boolean = false) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val a by animateFloatAsState(if (go) p.coerceIn(0f, 1f) else 0f, tween(900, easing = FastOutSlowInEasing), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x22FFFFFF))
    ) {
        Box(
            Modifier
                .fillMaxWidth(a)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(
                    if (danger) Brush.horizontalGradient(listOf(Color(0xFFFFB0B0), Danger))
                    else Brush.horizontalGradient(listOf(Color(0xFF9EA3AD), Color.White))
                )
        )
    }
}

// Round progress with a soft glow, 60 ticks that light up as you advance, and a moving knob.
@Composable
fun Ring(progress: Float, dia: Dp, stroke: Dp = 12.dp, content: @Composable BoxScope.() -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val p by animateFloatAsState(if (go) progress.coerceIn(0f, 1f) else 0f, tween(900, easing = FastOutSlowInEasing), label = "ring")
    val t = rememberInfiniteTransition(label = "ringglow")
    val glow by t.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )
    Box(Modifier.size(dia), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val c = Offset(this.size.width / 2, this.size.height / 2)
            val r = this.size.width / 2
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = glow * 0.5f), Color.Transparent), c, r), r, c)
            val arcR = r - s * 1.8f
            val tl = Offset(c.x - arcR, c.y - arcR)
            val sz = Size(arcR * 2, arcR * 2)
            for (i in 0 until 60) {
                val ang = Math.toRadians(-90.0 + i * 6.0)
                val major = i % 5 == 0
                val r0 = arcR + s * 0.95f
                val r1 = r0 + if (major) s * 0.7f else s * 0.35f
                val lit = i / 60f <= p && p > 0f
                drawLine(
                    color = Color.White.copy(alpha = if (lit) 0.9f else 0.18f),
                    start = Offset(c.x + (r0 * cos(ang)).toFloat(), c.y + (r0 * sin(ang)).toFloat()),
                    end = Offset(c.x + (r1 * cos(ang)).toFloat(), c.y + (r1 * sin(ang)).toFloat()),
                    strokeWidth = if (major) s * 0.16f else s * 0.1f,
                    cap = StrokeCap.Round
                )
            }
            drawArc(Color(0x1FFFFFFF), 0f, 360f, false, tl, sz, style = Stroke(s))
            rotate(-90f, c) {
                drawArc(
                    Brush.sweepGradient(listOf(Color(0x77FFFFFF), Color.White, Color.White), c),
                    0f, 360f * p, false, tl, sz, style = Stroke(s, cap = StrokeCap.Round)
                )
            }
            if (p > 0f) {
                val ang = Math.toRadians(-90.0 + 360.0 * p)
                drawCircle(
                    Color.White, s * 0.72f,
                    Offset(c.x + (arcR * cos(ang)).toFloat(), c.y + (arcR * sin(ang)).toFloat())
                )
            }
        }
        content()
    }
}

// A plant drawn in code. It grows with progress, sways, and blooms at 100%.
@Composable
fun Plant(progress: Float, dia: Dp, color: Color = Snow) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val p by animateFloatAsState(if (go) progress.coerceIn(0f, 1f) else 0f, tween(1100, easing = FastOutSlowInEasing), label = "plant")
    val t = rememberInfiniteTransition(label = "sway")
    val sway by t.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sw"
    )
    Canvas(Modifier.size(dia)) {
        val w = this.size.width
        val h = this.size.height
        val base = Offset(w * 0.5f, h * 0.8f)
        val pot = Path().apply {
            moveTo(w * 0.33f, h * 0.8f)
            lineTo(w * 0.67f, h * 0.8f)
            lineTo(w * 0.61f, h * 0.97f)
            lineTo(w * 0.39f, h * 0.97f)
            close()
        }
        drawPath(pot, Color(0x40FFFFFF))
        drawPath(pot, Color(0x99FFFFFF), style = Stroke(w * 0.015f, join = StrokeJoin.Round))
        rotate(sway * p, base) {
            val topY = base.y - h * 0.62f * p
            drawLine(color, base, Offset(base.x, topY), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
            for (k in 0 until 4) {
                val lp = (p * 4.4f - k).coerceIn(0f, 1f)
                if (lp <= 0f) continue
                val y = base.y - (base.y - topY) * (0.2f + 0.2f * k)
                val len = w * 0.21f * lp * (1f - k * 0.1f)
                val left = Path().apply {
                    moveTo(base.x, y)
                    quadraticBezierTo(base.x - len * 0.5f, y - len * 0.8f, base.x - len, y - len * 0.25f)
                    quadraticBezierTo(base.x - len * 0.5f, y + len * 0.15f, base.x, y)
                    close()
                }
                val right = Path().apply {
                    moveTo(base.x, y)
                    quadraticBezierTo(base.x + len * 0.5f, y - len * 0.8f, base.x + len, y - len * 0.25f)
                    quadraticBezierTo(base.x + len * 0.5f, y + len * 0.15f, base.x, y)
                    close()
                }
                drawPath(left, color.copy(alpha = 0.9f))
                drawPath(right, color.copy(alpha = 0.9f))
            }
            drawCircle(color, w * 0.035f * (0.4f + 0.6f * p), Offset(base.x, topY))
            if (p > 0.97f) {
                drawCircle(color, w * 0.075f, Offset(base.x, topY - w * 0.02f), style = Stroke(w * 0.012f))
            }
        }
    }
}

// Own mascot, drawn in code. Blinks and bobs gently.
@Composable
fun PandaLogo(dia: Dp, animate: Boolean = true) {
    val t = rememberInfiniteTransition(label = "panda")
    val blink by t.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 4200
                1f at 0
                1f at 3900
                0.08f at 4010
                1f at 4150
            },
            RepeatMode.Restart
        ),
        label = "blink"
    )
    val bob by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )
    val b = if (animate) blink else 1f
    Canvas(
        Modifier
            .size(dia)
            .graphicsLayer { translationY = if (animate) -bob * dia.toPx() * 0.04f else 0f }
    ) {
        val w = this.size.width
        fun dot(x: Float, y: Float, r: Float, col: Color) = drawCircle(col, r * w, Offset(x * w, y * w))
        val ink = Color(0xFF0A0A0A)
        dot(0.27f, 0.27f, 0.12f, Color.White)
        dot(0.27f, 0.27f, 0.07f, ink)
        dot(0.73f, 0.27f, 0.12f, Color.White)
        dot(0.73f, 0.27f, 0.07f, ink)
        dot(0.5f, 0.57f, 0.32f, Color.White)
        dot(0.38f, 0.53f, 0.08f, ink)
        dot(0.62f, 0.53f, 0.08f, ink)
        val rx = 0.026f * w
        val ry = 0.026f * w * b
        drawOval(Color.White, Offset(0.385f * w - rx, 0.52f * w - ry), Size(rx * 2, ry * 2))
        drawOval(Color.White, Offset(0.615f * w - rx, 0.52f * w - ry), Size(rx * 2, ry * 2))
        dot(0.5f, 0.65f, 0.035f, ink)
    }
}

@Composable
fun PulseDot(color: Color = Danger) {
    val t = rememberInfiniteTransition(label = "dot")
    val a by t.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(
        Modifier
            .size(10.dp)
            .alpha(a)
            .clip(CircleShape)
            .background(color)
    )
}

// ---------------------------------------------------------------- selectors
@Composable
fun Segmented(labels: List<String>, index: Int, onChange: (Int) -> Unit) {
    val hap = LocalHapticFeedback.current
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color(0x1AFFFFFF))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(50))
            .padding(4.dp)
    ) {
        val w = maxWidth / labels.size
        val x by animateDpAsState(w * index, spring(dampingRatio = 0.75f, stiffness = 450f), label = "seg")
        Box(
            Modifier
                .offset(x = x)
                .width(w)
                .height(40.dp)
                .clip(RoundedCornerShape(50))
                .background(SilverBrush)
        )
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                val fg by animateColorAsState(if (i == index) Ink else Snow, tween(200), label = "segfg")
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .press {
                            hap.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onChange(i)
                        },
                    contentAlignment = Alignment.Center
                ) { Text(l, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
            }
        }
    }
}

// Drag the knob to the end to confirm.
@Composable
fun SlideButton(label: String, onDone: () -> Unit) {
    val hap = LocalHapticFeedback.current
    val knobPx = with(LocalDensity.current) { 52.dp.toPx() }
    val padPx = with(LocalDensity.current) { 4.dp.toPx() }
    var width by remember { mutableIntStateOf(0) }
    var drag by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val maxDrag = (width - knobPx - padPx * 2).coerceAtLeast(1f)
    val shown by animateFloatAsState(
        if (dragging) drag else 0f,
        if (dragging) snap() else spring(dampingRatio = 0.65f, stiffness = 300f),
        label = "slide"
    )
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .onSizeChanged { width = it.width }
            .clip(shape)
            .background(Brush.linearGradient(listOf(GlassTop, GlassBot)))
            .border(1.dp, Color(0x44FFFFFF), shape)
            .pointerInput(width) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        val done = drag >= maxDrag * 0.85f
                        dragging = false
                        drag = 0f
                        if (done) {
                            hap.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDone()
                        }
                    },
                    onDragCancel = {
                        dragging = false
                        drag = 0f
                    },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        drag = (drag + amount).coerceIn(0f, maxDrag)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            label,
            color = Snow,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .alpha((1f - shown / maxDrag).coerceIn(0.1f, 1f)),
            textAlign = TextAlign.Center
        )
        Box(
            Modifier
                .offset { IntOffset((shown + padPx).roundToInt(), 0) }
                .size(52.dp)
                .clip(CircleShape)
                .background(SilverBrush),
            contentAlignment = Alignment.Center
        ) { Ico(I.Play, 22.dp, Ink) }
    }
}

// ---------------------------------------------------------------- floating glass navigation
@Composable
fun GlassNav(tab: Int, onTab: (Int) -> Unit) {
    val items = listOf(I.Home to "Home", I.Timer to "Timer", I.Shield to "Block", I.Calendar to "Plan", I.Sparkle to "More")
    Glass(Modifier.padding(horizontal = 14.dp), radius = 30.dp, pad = 6.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val w = maxWidth / items.size
            val x by animateDpAsState(w * tab, spring(dampingRatio = 0.7f, stiffness = 400f), label = "nav")
            Box(
                Modifier
                    .offset(x = x)
                    .width(w)
                    .height(54.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x1AFFFFFF))))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
            )
            Row(Modifier.fillMaxWidth()) {
                items.forEachIndexed { i, (icon, label) ->
                    val sel = tab == i
                    val sc by animateFloatAsState(
                        if (sel) 1.18f else 1f,
                        spring(dampingRatio = 0.4f, stiffness = 500f),
                        label = "navscale"
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .height(54.dp)
                            .press { onTab(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(Modifier.graphicsLayer {
                            scaleX = sc
                            scaleY = sc
                        }) { Ico(icon, 22.dp, if (sel) Snow else Mist, if (sel) 2.2f else 1.7f) }
                        Text(
                            label, fontSize = 10.sp,
                            color = if (sel) Snow else Mist,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Footer() {
    Text(
        "Developed by Thandapanda",
        color = Color(0x88FFFFFF),
        fontSize = 10.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    )
}

// ---------------------------------------------------------------- formatting
fun fmtMin(ms: Long): String {
    val m = ms / 60000
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}

fun fmtClock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    else "%02d:%02d".format(s / 60, s % 60)
}

// ---------------------------------------------------------------- focus control
fun startFocus(
    c: Context, mode: String, type: String, durMin: Int, tag: String,
    pf: Int = 25, pb: Int = 5, pl: Int = 15
): Boolean {
    if (!Perms.accessibilityOn(c)) {
        Toast.makeText(c, "First turn ON the LockedIn blocker in Accessibility", Toast.LENGTH_LONG).show()
        c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return false
    }
    Store.startSession(c, mode, type, durMin, tag, pf, pb, pl)
    return true
}

fun endFocus(c: Context) {
    val l = Store.live(c)
    val ok = l != null && (l.type != "countdown" || l.remaining <= 0)
    Store.finishSession(c, ok)
    Notifier.clearOngoing(c)
}

// Stopping or pausing in strict mode needs either a wait, or (if you set one) a PIN that
// only your parent or a friend knows.
@Composable
fun GatedButton(label: String, waitSec: Int, danger: Boolean = false, onConfirm: () -> Unit) {
    val c = LocalContext.current
    val strict = Store.strict(c)
    val pin = Store.getStr(c, "pin", "")
    var running by remember { mutableStateOf(false) }
    var left by remember { mutableIntStateOf(waitSec) }
    var entry by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        if (running && pin.isEmpty()) {
            while (left > 0) {
                delay(1000)
                left--
            }
        }
    }

    when {
        !strict -> PillButton(label, Modifier.fillMaxWidth(), filled = false, danger = danger) { onConfirm() }
        !running -> PillButton(
            label, Modifier.fillMaxWidth(),
            icon = if (pin.isNotEmpty()) I.Lock else I.Hourglass, filled = false
        ) {
            left = waitSec
            running = true
        }
        pin.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ask your parent or friend for the PIN", color = Mist, fontSize = 13.sp)
            GField(entry, { entry = it.filter { ch -> ch.isDigit() }.take(6); wrong = false }, "PIN", password = true, number = true)
            if (wrong) Text("Wrong PIN", color = Danger, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Cancel", Modifier.weight(1f), filled = false) {
                    running = false
                    entry = ""
                }
                PillButton("Unlock", Modifier.weight(1f), danger = true) {
                    if (entry == pin) {
                        running = false
                        entry = ""
                        onConfirm()
                    } else {
                        wrong = true
                    }
                }
            }
        }
        left > 0 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Wait $left s...  still to do: " + Store.todaySummary(c), color = Mist, fontSize = 13.sp)
            PillButton("Cancel - keep going", Modifier.fillMaxWidth()) { running = false }
        }
        else -> PillButton("Confirm: $label", Modifier.fillMaxWidth(), danger = true) {
            running = false
            onConfirm()
        }
    }
}
