package com.igor.atalhos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class HealthPermissionsRationaleActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mode by produceState(ThemeMode.SISTEMA) { value = Store.theme(this@HealthPermissionsRationaleActivity) }
            AtalhosTheme(mode) {
                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text("Privacidade · Saúde", fontWeight = FontWeight.SemiBold) })
                    }
                ) { pad ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "Como o Atalhos Bloqueio usa seus dados do Health Connect",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Os dados de saúde (passos, batimentos cardíacos, sono, calorias, distância, hidratação e sinais vitais) são lidos exclusivamente para exibir seus widgets ao vivo na tela de bloqueio.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "Nenhuma informação de saúde é enviada para servidores externos, compartilhada com terceiros ou usada para anúncios. Tudo permanece salvo apenas localmente no seu celular.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { finish() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Entendi")
                        }
                    }
                }
            }
        }
    }
}
