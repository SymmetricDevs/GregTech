import utils.*

plugins {
    id("java")
    id("java-library")
    id("base")
    id("com.palantir.git-version") apply false
    id("com.github.johnrengelman.shadow") apply false
}

if (project.file(".git/HEAD").isFile() || project.file(".git").isFile()) {
    apply(plugin = "com.palantir.git-version")
}

java {
    toolchain {
        if (project.enableModernJavaSyntax) {
            languageVersion.set(JavaLanguageVersion.of(17))
        } else {
            languageVersion.set(JavaLanguageVersion.of(8))
        }
        // Azul covers the most platforms for Java 8+ toolchains, crucially including MacOS arm64
        vendor.set(JvmVendorSpec.AZUL)
    }
    if (!project.noPublishedSources) {
        withSourcesJar()
    }
}

tasks.withType(JavaCompile::class.java).configureEach {
    options.encoding = "UTF-8"

    if (project.enableModernJavaSyntax) {
        if (name in arrayOf("compileMcLauncherJava", "compilePatchedMcJava")) {
            return@configureEach
        }

        sourceCompatibility = "17"
        options.release.set(8)

        javaCompiler.set(javaToolchains.compilerFor {
            languageVersion.set(JavaLanguageVersion.of(17))
            vendor.set(JvmVendorSpec.AZUL)
        })
    }
}

if (project.modVersion.isBlank()) {
    try {
        val gitVersion = extra["gitVersion"] as groovy.lang.Closure<*>
        project.modVersion = gitVersion() as String
    } catch (_: Exception) {
        logger.warn(
                "Mod version could not be determined! Property 'modVersion' is not set, and either git is not installed or no git tags exist.\n" +
                        "Either specify a mod version in 'gradle.properties', or create at least one tag in git for this project."
        )
        project.modVersion = "NO-GIT-TAG-SET"
    }
}

version = if (project.includeMCVersionJar) {
    "${project.minecraftVersion}-${modVersion}"
} else {
    modVersion
}

group = project.modGroup

base {
    archivesName.set(project.modArchivesBaseName)
}
