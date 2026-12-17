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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gc.david.dipole.resources.Res
import gc.david.dipole.resources.about_github
import gc.david.dipole.resources.about_hello
import gc.david.dipole.resources.about_hello_title
import gc.david.dipole.resources.about_privacy
import gc.david.dipole.resources.about_store
import gc.david.dipole.resources.about_translations
import gc.david.dipole.resources.about_translations_title
import gc.david.dipole.resources.about_whats_new
import gc.david.dipole.resources.about_whats_new_items
import gc.david.dipole.resources.emoji_grin
import gc.david.dipole.resources.emoji_wave
import gc.david.dipole.resources.ic_code
import gc.david.dipole.resources.ic_document
import gc.david.dipole.resources.ic_mail
import gc.david.dipole.resources.ic_shield
import gc.david.dipole.resources.ic_star
import gc.david.dipole.resources.licenses
import gc.david.dipole.review.StoreLinks
import gc.david.dipole.sound.GameSound
import gc.david.dipole.sound.playSound
import gc.david.dipole.ui.common.CONTACT_EMAIL
import gc.david.dipole.ui.common.ConfettiOverlay
import gc.david.dipole.ui.common.DIPOLE_IN_STORES
import gc.david.dipole.ui.common.GITHUB_PROFILE_URL
import gc.david.dipole.ui.common.OnBack
import gc.david.dipole.ui.common.PRIVACY_POLICY_URL
import gc.david.dipole.ui.common.writeEmail
import gc.david.dipole.ui.theme.BlackChecker
import gc.david.dipole.ui.theme.LocalAppColors
import gc.david.dipole.ui.theme.LocalBoardColors
import gc.david.dipole.ui.theme.WhiteChecker
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * About the app and its developer, opened from the settings menu. Mark Steere's credits are on the
 * rules screen. [storePage] is the link to the app's store page, or null to leave it out.
 */
@Composable
fun AboutScreen(
    version: String,
    soundOn: Boolean,
    onBack: () -> Unit,
    onLicensesClick: () -> Unit,
    storePage: String? = remember { StoreLinks.storePageUrl(DIPOLE_IN_STORES) },
) {
    OnBack(onBack)
    val uriHandler = LocalUriHandler.current
    var taps by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AboutHeader(version, taps, onCheckerClick = { taps++ }, onBack = onBack)

            Column(
                modifier = Modifier
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                        )
                    )
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Greetings()
                WhatsNew()
                Links(
                    listOfNotNull(
                        Link(Res.drawable.ic_code, Res.string.about_github) {
                            uriHandler.openUri(
                                GITHUB_PROFILE_URL
                            )
                        },
                        storePage?.let {
                            Link(
                                Res.drawable.ic_star,
                                Res.string.about_store
                            ) { uriHandler.openUri(it) }
                        },
                        Link(Res.drawable.ic_document, Res.string.licenses, onLicensesClick),
                        Link(Res.drawable.ic_shield, Res.string.about_privacy) {
                            uriHandler.openUri(
                                PRIVACY_POLICY_URL
                            )
                        },
                    ),
                )
                Translations(onClick = { uriHandler.writeEmail(CONTACT_EMAIL) })
            }
        }

        StatusBarFade()
        ConfettiOverlay(
            celebration = taps,
            celebrating = taps > 0,
            onStart = { if (soundOn) playSound(GameSound.Win) },
        )
    }
}

/** Keeps the clock and the other system icons readable over whatever scrolls behind them. */
@Composable
private fun StatusBarFade() {
    val background = LocalAppColors.current.background
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.safeDrawing)
            .background(
                Brush.verticalGradient(
                    0.6f to background.copy(alpha = 0.85f),
                    1f to Color.Transparent
                )
            ),
    )
}

/** The developer's note, as a speech bubble from a checker with their initial. */
@Composable
private fun Greetings() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(WhiteChecker, CircleShape)
                .border(3.dp, Color.Gray, CircleShape)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text("D", color = BlackChecker, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Card(Modifier.weight(1f), shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Heading(stringResource(Res.string.about_hello_title))
                Emoji(Res.drawable.emoji_wave)
                Emoji(Res.drawable.emoji_grin)
            }
            Body(stringResource(Res.string.about_hello))
        }
    }
}

/**
 * An emoji as an image, from Google's Noto Emoji (Apache License 2.0). As text, the web app would
 * download an emoji font from Google, and Dipole doesn't contact other servers.
 */
@Composable
private fun Emoji(image: DrawableResource) {
    Image(painterResource(image), contentDescription = null, modifier = Modifier.size(20.dp))
}

@Composable
private fun WhatsNew() {
    Card(Modifier.fillMaxWidth()) {
        Heading(stringResource(Res.string.about_whats_new))
        stringArrayResource(Res.array.about_whats_new_items).forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.padding(top = 6.dp).size(10.dp).background(Amber, CircleShape))
                Body(item)
            }
        }
    }
}

private class Link(val icon: DrawableResource, val label: StringResource, val onClick: () -> Unit)

/** The links as tiles, two to a row; an odd one at the end takes the whole row. */
@Composable
private fun Links(links: List<Link>) {
    links.chunked(2).forEach { row ->
        Row(
            Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            row.forEach { link ->
                Card(Modifier.weight(1f).fillMaxHeight(), onClick = link.onClick) {
                    RoundIcon(link.icon)
                    Text(
                        stringResource(link.label),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = LocalAppColors.current.text,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/** Shows the email address only once tapped, to copy on devices without an email app. */
@Composable
private fun Translations(onClick: () -> Unit) {
    var addressShown by remember { mutableStateOf(false) }

    Card(
        Modifier.fillMaxWidth(),
        onClick = {
            addressShown = true
            onClick()
        },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIcon(Res.drawable.ic_mail)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Heading(stringResource(Res.string.about_translations_title))
                if (addressShown) {
                    SelectionContainer {
                        Text(CONTACT_EMAIL, fontSize = 14.sp, color = LocalAppColors.current.hint)
                    }
                } else {
                    Body(stringResource(Res.string.about_translations))
                }
            }
        }
    }
}

@Composable
private fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(LocalAppColors.current.text.copy(alpha = 0.07f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun Heading(text: String) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = LocalAppColors.current.text)
}

@Composable
private fun Body(text: String) {
    Text(text, fontSize = 15.sp, lineHeight = 22.sp, color = LocalAppColors.current.secondaryText)
}

@Composable
private fun RoundIcon(icon: DrawableResource) {
    Box(
        modifier = Modifier.size(40.dp)
            .background(LocalBoardColors.current.darkSquare, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}
