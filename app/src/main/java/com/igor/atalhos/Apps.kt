package com.igor.atalhos

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import java.text.Collator
import java.util.Locale

/** App instalado com ícone de launcher. */
data class LaunchableApp(val pkg: String, val label: String)

/** Acesso aos apps instalados (trocável nos testes). */
interface AppSource {
    fun launchables(): List<LaunchableApp>
    fun label(pkg: String): String?
    fun icon(pkg: String): Drawable?
    fun launchIntent(pkg: String): Intent?

    /**
     * Ícone do próprio APK do app (v1.2.9), lido direto dos recursos dele: sem tema da Samsung,
     * sem Theme Park e sem pacote de ícones (não passa por getApplicationIcon nem LauncherApps).
     */
    fun originalIcon(pkg: String): Drawable? = icon(pkg)

    /** Componente de launcher do app (para casar com o appfilter dos pacotes de ícones). */
    fun launchComponent(pkg: String): ComponentName? = launchIntent(pkg)?.component
}

class PmAppSource(private val ctx: Context) : AppSource {
    private val pm: PackageManager = ctx.packageManager

    override fun launchables(): List<LaunchableApp> {
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val collator = Collator.getInstance(Locale("pt", "BR"))
        return pm.queryIntentActivities(q, 0)
            .map { LaunchableApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.pkg != ctx.packageName }
            .distinctBy { it.pkg }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    override fun label(pkg: String): String? = try {
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) { null }

    override fun icon(pkg: String): Drawable? = try {
        pm.getApplicationIcon(pkg)
    } catch (_: Exception) { null }

    override fun launchIntent(pkg: String): Intent? = pm.getLaunchIntentForPackage(pkg)

    override fun originalIcon(pkg: String): Drawable? = try {
        val ai = pm.getApplicationInfo(pkg, 0)
        val comp = pm.getLaunchIntentForPackage(pkg)?.component
        val actIcon = comp?.let { c -> try { pm.getActivityInfo(c, 0).icon } catch (_: Exception) { 0 } } ?: 0
        val id = if (actIcon != 0) actIcon else ai.icon
        if (id == 0) null
        else pm.getResourcesForApplication(ai).getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null)
    } catch (_: Exception) { null }
}

object Apps {
    @Volatile
    var factory: (Context) -> AppSource = { PmAppSource(it.applicationContext) }

    fun source(ctx: Context): AppSource = factory(ctx)
}
