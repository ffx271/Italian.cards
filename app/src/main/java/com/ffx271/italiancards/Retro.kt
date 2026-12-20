package com.ffx271.italiancards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * Building blocks for the Retro color scheme: 1980s desktop graphics in pure black and white.
 * Everything is drawn on a grid of chunky "pixels", and grays are fine dot patterns.
 */

/** True while the Retro scheme is on. Screens use it to swap their layout. */
val LocalRetro = staticCompositionLocalOf { false }

/** One retro pixel: 2 dp, rounded so edges land exactly on the phone's own pixels. */
private val Density.pixel: Float get() = 2.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()

/** One stipple dot: about half a retro pixel, rounded down to keep the pattern fine. */
private val Density.dot: Int get() = 1.dp.toPx().toInt().coerceAtLeast(1)

private val ink: Color @Composable get() = MaterialTheme.colorScheme.onSurface
private val paper: Color @Composable get() = MaterialTheme.colorScheme.surface

/** A rectangle whose round corners are cut in visible steps. [corner] is a radius in retro pixels. */
private fun steppedPath(size: Size, corner: Int, pixel: Float): Path {
    val n = corner.coerceAtMost((minOf(size.width, size.height) / 2 / pixel).toInt()).coerceAtLeast(0)
    // How far each row of pixels is cut back from the edge, from the top down.
    val cuts = List(n) { row ->
        val dy = n - row - 0.5f
        ceil(n - sqrt(n * n - dy * dy) - 0.3f).coerceAtLeast(0f) * pixel
    }
    val w = size.width
    val h = size.height
    return Path().apply {
        moveTo(cuts.firstOrNull() ?: 0f, 0f)
        cuts.forEachIndexed { i, x -> lineTo(x, i * pixel); lineTo(x, (i + 1) * pixel) }
        cuts.indices.reversed().forEach { i -> lineTo(cuts[i], h - (i + 1) * pixel); lineTo(cuts[i], h - i * pixel) }
        if (n == 0) lineTo(0f, h)
        if (n == 0) lineTo(w, h)
        cuts.forEachIndexed { i, x -> lineTo(w - x, h - i * pixel); lineTo(w - x, h - (i + 1) * pixel) }
        cuts.indices.reversed().forEach { i -> lineTo(w - cuts[i], (i + 1) * pixel); lineTo(w - cuts[i], i * pixel) }
        if (n == 0) lineTo(w, 0f)
        close()
    }
}

/** Clips to the same stepped corners that [retroBox] draws. */
private class SteppedShape(private val corner: Int) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(steppedPath(size, corner, density.pixel))
}

/** An outlined box with stepped corners and a hard shadow. Sizes are in retro pixels. */
@Composable
fun Modifier.retroBox(corner: Int, border: Int = 1, shadow: Int = 0): Modifier {
    val ink = ink
    val paper = paper
    return drawWithCache {
        val outer = steppedPath(size, corner, pixel)
        val inset = border * pixel
        val inner = steppedPath(
            Size((size.width - 2 * inset).coerceAtLeast(0f), (size.height - 2 * inset).coerceAtLeast(0f)),
            (corner - border).coerceAtLeast(0),
            pixel,
        )
        val drop = shadow * pixel
        onDrawBehind {
            if (shadow > 0) translate(drop, drop) { drawPath(outer, ink) }
            drawPath(outer, ink)
            translate(inset, inset) { drawPath(inner, paper) }
        }
    }.clip(SteppedShape(corner))
}

/** A box filled with ink. Put paper-colored text on it. */
@Composable
fun Modifier.retroSolid(corner: Int): Modifier = clip(SteppedShape(corner)).background(ink)

/** A gray made of dots: an even checkerboard when [dark], otherwise one dot in four. */
@Composable
fun Modifier.stipple(dark: Boolean): Modifier {
    val ink = ink
    val paper = paper
    return drawWithCache {
        val d = dot
        val tile = ImageBitmap(2 * d, 2 * d)
        val paint = Paint().apply { isAntiAlias = false }
        Canvas(tile).apply {
            drawRect(Rect(0f, 0f, 2f * d, 2f * d), paint.apply { color = paper })
            drawRect(Rect(0f, 0f, 1f * d, 1f * d), paint.apply { color = ink })
            if (dark) drawRect(Rect(1f * d, 1f * d, 2f * d, 2f * d), paint)
        }
        val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
        onDrawBehind { drawRect(brush) }
    }
}

/** A one-pixel line along the bottom edge. */
@Composable
fun Modifier.lineBelow(dotted: Boolean = false): Modifier {
    val ink = ink
    return drawBehind {
        val p = pixel
        val y = size.height - p
        if (y < 0) return@drawBehind
        if (dotted) {
            var x = 0f
            while (x < size.width) {
                drawRect(ink, Offset(x, y), Size(p, p))
                x += 2 * p
            }
        } else {
            drawRect(ink, Offset(0f, y), Size(size.width, p))
        }
    }
}

/** A window with a striped title bar. Put the window's buttons in [left] and [right]. */
@Composable
fun RetroWindow(
    title: String,
    modifier: Modifier = Modifier,
    left: (@Composable () -> Unit)? = null,
    right: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ink = ink
    val paper = paper
    Column(modifier.retroBox(corner = 2, shadow = 2).padding(2.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .lineBelow()
                .drawBehind {
                    val p = pixel
                    val top = ((size.height - 13 * p) / 2).roundToInt()
                    repeat(5) { drawRect(ink, Offset(0f, top + it * 3 * p), Size(size.width, p)) }
                },
            contentAlignment = Alignment.Center,
        ) {
            val plain = Modifier.drawBehind { drawRect(paper, size = Size(size.width, size.height - pixel)) }
            if (left != null) Box(plain.align(Alignment.CenterStart)) { left() }
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontSize = 24.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 50.dp)
                    .then(plain)
                    .padding(horizontal = 8.dp)
                    .semantics { heading() },
            )
            if (right != null) Box(plain.align(Alignment.CenterEnd)) { right() }
        }
        content()
    }
}

/** A plain button. */
@Composable
fun RetroButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier
            .retroBox(corner = 7, shadow = 2)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The main button on a screen, with the thick outline that marked the default choice. */
@Composable
fun RetroDefaultButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .retroBox(corner = 9, border = 3)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(10.dp),
        propagateMinConstraints = true,
    ) {
        Row(
            modifier = Modifier.retroBox(corner = 5).heightIn(min = 44.dp).padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** A dialog with the double frame of an old alert box. */
@Composable
fun RetroDialog(
    title: String,
    onDismiss: () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val ink = ink
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides MaterialTheme.typography.bodyLarge,
        ) {
            Column(
                modifier = Modifier
                    // Room for the shadow, which the dialog's own window would cut off.
                    .padding(end = 4.dp, bottom = 4.dp)
                    .fillMaxWidth()
                    .retroBox(corner = 2, shadow = 2)
                    .padding(6.dp)
                    .drawBehind {
                        val p = 2 * pixel
                        drawRect(ink, size = Size(size.width, p))
                        drawRect(ink, Offset(0f, size.height - p), Size(size.width, p))
                        drawRect(ink, size = Size(p, size.height))
                        drawRect(ink, Offset(size.width - p, 0f), Size(p, size.height))
                    }
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                Box(Modifier.weight(1f, fill = false), content = content)
                Row(
                    Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = buttons,
                )
            }
        }
    }
}

/** Icons as rows of pixels, where # is ink. */
enum class RetroIcon(val rows: List<String>) {
    Speaker(
        "....##......", "...#.#..#...", "####.#...#..", "#....#.#..#.", "#....#..#.#.",
        "#....#..#.#.", "#....#.#..#.", "####.#...#..", "...#.#..#...", "....##......",
    ),
    Die(
        ".##########.", "#..........#", "#.##....##.#", "#.##....##.#", "#..........#", "#....##....#",
        "#....##....#", "#..........#", "#.##....##.#", "#.##....##.#", "#..........#", ".##########.",
    ),
    Menu("###########", "...........", "...........", "###########", "...........", "...........", "###########"),
    CloseBox("#######", "#.....#", "#.....#", "#.....#", "#.....#", "#.....#", "#######"),
    RadioOn("..####..", ".#....#.", "#..##..#", "#.####.#", "#.####.#", "#..##..#", ".#....#.", "..####.."),
    RadioOff("..####..", ".#....#.", "#......#", "#......#", "#......#", "#......#", ".#....#.", "..####.."),
    ;

    constructor(vararg rows: String) : this(rows.toList())
}

@Composable
fun RetroIcon(icon: RetroIcon, contentDescription: String?, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    val (width, height) = with(LocalDensity.current) {
        (icon.rows.first().length * pixel).toDp() to (icon.rows.size * pixel).toDp()
    }
    val label = if (contentDescription == null) Modifier else {
        Modifier.semantics { this.contentDescription = contentDescription }
    }
    Box(
        modifier.then(label).size(width, height).drawBehind {
            val p = pixel
            icon.rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, c -> if (c == '#') drawRect(color, Offset(x * p, y * p), Size(p, p)) }
            }
        },
    )
}

/** A small box showing which card this is, as in the other schemes' top bar. */
@Composable
fun RetroDots(page: Int, count: Int) {
    val ink = ink
    val paper = paper
    Box(
        Modifier
            .semantics { contentDescription = "Card ${page + 1} of $count" }
            .size(width = dotsWidth(count), height = 10.dp)
            .drawBehind {
                val p = pixel
                var x = 0f
                repeat(count) { i ->
                    val w = if (i == page) 12 * p else 5 * p
                    drawRect(ink, Offset(x, 0f), Size(w, 5 * p))
                    if (i != page) drawRect(paper, Offset(x + p, p), Size(3 * p, 3 * p))
                    x += w + 3 * p
                }
            },
    )
}

private fun dotsWidth(count: Int): Dp = (2 * (12 + (count - 1) * 8)).dp

/** Material's text sizes in a pixel font. It is small for its size and has one weight, so scale it up. */
val RetroTypography: Typography = Typography().run {
    val font = FontFamily(Font(R.font.jersey_15))
    fun TextStyle.retro() = copy(
        fontFamily = font,
        fontWeight = FontWeight.Normal,
        fontSize = fontSize * 1.22f,
        lineHeight = lineHeight * 1.08f,
        letterSpacing = 0.sp,
    )
    Typography(
        displayLarge.retro(), displayMedium.retro(), displaySmall.retro(),
        headlineLarge.retro(), headlineMedium.retro(), headlineSmall.retro(),
        titleLarge.retro(), titleMedium.retro(), titleSmall.retro(),
        bodyLarge.retro(), bodyMedium.retro(), bodySmall.retro(),
        labelLarge.retro(), labelMedium.retro(), labelSmall.retro(),
    )
}
