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

package gc.david.dipole.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gc.david.dipole.appearance.CheckerStyle
import gc.david.dipole.game.BOARD_SIZE
import gc.david.dipole.game.Direction
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Move
import gc.david.dipole.game.Player
import gc.david.dipole.game.Square
import gc.david.dipole.game.Stack
import gc.david.dipole.ui.theme.BoardColors
import gc.david.dipole.ui.theme.LocalBoardColors
import gc.david.dipole.ui.theme.LocalCheckerStyle
import gc.david.dipole.ui.theme.checkerFace

private val boardColors: BoardColors @Composable get() = LocalBoardColors.current
private val checkerStyle: CheckerStyle @Composable get() = LocalCheckerStyle.current

/** The board; with no [onSquareClick] it is a still diagram, as in the tutorial. */
@Composable
internal fun Board(
    state: GameState,
    flipped: Boolean,
    flight: Flight?,
    selected: Square?,
    movable: Set<Square>,
    targets: Map<Square, Move>,
    captureTargets: Set<Square>,
    lastMove: Move?,
    onSquareClick: ((Square) -> Unit)?,
    hintedSquare: Square? = null,
    hintAlpha: () -> Float = { 0f },
    modifier: Modifier = Modifier,
) {
    val colors = boardColors
    BoxWithConstraints(modifier.aspectRatio(1f).border(3.dp, colors.border)) {
        val cell = maxWidth / BOARD_SIZE
        Column {
            for (screenRow in 0 until BOARD_SIZE) {
                Row {
                    for (screenCol in 0 until BOARD_SIZE) {
                        val square = squareAt(screenRow, screenCol, flipped)
                        val target = targets[square]
                        val highlighted = square == lastMove?.from || square == lastMove?.to
                        Box(
                            modifier = Modifier
                                .size(cell)
                                .background(if (square.isDark) colors.darkSquare else colors.lightSquare)
                                .then(if (highlighted) lastMoveMark(colors) else Modifier)
                                .then(
                                    if (square.isDark && onSquareClick != null) {
                                        Modifier.clickable { onSquareClick(square) }
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            // While checkers are flying in, their landing square still shows what was there.
                            val landing = flight?.takeIf { square == it.animation.move.to }
                            val shown =
                                if (landing != null) landing.animation.before.board[square] else state.board[square]
                            shown?.let { stack ->
                                // A captured stack fades out as the capturing checkers arrive.
                                val fade =
                                    if (landing?.animation?.isCapture == true) 1f - landing.progress else 1f
                                Checker(
                                    stack = stack,
                                    isSelected = square == selected,
                                    isMovable = square in movable,
                                    modifier = Modifier.fillMaxSize(0.8f).alpha(fade),
                                )
                            }

                            if (target != null) {
                                val capture = square in captureTargets
                                val color = if (capture) colors.capture else colors.target
                                Box(
                                    Modifier
                                        .fillMaxSize(if (state.board[square] == null) 0.45f else 0.9f)
                                        .then(
                                            targetRing(
                                                color,
                                                dashed = capture && colors.strongMarks
                                            )
                                        )
                                        .background(color.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${target.count}",
                                        color = colors.targetText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (square == hintedSquare) {
                                Box(Modifier.fillMaxSize().hintHighlight(colors.hint, hintAlpha))
                            }
                        }
                    }
                }
            }
        }
        flight?.let { FlyingChecker(it, flipped, cell) }
    }
}

/**
 * The hint's tint and outline on a square. [alpha] is read while drawing, so as the hint blinks only
 * this square is redrawn, and the board isn't composed again for every frame.
 */
private fun Modifier.hintHighlight(color: Color, alpha: () -> Float): Modifier = drawBehind {
    val strength = alpha()
    val width = 4.dp.toPx()
    drawRect(color.copy(alpha = 0.45f * strength))
    drawRect(
        color.copy(alpha = strength),
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        style = Stroke(width),
    )
}

/** The last move's squares: tinted, or outlined on boards that don't rely on colour alone. */
private fun lastMoveMark(colors: BoardColors): Modifier =
    if (colors.strongMarks) {
        Modifier.border(3.dp, colors.lastMove)
    } else {
        Modifier.background(colors.lastMove)
    }

/** The ring around a target square; captures get a thick dashed ring on high-contrast boards. */
private fun targetRing(color: Color, dashed: Boolean): Modifier =
    if (!dashed) {
        Modifier.border(3.dp, color, CircleShape)
    } else {
        Modifier.drawBehind {
            val width = 5.dp.toPx()
            drawCircle(
                color = color,
                radius = size.minDimension / 2 - width / 2,
                style = Stroke(
                    width = width,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                ),
            )
        }
    }

/** The moving checkers, part way between their start and landing squares. */
@Composable
private fun FlyingChecker(flight: Flight, flipped: Boolean, cell: Dp) {
    val move = flight.animation.move
    val p = flight.progress
    val (fromRow, fromCol) = screenPosition(move.from, flipped)
    val (toRow, toCol) = screenPosition(move.to, flipped)
    val x = cell * (fromCol + (toCol - fromCol) * p)
    val y = cell * (fromRow + (toRow - fromRow) * p)
    // Checkers leaving the board fade out on their way off it.
    val fade = if (move.to.isOnBoard) 1f else 1f - p
    Box(Modifier.offset(x, y).size(cell).alpha(fade), contentAlignment = Alignment.Center) {
        Checker(
            flight.animation.mover,
            isSelected = false,
            isMovable = false,
            modifier = Modifier.fillMaxSize(0.8f)
        )
    }
}

/** Where [square] is drawn, as (row, column) counted from the top left; works off the board too. */
private fun screenPosition(square: Square, flipped: Boolean): Pair<Int, Int> =
    if (flipped) {
        square.row to BOARD_SIZE - 1 - square.col
    } else {
        BOARD_SIZE - 1 - square.row to square.col
    }

@Composable
private fun Checker(
    stack: Stack,
    isSelected: Boolean,
    isMovable: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = boardColors
    val ring = when {
        isSelected -> colors.selectedRing
        isMovable -> colors.movableRing
        else -> colors.checkerOutline
    }

    Box(
        modifier
            .checkerFace(checkerStyle, stack.owner)
            .border(
                if (isSelected) colors.checkerOutlineWidth + 2.dp else colors.checkerOutlineWidth,
                ring,
                CircleShape
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${stack.size}",
            color = if (stack.owner == Player.White) Color.Black else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
    }
}

/**
 * The square drawn at [screenRow], [screenCol] (counted from the top left). Normally row 8 (Black's
 * home row) is at the top, like a printed diagram; [flipped] turns the board round for Black.
 */
private fun squareAt(screenRow: Int, screenCol: Int, flipped: Boolean): Square =
    if (flipped) {
        Square(screenRow, BOARD_SIZE - 1 - screenCol)
    } else {
        Square(BOARD_SIZE - 1 - screenRow, screenCol)
    }

/** Arrow for a direction as seen on screen, which is turned round when the board is [flipped]. */
internal fun arrow(direction: Direction, flipped: Boolean): String {
    if (!flipped) return arrow(direction)
    return arrow(Direction.entries.first { it.dRow == -direction.dRow && it.dCol == -direction.dCol })
}

/** Arrow for a direction as seen on screen, with White at the bottom. */
private fun arrow(direction: Direction): String = when (direction) {
    Direction.North -> "↑"
    Direction.NorthEast -> "↗"
    Direction.NorthWest -> "↖"
    Direction.South -> "↓"
    Direction.SouthEast -> "↘"
    Direction.SouthWest -> "↙"
    Direction.East -> "→"
    Direction.West -> "←"
}
