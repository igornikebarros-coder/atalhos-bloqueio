package com.igor.atalhos

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class ShortcutProvider(val kind: Kind) : AppWidgetProvider() {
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
                val theme = Store.theme(app).resolve(isNight(app))
                val greet = Store.greetingState(app)
                ids.forEach { mgr.updateAppWidget(it, WidgetRenderer.render(app, it, Store.get(app, it), kind, theme, greet)) }
                if (kind.saudacao) GreetingAlarms.schedule(app)
                if (kind.year) YearAlarms.schedule(app)
            } finally {
                pr?.finish()
            }
        }
    }
}

class LockShortcut1x1 : ShortcutProvider(Kind.Lock1x1)
class LockShortcut2x1 : ShortcutProvider(Kind.Lock2x1)
class HomeShortcut1x1 : ShortcutProvider(Kind.Home1x1)
class HomeShortcut2x1 : ShortcutProvider(Kind.Home2x1)
class LockFrase2x1 : ShortcutProvider(Kind.LockFrase)
class HomeFrase2x1 : ShortcutProvider(Kind.HomeFrase)
class LockSaudacao2x1 : ShortcutProvider(Kind.LockSaudacao)
class HomeSaudacao2x1 : ShortcutProvider(Kind.HomeSaudacao)
class LockYear2x1 : ShortcutProvider(Kind.LockYear)
class HomeYear2x2 : ShortcutProvider(Kind.HomeYear)

/** Tipos de widget do app. */
enum class Kind(
    val provider: Class<out AppWidgetProvider>,
    val wide: Boolean,
    val home: Boolean,
    val frase: Boolean,
    val saudacao: Boolean,
    val title: String,
    val year: Boolean = false,
) {
    Lock1x1(LockShortcut1x1::class.java, false, false, false, false, "Bloqueio 1x1"),
    Lock2x1(LockShortcut2x1::class.java, true, false, false, false, "Bloqueio 2x1"),
    Home1x1(HomeShortcut1x1::class.java, false, true, false, false, "Tela inicial 1x1"),
    Home2x1(HomeShortcut2x1::class.java, true, true, false, false, "Tela inicial 2x1"),
    LockFrase(LockFrase2x1::class.java, true, false, true, false, "Frase · bloqueio 2x1"),
    HomeFrase(HomeFrase2x1::class.java, true, true, true, false, "Frase · tela inicial 2x1"),
    LockSaudacao(LockSaudacao2x1::class.java, true, false, false, true, "Saudação · bloqueio 2x1"),
    HomeSaudacao(HomeSaudacao2x1::class.java, true, true, false, true, "Saudação · tela inicial 2x1"),
    LockYear(LockYear2x1::class.java, true, false, false, false, "Progresso do ano · bloqueio 2x1", year = true),
    HomeYear(HomeYear2x2::class.java, true, true, false, false, "Progresso do ano · tela inicial 2x2", year = true),
    ;

    val isShortcut: Boolean get() = !frase && !saudacao && !year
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
        val theme = Store.theme(ctx).resolve(isNight(ctx))
        val rv = WidgetRenderer.render(ctx, id, cfg ?: Store.get(ctx, id), kind, theme, Store.greetingState(ctx))
        AppWidgetManager.getInstance(ctx).updateAppWidget(id, rv)
    }

    suspend fun updateAll(ctx: Context) {
        val theme = Store.theme(ctx).resolve(isNight(ctx))
        val greet = Store.greetingState(ctx)
        val mgr = AppWidgetManager.getInstance(ctx)
        placed(ctx).forEach { (id, kind) ->
            mgr.updateAppWidget(id, WidgetRenderer.render(ctx, id, Store.get(ctx, id), kind, theme, greet))
        }
    }

    /** Atualiza apenas os widgets de atalho de aplicativos (usado quando chegam/saem notificações). */
    suspend fun updateShortcuts(ctx: Context) {
        val theme = Store.theme(ctx).resolve(isNight(ctx))
        val mgr = AppWidgetManager.getInstance(ctx)
        placed(ctx).forEach { (id, kind) ->
            if (!kind.isShortcut) return@forEach
            mgr.updateAppWidget(id, WidgetRenderer.render(ctx, id, Store.get(ctx, id), kind, theme))
        }
    }
}
