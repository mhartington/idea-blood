package dev.mhartington.blood

import com.intellij.psi.TokenType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class BloodLexerTest {
    private fun lex(text: String): List<Pair<String, String>> = buildList {
        val lexer = BloodLexer()
        lexer.start(text)
        var expectedStart = 0
        while (true) {
            val type = lexer.tokenType ?: break
            assertEquals("tokens must be contiguous", expectedStart, lexer.tokenStart)
            assertTrue("token must not be empty at $expectedStart", lexer.tokenEnd > lexer.tokenStart)
            expectedStart = lexer.tokenEnd
            add(type.toString() to lexer.tokenText)
            lexer.advance()
        }
        assertEquals("tokens must cover the text", text.length, expectedStart)
    }

    private fun texts(source: String, type: String) = lex(source).filter { it.first == type }.map { it.second }

    private fun assertKeywords(source: String, vararg expected: String) =
        assertEquals(source, expected.toList(), texts(source, "KEYWORD"))

    private fun assertTokens(source: String, vararg expected: String) = assertEquals(
        source,
        expected.toList(),
        lex(source).filter { it.first != TokenType.WHITE_SPACE.toString() }.map { "${it.first} ${it.second}" },
    )

    @Test
    fun comments() {
        assertTokens("// a\n/// b\n//// c", "LINE_COMMENT // a", "DOC_COMMENT /// b", "DOC_COMMENT //// c")
        assertTokens("#!/usr/bin/env blood\n", "SHEBANG #!/usr/bin/env blood")
        assertEquals(listOf("/*"), texts("/* no */", "BAD_CHARACTER").take(1))
    }

    @Test
    fun declaration() = assertTokens(
        "pub fn Style.of<T>(x: u64) -> Vec<T> needs { Fs } fails E {}",
        "KEYWORD pub", "KEYWORD fn", "TYPE_NAME Style", "DOT .", "FUNCTION_DECLARATION of",
        "OPERATOR <", "TYPE_NAME T", "OPERATOR >", "LPAREN (", "IDENTIFIER x", "COLON :", "PRIMITIVE_TYPE u64", "RPAREN )",
        "OPERATOR ->", "TYPE_NAME Vec", "OPERATOR <", "TYPE_NAME T", "OPERATOR >",
        "KEYWORD needs", "LBRACE {", "TYPE_NAME Fs", "RBRACE }", "KEYWORD fails", "TYPE_NAME E", "LBRACE {", "RBRACE }",
    )

    @Test
    fun contextualWordsAsKeywords() {
        assertKeywords("fork { try f()? } catch { E {} => fail .Bad }", "fork", "try", "catch", "fail")
        assertKeywords("scope(max_concurrency = 4) { all { } }", "scope", "all")
        assertKeywords("f: |T| -> U from { f }", "from")
        assertKeywords("if x is .Some(v) { }\nfor i in [1] { }", "if", "is", "for", "in")
        assertKeywords("impl<T: Show> Show for T { }", "impl", "for")
        assertKeywords("default fn f() {}\nextern service S {}\nprop \"p\"(x: u8) {}", "default", "fn", "extern", "service", "prop")
        assertKeywords("defer { }\nassert !ok\nlet v = race { }", "defer", "assert", "let", "race")
    }

    @Test
    fun contextualWordsAsNames() {
        assertKeywords("from: u64, type: str, needs: bool, all, scope, copy)")
        assertKeywords("x.default(), a.type, b.scope { }")
        assertKeywords("if end <= from { }", "if")
        assertKeywords("match scope { }", "match")
        assertKeywords("if count > needs { }", "if")
        assertKeywords("let from = all.len() + scope", "let")
        assertKeywords("fn from(default: u8) { }", "fn")
        assertKeywords("if layer is .Top { }", "if", "is")
        assertKeywords("for r in from { }", "for", "in")
        assertKeywords("for v in mut all { }", "for", "in", "mut")
        assertKeywords("let .Some(d) = default else { }", "let", "else")
        assertKeywords("std.r#test.TempDir r#fn")
    }

    @Test
    fun names() {
        assertEquals(listOf("Some", "NotFound"), texts("f(.Some(x), Option.None, .NotFound)", "VARIANT"))
        assertEquals(listOf("MAX", "SPACES_8"), texts("std.u64.MAX + SPACES_8 + T", "CONSTANT"))
        assertEquals(listOf("u64", "buf", "simd", "f32"), texts("std.u64.x u64 buf buf<T> simd<f32, 8>", "PRIMITIVE_TYPE"))
        assertEquals(listOf("@derive", "@blood.Tokens", "@#1f2e"), texts("@derive(Copy) @blood.Tokens(a) @#1f2e", "ATTRIBUTE"))
        assertEquals(listOf("f", "g"), texts("f(x.g(y), h)", "FUNCTION_CALL"))
    }

    @Test
    fun numbers() {
        val numbers = listOf("0xFF_u8", "0b10", "0O17", "1_000u64", "1.5", "1e-3", "1.2_f64", "7f32")
        assertEquals(numbers, texts(numbers.joinToString(" "), "NUMBER"))
        assertEquals(listOf("0", "10"), texts("0..10", "NUMBER"))
        assertEquals(listOf("1", "0"), texts("pair.1.0", "NUMBER"))
    }

    @Test
    fun chars() {
        val chars = listOf("'a'", "'\\n'", "'\\''", "'\"'", "'$'", "'\\u{1F600}'", "'\uD83D\uDE00'")
        assertEquals(chars, texts(chars.joinToString(" "), "CHAR"))
        assertEquals(listOf("'"), texts("'ab", "BAD_CHARACTER"))
    }

    @Test
    fun interpolation() {
        assertTokens(
            "\"hi \$name $$5 \${f({ \"}\${x}\" })}!\" + y",
            "STRING_START \"", "STRING hi ", "INTERPOLATION_NAME \$name", "STRING  ", "STRING_ESCAPE $$", "STRING 5 ",
            "INTERPOLATION_START \${", "FUNCTION_CALL f", "LPAREN (", "LBRACE {",
            "STRING_START \"", "STRING }", "INTERPOLATION_START \${", "IDENTIFIER x", "INTERPOLATION_END }", "STRING_END \"",
            "RBRACE }", "RPAREN )", "INTERPOLATION_END }", "STRING !", "STRING_END \"", "OPERATOR +", "IDENTIFIER y",
        )
        assertEquals(listOf("\$(name)", "\$x"), texts("quote { \$(name) \$x }", "INTERPOLATION_NAME"))
    }

    @Test
    fun strings() {
        assertEquals(listOf("\\n", "\\x41", "\\u{41}"), texts("\"\\n\\x41\\u{41}\\q\"", "STRING_ESCAPE"))
        assertEquals(listOf("\\"), texts("\"\\q\"", "INVALID_ESCAPE"))
        assertTokens("r#\"a \"b\" \${c}\"# x", "STRING r#\"a \"b\" \${c}\"#", "IDENTIFIER x")
        assertTokens("b\"\$x\" y", "STRING_START b\"", "STRING \$x", "STRING_END \"", "IDENTIFIER y")
        assertTokens("\"\"\"\n  a \"q\" \"\"\" b\n  \"\"\" x", "STRING_START \"\"\"", "STRING \n  a \"q\" \"\"\" b\n  ", "STRING_END \"\"\"", "IDENTIFIER x")
        assertTokens("\"a\n// b\" c", "STRING_START \"", "STRING a\n// b", "STRING_END \"", "IDENTIFIER c")
    }

    @Test
    fun survivesTruncation() {
        val source = "fn f() { \"a\${g(r#\"x\"#, '\\u{41}')}\\x41\" }\n\"\"\"\n\$a \${b}\n\"\"\"\n@a.b 1.5e-3 .."
        for (end in 0..source.length) lex(source.substring(0, end))
    }

    /** Lexes every file of the checkout named by `BLOOD_CORPUS`; valid Blood must have no bad tokens. */
    @Test
    fun corpus() {
        val root = System.getenv("BLOOD_CORPUS").orEmpty()
        assumeTrue("BLOOD_CORPUS is not set", root.isNotEmpty())
        val files = File(root).walk().filter { it.isFile && it.extension == "blood" }.toList()
        assertTrue("no .blood files in $root", files.isNotEmpty())
        val bad = files.parallelStream().flatMap { file ->
            lex(file.readText().removePrefix("\uFEFF")).stream()
                .filter { it.first == "BAD_CHARACTER" || it.first == "INVALID_ESCAPE" }
                .map { "${file.relativeTo(File(root))}: ${it.first} ${it.second}" }
        }.toList()
        println("Lexed ${files.size} files, ${bad.size} bad tokens")
        assertEquals(bad.take(40).joinToString("\n"), 0, bad.size)
    }
}
