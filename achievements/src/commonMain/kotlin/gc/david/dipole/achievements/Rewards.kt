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

/** A look the player can choose, for the board or for the checkers. */
sealed interface Look {

    data class Board(val theme: BoardTheme) : Look

    data class Checkers(val style: CheckerStyle) : Look
}

/** The looks that achievements unlock. The others are there from the start. */
object Rewards {

    private val unlockedBy: Map<Look, Achievement> = mapOf(
        Look.Checkers(CheckerStyle.Ringed) to Achievement.FirstSteps,
        Look.Board(BoardTheme.Midnight) to Achievement.FirstVictory,
        Look.Board(BoardTheme.Forest) to Achievement.RisingPlayer,
        Look.Checkers(CheckerStyle.Wooden) to Achievement.Regular,
        Look.Checkers(CheckerStyle.Magnet) to Achievement.BothSides,
        Look.Board(BoardTheme.Gold) to Achievement.Grandmaster,
    )

    /** The achievement still missing to use [look], or null if it can be used with those [earned]. */
    fun missingFor(look: Look, earned: Set<Achievement>): Achievement? = unlockedBy[look]?.takeIf { it !in earned }

    /** The looks that [achievements] unlock. */
    fun unlockedBy(achievements: Set<Achievement>): List<Look> = unlockedBy.filterValues { it in achievements }.keys.toList()
}
