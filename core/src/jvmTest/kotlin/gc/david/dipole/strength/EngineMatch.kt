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

package gc.david.dipole.strength

import gc.david.dipole.game.ComputerPlayer
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.GameState
import gc.david.dipole.game.MoveKind
import gc.david.dipole.game.Player
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.system.exitProcess
import kotlin.time.measureTimedValue

/**
 * Plays two difficulty levels against each other and prints how often the first one wins, to check that
 * a level is really stronger than the one below it. Run it with
 * `./gradlew :core:engineMatch -Pfirst=Hard -Psecond=Medium -Pgames=40`.
 *
 * Every opening, one random move each, is played twice with the colours swapped, so neither the opening nor
 * moving first favours a level. `-PtimeScale=0.25` gives both levels a quarter of their thinking time,
 * to stand in for a slower device.
 */
fun main(args: Array<String>) {
    val first = Difficulty.valueOf(args[0])
    val second = Difficulty.valueOf(args[1])
    val games = args[2].toInt()
    val timeScale = args[3].toDouble()

    // Half the cores, so the games don't take thinking time from each other.
    val pool = Executors.newFixedThreadPool((Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1))
    val results = (0 until games)
        .map { game -> pool.submit(Callable { playGame(first, second, game, timeScale) }) }
        .map { it.get() }
    pool.shutdown()

    val wins = results.count { it.firstWon }
    val rate = wins.toDouble() / games
    val margin = 1.96 * sqrt(rate * (1 - rate) / games)
    println("$first beat $second in $wins of $games games: ${percent(rate)} (95% margin ±${percent(margin)})")
    println("Moves per game: ${results.map { it.moves }.average().toInt()}")
    println("Slowest move: $first ${results.maxOf { it.slowestFirst }} ms, $second ${results.maxOf { it.slowestSecond }} ms")
    exitProcess(0)
}

private class Result(val firstWon: Boolean, val moves: Int, val slowestFirst: Long, val slowestSecond: Long)

private fun playGame(first: Difficulty, second: Difficulty, game: Int, timeScale: Double): Result {
    var state = opening(Random(game / 2))
    val firstSide = if (game % 2 == 0) Player.White else Player.Black
    val firstPlayer = ComputerPlayer.forDifficulty(first, Random(game), timeScale)
    val secondPlayer = ComputerPlayer.forDifficulty(second, Random(game + 10_000), timeScale)
    val slowest = LongArray(2)
    var moves = 0

    while (!DipoleRules.isOver(state)) {
        val firstToMove = state.toMove == firstSide
        val (move, time) = measureTimedValue { (if (firstToMove) firstPlayer else secondPlayer).chooseMove(state)!! }
        val index = if (firstToMove) 0 else 1
        slowest[index] = maxOf(slowest[index], time.inWholeMilliseconds)
        state = DipoleRules.play(state, move)
        moves++
    }

    return Result(DipoleRules.winner(state) == firstSide, moves, slowest[0], slowest[1])
}

/**
 * An even position after one random move by each player: nobody has lost a checker or is about to. From a
 * lopsided one the colours would decide the game, and both levels would win it once.
 */
private fun opening(random: Random): GameState {
    while (true) {
        var state = DipoleRules.initial()
        repeat(2) {
            val moves = DipoleRules.legalMoves(state).filter { DipoleRules.kindOf(state, it) == MoveKind.Step }
            state = DipoleRules.play(state, moves.random(random))
        }
        if (DipoleRules.legalMoves(state).none { DipoleRules.kindOf(state, it) is MoveKind.Capture }) return state
    }
}

private fun percent(value: Double) = "${(value * 100).toInt()}%"
