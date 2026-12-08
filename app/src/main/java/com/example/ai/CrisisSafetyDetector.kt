package com.example.ai

import java.util.Locale

object CrisisSafetyDetector {
    private val highRiskPatterns = listOf(
        // English
        "kill myself", "end my life", "want to die", "suicide", "hurt myself", "self harm", "self-harm",
        "don't want to live", "better off dead", "cut myself", "overdose",
        // Russian
        "покончить с собой", "хочу умереть", "не хочу жить", "суицид", "убить себя", "причинить себе вред",
        "порезать себя", "жизнь не имеет смысла", "свести счеты", "свести счёты",
        // Kazakh
        "өз-өзіме қол жұмсау", "өлгім келеді", "өмір сүргім келмейді", "өзіме зиян",
        // Spanish
        "matarme", "quitarme la vida", "quiero morir", "suicidio", "hacerme daño",
        // German
        "mich umbringen", "sterben wollen", "suizid", "mir selbst wehtun", "nicht mehr leben",
        // French
        "me tuer", "envie de mourir", "suicide", "me faire du mal", "plus vivre",
        // Chinese
        "自杀", "不想活", "想死", "伤害自己", "轻生",
        // Arabic
        "انتحار", "أقتل نفسي", "أريد أن أموت", "إيذاء نفسي"
    )

    fun containsCrisisSignal(text: String): Boolean {
        val normalized = text.lowercase(Locale.ROOT).trim()
        if (normalized.isBlank()) return false
        return highRiskPatterns.any { pattern -> normalized.contains(pattern) }
    }
}
