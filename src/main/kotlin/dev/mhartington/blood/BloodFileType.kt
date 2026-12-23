package dev.mhartington.blood

import com.intellij.openapi.fileTypes.LanguageFileType
import com.intellij.openapi.util.IconLoader
import javax.swing.Icon

/** `.blood` sources, including the `package.blood` and `workspace.blood` manifests. */
class BloodFileType private constructor() : LanguageFileType(BloodLanguage) {
    override fun getName(): String = "Blood"
    override fun getDescription(): String = "Blood source file"
    override fun getDefaultExtension(): String = "blood"
    override fun getIcon(): Icon = ICON

    companion object {
        @JvmField
        val INSTANCE: BloodFileType = BloodFileType()

        private val ICON: Icon = IconLoader.getIcon("/icons/blood.svg", BloodFileType::class.java)
    }
}
