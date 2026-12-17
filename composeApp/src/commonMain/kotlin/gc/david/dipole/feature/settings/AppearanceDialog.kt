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

package gc.david.dipole.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import gc.david.dipole.achievements.Achievement
import gc.david.dipole.achievements.Look
import gc.david.dipole.achievements.Rewards
import gc.david.dipole.appearance.AppearanceMode
import gc.david.dipole.appearance.BoardTheme
import gc.david.dipole.appearance.CheckerStyle
import gc.david.dipole.game.Player
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.appearance
import gc.david.dipole.resources.appearance_board
import gc.david.dipole.resources.appearance_checkers
import gc.david.dipole.resources.appearance_mode
import gc.david.dipole.resources.board_forest
import gc.david.dipole.resources.board_gold
import gc.david.dipole.resources.board_high_contrast
import gc.david.dipole.resources.board_marble
import gc.david.dipole.resources.board_midnight
import gc.david.dipole.resources.board_slate
import gc.david.dipole.resources.board_tournament
import gc.david.dipole.resources.board_wood
import gc.david.dipole.resources.checkers_classic
import gc.david.dipole.resources.checkers_magnet
import gc.david.dipole.resources.checkers_ringed
import gc.david.dipole.resources.checkers_wooden
import gc.david.dipole.resources.done
import gc.david.dipole.resources.ic_lock
import gc.david.dipole.resources.mode_dark
import gc.david.dipole.resources.mode_light
import gc.david.dipole.resources.mode_system
import gc.david.dipole.resources.unlock_both_sides
import gc.david.dipole.resources.unlock_first_steps
import gc.david.dipole.resources.unlock_first_victory
import gc.david.dipole.resources.unlock_grandmaster
import gc.david.dipole.resources.unlock_regular
import gc.david.dipole.resources.unlock_rising_player
import gc.david.dipole.ui.theme.checkerFace
import gc.david.dipole.ui.theme.colors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Picks light or dark mode, the board and the checkers. Choices apply straight away. */
@Composable
fun AppearanceDialog(
    mode: AppearanceMode,
    board: BoardTheme,
    checkers: CheckerStyle,
    /** The player's achievements, which unlock some of the looks. */
    earned: Set<Achievement>,
    onModeChosen: (AppearanceMode) -> Unit,
    onBoardChosen: (BoardTheme) -> Unit,
    onCheckersChosen: (CheckerStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.appearance)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(Res.string.appearance_mode), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppearanceMode.entries.forEach { option ->
                        FilterChip(
                            selected = option == mode,
                            onClick = { onModeChosen(option) },
                            label = { Text(stringResource(option.label)) },
                        )
                    }
                }

                LookPicker(
                    title = stringResource(Res.string.appearance_board),
                    looks = BoardTheme.entries.map { Look.Board(it) },
                    selected = Look.Board(board),
                    earned = earned,
                    onChosen = { onBoardChosen(it.theme) },
                ) { BoardSample(it.theme) }

                LookPicker(
                    title = stringResource(Res.string.appearance_checkers),
                    looks = CheckerStyle.entries.map { Look.Checkers(it) },
                    selected = Look.Checkers(checkers),
                    earned = earned,
                    onChosen = { onCheckersChosen(it.style) },
                ) { CheckersSample(it.style) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.done)) }
        },
    )
}

/** The [looks] to choose from, each drawn by [sample]. Tapping a locked one says how to unlock it. */
@Composable
private fun <T : Look> LookPicker(
    title: String,
    looks: List<T>,
    selected: T,
    earned: Set<Achievement>,
    onChosen: (T) -> Unit,
    sample: @Composable (T) -> Unit,
) {
    var missing by remember { mutableStateOf<Achievement?>(null) }

    Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
    FlowRow(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        looks.forEach { look ->
            val missingForLook = Rewards.missingFor(look, earned)
            Swatch(
                name = stringResource(look.label),
                selected = look == selected,
                howToUnlock = missingForLook?.let { stringResource(it.howToUnlock) },
                onClick = {
                    missing = missingForLook
                    if (missingForLook == null) onChosen(look)
                },
            ) { sample(look) }
        }
    }
    missing?.let { Text(stringResource(it.howToUnlock), color = MaterialTheme.colorScheme.primary) }
}

/** A [sample] with its [name] underneath. [selected] gets a thick outline; with [howToUnlock] it has a padlock. */
@Composable
private fun Swatch(
    name: String,
    selected: Boolean,
    howToUnlock: String?,
    onClick: () -> Unit,
    sample: @Composable () -> Unit,
) {
    Column(
        Modifier.width(80.dp).clickable(role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            sample()
            if (howToUnlock != null) {
                Icon(
                    painterResource(Res.drawable.ic_lock),
                    contentDescription = howToUnlock,
                    tint = Color.White,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.7f), CircleShape).padding(4.dp).size(16.dp),
                )
            }
        }

        Text(name, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

/** A 2x2 corner of [theme]'s board. */
@Composable
private fun BoardSample(theme: BoardTheme) {
    val colors = theme.colors
    Canvas(Modifier.fillMaxSize()) {
        val half = Size(size.width / 2, size.height / 2)
        drawRect(colors.lightSquare, Offset.Zero, half)
        drawRect(colors.darkSquare, Offset(half.width, 0f), half)
        drawRect(colors.darkSquare, Offset(0f, half.height), half)
        drawRect(colors.lightSquare, Offset(half.width, half.height), half)
        // A target and a capture mark, so the highlight colours show too.
        drawCircle(colors.target, radius = half.width / 4, center = Offset(half.width * 1.5f, half.height / 2))
        drawCircle(colors.capture, radius = half.width / 4, center = Offset(half.width / 2, half.height * 1.5f))
    }
}

/** A black checker half covered by a white one. */
@Composable
private fun CheckersSample(style: CheckerStyle) {
    Box(Modifier.fillMaxSize()) {
        val outline = Modifier.border(1.dp, Color.Gray, CircleShape)
        Box(Modifier.align(Alignment.TopEnd).size(26.dp).checkerFace(style, Player.Black).then(outline))
        Box(Modifier.align(Alignment.BottomStart).size(26.dp).checkerFace(style, Player.White).then(outline))
    }
}

private val AppearanceMode.label: StringResource
    get() = when (this) {
        AppearanceMode.System -> Res.string.mode_system
        AppearanceMode.Light -> Res.string.mode_light
        AppearanceMode.Dark -> Res.string.mode_dark
    }

internal val Look.label: StringResource
    get() = when (this) {
        is Look.Board -> when (theme) {
            BoardTheme.Wood -> Res.string.board_wood
            BoardTheme.Tournament -> Res.string.board_tournament
            BoardTheme.Slate -> Res.string.board_slate
            BoardTheme.Marble -> Res.string.board_marble
            BoardTheme.HighContrast -> Res.string.board_high_contrast
            BoardTheme.Midnight -> Res.string.board_midnight
            BoardTheme.Forest -> Res.string.board_forest
            BoardTheme.Gold -> Res.string.board_gold
        }
        is Look.Checkers -> when (style) {
            CheckerStyle.Classic -> Res.string.checkers_classic
            CheckerStyle.Ringed -> Res.string.checkers_ringed
            CheckerStyle.Wooden -> Res.string.checkers_wooden
            CheckerStyle.Magnet -> Res.string.checkers_magnet
        }
    }

/** What to do to earn this achievement. Only those in [Rewards] have a text in the app. */
private val Achievement.howToUnlock: StringResource
    get() = when (this) {
        Achievement.FirstSteps -> Res.string.unlock_first_steps
        Achievement.FirstVictory -> Res.string.unlock_first_victory
        Achievement.RisingPlayer -> Res.string.unlock_rising_player
        Achievement.Grandmaster -> Res.string.unlock_grandmaster
        Achievement.BothSides -> Res.string.unlock_both_sides
        Achievement.Regular -> Res.string.unlock_regular
        else -> error("$this unlocks no look")
    }
