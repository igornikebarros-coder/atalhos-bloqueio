package com.igor.atalhos

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class ShortcutProvider(private val wide: Boolean, private val home: Boolean) : AppWidgetProvider() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) = refresh(context, mgr, ids)

    override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, newOptions: android.os.Bundle?) =
        refresh(context, mgr, intArrayOf(id))

    override fun onDeleted(context: Context, ids: IntArray) {
        val app = context.applicationContext
        val pr = goAsync()
        scope.launch { try { Store.remove(app, ids) } finally { pr?.finish() } }
    }

    private fun refresh(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext
        val pr = goAsync()
        scope.launch {
            try {
                ids.forEach { mgr.updateAppWidget(it, WidgetRenderer.render(app, it, Store.get(app, it), wide, home)) }
            } finally {
                pr?.finish()
            }
        }
    }
}

class LockShortcut1x1 : ShortcutProvider(wide = false, home = false)
class LockShortcut2x1 : ShortcutProvider(wide = true, home = false)
class HomeShortcut1x1 : ShortcutProvider(wide = false, home = true)
class HomeShortcut2x1 : ShortcutProvider(wide = true, home = true)

/** Tipos de widget do app. */
enum class Kind(val provider: Class<out ShortcutProvider>, val wide: Boolean, val home: Boolean, val title: String) {
    Lock1x1(LockShortcut1x1::class.java, false, false, "Bloqueio 1x1"),
    Lock2x1(LockShortcut2x1::class.java, true, false, "Bloqueio 2x1"),
    Home1x1(HomeShortcut1x1::class.java, false, true, "Tela inicial 1x1"),
    Home2x1(HomeShortcut2x1::class.java, true, true, "Tela inicial 2x1"),
}

object Widgets {
    fun placed(ctx: Context): List<Pair<Int, Kind>> {
        val mgr = AppWidgetManager.getInstance(ctx)
        return Kind.entries.flatMap { k ->
            mgr.getAppWidgetIds(ComponentName(ctx, k.provider)).map { it to k }
        }.sortedBy { it.first }
    }

    fun kindOf(ctx: Context, id: Int): Kind? = placed(ctx).firstOrNull { it.first == id }?.second

    /** Atualiza um widget com a configuração salva. */
    suspend fun update(ctx: Context, id: Int, cfg: WidgetCfg? = null) {
        val kind = kindOf(ctx, id) ?: return
        val rv = WidgetRenderer.render(ctx, id, cfg ?: Store.get(ctx, id), kind.wide, kind.home)
        AppWidgetManager.getInstance(ctx).updateAppWidget(id, rv)
    }
}
