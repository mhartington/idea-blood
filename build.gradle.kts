import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "dev.mhartington"
version = "0.1.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdea("2025.3.6.4")
        testFramework(TestFrameworkType.Platform)
    }
    testImplementation("junit:junit:4.13.2")
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        // Stay within the Kotlin stdlib bundled with the oldest supported IDE (2025.3).
        apiVersion = KotlinVersion.KOTLIN_2_2
        languageVersion = KotlinVersion.KOTLIN_2_2
    }
}

intellijPlatform {
    buildSearchableOptions = false
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "253"
            untilBuild = provider { null }
        }
    }
}

tasks.runIde {
    // Open the sample package instead of the welcome screen.
    args(layout.projectDirectory.dir("test-project").asFile.path)
    // Skip the trust prompt in this sandbox IDE; `blood lsp` only starts in trusted projects.
    systemProperty("idea.trust.all.projects", "true")
}

tasks.test {
    // Optional: point at a checkout of anomalyco/blood to lex every .blood file in it.
    environment("BLOOD_CORPUS", providers.environmentVariable("BLOOD_CORPUS").getOrElse(""))
}
