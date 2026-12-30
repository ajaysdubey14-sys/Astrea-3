plugins {
    java
    id("gg.essential.loom") version "0.10.0.5"
    id("dev.architectury.architectury-pack200") version "0.1.3"
}

group = "com.astrea"
version = "0.2.1"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(8))
}

loom {
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
    }
}

repositories {
    // Forge's legacy 1.8.9 library repository can intermittently return 404/502
    // for dependencies that are still available from the canonical Maven hosts.
    maven("https://repo.maven.apache.org/maven2/")
    maven("https://libraries.minecraft.net/")
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")
}

tasks.jar {
    manifest.attributes(
        "FMLCorePlugin" to "com.astrea.coremod.AstreaCorePlugin",
        "FMLCorePluginContainsFMLMod" to "true"
    )
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("mcmod.info") {
        expand("version" to project.version)
    }
}
