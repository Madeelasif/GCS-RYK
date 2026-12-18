package pk.edu.ghsc.erp.ui.components

import android.graphics.Color as AColor
import android.webkit.WebView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

/** Two-series vertical bar chart; tap a group to select it (the caller shows the detail text). */
@Composable
fun GroupedBarChart(
    labels: List<String>,
    a: List<Int>,
    b: List<Int>,
    colorA: Color,
    colorB: Color,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 150.dp
) {
    val maxV = maxOf(a.maxOrNull() ?: 1, b.maxOrNull() ?: 1).coerceAtLeast(1)
    Row(
        modifier.fillMaxWidth().height(chartHeight + 24.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        labels.forEachIndexed { i, label ->
            val sel = i == selected
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 1.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(
                        Modifier.weight(1f)
                            .fillMaxHeight((a.getOrElse(i) { 0 }.toFloat() / maxV).coerceIn(0.01f, 1f))
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(colorA)
                    )
                    Box(
                        Modifier.weight(1f)
                            .fillMaxHeight((b.getOrElse(i) { 0 }.toFloat() / maxV).coerceIn(0.01f, 1f))
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(colorB)
                    )
                }
                Text(label, fontSize = 10.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun Legend(items: List<Pair<String, Color>>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEach { (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(5.dp))
                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Horizontal percentage bars (subject-wise average, per-subject marks). */
@Composable
fun HBarChart(
    items: List<Pair<String, Int>>,
    color: Color,
    modifier: Modifier = Modifier,
    max: Int = 100,
    suffix: String = "%"
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items.forEach { (label, v) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    Modifier.width(118.dp),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    Modifier.weight(1f).height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        Modifier.fillMaxHeight()
                            .fillMaxWidth((v.toFloat() / max).coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(color)
                    )
                }
                Text("$v$suffix", Modifier.width(46.dp), fontSize = 12.sp, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun ProgressRing(
    fraction: Float,
    diameter: Dp,
    stroke: Dp,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val topLeft = Offset(s / 2, s / 2)
            val arcSize = Size(this.size.width - s, this.size.height - s)
            drawArc(track, 0f, 360f, false, topLeft = topLeft, size = arcSize, style = Stroke(s, cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, topLeft = topLeft, size = arcSize, style = Stroke(s, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Simple 0–100% trend line with value labels (exam progress across terms). */
@Composable
fun TrendLine(values: List<Int>, labels: List<String>, color: Color, modifier: Modifier = Modifier, chartHeight: Dp = 110.dp) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(chartHeight)) {
            val w = this.size.width
            val h = this.size.height
            val pad = 14.dp.toPx()
            for (g in 0..4) {
                val yy = pad + (h - 2 * pad) * g / 4f
                drawLine(grid, Offset(pad, yy), Offset(w - pad, yy), strokeWidth = 1.dp.toPx())
            }
            if (values.size >= 2) {
                fun px(i: Int) = pad + (w - 2 * pad) * i / (values.size - 1).toFloat()
                fun py(v: Int) = h - pad - (h - 2 * pad) * v.coerceIn(0, 100) / 100f
                val path = Path()
                values.forEachIndexed { i, v -> if (i == 0) path.moveTo(px(i), py(v)) else path.lineTo(px(i), py(v)) }
                drawPath(path, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                values.forEachIndexed { i, v -> drawCircle(color, 5.dp.toPx(), Offset(px(i), py(v))) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { i, l ->
                Text(
                    "$l\n${values.getOrElse(i) { 0 }}%",
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Renders generated certificate / document HTML inside the app (same HTML is used for Print / PDF). */
@Composable
fun HtmlPaper(html: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                setBackgroundColor(AColor.WHITE)
            }
        },
        update = { wv ->
            if (wv.tag != html) {
                wv.tag = html
                wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        }
    )
}
