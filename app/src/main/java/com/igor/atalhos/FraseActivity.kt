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
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/** Escrever ou editar a frase de um widget 2x1. */
class FraseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val kindTitle = Widgets.kindOf(this, id)?.title ?: "Frase 2x1"
        setContent {
            val mode by produceState(ThemeMode.SISTEMA) { value = Store.theme(this@FraseActivity) }
            val initial by produceState("") { value = Store.get(this@FraseActivity, id)?.frase.orEmpty() }
            var text by androidx.compose.runtime.remember(initial) { mutableStateOf(initial) }
            AtalhosTheme(mode) {
                FraseEditorContent(
                    subtitle = kindTitle,
                    text = text,
                    onText = { text = it },
                    onSave = { save(id, text) },
                    onBack = { finish() },
                )
            }
        }
    }

    private fun save(id: Int, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        lifecycleScope.launch {
            val prev = Store.get(this@FraseActivity, id)
            val cfg = (prev ?: WidgetCfg()).copy(frase = trimmed)
            Store.set(this@FraseActivity, id, cfg)
            Widgets.update(this@FraseActivity, id, cfg)
            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            finish()
        }
    }
}
