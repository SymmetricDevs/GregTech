import utils.*

plugins {
    id("java")
    id("java-library")
    id("base")
    id("shadow-addon") apply false
}

tasks.processResources {
    // this will ensure that this task is redone when the versions change.
    inputs.property("version", project.modVersion)
    inputs.property("mcversion", project.minecraftVersion)

    filesMatching("mcmod.info") {
        expand(
                "version" to modVersion,
                "mcversion" to minecraftVersion,
                "modid" to project.modId,
                "modname" to project.modName
        )
    }

    if (project.accessTransformersFile.isNotBlank()) {
        val ats = accessTransformersFile.split(',')
        ats.forEach {
            rename("(${it})", "META-INF/$1")
        }
    }
}

tasks.named("processResources").configure {
    dependsOn("generateAssets")
}

tasks.jar {
    manifest {
        attributes(getManifestAttributes())
    }

    from(provider {
        configurations.named("embed").get().map {
            if (it.isDirectory) it else zipTree(it)
        }
    })

    if (project.useSrcApiPath && project.apiPackage.isNotBlank()) {
        from(sourceSets.named("api").get().output)
        dependsOn(tasks.named("apiClasses").get())

        include("${project.modGroupPath}/**")
        include("assets/**")
        include("mcmod.info")
        include("pack.mcmeta")
        if (project.accessTransformersFile.isNotBlank()) {
            include("META-INF/${project.accessTransformersFile}")
        }
    }
}

if (project.usesShadowedDependencies) {
    apply(plugin = "shadow-addon")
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

tasks.register("generateAssets") {
    group = "GT Buildscript"
    description = "Generates a pack.mcmeta, mcmod.info, or mixins.{modid}.json if needed"

    doLast {
        val packMcmetaFile = file("src/main/resources/pack.mcmeta")
        if (!packMcmetaFile.exists()) {
            packMcmetaFile.writeText(
                """
                {
                  "pack": {
                    "pack_format": 6,
                    "description": "${project.modName} Resource Pack"
                  }
                }
                """.trimIndent()
            )
        }

        val mcmodInfoFile = file("src/main/resources/mcmod.info")
        if (!mcmodInfoFile.exists()) {
            mcmodInfoFile.writeText(
                $$"""
                [{
                    "modid": "${modid}",
                    "name": "${modname}",
                    "description": "An example mod for Minecraft 1.12.2 with Forge",
                    "version": "${version}",
                    "mcversion": "${mcversion}",
                    "url": "",
                    "updateUrl": "",
                    "authorList": [],
                    "credits": "",
                    "logoFile": "",
                    "screenshots": [],
                    "dependencies": []
                }]
                """.trimIndent()
            )
        }

        if (project.usesMixins && project.generateMixinConfig) {
            val mixinConfigFile = file("src/main/resources/mixins.${modId}.json")
            if (!mixinConfigFile.exists()) {
                mixinConfigFile.writeText(
                    """
                    {
                      "package": "${project.modGroup}.${project.mixinsPackage}",
                      "refmap": "${project.mixinConfigRefmap}",
                      "target": "@env(DEFAULT)",
                      "minVersion": "0.8",
                      "compatibilityLevel": "JAVA_8",
                      "mixins": [],
                      "client": [],
                      "server": []
                    }
                    """.trimIndent()
                )
            }
        }
    }
}

tasks.register("apiJar", Jar::class.java) {
    description = ""
    archiveClassifier.set("api")
    if (useSrcApiPath) {
        from(sourceSets.named("api").get().java) {
            include("${project.modGroupPath}/${project.apiPackagePath}/**")
        }
        from(sourceSets.named("api").get().output) {
            include("${project.modGroupPath}/${project.apiPackagePath}/**")
        }
    } else {
        from(sourceSets.named("main").get().java) {
            include("${project.modGroupPath}/${project.apiPackagePath}/**")
        }

        from(sourceSets.named("main").get().output) {
            include("${project.modGroupPath}/${project.apiPackagePath}/**")
        }
    }
}
