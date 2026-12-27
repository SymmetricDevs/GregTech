package tasks

import de.undercouch.gradle.tasks.download.DownloadExtension
import org.gradle.api.Action
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.jvm.toolchain.JavaToolchainSpec
import java.io.IOException
import java.net.MalformedURLException
import javax.inject.Inject

abstract class SetupHotswapAgentTask @Inject constructor(project: Project): DefaultTask() {
    @OutputFile
    abstract fun getTargetFile(): RegularFileProperty

    private val javaToolchains by lazy { project.extensions.getByType(JavaToolchainService::class.java) }

    fun setTargetForToolchain(spec: Action<JavaToolchainSpec>) {
        getTargetFile().set(javaToolchains.launcherFor(spec).map {
            it.metadata.installationPath.file("lib/hotswap/hotswap-agent.jar")
        })
    }

    init {
        group = "GT Buildscript"
        description = "Installs a recent version of HotSwapAgent into the Java runtime directory"
        onlyIf("Run only if not already installed") { task ->
            return@onlyIf !(task as SetupHotswapAgentTask).getTargetFile().asFile.get().exists()
        }
    }

    @TaskAction
    fun installHSA() {
        val url = "https://github.com/HotswapProjects/HotswapAgent/releases/download/1.4.2-SNAPSHOT/hotswap-agent-1.4.2-SNAPSHOT.jar"
        val target = getTargetFile().asFile.get()
        val parent = target.getParentFile()
        if (!parent.mkdirs() && !parent.isDirectory) {
            throw IOException("Cannot create directory: $parent")
        }
        val download = project.extensions.findByType(DownloadExtension::class.java)
        download?.run {
            try {
                src(url)
            } catch (e: MalformedURLException) {
                throw RuntimeException(e)
            }
            dest(target)
            overwrite(false)
            tempAndMove(true)
        }
    }

}
