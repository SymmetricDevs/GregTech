import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import utils.enableJUnit

plugins {
    id("java")
    id("java-library")
    id("base")
}

sourceSets {
    test {
        java {
            compileClasspath += sourceSets.named("patchedMc").get().output + sourceSets.named("mcLauncher").get().output
            runtimeClasspath += sourceSets.named("patchedMc").get().output + sourceSets.named("mcLauncher").get().output
        }
    }
}

tasks.test {
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(8)
    }.get()

    testLogging {
        events(TestLogEvent.STARTED, TestLogEvent.PASSED, TestLogEvent.FAILED)
        exceptionFormat = TestExceptionFormat.FULL
        showExceptions = true
        showStackTraces = true
        showCauses = true
        showStandardStreams = true
    }

    if (project.enableJUnit) {
        useJUnitPlatform()
    }
}
