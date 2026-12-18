package dev.freeteaspoon.textmenucleaner.data

import android.content.Context

class AppContainer(context: Context) {
    val preferences = PreferencesRepository(context)
    val module = ModuleRepository()
}
