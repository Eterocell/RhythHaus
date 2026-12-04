import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HasUnitTestBuilder
import com.eterocell.gradle.android.RhythHausAndroidAbiContractExtension
import com.eterocell.gradle.android.VerifyReleaseAabTask
import com.eterocell.gradle.android.VerifyReleaseApksTask
import com.eterocell.gradle.android.resolveAapt2
import com.eterocell.gradle.android.resolveApkAnalyzer
import com.eterocell.gradle.android.resolveApkSigner
import com.eterocell.gradle.android.shouldConfigureSplitApks
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.build.logic.android.application)
    id("build-logic.android.abi-contract")
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(projects.baselineprofile)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    testImplementation(libs.kotlin.testJunit)
}

val rhythHausVersionName =
    providers
        .gradleProperty("rhythhaus.versionName")
        .orElse(
            provider {
                throw GradleException(
                    "Missing required Gradle property 'rhythhaus.versionName'")
            })
val rhythHausVersionCodeRaw =
    providers
        .gradleProperty("rhythhaus.versionCode")
        .orElse(
            provider {
                throw GradleException(
                    "Missing required Gradle property 'rhythhaus.versionCode'")
            })
// Single validated provider: Android requires 1..2100000000, and packaging
// accepts a value outside it only to fail much later.
val rhythHausVersionCode =
    rhythHausVersionCodeRaw.map { raw ->
        val code = raw.toIntOrNull()
            ?: throw GradleException(
                "Gradle property 'rhythhaus.versionCode' must be an integer, was '$raw'")
        if (code !in 1..2_100_000_000) {
            throw GradleException(
                "Gradle property 'rhythhaus.versionCode' must be between 1 and 2100000000, was '$raw'")
        }
        code
    }
val androidAbiContract =
    extensions.getByType<RhythHausAndroidAbiContractExtension>()
val splitApksRequested =
    shouldConfigureSplitApks(
        androidAbiContract.splitApkEnabled.get(),
        gradle.startParameter.taskNames,
    )
val supportedAndroidAbis = androidAbiContract.abis.get()

android {
    namespace = "com.eterocell.rhythhaus"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.eterocell.rhythhaus"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        buildConfigField("boolean", "PROFILE_JOURNEYS", "false")
        versionCode = rhythHausVersionCode.get()
        versionName = rhythHausVersionName.get()
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    splits {
        abi {
            isEnable = splitApksRequested
            if (splitApksRequested) {
                reset()
                include(*supportedAndroidAbis.toTypedArray())
                isUniversalApk = true
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures { buildConfig = true }
}

baselineProfile {
    saveInSrc = true
    automaticGenerationDuringBuild = false
}

val androidExtension = extensions.getByType<ApplicationExtension>()
val androidComponents =
    extensions.getByType<ApplicationAndroidComponentsExtension>()

val profilingBuildTypes = setOf("nonMinifiedRelease", "benchmarkRelease")
androidComponents.finalizeDsl { extension ->
    profilingBuildTypes.forEach { name ->
        // Lenient: the baseline-profile plugin creates these build types, and
        // their registration order relative to finalizeDsl is not contractual.
        extension.buildTypes.maybeCreate(name).apply {
            signingConfig = extension.signingConfigs.getByName("debug")
            buildConfigField("boolean", "PROFILE_JOURNEYS", "true")
        }
    }
}
androidComponents.beforeVariants { variant ->
    if (variant.buildType !in profilingBuildTypes) {
        (variant as? HasUnitTestBuilder)?.enableUnitTest = true
    }
}
val androidSdkDirectory = androidComponents.sdkComponents.sdkDirectory
val resolvedAapt2 = androidSdkDirectory.map {
    resolveAapt2(it.asFile, androidExtension.buildToolsVersion)
}
val resolvedApkAnalyzer = androidSdkDirectory.map {
    resolveApkAnalyzer(it.asFile)
}
val resolvedApkSigner =
    androidSdkDirectory.map {
        resolveApkSigner(it.asFile, androidExtension.buildToolsVersion)
            ?: throw GradleException(
                "Android SDK apksigner is unavailable for Build-Tools " +
                    "${androidExtension.buildToolsVersion}; install a matching " +
                    "Android SDK Build-Tools package.")
    }

androidComponents.onVariants(
    androidComponents.selector().withBuildType("release")) { variant ->
        tasks.register<VerifyReleaseApksTask>("verifyReleaseApks") {
            apkDirectory.set(variant.artifacts.get(SingleArtifact.APK))
            builtArtifactsLoader.set(
                variant.artifacts.getBuiltArtifactsLoader())
            supportedAbis.set(androidAbiContract.abis)
            // Mirror the value applied to the `splits` block: for an
            // AAB-oriented invocation the split APKs and universal APK are
            // never produced, so the verifier must expect ordinary packaging.
            splitApkEnabled.set(splitApksRequested)
            expectedApplicationId.set("com.eterocell.rhythhaus")
            expectedVersionName.set(rhythHausVersionName)
            expectedVersionCode.set(rhythHausVersionCode)
            releaseSigningConfigured.set(
                androidExtension.buildTypes
                    .getByName("release")
                    .signingConfig != null)
            apkAnalyzerExecutable.set(layout.file(resolvedApkAnalyzer))
            apkSignerExecutable.set(layout.file(resolvedApkSigner))
            reportFile.set(
                layout.buildDirectory.file(
                    "reports/androidReleaseVerification/release-apks.txt"))
        }
        tasks.register<VerifyReleaseAabTask>("verifyReleaseAab") {
            aabFile.set(variant.artifacts.get(SingleArtifact.BUNDLE))
            expectedApplicationId.set("com.eterocell.rhythhaus")
            expectedVersionName.set(rhythHausVersionName)
            expectedVersionCode.set(rhythHausVersionCode)
            aapt2Executable.set(layout.file(resolvedAapt2))
            apkAnalyzerExecutable.set(layout.file(resolvedApkAnalyzer))
            reportFile.set(
                layout.buildDirectory.file(
                    "reports/androidReleaseVerification/release-aab.txt"))
        }
    }
