package dev.freeteaspoon.textmenucleaner.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.io.IOException

private val Context.textMenuCleanerDataStore by preferencesDataStore(name = "text_menu_cleaner")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class PaletteStyle { TONAL_SPOT, NEUTRAL, VIBRANT, EXPRESSIVE, RAINBOW, FRUIT_SALAD, MONOCHROME, FIDELITY, CONTENT }
enum class AccentColor { SYSTEM, BLUE, PURPLE, PINK, RED, ORANGE, YELLOW, GREEN, TEAL }

const val MIN_INTERFACE_SCALE = 0.8f
const val MAX_INTERFACE_SCALE = 1.1f
const val DEFAULT_INTERFACE_SCALE = 1f

fun normalizedInterfaceScale(value: Float): Float =
    if (value.isFinite()) {
        value.coerceIn(MIN_INTERFACE_SCALE, MAX_INTERFACE_SCALE)
    } else {
        DEFAULT_INTERFACE_SCALE
    }

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val monetColors: Boolean = false,
    val paletteStyle: PaletteStyle = PaletteStyle.TONAL_SPOT,
    val accentColor: AccentColor = AccentColor.SYSTEM,
    val pureBlack: Boolean = false,
    val blurEffects: Boolean = true,
    val predictiveBack: Boolean = true,
    val interfaceScale: Float = DEFAULT_INTERFACE_SCALE,
)

class PreferencesRepository(context: Context) {
    private val dataStore = context.textMenuCleanerDataStore

    val preferences: Flow<AppPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map(::decode)

    fun loadBlocking(): AppPreferences = runBlocking(Dispatchers.IO) { preferences.first() }

    suspend fun setThemeMode(value: ThemeMode) = set(Keys.themeMode, value.name)
    suspend fun setMonetColors(value: Boolean) = set(Keys.monetColors, value)
    suspend fun setPaletteStyle(value: PaletteStyle) = set(Keys.paletteStyle, value.name)
    suspend fun setAccentColor(value: AccentColor) = set(Keys.accentColor, value.name)
    suspend fun setPureBlack(value: Boolean) = set(Keys.pureBlack, value)
    suspend fun setBlurEffects(value: Boolean) = set(Keys.blurEffects, value)
    suspend fun setPredictiveBack(value: Boolean) = set(Keys.predictiveBack, value)
    suspend fun setInterfaceScale(value: Float) = set(Keys.interfaceScale, normalizedInterfaceScale(value))

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    private fun decode(prefs: Preferences) = AppPreferences(
        themeMode = prefs.enum(Keys.themeMode, ThemeMode.SYSTEM),
        monetColors = prefs[Keys.monetColors] ?: false,
        paletteStyle = prefs.enum(Keys.paletteStyle, PaletteStyle.TONAL_SPOT),
        accentColor = prefs.enum(Keys.accentColor, AccentColor.SYSTEM),
        pureBlack = prefs[Keys.pureBlack] ?: false,
        blurEffects = prefs[Keys.blurEffects] ?: true,
        predictiveBack = prefs[Keys.predictiveBack] ?: true,
        interfaceScale = normalizedInterfaceScale(
            prefs[Keys.interfaceScale] ?: DEFAULT_INTERFACE_SCALE,
        ),
    )

    private inline fun <reified T : Enum<T>> Preferences.enum(
        key: Preferences.Key<String>,
        fallback: T,
    ): T = this[key]?.let { stored -> enumValues<T>().firstOrNull { it.name == stored } } ?: fallback

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val monetColors = booleanPreferencesKey("monet_colors")
        val paletteStyle = stringPreferencesKey("palette_style")
        val accentColor = stringPreferencesKey("accent_color")
        val pureBlack = booleanPreferencesKey("pure_black")
        val blurEffects = booleanPreferencesKey("blur_effects")
        val predictiveBack = booleanPreferencesKey("predictive_back")
        val interfaceScale = floatPreferencesKey("interface_scale")
    }
}
