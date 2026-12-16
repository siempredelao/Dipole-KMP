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
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.GameMode

/** The scores a finished game enters in the leaderboards. Pure, like [AchievementRules]. */
object LeaderboardRules {

    /**
     * The number of moves the player took to beat the computer, or null if [game] doesn't count for
     * [leaderboardDifficulty]: not a win against the computer, not on that difficulty, or played with a
     * hint or undo. A game loaded from a save never counts, since nothing is known about how it was played.
     */
    fun score(leaderboardDifficulty: Difficulty, game: FinishedGame): Int? {
        val session = game.session
        if (session.mode != GameMode.VsComputer || session.difficulty != leaderboardDifficulty) {
            return null
        }

        if (DipoleRules.winner(session.state) != session.humanSide) {
            return null
        }

        if (game.usedHint || game.usedUndo) {
            return null
        }

        return AchievementRules.humanMoves(game, session.humanSide).size
    }
}
