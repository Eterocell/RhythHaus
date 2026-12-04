import com.eterocell.gradle.architecture.ArchitectureCheckPlugin
import java.util.Properties
import org.gradle.api.tasks.testing.Test

plugins {
    id("build-logic.root-project.base")
    id("build-logic.spotless")
    id("build-logic.detekt")
}

apply<ArchitectureCheckPlugin>()

val architectureCheck = tasks.named("architectureCheck")
val qualityCheck =
    tasks.register("qualityCheck") {
        group = "verification"
        description = "Runs the repository quality checks."
        dependsOn(architectureCheck)
    }

tasks.named("check") {
    dependsOn(architectureCheck)
}

allprojects {
    qualityCheck.configure {
        // Tolerant providers: a project without the Detekt/Spotless conventions
        // must not break
        // task realization for the whole build.
        dependsOn(tasks.matching { it.name == "detekt" })
        dependsOn(tasks.matching { it.name == "spotlessCheck" })
    }
}

private val isMacOs: Boolean =
    System.getProperty("os.name").orEmpty().startsWith("Mac", ignoreCase = true)

subprojects {
    tasks.withType<Test>().configureEach {
        if (isMacOs && System.getProperty("skiko.renderApi") == null) {
            systemProperty("skiko.renderApi", "SOFTWARE")
        }
    }
}

// The committed gradle/wrapper/gradle-wrapper.properties is the single source
// of truth: this task
// reuses its version and checksum instead of pinning a second, drifting copy or
// hitting the network
// during configuration.
val wrapperPropertiesFile =
    rootProject.file("gradle/wrapper/gradle-wrapper.properties")

tasks.named<Wrapper>("wrapper") {
    distributionType = Wrapper.DistributionType.ALL
    if (wrapperPropertiesFile.isFile) {
        val committed =
            Properties().apply {
                wrapperPropertiesFile.inputStream().use(::load)
            }
        committed.getProperty("distributionUrl")?.let { url ->
            distributionUrl = url
            gradleVersion =
                url.substringAfter("gradle-", "").substringBefore("-")
        }
        committed.getProperty("distributionSha256Sum")?.let {
            distributionSha256Sum = it
        }
    }
}
