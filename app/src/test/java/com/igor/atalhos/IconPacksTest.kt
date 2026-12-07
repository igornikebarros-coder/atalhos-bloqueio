package com.igor.atalhos

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream

/**
 * v1.2.9 — bloqueio sempre monocromático, ícone original do APK (sem tema) e pacotes de ícones.
 * Pacotes reais: HyperOS 4 Icons (nosso), Lines Free 3.9.12 e Whicons 26.0.1 (APKPure, dez/2026):
 * appfilter.xml reais + desenhos reais extraídos dos APKs.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class IconPacksTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val out = File("/workspace/atalhos_previews/v129").apply { mkdirs() }
    private val px = 128

    companion object {
        const val HYPER = "com.igor.hyperos4icons"
        const val LINES = "com.natewren.linesfree"
        const val WHICONS = "com.whicons.iconpack"
        val TAGS = mapOf(HYPER to "hyper", LINES to "lines", WHICONS to "whicons")
        val FILES = mapOf(HYPER to "hyperos4.xml", LINES to "lines.xml", WHICONS to "whicons.xml")
    }

    data class App(val pkg: String, val cls: String, val label: String, val bg: Int?, val bgRes: Int, val fg: Int, val mono: Int)

    private val reals = listOf(
        App("com.spotify.music", "com.spotify.music.MainActivity", "Spotify", Color.BLACK, 0, R.drawable.real_spotify_fg, R.drawable.real_spotify_fg),
        App("com.whatsapp", "com.whatsapp.Main", "WhatsApp", null, R.drawable.real_whatsapp_bg, R.drawable.real_whatsapp_fg, R.drawable.real_whatsapp_mono),
        App("com.instagram.android", "com.instagram.android.activity.MainTabActivity", "Instagram", null, R.drawable.real_instagram_bg, R.drawable.real_instagram_fg, R.drawable.real_instagram_mono),
        App("com.nu.production", "br.com.nubank.app.LegacySplashActivity", "Nubank", 0xFF820AD1.toInt(), 0, R.drawable.real_nubank_fg, R.drawable.real_nubank_fg),
        App("com.mercadolibre", "com.mercadolibre.SplashActivityAliasDefault", "Mercado Livre", 0xFFFFE600.toInt(), 0, R.drawable.real_ml_fg, 0),
        App("com.google.android.youtube", "com.google.android.youtube.app.honeycomb.Shell\$HomeActivity", "YouTube", null, R.drawable.real_youtube_bg, R.drawable.real_youtube_fg, R.drawable.real_youtube_mono),
        App("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome", Color.WHITE, 0, R.drawable.real_chrome_fg, R.drawable.real_chrome_mono),
    )

    /** Apps de sistema Samsung que o HyperOS 4 Icons desenha. */
    private val samsung = listOf(
        "com.sec.android.app.camera" to "com.sec.android.app.camera.Camera",
        "com.sec.android.app.sbrowser" to "com.sec.android.app.sbrowser.SBrowserMainActivity",
        "com.samsung.android.dialer" to "com.samsung.android.dialer.DialtactsActivity",
        "com.samsung.android.messaging" to "com.android.mms.ui.ConversationComposer",
        "com.android.settings" to "com.android.settings.Settings",
        "com.sec.android.gallery3d" to "com.samsung.android.gallery.app.activity.GalleryActivity",
    )

    private fun d(id: Int): Drawable = ContextCompat.getDrawable(ctx, id)!!.mutate()

    fun original(pkg: String): Drawable? {
        val r = reals.firstOrNull { it.pkg == pkg } ?: return if (samsung.any { it.first == pkg }) AdaptiveIconDrawable(ColorDrawable(0xFF1E6FE8.toInt()), ColorDrawable(Color.TRANSPARENT)) else null
        val bg = if (r.bg != null) ColorDrawable(r.bg) else d(r.bgRes)
        return if (r.mono != 0) AdaptiveIconDrawable(bg, d(r.fg), d(r.mono)) else AdaptiveIconDrawable(bg, d(r.fg))
    }

    /** O que a One UI devolve com o HyperOS 4 Icons aplicado pelo Theme Park: placa branca + ícone a 0,86. */
    fun themeParkComposite(pkg: String): Drawable {
        val b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        d(R.drawable.pack_hyper_iconback).apply { setBounds(0, 0, 192, 192) }.draw(c)
        val inset = (192 * (1 - 0.86f) / 2).toInt()
        original(pkg)!!.apply { setBounds(inset, inset, 192 - inset, 192 - inset) }.draw(c)
        return BitmapDrawable(ctx.resources, b)
    }

    /** Fonte de apps como na One UI com tema: icon() já vem tematizado; originalIcon() é o do APK. */
    inner class ThemedSource(private val apkReadable: Boolean = true) : AppSource {
        private val all = reals.map { it.pkg to it.cls } + samsung
        override fun launchables() = all.map { LaunchableApp(it.first, it.first) }
        override fun label(pkg: String) = reals.firstOrNull { it.pkg == pkg }?.label ?: pkg
        override fun launchIntent(pkg: String): Intent? = all.firstOrNull { it.first == pkg }?.let { Intent().setComponent(ComponentName(it.first, it.second)) }
        override fun icon(pkg: String): Drawable? = themeParkComposite(pkg)
        override fun originalIcon(pkg: String): Drawable? = if (apkReadable) original(pkg) else null
    }

    inner class TestPacks : IconPacks.Source {
        override fun packs() = listOf(IconPacks.Pack(HYPER, "HyperOS 4 Icons"), IconPacks.Pack(LINES, "Lines Free"), IconPacks.Pack(WHICONS, "Whicons"))
        override fun appFilter(pack: String): XmlPullParser? {
            val f = FILES[pack] ?: return null
            val s = javaClass.classLoader!!.getResourceAsStream("packs/$f") ?: return null
            return Xml.newPullParser().apply { setInput(s, "UTF-8") }
        }
        override fun drawable(pack: String, name: String): Drawable? {
            val id = ctx.resources.getIdentifier("pack_${TAGS[pack]}_$name", "drawable", ctx.packageName)
            return if (id == 0) null else d(id)
        }
    }

    @Before fun setUp() {
        Apps.factory = { ThemedSource() }
        IconPacks.factory = { TestPacks() }
        IconPacks.clearCache()
        Store.globalPackCache = IconPacks.ORIGINAL
    }

    @After fun tearDown() {
        Apps.factory = { FakeAppSource() }
        IconPacks.factory = { IconPacks.PmSource(it.applicationContext) }
        IconPacks.clearCache()
        Store.globalPackCache = IconPacks.ORIGINAL
    }

    private fun save(b: Bitmap, name: String) = FileOutputStream(File(out, "$name.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }

    private fun lock(pkg: String, pack: String? = null, mono: Boolean = false) =
        WidgetRenderer.iconBitmap(ctx, WidgetCfg(pkg, mono, pack = pack), ResolvedTheme.ESCURO, px, false)!!

    private fun nonWhite(b: Bitmap): Int {
        var n = 0
        for (x in 0 until b.width) for (y in 0 until b.height) {
            val p = b.getPixel(x, y)
            if (Color.alpha(p) > 10 && (Color.red(p) < 250 || Color.green(p) < 250 || Color.blue(p) < 250)) n++
        }
        return n
    }

    private fun bboxFill(b: Bitmap): Float {
        var x0 = b.width; var y0 = b.height; var x1 = -1; var y1 = -1; var cnt = 0
        for (y in 0 until b.height) for (x in 0 until b.width) if (Color.alpha(b.getPixel(x, y)) > 128) {
            cnt++; if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
        }
        return if (x1 < 0) 0f else cnt.toFloat() / ((x1 - x0 + 1) * (y1 - y0 + 1))
    }

    private fun cover(b: Bitmap): Float {
        var cnt = 0
        for (y in 0 until b.height) for (x in 0 until b.width) if (Color.alpha(b.getPixel(x, y)) > 128) cnt++
        return cnt.toFloat() / (b.width * b.height)
    }

    private fun same(a: Bitmap, b: Bitmap): Boolean {
        for (x in 0 until a.width) for (y in 0 until a.height) {
            val p = a.getPixel(x, y); val q = b.getPixel(x, y)
            if (maxOf(Math.abs(Color.alpha(p) - Color.alpha(q)), Math.abs(Color.red(p) - Color.red(q)), Math.abs(Color.green(p) - Color.green(q)), Math.abs(Color.blue(p) - Color.blue(q))) > 2) return false
        }
        return true
    }

    /** Glifo branco, com conteúdo, sem bloco/placa. */
    private fun assertGlyph(b: Bitmap, what: String) {
        assertEquals("$what: só branco", 0, nonWhite(b))
        val c = cover(b)
        assertTrue("$what: vazio ($c)", c > 0.02f)
        assertTrue("$what: bloco cheio (bboxFill=${bboxFill(b)})", bboxFill(b) < 0.93f)
        assertTrue("$what: placa (cobertura=$c)", c < 0.50f)
    }

    private fun originalMono(pkg: String) = WidgetRenderer.loadIcon(original(pkg), true, px, Color.WHITE)!!

    @Test fun lockIsAlwaysMonoAndUsesApkIconNotThemedOne() {
        for (r in reals) {
            val b = lock(r.pkg, mono = false)               // usuário nunca ligou "monocromático"
            save(b, "orig_${r.label}")
            assertGlyph(b, "${r.label} original")
            assertTrue("${r.label}: deve vir do APK, não do ícone tematizado", same(b, originalMono(r.pkg)))
            // tela inicial colorida continua igual (ícone do sistema)
            val home = WidgetRenderer.iconBitmap(ctx, WidgetCfg(r.pkg, false), ResolvedTheme.ESCURO, px, true)!!
            assertTrue("${r.label}: tela inicial colorida", nonWhite(home) > 100)
        }
    }

    @Test fun themeParkCompositeBecomesLogoNotSquare() {
        // APK ilegível → cai no ícone tematizado (placa branca do Theme Park): deve sair o logo, não um quadrado
        Apps.factory = { ThemedSource(apkReadable = false) }
        for (r in reals) {
            save(WidgetRenderer.loadIcon(themeParkComposite(r.pkg), false, px)!!, "themepark_in_${r.label}")
            val naive = WidgetRenderer.loadIcon(themeParkComposite(r.pkg), true, px, Color.WHITE)!!
            save(naive, "themepark_v128_${r.label}")
            val b = lock(r.pkg)
            save(b, "themepark_v129_${r.label}")
            assertGlyph(b, "${r.label} Theme Park")
        }
    }

    @Test fun hyperOsPackMappedAndUnmapped() {
        for ((pkg, _) in samsung) {
            val b = lock(pkg, HYPER)
            save(b, "hyper_${pkg.substringAfterLast('.')}")
            assertGlyph(b, "HyperOS $pkg")
        }
        for (r in reals) {
            val b = lock(r.pkg, HYPER)
            save(b, "hyper_unmapped_${r.label}")
            assertTrue("${r.label}: não mapeado no HyperOS → ícone original (sem iconback)", same(b, originalMono(r.pkg)))
            assertGlyph(b, "HyperOS não mapeado ${r.label}")
        }
    }

    /** Pacotes de terceiros (Lines/Whicons) ficam só na máquina de build, fora do git (direitos dos autores). */
    private fun thirdParty() = assumeTrue("fixtures de Lines/Whicons ausentes",
        javaClass.classLoader!!.getResource("packs/lines.xml") != null && javaClass.classLoader!!.getResource("packs/whicons.xml") != null &&
            ctx.resources.getIdentifier("pack_whicons_spotify", "drawable", ctx.packageName) != 0)

    @Test fun linesAndWhiconsPacks() {
        thirdParty()
        for (pack in listOf(LINES, WHICONS)) {
            for (r in reals) {
                val comp = ComponentName(r.pkg, r.cls)
                val name = IconPacks.filter(ctx, pack)!!.lookup(comp)
                assertNotNull("${TAGS[pack]}: ${r.label} deve estar no appfilter", name)
                val b = lock(r.pkg, pack)
                save(b, "${TAGS[pack]}_${r.label}")
                assertGlyph(b, "${TAGS[pack]} ${r.label}")
                val drawn = IconPacks.drawableFor(ctx, pack, comp)
                if (drawn == null) assertTrue("${r.label}: desenho ausente → original", same(b, originalMono(r.pkg)))
                else assertTrue("${r.label}: deve usar o desenho do pacote", !same(b, originalMono(r.pkg)))
            }
        }
        // Lines declara mercado_libre no appfilter, mas o desenho não existe no APK → original
        assertNull(IconPacks.drawableFor(ctx, LINES, ComponentName("com.mercadolibre", "com.mercadolibre.SplashActivityAliasDefault")))
    }

    @Test fun globalPackAndPerShortcutOverride() {
        thirdParty()
        Store.globalPackCache = WHICONS
        val global = lock("com.spotify.music")
        assertTrue(same(global, WidgetRenderer.packDrawableMono(TestPacks().drawable(WHICONS, "spotify")!!, px, Color.WHITE)!!))
        val forcedOriginal = lock("com.spotify.music", IconPacks.ORIGINAL)
        assertTrue(same(forcedOriginal, originalMono("com.spotify.music")))
        val lines = lock("com.spotify.music", LINES)
        assertTrue(!same(lines, global))
    }

    @Test fun appFilterParsing() {
        assertEquals("com.google.android.youtube/com.google.android.youtube.app.honeycomb.Shell\$HomeActivity",
            IconPacks.normalize("ComponentInfo{com.google.android.youtube/com.google.android.youtube.app.honeycomb.Shell\$HomeActivity launchParam=MultiScreenLaunchParams { mDisplayId=0 mFlags=0 }}"))
        assertEquals("a.b/a.b.Main", IconPacks.normalize("ComponentInfo{a.b/.Main}"))
        assertNull(IconPacks.normalize(":BROWSER"))
        val h = IconPacks.filter(ctx, HYPER)!!
        assertEquals("hyper_camera", h.lookup(ComponentName("com.sec.android.app.camera", "com.sec.android.app.camera.Camera")))
        assertNull(h.lookup(ComponentName("com.spotify.music", "com.spotify.music.MainActivity")))
        if (javaClass.classLoader!!.getResource("packs/lines.xml") != null) assertTrue(IconPacks.filter(ctx, LINES)!!.byComponent.size > 9000)
    }
}
