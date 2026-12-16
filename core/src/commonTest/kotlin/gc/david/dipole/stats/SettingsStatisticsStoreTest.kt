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

import com.russhwolf.settings.MapSettings
import gc.david.dipole.game.Difficulty
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsStatisticsStoreTest {

    private val settings = MapSettings()

    @Test
    fun startsEmpty() {
        assertEquals(GameStatistics(), SettingsStatisticsStore(settings).statistics)
    }

    @Test
    fun remembersEverything() {
        val statistics = GameStatistics(
            levels = mapOf(
                Difficulty.Easy to LevelStatistics(played = 3, won = 2),
                Difficulty.Expert to LevelStatistics(played = 7, won = 1, fewestMoves = 24),
            ),
            twoPlayerGames = 4,
            currentStreak = 1,
            bestStreak = 5,
            checkersCaptured = 61,
        )
        SettingsStatisticsStore(settings).statistics = statistics
        assertEquals(statistics, SettingsStatisticsStore(settings).statistics)
    }
}
