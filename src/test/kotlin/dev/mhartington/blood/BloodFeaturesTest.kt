package dev.mhartington.blood

import com.intellij.codeInsight.generation.actions.CommentByLineCommentAction
import com.intellij.ide.fileTemplates.FileTemplateManager
import com.intellij.lang.LanguageParserDefinitions
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.codeInsight.highlighting.BraceMatchingUtil
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class BloodFeaturesTest : BasePlatformTestCase() {
    private val d = "$"

    private fun typing(before: String, typed: String, after: String) {
        myFixture.configureByText("a.blood", before)
        myFixture.type(typed)
        myFixture.checkResult(after)
    }

    fun testFlatPsi() {
        val text = "/// Doc\nfn f() { \"a${d}{x}\" } // c\n"
        val file = myFixture.configureByText("a.blood", text)
        assertInstanceOf(file, BloodFile::class.java)
        assertEquals(text, file.text)
        assertEquals(2, PsiTreeUtil.findChildrenOfType(file, PsiComment::class.java).size)
        assertEmpty(PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java))
        val definition = LanguageParserDefinitions.INSTANCE.forLanguage(BloodLanguage)
        assertTrue(definition.stringLiteralElements.contains(BloodTokenTypes.CHAR))
    }

    fun testLineComment() {
        myFixture.configureByText("a.blood", "<caret>let x = 1\n")
        myFixture.testAction(CommentByLineCommentAction())
        myFixture.checkResult("//let x = 1\n<caret>")
        myFixture.editor.caretModel.moveToOffset(0)
        myFixture.testAction(CommentByLineCommentAction())
        myFixture.checkResult("let x = 1\n<caret>")
    }

    fun testBraceMatching() {
        for ((text, open, close) in listOf(
            Triple("f({ [1] })", 1, 9),
            Triple("f({ [1] })", 2, 8),
            Triple("\"a${d}{f({})}b\"", 2, 9),
        )) {
            val file = myFixture.configureByText("a.blood", text)
            val iterator = (myFixture.editor as EditorEx).highlighter.createIterator(open)
            assertTrue(text, BraceMatchingUtil.matchBrace(myFixture.editor.document.charsSequence, file.fileType, iterator, true))
            assertEquals(text, close, iterator.start)
        }
    }

    fun testBracketsAreClosed() {
        typing("f<caret>", "(", "f(<caret>)")
        typing("let x = <caret>\n", "[", "let x = [<caret>]\n")
        typing("f(<caret>)", ")", "f()<caret>")
        typing("<caret>name", "(", "(<caret>name")
    }

    fun testQuotesAreClosed() {
        typing("f(<caret>)", "\"", "f(\"<caret>\")")
        typing("f(<caret>)", "\"a\"", "f(\"a\"<caret>)")
        typing("let x = <caret>\nlet y = \"b\"", "\"", "let x = \"<caret>\"\nlet y = \"b\"")
        typing("<caret>", "b\"x\"", "b\"x\"<caret>")
        typing("<caret>", "r\"x\"", "r\"x\"<caret>")
        typing("<caret>", "'a'", "'a'<caret>")
        typing("<caret>name", "\"", "\"<caret>name")
        typing("\"abc<caret>", "\"", "\"abc\"<caret>")
        typing("<caret>", "\"\"\"", "\"\"\"<caret>")
        typing("\"a <caret>\"", "\\\"", "\"a \\\"<caret>\"")
    }

    fun testInterpolationIsClosed() {
        typing("\"a <caret>\"", "$d{", "\"a $d{<caret>}\"")
        typing("\"a <caret>\"", "$d{x} b", "\"a $d{x} b<caret>\"")
        typing("\"$d{f({ x <caret>\"", "}", "\"$d{f({ x }<caret>\"")
        typing("\"a <caret>\"", "{", "\"a {<caret>\"")
    }

    fun testEnterIndents() {
        typing("fn f() {<caret>}", "\n", "fn f() {\n    <caret>\n}")
        typing("fn f() {<caret>", "\n", "fn f() {\n    <caret>\n}")
        typing("fn f() {\n    let x = 1<caret>\n}", "\n", "fn f() {\n    let x = 1\n    <caret>\n}")
        typing("fn f() {\n    g(1,\n        2)<caret>\n}", "\n", "fn f() {\n    g(1,\n        2)\n    <caret>\n}")
        typing("fn f() {\n    if x {\n        y\n    }<caret>\n}", "\n", "fn f() {\n    if x {\n        y\n    }\n    <caret>\n}")
        typing("fn f() {\n    // {<caret>\n}", "\n", "fn f() {\n    // {\n    <caret>\n}")
        typing("let x = \"{\"<caret>", "\n", "let x = \"{\"\n<caret>")
    }

    fun testFolding() {
        myFixture.configureByText(
            "a.blood",
            "/// One\n/// two\nfn f() {\n    { x }\n    \"\"\"\n    ${d}{y}\n    \"\"\"\n}\n\n/// Single\nfn g() {}\n",
        )
        val document = myFixture.editor.document
        val folds = BloodFoldingBuilder().buildFoldRegions(myFixture.file, document, false)
            .map { it.placeholderText to document.getText(it.range).lines().size }.toSet()
        assertEquals(setOf("/// One ..." to 2, "{...}" to 6, "\"\"\"...\"\"\"" to 3), folds)
    }

    fun testColorSettingsPageCoversEveryKey() {
        val page = BloodColorSettingsPage()
        assertEquals(
            BloodSyntaxHighlighter.KEYS.values.toSet() - HighlighterColors.BAD_CHARACTER,
            page.attributeDescriptors.map { it.key }.toSet(),
        )
        val shown = buildSet {
            val lexer = BloodLexer()
            lexer.start(page.demoText)
            while (lexer.tokenType != null) {
                add(BloodSyntaxHighlighter.KEYS[lexer.tokenType])
                lexer.advance()
            }
        }
        val missing = page.attributeDescriptors.filter { it.key !in shown }.map { it.displayName }
        assertEquals("the demo must be valid Blood, so only this is absent", listOf("Strings//Invalid escape sequence"), missing)
    }

    fun testNewFileTemplate() {
        myFixture.addFileToProject("app/package.blood", "Package { name: \"my-app\" }\n")
        val inner = myFixture.addFileToProject("app/src/main.blood", "").virtualFile.parent
        assertEquals("my_app", bloodNamespace(inner))
        myFixture.addFileToProject("ui/package.blood", "Package {\n    name: \"ui.app\"\n}\n")
        assertEquals("ui.app", bloodNamespace(myFixture.addFileToProject("ui/a.blood", "").virtualFile.parent))
        val template = FileTemplateManager.getInstance(project).getInternalTemplate(NewBloodFileAction.TEMPLATE)
        assertEquals("blood", template.extension)
        assertEquals("namespace my_app", template.getText(mapOf("NAMESPACE" to "my_app")).trim())
        assertNotNull(ActionManager.getInstance().getAction("Blood.NewFile"))
    }

    fun testBackspaceDeletesQuotePair() {
        myFixture.configureByText("a.blood", "f(\"<caret>\")")
        myFixture.performEditorAction(IdeActions.ACTION_EDITOR_BACKSPACE)
        myFixture.checkResult("f(<caret>)")
    }
}
