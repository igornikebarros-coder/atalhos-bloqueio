package com.igor.atalhos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HEALTH_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss")
private val HEALTH_PT_BR = Locale.forLanguageTag("pt-BR")

/** Cartão limpo e compacto de Saúde ao vivo para a Tela inicial. */
@Composable
fun HealthHomeSummaryCard(
    snapshot: HealthSnapshot,
    syncing: Boolean,
    liveSyncEnabled: Boolean,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val statusLabel = when {
        snapshot.sdkAvailability == HealthSdkAvailability.UNAVAILABLE -> "Indisponível"
        snapshot.sdkAvailability == HealthSdkAvailability.UPDATE_REQUIRED -> "Atualizar"
        !snapshot.hasAnyPermission -> "Não conectado"
        liveSyncEnabled -> "Ao vivo"
        else -> "Conectado"
    }
    val statusContainer = if (snapshot.hasAnyPermission) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val statusContent = if (snapshot.hasAnyPermission) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Saúde ao vivo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(color = statusContainer, shape = RoundedCornerShape(999.dp)) {
                Text(
                    statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusContent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (!snapshot.hasAnyPermission) {
            Text(
                "Conecte ao Health Connect para exibir passos, BPM, sono, água e sinais vitais ao vivo na tela de bloqueio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onConnect, modifier = Modifier.weight(1f)) {
                    Text("Conectar Saúde", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onOpenSettings) {
                    Text("Configurar")
                }
            }
        } else {
            HealthLiveMetricsGrid(snapshot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val syncedLabel = if (snapshot.lastSyncedMs > 0L) {
                    val hhmmss = Instant.ofEpochMilli(snapshot.lastSyncedMs)
                        .atZone(ZoneId.systemDefault())
                        .format(HEALTH_TIME_FMT)
                    "Atualizado às $hhmmss"
                } else {
                    "Pronto para sincronizar"
                }
                Text(
                    syncedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefresh, enabled = !syncing, modifier = Modifier.size(36.dp)) {
                    if (syncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Atualizar agora", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Configurar Saúde", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Cartão completo de configurações do Samsung Health / Health Connect para a tela Configurações. */
@Composable
fun HealthSettingsCard(
    snapshot: HealthSnapshot,
    syncing: Boolean,
    liveSyncEnabled: Boolean,
    onToggleLiveSync: (Boolean) -> Unit,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSamsungHealth: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onSaveGoals: (stepGoal: Int, hydrationGoalMl: Int) -> Unit,
) {
    var stepInput by remember(snapshot.stepGoal) { mutableStateOf(snapshot.stepGoal.toString()) }
    var waterInput by remember(snapshot.hydrationGoalMl) { mutableStateOf(snapshot.hydrationGoalMl.toString()) }

    LaunchedEffect(snapshot.stepGoal) { stepInput = snapshot.stepGoal.toString() }
    LaunchedEffect(snapshot.hydrationGoalMl) { waterInput = snapshot.hydrationGoalMl.toString() }

    val statusLabel = when {
        snapshot.sdkAvailability == HealthSdkAvailability.UNAVAILABLE -> "Indisponível"
        snapshot.sdkAvailability == HealthSdkAvailability.UPDATE_REQUIRED -> "Atualizar Health Connect"
        !snapshot.hasAnyPermission -> "Não conectado"
        snapshot.grantedCount >= snapshot.totalCount -> "Conectado"
        else -> "Parcial (${snapshot.grantedCount}/${snapshot.totalCount})"
    }

    val statusContainer = if (snapshot.hasAnyPermission) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val statusContent = if (snapshot.hasAnyPermission) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Samsung Health",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(color = statusContainer, shape = RoundedCornerShape(999.dp)) {
                Text(
                    statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusContent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Text(
            "Ative em Samsung Health → Configurações → Health Connect para sincronizar os widgets na tela de bloqueio.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = onConnect, modifier = Modifier.weight(1f)) {
                Text(
                    if (snapshot.hasAnyPermission) "Permissões" else "Conectar ao Health Connect",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (snapshot.hasAnyPermission) {
                FilledTonalButton(onClick = onRefresh, enabled = !syncing) {
                    if (syncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Atualizar agora", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Atualizar")
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenSamsungHealth, modifier = Modifier.weight(1f)) {
                Text("Samsung Health", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onOpenHealthConnect, modifier = Modifier.weight(1f)) {
                Text("Health Connect", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    "Sincronização em tempo real",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (liveSyncEnabled) "Ativa: atualiza a cada 5s no app, a cada 30s em segundo plano, ao acender a tela e a cada passo."
                    else "Desativada: atualiza apenas ao desbloquear e em segundo plano a cada 15 min.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = liveSyncEnabled, onCheckedChange = onToggleLiveSync)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        Text(
            "Metas diárias",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = stepInput,
                onValueChange = { v -> stepInput = v.filter { it.isDigit() }.take(6) },
                label = { Text("Passos") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = waterInput,
                onValueChange = { v -> waterInput = v.filter { it.isDigit() }.take(5) },
                label = { Text("Água (ml)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        val parsedSteps = stepInput.toIntOrNull()
        val parsedWater = waterInput.toIntOrNull()
        val goalsChanged = (parsedSteps != null && parsedSteps != snapshot.stepGoal) ||
            (parsedWater != null && parsedWater != snapshot.hydrationGoalMl)
        if (goalsChanged) {
            FilledTonalButton(
                onClick = {
                    val s = (parsedSteps ?: snapshot.stepGoal).coerceIn(1000, 100000)
                    val w = (parsedWater ?: snapshot.hydrationGoalMl).coerceIn(250, 10000)
                    onSaveGoals(s, w)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Salvar metas")
            }
        }
    }
}

@Composable
fun HealthLiveMetricsGrid(snapshot: HealthSnapshot) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HealthMetricPill(
                label = "Passos",
                value = HealthWidgetRenderer.formatInt(snapshot.steps),
                modifier = Modifier.weight(1f),
            )
            HealthMetricPill(
                label = "Batimentos",
                value = snapshot.heartRateBpm?.let { "$it bpm" } ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HealthMetricPill(
                label = "Calorias · Dist.",
                value = String.format(
                    HEALTH_PT_BR,
                    "%s kcal · %.1f km",
                    HealthWidgetRenderer.formatInt(snapshot.displayCaloriesKcal.toLong()),
                    snapshot.distanceKm,
                ),
                modifier = Modifier.weight(1f),
            )
            HealthMetricPill(
                label = "Sono",
                value = snapshot.sleepTotalMinutes?.let { HealthWidgetRenderer.formatDuration(it) } ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HealthMetricPill(
                label = "Água · SpO₂",
                value = "${HealthWidgetRenderer.formatInt(snapshot.hydrationMl.toLong())} ml · ${snapshot.spo2Percent?.let { "$it%" } ?: "—"}",
                modifier = Modifier.weight(1f),
            )
            val vitalsSummary = buildList {
                snapshot.respiratoryRate?.let { add("$it rpm") }
                if (snapshot.bpSystolic != null && snapshot.bpDiastolic != null) {
                    add("${snapshot.bpSystolic}/${snapshot.bpDiastolic}")
                }
                snapshot.bodyTempC?.let { add(String.format(HEALTH_PT_BR, "%.1f°C", it)) }
            }.joinToString(" · ").ifEmpty { "—" }
            HealthMetricPill(
                label = "Sinais Vitais",
                value = vitalsSummary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HealthMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
