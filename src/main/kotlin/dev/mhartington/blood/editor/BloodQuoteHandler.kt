package dev.mhartington.blood.editor

import com.intellij.codeInsight.editorActions.QuoteHandler
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.highlighter.HighlighterIterator
import com.intellij.psi.TokenType
import dev.mhartington.blood.BloodTokenTypes as T

/**
 * Closes `"`, `b"`, `c"`, `r"` and `'`.
 *
 * Block strings are left alone, because their closer belongs on a line of its own.
 */
class BloodQuoteHandler : QuoteHandler {
    override fun isOpeningQuote(iterator: HighlighterIterator, offset: Int): Boolean = when (iterator.tokenType) {
        T.STRING_START -> !iterator.text().endsWith("\"\"\"") && offset == iterator.end - 1
        T.STRING -> iterator.text().startsWith("r\"") && offset == iterator.start + 1
        TokenType.BAD_CHARACTER, T.CHAR -> iterator.text()[0] == '\'' && offset == iterator.start
        else -> false
    }

    override fun isClosingQuote(iterator: HighlighterIterator, offset: Int): Boolean = when (iterator.tokenType) {
        T.STRING_END -> iterator.end - iterator.start == 1
        T.STRING -> iterator.text().startsWith("r\"") && offset == iterator.end - 1 && offset > iterator.start + 1
        T.CHAR -> offset == iterator.end - 1
        // The second quote of an empty `''`.
        TokenType.BAD_CHARACTER -> offset > 0 && iterator.text() == "'" && iterator.document.charsSequence[offset - 1] == '\''
        else -> false
    }

    /**
     * A string may span lines, so an unclosed one swallows the file up to the next quote and looks closed.
     * Go by what follows the caret instead.
     */
    override fun hasNonClosedLiteral(editor: Editor, iterator: HighlighterIterator, offset: Int): Boolean {
        val next = editor.document.charsSequence.getOrNull(offset + 1) ?: return true
        return next.isWhitespace() || next in ")]},;:."
    }

    override fun isInsideLiteral(iterator: HighlighterIterator): Boolean = iterator.tokenType in T.STRINGS

    private fun HighlighterIterator.text(): String = document.charsSequence.subSequence(start, end).toString()
}
