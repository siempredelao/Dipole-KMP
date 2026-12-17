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
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Developer
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import gc.david.dipole.appearance.AppearanceMode
import gc.david.dipole.ui.theme.DipoleTheme

private val ApacheLicense = License("Apache License 2.0", url = null, hash = "Apache-2.0")

private fun library(name: String, developer: String) = Library(
    uniqueId = name,
    artifactVersion = null,
    name = name,
    description = null,
    website = null,
    developers = listOf(Developer(developer, organisationUrl = null)),
    organization = null,
    scm = null,
    licenses = setOf(ApacheLicense),
)

private val SomeLibraries = Libs(
    libraries = listOf(
        library("Compose UI", "Compose Multiplatform Team"),
        library("Koin", "Arnaud Giuliani"),
        library("Kotlin Stdlib", "Kotlin Team"),
    ),
    licenses = setOf(ApacheLicense),
)

@Composable
private fun LicensesPreview(mode: AppearanceMode) {
    DipoleTheme(mode) {
        LicensesScreen(SomeLibraries, onBack = {})
    }
}

@Preview(widthDp = 420, heightDp = 400)
@Composable
private fun LicensesDarkPreview() = LicensesPreview(AppearanceMode.Dark)

@Preview(widthDp = 420, heightDp = 400)
@Composable
private fun LicensesLightPreview() = LicensesPreview(AppearanceMode.Light)
