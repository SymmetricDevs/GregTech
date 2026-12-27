import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import com.gtnewhorizons.retrofuturagradle.mcp.ReobfuscatedJar
import utils.*

plugins {
    id("java")
    id("java-library")
    id("base")
    id("com.github.johnrengelman.shadow")
    id("com.gtnewhorizons.retrofuturagradle")
}

val manifestAttribute = getManifestAttributes()

if (project.usesShadowedDependencies) {
    tasks.named("shadowJar", ShadowJar::class).configure {
        archiveClassifier.set("dev")
        manifest {
            attributes(manifestAttribute)
        }
        if (project.minimizeShadowedDependencies) {
            minimize()
        }
        configurations.add(project.configurations.named("shadowImplementation").get())
        configurations.add(project.configurations.named("shadowCompile").get())
        if (project.relocateShadowedDependencies) {
            relocationPrefix = "$modGroup.shadow"
            enableAutoRelocation = true
        }
    }

    configurations {
        named("runtimeElements").get().outgoing.artifacts.clear()
        named("apiElements").get().outgoing.artifacts.clear()
        named("runtimeElements").get().outgoing.artifact(tasks.named("shadowJar", ShadowJar::class.java))
        named("apiElements").get().outgoing.artifact(tasks.named("shadowJar", ShadowJar::class.java))
    }

    tasks.named("jar", Jar::class.java) {
        enabled = false
        finalizedBy(tasks.named("shadowJar").get())
    }

    tasks.named("reobfJar", ReobfuscatedJar::class.java) {
        inputJar.set(tasks.named("shadowJar", ShadowJar::class.java).flatMap { it.archiveFile })
    }

    val javaComponent = project.components.findByName("java") as AdhocComponentWithVariants
    javaComponent.withVariantsFromConfiguration(configurations.named("shadowRuntimeElements").get()) {
        skip()
    }

    for (runTask in arrayOf("runClient", "runServer")) {
        tasks.named(runTask).configure {
            dependsOn("shadowJar")
        }
    }
}

fun getManifestAttributes(): Map<String, Any> {
    val attributes = HashMap<String, Any>()
    if (project.coreModClass.isNotBlank()) {
        attributes["FMLCorePlugin"] = "${project.modGroup}.${project.coreModClass}"
    }
    if (!project.containsMixinsAndOrCoreModOnly && (project.usesMixins || project.coreModClass.isNotBlank())) {
        attributes["FMLCorePluginContainsFMLMod"] = true
    }
    if (project.accessTransformersFile.isNotBlank()) {
        attributes["FMLAT"] = project.accessTransformersFile
    }

    if (project.usesMixins) {
        attributes["ForceLoadAsMod"] = !project.containsMixinsAndOrCoreModOnly
    }
    return attributes
}
