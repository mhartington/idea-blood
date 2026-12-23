package dev.mhartington.blood.lsp

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.ide.trustedProjects.TrustedProjects
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspServerDescriptor
import com.intellij.platform.lsp.api.LspServerSupportProvider
import com.intellij.platform.lsp.api.LspServerSupportProvider.LspServerStarter
import com.intellij.util.EnvironmentUtil
import dev.mhartington.blood.BloodFileType
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/** Runs `blood lsp` for diagnostics, hover, go to definition and symbols. Does nothing without a `blood` executable. */
class BloodLspServerSupportProvider : LspServerSupportProvider {
    override fun fileOpened(project: Project, file: VirtualFile, serverStarter: LspServerStarter) {
        if (file.fileType != BloodFileType.INSTANCE || !TrustedProjects.isProjectTrusted(project)) return
        val root = bloodRoot(project, file) ?: return
        val executable = findBlood() ?: return
        serverStarter.ensureServerStarted(BloodLspServerDescriptor(project, root, executable))
    }
}

private class BloodLspServerDescriptor(project: Project, private val root: VirtualFile, private val executable: Path) :
    LspServerDescriptor(project, "Blood", root) {

    override fun isSupportedFile(file: VirtualFile): Boolean =
        file.fileType == BloodFileType.INSTANCE && bloodRoot(project, file) == root

    override fun getLanguageId(file: VirtualFile): String = "blood"

    override fun createCommandLine(): GeneralCommandLine =
        GeneralCommandLine(executable.toString(), "lsp").withWorkingDirectory(root.toNioPath())
}

/**
 * The directory the server should load for [file]: its workspace, else its package, else the project.
 * Null when the file is outside the project.
 */
internal fun bloodRoot(project: Project, file: VirtualFile): VirtualFile? {
    val projectDir = project.guessProjectDir() ?: return null
    val parents = generateSequence(file.parent) { if (it == projectDir) null else it.parent }.toList()
    if (parents.lastOrNull() != projectDir) return null
    return parents.lastOrNull { it.findChild("workspace.blood") != null }
        ?: parents.firstOrNull { it.findChild("package.blood") != null }
        ?: projectDir
}

private val EXECUTABLE = if (SystemInfo.isWindows) "blood.exe" else "blood"

/** `blood` from PATH, else from where its installers put it: GUI apps often don't see the shell's PATH. */
internal fun findBlood(home: Path = Path.of(System.getProperty("user.home"))): Path? {
    // EnvironmentUtil reads the login shell's PATH where it can.
    val onPath = EnvironmentUtil.getValue("PATH").orEmpty().split(File.pathSeparator)
        .filter { it.isNotBlank() }
        .map { File(it, EXECUTABLE) }
        .firstOrNull { it.isFile && it.canExecute() }
    return onPath?.toPath() ?: installedBlood(home)
}

internal fun installedBlood(home: Path): Path? {
    val candidates = listOfNotNull(
        home.resolve(".blood/bin"),
        home.resolve(".local/blood"),
        System.getenv("LOCALAPPDATA")?.takeIf { SystemInfo.isWindows }?.let { Path.of(it, "Programs", "Blood", "bin") },
    )
    return candidates.map { it.resolve(EXECUTABLE) }.firstOrNull(Files::isExecutable)
}
