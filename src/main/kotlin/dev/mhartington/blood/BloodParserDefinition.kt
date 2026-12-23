package dev.mhartington.blood

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.extapi.psi.PsiFileBase
import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.fileTypes.FileType
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet

class BloodFile(viewProvider: FileViewProvider) : PsiFileBase(viewProvider, BloodLanguage) {
    override fun getFileType(): FileType = BloodFileType.INSTANCE
}

/** Gives Blood files their own PSI: one flat list of tokens, with no grammar. */
class BloodParserDefinition : ParserDefinition {
    override fun createLexer(project: Project?): Lexer = BloodLexer()

    override fun createParser(project: Project?): PsiParser = PsiParser { root, builder ->
        val file = builder.mark()
        while (!builder.eof()) builder.advanceLexer()
        file.done(root)
        builder.treeBuilt
    }

    override fun getFileNodeType(): IFileElementType = FILE
    override fun getCommentTokens(): TokenSet = BloodTokenTypes.COMMENTS
    override fun getStringLiteralElements(): TokenSet = BloodTokenTypes.STRINGS
    override fun createElement(node: ASTNode): PsiElement = ASTWrapperPsiElement(node)
    override fun createFile(viewProvider: FileViewProvider): PsiFile = BloodFile(viewProvider)

    private companion object {
        val FILE = IFileElementType("BLOOD_FILE", BloodLanguage)
    }
}
