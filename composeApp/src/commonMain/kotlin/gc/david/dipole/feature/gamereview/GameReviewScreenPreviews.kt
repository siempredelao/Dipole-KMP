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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import gc.david.dipole.game.Direction
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Move
import gc.david.dipole.game.MoveQuality
import gc.david.dipole.game.Player
import gc.david.dipole.game.ReviewedMove
import gc.david.dipole.game.Square
import gc.david.dipole.game.Stack
import gc.david.dipole.ui.theme.DipoleTheme

/** White stepped forward with one checker from c3 instead of taking e5. */
internal val SampleReview = GameReviewUiState(
    game = GameSessions.play(
        GameSessions.new(
            GameMode.VsComputer,
            initial = GameState(
                board = mapOf(
                    Square(0, 4) to Stack(Player.White, 6), // e1
                    Square(2, 2) to Stack(Player.White, 4), // c3
                    Square(4, 4) to Stack(Player.Black, 2), // e5
                    Square(7, 3) to Stack(Player.Black, 5), // d8
                ),
                toMove = Player.White,
            ),
        ),
        Move(Square(2, 2), Direction.NorthWest, 1),
    ),
    moveCount = 1,
    toJudge = listOf(0),
    reviews = mapOf(0 to ReviewedMove(0, MoveQuality.Mistake, best = Move(Square(2, 2), Direction.NorthEast, 2))),
)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameReviewScreenPreview() {
    DipoleTheme {
        GameReviewScreen(SampleReview, onAction = {}, onBack = {})
    }
}

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameReviewScreenBestMovePreview() {
    DipoleTheme {
        GameReviewScreen(SampleReview.copy(showingBest = true), onAction = {}, onBack = {})
    }
}
