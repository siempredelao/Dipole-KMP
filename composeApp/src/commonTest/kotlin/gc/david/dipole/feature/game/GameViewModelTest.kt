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

package gc.david.dipole.feature.game

import androidx.lifecycle.viewModelScope
import com.russhwolf.settings.MapSettings
import gc.david.dipole.FakeGamePreferences
import gc.david.dipole.FakeSavedGamesRepository
import gc.david.dipole.achievements.Achievement
import gc.david.dipole.achievements.AchievementTracker
import gc.david.dipole.achievements.Look
import gc.david.dipole.achievements.SettingsAchievementStore
import gc.david.dipole.appearance.BoardTheme
import gc.david.dipole.game.ComputerPlayer
import gc.david.dipole.game.Difficulty
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.Direction
import gc.david.dipole.game.GameMode
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.GameState
import gc.david.dipole.game.Move
import gc.david.dipole.game.Player
import gc.david.dipole.game.Square
import gc.david.dipole.game.Stack
import gc.david.dipole.review.ReviewTracker
import gc.david.dipole.review.SettingsReviewStore
import gc.david.dipole.saves.CurrentGameStore
import gc.david.dipole.saves.SavedGameFactory
import gc.david.dipole.stats.GameStatistics
import gc.david.dipole.stats.LevelStatistics
import gc.david.dipole.stats.SettingsStatisticsStore
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeSavedGamesRepository()
    private val clock = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(1_790_000_000_000)
    }
    private val opening = Move(DipoleRules.WHITE_START, Direction.NorthEast, 3)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val preferences = FakeGamePreferences()
    private val reviewStore = SettingsReviewStore(MapSettings())
    private val achievementStore = SettingsAchievementStore(MapSettings())
    private val statisticsStore = SettingsStatisticsStore(MapSettings())

    private val savedGames = SavedGameFactory(Random(1), clock)
    private val currentGames = CurrentGameStore(MapSettings(), savedGames)

    private fun viewModel(initialSession: GameSession? = null) = GameViewModel(
        repository,
        savedGames,
        preferences,
        // Always the best move, never a random one: Easy's random reply can end the game by moving
        // its whole stack off the board, and a finished game is not kept.
        computerPlayers = { ComputerPlayer(depth = 1, random = Random(1)) },
        hinter = ComputerPlayer(depth = 1),
        clock = clock,
        reviews = ReviewTracker(reviewStore, clock),
        achievements = AchievementTracker(achievementStore),
        statistics = statisticsStore,
        currentGames = currentGames,
        computeDispatcher = dispatcher,
        initialSession = initialSession,
    )

    /** A game of [mode] starting from [board], with [toMove] to play. */
    private fun endgame(mode: GameMode, toMove: Player, vararg board: Pair<Square, Stack>) =
        GameSessions.new(mode, initial = GameState(mapOf(*board), toMove))

    private fun TestScope.play(vm: GameViewModel, move: Move) {
        vm.onAction(GameAction.SquareTapped(move.from))
        vm.onAction(GameAction.SquareTapped(move.to))
        advanceUntilIdle()
    }

    @Test
    fun startsAGameAgainstTheComputer() {
        val state = viewModel().uiState.value
        assertEquals(GameMode.VsComputer, state.session.mode)
        assertEquals(DipoleRules.initial(), state.state)
        assertFalse(state.hasSavedGames)
    }

    @Test
    fun theUnfinishedGameIsStillThereWhenTheAppOpensAgain() = runTest(dispatcher) {
        val vm = viewModel(GameSessions.new(GameMode.VsComputer, Difficulty.Easy, humanSide = Player.White))
        play(vm, opening)

        val reopened = viewModel().uiState.value
        assertEquals(2, reopened.session.moves.size)
        assertEquals(vm.uiState.value.session, reopened.session)
    }

    @Test
    fun theComputerRepliesWhenTheAppWasClosedOnItsTurn() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.SquareTapped(opening.from))
        vm.onAction(GameAction.SquareTapped(opening.to))
        vm.viewModelScope.cancel()

        val reopened = viewModel()
        assertEquals(listOf(opening), reopened.uiState.value.session.moves)
        advanceUntilIdle()
        assertEquals(2, reopened.uiState.value.session.moves.size)
    }

    @Test
    fun aHintStillCountsAfterTheAppOpensAgain() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.HintClicked)
        play(vm, opening)
        assertTrue(currentGames.load()!!.tracking.usedHint)

        play(viewModel(), DipoleRules.legalMoves(currentGames.load()!!.session.state).first { it.to.isOnBoard })
        assertTrue(currentGames.load()!!.tracking.usedHint)
    }

    @Test
    fun aFinishedGameIsNotOpenedAgain() = runTest(dispatcher) {
        val vm = viewModel(oneMoveWinForWhite())
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))

        assertNull(currentGames.load())
        assertEquals(DipoleRules.initial(), viewModel().uiState.value.state)
    }

    @Test
    fun tappingAStackThenATargetPlaysTheMoveAndTheComputerReplies() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.SquareTapped(opening.from))
        assertEquals(opening.from, vm.uiState.value.selected)
        vm.onAction(GameAction.SquareTapped(opening.to))
        assertEquals(opening, vm.uiState.value.session.moves.first())
        assertNull(vm.uiState.value.selected)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.session.moves.size)
        assertEquals(Player.White, vm.uiState.value.state.toMove)
    }

    @Test
    fun newGameAsksForTheModeAndStartsIt() = runTest(dispatcher) {
        val vm = viewModel()
        play(vm, opening)
        vm.onAction(GameAction.NewGameClicked)
        assertEquals(GameDialog.NewGame, vm.uiState.value.dialog)
        vm.onAction(GameAction.ModeChosen(GameMode.TwoPlayers))
        assertNull(vm.uiState.value.dialog)
        assertEquals(GameMode.TwoPlayers, vm.uiState.value.session.mode)
        assertTrue(vm.uiState.value.session.moves.isEmpty())
    }

    @Test
    fun choosingVsComputerAsksForTheDifficulty() = runTest(dispatcher) {
        preferences.lastDifficulty = Difficulty.Easy
        val vm = viewModel()
        assertEquals(Difficulty.Easy, vm.uiState.value.session.difficulty)
        vm.onAction(GameAction.NewGameClicked)
        vm.onAction(GameAction.ModeChosen(GameMode.VsComputer))
        assertEquals(GameDialog.ChooseDifficulty(Difficulty.Easy, Player.White), vm.uiState.value.dialog)
        vm.onAction(GameAction.BackToModeClicked)
        assertEquals(GameDialog.NewGame, vm.uiState.value.dialog)
        vm.onAction(GameAction.ModeChosen(GameMode.VsComputer))
        vm.onAction(GameAction.DifficultyChosen(Difficulty.Hard))
        assertNull(vm.uiState.value.dialog)
        assertEquals(GameMode.VsComputer, vm.uiState.value.session.mode)
        assertEquals(Difficulty.Hard, vm.uiState.value.session.difficulty)
        assertEquals(Difficulty.Hard, preferences.lastDifficulty)
    }

    @Test
    fun choosingBlackLetsTheComputerOpen() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.NewGameClicked)
        vm.onAction(GameAction.ModeChosen(GameMode.VsComputer))
        vm.onAction(GameAction.SideChosen(Player.Black))
        assertEquals(Player.Black, (vm.uiState.value.dialog as GameDialog.ChooseDifficulty).side)
        vm.onAction(GameAction.DifficultyChosen(Difficulty.Easy))
        assertEquals(Player.Black, vm.uiState.value.session.humanSide)
        assertEquals(Player.Black, preferences.lastSide)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.session.moves.size)
        assertEquals(Player.Black, vm.uiState.value.state.toMove)
    }

    @Test
    fun startsAsBlackWhenThatWasTheLastSide() = runTest(dispatcher) {
        preferences.lastSide = Player.Black
        val vm = viewModel()
        assertEquals(Player.Black, vm.uiState.value.session.humanSide)
        advanceUntilIdle()
        assertEquals(Player.Black, vm.uiState.value.state.toMove)
    }

    @Test
    fun undoTakesBackTheComputerReplyToo() = runTest(dispatcher) {
        val vm = viewModel()
        play(vm, opening)
        vm.onAction(GameAction.UndoClicked)
        assertTrue(vm.uiState.value.session.moves.isEmpty())
    }

    @Test
    fun saveAndLoadRestoresTheGame() = runTest(dispatcher) {
        val vm = viewModel()
        play(vm, opening)
        val saved = vm.uiState.value.session

        vm.onAction(GameAction.SaveClicked)
        val dialog = assertIs<GameDialog.Save>(vm.uiState.value.dialog)
        assertEquals(clock.now(), dialog.savedAt)
        vm.onAction(GameAction.SaveConfirmed("Opening"))
        assertEquals(GameMessage.GameSaved, vm.uiState.value.message)
        assertTrue(vm.uiState.value.hasSavedGames)

        vm.onAction(GameAction.NewGameClicked)
        vm.onAction(GameAction.ModeChosen(GameMode.TwoPlayers))
        vm.onAction(GameAction.LoadClicked)
        val load = assertIs<GameDialog.Load>(vm.uiState.value.dialog)
        assertEquals(listOf("Opening"), load.savedGames.map { it.name })

        vm.onAction(GameAction.SavedGameChosen(load.savedGames.single()))
        assertEquals(saved.state, vm.uiState.value.state)
        assertEquals(saved.moves, vm.uiState.value.session.moves)
        assertEquals(GameMode.VsComputer, vm.uiState.value.session.mode)
        assertEquals(GameMessage.GameLoaded, vm.uiState.value.message)
        assertNull(vm.uiState.value.dialog)
    }

    @Test
    fun deletingTheLastSaveClosesTheList() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.SaveConfirmed("Only"))
        vm.onAction(GameAction.LoadClicked)
        val load = assertIs<GameDialog.Load>(vm.uiState.value.dialog)
        vm.onAction(GameAction.SavedGameDeleted(load.savedGames.single()))
        assertNull(vm.uiState.value.dialog)
        assertFalse(vm.uiState.value.hasSavedGames)
    }

    @Test
    fun appearanceOpensItsDialogFromTheMenu() {
        val vm = viewModel()
        vm.onAction(GameAction.MenuClicked)
        vm.onAction(GameAction.AppearanceClicked)
        assertFalse(vm.uiState.value.menuOpen)
        assertEquals(GameDialog.Appearance(earned = emptySet()), vm.uiState.value.dialog)
    }

    @Test
    fun choosingAMenuItemClosesTheMenu() {
        val vm = viewModel()
        vm.onAction(GameAction.MenuClicked)
        assertTrue(vm.uiState.value.menuOpen)
        vm.onAction(GameAction.MenuDismissed)
        assertFalse(vm.uiState.value.menuOpen)

        vm.onAction(GameAction.MenuClicked)
        vm.onAction(GameAction.NewGameClicked)
        assertFalse(vm.uiState.value.menuOpen)
        assertEquals(GameDialog.NewGame, vm.uiState.value.dialog)
    }

    @Test
    fun noHintUntilHintIsTapped() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.SquareTapped(DipoleRules.WHITE_START))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hintsOn)
        assertNull(vm.uiState.value.hint)
    }

    @Test
    fun hintShowsTheBestMoveFromTheSelectedStack() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.HintClicked)
        vm.onAction(GameAction.SquareTapped(DipoleRules.WHITE_START))
        assertNull(vm.uiState.value.hint) // still thinking
        advanceUntilIdle()
        val hint = vm.uiState.value.hint
        assertEquals(DipoleRules.WHITE_START, hint?.move?.from)
        assertTrue(DipoleRules.isLegal(vm.uiState.value.state, hint!!.move))
    }

    @Test
    fun tappingHintWithAStackSelectedShowsItsHint() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.SquareTapped(DipoleRules.WHITE_START))
        vm.onAction(GameAction.HintClicked)
        advanceUntilIdle()
        assertEquals(DipoleRules.WHITE_START, vm.uiState.value.hint?.move?.from)
    }

    @Test
    fun hintsSwitchOffWhenTheTurnPasses() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.HintClicked)
        play(vm, opening)
        assertEquals(Player.White, vm.uiState.value.state.toMove)
        assertFalse(vm.uiState.value.hintsOn)
        assertNull(vm.uiState.value.hint)
    }

    @Test
    fun hintCanBeTurnedOffAgain() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.HintClicked)
        vm.onAction(GameAction.SquareTapped(DipoleRules.WHITE_START))
        advanceUntilIdle()
        vm.onAction(GameAction.HintClicked)
        assertFalse(vm.uiState.value.hintsOn)
        assertNull(vm.uiState.value.hint)
    }

    @Test
    fun noHintsOnTheComputersTurn() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(GameAction.SquareTapped(opening.from))
        vm.onAction(GameAction.SquareTapped(opening.to))
        assertFalse(vm.uiState.value.canHint)
        vm.onAction(GameAction.HintClicked)
        assertFalse(vm.uiState.value.hintsOn)
        advanceUntilIdle()
    }

    @Test
    fun winningAgainstTheComputerIsCelebrated() = runTest(dispatcher) {
        val vm = viewModel(
            endgame(GameMode.VsComputer, Player.White, Square(2, 2) to Stack(Player.White, 1), Square(3, 3) to Stack(Player.Black, 1)),
        )
        assertEquals(0, vm.uiState.value.celebration)
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))
        assertEquals(Player.White, DipoleRules.winner(vm.uiState.value.state))
        assertEquals(1, vm.uiState.value.celebration)
        assertTrue(vm.uiState.value.celebrating)
        assertEquals(1, reviewStore.stats.finishedGames)
        // Once the confetti has started it isn't thrown again, e.g. after visiting the rules.
        vm.onAction(GameAction.CelebrationShown)
        assertFalse(vm.uiState.value.celebrating)
        assertEquals(1, vm.uiState.value.celebration)
    }

    @Test
    fun theComputerWinningIsNotCelebrated() = runTest(dispatcher) {
        val vm = viewModel(
            endgame(GameMode.VsComputer, Player.Black, Square(3, 3) to Stack(Player.White, 1), Square(4, 4) to Stack(Player.Black, 1)),
        )
        advanceUntilIdle()
        assertEquals(Player.Black, DipoleRules.winner(vm.uiState.value.state))
        assertEquals(0, vm.uiState.value.celebration)
        assertFalse(vm.uiState.value.celebrating)
        // A loss still counts as a finished game.
        assertEquals(1, reviewStore.stats.finishedGames)
    }

    @Test
    fun theComputerLosingOnItsOwnMoveIsCelebrated() = runTest(dispatcher) {
        // Black's only checker can only move off the board, which loses the game.
        val vm = viewModel(
            endgame(GameMode.VsComputer, Player.Black, Square(0, 0) to Stack(Player.Black, 1), Square(7, 7) to Stack(Player.White, 1)),
        )
        advanceUntilIdle()
        assertEquals(Player.White, DipoleRules.winner(vm.uiState.value.state))
        assertEquals(1, vm.uiState.value.celebration)
    }

    @Test
    fun eitherPlayerWinningATwoPlayerGameIsCelebrated() = runTest(dispatcher) {
        val vm = viewModel(
            endgame(GameMode.TwoPlayers, Player.Black, Square(3, 3) to Stack(Player.White, 1), Square(4, 4) to Stack(Player.Black, 1)),
        )
        play(vm, Move(Square(4, 4), Direction.SouthWest, 1))
        assertEquals(Player.Black, DipoleRules.winner(vm.uiState.value.state))
        assertEquals(1, vm.uiState.value.celebration)
        assertEquals(1, reviewStore.stats.finishedGames)
    }

    @Test
    fun movesThatDoNotEndTheGameAreNotCounted() = runTest(dispatcher) {
        val vm = viewModel(GameSessions.new(GameMode.TwoPlayers))
        play(vm, opening)
        assertEquals(0, reviewStore.stats.finishedGames)
    }

    @Test
    fun openingAFinishedGameDoesNotCountIt() = runTest(dispatcher) {
        val win = Move(Square(2, 2), Direction.NorthEast, 1)
        val finished = GameSessions.play(
            endgame(GameMode.TwoPlayers, Player.White, Square(2, 2) to Stack(Player.White, 1), Square(3, 3) to Stack(Player.Black, 1)),
            win,
        )
        viewModel(finished)
        advanceUntilIdle()
        assertEquals(0, reviewStore.stats.finishedGames)
    }

    @Test
    fun aWinCannotBeUndone() = runTest(dispatcher) {
        val win = Move(Square(2, 2), Direction.NorthEast, 1)
        val vm = viewModel(
            endgame(GameMode.TwoPlayers, Player.White, Square(2, 2) to Stack(Player.White, 1), Square(3, 3) to Stack(Player.Black, 1)),
        )
        play(vm, win)
        vm.onAction(GameAction.UndoClicked)
        assertEquals(Player.White, DipoleRules.winner(vm.uiState.value.state))
        assertEquals(1, vm.uiState.value.celebration)
    }

    @Test
    fun theEndOfTheConfettiAfterBeatingTheComputerIsAGoodMomentToAskForAReview() = runTest(dispatcher) {
        val vm = viewModel(
            endgame(GameMode.VsComputer, Player.White, Square(2, 2) to Stack(Player.White, 1), Square(3, 3) to Stack(Player.Black, 1)),
        )
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))
        assertFalse(vm.uiState.value.askForReview)

        vm.onAction(GameAction.CelebrationFinished)
        assertTrue(vm.uiState.value.askForReview)
        vm.onAction(GameAction.ReviewAsked)
        assertFalse(vm.uiState.value.askForReview)
    }

    @Test
    fun aTwoPlayerWinIsNotAMomentToAskForAReview() = runTest(dispatcher) {
        val vm = viewModel(
            endgame(GameMode.TwoPlayers, Player.White, Square(2, 2) to Stack(Player.White, 1), Square(3, 3) to Stack(Player.Black, 1)),
        )
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))
        vm.onAction(GameAction.CelebrationFinished)
        assertFalse(vm.uiState.value.askForReview)
    }

    private fun oneMoveWinForWhite() = endgame(
        GameMode.VsComputer,
        Player.White,
        Square(2, 2) to Stack(Player.White, 1),
        Square(3, 3) to Stack(Player.Black, 1),
    )

    @Test
    fun aFinishedGameIsReportedForAchievements() = runTest(dispatcher) {
        val vm = viewModel(oneMoveWinForWhite())
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))

        assertTrue(Achievement.FirstVictory in achievementStore.earned)
        assertFalse(Achievement.AiImpostor in achievementStore.earned)
        assertEquals(1, achievementStore.totals.winsVsComputer)
    }

    @Test
    fun aWinTellsWhichLooksItUnlockedUntilTheNextGame() = runTest(dispatcher) {
        val vm = viewModel(oneMoveWinForWhite())
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))
        val message = assertIs<GameMessage.LooksUnlocked>(vm.uiState.value.message)
        assertTrue(Look.Board(BoardTheme.Midnight) in message.looks)

        vm.onAction(GameAction.AppearanceClicked)
        val dialog = assertIs<GameDialog.Appearance>(vm.uiState.value.dialog)
        assertTrue(Achievement.FirstVictory in dialog.earned)

        vm.onAction(GameAction.ModeChosen(GameMode.TwoPlayers))
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun aFinishedGameIsAddedToTheStatistics() = runTest(dispatcher) {
        val vm = viewModel(oneMoveWinForWhite())
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))

        val level = LevelStatistics(played = 1, won = 1, fewestMoves = 1)
        assertEquals(level, statisticsStore.statistics.levels[Difficulty.Medium])
        assertEquals(1, statisticsStore.statistics.currentStreak)
        assertEquals(4, vm.uiState.value.gamesToStatistics)
    }

    @Test
    fun aWinWithAHintIsCountedWithoutItsMoves() = runTest(dispatcher) {
        val vm = viewModel(oneMoveWinForWhite())
        vm.onAction(GameAction.HintClicked)
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))

        assertEquals(LevelStatistics(played = 1, won = 1), statisticsStore.statistics.levels[Difficulty.Medium])
    }

    @Test
    fun tappingTheStatisticsTooEarlyTellsHowManyGamesAreLeft() = runTest(dispatcher) {
        statisticsStore.statistics = GameStatistics(twoPlayerGames = 3)
        val vm = viewModel()
        vm.onAction(GameAction.MenuClicked)
        vm.onAction(GameAction.LockedStatisticsClicked)
        assertEquals(GameMessage.StatisticsLocked(gamesLeft = 2), vm.uiState.value.message)
        assertFalse(vm.uiState.value.menuOpen)
    }

    @Test
    fun theFifthFinishedGameOpensTheStatistics() = runTest(dispatcher) {
        statisticsStore.statistics = GameStatistics(twoPlayerGames = 4)
        val vm = viewModel(oneMoveWinForWhite())
        assertEquals(1, vm.uiState.value.gamesToStatistics)
        play(vm, Move(Square(2, 2), Direction.NorthEast, 1))
        assertEquals(0, vm.uiState.value.gamesToStatistics)
    }

    @Test
    fun winningWithTheHintedMoveEarnsAiImpostor() = runTest(dispatcher) {
        val vm = viewModel(oneMoveWinForWhite())
        vm.onAction(GameAction.HintClicked)
        vm.onAction(GameAction.SquareTapped(Square(2, 2)))
        advanceUntilIdle()
        val hint = vm.uiState.value.hint!!
        assertFalse(hint.betterMoveElsewhere)

        vm.onAction(GameAction.SquareTapped(hint.move.to))
        advanceUntilIdle()

        assertTrue(Achievement.AiImpostor in achievementStore.earned)
    }
}
