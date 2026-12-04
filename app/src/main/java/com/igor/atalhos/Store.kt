package com.igor.atalhos

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.widgetDataStore by preferencesDataStore("atalhos")

/** Configuração de um widget: app escolhido e se o ícone é monocromático. */
data class WidgetCfg(val pkg: String, val mono: Boolean)

/** Mapa appWidgetId → app, salvo em DataStore. */
object Store {
    suspend fun get(ctx: Context, id: Int): WidgetCfg? {
        val p = ctx.applicationContext.widgetDataStore.data.first()
        val pkg = p[stringPreferencesKey("pkg_$id")] ?: return null
        return WidgetCfg(pkg, p[booleanPreferencesKey("mono_$id")] ?: false)
    }

    suspend fun set(ctx: Context, id: Int, cfg: WidgetCfg) {
        ctx.applicationContext.widgetDataStore.edit {
            it[stringPreferencesKey("pkg_$id")] = cfg.pkg
            it[booleanPreferencesKey("mono_$id")] = cfg.mono
        }
    }

    suspend fun remove(ctx: Context, ids: IntArray) {
        ctx.applicationContext.widgetDataStore.edit { p ->
            ids.forEach {
                p.remove(stringPreferencesKey("pkg_$it"))
                p.remove(booleanPreferencesKey("mono_$it"))
            }
        }
    }
}
