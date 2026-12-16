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

import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions

/** How a finished game changes the statistics, and when the player gets to see them. */
object StatisticsRules {

    /** Finished games, of any kind, that open the statistics screen. */
    const val GAMES_TO_UNLOCK = 5

    /** How many more games the player has to finish to see the statistics; 0 once they are open. */
    fun gamesLeft(statistics: GameStatistics): Int = maxOf(0, GAMES_TO_UNLOCK - statistics.gamesFinished)

    /**
     * [statistics] with the game in [session] added, or unchanged if it isn't finished.
     *
     * A win counts for the fewest moves under the leaderboards' rule: not [helped] by Hint or Undo, and
     * not [loaded] from a save. Loaded games leave the streak alone too, since loading again after a loss
     * would keep it going for ever.
     */
    fun add(statistics: GameStatistics, session: GameSession, helped: Boolean, loaded: Boolean): GameStatistics {
        val winner = DipoleRules.winner(session.state) ?: return statistics
        if (session.mode == GameMode.TwoPlayers) return statistics.copy(twoPlayerGames = statistics.twoPlayerGames + 1)

        val human = session.humanSide
        val won = winner == human
        val level = statistics.levels[session.difficulty] ?: LevelStatistics()
        val moves = if (won && !helped && !loaded) GameSessions.moveIndexes(session, human).size else null
        val streak = when {
            loaded -> statistics.currentStreak
            won -> statistics.currentStreak + 1
            else -> 0
        }
        val captured = GameSessions.captures(session).filter { (mover, _) -> mover == human }.sumOf { it.second }

        return statistics.copy(
            levels = statistics.levels + (
                session.difficulty to LevelStatistics(
                    played = level.played + 1,
                    won = level.won + if (won) 1 else 0,
                    fewestMoves = listOfNotNull(level.fewestMoves, moves).minOrNull(),
                )
            ),
            currentStreak = streak,
            bestStreak = maxOf(statistics.bestStreak, streak),
            checkersCaptured = statistics.checkersCaptured + captured,
        )
    }
}
