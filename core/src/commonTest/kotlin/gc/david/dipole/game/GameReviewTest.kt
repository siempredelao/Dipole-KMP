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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameReviewTest {

    private val capture = Move(Square(2, 2), Direction.NorthEast, 2)
    private val quiet = Move(Square(2, 2), Direction.NorthWest, 1)

    private fun qualityOf(played: Double, best: Double) =
        GameReview.verdict(0, quiet, mapOf(quiet to played, capture to best)).quality

    @Test
    fun losingMoreIsWorse() {
        assertEquals(MoveQuality.Best, qualityOf(played = 2.0, best = 2.0))
        assertEquals(MoveQuality.Best, qualityOf(played = 1.95, best = 2.0))
        assertEquals(MoveQuality.Good, qualityOf(played = 1.5, best = 2.0))
        assertEquals(MoveQuality.Mistake, qualityOf(played = 1.0, best = 2.0))
        assertEquals(MoveQuality.Blunder, qualityOf(played = -1.0, best = 2.0))
    }

    @Test
    fun givingAwayADecidedGameIsABlunder() {
        val won = ComputerPlayer.DECIDED
        assertEquals(MoveQuality.Blunder, qualityOf(played = 4.0, best = won))
        assertEquals(MoveQuality.Blunder, qualityOf(played = -won, best = -4.0))
    }

    @Test
    fun inADecidedGameAnyMoveThatKeepsTheResultIsFine() {
        assertEquals(MoveQuality.Best, qualityOf(played = ComputerPlayer.DECIDED, best = ComputerPlayer.DECIDED))
        assertEquals(MoveQuality.Best, qualityOf(played = -ComputerPlayer.DECIDED, best = -ComputerPlayer.DECIDED))
    }

    @Test
    fun theBestMoveIsThePlayedOneWhenItIsAsGood() {
        assertEquals(quiet, GameReview.verdict(0, quiet, mapOf(quiet to 2.0, capture to 2.05)).best)
        assertEquals(capture, GameReview.verdict(0, quiet, mapOf(quiet to 0.0, capture to 2.0)).best)
    }

    @Test
    fun losingTheGameInsteadOfWinningItIsABlunder() {
        // White can take Black's last stack, but moves its own last stack off the board.
        val start = GameState(
            mapOf(Square(6, 6) to Stack(Player.White, 2), Square(6, 4) to Stack(Player.Black, 2)), // g7, e7
            toMove = Player.White,
        )
        val session = GameSessions.play(
            GameSessions.new(GameMode.TwoPlayers, initial = start),
            Move(Square(6, 6), Direction.NorthEast, 2),
        )
        val review = GameReview.review(session, 0, ComputerPlayer.forReview())
        assertEquals(ReviewedMove(0, MoveQuality.Blunder, Move(Square(6, 6), Direction.West, 2)), review)
    }

    @Test
    fun anOnlyMoveIsForced() {
        // The checker on d4 can only step to c5: the stack on e5 is too big to take.
        val start = GameState(
            mapOf(Square(3, 3) to Stack(Player.White, 1), Square(4, 4) to Stack(Player.Black, 2)),
            toMove = Player.White,
        )
        val onlyMove = DipoleRules.legalMoves(start).single()
        val session = GameSessions.play(GameSessions.new(GameMode.TwoPlayers, initial = start), onlyMove)
        assertEquals(ReviewedMove(0, MoveQuality.Forced, onlyMove), GameReview.review(session, 0, ComputerPlayer()))
    }

    @Test
    fun onlyTheHumansMovesAreJudgedAgainstTheComputer() {
        val computer = ComputerPlayer(depth = 1)
        fun played(mode: GameMode, humanSide: Player) = (1..6).fold(GameSessions.new(mode, humanSide = humanSide)) { session, _ ->
            GameSessions.play(session, computer.chooseMove(session.state)!!)
        }
        val asBlack = played(GameMode.VsComputer, Player.Black)
        assertTrue(GameReview.movesToJudge(asBlack).all { asBlack.positions[it].toMove == Player.Black })
        assertEquals((0..5).toList(), GameReview.movesToJudge(played(GameMode.TwoPlayers, Player.White)))
    }
}
