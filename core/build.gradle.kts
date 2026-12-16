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

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The game without any UI: rules, computer player, saves, tutorial pages, confetti physics and
// sounds. No Compose here, so the UI can depend on this module but never the other way round.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

kotlin {
    android {
        namespace = "gc.david.dipole.core"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.datetime)
            api(libs.multiplatform.settings)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.multiplatform.settings.test)
        }
    }
}

// Plays two difficulty levels against each other, to check that one is really stronger:
// ./gradlew :core:engineMatch -Pfirst=Hard -Psecond=Medium -Pgames=40 -PtimeScale=1
// The code is in jvmTest (strength/EngineMatch.kt) so it stays out of the app.
tasks.register<JavaExec>("engineMatch") {
    description = "Plays two difficulty levels against each other."
    val jvmTest = kotlin.jvm().compilations.getByName("test")
    dependsOn(jvmTest.compileAllTaskName)
    classpath(jvmTest.output.allOutputs, jvmTest.runtimeDependencyFiles ?: files())
    mainClass = "gc.david.dipole.strength.EngineMatchKt"
    args(
        providers.gradleProperty("first").getOrElse("Hard"),
        providers.gradleProperty("second").getOrElse("Medium"),
        providers.gradleProperty("games").getOrElse("40"),
        providers.gradleProperty("timeScale").getOrElse("1"),
    )
}
