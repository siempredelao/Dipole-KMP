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

package gc.david.dipole.saves

import com.russhwolf.settings.MapSettings
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.Direction
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.Move
import gc.david.dipole.game.Player
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock

class CurrentGameStoreTest {

    private val settings = MapSettings()
    private val opening = Move(DipoleRules.WHITE_START, Direction.NorthEast, 3)
    private val session = GameSessions.play(GameSessions.new(GameMode.VsComputer, Difficulty.Hard, humanSide = Player.Black), opening)

    private fun store() = CurrentGameStore(settings, SavedGameFactory(Random(1), Clock.System))

    @Test
    fun keepsTheGameAndHowItIsBeingPlayed() {
        assertNull(store().load())

        val game = CurrentGame(session, GameTracking(usedHint = true, usedUndo = true, hintedMoves = setOf(1, 3), loaded = true))
        store().save(game)
        assertEquals(game, store().load())
    }

    @Test
    fun aNewGameReplacesTheOneBefore() {
        store().save(CurrentGame(session, GameTracking(usedHint = true, usedUndo = true, hintedMoves = setOf(1), loaded = true)))
        val new = CurrentGame(GameSessions.new(GameMode.TwoPlayers))
        store().save(new)
        assertEquals(new, store().load())
    }

    @Test
    fun forgetsAGameThatEnded() {
        store().save(CurrentGame(session))
        store().clear()
        assertNull(store().load())
    }

    @Test
    fun ignoresAGameItCannotRead() {
        settings.putString("current_game", "not a game")
        assertNull(store().load())
    }
}
