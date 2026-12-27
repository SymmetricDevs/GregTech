import utils.*

val sourceDir: String = "src/main/java"
var targetPackage = "$sourceDir/${project.modGroupPath}"

if (!file(targetPackage).exists()) {
    throw GradleException("Could not resolve \"modGroup\"! Could not find $targetPackage")
}

if (project.apiPackage.isNotBlank()) {
    val endApiPath = "${project.modGroup}/${project.apiPackagePath}"
    targetPackage = if (project.useSrcApiPath) {
        "src/api/java/$endApiPath"
    } else {
        sourceDir + endApiPath
    }
    if (!file(targetPackage).exists()) {
        throw GradleException("Could not resolve \"apiPackage\"! Could not find $targetPackage")
    }
}

if (project.accessTransformersFile.isNotBlank()) {
    for (atFile in project.accessTransformersFile.split(",")) {
        val targetFile = "src/main/resources/${atFile.trim()}"
        if (!file(targetFile).exists()) {
            throw GradleException("Could not resolve \"accessTransformersFile\"! Could not find $targetFile")
        }
    }
}

if (project.usesMixins) {
    if (project.mixinsPackage.isBlank()) {
        throw GradleException("\"usesMixins\" requires \"mixinsPackage\" to be set!")
    }
    val mixinPackagePath = project.mixinsPackage.replace(Regex("\\."), "/")
    targetPackage = "$sourceDir/$modGroupPath/$mixinPackagePath"
    if (!file(targetPackage).exists()) {
        throw GradleException("Could not resolve \"mixinsPackage\"! Could not find $targetPackage")
    }
}

if (project.coreModClass.isNotBlank()) {
    val coreModPath = coreModClass.replace(Regex("\\."), "/")
    var targetFile = "$sourceDir/$modGroupPath/$coreModPath.java"
    if (!file(targetFile).exists()) {
        throw GradleException("Could not resolve \"coreModClass\"! Could not find $targetFile")
    }
}
