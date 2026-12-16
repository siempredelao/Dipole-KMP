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

package gc.david.dipole.achievements

import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.Direction
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Move
import gc.david.dipole.game.Player
import gc.david.dipole.game.Square
import gc.david.dipole.game.Stack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LeaderboardRulesTest {

    /** White, one checker each side: White's capture wins at once. */
    private val oneMoveWin = Move(Square(2, 2), Direction.NorthEast, 1)

    private fun game(
        mode: GameMode = GameMode.VsComputer,
        difficulty: Difficulty = Difficulty.Hard,
        humanSide: Player = Player.White,
        moves: List<Move> = listOf(oneMoveWin),
    ): GameSession {
        val board = mapOf(Square(2, 2) to Stack(Player.White, 1), Square(3, 3) to Stack(Player.Black, 1))
        return moves.fold(GameSessions.new(mode, difficulty, GameState(board, Player.White), humanSide), GameSessions::play)
    }

    private fun score(
        session: GameSession,
        leaderboard: Leaderboard = Leaderboard.FastestHardWin,
        usedHint: Boolean = false,
        usedUndo: Boolean = false,
    ) = LeaderboardRules.score(
        leaderboard.difficulty,
        FinishedGame(session, usedHint, usedUndo, hintedMoves = emptySet())
    )

    @Test
    fun aWinScoresTheHumansMoves() {
        assertEquals(1, score(game()))
    }

    @Test
    fun aWinCountsOnlyInTheLeaderboardOfItsDifficulty() {
        val leaderboardsOf = { difficulty: Difficulty ->
            Leaderboard.entries.filter { score(game(difficulty = difficulty), it) != null }
        }

        assertEquals(emptyList(), leaderboardsOf(Difficulty.Easy))
        assertEquals(listOf(Leaderboard.FastestMediumWin), leaderboardsOf(Difficulty.Medium))
        assertEquals(listOf(Leaderboard.FastestHardWin), leaderboardsOf(Difficulty.Hard))
    }

    @Test
    fun aLossATwoPlayerGameAndAnUnfinishedGameDontScore() {
        assertNull(score(game(humanSide = Player.Black)))
        assertNull(score(game(mode = GameMode.TwoPlayers)))
        assertNull(score(game(moves = emptyList())))
    }

    @Test
    fun hintsAndUndoKeepAGameOffTheBoard() {
        assertNull(score(game(), usedHint = true))
        assertNull(score(game(), usedUndo = true))
    }
}
