package com.eterocell.gradle.dsl

import java.util.Properties
import org.gradle.api.Project

private const val LOCAL_PROPERTIES_FILE = "local.properties"
private const val LOCAL_PROPERTIES_CACHE = "rhythhaus.localProperties"

/** Parsed once per build so configuration-time property lookups do no repeated I/O. */
val Project.localProperties: Properties
    get() {
        val root = rootProject
        val cache = root.extensions.extraProperties
        (cache.properties[LOCAL_PROPERTIES_CACHE] as? Properties)?.let { return it }
        return Properties()
            .apply {
                val file = root.file(LOCAL_PROPERTIES_FILE)
                if (file.isFile) file.inputStream().use(::load)
            }
            .also { cache.set(LOCAL_PROPERTIES_CACHE, it) }
    }

fun Project.sensitiveProperty(name: String): String =
    findSensitiveProperty(name) ?: error("Cannot find property $name in local.properties.")

fun Project.findSensitiveProperty(name: String): String? =
    localProperties.getProperty(name) ?: System.getenv(name)
