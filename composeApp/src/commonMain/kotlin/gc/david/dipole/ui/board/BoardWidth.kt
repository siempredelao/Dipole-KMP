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

package gc.david.dipole.ui.board

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/**
 * How wide the board can be, so that a wide but short window, like a browser's on a laptop, shows it
 * whole together with the buttons below it. [screenHeight] includes the system bars, and [otherContent]
 * is the height of everything else on the screen.
 *
 * In a very short window the board stops shrinking, so its squares stay easy to tap, and the screen
 * scrolls instead. On a phone held upright it stays as wide as the screen, or nearly.
 */
@Composable
internal fun maxBoardWidth(screenHeight: Dp, otherContent: Dp): Dp {
    val bars = WindowInsets.systemBars.asPaddingValues()
    val free = screenHeight - bars.calculateTopPadding() - bars.calculateBottomPadding() - otherContent
    return free.coerceIn(360.dp, 560.dp)
}
