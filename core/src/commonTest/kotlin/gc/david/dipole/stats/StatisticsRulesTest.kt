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

package gc.david.dipole.stats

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

class StatisticsRulesTest {

    /** White takes Black's only stack, of 2, in one move. */
    private fun finished(
        mode: GameMode = GameMode.VsComputer,
        difficulty: Difficulty = Difficulty.Medium,
        humanSide: Player = Player.White,
    ): GameSession = GameSessions.play(unfinished(mode, difficulty, humanSide), Move(Square(2, 2), Direction.NorthEast, 2))

    private fun unfinished(mode: GameMode, difficulty: Difficulty, humanSide: Player) = GameSessions.new(
        mode,
        difficulty,
        GameState(mapOf(Square(2, 2) to Stack(Player.White, 2), Square(4, 4) to Stack(Player.Black, 2)), Player.White),
        humanSide,
    )

    private val win = finished()
    private val loss = finished(humanSide = Player.Black)

    private fun GameStatistics.add(session: GameSession, helped: Boolean = false, loaded: Boolean = false) =
        StatisticsRules.add(this, session, helped, loaded)

    @Test
    fun aWinCountsOnItsLevel() {
        assertEquals(
            GameStatistics(
                levels = mapOf(Difficulty.Medium to LevelStatistics(played = 1, won = 1, fewestMoves = 1)),
                currentStreak = 1,
                bestStreak = 1,
                checkersCaptured = 2,
            ),
            GameStatistics().add(win),
        )
    }

    @Test
    fun aLossEndsTheStreakButKeepsTheBest() {
        val statistics = GameStatistics().add(win).add(win).add(loss)
        assertEquals(0, statistics.currentStreak)
        assertEquals(2, statistics.bestStreak)
        assertEquals(LevelStatistics(played = 3, won = 2, fewestMoves = 1), statistics.levels[Difficulty.Medium])
        // The computer's captures aren't the player's.
        assertEquals(4, statistics.checkersCaptured)
    }

    @Test
    fun levelsAreCountedApartButShareTheStreak() {
        val statistics = GameStatistics().add(win).add(finished(difficulty = Difficulty.Expert))
        assertEquals(setOf(Difficulty.Medium, Difficulty.Expert), statistics.levels.keys)
        assertEquals(2, statistics.currentStreak)
    }

    @Test
    fun helpedWinsDontCountForTheFewestMoves() {
        val statistics = GameStatistics().add(win, helped = true)
        assertEquals(LevelStatistics(played = 1, won = 1, fewestMoves = null), statistics.levels[Difficulty.Medium])
        assertEquals(1, statistics.currentStreak)
    }

    @Test
    fun fewestMovesKeepsTheLowest() {
        val before = GameStatistics(levels = mapOf(Difficulty.Medium to LevelStatistics(1, 1, fewestMoves = 20)))
        assertEquals(1, before.add(win).levels[Difficulty.Medium]?.fewestMoves)
        assertEquals(20, before.add(win, helped = true).levels[Difficulty.Medium]?.fewestMoves)
        assertEquals(20, before.add(loss).levels[Difficulty.Medium]?.fewestMoves)
    }

    @Test
    fun loadedGamesLeaveTheStreakAlone() {
        val streak = GameStatistics().add(win)
        assertEquals(1, streak.add(win, loaded = true).currentStreak)
        assertEquals(1, streak.add(loss, loaded = true).currentStreak)
        assertEquals(2, streak.add(win, loaded = true).levels[Difficulty.Medium]?.won)
        assertEquals(null, GameStatistics().add(win, loaded = true).levels[Difficulty.Medium]?.fewestMoves)
    }

    @Test
    fun twoPlayerGamesAreOnlyCounted() {
        assertEquals(GameStatistics(twoPlayerGames = 1), GameStatistics().add(finished(GameMode.TwoPlayers)))
    }

    @Test
    fun unfinishedGamesDontCount() {
        val session = unfinished(GameMode.VsComputer, Difficulty.Medium, Player.White)
        assertEquals(GameStatistics(), GameStatistics().add(session))
    }

    @Test
    fun anyFiveFinishedGamesOpenTheStatistics() {
        assertEquals(5, StatisticsRules.gamesLeft(GameStatistics()))
        val four = GameStatistics().add(win).add(loss).add(finished(GameMode.TwoPlayers)).add(win, loaded = true)
        assertEquals(1, StatisticsRules.gamesLeft(four))
        assertEquals(0, StatisticsRules.gamesLeft(four.add(win)))
        assertEquals(0, StatisticsRules.gamesLeft(four.add(win).add(win)))
    }
}
