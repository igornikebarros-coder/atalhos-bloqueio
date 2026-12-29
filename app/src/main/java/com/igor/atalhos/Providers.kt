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
                val hType = kind.healthType
                if (hType != null) {
                    val snap = HealthPrefs.loadSnapshot(app)
                    ids.forEach { mgr.updateAppWidget(it, HealthWidgetRenderer.render(app, it, hType, snap)) }
                    HealthSyncScheduler.schedulePeriodic(app)
                } else {
                    val theme = Store.theme(app).resolve(isNight(app))
                    val greet = Store.greetingState(app)
                    ids.forEach { mgr.updateAppWidget(it, WidgetRenderer.render(app, it, Store.get(app, it), kind, theme, greet)) }
                    if (kind.saudacao) GreetingAlarms.schedule(app)
                    if (kind.year) YearAlarms.schedule(app)
                }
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
class LockHealthSummary2x1 : ShortcutProvider(Kind.LockHealthSummary)
class LockHealthSteps1x1 : ShortcutProvider(Kind.LockHealthStepsSmall)
class LockHealthSteps2x1 : ShortcutProvider(Kind.LockHealthStepsWide)
class LockHealthHeart1x1 : ShortcutProvider(Kind.LockHealthHeart)
class LockHealthSleep2x1 : ShortcutProvider(Kind.LockHealthSleep)
class LockHealthCalories2x1 : ShortcutProvider(Kind.LockHealthCalories)
class LockHealthHydration2x1 : ShortcutProvider(Kind.LockHealthHydration)
class LockHealthVitals2x1 : ShortcutProvider(Kind.LockHealthVitals)

/** Tipos de widget do app. */
enum class Kind(
    val provider: Class<out AppWidgetProvider>,
    val wide: Boolean,
    val home: Boolean,
    val frase: Boolean,
    val saudacao: Boolean,
    val title: String,
    val year: Boolean = false,
    val healthType: HealthWidgetType? = null,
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
    LockHealthSummary(LockHealthSummary2x1::class.java, true, false, false, false, "Saúde · Resumo (2x1)", healthType = HealthWidgetType.SUMMARY_2X1),
    LockHealthStepsSmall(LockHealthSteps1x1::class.java, false, false, false, false, "Saúde · Passos (1x1)", healthType = HealthWidgetType.STEPS_1X1),
    LockHealthStepsWide(LockHealthSteps2x1::class.java, true, false, false, false, "Saúde · Passos (2x1)", healthType = HealthWidgetType.STEPS_2X1),
    LockHealthHeart(LockHealthHeart1x1::class.java, false, false, false, false, "Saúde · Batimentos (1x1)", healthType = HealthWidgetType.HEART_1X1),
    LockHealthSleep(LockHealthSleep2x1::class.java, true, false, false, false, "Saúde · Sono (2x1)", healthType = HealthWidgetType.SLEEP_2X1),
    LockHealthCalories(LockHealthCalories2x1::class.java, true, false, false, false, "Saúde · Calorias (2x1)", healthType = HealthWidgetType.CALORIES_2X1),
    LockHealthHydration(LockHealthHydration2x1::class.java, true, false, false, false, "Saúde · Água e SpO₂ (2x1)", healthType = HealthWidgetType.HYDRATION_2X1),
    LockHealthVitals(LockHealthVitals2x1::class.java, true, false, false, false, "Saúde · Sinais Vitais (2x1)", healthType = HealthWidgetType.VITALS_2X1),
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
        val hType = kind.healthType
        if (hType != null) {
            val rv = HealthWidgetRenderer.render(ctx, id, hType, HealthPrefs.loadSnapshot(ctx))
            AppWidgetManager.getInstance(ctx).updateAppWidget(id, rv)
            return
        }
        val theme = Store.theme(ctx).resolve(isNight(ctx))
        val rv = WidgetRenderer.render(ctx, id, cfg ?: Store.get(ctx, id), kind, theme, Store.greetingState(ctx))
        AppWidgetManager.getInstance(ctx).updateAppWidget(id, rv)
    }

    suspend fun updateAll(ctx: Context) {
        val theme = Store.theme(ctx).resolve(isNight(ctx))
        val snap = HealthPrefs.loadSnapshot(ctx)
        val mgr = AppWidgetManager.getInstance(ctx)
        placed(ctx).forEach { (id, kind) ->
            val hType = kind.healthType
            if (hType != null) {
                mgr.updateAppWidget(id, HealthWidgetRenderer.render(ctx, id, hType, snap))
            } else {
                mgr.updateAppWidget(id, WidgetRenderer.render(ctx, id, Store.get(ctx, id), kind, theme, Store.greetingState(ctx)))
            }
        }
    }

    fun updateAllHealth(ctx: Context) {
        val snap = HealthPrefs.loadSnapshot(ctx)
        val mgr = AppWidgetManager.getInstance(ctx)
        placed(ctx).forEach { (id, kind) ->
            val hType = kind.healthType ?: return@forEach
            mgr.updateAppWidget(id, HealthWidgetRenderer.render(ctx, id, hType, snap))
        }
    }
}
