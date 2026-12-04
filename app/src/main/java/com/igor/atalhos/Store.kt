package com.igor.atalhos

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.io.File

private val Context.widgetDataStore by preferencesDataStore("atalhos")

enum class ThemeMode { SISTEMA, CLARO, ESCURO, AMOLED }

enum class ResolvedTheme { CLARO, ESCURO, AMOLED }

fun ThemeMode.resolve(systemDark: Boolean): ResolvedTheme = when (this) {
    ThemeMode.CLARO -> ResolvedTheme.CLARO
    ThemeMode.ESCURO -> ResolvedTheme.ESCURO
    ThemeMode.AMOLED -> ResolvedTheme.AMOLED
    ThemeMode.SISTEMA -> if (systemDark) ResolvedTheme.ESCURO else ResolvedTheme.CLARO
}

fun isNight(ctx: Context): Boolean =
    ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

fun ThemeMode.label(): String = when (this) {
    ThemeMode.SISTEMA -> "Seguir sistema"
    ThemeMode.CLARO -> "Claro"
    ThemeMode.ESCURO -> "Escuro"
    ThemeMode.AMOLED -> "Preto AMOLED"
}

/** Configuração de um widget: app, ícone, frase e monocromático. */
data class WidgetCfg(
    val pkg: String? = null,
    val mono: Boolean = false,
    /** "app", "sym:<id>" ou "photo:<arquivo>". */
    val icon: String = "app",
    val frase: String? = null,
)

/** Mapa appWidgetId → config, e o tema do app, salvos em DataStore. */
object Store {
    suspend fun get(ctx: Context, id: Int): WidgetCfg? {
        val p = ctx.applicationContext.widgetDataStore.data.first()
        val pkg = p[stringPreferencesKey("pkg_$id")]
        val frase = p[stringPreferencesKey("frase_$id")]
        if (pkg == null && frase == null) return null
        return WidgetCfg(
            pkg = pkg,
            mono = p[booleanPreferencesKey("mono_$id")] ?: false,
            icon = p[stringPreferencesKey("icon_$id")] ?: "app",
            frase = frase,
        )
    }

    suspend fun set(ctx: Context, id: Int, cfg: WidgetCfg) {
        ctx.applicationContext.widgetDataStore.edit {
            if (cfg.pkg != null) it[stringPreferencesKey("pkg_$id")] = cfg.pkg else it.remove(stringPreferencesKey("pkg_$id"))
            if (cfg.frase != null) it[stringPreferencesKey("frase_$id")] = cfg.frase else it.remove(stringPreferencesKey("frase_$id"))
            it[booleanPreferencesKey("mono_$id")] = cfg.mono
            it[stringPreferencesKey("icon_$id")] = cfg.icon
        }
    }

    suspend fun remove(ctx: Context, ids: IntArray) {
        ctx.applicationContext.widgetDataStore.edit { p ->
            ids.forEach { id ->
                val icon = p[stringPreferencesKey("icon_$id")]
                p.remove(stringPreferencesKey("pkg_$id"))
                p.remove(stringPreferencesKey("frase_$id"))
                p.remove(booleanPreferencesKey("mono_$id"))
                p.remove(stringPreferencesKey("icon_$id"))
                if (icon != null && icon.startsWith("photo:")) {
                    iconFile(ctx, icon.removePrefix("photo:")).delete()
                }
            }
        }
    }

    suspend fun theme(ctx: Context): ThemeMode {
        val raw = ctx.applicationContext.widgetDataStore.data.first()[stringPreferencesKey("theme")] ?: "sistema"
        return ThemeMode.entries.find { it.name.lowercase() == raw } ?: ThemeMode.SISTEMA
    }

    suspend fun setTheme(ctx: Context, mode: ThemeMode) {
        ctx.applicationContext.widgetDataStore.edit { it[stringPreferencesKey("theme")] = mode.name.lowercase() }
    }

    fun iconDir(ctx: Context): File = File(ctx.applicationContext.filesDir, "icons").also { it.mkdirs() }

    fun iconFile(ctx: Context, name: String): File = File(iconDir(ctx), name)
}
