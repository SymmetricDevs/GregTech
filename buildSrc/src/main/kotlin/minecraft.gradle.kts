import com.gtnewhorizons.retrofuturagradle.mcp.DeobfuscateTask
import com.gtnewhorizons.retrofuturagradle.mcp.InjectTagsTask
import com.gtnewhorizons.retrofuturagradle.minecraft.RunMinecraftTask
import extensions.ModExtension
import gradle.kotlin.dsl.accessors._79009060e9cfa46887e56c6188fc230e.annotationProcessor
import gradle.kotlin.dsl.accessors._79009060e9cfa46887e56c6188fc230e.api
import gradle.kotlin.dsl.accessors._79009060e9cfa46887e56c6188fc230e.implementation
import utils.*

plugins {
    id("java")
    id("java-library")
    id("base")
    id("com.gtnewhorizons.retrofuturagradle")
    id("org.jetbrains.gradle.plugin.idea-ext")
}

if (project.accessTransformersFile.isNotBlank()) {
    for (atFile in project.accessTransformersFile.split(",")) {
        val targetFile = "src/main/resources/${atFile.trim()}"
        tasks.named("deobfuscateMergedJarToSrg", DeobfuscateTask::class.java) {
            accessTransformerFiles.from(targetFile)
        }
        tasks.named("srgifyBinpatchedJar", DeobfuscateTask::class.java) {
            accessTransformerFiles.from(targetFile)
        }
    }
}

minecraft {
    mcVersion = project.minecraftVersion
    username = project.developmentEnvironmentUserName
    useDependencyAccessTransformers = true

    if (project.gradleTokenModId.isNotBlank()) {
        injectedTags.put(project.gradleTokenModId, project.modId)
    }
    if (project.gradleTokenModName.isNotBlank()) {
        injectedTags.put(project.gradleTokenModName, project.modName)
    }
    if (project.gradleTokenVersion.isNotBlank()) {
        injectedTags.put(project.gradleTokenVersion, project.modVersion)
    }

    extraRunJvmArguments.add("-ea:${project.modGroup}")

    extraRunJvmArguments.add("-Dterminal.jline=true")
    if (project.usesMixins) {
        extraRunJvmArguments.addAll(arrayListOf(
                "-Dmixin.hotSwap=true",
                "-Dmixin.checks.interfaces=true",
                "-Dmixin.debug.export=true"
        ))
    }

    if (project.enableCoreModDebug) {
        extraRunJvmArguments.addAll(arrayListOf(
                "-Dlegacy.debugClassLoading=true",
                "-Dlegacy.debugClassLoadingFiner=true",
                "-Dlegacy.debugClassLoadingSave=true"
        ))
    }

    if (project.additionalJavaArguments.isNotBlank()) {
        extraRunJvmArguments.addAll(additionalJavaArguments.split(';'))
    }

    if (project.enableJava17RunTasks) {
        lwjgl3Version = "3.3.2"
    }
}

if (project.coreModClass.isNotBlank()) {
    for (runTask in arrayOf("runClient", "runServer")) {
        tasks.named(runTask, RunMinecraftTask::class.java).configure {
            extraJvmArgs.add("-Dfml.coreMods.load=${project.modGroup}.${project.coreModClass}")
        }
    }
}

if (project.generateGradleTokenClass.isNotBlank()) {
    tasks.named("injectTags", InjectTagsTask::class.java) {
        outputClassName.set(project.generateGradleTokenClass)
    }
}

tasks.named("processIdeaSettings").configure {
    dependsOn("injectTags")
}

if (project.separateRunDirectories) {
    tasks.runClient {
        workingDir = file("run/client")
    }

    tasks.runServer {
        workingDir = file("run/server")
    }
}

dependencies {
    if (project.usesMixins) {
        val mixinProviderSpec = modUtils.enableMixins(project.mixinProviderSpec, project.mixinConfigRefmap) as String
        api(mixinProviderSpec) {
            isTransitive = false
        }
        annotationProcessor(mixinProviderSpec) {
            isTransitive = false
        }
    }

    if (project.enableModernJavaSyntax) {
        // Allow jdk.unsupported classes like sun.misc.Unsafe, workaround for JDK-8206937 and fixes Forge crashes in tests.
        patchedMinecraft("me.eigenraven.java8unsupported:java-8-unsupported-shim:1.0.0")
    }

    val mod = extensions.create("mod", ModExtension::class.java, dependencies) as ModExtension

    if (project.includeCommonDevEnvMods) {
        if (project.modId != "jei") {
            implementation("mezz.jei:jei_1.12.2:4.16.1.302")
        }
        if (project.modId != "theoneprobe") {
            //noinspection DependencyNotationArgument
            implementation(mod.of("curse.maven:top-245211:2667280")) // TOP 1.4.28
        }
    }
}
