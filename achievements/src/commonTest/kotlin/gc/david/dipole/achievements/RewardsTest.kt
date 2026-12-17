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

import gc.david.dipole.appearance.BoardTheme
import gc.david.dipole.appearance.CheckerStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RewardsTest {

    private val allLooks = BoardTheme.entries.map { Look.Board(it) } + CheckerStyle.entries.map { Look.Checkers(it) }

    @Test
    fun theFirstLooksAreFree() {
        val free = allLooks.filter { Rewards.missingFor(it, earned = emptySet()) == null }
        val boards = listOf(
            BoardTheme.Wood,
            BoardTheme.Tournament,
            BoardTheme.Slate,
            BoardTheme.Marble,
            BoardTheme.HighContrast,
        )
        assertEquals(boards.map { Look.Board(it) } + Look.Checkers(CheckerStyle.Classic), free)
    }

    @Test
    fun anAchievementUnlocksItsLook() {
        val midnight = Look.Board(BoardTheme.Midnight)
        assertEquals(Achievement.FirstVictory, Rewards.missingFor(midnight, earned = setOf(Achievement.FirstSteps)))
        assertNull(Rewards.missingFor(midnight, earned = setOf(Achievement.FirstVictory)))
        assertEquals(listOf(midnight), Rewards.unlockedBy(setOf(Achievement.FirstVictory, Achievement.Flawless)))
    }

    @Test
    fun everyLookCanBeUnlocked() {
        assertEquals(emptyList(), allLooks.filter { Rewards.missingFor(it, Achievement.entries.toSet()) != null })
    }
}
