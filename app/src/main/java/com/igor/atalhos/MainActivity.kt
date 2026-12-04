package com.igor.atalhos

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var tick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.RESUMED) { tick++ } }
        setContent {
            AtalhosTheme {
                val t = tick
                val rows by produceState(emptyList<WidgetRow>(), t) { value = loadRows() }
                MainContent(
                    rows = rows,
                    onChange = { id ->
                        startActivity(Intent(this, PickerActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                    },
                    onMono = { id, mono ->
                        lifecycleScope.launch {
                            val cur = Store.get(this@MainActivity, id) ?: return@launch
                            val cfg = cur.copy(mono = mono)
                            Store.set(this@MainActivity, id, cfg)
                            Widgets.update(this@MainActivity, id, cfg)
                            tick++
                        }
                    },
                    onLockSettings = {
                        try {
                            startActivity(Intent("android.settings.LOCK_SCREEN_SETTINGS"))
                        } catch (_: Exception) {
                            startActivity(Intent(Settings.ACTION_SETTINGS))
                        }
                    },
                    onPinHome = {
                        val mgr = AppWidgetManager.getInstance(this)
                        if (mgr.isRequestPinAppWidgetSupported) {
                            mgr.requestPinAppWidget(ComponentName(this, HomeShortcut1x1::class.java), null, null)
                        }
                    },
                )
            }
        }
    }

    private suspend fun loadRows(): List<WidgetRow> = withContext(Dispatchers.Default) {
        val src = Apps.source(this@MainActivity)
        Widgets.placed(this@MainActivity).map { (id, kind) ->
            val cfg = Store.get(this@MainActivity, id)
            val label = cfg?.let { src.label(it.pkg) }
            val icon = cfg?.let { WidgetRenderer.loadIcon(src.icon(it.pkg), false, 96) }?.asImageBitmap()
            WidgetRow(id, kind.title, label, icon, cfg?.mono ?: false)
        }
    }
}
