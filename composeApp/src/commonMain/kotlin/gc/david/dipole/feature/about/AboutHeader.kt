/*
 * Copyright (c) 2026 David Aguiar Gonzalez
 *
 * Dipole, the game and its rules, was designed by Mark Steere
 * (Copyright (c) May 2007 by Mark Steere, https://www.marksteeregames.com).
 * This code, an implementation of the game, was developed by David Aguiar Gonzalez.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package gc.david.dipole.feature.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.about_version
import gc.david.dipole.resources.back
import gc.david.dipole.resources.ic_arrow_back
import gc.david.dipole.ui.board.arrow
import gc.david.dipole.ui.theme.BlackChecker
import gc.david.dipole.ui.theme.LocalAppColors
import gc.david.dipole.ui.theme.LocalBoardColors
import gc.david.dipole.ui.theme.WhiteChecker
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The top of the About screen: the app icon's checker standing on the player's own board, which fades
 * into the screen. Its arrows grow out of it as on the Android splash, and again each time [taps]
 * changes.
 */
@Composable
internal fun AboutHeader(
    version: String,
    taps: Int,
    onCheckerClick: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxWidth().height(topInset + HEADER_HEIGHT)) {
        FadingBoard(topInset, Modifier.matchParentSize())
        AppIcon(taps, Modifier.align(Alignment.TopCenter).padding(top = topInset).size(ICON_SIZE))
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = topInset + CELL * CHECKER_ROW)
                .size(CELL)
                .clip(CircleShape)
                .clickable(onClick = onCheckerClick)
                .semantics { contentDescription = APP_NAME },
        )

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .safeDrawingPadding()
                .padding(12.dp)
                .background(colors.background.copy(alpha = 0.85f), CircleShape),
        ) {
            Icon(
                painterResource(Res.drawable.ic_arrow_back),
                stringResource(Res.string.back),
                tint = colors.text
            )
        }

        Column(
            Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                APP_NAME,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(Res.string.about_version, version),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = BlackChecker,
                modifier = Modifier.background(Amber, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}

/** Rows of the board in the player's theme, with a dark square under the checker, fading out downwards. */
@Composable
private fun FadingBoard(topInset: Dp, modifier: Modifier = Modifier) {
    val board = LocalBoardColors.current
    val background = LocalAppColors.current.background

    Canvas(modifier.clipToBounds()) {
        val cell = CELL.toPx()
        val top = topInset.toPx()
        val columns = (size.width / cell / 2).toInt() + 1
        val rows = (size.height / cell).toInt()
        for (row in -1..rows) {
            for (column in -columns..columns) {
                val color =
                    if ((row - CHECKER_ROW + column) % 2 == 0) {
                        board.darkSquare
                    } else {
                        board.lightSquare
                    }

                drawRect(
                    color = color,
                    topLeft = Offset(center.x + (column - 0.5f) * cell, top + row * cell),
                    // A pixel more, so no gap shows between squares.
                    size = Size(cell + 1, cell + 1),
                )
            }
        }
        drawRect(Brush.verticalGradient(0.45f to Color.Transparent, 0.95f to background))
    }
}

/** The app icon without its background, drawn so that each arrow can grow on its own. */
@Composable
private fun AppIcon(taps: Int, modifier: Modifier = Modifier) {
    val inPreview = LocalInspectionMode.current
    val time = remember { Animatable(if (inPreview) GROW_TOTAL_MILLIS else 0f) }
    LaunchedEffect(taps) {
        if (inPreview) return@LaunchedEffect
        time.snapTo(0f)
        if (taps == 0) delay(OPENING_DELAY_MILLIS)
        time.animateTo(GROW_TOTAL_MILLIS, tween(GROW_TOTAL_MILLIS.toInt(), easing = LinearEasing))
    }

    Canvas(modifier) {
        scale(size.width / ICON_UNITS, pivot = Offset.Zero) {
            ARROWS.forEachIndexed { i, arrow ->
                drawArrow(
                    arrow,
                    size = overshoot((time.value - i * ARROW_DELAY_MILLIS) / GROW_MILLIS)
                )
            }
            drawCircle(WhiteChecker, radius = 11f, center = CHECKER)
            drawCircle(BlackChecker, radius = 11f, center = CHECKER, style = Stroke(3.5f))
        }
    }
}

/** One of the icon's arrows, in the units of art/app-icon.svg: a shaft, then a triangle as the head. */
private class Arrow(val start: Offset, val neck: Offset, tip: Offset, left: Offset, right: Offset) {

    val head = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(right.x, right.y)
        close()
    }
}

private fun DrawScope.drawArrow(arrow: Arrow, size: Float) {
    if (size == 0f) return
    withTransform({ scale(size, size, pivot = arrow.start) }) {
        drawLine(ArrowOutline, arrow.start, arrow.neck, strokeWidth = 10f, cap = StrokeCap.Round)
        drawPath(
            arrow.head,
            ArrowOutline,
            style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(Amber, arrow.start, arrow.neck, strokeWidth = 5.5f, cap = StrokeCap.Round)
        drawPath(arrow.head, Amber)
    }
}

/** From 0 to 1 as [fraction] does, going a little past 1 before settling, like Android's overshoot interpolator. */
internal fun overshoot(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f) - 1
    return t * t * ((OVERSHOOT_TENSION + 1) * t + OVERSHOOT_TENSION) + 1
}

private const val APP_NAME = "Dipole"

/** The arrows of the app icon, and the accents on the About screen. */
internal val Amber = Color(0xFFFFB02E)
private val ArrowOutline = Color(0xFF2B1A0E)

private val HEADER_HEIGHT = 300.dp
private val CELL = 56.dp

/** The row of squares the checker stands on, counting from 0. */
private const val CHECKER_ROW = 2

private const val ICON_UNITS = 108f
private val CHECKER = Offset(54f, 72f)

/** Puts the icon's checker, at [CHECKER], in the middle of its square. */
private val ICON_SIZE = CELL * (CHECKER_ROW + 0.5f) * (ICON_UNITS / CHECKER.y)

private val ARROWS = listOf(
    Arrow(
        Offset(45.51f, 63.51f),
        Offset(34.78f, 52.78f),
        Offset(27f, 45f),
        Offset(40.08f, 47.47f),
        Offset(29.47f, 58.08f)
    ),
    Arrow(
        Offset(54f, 60f),
        Offset(54f, 38f),
        Offset(54f, 27f),
        Offset(61.5f, 38f),
        Offset(46.5f, 38f)
    ),
    Arrow(
        Offset(62.49f, 63.51f),
        Offset(73.22f, 52.78f),
        Offset(81f, 45f),
        Offset(78.53f, 58.08f),
        Offset(67.92f, 47.47f)
    ),
)

/** Lets the screen fade in before the arrows start growing. */
private const val OPENING_DELAY_MILLIS = 500L

// The pace of the splash animation.
private const val GROW_MILLIS = 350f
private const val ARROW_DELAY_MILLIS = 250f
private const val GROW_TOTAL_MILLIS = GROW_MILLIS + 2 * ARROW_DELAY_MILLIS
private const val OVERSHOOT_TENSION = 2f
