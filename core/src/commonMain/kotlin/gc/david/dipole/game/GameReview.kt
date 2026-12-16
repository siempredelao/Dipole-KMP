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

/** How good a move was, next to the best one available. Ordered from best to worst. */
enum class MoveQuality {

    /** The only legal move, so there was nothing to choose. */
    Forced,
    Best,
    Good,
    Mistake,
    Blunder,
}

/** The verdict on the move at [index] in a session: its [quality] and the [best] move in its place. */
data class ReviewedMove(val index: Int, val quality: MoveQuality, val best: Move) {

    /** Whether [best] is a different move from the one played. */
    val hasBetterMove: Boolean get() = quality > MoveQuality.Best
}

/** Judges the moves of a finished game, for the review screen. */
object GameReview {

    /** Losing less than this, in checkers, is as good as the best move: the search isn't that precise. */
    private const val BEST_MARGIN = 0.1

    /** From one checker, the same margin that makes a hint say there is a better move elsewhere. */
    private const val MISTAKE_MARGIN = 1.0
    private const val BLUNDER_MARGIN = 3.0

    /** Indexes of the moves worth judging: the human's, or everyone's in a two-player game. */
    fun movesToJudge(session: GameSession): List<Int> = when (session.mode) {
        GameMode.VsComputer -> GameSessions.moveIndexes(session, session.humanSide)
        GameMode.TwoPlayers -> session.moves.indices.toList()
    }

    /** Judges the move at [index], with [judge] rating the moves there. Takes as long as [judge] thinks. */
    fun review(session: GameSession, index: Int, judge: ComputerPlayer): ReviewedMove {
        val before = session.positions[index]
        val played = session.moves[index]
        if (DipoleRules.legalMoves(before).size == 1) return ReviewedMove(index, MoveQuality.Forced, played)

        return verdict(index, played, judge.rateMoves(before))
    }

    /** The verdict on [played], given how many checkers ahead each possible move leaves the player. */
    internal fun verdict(index: Int, played: Move, ratings: Map<Move, Double>): ReviewedMove {
        val best = ratings.maxBy { it.value }
        val lost = best.value - ratings.getValue(played)
        val quality = when {
            lost < BEST_MARGIN -> MoveQuality.Best
            lost < MISTAKE_MARGIN -> MoveQuality.Good
            lost < BLUNDER_MARGIN -> MoveQuality.Mistake
            else -> MoveQuality.Blunder
        }
        return ReviewedMove(index, quality, if (quality == MoveQuality.Best) played else best.key)
    }
}
