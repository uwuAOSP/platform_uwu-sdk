/*
 * SPDX-FileCopyrightText: UwUniverse
 * SPDX-License-Identifier: Apache-2.0
 */

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven {
            url = uri("../../prebuilts/sdk/current/extras/material-design-x")
            content { includeGroup("com.google.android.material") }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "uwuComponentGallery"

include(":uwuCompose")

project(":uwuCompose").projectDir = file("../uwuCompose")
