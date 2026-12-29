package com.igor.atalhos

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import java.io.File
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Os 4 widgets de bloqueio precisam ter exatamente os mesmos atributos de elegibilidade
 * do One UI que no v1.2.2 (quando os 4 apareciam no seletor). O v1.2.3 trocou
 * widgetStyle para colorful nos atalhos 1x1/2x1 e eles sumiram do seletor.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class LockEligibilityTest {

    private val ctx = ApplicationProvider.getApplicationContext<Application>()

    private data class LockWidget(
        val name: String,
        val cls: Class<*>,
        val xml: String,
        val label: String,
        val configure: String?,
    )

    private val locks = listOf(
        LockWidget("LockShortcut1x1", LockShortcut1x1::class.java, "widget_lock_1x1", "widget_lock_1x1", "com.igor.atalhos.PickerActivity"),
        LockWidget("LockShortcut2x1", LockShortcut2x1::class.java, "widget_lock_2x1", "widget_lock_2x1", "com.igor.atalhos.PickerActivity"),
        LockWidget("LockFrase2x1", LockFrase2x1::class.java, "widget_lock_frase", "widget_lock_frase", "com.igor.atalhos.FraseActivity"),
        LockWidget("LockSaudacao2x1", LockSaudacao2x1::class.java, "widget_lock_saudacao", "widget_lock_saudacao", null),
    )

    private val yearLock = LockWidget("LockYear2x1", LockYear2x1::class.java, "widget_lock_year", "widget_lock_year", null)

    private val healthLocks = listOf(
        LockWidget("LockHealthSummary2x1", LockHealthSummary2x1::class.java, "widget_lock_health_summary", "widget_lock_health_summary", null),
        LockWidget("LockHealthSteps1x1", LockHealthSteps1x1::class.java, "widget_lock_health_steps_1x1", "widget_lock_health_steps_1x1", null),
        LockWidget("LockHealthSteps2x1", LockHealthSteps2x1::class.java, "widget_lock_health_steps_2x1", "widget_lock_health_steps_2x1", null),
        LockWidget("LockHealthHeart1x1", LockHealthHeart1x1::class.java, "widget_lock_health_heart", "widget_lock_health_heart", null),
        LockWidget("LockHealthSleep2x1", LockHealthSleep2x1::class.java, "widget_lock_health_sleep", "widget_lock_health_sleep", null),
        LockWidget("LockHealthCalories2x1", LockHealthCalories2x1::class.java, "widget_lock_health_calories", "widget_lock_health_calories", null),
        LockWidget("LockHealthHydration2x1", LockHealthHydration2x1::class.java, "widget_lock_health_hydration", "widget_lock_health_hydration", null),
        LockWidget("LockHealthVitals2x1", LockHealthVitals2x1::class.java, "widget_lock_health_vitals", "widget_lock_health_vitals", null),
    )

    private fun stream(path: String): InputStream =
        javaClass.classLoader!!.getResourceAsStream(path) ?: error("recurso de teste ausente: $path")

    private fun parse(stream: InputStream) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder().parse(stream)

    private fun attrs(el: Element): Map<String, String> {
        val out = linkedMapOf<String, String>()
        val a = el.attributes
        for (i in 0 until a.length) {
            val n = a.item(i)
            val local = n.localName ?: n.nodeName.substringAfter(':', n.nodeName)
            if (local == "xmlns" || n.nodeName.startsWith("xmlns")) continue
            out[local] = n.nodeValue
        }
        return out
    }

    private fun receivers(doc: org.w3c.dom.Document): Map<String, Element> {
        val out = mutableMapOf<String, Element>()
        val list = doc.getElementsByTagName("receiver")
        for (i in 0 until list.length) {
            val el = list.item(i) as Element
            val name = el.getAttribute("android:name").ifEmpty { el.getAttribute("name") }
            val short = name.substringAfterLast('.')
            if (short.startsWith("Lock")) out[short] = el
        }
        return out
    }

    private fun receiverMeta(el: Element): Map<String, String> {
        val out = mutableMapOf<String, String>()
        val list = el.getElementsByTagName("meta-data")
        for (i in 0 until list.length) {
            val m = list.item(i) as Element
            fun attr(k: String) = m.getAttribute("android:$k").ifEmpty { m.getAttribute(k) }
            out[attr("name")] = attr("value").ifEmpty { attr("resource") }
        }
        return out
    }

    private fun receiverActions(el: Element): Set<String> {
        val out = mutableSetOf<String>()
        val list = el.getElementsByTagName("action")
        for (i in 0 until list.length) {
            val a = list.item(i) as Element
            out += a.getAttribute("android:name").ifEmpty { a.getAttribute("name") }
        }
        return out
    }

    private fun currentProviderFile(name: String): File {
        val candidates = listOf(
            File("src/main/res/xml/$name.xml"),
            File("app/src/main/res/xml/$name.xml"),
            File("/workspace/atalhos/app/src/main/res/xml/$name.xml"),
        )
        return candidates.firstOrNull { it.isFile } ?: error("não achei $name.xml (cwd=${File(".").canonicalPath})")
    }

    private fun mergedManifestFile(): File {
        val roots = listOf(File("."), File(".."), File("/workspace/atalhos/app"), File("/workspace/atalhos"))
            .map { it.canonicalFile }
            .distinct()
        for (root in roots) {
            val dir = if (root.name == "app") root else File(root, "app")
            val base = File(dir, "build/intermediates/merged_manifest")
            if (!base.isDirectory) continue
            val hits = base.walkTopDown().filter { it.name == "AndroidManifest.xml" && "androidTest" !in it.path }.toList()
            val debug = hits.firstOrNull { "debug" in it.path.lowercase() } ?: hits.firstOrNull()
            if (debug != null) return debug
        }
        error("manifesto mesclado não encontrado (rode processDebugMainManifest)")
    }

    /** Atributos que o One UI usa para colocar o widget no seletor da tela de bloqueio. */
    private val eligibilityKeys = setOf(
        "widgetStyle", "targetHost", "widgetSize", "widgetCategory",
        "minWidth", "minHeight", "targetCellWidth", "targetCellHeight",
        "initialLayout", "previewLayout", "resizeMode", "updatePeriodMillis",
        "configure", "configureLockScreen",
    )

    @Test fun lockProviderXmlMatchesV122Exactly() {
        for (w in locks) {
            val current = attrs(parse(currentProviderFile(w.xml).inputStream()).documentElement)
            val golden = attrs(parse(stream("v1.2.2/${w.xml}.xml")).documentElement)
            assertEquals("${w.xml}: o XML do provider de bloqueio deve ser idêntico ao v1.2.2", golden, current)
            assertEquals("${w.xml}: widgetStyle", "monotone", current["widgetStyle"])
            assertEquals("${w.xml}: targetHost", "lock_and_aod", current["targetHost"])
            assertEquals("${w.xml}: widgetCategory", "home_screen", current["widgetCategory"])
            assertTrue("${w.xml}: faltam atributos de elegibilidade ${eligibilityKeys - current.keys}", eligibilityKeys.minus(current.keys).let { missing ->
                // configure / configureLockScreen são opcionais (Saudação no v1.2.2 não tem)
                missing.all { it == "configure" || it == "configureLockScreen" }
            })
        }
    }

    @Test fun mergedManifestLockReceiversMatchV122() {
        val merged = parse(mergedManifestFile().inputStream())
        val golden = parse(stream("v1.2.2/AndroidManifest.xml"))
        val now = receivers(merged)
        val was = receivers(golden)
        assertEquals("os 4 widgets de bloqueio do v1.2.2 devem continuar no manifesto", was.keys, now.keys - yearLock.name - healthLocks.map { it.name }.toSet())
        assertTrue("novo provider de bloqueio do progresso do ano ausente", yearLock.name in now.keys)
        for (w in locks) {
            val a = now[w.name] ?: error("receiver ${w.name} sumiu do manifesto mesclado")
            val b = was[w.name]!!
            fun exported(el: Element) = el.getAttribute("android:exported").ifEmpty { el.getAttribute("exported") }
            assertEquals("${w.name}: exported", "true", exported(a))
            assertEquals("${w.name}: exported vs v1.2.2", exported(b), exported(a))
            val metaA = receiverMeta(a)
            val metaB = receiverMeta(b)
            assertEquals("${w.name}: meta-data vs v1.2.2", metaB, metaA)
            assertEquals("${w.name}: widgetStyle=complication", "complication", metaA["widgetStyle"])
            assertEquals("${w.name}: provider xml", "@xml/${w.xml}", metaA["android.appwidget.provider"])
            if (w.configure != null) {
                assertEquals("${w.name}: semConfigureActivity", w.configure, metaA["android.appwidget.provider.semConfigureActivity"])
            }
            val actions = setOf(
                "android.appwidget.action.APPWIDGET_UPDATE",
                "android.appwidget.action.APPWIDGET_UPDATE_OPTIONS",
            )
            assertEquals("${w.name}: intent-filters", actions, receiverActions(a))
            assertEquals("${w.name}: intent-filters vs v1.2.2", receiverActions(b), receiverActions(a))
        }
    }

    @Test fun packagedReceiversExposeV122LockMetadata() {
        val pm = ctx.packageManager
        for (w in locks) {
            val cn = ComponentName(ctx, w.cls)
            val info = pm.getReceiverInfo(cn, PackageManager.GET_META_DATA)
            assertTrue("${w.name}: precisa ser exported", info.exported)
            assertNotNull("${w.name}: meta-data ausente", info.metaData)
            assertEquals("${w.name}: widgetStyle", "complication", info.metaData.getString("widgetStyle"))
            val providerRes = info.metaData.getInt("android.appwidget.provider", 0)
            assertTrue("${w.name}: provider xml", providerRes != 0)
            assertEquals("${w.name}: provider name", w.xml, ctx.resources.getResourceEntryName(providerRes))
            if (w.configure != null) {
                assertEquals(
                    "${w.name}: semConfigureActivity",
                    w.configure,
                    info.metaData.getString("android.appwidget.provider.semConfigureActivity"),
                )
            }
            val hits = pm.queryBroadcastReceivers(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE), 0)
                .any { it.activityInfo.name == w.cls.name }
            assertTrue("${w.name}: não recebe APPWIDGET_UPDATE", hits)
        }
    }
    /** O novo provider de bloqueio (Progresso do ano, 2x1) copia a estrutura do provider de bloqueio da Saudação (que funciona). */
    @Test fun newYearLockProviderCopiesWorkingLockSaudacaoStructure() {
        val year = attrs(parse(currentProviderFile(yearLock.xml).inputStream()).documentElement)
        val saud = attrs(parse(currentProviderFile("widget_lock_saudacao").inputStream()).documentElement)
        // só os layouts diferem (conteúdo próprio)
        val ignore = setOf("initialLayout", "previewLayout")
        assertEquals(saud.filterKeys { it !in ignore }, year.filterKeys { it !in ignore })
        assertEquals("monotone", year["widgetStyle"])
        assertEquals("lock_and_aod", year["targetHost"])
        assertEquals("small", year["widgetSize"])

        val merged = receivers(parse(mergedManifestFile().inputStream()))
        val a = merged[yearLock.name] ?: error("receiver ${yearLock.name} ausente")
        val b = merged["LockSaudacao2x1"]!!
        val metaA = receiverMeta(a).toMutableMap()
        val metaB = receiverMeta(b).toMutableMap()
        metaA.remove("android.appwidget.provider")
        metaB.remove("android.appwidget.provider")
        assertEquals(metaB, metaA)
        assertEquals("complication", metaA["widgetStyle"])
        assertEquals(receiverActions(b), receiverActions(a))
        assertEquals("true", a.getAttribute("android:exported").ifEmpty { a.getAttribute("exported") })
    }

    /** Os 8 providers de bloqueio do Samsung Health copiam exatamente os atributos de elegibilidade do One UI 7+. */
    @Test fun healthLockProvidersCopyWorkingOneUiLockStructure() {
        val merged = receivers(parse(mergedManifestFile().inputStream()))
        val saudReceiver = merged["LockSaudacao2x1"]!!
        val expectedMeta = receiverMeta(saudReceiver).toMutableMap().apply { remove("android.appwidget.provider") }
        val expectedActions = receiverActions(saudReceiver)

        for (w in healthLocks) {
            val prov = attrs(parse(currentProviderFile(w.xml).inputStream()).documentElement)
            assertEquals("${w.xml}: widgetStyle", "monotone", prov["widgetStyle"])
            assertEquals("${w.xml}: targetHost", "lock_and_aod", prov["targetHost"])
            assertEquals("${w.xml}: widgetCategory", "home_screen", prov["widgetCategory"])
            val is1x1 = w.name.endsWith("1x1")
            assertEquals("${w.xml}: widgetSize", if (is1x1) "tiny" else "small", prov["widgetSize"])
            assertEquals("${w.xml}: targetCellWidth", if (is1x1) "1" else "2", prov["targetCellWidth"])
            assertEquals("${w.xml}: targetCellHeight", "1", prov["targetCellHeight"])

            val rec = merged[w.name] ?: error("receiver ${w.name} ausente no manifesto mesclado")
            val meta = receiverMeta(rec).toMutableMap()
            assertEquals("${w.name}: provider xml", "@xml/${w.xml}", meta.remove("android.appwidget.provider"))
            assertEquals("${w.name}: meta-data", expectedMeta, meta)
            assertEquals("${w.name}: widgetStyle=complication", "complication", meta["widgetStyle"])
            assertEquals("${w.name}: actions", expectedActions, receiverActions(rec))
            assertEquals("${w.name}: exported", "true", rec.getAttribute("android:exported").ifEmpty { rec.getAttribute("exported") })
        }
    }
}
