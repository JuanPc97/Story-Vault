package com.shadow.storyvault.domain

import java.text.Normalizer

/**
 * Búsqueda local, sin APIs. Compara texto sin distinguir mayúsculas
 * y tratando tildes y ñ de forma equivalente a su letra base.
 */
object TextMatch {
    fun fold(text: String): String {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
        return buildString(normalized.length) {
            normalized.forEach { ch ->
                if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                    append(ch.lowercaseChar())
                }
            }
        }
    }

    fun contains(haystack: String, needle: String): Boolean {
        val query = fold(needle.trim())
        if (query.isEmpty()) return false
        return fold(haystack).contains(query)
    }
}
