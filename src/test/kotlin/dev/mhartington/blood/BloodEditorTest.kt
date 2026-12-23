package dev.mhartington.blood

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.highlighter.EditorHighlighter
import com.intellij.openapi.editor.highlighter.EditorHighlighterFactory
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import kotlin.random.Random

class BloodEditorTest : BasePlatformTestCase() {
    fun testFileTypeIsRegistered() {
        assertSame(BloodFileType.INSTANCE, myFixture.configureByText("package.blood", "Package { name: \"a\" }").virtualFile.fileType)
        assertNotNull(BloodFileType.INSTANCE.icon)
    }

    /** Re-highlighting after an edit must agree with highlighting the whole text from scratch. */
    fun testIncrementalHighlightingMatchesFull() {
        val source = """
            /// Doc
            pub fn Style.of(x: u64) -> str needs { Fs } fails E {
                let from = "hi ${'$'}x ${'$'}{f({ "in ${'$'}{x}" })}"
                if x <= from { fork { try g(.Some(1.5))? } catch { E {} => 'a' } }
            }
        """.trimIndent()
        val snippets = listOf("\"", "{", "}", "\${", "fn ", ".", " ", "\n", "\"\"\"\n", "//", "r#\"", "(", "<= ", "x", "\\")
        myFixture.configureByText("a.blood", source)
        val editor = myFixture.editor as EditorEx
        val document = editor.document
        val random = Random(42)
        repeat(1500) { step ->
            WriteCommandAction.runWriteCommandAction(project) {
                if (step % 25 == 0) document.setText(source)
                val offset = random.nextInt(document.textLength + 1)
                if (random.nextBoolean()) document.insertString(offset, snippets.random(random))
                else document.deleteString(offset, minOf(document.textLength, offset + random.nextInt(1, 4)))
            }
            val full = EditorHighlighterFactory.getInstance().createEditorHighlighter(project, myFixture.file.virtualFile)
            full.setText(document.immutableCharSequence)
            assertEquals("step $step:\n${document.text}", tokens(full), tokens(editor.highlighter))
        }
    }

    private fun tokens(highlighter: EditorHighlighter): List<String> = buildList {
        val iterator = highlighter.createIterator(0)
        while (!iterator.atEnd()) {
            add("${iterator.start}-${iterator.end} ${iterator.tokenType}")
            iterator.advance()
        }
    }
}
