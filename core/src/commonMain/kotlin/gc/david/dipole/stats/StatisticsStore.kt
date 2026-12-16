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

import com.russhwolf.settings.Settings
import gc.david.dipole.game.Difficulty

/** Keeps the player's statistics between launches. */
interface StatisticsStore {

    var statistics: GameStatistics
}

/** Stores them in [settings] under keys starting with `stats_`, so it can share the app's store. */
class SettingsStatisticsStore(
    private val settings: Settings,
) : StatisticsStore {

    override var statistics: GameStatistics
        get() = GameStatistics(
            levels = Difficulty.entries.associateWith { level ->
                LevelStatistics(
                    played = settings.getInt(key(level, PLAYED), 0),
                    won = settings.getInt(key(level, WON), 0),
                    fewestMoves = settings.getIntOrNull(key(level, FEWEST_MOVES)),
                )
            }.filterValues { it.played > 0 },
            twoPlayerGames = settings.getInt(TWO_PLAYER_GAMES_KEY, 0),
            currentStreak = settings.getInt(CURRENT_STREAK_KEY, 0),
            bestStreak = settings.getInt(BEST_STREAK_KEY, 0),
            checkersCaptured = settings.getInt(CHECKERS_CAPTURED_KEY, 0),
        )
        set(value) {
            value.levels.forEach { (level, statistics) ->
                settings.putInt(key(level, PLAYED), statistics.played)
                settings.putInt(key(level, WON), statistics.won)
                statistics.fewestMoves?.let { settings.putInt(key(level, FEWEST_MOVES), it) }
            }
            settings.putInt(TWO_PLAYER_GAMES_KEY, value.twoPlayerGames)
            settings.putInt(CURRENT_STREAK_KEY, value.currentStreak)
            settings.putInt(BEST_STREAK_KEY, value.bestStreak)
            settings.putInt(CHECKERS_CAPTURED_KEY, value.checkersCaptured)
        }

    private companion object {

        const val TWO_PLAYER_GAMES_KEY = "stats_two_player_games"
        const val CURRENT_STREAK_KEY = "stats_current_streak"
        const val BEST_STREAK_KEY = "stats_best_streak"
        const val CHECKERS_CAPTURED_KEY = "stats_checkers_captured"
        const val PLAYED = "played"
        const val WON = "won"
        const val FEWEST_MOVES = "fewest_moves"

        fun key(level: Difficulty, value: String) = "stats_${level.name.lowercase()}_$value"
    }
}
