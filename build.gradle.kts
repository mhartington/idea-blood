import org.jetbrains.changelog.Changelog
import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform") version "2.20.1"
    id("org.jetbrains.changelog") version "2.5.0"
}

group = "dev.mhartington"
// `version` is in gradle.properties, where the release workflow raises it.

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
        pluginVerifier()
        zipSigner()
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
        // This version's section of CHANGELOG.md.
        changeNotes = version.map {
            changelog.renderItem(changelog.get(it).withHeader(false).withEmptySections(false), Changelog.OutputType.HTML)
        }
        ideaVersion {
            sinceBuild = "253"
            untilBuild = provider { null }
        }
    }
    pluginVerification {
        ides {
            // The oldest supported IDE and the newest release.
            create(IntelliJPlatformType.IntellijIdea, "2025.3.6.4")
            create(IntelliJPlatformType.IntellijIdea, "2026.3.2")
            // -PverifyIde="/path/to/IntelliJ IDEA.app" adds an installed one, such as an EAP.
            providers.gradleProperty("verifyIde").orNull?.let { local(file(it)) }
        }
    }
    // Without these variables `signPlugin` is skipped. See "Releasing" in README.md.
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }
    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }
}

changelog {
    repositoryUrl = "https://github.com/mhartington/idea-blood"
    groups.empty()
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
