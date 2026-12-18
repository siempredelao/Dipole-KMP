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

package gc.david.dipole.feature.gamereview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.MoveKind
import gc.david.dipole.game.MoveQuality
import gc.david.dipole.game.Player
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.back
import gc.david.dipole.resources.bear_off_button
import gc.david.dipole.resources.ic_arrow_back
import gc.david.dipole.resources.review_analysing
import gc.david.dipole.resources.review_best
import gc.david.dipole.resources.review_blunder
import gc.david.dipole.resources.review_blunders
import gc.david.dipole.resources.review_forced
import gc.david.dipole.resources.review_game
import gc.david.dipole.resources.review_good
import gc.david.dipole.resources.review_mistake
import gc.david.dipole.resources.review_mistakes
import gc.david.dipole.resources.review_next
import gc.david.dipole.resources.review_next_mistake
import gc.david.dipole.resources.review_no_mistakes
import gc.david.dipole.resources.review_position
import gc.david.dipole.resources.review_previous
import gc.david.dipole.resources.review_show_best
import gc.david.dipole.resources.review_show_played
import gc.david.dipole.ui.board.Board
import gc.david.dipole.ui.board.arrow
import gc.david.dipole.ui.board.maxBoardWidth
import gc.david.dipole.ui.board.rememberFlight
import gc.david.dipole.ui.common.OnBack
import gc.david.dipole.ui.common.label
import gc.david.dipole.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Steps through a finished game, saying how good each move was and showing the better one. */
@Composable
fun GameReviewScreen(uiState: GameReviewUiState, onAction: (GameReviewAction) -> Unit, onBack: () -> Unit) {
    OnBack(onBack)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        ReviewContent(uiState, onAction, onBack, boardWidth = maxBoardWidth(maxHeight, otherContent = OtherContentHeight))
    }
}

/** What the title, the texts and the buttons around the board take. */
private val OtherContentHeight = 250.dp

@Composable
private fun ReviewContent(
    uiState: GameReviewUiState,
    onAction: (GameReviewAction) -> Unit,
    onBack: () -> Unit,
    boardWidth: Dp,
) {
    val colors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(Res.drawable.ic_arrow_back), stringResource(Res.string.back), tint = colors.text)
            }
            Text(
                stringResource(Res.string.review_game),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        Text(summaryText(uiState), color = colors.secondaryText, textAlign = TextAlign.Center)

        ReviewBoard(uiState, Modifier.widthIn(max = boardWidth).fillMaxWidth())

        Row(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                label = stringResource(Res.string.review_previous),
                enabled = uiState.moveCount > 0,
                onClick = { onAction(GameReviewAction.PreviousClicked) },
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(positionText(uiState), color = colors.secondaryText)
                // Keeps its height without a verdict, so the buttons below don't jump.
                Box(Modifier.heightIn(min = 28.dp), contentAlignment = Alignment.Center) {
                    uiState.current?.let { Verdict(it.quality) }
                }
            }
            StepButton(
                label = stringResource(Res.string.review_next),
                enabled = uiState.moveCount < uiState.game.moves.size,
                onClick = { onAction(GameReviewAction.NextClicked) },
                forward = true,
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            OutlinedButton(
                onClick = { onAction(GameReviewAction.NextMistakeClicked) },
                enabled = uiState.mistakes.isNotEmpty(),
            ) {
                Text(stringResource(Res.string.review_next_mistake))
            }
            OutlinedButton(
                onClick = { onAction(GameReviewAction.BestMoveToggled) },
                enabled = uiState.current?.hasBetterMove == true,
            ) {
                Text(stringResource(if (uiState.showingBest) Res.string.review_show_played else Res.string.review_show_best))
            }
        }
    }
}

/** The position after the move, or, to show a better one, the position before it with that move marked. */
@Composable
private fun ReviewBoard(uiState: GameReviewUiState, modifier: Modifier = Modifier) {
    val game = uiState.game
    val flipped = game.mode == GameMode.VsComputer && game.humanSide == Player.Black
    // The same object for the same step, so a step forward is animated like a move being played.
    val shown = remember(game, uiState.moveCount) { GameSessions.upTo(game, uiState.moveCount) }
    val flight = rememberFlight(shown)
    val best = uiState.current?.takeIf { uiState.showingBest }?.best

    if (best == null) {
        Board(
            state = shown.state,
            flipped = flipped,
            flight = flight,
            selected = null,
            movable = emptySet(),
            targets = emptyMap(),
            captureTargets = emptySet(),
            lastMove = shown.lastMove,
            onSquareClick = null,
            modifier = modifier,
        )
        return
    }

    val before = game.positions[uiState.moveCount - 1]
    val staysOnBoard = best.to.isOnBoard
    Board(
        state = before,
        flipped = flipped,
        flight = null,
        selected = best.from,
        movable = emptySet(),
        targets = if (staysOnBoard) mapOf(best.to to best) else emptyMap(),
        captureTargets = if (DipoleRules.kindOf(before, best) is MoveKind.Capture) setOf(best.to) else emptySet(),
        lastMove = null,
        onSquareClick = null,
        hintedSquare = best.to.takeIf { staysOnBoard },
        hintAlpha = { 1f },
        modifier = modifier,
    )
    if (!staysOnBoard) {
        // Looks like the off-board buttons of the game screen, without being tappable.
        Text(
            stringResource(Res.string.bear_off_button, best.count, arrow(best.direction, flipped)),
            color = LocalAppColors.current.text,
            modifier = Modifier
                .border(1.dp, LocalAppColors.current.outline, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** An arrow to the previous or, with [forward], the next move. */
@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit, forward: Boolean = false) {
    IconButton(onClick = onClick, enabled = enabled) {
        // No tint of its own: it fades with the button when there is nowhere to go.
        Icon(painterResource(Res.drawable.ic_arrow_back), label, Modifier.rotate(if (forward) 180f else 0f))
    }
}

/** The verdict in words, with a coloured dot that repeats it. */
@Composable
private fun Verdict(quality: MoveQuality) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(12.dp).background(quality.color, CircleShape))
        Text(
            stringResource(quality.label),
            color = LocalAppColors.current.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** "Move 5 of 32 · White". */
@Composable
private fun positionText(uiState: GameReviewUiState): String {
    val position = stringResource(Res.string.review_position, uiState.moveCount, uiState.game.moves.size)
    if (uiState.moveCount == 0) return position

    val mover = uiState.game.positions[uiState.moveCount - 1].toMove
    return "$position · ${stringResource(mover.label)}"
}

/** How far the analysis is and, once it is done, what it found. */
@Composable
private fun summaryText(uiState: GameReviewUiState): String {
    if (uiState.reviews.size < uiState.toJudge.size) {
        return stringResource(Res.string.review_analysing, uiState.reviews.size, uiState.toJudge.size)
    }

    val blunders = uiState.mistakes.count { it.quality == MoveQuality.Blunder }
    val mistakes = uiState.mistakes.size - blunders
    return listOfNotNull(
        if (mistakes > 0) pluralStringResource(Res.plurals.review_mistakes, mistakes, mistakes) else null,
        if (blunders > 0) pluralStringResource(Res.plurals.review_blunders, blunders, blunders) else null,
    ).joinToString(" · ").ifEmpty { stringResource(Res.string.review_no_mistakes) }
}

private val MoveQuality.label: StringResource
    get() = when (this) {
        MoveQuality.Forced -> Res.string.review_forced
        MoveQuality.Best -> Res.string.review_best
        MoveQuality.Good -> Res.string.review_good
        MoveQuality.Mistake -> Res.string.review_mistake
        MoveQuality.Blunder -> Res.string.review_blunder
    }

private val MoveQuality.color: Color
    get() = when (this) {
        MoveQuality.Forced -> Color(0xFF8A8078)
        MoveQuality.Best -> Color(0xFF2E9E5B)
        MoveQuality.Good -> Color(0xFF3F8FCB)
        MoveQuality.Mistake -> Color(0xFFE08A00)
        MoveQuality.Blunder -> Color(0xFFD64545)
    }
