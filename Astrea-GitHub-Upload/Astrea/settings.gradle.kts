pluginManagement {
    repositories {
        // Resolve common transitive plugin dependencies from Maven Central first.
        // Polyfrost's repository can serve plugin metadata while missing some JARs.
        mavenCentral()
        maven("https://repo.polyfrost.cc/releases/")
        gradlePluginPortal()
        maven("https://oss.sonatype.org/content/repositories/snapshots")
        maven("https://maven.architectury.dev/")
        maven("https://maven.fabricmc.net")
        maven("https://maven.minecraftforge.net/")
        maven("https://repo.sk1er.club/repository/maven-public/")
        maven("https://repo.sk1er.club/repository/maven-releases/")
        maven("https://repo.essential.gg/repository/maven-public/")
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "gg.essential.loom") {
                useModule("gg.essential:architectury-loom:${requested.version}")
            }
        }
    }
}

rootProject.name = "astrea"
