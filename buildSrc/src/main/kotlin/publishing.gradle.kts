import com.modrinth.minotaur.dependencies.ModDependency
import com.modrinth.minotaur.dependencies.VersionDependency
import net.darkhax.curseforgegradle.TaskPublishCurseForge
import net.darkhax.curseforgegradle.UploadArtifact
import utils.apiPackage
import utils.curseForgeProjectId
import utils.curseForgeRelations
import utils.customMavenPublishUrl
import utils.deploymentDebug
import utils.generateDefaultChangelog
import utils.mavenArtifactGroup
import utils.minecraftVersion
import utils.modArchivesBaseName
import utils.modName
import utils.modVersion
import utils.modrinthProjectId
import utils.modrinthRelations
import utils.noPublishedSources
import utils.releaseType
import utils.usesShadowedDependencies
import utils.versionDisplayFormat

plugins {
    id("java")
    id("java-library")
    id("base")
    id("maven-publish")
    id("net.darkhax.curseforgegradle")
    id("com.modrinth.minotaur")
}

val modrinthApiKey = providers.environmentVariable("MODRINTH_API_KEY")
val cfApiKey = providers.environmentVariable("CURSEFORGE_API_KEY")
val isCIEnv = providers.environmentVariable("CI").getOrElse("false").toBoolean()

if (isCIEnv || project.deploymentDebug) {
    artifacts {
        if (!project.noPublishedSources) {
            archives(tasks.named("sourcesJar").get())
        }
        if (project.apiPackage.isNotBlank()) {
            archives(tasks.named("apiJar").get())
        }
    }
}

tasks.register("generateChangelog") {
    group = "GT Buildscript"
    description = "Generate a default changelog of all commits since the last tagged git commit"
    onlyIf {
        project.generateDefaultChangelog
    }
    doLast {
        val lastTag = getLastTag()
        var changelog = runShell(
                buildList {
                    addAll(listOf("git", "log", "--date=format:%d %b %Y", "--pretty=%s - **%an** (%ad)", "$lastTag..HEAD"))
                    (sourceSets.main.get().java.srcDirs +
                            sourceSets.main.get().resources.srcDirs)
                            .forEach {
                                add("--")
                                add(it.absolutePath)
                            }
                }.toTypedArray()
        )

        if (changelog.isNotBlank()) {
            changelog = "Changes since $lastTag:\n" + changelog.replace(Regex("\n"), "\n* ").let { "* $it" }
        }
        val f = file("build/changelog.md")
        if (changelog.isBlank()) {
            changelog = "There have been no changes."
        }

        f.writeText(changelog, Charsets.UTF_8)
        if (modrinthApiKey.isPresent || project.deploymentDebug) {
            modrinth.changelog.set(changelog)
        }
    }
}

if (cfApiKey.isPresent || project.deploymentDebug) {
    tasks.register("publishToCurseForge", TaskPublishCurseForge::class.java) {
        group = "publishing"
        description = "Publish the mod to CurseForge"
        disableVersionDetection()
        debugMode = project.deploymentDebug
        apiToken = cfApiKey.getOrElse("debug_token")

        dependsOn(tasks.build.get(), tasks.named("generateChangelog").get())

        doFirst {
            val mainFile = upload(project.curseForgeProjectId, tasks.named("reobfJar").get().outputs.files.singleFile)
            val changelogFile = getChangelog()
            val changelogRaw = if (changelogFile.exists()) changelogFile.readText(Charsets.UTF_8) else ""

            mainFile.displayName = project.versionDisplayFormat.replace($$"$MOD_NAME", project.modName).replace($$"$VERSION", project.modVersion)
            mainFile.releaseType = getReleaseType()
            mainFile.changelog = changelogRaw
            mainFile.changelogType = "markdown"
            mainFile.addModLoader("Forge")
            mainFile.addJavaVersion("Java 8")
            mainFile.addGameVersion(project.minecraftVersion)

            if (project.curseForgeRelations.isNotBlank()) {
                val deps = curseForgeRelations.split(';')
                deps.forEach { dep ->
                    if (dep.isBlank()) {
                        return@forEach
                    }
                    val parts = dep.split(':')
                    var type = parts[0]
                    val slug = parts[1]
                    val types = mapOf(
                            "req" to "requiredDependency", "required" to "requiredDependency",
                            "opt" to "optionalDependency", "optional" to "optionalDependency",
                            "embed" to "embeddedLibrary", "embedded" to "embeddedLibrary",
                            "incomp" to "incompatible", "fail" to "incompatible"
                    )
                    if (types.containsKey(type)) {
                        type = types[type].toString()
                    }
                    if (type !in arrayOf("requiredDependency", "embeddedLibrary", "optionalDependency", "tool", "incompatible")) {
                        throw Exception("Invalid CurseForge dependency type: $type")
                    }
                    mainFile.addRelation(slug, type)
                }
            }

            for (artifact in getSecondaryArtifacts()) {
                val additionalFile = mainFile.withAdditionalFile(artifact)
                additionalFile.changelog = changelogRaw
            }
        }

        doLast {
            if (project.deploymentDebug) {
                val list = arrayListOf<UploadArtifact>()
                for (artifact in uploadArtifacts) {
                    list.add(artifact)
                    for (additionalArtifact in artifact.additionalArtifacts) {
                        list.add(additionalArtifact)
                    }
                }
                var summary = "## CurseForge Build Summary (Mod ${project.modName} | Project ID ${project.curseForgeProjectId})"
                for (artifact in list) {
                    val fileId = artifact.curseFileId
                    val fileName = artifact.artifact.singleFile.name
                    println("Uploaded File $fileName, With File ID: $fileId")
                    summary += "\n  - File: $fileName | File ID: $fileId"
                }
                println(summary)
                val stepSummary = providers.environmentVariable("GITHUB_STEP_SUMMARY")
                if (stepSummary.isPresent) {
                    file(stepSummary.get()).writeText(summary)
                }
            }
        }
    }
}

if (modrinthApiKey.isPresent || project.deploymentDebug) {
    val changelogFile = getChangelog()

    modrinth {
        token = modrinthApiKey.getOrElse("debug_token")
        projectId = project.modrinthProjectId
        versionName = versionDisplayFormat.replace($$"$MOD_NAME", project.modName).replace($$"$VERSION", project.modVersion)
        changelog = if (changelogFile.exists()) changelogFile.readText(Charsets.UTF_8) else ""
        versionType = getReleaseType()
        versionNumber = project.modVersion
        gameVersions = listOf(project.minecraftVersion)
        loaders = listOf("forge")
        debugMode = project.deploymentDebug
        uploadFile = tasks.named("reobfJar").get().outputs.files.singleFile
        additionalFiles = getSecondaryArtifacts()
    }

    if (project.modrinthRelations.isNotBlank()) {
        val deps = modrinthRelations.split(';')
        deps.forEach { dep ->
            if (dep.isBlank()) {
                return@forEach
            }
            val parts = dep.split(':')
            val qual = parts[0].split('-')
            addModrinthDep(qual[0], if (qual.size > 1) qual[1] else "project", parts[1])
        }
    }
}

if (project.customMavenPublishUrl.isNotBlank()) {
    val publishedVersion = project.modVersion

    publishing {
        publications {
            create("maven", MavenPublication::class.java) {
                //noinspection GroovyAssignabilityCheck
                from(components["java"])

                if (project.apiPackage.isNotBlank()) {
                    artifact(tasks.named("apiJar").get())
                }

                // providers are not available here, use System for getting env vars
                groupId = System.getenv("ARTIFACT_GROUP_ID") ?: project.mavenArtifactGroup
                artifactId = System.getenv("ARTIFACT_ID") ?: project.modArchivesBaseName
                version = System.getenv("RELEASE_VERSION") ?: publishedVersion
            }
        }

        repositories {
            maven {
                url = uri(project.customMavenPublishUrl)
                isAllowInsecureProtocol = !customMavenPublishUrl.startsWith("https")
                credentials {
                    username = providers.environmentVariable("MAVEN_USER").getOrElse("NONE")
                    password = providers.environmentVariable("MAVEN_PASSWORD").getOrElse("NONE")
                }
            }
        }
    }
}

fun addModrinthDep(scope: String, type: String, name: String) {
    var mrScope = scope
    var mrType = type
    var types = mapOf(
            "req" to "required",
            "opt" to "optional",
            "embed" to "embedded",
            "incomp" to "incompatible",
            "fail" to "incompatible"
    )
    if (types.containsKey(scope)) mrScope = types[scope].toString()
    if (mrScope !in arrayOf("required", "optional", "embedded", "incompatible")) {
        throw Exception("Invalid Modrinth dependency scope: $mrScope")
    }
    types = mapOf(
            "proj" to "project",
            "" to "project",
            "p" to "project",
            "ver" to "version",
            "v" to "version"
    )
    if (types.containsKey(type)) mrType = types[type].toString()
    modrinth.dependencies.add(when (mrType) {
        "project" -> ModDependency(name, scope)
        "version" -> VersionDependency(name, scope)
        else -> throw Exception("Invalid Modrinth dependency type: $type")
    })
}

fun getSecondaryArtifacts(): ArrayList<File> {
    val secondaryArtifacts = arrayListOf((if (project.usesShadowedDependencies) tasks.named("shadowJar") else tasks.jar).get().outputs.files.singleFile)
    if (!project.noPublishedSources) secondaryArtifacts.add(tasks.named("sourcesJar").get().outputs.files.singleFile)
    if (apiPackage.isNotBlank()) secondaryArtifacts.add(tasks.named("apiJar").get().outputs.files.singleFile)
    return secondaryArtifacts
}

fun getReleaseType(): String {
    val type = project.releaseType
    if (type !in arrayOf("release", "beta", "alpha")) {
        throw Exception("Release type invalid! Found \"$type\", allowed: \"release\", \"beta\", \"alpha\"")
    }
    return type
}

fun getChangelog(): File {
    val changelogEnv = providers.environmentVariable("CHANGELOG_LOCATION")
    if (changelogEnv.isPresent) {
        return File(changelogEnv.get())
    }
    if (project.generateDefaultChangelog) {
        return file("build/changelog.md")
    }
    return file("CHANGELOG.md")
}

fun getLastTag(): String {
    val githubTag = providers.environmentVariable("GITHUB_TAG")
    return runShell("git describe --abbrev=0 --tags " +
            (if (githubTag.isPresent) runShell("git rev-list --tags --skip=1 --max-count=1") else ""))
}

@Suppress("UNCHECKED_CAST")
fun runShell(command: Any): String {
    val process = when (command) {
        is String -> ProcessBuilder(command.split(" "))
        is Array<*> -> ProcessBuilder(command.toList() as List<String>)
        is List<*> -> ProcessBuilder(command as List<String>)
        else -> throw IllegalArgumentException("Unsupported command type: ${command::class.simpleName}")
    }.start()
    val output = process.inputStream.bufferedReader().readText()
    val error = process.errorStream.bufferedReader().readText()

    val exitCode = process.waitFor()

    if (exitCode != 0 || error.isNotBlank()) {
        throw GradleException("Error executing ${command}:\n> $error")
    }

    return output.trim()
}
