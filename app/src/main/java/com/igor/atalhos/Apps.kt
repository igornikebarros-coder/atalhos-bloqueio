package com.igor.atalhos

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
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

    override fun icon(pkg: String): Drawable? = try {
        pm.getApplicationIcon(pkg)
    } catch (_: Exception) { null }

    override fun launchIntent(pkg: String): Intent? = pm.getLaunchIntentForPackage(pkg)
}

object Apps {
    @Volatile
    var factory: (Context) -> AppSource = { PmAppSource(it.applicationContext) }

    fun source(ctx: Context): AppSource = factory(ctx)
}
