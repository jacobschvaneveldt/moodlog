package app.moodlog.ui.log

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.moodlog.data.Emotion
import app.moodlog.data.Emotions
import app.moodlog.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/** One ring segment, angles in degrees on the un-rotated wheel. */
private class Segment(val emotion: Emotion, val start: Float, val sweep: Float)

/** Lays out the wheel once: every outermost feeling gets an equal slice; parents span their children. */
private val SEGMENTS: List<List<Segment>> = run {
    val rings = List(3) { mutableListOf<Segment>() }
    val leafCount = Emotions.core.sumOf { c -> c.children.sumOf { m -> m.children.size.coerceAtLeast(1) } }
    val per = 360f / leafCount
    var angle = 0f
    for (c in Emotions.core) {
        val cStart = angle
        for (m in c.children) {
            val mStart = angle
            for (l in m.children) { rings[2] += Segment(l, angle, per); angle += per }
            if (m.children.isEmpty()) angle += per
            rings[1] += Segment(m, mStart, angle - mStart)
        }
        rings[0] += Segment(c, cStart, angle - cStart)
    }
    rings
}

private fun Segment.center() = start + sweep / 2f

/**
 * A feelings wheel whose center sits on the left edge of the screen, so all three rings are visible
 * at once. Scroll up and down to turn it; tap any feeling to select it.
 */
@Composable
fun EmotionWheel(
    selectedId: String?,
    onSelect: (Emotion) -> Unit,
    modifier: Modifier = Modifier,
    onScrollStart: () -> Unit = {},
) {
    // Start with the first core emotion facing right; jump to the selection when editing.
    var rotation by remember {
        val sel = selectedId?.let { id -> SEGMENTS.flatten().firstOrNull { it.emotion.id == id } }
        mutableFloatStateOf(-(sel ?: SEGMENTS[0][0]).center())
    }
    // Plain (non-state) values written while drawing, read by gestures.
    val geo = remember { object { var degPerPx = 0.2f; var width = 0f } }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val scrollState = rememberScrollableState { delta ->
        rotation = (rotation + delta * geo.degPerPx) % 360f
        delta
    }

    LaunchedEffect(scrollState.isScrollInProgress) { if (scrollState.isScrollInProgress) onScrollStart() }

    val measurer = rememberTextMeasurer()
    val styles = remember {
        listOf(
            TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            TextStyle(fontSize = 11.5.sp),
        )
    }
    // Text layouts are measured once and reused every frame, so turning the wheel stays smooth.
    val layouts = remember { HashMap<String, TextLayoutResult>() }

    Canvas(
        modifier
            .clipToBounds()
            .scrollable(scrollState, Orientation.Vertical)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val cx = -WHEEL_OFFSET_DP.dp.toPx()
                    val cy = size.height / 2f
                    val r = hypot(pos.x - cx, pos.y - cy)
                    val radii = ringRadii(size.width.toFloat(), cx)
                    val ring = (0 until 3).firstOrNull { r >= radii[it] && r < radii[it + 1] } ?: return@detectTapGestures
                    var a = (atan2(pos.y - cy, pos.x - cx) * 180f / PI.toFloat()) - rotation
                    a = ((a % 360f) + 360f) % 360f
                    SEGMENTS[ring].firstOrNull { a >= it.start && a < it.start + it.sweep }?.let { currentOnSelect(it.emotion) }
                }
            }
    ) {
        val cx = -WHEEL_OFFSET_DP.dp.toPx()
        val center = Offset(cx, size.height / 2f)
        val radii = ringRadii(size.width, cx)
        geo.degPerPx = (180f / PI.toFloat()) / ((radii[1] + radii[2]) / 2f)
        if (geo.width != size.width) { geo.width = size.width; layouts.clear() }
        val gap = 1.5.dp.toPx()

        for (ring in 0 until 3) {
            val inner = radii[ring]; val outer = radii[ring + 1]
            val mid = (inner + outer) / 2f
            val width = outer - inner - gap
            val gapDeg = gap / mid * 180f / PI.toFloat()
            val maxText = (width - 14.dp.toPx()).toInt().coerceAtLeast(1)
            for (seg in SEGMENTS[ring]) {
                val base = Color(seg.emotion.colorArgb)
                val selected = seg.emotion.id == selectedId
                val fill = when {
                    selected -> Palette.Text
                    ring == 0 -> base
                    ring == 1 -> lerp(Palette.Background, base, 0.55f)
                    else -> lerp(Palette.Background, base, 0.28f)
                }
                val textColor = when {
                    selected -> Palette.Background
                    ring == 0 -> Palette.Background
                    else -> Palette.Text
                }
                drawArc(
                    color = fill,
                    startAngle = seg.start + rotation + gapDeg / 2f,
                    sweepAngle = seg.sweep - gapDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - mid, center.y - mid),
                    size = Size(mid * 2, mid * 2),
                    style = Stroke(width),
                )
                val layout = layouts.getOrPut(seg.emotion.id) {
                    measurer.measure(
                        seg.emotion.name, styles[ring], overflow = TextOverflow.Ellipsis, maxLines = 1,
                        constraints = Constraints(maxWidth = maxText),
                    )
                }
                rotate(seg.center() + rotation, pivot = center) {
                    drawText(
                        layout,
                        color = textColor,
                        topLeft = Offset(center.x + mid - layout.size.width / 2f, center.y - layout.size.height / 2f),
                    )
                }
            }
        }
    }
}

/** How far the wheel's center sits past the left edge of the screen. */
private const val WHEEL_OFFSET_DP = 6

/** Boundaries of the three rings, scaled so the outer ring ends just inside the right edge. */
private fun ringRadii(width: Float, cx: Float): FloatArray {
    val maxR = width - cx - 4f
    return floatArrayOf(maxR * 0.07f, maxR * 0.34f, maxR * 0.62f, maxR)
}
