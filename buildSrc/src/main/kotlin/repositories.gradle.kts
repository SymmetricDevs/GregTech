import utils.forceEnableMixins
import utils.includeCommonDevEnvMods
import utils.includeWellKnownRepositories
import utils.usesMixins

plugins {
    id("java")
    id("java-library")
    id("base")
}

repositories.configureEach {
    if (this is UrlArtifactRepository) {
        @Suppress("SENSELESS_COMPARISON")
        if (this.url != null && this.url.scheme == "http" && !this.isAllowInsecureProtocol) {
            logger.warn("Deprecated: Allowing insecure connections for repo '$name' - add 'allowInsecureProtocol = true'")
            isAllowInsecureProtocol = true
        }
    }
}

repositories {
    if (project.includeWellKnownRepositories || project.includeCommonDevEnvMods) {
        exclusiveContent {
            forRepository {
                //noinspection ForeignDelegate
                maven {
                    name = "Curse Maven"
                    url = uri("https://www.cursemaven.com")
                    // url = 'https://beta.cursemaven.com'
                }
            }
            filter {
                includeGroup("curse.maven")
            }
        }
        exclusiveContent {
            forRepository {
                //noinspection ForeignDelegate
                maven {
                    name = "Modrinth"
                    url = uri("https://api.modrinth.com/maven")
                }
            }
            filter {
                includeGroup("maven.modrinth")
            }
        }
        maven {
            name = "Cleanroom Maven"
            url = uri("https://maven.cleanroommc.com")
        }
        maven {
            name = "BlameJared Maven"
            url = uri("https://maven.blamejared.com")
        }
        maven {
            name = "GTNH Maven"
            url = uri("https://nexus.gtnewhorizons.com/repository/public/")
        }
        maven {
            name = "GTCEu Maven"
            url = uri("https://maven.gtceu.com")
        }
    }
    if (project.usesMixins || project.forceEnableMixins) {
        // need to add this here even if we did not above
        if (!project.includeWellKnownRepositories) {
            maven {
                name = "Cleanroom Maven"
                url = uri("https://maven.cleanroommc.com")
            }
        }
    }
    mavenLocal()
}
