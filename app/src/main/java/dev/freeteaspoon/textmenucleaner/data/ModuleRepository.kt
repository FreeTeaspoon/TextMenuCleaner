package dev.freeteaspoon.textmenucleaner.data

import java.io.File
import java.util.concurrent.TimeUnit

class ModuleRepository(
    private val moduleDir: String = MODULE_DIR,
    private val runner: (String) -> ShellResult = ::runSu,
) {
    fun readStatus(): ModuleStatus {
        val idResult = runner("id")
        val hasRoot = idResult.code == 0 && idResult.stdout.contains("uid=0")
        if (!hasRoot) {
            return ModuleStatus(
                presence = ModulePresence.MISSING,
                applyState = ModuleApplyState.UNKNOWN,
                hasRoot = false,
            )
        }
        val present = runner("test -d '$moduleDir'").code == 0
        if (!present) {
            return ModuleStatus(
                presence = ModulePresence.MISSING,
                applyState = ModuleApplyState.UNKNOWN,
                hasRoot = true,
            )
        }
        val menu = runner("cat '$moduleDir/menu.conf'")
        val selection = if (menu.code == 0) MenuSelection.parse(menu.stdout) else MenuSelection()
        val log = runner("cat '$moduleDir/status.log'")
        val detail = log.stdout.trim().lineSequence().lastOrNull().orEmpty()
        val applyState = when {
            detail.startsWith("ACTIVE") -> ModuleApplyState.ACTIVE
            detail.startsWith("SKIPPED") -> ModuleApplyState.SKIPPED
            else -> ModuleApplyState.UNKNOWN
        }
        return ModuleStatus(
            presence = ModulePresence.PRESENT,
            applyState = applyState,
            detail = detail,
            selection = selection,
            hasRoot = true,
        )
    }

    fun apply(selection: MenuSelection): ShellResult {
        val staged = File.createTempFile("text-menu-cleaner-", ".conf")
        return try {
            staged.writeText(selection.encode())
            val copy = runner("cp '${staged.absolutePath}' '$moduleDir/menu.conf'")
            if (copy.code != 0) return copy
            runner("sh '$moduleDir/apply.sh' >> '$moduleDir/status.log' 2>&1")
        } finally {
            staged.delete()
        }
    }

    companion object {
        const val MODULE_DIR = "/data/adb/modules/text_menu_cleaner_global"
    }
}

data class ShellResult(
    val code: Int,
    val stdout: String,
    val stderr: String,
)

private fun runSu(command: String): ShellResult {
    val candidates = listOf(
        "su",
        "/debug_ramdisk/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
    )
    var lastError = "Root is not available"
    for (binary in candidates) {
        try {
            val process = ProcessBuilder(binary, "-c", command)
                .redirectErrorStream(false)
                .start()
            val stdout = process.inputStream.bufferedReader().readText()
            val stderr = process.errorStream.bufferedReader().readText()
            val finished = process.waitFor(30, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return ShellResult(124, stdout, "Timed out")
            }
            return ShellResult(process.exitValue(), stdout, stderr)
        } catch (error: Exception) {
            lastError = error.message ?: lastError
        }
    }
    return ShellResult(1, "", lastError)
}
