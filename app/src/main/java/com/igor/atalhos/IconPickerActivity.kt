package com.igor.atalhos

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/** Troca o ícone de um atalho: original, galeria interna ou foto. */
class IconPickerActivity : ComponentActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var selected by mutableStateOf("app")
    private var mono by mutableStateOf(false)
    private var photoPreview by mutableStateOf<ImageBitmap?>(null)
    private var pack by mutableStateOf<String?>(null)

    private val crop = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode != RESULT_OK) return@registerForActivityResult
        val name = res.data?.getStringExtra(CropActivity.EXTRA_FILE) ?: return@registerForActivityResult
        applyIcon("photo:$name")
    }

    private val pick = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@registerForActivityResult
        crop.launch(Intent(this, CropActivity::class.java).setData(uri).putExtra(CropActivity.EXTRA_ID, widgetId))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        widgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        setContent {
            val mode by produceState(ThemeMode.SISTEMA) { value = Store.theme(this@IconPickerActivity) }
            val cfg by produceState<WidgetCfg?>(null) {
                val c = Store.get(this@IconPickerActivity, widgetId)
                value = c
                selected = c?.icon ?: "app"
                mono = c?.mono ?: false
                pack = c?.pack
                photoPreview = previewPhoto(c?.icon)
            }
            val appIcon = produceState<ImageBitmap?>(null, cfg) {
                val pkg = cfg?.pkg ?: return@produceState
                value = Apps.source(this@IconPickerActivity).icon(pkg)?.toBitmap(96, 96)?.asImageBitmap()
            }.value
            val isLock = Widgets.kindOf(this@IconPickerActivity, widgetId)?.home == false
            val packs by produceState(emptyList<IconPacks.Pack>()) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    try { IconPacks.source(this@IconPickerActivity).packs() } catch (_: Exception) { emptyList() }
                }
            }
            AtalhosTheme(mode) {
                IconPickerContent(
                    subtitle = cfg?.pkg?.let { Apps.source(this@IconPickerActivity).label(it) } ?: "Widget",
                    appIcon = appIcon,
                    selected = selected,
                    mono = mono,
                    onMono = { checked ->
                        mono = checked
                        lifecycleScope.launch {
                            val cur = Store.get(this@IconPickerActivity, widgetId) ?: return@launch
                            val next = cur.copy(mono = checked)
                            Store.set(this@IconPickerActivity, widgetId, next)
                            Widgets.update(this@IconPickerActivity, widgetId, next)
                        }
                    },
                    onSelect = { applyIcon(it) },
                    onPickPhoto = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onBack = { finish() },
                    photoPreview = photoPreview,
                    showMono = !isLock,
                    packs = packs,
                    pack = pack,
                    onPack = { p ->
                        pack = p
                        lifecycleScope.launch {
                            val cur = Store.get(this@IconPickerActivity, widgetId) ?: return@launch
                            val next = cur.copy(pack = p)
                            Store.set(this@IconPickerActivity, widgetId, next)
                            Widgets.update(this@IconPickerActivity, widgetId, next)
                        }
                    },
                )
            }
        }
    }

    private fun applyIcon(icon: String) {
        selected = icon
        lifecycleScope.launch {
            val cur = Store.get(this@IconPickerActivity, widgetId) ?: return@launch
            val next = cur.copy(icon = icon)
            Store.set(this@IconPickerActivity, widgetId, next)
            Widgets.update(this@IconPickerActivity, widgetId, next)
            photoPreview = previewPhoto(icon)
        }
    }

    private fun previewPhoto(icon: String?): ImageBitmap? {
        if (icon == null || !icon.startsWith("photo:")) return null
        val f = Store.iconFile(this, icon.removePrefix("photo:"))
        if (!f.isFile) return null
        return BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
    }
}
