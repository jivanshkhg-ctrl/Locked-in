package com.thandapanda.lockedin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Generated icon set. Every icon is a path on a 24x24 grid, drawn in code (no emoji, no image files).
enum class I { Home, Timer, Shield, Calendar, Sparkle, Flame, Target, Lock, Moon, Book, Leaf, Bolt, Chart, Mail, Gear, Pause, Play, Stop, Check, Close, Back, Bell, Clock, Wallet, Crown, Plus, Pen, Globe, Video, Phone, Trophy, Refresh, Eye, Hourglass }

private val PATHS: Map<I, String> = mapOf(
    I.Home to "M3,11 L12,3 L21,11 M5,9.5 V20 H10 V14 H14 V20 H19 V9.5",
    I.Timer to "M4,13.5 a8,8 0 1,0 16,0 a8,8 0 1,0 -16,0 Z M12,13.5 L12,9 M9.5,2.5 L14.5,2.5 M12,2.5 L12,5.5",
    I.Shield to "M12,3 L19.5,6 V12 C19.5,16.6 16.3,19.8 12,21 C7.7,19.8 4.5,16.6 4.5,12 V6 Z M8.5,12 L11,14.5 L15.5,9.5",
    I.Calendar to "M6.5,5 H17.5 a3,3 0 0 1 3,3 V17.5 a3,3 0 0 1 -3,3 H6.5 a3,3 0 0 1 -3,-3 V8 a3,3 0 0 1 3,-3 Z M3.5,10 L20.5,10 M8,3 L8,7 M16,3 L16,7",
    I.Sparkle to "M12,2 C12.9,8.2 15.8,11.1 22,12 C15.8,12.9 12.9,15.8 12,22 C11.1,15.8 8.2,12.9 2,12 C8.2,11.1 11.1,8.2 12,2 Z",
    I.Flame to "M12,2.5 C12.6,6.5 17.5,8.5 17.5,14 C17.5,17.6 15,20.5 12,20.5 C9,20.5 6.5,17.6 6.5,14 C6.5,11.8 7.6,10.3 8.8,9 C9.2,10.6 10,11.4 11,11.4 C11.6,9 11.4,5.5 12,2.5 Z",
    I.Target to "M3,12 a9,9 0 1,0 18,0 a9,9 0 1,0 -18,0 Z M7,12 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 Z M10.8,12 a1.2,1.2 0 1,0 2.4,0 a1.2,1.2 0 1,0 -2.4,0 Z",
    I.Lock to "M8,11 H16 a3,3 0 0 1 3,3 V18 a3,3 0 0 1 -3,3 H8 a3,3 0 0 1 -3,-3 V14 a3,3 0 0 1 3,-3 Z M8,11 V8 C8,5.8 9.8,4 12,4 C14.2,4 16,5.8 16,8 V11 M12,15 L12,17",
    I.Moon to "M20.5,14.5 C19.3,15.4 17.8,16 16.2,16 C12.1,16 8.8,12.7 8.8,8.6 C8.8,7 9.3,5.6 10.1,4.4 C6.5,5.3 4,8.6 4,12.4 C4,17 7.7,20.7 12.3,20.7 C16,20.7 19.2,18.3 20.5,14.5 Z",
    I.Book to "M12,6.5 C10,4.8 7,4.3 3.5,4.8 V18.8 C7,18.3 10,18.8 12,20.5 C14,18.8 17,18.3 20.5,18.8 V4.8 C17,4.3 14,4.8 12,6.5 Z M12,6.5 V20.5",
    I.Leaf to "M12,21 V11 M12,15 C8,15 5.5,12.5 5.5,8.5 C9.5,8.5 12,11 12,15 Z M12,12 C12,8 14.5,5 18.5,5 C18.5,9 16,12 12,12 Z",
    I.Bolt to "M13,2.5 L5,13.5 H11 L10,21.5 L19,10 H13 Z",
    I.Chart to "M4,20.5 H20.5 M7.5,17 V12 M12,17 V6.5 M16.5,17 V9.5",
    I.Mail to "M6,5.5 H18 a3,3 0 0 1 3,3 V15.5 a3,3 0 0 1 -3,3 H6 a3,3 0 0 1 -3,-3 V8.5 a3,3 0 0 1 3,-3 Z M3.5,7.5 L12,13.5 L20.5,7.5",
    I.Gear to "M8.8,12 a3.2,3.2 0 1,0 6.4,0 a3.2,3.2 0 1,0 -6.4,0 Z M4.8,12 a7.2,7.2 0 1,0 14.4,0 a7.2,7.2 0 1,0 -14.4,0 Z M19.2,12 L21.8,12 M17.09,17.09 L18.93,18.93 M12,19.2 L12,21.8 M6.91,17.09 L5.07,18.93 M4.8,12 L2.2,12 M6.91,6.91 L5.07,5.07 M12,4.8 L12,2.2 M17.09,6.91 L18.93,5.07",
    I.Pause to "M8.5,5.5 V18.5 M15.5,5.5 V18.5",
    I.Play to "M7.5,4.5 L19.5,12 L7.5,19.5 Z",
    I.Stop to "M8,6 H16 a2,2 0 0 1 2,2 V16 a2,2 0 0 1 -2,2 H8 a2,2 0 0 1 -2,-2 V8 a2,2 0 0 1 2,-2 Z",
    I.Check to "M5,12.5 L10,17.5 L19,7",
    I.Close to "M6,6 L18,18 M18,6 L6,18",
    I.Back to "M15,5 L8,12 L15,19",
    I.Bell to "M6,17 V11 C6,7.7 8.7,5 12,5 C15.3,5 18,7.7 18,11 V17 L20,19 H4 Z M10,21.5 H14",
    I.Clock to "M3,12 a9,9 0 1,0 18,0 a9,9 0 1,0 -18,0 Z M12,7 V12 L15.5,14",
    I.Wallet to "M6,6.5 H18 a3,3 0 0 1 3,3 V16.5 a3,3 0 0 1 -3,3 H6 a3,3 0 0 1 -3,-3 V9.5 a3,3 0 0 1 3,-3 Z M3,10.5 H21 M16,15 a1,1 0 1,0 2,0 a1,1 0 1,0 -2,0 Z",
    I.Crown to "M4,17.5 L3,7 L8.5,11 L12,5 L15.5,11 L21,7 L20,17.5 Z M5,20.5 H19",
    I.Plus to "M12,5 V19 M5,12 H19",
    I.Pen to "M4,20 L4.8,15.2 L16,4 L20,8 L8.8,19.2 Z M13.5,6.5 L17.5,10.5",
    I.Globe to "M3,12 a9,9 0 1,0 18,0 a9,9 0 1,0 -18,0 Z M3,12 H21 M12,3 C14.8,5.6 14.8,18.4 12,21 C9.2,18.4 9.2,5.6 12,3",
    I.Video to "M7,5.5 H17 a4,4 0 0 1 4,4 V14.5 a4,4 0 0 1 -4,4 H7 a4,4 0 0 1 -4,-4 V9.5 a4,4 0 0 1 4,-4 Z M10,9.5 L15,12 L10,14.5 Z",
    I.Phone to "M10,2.5 H14 a3,3 0 0 1 3,3 V18.5 a3,3 0 0 1 -3,3 H10 a3,3 0 0 1 -3,-3 V5.5 a3,3 0 0 1 3,-3 Z M10.5,18.5 L13.5,18.5",
    I.Trophy to "M7,4 H17 V10 C17,12.8 14.8,15 12,15 C9.2,15 7,12.8 7,10 Z M7,6 H4 V8 C4,9.7 5.3,11 7,11 M17,6 H20 V8 C20,9.7 18.7,11 17,11 M12,15 V19 M8.5,20.5 H15.5",
    I.Refresh to "M20,12 C20,16.4 16.4,20 12,20 C7.6,20 4,16.4 4,12 C4,7.6 7.6,4 12,4 C14.6,4 16.9,5.2 18.4,7 M18.8,3 V7.5 H14.3",
    I.Eye to "M2,12 C5,6.5 8.5,5 12,5 C15.5,5 19,6.5 22,12 C19,17.5 15.5,19 12,19 C8.5,19 5,17.5 2,12 Z M9,12 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0 Z",
    I.Hourglass to "M6,3 H18 M6,21 H18 M7,3 C7,9 11,10.5 12,12 C13,13.5 17,15 17,21 M17,3 C17,9 13,10.5 12,12 C11,13.5 7,15 7,21"
)

private val FILLED: Set<I> = setOf(I.Sparkle, I.Bolt, I.Play, I.Stop)

@Composable
fun Ico(k: I, size: Dp = 22.dp, color: Color = Snow, stroke: Float = 1.8f, modifier: Modifier = Modifier) {
    val path: Path = remember(k) { PathParser().parsePathString(PATHS.getValue(k)).toPath() }
    val filled = k in FILLED
    Canvas(modifier.size(size)) {
        val s = this.size.width / 24f
        scale(s, Offset.Zero) {
            drawPath(
                path, color,
                style = if (filled) Fill else Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}
