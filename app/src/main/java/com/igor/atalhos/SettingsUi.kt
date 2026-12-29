package com.igor.atalhos

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    theme: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    iconPacks: List<IconPacks.Pack>,
    iconPack: String,
    onIconPack: (String) -> Unit,
    healthSnapshot: HealthSnapshot,
    healthSyncing: Boolean,
    liveSyncEnabled: Boolean,
    onToggleLiveSync: (Boolean) -> Unit,
    onHealthConnect: () -> Unit,
    onHealthRefresh: () -> Unit,
    onOpenSamsungHealth: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onHealthSaveGoals: (Int, Int) -> Unit,
    account: Account?,
    accountPhoto: ImageBitmap?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    signInMessage: String?,
    nameSource: NameSource,
    customName: String,
    onNameSource: (NameSource) -> Unit,
    onCustomName: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Configurações", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Aparência (Tema + Pacote de ícones)
            item { Text("Aparência", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            item {
                AppCard {
                    Text("Tema do aplicativo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Vale para o app e para o fundo dos widgets da tela inicial. Na tela de bloqueio o blur nativo é preservado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        val modes = ThemeMode.entries
                        modes.forEachIndexed { i, m ->
                            SegmentedButton(
                                selected = theme == m,
                                onClick = { onTheme(m) },
                                shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                                icon = { if (theme == m) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(m.shortLabel(), maxLines = 1) },
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Text("Pacote de ícones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Na tela de bloqueio os atalhos são sempre monocromáticos. Escolha de onde vem o desenho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val options = listOf(IconPacks.ORIGINAL to "Ícone do app (original)") + iconPacks.map { it.pkg to it.label }
                    options.forEach { (key, label) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onIconPack(key) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = iconPack == key, onClick = { onIconPack(key) })
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (key == IconPacks.ORIGINAL) {
                                    Text("Ignora temas e pacotes do sistema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (iconPacks.isEmpty()) {
                        Text("Nenhum pacote de ícones instalado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Apps que o pacote não desenhou usam o ícone original.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 2. Saúde & Samsung Health
            item { Text("Saúde & Samsung Health", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            item {
                HealthSettingsCard(
                    snapshot = healthSnapshot,
                    syncing = healthSyncing,
                    liveSyncEnabled = liveSyncEnabled,
                    onToggleLiveSync = onToggleLiveSync,
                    onConnect = onHealthConnect,
                    onRefresh = onHealthRefresh,
                    onOpenSamsungHealth = onOpenSamsungHealth,
                    onOpenHealthConnect = onOpenHealthConnect,
                    onSaveGoals = onHealthSaveGoals,
                )
            }

            // 3. Conta e Saudação
            item { Text("Conta e Saudação", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            item {
                AppCard {
                    if (account == null) {
                        Text("Entre com o Google para a saudação usar seu nome.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) { Text("Entrar com Google") }
                        if (!signInMessage.isNullOrBlank()) {
                            Text(signInMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (accountPhoto != null) {
                                Image(accountPhoto, contentDescription = null, modifier = Modifier.size(52.dp).clip(CircleShape))
                            } else {
                                Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                    Text((account.name ?: account.email ?: "?").take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(account.name ?: "Conectado", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (!account.email.isNullOrBlank()) {
                                    Text(account.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            FilledTonalButton(onClick = onSignOut) { Text("Sair") }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Text("Nome na saudação", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Aparece no widget: “Bom dia, …”.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        val sources = NameSource.entries
                        sources.forEachIndexed { i, src ->
                            SegmentedButton(
                                selected = nameSource == src,
                                onClick = { onNameSource(src) },
                                shape = SegmentedButtonDefaults.itemShape(i, sources.size),
                                icon = { if (nameSource == src) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(src.label()) },
                            )
                        }
                    }
                    if (nameSource == NameSource.CUSTOM) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { if (it.length <= 40) onCustomName(it) },
                            singleLine = true,
                            placeholder = { Text("Seu nome") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (account == null) {
                        Text("Entre com o Google para usar o primeiro nome da conta.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
