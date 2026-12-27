package tasks

import com.gtnewhorizons.retrofuturagradle.MinecraftExtension
import com.gtnewhorizons.retrofuturagradle.mcp.MCPTasks
import com.gtnewhorizons.retrofuturagradle.minecraft.MinecraftTasks
import com.gtnewhorizons.retrofuturagradle.minecraft.RunMinecraftTask
import com.gtnewhorizons.retrofuturagradle.util.Distribution
import org.gradle.api.Project
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.options.Option
import utils.mixinProviderSpec
import utils.usesMixins
import java.util.*
import javax.inject.Inject

abstract class RunHotswappableMinecraftTask @Inject constructor(side: Distribution, gradle: org.gradle.api.invocation.Gradle): RunMinecraftTask(side, gradle) {
    private var enableHotswap = System.getenv("HOTSWAP").toBoolean()

    @Input
    fun getEnableHotswap(): Boolean {
        return enableHotswap
    }

    @Option(option = "hotswap", description = "Enables HotSwapAgent for enhanced class reloading under a debugger")
    fun setEnableHotswap(enable: Boolean): Boolean {
        enableHotswap = enable
        return enableHotswap
    }

    init {
        group = "Modded Minecraft"
        description = "Runs the modded ${side.name.lowercase(Locale.ROOT)} using modern Java and lwjgl3ify"
        this.lwjglVersion.set(3)
    }

    @Suppress("UNCHECKED_CAST")
    override fun setup(project: Project) {
        val minecraft = project.extensions.getByType(MinecraftExtension::class.java)
        val mcpTasks = project.extensions.getByType(MCPTasks::class.java)
        val mcTasks = project.extensions.getByType(MinecraftTasks::class.java)

        this.extraJvmArgs.addAll(project.property("java17JvmArgs") as List<String>)
        if (getEnableHotswap()) {
            this.extraJvmArgs.addAll(project.property("hotswapJvmArgs") as List<String>)
        }

        this.classpath(project.property("java17PatchDependenciesCfg"))
        this.classpath(mcpTasks.taskPackageMcLauncher)
        this.classpath(mcpTasks.taskPackagePatchedMc)
        this.classpath(mcpTasks.patchedConfiguration)
        this.classpath(project.tasks.named("jar"))
        this.classpath(project.property("java17DependenciesCfg"))

        super.setup(project)

        dependsOn(
                mcpTasks.launcherSources.classesTaskName,
                mcTasks.taskDownloadVanillaAssets,
                mcpTasks.taskPackagePatchedMc,
                "jar"
        )

        mainClass.set(if (side == Distribution.CLIENT) "GradleStart" else "GradleStartServer")
        username.set(minecraft.username)
        userUUID.set(minecraft.userUUID)
        if (side == Distribution.DEDICATED_SERVER) {
            extraArgs.add("nogui")
        }

        systemProperty("gradlestart.bouncerClient", "com.gtnewhorizons.retrofuturabootstrap.Main")
        systemProperty("gradlestart.bouncerServer", "com.gtnewhorizons.retrofuturabootstrap.Main")

        if (project.usesMixins) {
            this.extraJvmArgs.addAll(project.provider {
                val mixinCfg = project.configurations.detachedConfiguration(project.dependencies.create(project.mixinProviderSpec));
                mixinCfg.isCanBeConsumed = false
                mixinCfg.isCanBeResolved = true
                mixinCfg.isTransitive = false
                if (enableHotswap) arrayListOf("-javaagent:" + mixinCfg.singleFile.absolutePath) else listOf<String>()
            })
        }
    }
}
