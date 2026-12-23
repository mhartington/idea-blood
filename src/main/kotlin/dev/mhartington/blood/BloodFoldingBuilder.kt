package dev.mhartington.blood

import com.intellij.lang.ASTNode
import com.intellij.lang.folding.FoldingBuilderEx
import com.intellij.lang.folding.FoldingDescriptor
import com.intellij.openapi.editor.Document
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import dev.mhartington.blood.BloodTokenTypes as T

/** Folds multi-line `{}` blocks, block strings, and runs of `///` lines. */
class BloodFoldingBuilder : FoldingBuilderEx(), DumbAware {
    private class Opener(val node: ASTNode, val type: IElementType)

    override fun buildFoldRegions(root: PsiElement, document: Document, quick: Boolean): Array<FoldingDescriptor> {
        val regions = mutableListOf<FoldingDescriptor>()
        fun fold(first: ASTNode, last: ASTNode, placeholder: String) {
            val range = TextRange(first.startOffset, last.startOffset + last.textLength)
            if (range.endOffset > document.textLength) return
            if (document.getLineNumber(range.startOffset) == document.getLineNumber(range.endOffset)) return
            regions += FoldingDescriptor(first, range, null, placeholder)
        }

        val openers = ArrayDeque<Opener>()
        var firstDoc: ASTNode? = null
        var lastDoc: ASTNode? = null
        fun endDocs() {
            firstDoc?.let { fold(it, lastDoc!!, it.text.trimEnd() + " ...") }
            firstDoc = null
        }

        var node = root.node.firstChildNode
        while (node != null) {
            val type = node.elementType
            if (type == T.DOC_COMMENT) {
                if (firstDoc == null) firstDoc = node
                lastDoc = node
            } else if (type != TokenType.WHITE_SPACE || node.text.count { it == '\n' } > 1) {
                endDocs()
            }
            when (type) {
                T.LBRACE, T.INTERPOLATION_START, T.STRING_START -> openers.addLast(Opener(node, type))
                T.RBRACE, T.INTERPOLATION_END, T.STRING_END -> {
                    val opener = openers.lastOrNull()
                    if (opener != null && opener.type == OPENER_OF[type]) {
                        openers.removeLast()
                        if (type == T.RBRACE) fold(opener.node, node, "{...}")
                        if (type == T.STRING_END && node.textLength == 3) fold(opener.node, node, "\"\"\"...\"\"\"")
                    }
                }
            }
            node = node.treeNext
        }
        endDocs()
        return regions.toTypedArray()
    }

    override fun getPlaceholderText(node: ASTNode): String = "..."
    override fun isCollapsedByDefault(node: ASTNode): Boolean = false

    private companion object {
        val OPENER_OF = mapOf(
            T.RBRACE to T.LBRACE,
            T.INTERPOLATION_END to T.INTERPOLATION_START,
            T.STRING_END to T.STRING_START,
        )
    }
}
