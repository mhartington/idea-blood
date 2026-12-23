package dev.mhartington.blood

import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.openapi.fileTypes.SyntaxHighlighterFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors as Default
import dev.mhartington.blood.BloodTokenTypes as T

class BloodSyntaxHighlighterFactory : SyntaxHighlighterFactory() {
    override fun getSyntaxHighlighter(project: Project?, virtualFile: VirtualFile?): SyntaxHighlighter =
        BloodSyntaxHighlighter()
}

class BloodSyntaxHighlighter : SyntaxHighlighterBase() {
    override fun getHighlightingLexer(): Lexer = BloodLexer()

    override fun getTokenHighlights(tokenType: IElementType?): Array<TextAttributesKey> = pack(KEYS[tokenType])

    internal companion object {
        private val STRING = createTextAttributesKey("BLOOD_STRING", Default.STRING)
        private val INTERPOLATION = createTextAttributesKey("BLOOD_INTERPOLATION", Default.VALID_STRING_ESCAPE)
        private val BRACES = createTextAttributesKey("BLOOD_BRACES", Default.BRACES)
        private val BRACKETS = createTextAttributesKey("BLOOD_BRACKETS", Default.BRACKETS)
        private val PARENTHESES = createTextAttributesKey("BLOOD_PARENTHESES", Default.PARENTHESES)
        private val LINE_COMMENT = createTextAttributesKey("BLOOD_LINE_COMMENT", Default.LINE_COMMENT)

        val KEYS: Map<IElementType, TextAttributesKey> = mapOf(
            T.SHEBANG to LINE_COMMENT,
            T.LINE_COMMENT to LINE_COMMENT,
            T.DOC_COMMENT to createTextAttributesKey("BLOOD_DOC_COMMENT", Default.DOC_COMMENT),
            T.KEYWORD to createTextAttributesKey("BLOOD_KEYWORD", Default.KEYWORD),
            T.PRIMITIVE_TYPE to createTextAttributesKey("BLOOD_PRIMITIVE_TYPE", Default.KEYWORD),
            T.IDENTIFIER to createTextAttributesKey("BLOOD_IDENTIFIER", Default.IDENTIFIER),
            T.TYPE_NAME to createTextAttributesKey("BLOOD_TYPE_NAME", Default.CLASS_NAME),
            T.VARIANT to createTextAttributesKey("BLOOD_VARIANT", Default.STATIC_FIELD),
            T.CONSTANT to createTextAttributesKey("BLOOD_CONSTANT", Default.CONSTANT),
            T.FUNCTION_DECLARATION to createTextAttributesKey("BLOOD_FUNCTION_DECLARATION", Default.FUNCTION_DECLARATION),
            T.FUNCTION_CALL to createTextAttributesKey("BLOOD_FUNCTION_CALL", Default.FUNCTION_CALL),
            T.ATTRIBUTE to createTextAttributesKey("BLOOD_ATTRIBUTE", Default.METADATA),
            T.NUMBER to createTextAttributesKey("BLOOD_NUMBER", Default.NUMBER),
            T.CHAR to createTextAttributesKey("BLOOD_CHAR", Default.STRING),
            T.STRING_START to STRING,
            T.STRING to STRING,
            T.STRING_END to STRING,
            T.STRING_ESCAPE to createTextAttributesKey("BLOOD_STRING_ESCAPE", Default.VALID_STRING_ESCAPE),
            T.INVALID_ESCAPE to createTextAttributesKey("BLOOD_INVALID_ESCAPE", Default.INVALID_STRING_ESCAPE),
            T.INTERPOLATION_NAME to INTERPOLATION,
            T.INTERPOLATION_START to INTERPOLATION,
            T.INTERPOLATION_END to INTERPOLATION,
            T.LPAREN to PARENTHESES,
            T.RPAREN to PARENTHESES,
            T.LBRACE to BRACES,
            T.RBRACE to BRACES,
            T.LBRACKET to BRACKETS,
            T.RBRACKET to BRACKETS,
            T.COMMA to createTextAttributesKey("BLOOD_COMMA", Default.COMMA),
            T.SEMICOLON to createTextAttributesKey("BLOOD_SEMICOLON", Default.SEMICOLON),
            T.COLON to createTextAttributesKey("BLOOD_COLON", Default.OPERATION_SIGN),
            T.DOT to createTextAttributesKey("BLOOD_DOT", Default.DOT),
            T.OPERATOR to createTextAttributesKey("BLOOD_OPERATOR", Default.OPERATION_SIGN),
            TokenType.BAD_CHARACTER to HighlighterColors.BAD_CHARACTER,
        )
    }
}
