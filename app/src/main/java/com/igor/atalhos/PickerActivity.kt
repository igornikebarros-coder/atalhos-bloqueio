package com.igor.atalhos

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue

/** Configuração do widget (chamada pelo launcher / One UI) e troca de app a partir do widget vazio. */
class PickerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val kind = Widgets.kindOf(this, id)
        val kindTitle = kind?.title ?: "Widget"
        setContent {
            val mode by produceState(ThemeMode.SISTEMA) { value = Store.theme(this@PickerActivity) }
            AtalhosTheme(mode) {
                val apps by produceState<List<AppItem>?>(null) { value = loadApps() }
                val cfg by produceState<WidgetCfg?>(null) { value = Store.get(this@PickerActivity, id) }
                var mono by androidx.compose.runtime.remember(cfg) { mutableStateOf(cfg?.mono ?: false) }
                PickerContent(
                    subtitle = kindTitle,
                    apps = apps,
                    selectedPkg = cfg?.pkg,
                    mono = mono,
                    onMono = { mono = it },
                    onPick = { app -> choose(id, app.pkg, mono) },
                    onBack = { finish() },
                    showMono = kind?.home != false,
                )
            }
        }
    }

    private fun choose(id: Int, pkg: String, mono: Boolean) {
        lifecycleScope.launch {
            val prev = Store.get(this@PickerActivity, id)
            val cfg = (prev ?: WidgetCfg()).copy(pkg = pkg, mono = mono)
            Store.set(this@PickerActivity, id, cfg)
            Widgets.update(this@PickerActivity, id, cfg)
            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            finish()
        }
    }

    private suspend fun loadApps(): List<AppItem> = withContext(Dispatchers.Default) {
        val src = Apps.source(this@PickerActivity)
        src.launchables().mapNotNull { a ->
            val d = src.icon(a.pkg) ?: return@mapNotNull null
            AppItem(a.pkg, a.label, d.toBitmap(96, 96).asImageBitmap())
        }
    }
}
