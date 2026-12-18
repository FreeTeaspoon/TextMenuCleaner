package dev.freeteaspoon.textmenucleaner

import dev.freeteaspoon.textmenucleaner.data.MenuActionId
import dev.freeteaspoon.textmenucleaner.data.MenuSelection
import dev.freeteaspoon.textmenucleaner.data.ModuleApplyState
import dev.freeteaspoon.textmenucleaner.data.ModulePresence
import dev.freeteaspoon.textmenucleaner.data.ModuleRepository
import dev.freeteaspoon.textmenucleaner.data.ModuleStatus
import dev.freeteaspoon.textmenucleaner.data.ShellResult
import dev.freeteaspoon.textmenucleaner.ui.MenuUiState
import dev.freeteaspoon.textmenucleaner.ui.ModuleCardStatus
import dev.freeteaspoon.textmenucleaner.ui.deriveModuleCardStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuSelectionTest {
    @Test
    fun parseDefaultsMissingKeysToHidden() {
        val selection = MenuSelection.parse("search=0\n")
        assertFalse(selection.hideSearch)
        assertTrue(selection.hideTranslate)
        assertTrue(selection.hidePhrases)
        assertEquals(4, selection.hiddenCount())
    }

    @Test
    fun encodeRoundTrip() {
        val original = MenuSelection(
            hideSearch = false,
            hideTranslate = true,
            hideAsk = false,
            hideAiRewrite = true,
            hidePhrases = false,
        )
        val restored = MenuSelection.parse(original.encode())
        assertEquals(original, restored)
        assertFalse(restored.isHidden(MenuActionId.SEARCH))
        assertTrue(restored.isHidden(MenuActionId.TRANSLATE))
    }

    @Test
    fun withUpdatesOneAction() {
        val next = MenuSelection().with(MenuActionId.ASK, false)
        assertFalse(next.hideAsk)
        assertTrue(next.hideSearch)
    }

    @Test
    fun deriveStatusReturnsFeaturesOffWhenZeroActionsHidden() {
        val allOff = MenuSelection(
            hideSearch = false,
            hideTranslate = false,
            hideAsk = false,
            hideAiRewrite = false,
            hidePhrases = false,
        )
        val state = MenuUiState(
            loaded = true,
            refreshing = false,
            status = ModuleStatus(
                presence = ModulePresence.PRESENT,
                applyState = ModuleApplyState.ACTIVE,
                detail = "ACTIVE: no Xiaomi actions hidden.",
                selection = allOff,
                hasRoot = true,
            ),
        )
        assertEquals(ModuleCardStatus.FEATURES_OFF, deriveModuleCardStatus(state))
    }

    @Test
    fun deriveStatusReturnsActiveWhenActionsHidden() {
        val state = MenuUiState(
            loaded = true,
            refreshing = false,
            status = ModuleStatus(
                presence = ModulePresence.PRESENT,
                applyState = ModuleApplyState.ACTIVE,
                detail = "ACTIVE: 1 zygote namespace(s).",
                selection = MenuSelection(),
                hasRoot = true,
            ),
        )
        assertEquals(ModuleCardStatus.ACTIVE, deriveModuleCardStatus(state))
    }

    @Test
    fun deriveStatusReturnsCheckingBeforeFirstLoad() {
        val state = MenuUiState(loaded = false, refreshing = true)
        assertEquals(ModuleCardStatus.CHECKING, deriveModuleCardStatus(state))
    }
}

class ModuleRepositoryTest {
    @Test
    fun missingRootLeavesModuleAbsent() {
        val repository = ModuleRepository { ShellResult(1, "uid=2000", "") }
        val status = repository.readStatus()
        assertFalse(status.hasRoot)
        assertEquals(ModulePresence.MISSING, status.presence)
    }

    @Test
    fun readsMenuWhenModulePresent() {
        val repository = ModuleRepository { command ->
            when {
                command == "id" -> ShellResult(0, "uid=0(root)", "")
                command.startsWith("test -d") -> ShellResult(0, "", "")
                command.startsWith("cat") && command.contains("menu.conf") ->
                    ShellResult(0, "search=0\ntranslate=1\nask=1\nai_rewrite=0\nphrases=1\n", "")
                command.startsWith("cat") && command.contains("status.log") ->
                    ShellResult(0, "ACTIVE: 1 zygote namespace(s).", "")
                else -> ShellResult(1, "", "unexpected $command")
            }
        }
        val status = repository.readStatus()
        assertTrue(status.hasRoot)
        assertEquals(ModulePresence.PRESENT, status.presence)
        assertFalse(status.selection.hideSearch)
        assertTrue(status.selection.hideTranslate)
        assertFalse(status.selection.hideAiRewrite)
        assertEquals(3, status.selection.hiddenCount())
    }
}
