package com.igor.atalhos

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.FileOutputStream

/** Recorta a foto em quadrado (centro) e grava uma cópia pequena nos arquivos do app. */
class CropActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val uri = intent?.data
        val id = intent?.getIntExtra(EXTRA_ID, -1) ?: -1
        if (uri == null || id < 0) { finish(); return }
        setContent {
            val mode by produceState(ThemeMode.SISTEMA) { value = Store.theme(this@CropActivity) }
            val bmp by produceState<Bitmap?>(null) { value = decode(uri)?.let { square(it, 512) } }
            AtalhosTheme(mode) {
                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Recortar em quadrado")
                    bmp?.let {
                        Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)))
                    } ?: Text("Não foi possível abrir a foto")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { finish() }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(onClick = { bmp?.let { save(id, it) } }, enabled = bmp != null, modifier = Modifier.weight(1f)) { Text("Usar foto") }
                    }
                }
            }
        }
    }

    private fun decode(uri: Uri): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
                val max = 2048
                val w = info.size.width
                val h = info.size.height
                val s = maxOf(w, h)
                if (s > max) decoder.setTargetSize(w * max / s, h * max / s)
            }
        } else {
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }
    } catch (_: Exception) { null }

    private fun square(src: Bitmap, outPx: Int): Bitmap {
        val s = minOf(src.width, src.height)
        val x = (src.width - s) / 2
        val y = (src.height - s) / 2
        val cropped = Bitmap.createBitmap(src, x, y, s, s)
        return Bitmap.createScaledBitmap(cropped, outPx, outPx, true)
    }

    private fun save(id: Int, bmp: Bitmap) {
        val name = "w$id.png"
        FileOutputStream(Store.iconFile(this, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        setResult(RESULT_OK, Intent().putExtra(EXTRA_FILE, name))
        finish()
    }

    companion object {
        const val EXTRA_FILE = "file"
        const val EXTRA_ID = "id"
    }
}
