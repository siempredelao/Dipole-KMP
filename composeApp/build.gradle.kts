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

import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.regex.Pattern

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.aboutLibraries)
}

kotlin {
    android {
        namespace = "gc.david.dipole.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        // Needed for Compose Multiplatform resources (the translated strings).
        androidResources {
            enable = true
        }
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core)
            implementation(projects.review)
            implementation(projects.achievements)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.navigation.compose)
            implementation(libs.navigationevent.compose)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.aboutlibraries.compose.m3)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.koin.test)
            implementation(libs.multiplatform.settings.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

dependencies {
    // Renders @Preview composables in Android Studio.
    androidRuntimeClasspath(libs.compose.ui.tooling)
}

compose.resources {
    packageOfResClass = "gc.david.dipole.resources"
}

// The libraries on the licenses screen. After adding or removing a dependency, update the list with
// ./gradlew :composeApp:exportLibraryDefinitions and commit it.
aboutLibraries {
    collect {
        // What the plugin can't see here: the dependencies only androidApp has, and bundled artwork.
        configPath = file("aboutlibraries")
        includePlatform = false
    }
    library {
        mergePlatformArtifacts = true
        exclusionPatterns.addAll(
            // Development tools, which aren't part of the app.
            Pattern.compile("""org\.jetbrains\.compose\.hot-reload:.*"""),
            Pattern.compile(""".*:ui-tooling(-data)?"""),
            // Their names depend on the computer that makes the list.
            Pattern.compile("""org\.jetbrains\.compose\.desktop:desktop-jvm-.*"""),
            Pattern.compile("""org\.jetbrains\.skiko:skiko-awt-runtime-.*"""),
        )
    }
    export {
        outputFile = file("src/commonMain/composeResources/files/aboutlibraries.json")
        // Without versions, the list only changes when a library is added or removed.
        excludeFields.addAll("Library.artifactVersion", "funding")
        prettyPrint = true
    }
}

compose.desktop {
    application {
        mainClass = "gc.david.dipole.MainKt"
        // Read by AppVersion.jvm.kt.
        jvmArgs += "-Ddipole.version=${libs.versions.android.versionName.get()}"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Dipole"
            // The installers need MAJOR.MINOR.BUILD, so the app's "1.1" becomes "1.1.0", and "1.2.1" stays as it is.
            packageVersion = libs.versions.android.versionName.get().let { if (it.count { c -> c == '.' } == 1) "$it.0" else it }
            macOS { iconFile.set(project.file("icons/icon.icns")) }
            windows { iconFile.set(project.file("icons/icon.ico")) }
            linux { iconFile.set(project.file("icons/icon.png")) }
        }
    }
}

// Renders the Google Play screenshots from the real screens, in every language, for phones and
// tablets: ./gradlew :composeApp:storeScreenshots writes them to composeApp/build/store-screenshots.
// The code is in jvmTest (screenshots/StoreScreenshots.kt) so it stays out of the app.
tasks.register<JavaExec>("storeScreenshots") {
    description = "Renders the Google Play screenshots for every language."
    val jvmTest = kotlin.jvm().compilations.getByName("test")
    dependsOn(jvmTest.compileAllTaskName)
    classpath(jvmTest.output.allOutputs, jvmTest.runtimeDependencyFiles ?: files())
    mainClass = "gc.david.dipole.screenshots.StoreScreenshotsKt"
    args(layout.buildDirectory.dir("store-screenshots").get().asFile.path)
}

// Records the gameplay video from the real game, in jvmTest (video/GameplayVideo.kt), with ffmpeg:
// ./gradlew :composeApp:gameplayVideo writes it to composeApp/build/gameplay-video, in every language it
// has. Add -Planguage=es-ES to record only one.
tasks.register<JavaExec>("gameplayVideo") {
    description = "Records the gameplay video for the stores."
    val jvmTest = kotlin.jvm().compilations.getByName("test")
    dependsOn(jvmTest.compileAllTaskName)
    classpath(jvmTest.output.allOutputs, jvmTest.runtimeDependencyFiles ?: files())
    mainClass = "gc.david.dipole.video.GameplayVideoKt"
    args(
        layout.buildDirectory.dir("gameplay-video").get().asFile.path,
        rootProject.file("androidApp/src/main/play/listings/en-US/graphics/icon/icon.png").path,
    )
    providers.gradleProperty("language").orNull?.let { args(it) }
}

// Puts the version in the web page, where AppVersion.wasmJs.kt reads it.
tasks.named<ProcessResources>("wasmJsProcessResources") {
    val version = libs.versions.android.versionName.get()
    inputs.property("version", version)
    filesMatching("index.html") { expand("version" to version) }
}
