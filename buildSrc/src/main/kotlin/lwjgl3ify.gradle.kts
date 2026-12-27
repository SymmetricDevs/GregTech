import tasks.RunHotswappableMinecraftTask
import tasks.SetupHotswapAgentTask
import utils.modId

plugins {
    id("java")
    id("java-library")
    id("base")
    id("com.gtnewhorizons.retrofuturagradle")
    id("de.undercouch.download")
}

val java17Toolchain = Action<JavaToolchainSpec> {
    languageVersion.set(JavaLanguageVersion.of(17))
    vendor.set(JvmVendorSpec.matching("jetbrains"))
}
extensions.extraProperties.set("java17Toolchain", java17Toolchain)

val java21Toolchain = Action<JavaToolchainSpec> {
    languageVersion.set(JavaLanguageVersion.of(21))
    vendor.set(JvmVendorSpec.matching("jetbrains"))
}
extensions.extraProperties.set("java21Toolchain", java21Toolchain)

val java17Dep = configurations.create("java17Dependencies") {
    extendsFrom(configurations.named("runtimeClasspath").get()) // Ensure consistent transitive dependency resolution
    isCanBeConsumed = false
}
extensions.extraProperties.set("java17DependenciesCfg", java17Dep)

val java17PatchDep = configurations.create("java17PatchDependencies") {
    isCanBeConsumed = false
}
extensions.extraProperties.set("java17PatchDependenciesCfg", java17PatchDep)

dependencies {
    if (project.modId != "lwjgl3ify") {
        java17Dep("io.github.twilightflower:lwjgl3ify:1.0.1")
        java17PatchDep("io.github.twilightflower:lwjgl3ify:1.0.1:forgePatches") {
            isTransitive = false
        }
    }
}

extensions.extraProperties.set("java17JvmArgs", arrayListOf(
        "-Dfile.encoding=UTF-8",
        "-Djava.system.class.loader=com.gtnewhorizons.retrofuturabootstrap.RfbSystemClassLoader",
        "-Djava.security.manager=allow",
        "--add-opens", "java.base/jdk.internal.loader=ALL-UNNAMED",
        "--add-opens", "java.base/java.net=ALL-UNNAMED",
        "--add-opens", "java.base/java.nio=ALL-UNNAMED",
        "--add-opens", "java.base/java.io=ALL-UNNAMED",
        "--add-opens", "java.base/java.lang=ALL-UNNAMED",
        "--add-opens", "java.base/java.lang.reflect=ALL-UNNAMED",
        "--add-opens", "java.base/java.text=ALL-UNNAMED",
        "--add-opens", "java.base/java.util=ALL-UNNAMED",
        "--add-opens", "java.base/jdk.internal.reflect=ALL-UNNAMED",
        "--add-opens", "java.base/sun.nio.ch=ALL-UNNAMED",
        "--add-opens", "jdk.naming.dns/com.sun.jndi.dns=ALL-UNNAMED,java.naming",
        "--add-opens", "java.desktop/sun.awt=ALL-UNNAMED",
        "--add-opens", "java.desktop/sun.awt.image=ALL-UNNAMED",
        "--add-opens", "java.desktop/com.sun.imageio.plugins.png=ALL-UNNAMED",
        "--add-opens", "jdk.dynalink/jdk.dynalink.beans=ALL-UNNAMED",
        "--add-opens", "java.sql.rowset/javax.sql.rowset.serial=ALL-UNNAMED"
))

extensions.extraProperties.set("hotswapJvmArgs", arrayListOf(
        "-XX:+AllowEnhancedClassRedefinition",
        "-XX:HotswapAgent=fatjar"
))

val setupHotswapAgent17 = tasks.register("setupHotswapAgent17", SetupHotswapAgentTask::class.java) {
    setTargetForToolchain(java17Toolchain)
}
extensions.extraProperties.set("setupHotswapAgent17", setupHotswapAgent17)

val setupHotswapAgent21 = tasks.register("setupHotswapAgent21", SetupHotswapAgentTask::class.java) {
    setTargetForToolchain(java21Toolchain)
}
extensions.extraProperties.set("setupHotswapAgent21", setupHotswapAgent21)

val runClient17Task = tasks.register("runClient17", RunHotswappableMinecraftTask::class.java, com.gtnewhorizons.retrofuturagradle.util.Distribution.CLIENT)
runClient17Task.configure {
    dependsOn(setupHotswapAgent17)
    setup(project)
    javaLauncher = project.javaToolchains.launcherFor(java17Toolchain)
}

val runServer17Task = tasks.register("runServer17", RunHotswappableMinecraftTask::class.java, com.gtnewhorizons.retrofuturagradle.util.Distribution.DEDICATED_SERVER)
runClient17Task.configure {
    dependsOn(setupHotswapAgent17)
    setup(project)
    javaLauncher = project.javaToolchains.launcherFor(java17Toolchain)
}

val runClient21Task = tasks.register("runClient21", RunHotswappableMinecraftTask::class.java, com.gtnewhorizons.retrofuturagradle.util.Distribution.CLIENT)
runClient21Task.configure {
    dependsOn(setupHotswapAgent21)
    setup(project)
    javaLauncher = project.javaToolchains.launcherFor(java21Toolchain)
}

val runServer21Task = tasks.register("runServer21", RunHotswappableMinecraftTask::class.java, com.gtnewhorizons.retrofuturagradle.util.Distribution.DEDICATED_SERVER)
runClient21Task.configure {
    dependsOn(setupHotswapAgent21)
    setup(project)
    javaLauncher = project.javaToolchains.launcherFor(java21Toolchain)
}
