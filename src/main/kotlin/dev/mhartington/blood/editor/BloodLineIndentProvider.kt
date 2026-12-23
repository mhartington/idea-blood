package dev.mhartington.blood.editor

import com.intellij.application.options.CodeStyle
import com.intellij.lang.Language
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.project.Project
import com.intellij.psi.codeStyle.lineIndent.LineIndentProvider
import com.intellij.psi.tree.TokenSet
import com.intellij.util.text.CharArrayUtil
import dev.mhartington.blood.BloodFileType
import dev.mhartington.blood.BloodLanguage
import dev.mhartington.blood.BloodTokenTypes as T

/**
 * Indents a line by its brackets: one level inside an opener left open on the previous line, level with the
 * opener for a closer, and otherwise level with the previous line.
 */
class BloodLineIndentProvider : LineIndentProvider {
    override fun isSuitableFor(language: Language?): Boolean = language == BloodLanguage

    override fun getLineIndent(project: Project, editor: Editor, language: Language?, offset: Int): String? {
        val highlighter = (editor as? EditorEx)?.highlighter ?: return null
        val document = editor.document
        val text = document.charsSequence
        val lineStart = document.getLineStartOffset(document.getLineNumber(offset))
        if (lineStart == 0) return ""

        val first = CharArrayUtil.shiftForward(text, lineStart, " \t")
        if (first < text.length) {
            val at = highlighter.createIterator(first)
            // Whitespace inside a string is part of its value.
            if (!at.atEnd() && at.tokenType in T.STRING_PARTS && at.start < lineStart) return LineIndentProvider.DO_NOT_ADJUST
        }

        fun indentOf(position: Int): String {
            val start = document.getLineStartOffset(document.getLineNumber(position))
            return text.substring(start, CharArrayUtil.shiftForward(text, start, " \t"))
        }

        val startsWithCloser =
            first < text.length && highlighter.createIterator(first).let { !it.atEnd() && it.tokenType in CLOSERS }
        val previous = CharArrayUtil.shiftBackward(text, lineStart - 1, " \t\r\n")
        if (previous < 0) return ""
        // The line to align with; moves up to where the brackets closed on it were opened.
        var reference = document.getLineStartOffset(document.getLineNumber(previous))
        var depth = 0
        val iterator = highlighter.createIterator(previous)
        while (!iterator.atEnd() && (startsWithCloser || depth > 0 || iterator.end > reference)) {
            when (iterator.tokenType) {
                in CLOSERS -> depth++
                in OPENERS -> {
                    if (depth == 0) {
                        val outer = indentOf(iterator.start)
                        return if (startsWithCloser) outer else outer + oneLevel(project)
                    }
                    depth--
                    if (depth == 0 && iterator.start < reference) {
                        reference = document.getLineStartOffset(document.getLineNumber(iterator.start))
                    }
                }
            }
            iterator.retreat()
        }
        return indentOf(reference)
    }

    private fun oneLevel(project: Project): String {
        val options = CodeStyle.getSettings(project).getIndentOptions(BloodFileType.INSTANCE)
        return if (options.USE_TAB_CHARACTER) "\t" else " ".repeat(options.INDENT_SIZE)
    }

    private companion object {
        val OPENERS = TokenSet.create(T.LBRACE, T.LPAREN, T.LBRACKET, T.INTERPOLATION_START)
        val CLOSERS = TokenSet.create(T.RBRACE, T.RPAREN, T.RBRACKET, T.INTERPOLATION_END)
    }
}
