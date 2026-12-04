package com.eterocell.gradle.android

import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.create

class AndroidAbiContractPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        // Fail at configuration time rather than when a later, unrelated read resolves the value.
        val rawAbis =
            providers.gradleProperty(RHYTHHAUS_ANDROID_ABIS_PROPERTY).orNull
                ?: throw GradleException(
                    "Missing required Gradle property '$RHYTHHAUS_ANDROID_ABIS_PROPERTY'; " +
                        "expected '${APPROVED_RHYTHHAUS_ANDROID_ABIS.joinToString(",")}'.",
                )
        val abis = parseRhythHausAndroidAbis(rawAbis)
        val splitApkEnabled =
            isRhythHausSplitApkEnabled(
                providers.gradleProperty(RHYTHHAUS_ANDROID_SPLIT_APK_PROPERTY).orNull,
            )

        val extension = extensions.create<RhythHausAndroidAbiContractExtension>(
            "rhythHausAndroidAbiContract",
        )
        extension.abis.convention(abis)
        extension.splitApkEnabled.convention(splitApkEnabled)
        extension.abis.finalizeValueOnRead()
        extension.splitApkEnabled.finalizeValueOnRead()
    }
}
