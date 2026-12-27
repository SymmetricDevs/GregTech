import org.jetbrains.gradle.ext.compiler
import org.jetbrains.gradle.ext.runConfigurations
import org.jetbrains.gradle.ext.settings
import org.jetbrains.gradle.ext.Gradle
import utils.enableJava17RunTasks
import utils.enableSpotless

plugins {
    id("java")
    id("java-library")
    id("base")
    id("eclipse")
    id("org.jetbrains.gradle.plugin.idea-ext")
}

eclipse {
    classpath {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}

idea {
    module {
        inheritOutputDirs = true
        isDownloadJavadoc = true
        isDownloadSources = true
    }
    project {
        settings {
            runConfigurations {
                add(Gradle("1. Setup Workspace").apply {
                    taskNames = listOf("setupDecompWorkspace")
                })
                add(Gradle("2. Run Client").apply {
                    taskNames = listOf("runClient")
                })
                if (project.enableJava17RunTasks) {
                    add(Gradle("2a. Run Client (Java 17)").apply {
                        taskNames = listOf("runClient17")
                    })
                    add(Gradle("2b. Run Client (Java 21)").apply {
                        taskNames = listOf("runClient21")
                    })
                }
                add(Gradle("3. Run Server").apply {
                    taskNames = listOf("runServer")
                })
                if (project.enableJava17RunTasks) {
                    add(Gradle("3a. Run Server (Java 17)").apply {
                        taskNames = listOf("runServer17")
                    })
                    add(Gradle("3b. Run Server (Java 21)").apply {
                        taskNames = listOf("runServer21")
                    })
                }
                add(Gradle("4. Run Obfuscated Client").apply {
                    taskNames = listOf("runObfClient")
                })
                add(Gradle("5. Run Obfuscated Server").apply {
                    taskNames = listOf("runObfServer")
                })
                if (project.enableSpotless) {
                    add(Gradle("6. Apply Spotless").apply {
                        taskNames = listOf("spotlessApply")
                    })
                    add(Gradle("7. Build Jars").apply {
                        taskNames = listOf("build")
                    })
                } else {
                    add(Gradle("6. Build Jars").apply {
                        taskNames = listOf("build")
                    })
                }
            }
            compiler.javac {
                afterEvaluate {
                    javacAdditionalOptions = "-encoding utf8"
                    moduleJavacAdditionalOptions = mapOf(
                            project.name + ".main" to tasks.compileJava.get().options.compilerArgs.map {
                                "\"$it\""
                            }.joinToString(" ")
                    )
                }
            }
        }
    }
}
