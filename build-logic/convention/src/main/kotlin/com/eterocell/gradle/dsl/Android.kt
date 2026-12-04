package com.eterocell.gradle.dsl

import org.gradle.api.Plugin
import org.gradle.api.Project

fun Project.withAndroidApplication(block: Plugin<in Any>.() -> Unit) =
    plugins.withId("com.android.application", block)
