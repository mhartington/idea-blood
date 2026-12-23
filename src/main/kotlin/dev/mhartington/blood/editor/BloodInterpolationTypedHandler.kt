package dev.mhartington.blood.editor

import com.intellij.codeInsight.CodeInsightSettings
import com.intellij.codeInsight.editorActions.TypedHandlerDelegate
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.fileTypes.FileType
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import dev.mhartington.blood.BloodFile
import dev.mhartington.blood.BloodTokenTypes

/** Closes `${` with `}`, and types over that `}`. */
class BloodInterpolationTypedHandler : TypedHandlerDelegate() {
    override fun charTyped(c: Char, project: Project, editor: Editor, file: PsiFile): Result {
        if (c != '{' || file !is BloodFile || !CodeInsightSettings.getInstance().AUTOINSERT_PAIR_BRACKET) return Result.CONTINUE
        val offset = editor.caretModel.offset
        if (offset < 2 || tokenType(editor, offset - 1) != BloodTokenTypes.INTERPOLATION_START) return Result.CONTINUE
        val next = editor.document.charsSequence.getOrNull(offset)
        if (next != null && next != '"' && !next.isWhitespace()) return Result.CONTINUE
        editor.document.insertString(offset, "}")
        return Result.STOP
    }

    override fun beforeCharTyped(c: Char, project: Project, editor: Editor, file: PsiFile, fileType: FileType): Result {
        if (c != '}' || file !is BloodFile) return Result.CONTINUE
        val offset = editor.caretModel.offset
        if (tokenType(editor, offset) != BloodTokenTypes.INTERPOLATION_END) return Result.CONTINUE
        editor.caretModel.moveToOffset(offset + 1)
        return Result.STOP
    }

    private fun tokenType(editor: Editor, offset: Int) =
        if (offset >= editor.document.textLength) null
        else (editor as? EditorEx)?.highlighter?.createIterator(offset)?.takeUnless { it.atEnd() }?.tokenType
}
