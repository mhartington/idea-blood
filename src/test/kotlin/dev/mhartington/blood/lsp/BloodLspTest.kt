package dev.mhartington.blood.lsp

import com.intellij.openapi.application.WriteAction
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspServerDescriptor
import com.intellij.platform.lsp.api.LspServerManager
import com.intellij.platform.lsp.api.LspServerState
import com.intellij.platform.lsp.api.LspServerSupportProvider
import com.intellij.testFramework.HeavyPlatformTestCase
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.PsiTestUtil
import org.eclipse.lsp4j.HoverParams
import org.eclipse.lsp4j.Position
import java.nio.file.Files

class BloodLspTest : HeavyPlatformTestCase() {
    private fun file(path: String, text: String = ""): VirtualFile {
        val directory = VfsUtil.createDirectories("${project.basePath}/$path".substringBeforeLast('/'))
        return WriteAction.compute<VirtualFile, Throwable> {
            directory.findOrCreateChildData(this, path.substringAfterLast('/')).also { VfsUtil.saveText(it, text) }
        }
    }

    fun testProviderIsRegistered() {
        assertTrue(
            ExtensionPointName<LspServerSupportProvider>("com.intellij.platform.lsp.serverSupportProvider")
                .extensionList.any { it is BloodLspServerSupportProvider },
        )
    }

    fun testRoots() {
        val loose = file("loose.blood")
        file("one/package.blood")
        val one = file("one/src/main.blood")
        file("ws/workspace.blood")
        file("ws/pkg/package.blood")
        val inWorkspace = file("ws/pkg/main.blood")
        assertEquals(loose.parent, bloodRoot(project, loose))
        assertEquals(one.parent.parent, bloodRoot(project, one))
        assertEquals(inWorkspace.parent.parent, bloodRoot(project, inWorkspace))
        val outside = Files.createTempFile("outside", ".blood")
        assertNull(bloodRoot(project, LocalFileSystem.getInstance().refreshAndFindFileByNioFile(outside)!!))
        Files.delete(outside)
    }

    fun testInstalledExecutable() {
        val home = FileUtil.createTempDirectory("home", null).toPath()
        assertNull(installedBlood(home))
        val executable = Files.createDirectories(home.resolve(".blood/bin")).resolve("blood")
        Files.createFile(executable)
        assertNull("not executable", installedBlood(home))
        executable.toFile().setExecutable(true)
        assertEquals(executable, installedBlood(home))
    }

    fun testOtherFilesDoNotStartTheServer() {
        val started = mutableListOf<LspServerDescriptor>()
        val starter = object : LspServerSupportProvider.LspServerStarter {
            override fun ensureServerStarted(descriptor: LspServerDescriptor) { started += descriptor }
        }
        BloodLspServerSupportProvider().fileOpened(project, file("notes.txt"), starter)
        assertEmpty(started)
        BloodLspServerSupportProvider().fileOpened(project, file("a.blood"), starter)
        assertEquals(if (findBlood() == null) 0 else 1, started.size)
    }

    /** Opening a file must start the installed `blood lsp`, which then answers requests. Passes trivially without `blood`. */
    fun testServerAnswersHover() {
        if (findBlood() == null) return
        file("demo/package.blood", "Package {\n    name: \"demo\"\n}\n")
        val source = file("demo/main.blood", "namespace demo\n\nfn answer() -> u8 {\n    42\n}\n")
        PsiTestUtil.addContentRoot(module, source.parent)
        FileEditorManager.getInstance(project).openFile(source, true)

        val manager = LspServerManager.getInstance(project)
        try {
            fun running() = manager.getServersForProvider(BloodLspServerSupportProvider::class.java)
                .firstOrNull { it.state == LspServerState.Running }
            PlatformTestUtil.waitWithEventsDispatching("blood lsp did not start", { running() != null }, 20)
            val server = running()!!
            fun hover() = server.sendRequestSync(5_000) {
                it.textDocumentService.hover(HoverParams(server.getDocumentIdentifier(source), Position(2, 4)))
            }
            // Null until the server has checked the package.
            PlatformTestUtil.waitWithEventsDispatching("no hover", { hover()?.toString()?.contains("answer") == true }, 20)
        } finally {
            manager.stopServers(BloodLspServerSupportProvider::class.java)
        }
    }
}
