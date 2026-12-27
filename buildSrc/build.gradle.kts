plugins {
    `kotlin-dsl`
}

repositories {
    maven {
        // RetroFuturaGradle
        name = "GTNH Maven"
        url = uri("https://nexus.gtnewhorizons.com/repository/public/")
        //noinspection GroovyAssignabilityCheck
        mavenContent {
            includeGroup("com.gtnewhorizons")
            includeGroup("com.gtnewhorizons.retrofuturagradle")
        }
    }
    gradlePluginPortal()
    mavenCentral()
    mavenLocal()
}

dependencies {
    implementation(libs.ideaExt)
    implementation(libs.rfg)
    implementation(libs.cfg)
    implementation(libs.minotaur)
    implementation(libs.spotless)
    implementation(libs.gitversion)
    implementation(libs.shadow)
    implementation(libs.download)
}
