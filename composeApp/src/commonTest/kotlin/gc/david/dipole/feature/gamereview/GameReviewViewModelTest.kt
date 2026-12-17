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

package gc.david.dipole.feature.gamereview

import gc.david.dipole.game.ComputerPlayer
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.MoveQuality
import gc.david.dipole.game.Player
import gc.david.dipole.saves.SavedGameCodec
import gc.david.dipole.saves.SavedGameFactory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GameReviewViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val savedGames = SavedGameFactory(Random(1), Clock.System)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** A whole game of random moves, so it has plenty of mistakes. */
    private val game: GameSession = run {
        val random = ComputerPlayer(depth = 1, randomMoveChance = 1.0, random = Random(3))
        var session = GameSessions.new(GameMode.VsComputer, Difficulty.Easy, humanSide = Player.Black)
        while (!DipoleRules.isOver(session.state)) session = GameSessions.play(session, random.chooseMove(session.state)!!)
        session
    }

    private fun viewModel() = GameReviewViewModel(
        game = SavedGameCodec.encode(savedGames.create(game, "review")),
        savedGames = savedGames,
        judge = ComputerPlayer(depth = 2),
        computeDispatcher = dispatcher,
    )

    @Test
    fun opensAtTheStartOfTheGame() {
        val state = viewModel().uiState.value
        assertEquals(game.moves, state.game.moves)
        assertEquals(Player.Black, state.game.humanSide)
        assertEquals(0, state.moveCount)
        assertNull(state.current)
    }

    @Test
    fun judgesOnlyTheHumansMoves() = runTest(dispatcher) {
        val vm = viewModel()
        assertTrue(vm.uiState.value.reviews.isEmpty())
        advanceUntilIdle()
        assertEquals(GameSessions.moveIndexes(game, Player.Black).toSet(), vm.uiState.value.reviews.keys)
    }

    @Test
    fun stepsStayInsideTheGame() {
        val vm = viewModel()
        vm.onAction(GameReviewAction.PreviousClicked)
        assertEquals(0, vm.uiState.value.moveCount)
        repeat(game.moves.size + 3) { vm.onAction(GameReviewAction.NextClicked) }
        assertEquals(game.moves.size, vm.uiState.value.moveCount)
        vm.onAction(GameReviewAction.PreviousClicked)
        assertEquals(game.moves.size - 1, vm.uiState.value.moveCount)
    }

    @Test
    fun nextMistakeGoesThroughThemAllAndStartsAgain() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val mistakes = vm.uiState.value.mistakes.map { it.index + 1 }
        assertTrue(mistakes.size > 1, "The random game has only these mistakes: $mistakes")

        val visited = (0..mistakes.size).map {
            vm.onAction(GameReviewAction.NextMistakeClicked)
            assertTrue(vm.uiState.value.current!!.quality >= MoveQuality.Mistake)
            vm.uiState.value.moveCount
        }
        assertEquals(mistakes + mistakes.first(), visited)
    }

    @Test
    fun nextMistakeWaitsForTheAnalysis() {
        val vm = viewModel()
        vm.onAction(GameReviewAction.NextMistakeClicked)
        assertEquals(0, vm.uiState.value.moveCount)
    }

    @Test
    fun movingOnHidesTheBetterMove() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(GameReviewAction.NextMistakeClicked)
        vm.onAction(GameReviewAction.BestMoveToggled)
        assertTrue(vm.uiState.value.showingBest)
        vm.onAction(GameReviewAction.PreviousClicked)
        assertFalse(vm.uiState.value.showingBest)
    }
}
