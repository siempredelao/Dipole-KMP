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

import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals

class ComputerPlayerThreadsTest {

    /** Tapping another stack starts a new hint while the old search is still running on another thread. */
    @Test
    fun hintsCanBeWorkedOutAtTheSameTime() {
        // Each position has one winning capture, so a search disturbed by another one shows.
        val positions = (0..4).map { col ->
            val from = Square(2, col)
            val state = GameState(
                mapOf(from to Stack(Player.White, 2), Square(4, col + 2) to Stack(Player.Black, 2), Square(0, 0) to Stack(Player.White, 1)),
                toMove = Player.White,
            )
            state to from
        }.filter { (_, from) -> from.isDark }
        val hinter = ComputerPlayer.forHints()
        val pool = Executors.newFixedThreadPool(4)

        val hints = (0 until 40)
            .map { i -> positions[i % positions.size] }
            .map { (state, from) -> from to pool.submit(Callable { hinter.hint(state, from) }) }
            .map { (from, hint) -> from to hint.get() }
        pool.shutdown()

        hints.forEach { (from, hint) -> assertEquals(Move(from, Direction.NorthEast, 2), hint?.move) }
    }
}
