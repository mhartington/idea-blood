package dev.mhartington.blood

import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet

class BloodTokenType(debugName: String) : IElementType(debugName, BloodLanguage)

object BloodTokenTypes {
    @JvmField val SHEBANG = BloodTokenType("SHEBANG")
    @JvmField val LINE_COMMENT = BloodTokenType("LINE_COMMENT")
    @JvmField val DOC_COMMENT = BloodTokenType("DOC_COMMENT")

    @JvmField val KEYWORD = BloodTokenType("KEYWORD")
    @JvmField val PRIMITIVE_TYPE = BloodTokenType("PRIMITIVE_TYPE")

    @JvmField val IDENTIFIER = BloodTokenType("IDENTIFIER")
    @JvmField val TYPE_NAME = BloodTokenType("TYPE_NAME")
    @JvmField val VARIANT = BloodTokenType("VARIANT")
    @JvmField val CONSTANT = BloodTokenType("CONSTANT")
    @JvmField val FUNCTION_DECLARATION = BloodTokenType("FUNCTION_DECLARATION")
    @JvmField val FUNCTION_CALL = BloodTokenType("FUNCTION_CALL")
    @JvmField val ATTRIBUTE = BloodTokenType("ATTRIBUTE")

    @JvmField val NUMBER = BloodTokenType("NUMBER")
    @JvmField val CHAR = BloodTokenType("CHAR")
    /** The opening `"`, `b"`, `c"` or `"""` of a string. Raw strings are a single [STRING] token. */
    @JvmField val STRING_START = BloodTokenType("STRING_START")
    @JvmField val STRING = BloodTokenType("STRING")
    /** The `"` or `"""` that closes a [STRING_START]. */
    @JvmField val STRING_END = BloodTokenType("STRING_END")
    @JvmField val STRING_ESCAPE = BloodTokenType("STRING_ESCAPE")
    @JvmField val INVALID_ESCAPE = BloodTokenType("INVALID_ESCAPE")

    /** `$name` and `$(name)`, in strings and in quotes. */
    @JvmField val INTERPOLATION_NAME = BloodTokenType("INTERPOLATION_NAME")
    /** `${` */
    @JvmField val INTERPOLATION_START = BloodTokenType("INTERPOLATION_START")
    /** The `}` that closes `${`. */
    @JvmField val INTERPOLATION_END = BloodTokenType("INTERPOLATION_END")

    @JvmField val LPAREN = BloodTokenType("LPAREN")
    @JvmField val RPAREN = BloodTokenType("RPAREN")
    @JvmField val LBRACE = BloodTokenType("LBRACE")
    @JvmField val RBRACE = BloodTokenType("RBRACE")
    @JvmField val LBRACKET = BloodTokenType("LBRACKET")
    @JvmField val RBRACKET = BloodTokenType("RBRACKET")
    @JvmField val COMMA = BloodTokenType("COMMA")
    @JvmField val SEMICOLON = BloodTokenType("SEMICOLON")
    @JvmField val COLON = BloodTokenType("COLON")
    @JvmField val DOT = BloodTokenType("DOT")
    @JvmField val OPERATOR = BloodTokenType("OPERATOR")

    @JvmField val COMMENTS = TokenSet.create(SHEBANG, LINE_COMMENT, DOC_COMMENT)
    @JvmField val STRING_PARTS = TokenSet.create(STRING_START, STRING, STRING_END, STRING_ESCAPE, INVALID_ESCAPE)
    @JvmField val STRINGS = TokenSet.orSet(STRING_PARTS, TokenSet.create(CHAR))
}
