package com.shadow.storyvault.domain

object ScriptFileNames {
    fun txt(projectName: String): String = "${sanitize(projectName)}.txt"

    fun pdf(projectName: String): String = "${sanitize(projectName)}.pdf"

    fun sanitize(projectName: String): String {
        val cleaned = projectName.trim()
            .replace(Regex("""[\\/:*?"<>|]"""), "")
            .replace(Regex("\\s+"), "_")
        return cleaned.ifBlank { "guion" }
    }
}
