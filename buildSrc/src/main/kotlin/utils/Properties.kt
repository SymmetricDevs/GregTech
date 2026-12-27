package utils

import org.gradle.api.Project
import kotlin.reflect.KProperty

// Required properties: we don't know how to handle these being missing gracefully
val Project.modName: String by StringProperty()
val Project.modId: String by StringProperty()
val Project.modGroup: String by StringProperty()
val Project.minecraftVersion: String by StringProperty()
val Project.apiPackage: String by StringProperty()
val Project.accessTransformersFile: String by StringProperty()
val Project.usesMixins: Boolean by BooleanProperty()
val Project.mixinsPackage: String by StringProperty()
val Project.coreModClass: String by StringProperty()
val Project.containsMixinsAndOrCoreModOnly: Boolean by BooleanProperty()

// Optional properties: we can assume some default behavior if these are missing
var Project.modVersion: String by OptionalStringProperty("")
val Project.includeMCVersionJar: Boolean by OptionalBooleanProperty(false)
// val Project.autoUpdateBuildScript: Boolean by OptionalBooleanProperty(false) // Useless
val Project.modArchivesBaseName: String by OptionalStringProperty { it.modId }
val Project.developmentEnvironmentUserName: String by OptionalStringProperty { System.getenv("DEV_USERNAME") ?: "Developer" }
val Project.additionalJavaArguments: String by OptionalStringProperty("")
val Project.enableJava17RunTasks: Boolean by OptionalBooleanProperty(false)
val Project.generateGradleTokenClass: String by OptionalStringProperty("")
val Project.gradleTokenModId: String by OptionalStringProperty("")
val Project.gradleTokenModName: String by OptionalStringProperty("")
val Project.gradleTokenVersion: String by OptionalStringProperty("")
val Project.useSrcApiPath: Boolean by OptionalBooleanProperty(false)
val Project.includeWellKnownRepositories: Boolean by OptionalBooleanProperty(true)
val Project.includeCommonDevEnvMods: Boolean by OptionalBooleanProperty(true)
val Project.stripForgeRequirements: Boolean by OptionalBooleanProperty(false)
val Project.noPublishedSources: Boolean by OptionalBooleanProperty(false)
val Project.mixinProviderSpec: String by OptionalStringProperty("zone.rong:mixinbooter:10.6")
val Project.forceEnableMixins: Boolean by OptionalBooleanProperty(false)
val Project.mixinConfigRefmap: String by OptionalStringProperty { "mixins.${it.modId}.refmap.json" }
val Project.enableCoreModDebug: Boolean by OptionalBooleanProperty { System.getenv("CORE_MOD_DEBUG").toBoolean() }
val Project.generateMixinConfig: Boolean by OptionalBooleanProperty(true)
val Project.usesShadowedDependencies: Boolean by OptionalBooleanProperty(false)
val Project.minimizeShadowedDependencies: Boolean by OptionalBooleanProperty(true)
val Project.relocateShadowedDependencies: Boolean by OptionalBooleanProperty(true)
val Project.separateRunDirectories: Boolean by OptionalBooleanProperty(false)
val Project.versionDisplayFormat: String by OptionalStringProperty($$"$MOD_NAME \u2212 $VERSION")
val Project.modrinthProjectId: String by OptionalStringProperty { System.getenv("MODRINTH_PROJECT_ID") ?: "" }
val Project.modrinthRelations: String by OptionalStringProperty("")
val Project.curseForgeProjectId: String by OptionalStringProperty { System.getenv("CURSEFORGE_PROJECT_ID") ?: "" }
val Project.curseForgeRelations: String by OptionalStringProperty("")
val Project.releaseType: String by OptionalStringProperty { System.getenv("RELEASE_TYPE") ?: "release" }
val Project.generateDefaultChangelog: Boolean by OptionalBooleanProperty(false)
val Project.customMavenPublishUrl: String by OptionalStringProperty("")
val Project.mavenArtifactGroup: String by OptionalStringProperty { it.getDefaultArtifactGroup() }
val Project.enableModernJavaSyntax: Boolean by OptionalBooleanProperty(false)
val Project.enableSpotless: Boolean by OptionalBooleanProperty(false)
val Project.enableJUnit: Boolean by OptionalBooleanProperty(false)
val Project.deploymentDebug: Boolean by OptionalBooleanProperty { System.getenv("DEPLOYMENT_DEBUG").toBoolean() }

// Project property assertions
val Project.modGroupPath: String by OptionalStringProperty { it.modGroup.replace(".", "/") }
val Project.apiPackagePath: String by OptionalStringProperty { it.apiPackage.replace(".", "/") }

class StringProperty {
    operator fun getValue(thisRef: Project, property: KProperty<*>): String =
            thisRef.findProperty(property.name)?.toString() ?: throw IllegalArgumentException("String property ${property.name} is not defined")
}

class BooleanProperty {
    operator fun getValue(thisRef: Project, property: KProperty<*>): Boolean =
            thisRef.findProperty(property.name)?.toString()?.toBoolean() ?: throw IllegalArgumentException("Boolean property ${property.name} is not defined")
}

class OptionalStringProperty(private val defaultValue: (Project) -> String) {
    constructor(value: String) : this({ value })

    operator fun getValue(thisRef: Project, property: KProperty<*>): String =
            thisRef.findProperty(property.name)?.toString()?.takeIf { it.isNotBlank() } ?: defaultValue(thisRef)

    operator fun setValue(thisRef: Project, property: KProperty<*>, value: String) {
        thisRef.extensions.extraProperties.set(property.name, value)
    }
}

class OptionalBooleanProperty(private val defaultValue: (Project) -> Boolean) {
    constructor(value: Boolean) : this({ value })

    operator fun getValue(thisRef: Project, property: KProperty<*>): Boolean =
            thisRef.findProperty(property.name)?.toString()?.takeIf { it.isNotBlank() }?.toBooleanStrictOrNull() ?: defaultValue(thisRef)
}

fun Project.getDefaultArtifactGroup(): String {
    val lastIndex = project.modGroup.lastIndexOf('.')
    return if (lastIndex < 0) project.modGroup else project.modGroup.substring(0, lastIndex)
}
