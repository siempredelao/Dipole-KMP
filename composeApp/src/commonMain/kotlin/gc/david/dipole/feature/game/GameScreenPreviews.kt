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

package gc.david.dipole.feature.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import gc.david.dipole.appearance.AppearanceMode
import gc.david.dipole.appearance.BoardTheme
import gc.david.dipole.appearance.CheckerStyle
import gc.david.dipole.feature.settings.SettingsUiState
import gc.david.dipole.game.ComputerPlayer
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.Direction
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Move
import gc.david.dipole.game.Player
import gc.david.dipole.game.Square
import gc.david.dipole.game.Stack
import gc.david.dipole.ui.theme.DipoleTheme

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenPreview() {
    DipoleTheme(mode = AppearanceMode.Dark) {
        PreviewScreen(GameUiState(GameSessions.new(GameMode.VsComputer)))
    }
}

/** A position part way through a game, so the off-board stacks have checkers in them. */
private val midGame = GameState(
    board = mapOf(
        Square(0, 4) to Stack(Player.White, 5), // e1
        Square(3, 5) to Stack(Player.White, 3), // f4
        Square(7, 3) to Stack(Player.Black, 4), // d8
        Square(4, 4) to Stack(Player.Black, 2), // e5
        Square(5, 1) to Stack(Player.Black, 1), // b6
    ),
    toMove = Player.White,
)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenMidGamePreview() {
    DipoleTheme(mode = AppearanceMode.Dark) {
        PreviewScreen(
            GameUiState(GameSessions.new(GameMode.TwoPlayers, initial = midGame), selected = Square(3, 5))
        )
    }
}

/** Hints switched on with the f4 stack selected, showing its recommended move. */
@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenHintPreview() {
    val selected = Square(3, 5)
    DipoleTheme(mode = AppearanceMode.Dark) {
        PreviewScreen(
            GameUiState(
                session = GameSessions.new(GameMode.VsComputer, initial = midGame),
                selected = selected,
                hintsOn = true,
                hint = ComputerPlayer(depth = 2).hint(midGame, selected),
            )
        )
    }
}

/** Playing Black against the computer: the board is turned round so Black sits at the bottom. */
@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenAsBlackPreview() {
    val session = GameSessions.play(
        GameSessions.new(GameMode.VsComputer, humanSide = Player.Black),
        Move(DipoleRules.WHITE_START, Direction.NorthEast, 3),
    )
    DipoleTheme(mode = AppearanceMode.Dark) {
        PreviewScreen(GameUiState(session, selected = DipoleRules.BLACK_START))
    }
}

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenLightPreview() = MidGameWith(AppearanceMode.Light, BoardTheme.Wood)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenTournamentPreview() = MidGameWith(AppearanceMode.Dark, BoardTheme.Tournament)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenSlatePreview() = MidGameWith(AppearanceMode.Dark, BoardTheme.Slate)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenMarblePreview() = MidGameWith(AppearanceMode.Light, BoardTheme.Marble)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenHighContrastPreview() = MidGameWith(AppearanceMode.Dark, BoardTheme.HighContrast)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenMidnightPreview() = MidGameWith(AppearanceMode.Dark, BoardTheme.Midnight, CheckerStyle.Ringed)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenForestPreview() = MidGameWith(AppearanceMode.Light, BoardTheme.Forest, CheckerStyle.Wooden)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun GameScreenGoldPreview() = MidGameWith(AppearanceMode.Dark, BoardTheme.Gold, CheckerStyle.Magnet)

/**
 * The mid-game position plus a White stack on c3 that is selected, so plain targets and a capture
 * (of e5) show in [board]'s colours.
 */
@Composable
private fun MidGameWith(mode: AppearanceMode, board: BoardTheme, checkers: CheckerStyle = CheckerStyle.Classic) {
    val position = midGame.copy(board = midGame.board + (Square(2, 2) to Stack(Player.White, 4)))
    DipoleTheme(mode, board, checkers) {
        PreviewScreen(
            GameUiState(
                session = GameSessions.new(GameMode.TwoPlayers, initial = position),
                selected = Square(2, 2),
            )
        )
    }
}

/** The game screen with default settings and no actions, for previews. */
@Composable
internal fun PreviewScreen(uiState: GameUiState) {
    GameScreen(
        GameUiStateMapper.map(uiState),
        SettingsUiState(),
        onAction = {},
        onSettingsAction = {},
        onRulesClick = {},
        onAboutClick = {},
        onStatisticsClick = {},
        onReviewClick = {},
    )
}
