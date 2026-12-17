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

package gc.david.dipole.feature.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import gc.david.dipole.appearance.AppearanceMode
import gc.david.dipole.appearance.BoardTheme
import gc.david.dipole.ui.theme.DipoleTheme

@Composable
private fun AboutPreview(mode: AppearanceMode, board: BoardTheme, storePage: String? = "store") {
    DipoleTheme(mode, board) {
        AboutScreen(version = "1.1", soundOn = false, onBack = {}, onLicensesClick = {}, storePage = storePage)
    }
}

@Preview(widthDp = 420, heightDp = 1100)
@Composable
private fun AboutDarkPreview() = AboutPreview(AppearanceMode.Dark, BoardTheme.Wood)

@Preview(widthDp = 420, heightDp = 1100)
@Composable
private fun AboutLightPreview() = AboutPreview(AppearanceMode.Light, BoardTheme.Tournament)

/** Desktop and web have no store page. */
@Preview(widthDp = 640, heightDp = 1000)
@Composable
private fun AboutWithoutStorePreview() = AboutPreview(AppearanceMode.Dark, BoardTheme.HighContrast, storePage = null)
