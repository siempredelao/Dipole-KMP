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

package gc.david.dipole.video

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.russhwolf.settings.MapSettings
import gc.david.dipole.FakeGamePreferences
import gc.david.dipole.FakeSavedGamesRepository
import gc.david.dipole.achievements.Achievement
import gc.david.dipole.achievements.AchievementTracker
import gc.david.dipole.achievements.SettingsAchievementStore
import gc.david.dipole.appearance.AppearanceMode
import gc.david.dipole.feature.game.GameAction
import gc.david.dipole.feature.game.GameScreen
import gc.david.dipole.feature.game.GameViewModel
import gc.david.dipole.feature.settings.SettingsAction
import gc.david.dipole.feature.settings.SettingsUiState
import gc.david.dipole.feature.settings.SettingsViewModel
import gc.david.dipole.game.BOARD_SIZE
import gc.david.dipole.game.ComputerPlayer
import gc.david.dipole.game.DipoleRules
import gc.david.dipole.game.GameSession
import gc.david.dipole.game.GameSessions
import gc.david.dipole.game.MoveKind
import gc.david.dipole.game.Square
import gc.david.dipole.review.ReviewTracker
import gc.david.dipole.review.SettingsReviewStore
import gc.david.dipole.saves.CurrentGameStore
import gc.david.dipole.saves.SavedGameFactory
import gc.david.dipole.sound.GameSound
import gc.david.dipole.stats.SettingsStatisticsStore
import gc.david.dipole.ui.board.MOVE_MILLIS
import gc.david.dipole.ui.theme.DipoleTheme
import gc.david.dipole.ui.theme.LocalAppColors
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * The real game screen on a pretend phone, played by sending it taps. Everything runs on
 * [dispatcher]'s simulated clock, so the app's animations last what they should in the video however
 * long each frame takes to draw.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class Phone(
    val width: Int,
    val height: Int,
    private val dispatcher: TestDispatcher,
    private val scope: CoroutineScope,
) {

    /** A tap to show in the video: where, as fractions of the screen, and when in the simulated clock. */
    data class Tap(val position: Offset, val millis: Long)

    /** The last tap, for drawing it over the screen. */
    var lastTap: Tap? = null
        private set

    /** What would have been heard, with the time of each sound. The app's own sound is off while recording. */
    val sounds = mutableListOf<Pair<Long, GameSound>>()

    /** When each move started, and whether the computer answers it. */
    private val moves = mutableListOf<Pair<Long, Boolean>>()

    private val now get() = dispatcher.scheduler.currentTime

    private val settings = SettingsViewModel(
        FakeGamePreferences().apply {
            soundOn = false
            appearanceMode = AppearanceMode.Light
        },
    )

    /** Only the tutorial is done, so the win in the video unlocks the boards for real. */
    private val achievements = AchievementTracker(
        SettingsAchievementStore(MapSettings()).apply { earned = setOf(Achievement.FirstSteps) },
    )

    private var game by mutableStateOf<GameViewModel?>(null)

    private val scene = ImageComposeScene(
        width = width,
        height = height,
        density = Density(width / WIDTH_DP),
        coroutineContext = dispatcher,
    ) {
        val look by settings.uiState.collectAsState()
        DipoleTheme(look.appearanceMode, look.boardTheme, look.checkerStyle) {
            // On a desktop, what was tapped last stays tinted to show the keyboard focus. On a phone it doesn't.
            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                Box(Modifier.fillMaxSize().background(LocalAppColors.current.background)) {
                    Crossfade(game) { shown -> if (shown != null) Game(shown, look) }
                }
            }
        }
    }

    @Composable
    private fun Game(shown: GameViewModel, look: SettingsUiState) {
        val uiState by shown.uiState.collectAsState()
        GameScreen(
            uiState = uiState,
            settings = look,
            onAction = { action ->
                if (action == GameAction.CelebrationShown) sounds += now to GameSound.Win
                shown.onAction(action)
            },
            onSettingsAction = settings::onAction,
            onRulesClick = {},
            onAboutClick = {},
            onStatisticsClick = {},
            onReviewClick = {},
        )
    }

    /** Puts [session] on the screen, against a computer that always answers the same. */
    fun open(session: GameSession) {
        val savedGames = SavedGameFactory(Random(SEED), Clock.System)
        val shown = GameViewModel(
            repository = FakeSavedGamesRepository(),
            savedGames = savedGames,
            preferences = FakeGamePreferences(),
            computerPlayers = { ComputerPlayer(random = Random(SEED)) },
            hinter = ComputerPlayer(),
            clock = Clock.System,
            reviews = ReviewTracker(SettingsReviewStore(MapSettings()), Clock.System),
            achievements = achievements,
            statistics = SettingsStatisticsStore(MapSettings()),
            currentGames = CurrentGameStore(MapSettings(), savedGames),
            computeDispatcher = dispatcher,
            initialSession = session,
        )
        game = shown
        scope.launch {
            var count = session.moves.size
            shown.uiState.collect { uiState ->
                val played = uiState.session
                if (played.moves.size > count) {
                    moves += now to GameSessions.isComputerTurn(played)
                    sounds += (now + MOVE_MILLIS) to soundOf(played)
                }
                count = played.moves.size
            }
        }
    }

    /** The sound of the last move of [session] landing. */
    private fun soundOf(session: GameSession): GameSound {
        val before = session.positions[session.positions.size - 2]
        val isCapture = DipoleRules.kindOf(before, session.moves.last()) is MoveKind.Capture
        return if (isCapture) GameSound.Capture else GameSound.Move
    }

    /**
     * How fast the clock should go now, 1 being real time. The app moves checkers in 0.3 seconds, too
     * quick to follow for someone new to the game, and the computer answers almost at once.
     */
    val speed: Double
        get() {
            val (start, answered) = moves.lastOrNull() ?: return 1.0
            val sinceLanding = now - start - MOVE_MILLIS
            return when {
                sinceLanding < 0 -> MOVE_SPEED
                // Until the computer answers, when another move starts.
                answered -> ANSWER_SPEED
                else -> 1.0
            }
        }

    fun onSettings(action: SettingsAction) = settings.onAction(action)

    /** Taps [square] of the board, seen from White's side. */
    suspend fun tap(square: Square) {
        // Only the board's dark squares can be tapped without being a button or another kind of control.
        val squares = tappable().filter { it.config.getOrNull(SemanticsProperties.Role) == null }
        check(squares.size == BOARD_SIZE * BOARD_SIZE / 2) { "Expected one board on the screen, but found ${squares.size} squares" }
        val index = (BOARD_SIZE - 1 - square.row) * BOARD_SIZE / 2 + square.col / 2
        tap(squares.sortedWith(compareBy({ it.boundsInRoot.top }, { it.boundsInRoot.left }))[index])
    }

    /** Taps the button or option called [label], waiting for nothing: it must be on the screen. */
    suspend fun tap(label: StringResource) {
        val text = runBlocking { getString(label) }
        tap(tappable().lastOrNull { text in it.texts } ?: error("\"$text\" isn't on the screen"))
    }

    private suspend fun tap(node: SemanticsNode) {
        val position = node.boundsInRoot.center
        lastTap = Tap(Offset(position.x / width, position.y / height), now)
        // The finger arrives a moment before the app reacts.
        delay(TAP_MILLIS)
        scene.sendPointerEvent(PointerEventType.Press, position, timeMillis = now, type = PointerType.Touch)
        delay(PRESS_MILLIS)
        scene.sendPointerEvent(PointerEventType.Release, position, timeMillis = now, type = PointerType.Touch)
    }

    private fun tappable(): List<SemanticsNode> =
        scene.semanticsOwners.flatMap { it.rootSemanticsNode.withChildren() }
            .filter { it.config.getOrNull(SemanticsActions.OnClick) != null }

    private fun SemanticsNode.withChildren(): List<SemanticsNode> = listOf(this) + children.flatMap { it.withChildren() }

    private val SemanticsNode.texts: List<String>
        get() = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    /** Draws the screen as it is at [nanos]. */
    fun render(nanos: Long): ImageBitmap = scene.render(nanos).toComposeImageBitmap()

    fun close() = scene.close()

    private companion object {

        /** How wide the phone is for the app, whatever its size in the video. */
        const val WIDTH_DP = 411f
        const val SEED = 7
        const val TAP_MILLIS = 120L
        const val PRESS_MILLIS = 60L
        const val MOVE_SPEED = 0.4
        const val ANSWER_SPEED = 0.13
    }
}
