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

package gc.david.dipole.screenshots

import gc.david.dipole.achievements.Achievement
import gc.david.dipole.feature.game.GameDialog
import gc.david.dipole.feature.game.GameUiState
import gc.david.dipole.feature.gamereview.GameReviewUiState
import gc.david.dipole.game.ComputerPlayer
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.Direction
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Move
import gc.david.dipole.game.MoveQuality
import gc.david.dipole.game.Player
import gc.david.dipole.game.ReviewedMove
import gc.david.dipole.game.Square
import gc.david.dipole.game.Stack
import gc.david.dipole.stats.GameStatistics
import gc.david.dipole.stats.LevelStatistics

/** The games shown in the Play Store screenshots, kept apart from the drawing so a test can check them. */
internal object StoreScreenshotStates {

    /**
     * A game against the computer with White to move. White has just played e1 to g3 and the
     * computer answered c7 to b6, so Undo is on and the last move is marked.
     */
    val midGame: GameSession = play(
        GameState(
            board = mapOf(
                Square(0, 4) to Stack(Player.White, 8), // e1
                Square(2, 2) to Stack(Player.White, 4), // c3
                Square(4, 4) to Stack(Player.Black, 2), // e5
                Square(6, 2) to Stack(Player.Black, 1), // c7
                Square(7, 3) to Stack(Player.Black, 4), // d8
            ),
            toMove = Player.White,
        ),
        Move(Square(0, 4), Direction.NorthEast, 2),
        Move(Square(6, 2), Direction.SouthWest, 1),
    )

    /** The c3 stack picked, showing where it can go, including a capture of e5. */
    val game = GameUiState(midGame, selected = Square(2, 2))

    /** Hints on with the c3 stack picked: its best move, taking e5, is highlighted. Searching takes a moment. */
    fun hint(): GameUiState {
        val selected = Square(2, 2)
        return GameUiState(midGame, selected = selected, hintsOn = true, hint = ComputerPlayer().hint(midGame.state, selected))
    }

    /** New game against the computer: picking a colour and a difficulty. */
    val newGame = GameUiState(
        GameSessions.new(GameMode.VsComputer),
        dialog = GameDialog.ChooseDifficulty(suggested = Difficulty.Medium, side = Player.White),
    )

    /** White has just taken Black's last stack, capturing e5 from e3. */
    val won = GameUiState(
        play(
            GameState(
                board = mapOf(
                    Square(1, 1) to Stack(Player.White, 2), // b2
                    Square(2, 4) to Stack(Player.White, 3), // e3
                    Square(5, 3) to Stack(Player.White, 2), // d6
                    Square(4, 4) to Stack(Player.Black, 2), // e5
                ),
                toMove = Player.White,
            ),
            Move(Square(2, 4), Direction.North, 2),
        ),
    )

    /** The review of a game where White passed up e5 twice, the last time by stepping from c3 to b4. */
    val review: GameReviewUiState = GameReviewUiState(
        game = play(midGame, Move(Square(2, 2), Direction.NorthWest, 1)),
        moveCount = 3,
        toJudge = listOf(0, 2),
        reviews = mapOf(
            0 to ReviewedMove(0, MoveQuality.Mistake, best = Move(Square(2, 2), Direction.NorthEast, 2)),
            2 to ReviewedMove(2, MoveQuality.Mistake, best = Move(Square(2, 2), Direction.NorthEast, 2)),
        ),
    )

    /** Someone who has played a while and has just tried Expert. */
    val statistics = GameStatistics(
        levels = mapOf(
            Difficulty.Easy to LevelStatistics(played = 6, won = 5, fewestMoves = 14),
            Difficulty.Medium to LevelStatistics(played = 12, won = 7, fewestMoves = 17),
            Difficulty.Hard to LevelStatistics(played = 8, won = 3, fewestMoves = 21),
            Difficulty.Expert to LevelStatistics(played = 2, won = 0),
        ),
        twoPlayerGames = 3,
        currentStreak = 2,
        bestStreak = 4,
        checkersCaptured = 164,
    )

    /** The appearance dialog over the game. */
    val appearance = GameUiState(midGame, dialog = GameDialog.Appearance(setOf(Achievement.FirstSteps, Achievement.FirstVictory)))

    /** A game against the computer from [start], with [moves] played and each one checked. */
    private fun play(start: GameState, vararg moves: Move): GameSession =
        play(GameSessions.new(GameMode.VsComputer, initial = start), *moves)

    private fun play(game: GameSession, vararg moves: Move): GameSession =
        moves.fold(game) { session, move ->
            require(DipoleRules.isLegal(session.state, move)) { "$move is not legal in ${session.state}" }
            GameSessions.play(session, move)
        }
}
