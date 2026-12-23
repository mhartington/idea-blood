package dev.mhartington.blood

import com.intellij.ide.actions.CreateFileFromTemplateAction
import com.intellij.ide.actions.CreateFileFromTemplateDialog
import com.intellij.ide.fileTemplates.FileTemplate
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiDirectory
import com.intellij.psi.PsiFile

class NewBloodFileAction :
    CreateFileFromTemplateAction("Blood File", "Create a Blood source file", BloodFileType.INSTANCE.icon), DumbAware {

    override fun buildDialog(project: Project, directory: PsiDirectory, builder: CreateFileFromTemplateDialog.Builder) {
        builder.setTitle("New Blood File").addKind("Blood file", BloodFileType.INSTANCE.icon, TEMPLATE)
    }

    override fun getActionName(directory: PsiDirectory?, newName: String, templateName: String?): String =
        "Create Blood File $newName"

    override fun createFileFromTemplate(name: String, template: FileTemplate, dir: PsiDirectory): PsiFile? =
        createFileFromTemplate(name, template, dir, null, true, mapOf("NAMESPACE" to bloodNamespace(dir.virtualFile)))

    companion object {
        const val TEMPLATE = "Blood File"
    }
}

/** The namespace for a new file in [directory]: its package's name, or the directory's without a package. */
internal fun bloodNamespace(directory: VirtualFile): String {
    val manifest = generateSequence(directory) { it.parent }.firstNotNullOfOrNull { it.findChild("package.blood") }
    val declared = manifest?.let { PACKAGE_NAME.find(VfsUtilCore.loadText(it))?.groupValues?.get(1) }
    // Package names may be dotted, like namespaces: `ui.app`. A dot in a directory name means nothing.
    val parts = declared?.split('.') ?: listOf(directory.name)
    return parts.joinToString(".") { part ->
        val name = part.replace(Regex("[^A-Za-z0-9_]"), "_")
        if (name.isEmpty() || name[0].isDigit()) "_$name" else name
    }
}

private val PACKAGE_NAME = Regex("""^\s*(?:Package\s*\{\s*)?name\s*:\s*"([^"]+)"""", RegexOption.MULTILINE)
