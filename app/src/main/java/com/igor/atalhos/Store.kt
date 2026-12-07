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

fun ThemeMode.shortLabel(): String = when (this) {
    ThemeMode.SISTEMA -> "Sistema"
    ThemeMode.CLARO -> "Claro"
    ThemeMode.ESCURO -> "Escuro"
    ThemeMode.AMOLED -> "AMOLED"
}

/** Configuração de um widget: app, ícone, frase e monocromático. */
data class WidgetCfg(
    val pkg: String? = null,
    val mono: Boolean = false,
    /** "app", "sym:<id>" ou "photo:<arquivo>". */
    val icon: String = "app",
    val frase: String? = null,
    /** Pacote de ícones só deste atalho: null = usar o padrão global; "original" = ícone do app. */
    val pack: String? = null,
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
            pack = p[stringPreferencesKey("pack_$id")],
        ).also { globalPackCache = p[stringPreferencesKey("icon_pack")] ?: IconPacks.ORIGINAL }
    }

    suspend fun set(ctx: Context, id: Int, cfg: WidgetCfg) {
        ctx.applicationContext.widgetDataStore.edit {
            if (cfg.pkg != null) it[stringPreferencesKey("pkg_$id")] = cfg.pkg else it.remove(stringPreferencesKey("pkg_$id"))
            if (cfg.frase != null) it[stringPreferencesKey("frase_$id")] = cfg.frase else it.remove(stringPreferencesKey("frase_$id"))
            it[booleanPreferencesKey("mono_$id")] = cfg.mono
            it[stringPreferencesKey("icon_$id")] = cfg.icon
            if (cfg.pack != null) it[stringPreferencesKey("pack_$id")] = cfg.pack else it.remove(stringPreferencesKey("pack_$id"))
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
                p.remove(stringPreferencesKey("pack_$id"))
                if (icon != null && icon.startsWith("photo:")) {
                    iconFile(ctx, icon.removePrefix("photo:")).delete()
                }
            }
        }
    }

    /** Pacote de ícones global (último lido), usado ao desenhar os widgets. */
    @Volatile var globalPackCache: String = IconPacks.ORIGINAL

    suspend fun iconPack(ctx: Context): String =
        (ctx.applicationContext.widgetDataStore.data.first()[stringPreferencesKey("icon_pack")] ?: IconPacks.ORIGINAL)
            .also { globalPackCache = it }

    suspend fun setIconPack(ctx: Context, pack: String) {
        ctx.applicationContext.widgetDataStore.edit { it[stringPreferencesKey("icon_pack")] = pack }
        globalPackCache = pack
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

    suspend fun nameSource(ctx: Context): NameSource {
        val raw = ctx.applicationContext.widgetDataStore.data.first()[stringPreferencesKey("name_source")] ?: "google"
        return if (raw == "custom") NameSource.CUSTOM else NameSource.GOOGLE
    }

    suspend fun setNameSource(ctx: Context, src: NameSource) {
        ctx.applicationContext.widgetDataStore.edit { it[stringPreferencesKey("name_source")] = src.name.lowercase() }
    }

    suspend fun customName(ctx: Context): String =
        ctx.applicationContext.widgetDataStore.data.first()[stringPreferencesKey("custom_name")] ?: ""

    suspend fun setCustomName(ctx: Context, name: String) {
        ctx.applicationContext.widgetDataStore.edit { it[stringPreferencesKey("custom_name")] = name }
    }

    suspend fun googleName(ctx: Context): String? =
        ctx.applicationContext.widgetDataStore.data.first()[stringPreferencesKey("google_name")]

    suspend fun googlePhoto(ctx: Context): String? =
        ctx.applicationContext.widgetDataStore.data.first()[stringPreferencesKey("google_photo")]

    suspend fun setGoogleProfile(ctx: Context, name: String?, photo: String?) {
        ctx.applicationContext.widgetDataStore.edit {
            if (name != null) it[stringPreferencesKey("google_name")] = name else it.remove(stringPreferencesKey("google_name"))
            if (photo != null) it[stringPreferencesKey("google_photo")] = photo else it.remove(stringPreferencesKey("google_photo"))
        }
    }

    suspend fun greetingName(ctx: Context): String? = when (nameSource(ctx)) {
        NameSource.CUSTOM -> firstNameOf(customName(ctx))
        NameSource.GOOGLE -> firstNameOf(googleName(ctx))
    }

    suspend fun greetingState(ctx: Context): GreetingState = GreetingState(greetingName(ctx), When.now())

    suspend fun tipVisible(ctx: Context): Boolean =
        ctx.applicationContext.widgetDataStore.data.first()[booleanPreferencesKey("show_tip")] ?: true

    suspend fun setTipVisible(ctx: Context, visible: Boolean) {
        ctx.applicationContext.widgetDataStore.edit { it[booleanPreferencesKey("show_tip")] = visible }
    }
}
