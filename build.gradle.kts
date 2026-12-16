plugins {
    id("org.jetbrains.kotlin.jvm") version "2.3.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "com.rasmusp"
version = "0.2.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Compiled against the locally installed WebStorm 2026.2 (override with -PlocalIde=/path/to/IDE.app).
        // The plugin only uses platform APIs plus the bundled Terminal plugin, so it also loads in
        // PhpStorm, Rider, IntelliJ IDEA etc. of the same version.
        local(providers.gradleProperty("localIde").getOrElse("/Applications/WebStorm.app"))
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
    }
    buildSearchableOptions = false
}
