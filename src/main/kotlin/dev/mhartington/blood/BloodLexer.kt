package dev.mhartington.blood

import com.intellij.lexer.LexerBase
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import dev.mhartington.blood.BloodTokenTypes as T

/**
 * Highlighting lexer for Blood, following `compiler/syntax/parse/lex.blood` and
 * `parse/string/scan.blood` in anomalyco/blood.
 *
 * Unlike the compiler's lexer it never fails, splits strings around their escapes and `${}` holes,
 * and decides whether a contextual word is a keyword by looking at its neighbours.
 *
 * Strings and holes nest without limit, so [getState] can't encode the whole state. It is 0 exactly when
 * no context is pending, which is the only state the editor restarts from.
 */
class BloodLexer : LexerBase() {
    private enum class FrameKind { STRING, BLOCK_STRING, BYTES, HOLE }

    /** An open string or `${}` hole. [braces] counts the `{` still open inside a hole. */
    private class Frame(val kind: FrameKind, val braces: Int, val parent: Frame?) {
        val hash: Int = 31 * (31 * (parent?.hash ?: 7) + kind.ordinal) + braces
    }

    /** What the previous significant token says about the next word. */
    private enum class Context {
        NONE,
        /** After an attached `.`: a member. */
        MEMBER,
        /** After a `.` that starts an expression: an enum variant. */
        LEADING_DOT,
        /** After `fn`: the (possibly dotted) name being declared. */
        FN_NAME,
        /** After an operator or a word such as `if`, `in` or `mut`: an operand, so a clause can't start here. */
        OPERAND,
    }

    private var buffer: CharSequence = ""
    private var endOffset = 0
    private var tokenStart = 0
    private var tokenEnd = 0
    private var tokenType: IElementType? = null
    private var tokenState = 0

    private var frame: Frame? = null
    private var context = Context.NONE

    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
        this.buffer = buffer
        this.endOffset = endOffset
        tokenEnd = startOffset
        frame = null
        context = Context.NONE
        advance()
    }

    override fun getState(): Int = tokenState
    override fun getTokenType(): IElementType? = tokenType
    override fun getTokenStart(): Int = tokenStart
    override fun getTokenEnd(): Int = tokenEnd
    override fun getBufferSequence(): CharSequence = buffer
    override fun getBufferEnd(): Int = endOffset

    override fun advance() {
        tokenStart = tokenEnd
        tokenState = currentState()
        if (tokenStart >= endOffset) {
            tokenType = null
            return
        }
        tokenType = when (frame?.kind) {
            FrameKind.STRING, FrameKind.BLOCK_STRING, FrameKind.BYTES -> lexStringPart(frame!!)
            FrameKind.HOLE, null -> lexCode()
        }
    }

    private fun currentState(): Int {
        val open = frame ?: return context.ordinal
        return (31 * open.hash + context.ordinal) or Int.MIN_VALUE
    }

    // ---- Code -------------------------------------------------------------------------------------

    private fun lexCode(): IElementType {
        val c = at(tokenStart)
        if (isSpace(c)) {
            tokenEnd = skip(tokenStart, ::isSpace)
            return TokenType.WHITE_SPACE
        }
        if (c == '/' && at(tokenStart + 1) == '/') {
            tokenEnd = lineEnd(tokenStart)
            return if (at(tokenStart + 2) == '/') T.DOC_COMMENT else T.LINE_COMMENT
        }
        if (c == '#' && tokenStart == 0 && at(1) == '!') {
            tokenEnd = lineEnd(tokenStart)
            return T.SHEBANG
        }

        val before = context
        context = Context.NONE
        return when {
            c == 'r' && isWordStart(at(tokenStart + 2)) && at(tokenStart + 1) == '#' -> {
                tokenEnd = skip(tokenStart + 2, ::isWordPart)
                classifyName(tokenStart + 2, before)
            }
            c == 'r' && rawStringQuote(tokenStart) >= 0 -> lexRawString()
            (c == 'b' || c == 'c') && at(tokenStart + 1) == '"' -> openString(FrameKind.BYTES, 2)
            isWordStart(c) -> lexWord(before)
            isDigit(c) -> lexNumber(before)
            c == '"' ->
                if (at(tokenStart + 1) == '"' && at(tokenStart + 2) == '"') openString(FrameKind.BLOCK_STRING, 3)
                else openString(FrameKind.STRING, 1)
            c == '\'' -> lexChar()
            c == '@' -> lexAttribute()
            c == '$' -> lexHole() ?: token(1, T.OPERATOR)
            c == '.' -> lexDot(before)
            else -> lexPunctuation(c)
        }
    }

    private fun lexWord(before: Context): IElementType {
        tokenEnd = skip(tokenStart, ::isWordPart)
        val word = buffer.subSequence(tokenStart, tokenEnd).toString()
        if (word in BloodWords.RESERVED) {
            context = when (word) {
                "fn" -> Context.FN_NAME
                in BloodWords.CONDITION_HEADS, "mut", "move" -> Context.OPERAND
                else -> Context.NONE
            }
            return T.KEYWORD
        }
        if (before == Context.NONE || before == Context.OPERAND) {
            if (isContextualKeyword(word, before)) {
                if (word == "in") context = Context.OPERAND // `for x in from {` iterates over a name
                return T.KEYWORD
            }
            if (word in BloodWords.SCALARS) return T.PRIMITIVE_TYPE
            if (word in BloodWords.GENERIC_PRIMITIVES && at(tokenEnd) == '<') return T.PRIMITIVE_TYPE
        }
        return classifyName(tokenStart, before)
    }

    private fun isContextualKeyword(word: String, before: Context): Boolean {
        val attached = at(tokenEnd)
        val nextOffset = skip(tokenEnd) { it == ' ' || it == '\t' }
        val next = at(nextOffset)
        val spaced = nextOffset > tokenEnd
        val operand = before == Context.OPERAND
        return when (word) {
            in BloodWords.PREFIXES -> when (attached) {
                '.', ',', ':', ';', ')', ']', '}', '?' -> false
                else -> next != ',' && next != ')' && next != '}' && !(next == '=' && at(nextOffset + 1) != '>')
            }
            in BloodWords.INFIXES -> !operand && when {
                !spaced -> attached == '\n' || attached == '\r'
                else -> next != '=' && next != ',' && next != ')' && next != '}'
            }
            in BloodWords.CLAUSES -> !operand && spaced && (next == '{' || startsPlainWord(nextOffset))
            in BloodWords.DECLARATORS -> when {
                word == "impl" && attached == '<' -> true
                word == "prop" && next == '"' -> true
                else -> spaced && startsPlainWord(nextOffset)
            }
            else ->
                word in BloodWords.PAREN_HEADS && attached == '(' ||
                    word in BloodWords.BLOCK_HEADS && next == '{' && !operand
        }
    }

    /** Whether a word that can follow a keyword starts at [offset]: `type Id`, but not `type is .Id` or `type else`. */
    private fun startsPlainWord(offset: Int): Boolean {
        if (!isWordStart(at(offset))) return false
        val end = skip(offset, ::isWordPart)
        val word = buffer.subSequence(offset, end).toString()
        return word != "else" && word !in BloodWords.INFIXES
    }

    /** Classifies the name in `nameStart..tokenEnd`, which is known not to be a keyword. */
    private fun classifyName(nameStart: Int, before: Context): IElementType {
        val upper = at(nameStart) in 'A'..'Z'
        if (before == Context.FN_NAME) {
            if (at(tokenEnd) != '.') return T.FUNCTION_DECLARATION
            context = Context.FN_NAME
            return if (upper) T.TYPE_NAME else T.IDENTIFIER
        }
        return when {
            upper && before == Context.LEADING_DOT -> T.VARIANT
            upper && isConstantName(nameStart) -> T.CONSTANT
            upper -> T.TYPE_NAME
            at(tokenEnd) == '(' -> T.FUNCTION_CALL
            else -> T.IDENTIFIER
        }
    }

    /** `MAX`, `SPACES_8`; a single letter is a type parameter. */
    private fun isConstantName(nameStart: Int): Boolean =
        tokenEnd - nameStart > 1 && (nameStart until tokenEnd).none { buffer[it] in 'a'..'z' }

    private fun lexNumber(before: Context): IElementType {
        val radixDigit = at(tokenStart + 1)
        if (at(tokenStart) == '0' && radixDigit in "xXoObB") {
            tokenEnd = skip(tokenStart + 2, ::isWordPart)
            return T.NUMBER
        }
        var end = skip(tokenStart, ::isDecimalPart)
        // `pair.1.0` is two tuple indexes, not a fraction, and `0..n` is a range.
        if (before != Context.MEMBER && at(end) == '.' && isDigit(at(end + 1))) end = skip(end + 1, ::isDecimalPart)
        if (at(end) == 'e' || at(end) == 'E') {
            val digits = if (at(end + 1) == '+' || at(end + 1) == '-') end + 2 else end + 1
            if (isDigit(at(digits))) end = skip(digits, ::isDecimalPart)
        }
        tokenEnd = skip(end, ::isWordPart) // `u8`, `_f32`, ...
        return T.NUMBER
    }

    private fun lexChar(): IElementType {
        val content = tokenStart + 1
        val c = at(content)
        val close = when {
            c == '\\' -> escapeEnd(content).takeIf { it >= 0 } ?: return token(1, TokenType.BAD_CHARACTER)
            c == '\'' || c == '\n' || c == '\r' -> return token(1, TokenType.BAD_CHARACTER)
            c.isHighSurrogate() -> content + 2
            else -> content + 1
        }
        if (at(close) != '\'') return token(1, TokenType.BAD_CHARACTER)
        tokenEnd = close + 1
        return T.CHAR
    }

    /** `@derive`, `@blood.Tokens`, and `@#1f2e` hash pins. */
    private fun lexAttribute(): IElementType {
        if (at(tokenStart + 1) == '#') {
            tokenEnd = skip(tokenStart + 2) { isDigit(it) || it in 'a'..'f' }
            return if (tokenEnd > tokenStart + 2) T.ATTRIBUTE else TokenType.BAD_CHARACTER
        }
        var end = tokenStart + 1
        while (isWordStart(at(end))) {
            end = skip(end, ::isWordPart)
            if (at(end) != '.' || !isWordStart(at(end + 1))) break
            end++
        }
        tokenEnd = end
        return T.ATTRIBUTE
    }

    private fun lexDot(before: Context): IElementType {
        if (at(tokenStart + 1) == '.') {
            context = Context.OPERAND
            val third = at(tokenStart + 2)
            return token(if (third == '.' || third == '=') 3 else 2, T.OPERATOR)
        }
        context = when {
            before == Context.FN_NAME -> Context.FN_NAME
            tokenStart > 0 && (isWordPart(buffer[tokenStart - 1]) || buffer[tokenStart - 1] in ")]}>?\"'") -> Context.MEMBER
            else -> Context.LEADING_DOT
        }
        return token(1, T.DOT)
    }

    private fun lexPunctuation(c: Char): IElementType = when (c) {
        '(' -> token(1, T.LPAREN)
        ')' -> token(1, T.RPAREN)
        '[' -> token(1, T.LBRACKET)
        ']' -> token(1, T.RBRACKET)
        ',' -> token(1, T.COMMA)
        ';' -> token(1, T.SEMICOLON)
        ':' -> token(1, T.COLON)
        '{' -> {
            frame?.let { frame = Frame(it.kind, it.braces + 1, it.parent) }
            token(1, T.LBRACE)
        }
        '}' -> closeBrace()
        else -> lexOperator()
    }

    private fun closeBrace(): IElementType {
        val hole = frame ?: return token(1, T.RBRACE)
        if (hole.braces > 0) {
            frame = Frame(hole.kind, hole.braces - 1, hole.parent)
            return token(1, T.RBRACE)
        }
        frame = hole.parent
        return token(1, T.INTERPOLATION_END)
    }

    private fun lexOperator(): IElementType {
        // Blood has no block comments, and `#` starts no token.
        if (startsWith(tokenStart, "/*")) return token(2, TokenType.BAD_CHARACTER)
        val operator = OPERATORS.firstOrNull { startsWith(tokenStart, it) }
            ?: return token(1, TokenType.BAD_CHARACTER)
        context = when (operator) {
            // These end a type or introduce a block expression, so a clause or `fork {` may follow.
            "=", "=>", "->", "??", "?", "|", "||" -> Context.NONE
            // `Vec<T> needs {` closes a type; `a > needs {` compares.
            ">", ">>" -> if (tokenStart > 0 && isSpace(buffer[tokenStart - 1])) Context.OPERAND else Context.NONE
            else -> Context.OPERAND
        }
        return token(operator.length, T.OPERATOR)
    }

    // ---- Strings and holes ------------------------------------------------------------------------

    private fun openString(kind: FrameKind, openerLength: Int): IElementType {
        frame = Frame(kind, 0, frame)
        return token(openerLength, T.STRING_START)
    }

    private fun lexStringPart(string: Frame): IElementType {
        when (at(tokenStart)) {
            '\\' -> {
                val end = escapeEnd(tokenStart)
                if (end >= 0) {
                    tokenEnd = end
                    return T.STRING_ESCAPE
                }
                // Only `\` itself: the next character may be the quote or line break that ends something.
                return token(1, T.INVALID_ESCAPE)
            }
            '$' -> if (string.kind != FrameKind.BYTES) {
                if (at(tokenStart + 1) == '$') return token(2, T.STRING_ESCAPE)
                if (at(tokenStart + 1) != '(') lexHole()?.let { return it }
            }
        }

        var i = tokenStart
        while (i < endOffset) {
            val c = buffer[i]
            if (c == '"') {
                val closer = if (string.kind == FrameKind.BLOCK_STRING) 3 else 1
                if (closer == 1 || startsWith(i, "\"\"\"") && isFirstOnLine(i)) {
                    if (i > tokenStart) break
                    frame = string.parent
                    return token(closer, T.STRING_END)
                }
            } else if (i > tokenStart && (c == '\\' || c == '$' && string.kind != FrameKind.BYTES)) {
                break
            }
            i++
        }
        tokenEnd = i
        return T.STRING
    }

    /** `${`, `$name` or `$(name)` at the current `$`, or null when it starts none of them. */
    private fun lexHole(): IElementType? {
        val next = tokenStart + 1
        if (at(next) == '{') {
            frame = Frame(FrameKind.HOLE, 0, frame)
            return token(2, T.INTERPOLATION_START)
        }
        if (isWordStart(at(next))) {
            tokenEnd = skip(next, ::isWordPart)
            return T.INTERPOLATION_NAME
        }
        if (at(next) == '(' && isWordStart(at(next + 1))) {
            val close = skip(next + 1, ::isWordPart)
            if (at(close) == ')') {
                tokenEnd = close + 1
                return T.INTERPOLATION_NAME
            }
        }
        return null
    }

    /** The offset of the `"` in `r"`, `r#"`, ... at [start], or -1. */
    private fun rawStringQuote(start: Int): Int {
        val quote = skip(start + 1) { it == '#' }
        return if (at(quote) == '"') quote else -1
    }

    private fun lexRawString(): IElementType {
        val quote = rawStringQuote(tokenStart)
        val closer = "\"" + "#".repeat(quote - tokenStart - 1)
        var i = quote + 1
        while (i < endOffset && !startsWith(i, closer)) i++
        tokenEnd = minOf(i + closer.length, endOffset)
        return T.STRING
    }

    /** The end of the escape at [start], or -1 when the compiler would refuse it. */
    private fun escapeEnd(start: Int): Int = when (at(start + 1)) {
        '"', '\'', '\\', 'n', 'r', 't', '0' -> start + 2
        'x' -> if (isHex(at(start + 2)) && isHex(at(start + 3))) start + 4 else -1
        'u' -> {
            val digits = if (at(start + 3) == '+') start + 4 else start + 3
            val close = skip(digits, ::isHex)
            if (at(start + 2) == '{' && close > digits && at(close) == '}') close + 1 else -1
        }
        else -> -1
    }

    // ---- Scanning helpers -------------------------------------------------------------------------

    private fun token(length: Int, type: IElementType): IElementType {
        tokenEnd = tokenStart + length
        return type
    }

    /** The character at [offset], or NUL past the end. */
    private fun at(offset: Int): Char = if (offset < endOffset) buffer[offset] else '\u0000'

    private inline fun skip(from: Int, matches: (Char) -> Boolean): Int {
        var i = from
        while (i < endOffset && matches(buffer[i])) i++
        return i
    }

    private fun lineEnd(from: Int): Int = skip(from) { it != '\n' && it != '\r' }

    private fun startsWith(offset: Int, text: String): Boolean =
        offset + text.length <= endOffset && text.indices.all { buffer[offset + it] == text[it] }

    private fun isFirstOnLine(offset: Int): Boolean {
        var i = offset - 1
        while (i >= 0 && (buffer[i] == ' ' || buffer[i] == '\t')) i--
        return i < 0 || buffer[i] == '\n' || buffer[i] == '\r'
    }

    private companion object {
        /** Longest first, so the first match wins. */
        val OPERATORS = listOf(
            "<<=", ">>=",
            "->", "=>", "==", "!=", "<=", ">=", "<<", ">>", "&&", "||", "??",
            "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=",
            "+", "-", "*", "/", "%", "&", "|", "^", "!", "~", "=", "<", ">", "?",
        )

        fun isSpace(c: Char) = c == ' ' || c in '\t'..'\r'
        fun isDigit(c: Char) = c in '0'..'9'
        fun isDecimalPart(c: Char) = isDigit(c) || c == '_'
        fun isHex(c: Char) = isDigit(c) || c in 'a'..'f' || c in 'A'..'F'
        fun isWordStart(c: Char) = c in 'a'..'z' || c in 'A'..'Z' || c == '_'
        fun isWordPart(c: Char) = isWordStart(c) || isDigit(c)
    }
}
