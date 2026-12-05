package com.igor.atalhos

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process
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

    /**
     * Ícone original de launcher do app: o da activity de launcher (não o do <application>, que em muitos apps
     * é genérico ou diferente), na maior densidade (xxxhdpi), como o launcher resolve. Cai para o do PackageManager.
     */
    override fun icon(pkg: String): Drawable? {
        try {
            val la = ctx.getSystemService(LauncherApps::class.java)
            la?.getActivityList(pkg, Process.myUserHandle())?.firstOrNull()
                ?.getIcon(DisplayMetrics.DENSITY_XXXHIGH)?.let { return it }
        } catch (_: Exception) { }
        try {
            pm.getLaunchIntentForPackage(pkg)?.component?.let { return pm.getActivityIcon(it) }
        } catch (_: Exception) { }
        return try { pm.getApplicationIcon(pkg) } catch (_: Exception) { null }
    }

    override fun launchIntent(pkg: String): Intent? = pm.getLaunchIntentForPackage(pkg)
}

object Apps {
    @Volatile
    var factory: (Context) -> AppSource = { PmAppSource(it.applicationContext) }

    fun source(ctx: Context): AppSource = factory(ctx)
}
