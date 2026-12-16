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

/**
 * The rankings players can enter. [key] names them in the stores: Game Center uses
 * `gc.david.dipole.leaderboard_<key>` and the Play Games IDs are looked up as `leaderboard_<key>` in
 * the app's resources. Keys never change once published. In the stores they are set up as "smaller
 * is better", since the score is a number of moves: the fewest it took the player to beat the
 * computer on [difficulty], with no hints or undo.
 */
enum class Leaderboard(val key: String, val difficulty: Difficulty) {
    FastestMediumWin("fastest_medium_win", Difficulty.Medium),
    FastestHardWin("fastest_hard_win", Difficulty.Hard),
    ;

    val appleId: String get() = "gc.david.dipole.leaderboard_$key"
}
