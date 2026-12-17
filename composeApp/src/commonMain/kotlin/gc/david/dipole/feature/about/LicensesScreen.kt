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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.m3.style.m3VariantColors
import com.mikepenz.aboutlibraries.ui.compose.style.LibraryActionBadges
import com.mikepenz.aboutlibraries.ui.compose.style.LicenseHueResolver
import com.mikepenz.aboutlibraries.ui.compose.style.VariantColors
import com.mikepenz.aboutlibraries.ui.compose.variant.LibrariesVariant
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.back
import gc.david.dipole.resources.ic_arrow_back
import gc.david.dipole.resources.licenses
import gc.david.dipole.resources.licenses_license
import gc.david.dipole.resources.licenses_source
import gc.david.dipole.resources.licenses_website
import gc.david.dipole.ui.common.OnBack
import gc.david.dipole.ui.theme.LocalAppColors
import gc.david.dipole.ui.theme.LocalBoardColors
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The libraries Dipole is built with and their licenses, opened from the About screen. A tap on one
 * shows its license. [libraries] is null until the list has loaded.
 */
@Composable
fun LicensesScreen(libraries: Libs?, onBack: () -> Unit) {
    OnBack(onBack)
    val colors = LocalAppColors.current
    val projects = remember(libraries) { libraries?.oncePerProject() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.widthIn(max = 592.dp).fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(painterResource(Res.drawable.ic_arrow_back), stringResource(Res.string.back), tint = colors.text)
            }
            Text(
                stringResource(Res.string.licenses),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        LibrariesContainer(
            libraries = projects,
            modifier = Modifier.widthIn(max = 592.dp).fillMaxSize(),
            contentPadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues(),
            variant = LibrariesVariant.Refined,
            detailMode = LibraryDetailMode.Sheet,
            colors = LibraryDefaults.libraryColors(libraryBackgroundColor = colors.background),
            variantColors = licensesColors(),
            actionLabels = LibraryActionBadges(
                source = stringResource(Res.string.licenses_source),
                website = stringResource(Res.string.licenses_website),
                viewLicense = stringResource(Res.string.licenses_license),
            ),
        )
    }
}

/** The list's colours from the app's theme; on its own it would follow the system's dark mode. */
@Composable
private fun licensesColors(): VariantColors {
    val colors = LocalAppColors.current
    return LibraryDefaults.m3VariantColors(
        rowBackground = Color.Transparent,
        rowOnBackground = colors.text,
        rowSubtleContent = colors.secondaryText,
        actionFilledContainer = LocalBoardColors.current.darkSquare,
        actionFilledContent = Color.White,
        actionOutlineBorder = colors.outline,
        actionOutlineContent = colors.text,
        sheetSurface = colors.background,
        sheetSurfaceVariant = colors.text.copy(alpha = 0.07f),
        sheetDragHandle = colors.outline,
        licenseHueResolver = remember(colors) { LicenseHueResolver { colors.hint } },
    )
}

/** Lists a project once, however many of its modules the app uses. */
internal fun Libs.oncePerProject(): Libs =
    copy(libraries = libraries.distinctBy { Triple(it.name, it.developers, it.licenses) })
