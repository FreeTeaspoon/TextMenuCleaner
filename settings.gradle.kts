pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "TextMenuCleaner"
include(":app")

val miuixSource = file("third_party/miuix")
val miuixPatch = file("third_party/patches/miuix-textmenucleaner.patch")
fun miuixGit(vararg args: String): Pair<Int, String> {
    val exec = providers.exec {
        commandLine(listOf("git", "-C", miuixSource.absolutePath) + args)
        isIgnoreExitValue = true
    }
    val exitCode = exec.result.get().exitValue
    val output = exec.standardOutput.asText.get() + exec.standardError.asText.get()
    return exitCode to output.trim()
}
if (miuixSource.resolve(".git").exists() && miuixPatch.isFile) {
    check(miuixGit("rev-parse", "HEAD").second == "5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e") {
        "Expected third_party/miuix at 5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e"
    }
    if (miuixGit("apply", "--reverse", "--check", miuixPatch.absolutePath).first != 0) {
        val checkPatch = miuixGit("apply", "--check", miuixPatch.absolutePath)
        check(checkPatch.first == 0) {
            "Miuix patch conflicts with local changes.\n${checkPatch.second}"
        }
        val applied = miuixGit("apply", miuixPatch.absolutePath)
        check(applied.first == 0) { "Could not apply pinned Miuix patch: ${applied.second}" }
    }
}

includeBuild("third_party/miuix") {
    dependencySubstitution {
        listOf("core", "ui", "preference", "icons-symbol", "material", "blur", "glass", "squircle", "nav")
            .forEach { name ->
                substitute(module("top.yukonga.miuix.kmp:miuix-$name"))
                    .using(project(":miuix-$name"))
                substitute(module("top.yukonga.miuix.kmp:miuix-$name-android"))
                    .using(project(":miuix-$name"))
            }
    }
}
