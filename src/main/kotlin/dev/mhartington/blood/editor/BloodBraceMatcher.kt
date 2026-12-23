package dev.mhartington.blood.editor

import com.intellij.lang.BracePair
import com.intellij.lang.PairedBraceMatcher
import com.intellij.psi.PsiFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet
import dev.mhartington.blood.BloodTokenTypes as T

class BloodBraceMatcher : PairedBraceMatcher {
    override fun getPairs(): Array<BracePair> = PAIRS

    override fun isPairedBracesAllowedBeforeType(lbraceType: IElementType, contextType: IElementType?): Boolean =
        contextType == null || contextType in BEFORE

    override fun getCodeConstructStart(file: PsiFile, openingBraceOffset: Int): Int = openingBraceOffset

    private companion object {
        val PAIRS = arrayOf(
            BracePair(T.LBRACE, T.RBRACE, true),
            BracePair(T.INTERPOLATION_START, T.INTERPOLATION_END, false),
            BracePair(T.LPAREN, T.RPAREN, false),
            BracePair(T.LBRACKET, T.RBRACKET, false),
        )
        val BEFORE = TokenSet.orSet(
            T.COMMENTS,
            TokenSet.create(
                TokenType.WHITE_SPACE, T.RBRACE, T.INTERPOLATION_END, T.RPAREN, T.RBRACKET, T.COMMA, T.SEMICOLON, T.COLON,
                T.DOT, T.STRING_END,
            ),
        )
    }
}
