import utils.*

plugins {
    id("java")
    id("java-library")
    id("base")
}

val embed = configurations.create("embed")

val runtimeOnlyNonPublishable = configurations.create("runtimeOnlyNonPublishable") {
    description = "Runtime only dependencies that are not published alongside the jar"
    isCanBeConsumed = false
    isCanBeResolved = false
}

val devOnlyNonPublishable = configurations.create("devOnlyNonPublishable") {
    description = "Runtime and compiletime dependencies that are not published alongside the jar (compileOnly + runtimeOnlyNonPublishable)"
    isCanBeConsumed = false
    isCanBeResolved = false
}

configurations {
    implementation.get().extendsFrom(embed)

    if (project.usesShadowedDependencies) {
        for (config in arrayOf(compileClasspath, runtimeClasspath, testCompileClasspath, testRuntimeClasspath)) {
            config.get().extendsFrom(named("shadowImplementation").get())
            config.get().extendsFrom(named("shadowCompile").get())
        }
    }

    compileOnly.get().extendsFrom(devOnlyNonPublishable)
    runtimeOnlyNonPublishable.extendsFrom(devOnlyNonPublishable)
    runtimeClasspath.get().extendsFrom(runtimeOnlyNonPublishable)
    testRuntimeClasspath.get().extendsFrom(runtimeOnlyNonPublishable)
}

dependencies {
    if (project.usesMixins) {
        annotationProcessor("org.ow2.asm:asm-debug-all:5.2")
        // should use 24.1.1 but 30.0+ has a vulnerability fix
        annotationProcessor("com.google.guava:guava:32.1.2-jre")
        // should use 2.8.6 but 2.8.9+ has a vulnerability fix
        annotationProcessor("com.google.code.gson:gson:2.8.9")
    } else if (project.forceEnableMixins) {
        runtimeOnlyNonPublishable(project.mixinProviderSpec)
    }

    if (project.enableJUnit) {
        testImplementation("org.hamcrest:hamcrest:2.2")
        testImplementation("org.junit.jupiter:junit-jupiter:5.9.2")
        testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    }

    if (project.enableModernJavaSyntax) {
        annotationProcessor("com.github.bsideup.jabel:jabel-javac-plugin:1.0.1")
        compileOnly("com.github.bsideup.jabel:jabel-javac-plugin:1.0.1") {
            isTransitive = false
        }
        // workaround for https://github.com/bsideup/jabel/issues/174
        annotationProcessor("net.java.dev.jna:jna-platform:5.13.0")


        // allow Jabel to work in tests
        testAnnotationProcessor("com.github.bsideup.jabel:jabel-javac-plugin:1.0.1")
        testCompileOnly("com.github.bsideup.jabel:jabel-javac-plugin:1.0.1") {
            isTransitive = false // We only care about the 1 annotation class
        }
        testCompileOnly("me.eigenraven.java8unsupported:java-8-unsupported-shim:1.0.0")
    }

    compileOnlyApi("org.jetbrains:annotations:26.1.0")
    annotationProcessor("org.jetbrains:annotations:26.1.0")

    if ((project.usesMixins || project.forceEnableMixins) && project.stripForgeRequirements) {
        runtimeOnlyNonPublishable("com.cleanroommc:strip-latest-forge-requirements:1.0")
    }
}

configurations.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("org.scala-lang:scala-library:2.11.1")).using(module("org.scala-lang:scala-library:2.11.5")).because("To allow mixing with Java 8 targets")
    }
}
