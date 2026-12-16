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

package gc.david.dipole.game

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class DeepSearchTest {

    private val search = DeepSearch(Random(1))

    @Test
    fun itsRulesMatchDipoleRules() {
        // Random games reach captures, merges, moves off the board and sitting out.
        repeat(200) { game ->
            val random = Random(game)
            var state = DipoleRules.initial()
            while (!DipoleRules.isOver(state)) {
                val moves = DipoleRules.legalMoves(state)
                assertEquals(moves.associateWith { DipoleRules.play(state, it) }, search.movesAndResults(state))
                state = DipoleRules.play(state, moves.random(random))
            }
        }
    }

    @Test
    fun takesTheLastStackToWin() {
        val state = GameState(
            mapOf(
                Square(1, 1) to Stack(Player.White, 2), // b2
                Square(2, 4) to Stack(Player.White, 3), // e3
                Square(4, 4) to Stack(Player.Black, 2), // e5
            ),
            toMove = Player.White,
        )
        assertEquals(Square(4, 4), search.bestMove(state, 1.seconds)?.to)
    }

    @Test
    fun noMoveOnceTheGameIsOver() {
        assertNull(search.bestMove(GameState(mapOf(Square(1, 1) to Stack(Player.White, 2)), Player.Black), 1.seconds))
    }

    @Test
    fun stillPlaysALegalMoveWithNoTime() {
        val move = search.bestMove(DipoleRules.initial(), Duration.ZERO)
        assertEquals(true, move != null && DipoleRules.isLegal(DipoleRules.initial(), move))
    }
}
