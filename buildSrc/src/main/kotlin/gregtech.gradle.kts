import utils.enableJava17RunTasks

plugins {
    id("java")
    id("java-library")
    id("base")
    id("eclipse")
    id("maven-publish")
    id("check")
    id("format")
    id("basement")
    id("minecraft")
    id("repositories")
    id("dependencies")
    id("test")
    id("package")
    id("lwjgl3ify") apply false
    id("ide")
    id("publishing")
}

if (project.enableJava17RunTasks) {
    apply(plugin = "lwjgl3ify")
}
