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

package gc.david.dipole.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import gc.david.dipole.appearance.CheckerStyle
import gc.david.dipole.game.Player

internal val WhiteChecker = Color(0xFFF5F0E6)
internal val BlackChecker = Color(0xFF26211E)

private val Maple = Color(0xFFF0D9AE)
private val MapleGrain = Color(0xFFD2AE76)
private val Walnut = Color(0xFF3A2114)
private val WalnutGrain = Color(0xFF6B4630)

private val NorthPole = Color(0xFFC8453B)
private val SouthPole = Color(0xFF3B74B8)

val LocalCheckerStyle = staticCompositionLocalOf { CheckerStyle.Classic }

/** The main colour of [player]'s checkers: always light for White and dark for Black, as the texts call them. */
internal fun CheckerStyle.color(player: Player): Color = when (this) {
    CheckerStyle.Wooden -> if (player == Player.White) Maple else Walnut
    else -> if (player == Player.White) WhiteChecker else BlackChecker
}

/** Fills the background with [player]'s checker seen from above, leaving the middle clear for its number. */
internal fun Modifier.checkerFace(style: CheckerStyle, player: Player): Modifier = clip(CircleShape).drawBehind {
    drawRect(style.color(player))
    when (style) {
        CheckerStyle.Classic -> Unit
        CheckerStyle.Ringed -> drawGrooves(if (player == Player.White) Color(0xFFA99D8A) else Color(0xFF8A7F76))
        CheckerStyle.Wooden -> drawGrain(if (player == Player.White) MapleGrain else WalnutGrain)
        CheckerStyle.Magnet -> drawPoles()
    }
}

/** Two rings near the edge, like the grooves that let wooden checkers stack. */
private fun DrawScope.drawGrooves(color: Color) {
    val radius = size.minDimension / 2
    drawCircle(color, radius * 0.80f, style = Stroke(radius * 0.06f))
    drawCircle(color, radius * 0.66f, style = Stroke(radius * 0.06f))
}

/** Wavy lines from side to side. */
private fun DrawScope.drawGrain(color: Color) {
    val wave = size.height * 0.07f
    for (line in 1..GRAIN_LINES) {
        val y = size.height * line / (GRAIN_LINES + 1)
        val path = Path().apply {
            moveTo(0f, y)
            cubicTo(size.width * 0.35f, y - wave, size.width * 0.65f, y + wave, size.width, y)
        }
        drawPath(path, color, style = Stroke(size.height * 0.03f))
    }
}

/** A band round the edge, half red and half blue like a magnet's poles. */
private fun DrawScope.drawPoles() {
    val band = size.minDimension * 0.11f
    val inset = size.minDimension * 0.10f
    val topLeft = Offset(inset, inset)
    val arc = Size(size.width - 2 * inset, size.height - 2 * inset)
    drawArc(NorthPole, 180f, 180f, useCenter = false, topLeft, arc, style = Stroke(band))
    drawArc(SouthPole, 0f, 180f, useCenter = false, topLeft, arc, style = Stroke(band))
}

private const val GRAIN_LINES = 6
