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

/** What the player has done over all their finished games on this device. Plain data. */
data class GameStatistics(
    /** Games against the computer, by level; a level not played yet may be missing. */
    val levels: Map<Difficulty, LevelStatistics> = emptyMap(),
    val twoPlayerGames: Int = 0,
    /** Wins in a row against the computer, on any level. */
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    /** Checkers the player captured from the computer. */
    val checkersCaptured: Int = 0,
) {

    val gamesFinished: Int get() = twoPlayerGames + levels.values.sumOf { it.played }
}

/** The games against the computer on one level. */
data class LevelStatistics(
    val played: Int = 0,
    val won: Int = 0,
    /** The fewest moves the player needed to win without help, or null before the first such win. */
    val fewestMoves: Int? = null,
)
