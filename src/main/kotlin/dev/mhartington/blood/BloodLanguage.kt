package dev.mhartington.blood

import com.intellij.lang.Language

object BloodLanguage : Language("Blood") {
    private fun readResolve(): Any = BloodLanguage
}
