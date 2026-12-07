package com.igor.atalhos

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

/**
 * Pacotes de ícones no formato ADW/Nova (appfilter.xml) — v1.2.9.
 * Só usamos os itens <item component=… drawable=…/>; iconback/iconmask/iconupon/scale são ignorados:
 * app que o pacote não desenhou volta para o ícone original do app (nunca placa branca).
 */
object IconPacks {
    const val ORIGINAL = "original"

    /** Ações que os pacotes declaram (ADW, Nova, Lawnchair, Go, Apex, Action, Theme Park...). */
    val ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "org.adw.launcher.icons.ACTION_PICK_ICON",
        "com.gau.go.launcherex.theme",
        "com.fede.launcher.THEME_ICONPACK",
        "ch.deletescape.lawnchair.ICONPACK",
        "com.anddoes.launcher.THEME",
        "com.dlto.atom.launcher.THEME",
        "net.oneplus.launcher.icons.ACTION_PICK_ICON",
    )

    data class Pack(val pkg: String, val label: String)

    /** Fonte dos pacotes (trocável nos testes). */
    interface Source {
        fun packs(): List<Pack>
        /** Conteúdo do appfilter: res/xml/appfilter ou assets/appfilter.xml. */
        fun appFilter(pack: String): XmlPullParser?
        fun drawable(pack: String, name: String): Drawable?
    }

    class PmSource(private val ctx: Context) : Source {
        private val pm = ctx.packageManager

        override fun packs(): List<Pack> {
            val found = LinkedHashMap<String, Pack>()
            for (a in ACTIONS) {
                val intents = listOf(Intent(a), Intent(Intent.ACTION_MAIN).addCategory(a))
                for (i in intents) {
                    val list = try { pm.queryIntentActivities(i, PackageManager.GET_META_DATA) } catch (_: Exception) { emptyList() }
                    for (r in list) {
                        val p = r.activityInfo.packageName
                        if (p == ctx.packageName || found.containsKey(p)) continue
                        found[p] = Pack(p, r.loadLabel(pm).toString())
                    }
                }
            }
            return found.values.sortedBy { it.label.lowercase() }
        }

        override fun appFilter(pack: String): XmlPullParser? {
            return try {
                val res = pm.getResourcesForApplication(pack)
                val id = res.getIdentifier("appfilter", "xml", pack)
                if (id != 0) return res.getXml(id)
                val stream = ctx.createPackageContext(pack, 0).assets.open("appfilter.xml")
                Xml.newPullParser().apply { setInput(stream, null) }
            } catch (_: Exception) { null }
        }

        override fun drawable(pack: String, name: String): Drawable? = try {
            val res = pm.getResourcesForApplication(pack)
            var id = res.getIdentifier(name, "drawable", pack)
            if (id == 0) id = res.getIdentifier(name, "mipmap", pack)
            if (id == 0) null else res.getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null)
        } catch (_: Exception) { null }
    }

    @Volatile var factory: (Context) -> Source = { PmSource(it.applicationContext) }

    fun source(ctx: Context): Source = factory(ctx)

    /** Mapa do appfilter: "pacote/classe" → drawable, e "pacote" → primeiro drawable do pacote. */
    class Filter(val byComponent: Map<String, String>, val byPackage: Map<String, String>) {
        fun lookup(c: ComponentName): String? {
            val cls = if (c.className.startsWith(".")) c.packageName + c.className else c.className
            return byComponent["${c.packageName}/$cls"] ?: byPackage[c.packageName]
        }
    }

    private val cache = ConcurrentHashMap<String, Filter>()

    fun clearCache() = cache.clear()

    fun filter(ctx: Context, pack: String): Filter? =
        cache[pack] ?: source(ctx).appFilter(pack)?.let { parse(it) }?.also { cache[pack] = it }

    /** Lê <item component="ComponentInfo{pkg/cls}" drawable="nome"/>. */
    fun parse(p: XmlPullParser): Filter {
        val byComp = HashMap<String, String>()
        val byPkg = HashMap<String, String>()
        try {
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && p.name == "item") {
                    val comp = p.getAttributeValue(null, "component")
                    val draw = p.getAttributeValue(null, "drawable")
                    val key = comp?.let { normalize(it) }
                    if (key != null && !draw.isNullOrBlank()) {
                        byComp.putIfAbsent(key, draw)
                        byPkg.putIfAbsent(key.substringBefore('/'), draw)
                    }
                }
                ev = p.next()
            }
        } catch (_: Exception) {
        }
        return Filter(byComp, byPkg)
    }

    /** "ComponentInfo{pkg/cls launchParam=…}" → "pkg/cls" (classe relativa vira absoluta). */
    fun normalize(raw: String): String? {
        val inner = raw.substringAfter("ComponentInfo{", "").substringBeforeLast('}').trim()
        if (inner.isEmpty() || '/' !in inner) return null
        val pkg = inner.substringBefore('/').trim()
        var cls = inner.substringAfter('/').trim().split(' ', '\t').first()
        if (cls.startsWith(".")) cls = pkg + cls
        if (pkg.isEmpty() || cls.isEmpty()) return null
        return "$pkg/$cls"
    }

    /** Desenho do pacote para o app, ou null se o pacote não desenhou esse app. */
    fun drawableFor(ctx: Context, pack: String, component: ComponentName?): Drawable? {
        component ?: return null
        val name = filter(ctx, pack)?.lookup(component) ?: return null
        return source(ctx).drawable(pack, name)
    }
}
