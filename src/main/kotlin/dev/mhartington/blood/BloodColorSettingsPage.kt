package dev.mhartington.blood

import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.options.colors.AttributesDescriptor
import com.intellij.openapi.options.colors.ColorDescriptor
import com.intellij.openapi.options.colors.ColorSettingsPage
import com.intellij.psi.tree.IElementType
import javax.swing.Icon
import dev.mhartington.blood.BloodTokenTypes as T

class BloodColorSettingsPage : ColorSettingsPage {
    override fun getDisplayName(): String = "Blood"
    override fun getIcon(): Icon = BloodFileType.INSTANCE.icon
    override fun getHighlighter(): SyntaxHighlighter = BloodSyntaxHighlighter()
    override fun getAttributeDescriptors(): Array<AttributesDescriptor> = DESCRIPTORS
    override fun getColorDescriptors(): Array<ColorDescriptor> = ColorDescriptor.EMPTY_ARRAY
    override fun getAdditionalHighlightingTagToDescriptorMap(): Map<String, TextAttributesKey>? = null
    override fun getDemoText(): String = DEMO

    private companion object {
        fun describe(name: String, type: IElementType) =
            AttributesDescriptor(name, BloodSyntaxHighlighter.KEYS.getValue(type))

        val DESCRIPTORS = arrayOf(
            describe("Keyword", T.KEYWORD),
            describe("Attribute", T.ATTRIBUTE),
            describe("Number", T.NUMBER),
            describe("Character", T.CHAR),
            describe("Comments//Line comment", T.LINE_COMMENT),
            describe("Comments//Doc comment", T.DOC_COMMENT),
            describe("Names//Identifier", T.IDENTIFIER),
            describe("Names//Constant", T.CONSTANT),
            describe("Names//Function declaration", T.FUNCTION_DECLARATION),
            describe("Names//Function call", T.FUNCTION_CALL),
            describe("Types//Primitive type", T.PRIMITIVE_TYPE),
            describe("Types//Type name", T.TYPE_NAME),
            describe("Types//Enum variant", T.VARIANT),
            describe("Strings//String", T.STRING),
            describe("Strings//Escape sequence", T.STRING_ESCAPE),
            describe("Strings//Invalid escape sequence", T.INVALID_ESCAPE),
            describe("Strings//Interpolation", T.INTERPOLATION_NAME),
            describe("Braces and operators//Braces", T.LBRACE),
            describe("Braces and operators//Brackets", T.LBRACKET),
            describe("Braces and operators//Parentheses", T.LPAREN),
            describe("Braces and operators//Operator", T.OPERATOR),
            describe("Braces and operators//Comma", T.COMMA),
            describe("Braces and operators//Semicolon", T.SEMICOLON),
            describe("Braces and operators//Colon", T.COLON),
            describe("Braces and operators//Dot", T.DOT),
        )

        val DEMO = """
            namespace demo;

            priv const MAX_NAME: u64 = 0x20

            /// Why a greeting was refused.
            @derive(Copy)
            pub enum Refusal { Empty, TooLong { len: u64 } }

            // Names longer than MAX_NAME are refused.
            pub fn greet(name: str) -> str fails { Refusal } {
                if name.is_empty() { fail .Empty }
                if name.len() > MAX_NAME { fail .TooLong { len: name.len() } }
                "Hello, ${'$'}name (${'$'}{name.len() + 1})!\n"
            }

            test "greets by name" {
                let text = try { greet("Ada")? } catch { Refusal.Empty => "", Refusal.TooLong { .. } => "?" }
                assert text.byte(0) == 'H'
                for n in [1u64, 2] { assert n < 3 }
            }
        """.trimIndent()
    }
}
