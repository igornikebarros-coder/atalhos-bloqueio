package com.igor.atalhos

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class UiPreviewTest {
    private val out = File("/workspace/atalhos_previews").also { it.mkdirs() }
    private val src = FakeAppSource()

    private fun items() = src.launchables().map { AppItem(it.pkg, it.label, src.icon(it.pkg)!!.toBitmap(96, 96).asImageBitmap()) }

    private fun shoot(file: String, mode: ThemeMode = ThemeMode.CLARO, wDp: Int = 411, hDp: Int = 891, content: @Composable () -> Unit) {
        val c = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val a = c.get()
        a.setContent { AtalhosTheme(mode) { content() } }
        c.resume()
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val d = a.resources.displayMetrics.density
        val w = (wDp * d).toInt(); val h = (hDp * d).toInt()
        val view = a.findViewById<View>(android.R.id.content)
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val f = File(out, file)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        check(f.length() > 5000) { "screenshot vazia: $f" }
    }

    @Test fun pickerPreview() = shoot("2_picker.png") {
        PickerContent("Bloqueio 2x1", items(), "com.spotify.music", false, {}, {}, {})
    }

    @Test fun pickerSearchPreview() = shoot("2b_picker_search.png") {
        PickerContent("Bloqueio 1x1", items(), null, true, {}, {}, {}, initialQuery = "goo")
    }

    private fun fakePhoto(): ImageBitmap {
        val bmp = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(android.graphics.Color.rgb(30, 120, 90))
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.WHITE
        p.textAlign = android.graphics.Paint.Align.CENTER
        p.textSize = 44f
        p.isFakeBoldText = true
        c.drawText("IB", 48f, 62f, p)
        return bmp.asImageBitmap()
    }

    @Test fun mainPreview() = shoot("3_main.png", hDp = 1400) {
        val it = items()
        MainContent(
            rows = sampleRows(it),
            theme = ThemeMode.CLARO,
            onTheme = {},
            onChange = {},
            onChangeIcon = {},
            onEditFrase = {},
            onMono = { _, _ -> },
            onLockSettings = {},
            onPinHome = {},
            account = Account("Igor Barros", "igornikebarros@gmail.com", null),
            accountPhoto = fakePhoto(),
            nameSource = NameSource.GOOGLE,
            showTip = true,
        )
    }

    @Test fun mainAmoledPreview() = shoot("8_main_v122.png", mode = ThemeMode.AMOLED, hDp = 1500) {
        val it = items()
        MainContent(
            rows = sampleRows(it),
            theme = ThemeMode.AMOLED,
            onTheme = {},
            onChange = {},
            onChangeIcon = {},
            onEditFrase = {},
            onMono = { _, _ -> },
            onLockSettings = {},
            onPinHome = {},
            account = Account("Igor Barros", "igornikebarros@gmail.com", null),
            accountPhoto = fakePhoto(),
            nameSource = NameSource.GOOGLE,
            showTip = true,
        )
    }

    private fun sampleRows(it: List<AppItem>) = listOf(
        WidgetRow(11, "Bloqueio 1x1", "Spotify", it[0].icon, false),
        WidgetRow(12, "Bloqueio 2x1", "Maps", it[2].icon, true),
        WidgetRow(15, "Saudação · bloqueio 2x1", null, null, false, isSaudacao = true, greeting = "Bom dia, Igor"),
        WidgetRow(14, "Frase · bloqueio 2x1", null, null, false, isFrase = true, frase = "Bom dia"),
        WidgetRow(13, "Tela inicial 2x1", null, null, false),
    )

    @Test fun iconPickerPreview() = shoot("5_icon_picker.png", hDp = 1600) {
        val it = items()
        IconPickerContent(
            subtitle = "Spotify",
            appIcon = it[0].icon,
            selected = "sym:music",
            mono = false,
            onMono = {},
            onSelect = {},
            onPickPhoto = {},
            onBack = {},
        )
    }

    @Test fun fraseEditorPreview() = shoot("6b_frase_editor.png") {
        FraseEditorContent("Frase · bloqueio 2x1", "A vida é feita de pequenos momentos.", {}, {}, {})
    }

    private val samplePacks = listOf(IconPacks.Pack("com.igor.hyperos4icons", "HyperOS 4 Icons"), IconPacks.Pack("com.whicons.iconpack", "Whicons"))

    /** v1.2.9: bloqueio sem chave "monocromático" + cartão "Pacote de ícones". */
    @Test fun mainV129Preview() = shoot("17_main_v129.png", mode = ThemeMode.AMOLED, hDp = 1700) {
        val it = items()
        MainContent(
            rows = listOf(
                WidgetRow(11, "Bloqueio 1x1", "Spotify", it[0].icon, false, isLock = true),
                WidgetRow(12, "Bloqueio 2x1", "Maps", it[2].icon, true, isLock = true),
                WidgetRow(13, "Tela inicial 1x1", "Maps", it[2].icon, false),
            ),
            theme = ThemeMode.AMOLED,
            onTheme = {}, onChange = {}, onChangeIcon = {}, onEditFrase = {}, onMono = { _, _ -> },
            onLockSettings = {}, onPinHome = {},
            showTip = false,
            iconPacks = samplePacks,
            iconPack = IconPacks.ORIGINAL,
        )
    }

    @Test fun iconPickerV129Preview() = shoot("17b_icon_picker_v129.png", mode = ThemeMode.AMOLED, hDp = 1000) {
        val it = items()
        IconPickerContent(
            subtitle = "Spotify", appIcon = it[0].icon, selected = "app", mono = true,
            onMono = {}, onSelect = {}, onPickPhoto = {}, onBack = {},
            showMono = false, packs = samplePacks, pack = null,
        )
    }
}
