import org.jetbrains.changelog.Changelog

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.3.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
    id("org.jetbrains.changelog") version "2.5.0"
}

group = "com.rasmusp"
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Compiles against IntelliJ IDEA (platformVersion in gradle.properties), or against an installed
        // IDE with -PlocalIde=/path/to/IDE.app. The plugin only uses platform APIs plus the bundled
        // Terminal plugin, so it loads in WebStorm, PhpStorm, Rider etc. of the same version.
        val localIde = providers.gradleProperty("localIde").orNull
        if (localIde != null) local(localIde) else intellijIdea(providers.gradleProperty("platformVersion"))
        bundledPlugin("org.jetbrains.plugins.terminal")
    }
}

kotlin {
    // 2026.2 IDEs run on Java 25.
    jvmToolchain(25)
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "262"
            untilBuild = provider { null }
        }
        // "What's New" on the Marketplace: this version's section of CHANGELOG.md, or Unreleased.
        changeNotes = providers.gradleProperty("pluginVersion").map { pluginVersion ->
            with(changelog) {
                renderItem(
                    (getOrNull(pluginVersion) ?: getUnreleased())
                        .withHeader(false)
                        .withEmptySections(false),
                    Changelog.OutputType.HTML,
                )
            }
        }
    }
    buildSearchableOptions = false

    publishing {
        // Never commit the token. Locally: jetbrainsMarketplaceToken in ~/.gradle/gradle.properties.
        // In GitHub Actions: the PUBLISH_TOKEN repository secret, passed in as an env variable.
        token = providers.gradleProperty("jetbrainsMarketplaceToken")
            .orElse(providers.environmentVariable("PUBLISH_TOKEN"))
    }
}

changelog {
    // Before tagging a release, `./gradlew patchChangelog` turns [Unreleased] into a dated section.
    repositoryUrl = "https://github.com/djrasmusp/terminal-tab-highlighter"
}
