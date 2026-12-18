package dev.freeteaspoon.textmenucleaner.data

data class MenuSelection(
    val hideSearch: Boolean = true,
    val hideTranslate: Boolean = true,
    val hideAsk: Boolean = true,
    val hideAiRewrite: Boolean = true,
    val hidePhrases: Boolean = true,
) {
    fun hiddenCount(): Int = listOf(
        hideSearch,
        hideTranslate,
        hideAsk,
        hideAiRewrite,
        hidePhrases,
    ).count { it }

    fun encode(): String = buildString {
        appendLine("search=${hideSearch.asFlag()}")
        appendLine("translate=${hideTranslate.asFlag()}")
        appendLine("ask=${hideAsk.asFlag()}")
        appendLine("ai_rewrite=${hideAiRewrite.asFlag()}")
        appendLine("phrases=${hidePhrases.asFlag()}")
    }

    fun with(id: MenuActionId, hidden: Boolean): MenuSelection = when (id) {
        MenuActionId.SEARCH -> copy(hideSearch = hidden)
        MenuActionId.TRANSLATE -> copy(hideTranslate = hidden)
        MenuActionId.ASK -> copy(hideAsk = hidden)
        MenuActionId.AI_REWRITE -> copy(hideAiRewrite = hidden)
        MenuActionId.PHRASES -> copy(hidePhrases = hidden)
    }

    fun isHidden(id: MenuActionId): Boolean = when (id) {
        MenuActionId.SEARCH -> hideSearch
        MenuActionId.TRANSLATE -> hideTranslate
        MenuActionId.ASK -> hideAsk
        MenuActionId.AI_REWRITE -> hideAiRewrite
        MenuActionId.PHRASES -> hidePhrases
    }

    companion object {
        fun parse(text: String): MenuSelection {
            val values = mutableMapOf<String, Boolean>()
            text.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
                val eq = trimmed.indexOf('=')
                if (eq <= 0) return@forEach
                val key = trimmed.substring(0, eq).trim()
                val value = trimmed.substring(eq + 1).trim()
                values[key] = value == "1" || value.equals("true", ignoreCase = true)
            }
            return MenuSelection(
                hideSearch = values["search"] ?: true,
                hideTranslate = values["translate"] ?: true,
                hideAsk = values["ask"] ?: true,
                hideAiRewrite = values["ai_rewrite"] ?: true,
                hidePhrases = values["phrases"] ?: true,
            )
        }
    }
}

enum class MenuActionId { SEARCH, TRANSLATE, ASK, AI_REWRITE, PHRASES }

private fun Boolean.asFlag(): String = if (this) "1" else "0"

enum class ModulePresence { PRESENT, MISSING }

enum class ModuleApplyState { UNKNOWN, ACTIVE, SKIPPED }

data class ModuleStatus(
    val presence: ModulePresence = ModulePresence.MISSING,
    val applyState: ModuleApplyState = ModuleApplyState.UNKNOWN,
    val detail: String = "",
    val selection: MenuSelection = MenuSelection(),
    val hasRoot: Boolean = false,
)
