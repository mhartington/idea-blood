package dev.mhartington.blood

/** Word classes, following `compiler/syntax/parse/token/kinds.blood` in anomalyco/blood. */
internal object BloodWords {
    /** Reserved everywhere; `r#name` is the only way to use one as an identifier. */
    val RESERVED = setOf(
        "_", "namespace", "priv", "fn", "struct", "enum", "const", "test", "requires", "ensures", "view", "mut",
        "move", "let", "if", "else", "match", "loop", "for", "recur", "continue", "while", "return", "break",
        "region", "self", "Self", "true", "false",
    )

    /** Reserved words whose expression ends at `{`, so the word before that brace is a name. */
    val CONDITION_HEADS = setOf("if", "while", "match", "for")

    // Everything below is contextual: the word is a keyword only in front of what its syntax expects.

    /** Keywords in front of `{`: `fork { }`, `scope { }`. */
    val BLOCK_HEADS = setOf("quote", "all", "race", "race_ok", "fork", "scope")

    /** Keywords in front of an attached `(`: `scope(max_concurrency = 4) { }`. */
    val PAREN_HEADS = setOf("scope", "with_timeout")

    /** Clauses after a signature or expression: `needs { Fs }`, `fails E`, `from a, b`. */
    val CLAUSES = setOf("needs", "fails", "from", "catch")

    /** Keywords in front of another word: `pub fn`, `layer Name`, `default fn`. */
    val DECLARATORS = setOf(
        "extern", "service", "layer", "bundle", "default", "trait", "impl", "type", "linear", "shareable", "pub",
        "prop", "dyn", "where", "as", "copy",
    )

    /** Keywords in front of any expression: `try f()`, `defer { }`, `assert !x`. */
    val PREFIXES = setOf("assert", "fail", "try", "provide", "defer", "errdefer")

    /** Infix keywords: `x is .Some(v)`, `for x in xs`. */
    val INFIXES = setOf("is", "in")

    val SCALARS = setOf(
        "bool", "str", "u8", "u16", "u32", "u64", "i8", "i16", "i32", "i64", "f16", "f32", "f64",
    )

    /** Primitive only when applied: `buf<T>`, `simd<f32, 8>`. */
    val GENERIC_PRIMITIVES = setOf("buf", "simd")
}
