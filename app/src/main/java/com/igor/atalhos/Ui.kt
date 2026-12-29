package com.igor.atalhos

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class AppItem(val pkg: String, val label: String, val icon: ImageBitmap)

data class WidgetRow(
    val id: Int,
    val kind: String,
    val label: String?,
    val icon: ImageBitmap?,
    val mono: Boolean,
    val isFrase: Boolean = false,
    val frase: String? = null,
    val isSaudacao: Boolean = false,
    val greeting: String? = null,
    val isYear: Boolean = false,
    val yearText: String? = null,
    /** Widget da tela de bloqueio: sempre monocromático (v1.2.9). */
    val isLock: Boolean = false,
    val isHealth: Boolean = false,
    val healthText: String? = null,
)

@Composable
fun AtalhosTheme(mode: ThemeMode = ThemeMode.SISTEMA, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val resolved = mode.resolve(systemDark)
    val ctx = LocalContext.current
    val dynamic = android.os.Build.VERSION.SDK_INT >= 31 && !isRobolectric() && mode == ThemeMode.SISTEMA
    val green = Color(0xFF0B7A5B)
    val mint = Color(0xFF4DD0A8)
    val amoledCard = Color(0xFF141414)
    val amoledMuted = Color(0xFF1E1E1E)
    val amoledText = Color(0xFFE6E6E6)
    val amoledSecondary = Color(0xFF9E9E9E)
    val amoledOutline = Color(0xFF2A2A2A)
    val scheme = when (resolved) {
        ResolvedTheme.CLARO ->
            if (dynamic) dynamicLightColorScheme(ctx)
            else lightColorScheme(
                primary = green,
                onPrimary = Color.White,
                background = Color(0xFFFAF9FD),
                surface = Color(0xFFFAF9FD),
                surfaceContainer = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFFFF),
                surfaceContainerHigh = Color(0xFFFFFFFF),
                surfaceContainerHighest = Color(0xFFFFFFFF),
                surfaceContainerLowest = Color(0xFFFAF9FD),
                secondaryContainer = Color(0xFFD4F5EA),
                onSecondaryContainer = Color(0xFF00382A),
                outline = Color(0xFFC7C5D0),
                onSurface = Color(0xFF1A1C1E),
                onSurfaceVariant = Color(0xFF5C5F66),
            )
        ResolvedTheme.ESCURO ->
            if (dynamic) dynamicDarkColorScheme(ctx)
            else darkColorScheme(
                primary = mint,
                onPrimary = Color(0xFF00382A),
                background = Color(0xFF121318),
                surface = Color(0xFF121318),
                surfaceContainer = Color(0xFF1C1F26),
                surfaceContainerLow = Color(0xFF1C1F26),
                surfaceContainerHigh = Color(0xFF1C1F26),
                surfaceContainerHighest = Color(0xFF1C1F26),
                surfaceContainerLowest = Color(0xFF121318),
                secondaryContainer = Color(0xFF1E1E1E),
                onSecondaryContainer = Color(0xFFE6E6E6),
                outline = Color(0xFF3A3D44),
                onSurface = Color(0xFFE6E6E6),
                onSurfaceVariant = Color(0xFF9E9E9E),
            )
        ResolvedTheme.AMOLED ->
            darkColorScheme(
                primary = mint,
                onPrimary = Color(0xFF00382A),
                background = Color.Black,
                surface = Color.Black,
                surfaceVariant = amoledMuted,
                surfaceContainer = amoledCard,
                surfaceContainerLow = amoledCard,
                surfaceContainerHigh = amoledCard,
                surfaceContainerHighest = amoledCard,
                surfaceContainerLowest = Color.Black,
                secondaryContainer = amoledMuted,
                onSecondaryContainer = amoledText,
                tertiaryContainer = amoledMuted,
                onTertiaryContainer = amoledText,
                primaryContainer = amoledMuted,
                onPrimaryContainer = amoledText,
                outline = amoledOutline,
                outlineVariant = amoledOutline,
                onSurface = amoledText,
                onSurfaceVariant = amoledSecondary,
                onBackground = amoledText,
                inverseSurface = amoledText,
                inverseOnSurface = Color.Black,
            )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
private fun isAmoledTheme(): Boolean =
    MaterialTheme.colorScheme.background == Color.Black && MaterialTheme.colorScheme.surfaceContainer == Color(0xFF141414)

@Composable
internal fun AppCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    val border = if (isAmoledTheme()) BorderStroke(1.dp, Color(0xFF2A2A2A)) else null
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = MaterialTheme.colorScheme.onSurface),
        border = border,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

private fun isRobolectric(): Boolean = android.os.Build.FINGERPRINT == "robolectric"

private fun norm(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").lowercase()

/** Tela de escolha do app (configuração ao adicionar e troca depois). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerContent(
    subtitle: String,
    apps: List<AppItem>?,
    selectedPkg: String?,
    mono: Boolean,
    onMono: (Boolean) -> Unit,
    onPick: (AppItem) -> Unit,
    onBack: () -> Unit,
    initialQuery: String = "",
    showMono: Boolean = true,
) {
    var query by remember { mutableStateOf(initialQuery) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Escolher app", fontWeight = FontWeight.SemiBold)
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Buscar app") },
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions.Default,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (showMono) Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Ícone monocromático", style = MaterialTheme.typography.bodyLarge)
                    Text("Combina com o tema da tela de bloqueio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = mono, onCheckedChange = onMono)
            }
            if (apps == null) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                }
            } else {
                val q = norm(query.trim())
                val shown = if (q.isEmpty()) apps else apps.filter { norm(it.label).contains(q) || it.pkg.contains(q) }
                if (shown.isEmpty()) {
                    Text("Nenhum app encontrado", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(shown, key = { it.pkg }) { app ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(app) }.padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(app.icon, contentDescription = null, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.pkg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (app.pkg == selectedPkg) {
                                Icon(Icons.Filled.Check, contentDescription = "Selecionado", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tela principal: widgets colocados, tema e como adicionar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    rows: List<WidgetRow>,
    theme: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    onChange: (Int) -> Unit,
    onChangeIcon: (Int) -> Unit,
    onEditFrase: (Int) -> Unit,
    onMono: (Int, Boolean) -> Unit,
    onLockSettings: () -> Unit,
    onPinHome: () -> Unit,
    account: Account? = null,
    accountPhoto: ImageBitmap? = null,
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {},
    signInMessage: String? = null,
    nameSource: NameSource = NameSource.GOOGLE,
    customName: String = "",
    onNameSource: (NameSource) -> Unit = {},
    onCustomName: (String) -> Unit = {},
    showTip: Boolean = true,
    onDismissTip: () -> Unit = {},
    iconPacks: List<IconPacks.Pack> = emptyList(),
    iconPack: String = IconPacks.ORIGINAL,
    onIconPack: (String) -> Unit = {},
    healthSnapshot: HealthSnapshot = HealthSnapshot(),
    healthSyncing: Boolean = false,
    onHealthConnect: () -> Unit = {},
    onHealthRefresh: () -> Unit = {},
    onOpenSamsungHealth: () -> Unit = {},
    onOpenHealthConnect: () -> Unit = {},
    onHealthSaveGoals: (Int, Int) -> Unit = { _, _ -> },
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Atalhos Bloqueio", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = onLockSettings) {
                        Icon(Icons.Outlined.Lock, contentDescription = "Ajustes do bloqueio")
                    }
                    IconButton(onClick = onPinHome) {
                        Icon(Icons.AutoMirrored.Filled.AddToHomeScreen, contentDescription = "Tela inicial")
                    }
                },
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showTip) {
                item {
                    AppCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Como adicionar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Toque e segure a tela de bloqueio, escolha Editar e depois Widgets › Atalhos Bloqueio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = onDismissTip, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Dispensar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = onLockSettings) { Text("Ajustes do bloqueio") }
                            FilledTonalButton(onClick = onPinHome) { Text("Tela inicial") }
                        }
                    }
                }
            }
            item { Text("Aparência", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            item {
                AppCard {
                    Text("O tema vale para o app e para o fundo dos widgets da tela inicial.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                }
            }
            item { Text("Pacote de ícones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            item {
                AppCard {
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
            item { Text("Conta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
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
            item {
                HealthSectionCard(
                    snapshot = healthSnapshot,
                    syncing = healthSyncing,
                    onConnect = onHealthConnect,
                    onRefresh = onHealthRefresh,
                    onOpenSamsungHealth = onOpenSamsungHealth,
                    onOpenHealthConnect = onOpenHealthConnect,
                    onSaveGoals = onHealthSaveGoals,
                )
            }
            item { Text("Seus widgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            if (rows.isEmpty()) {
                item {
                    AppCard {
                        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Text("Nenhum widget adicionado ainda", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Use o cadeado ou o atalho no topo para começar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            items(rows, key = { it.id }) { r ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (r.icon != null) {
                            Image(r.icon, contentDescription = null, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                        } else {
                            Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            val title = when {
                                r.isSaudacao -> r.greeting ?: "Saudação"
                                r.isHealth -> r.healthText ?: "Samsung Health"
                                r.isYear -> r.yearText ?: "Progresso do ano"
                                r.isFrase -> r.frase?.ifBlank { null } ?: "Nenhuma frase ainda"
                                else -> r.label ?: "Nenhum app escolhido"
                            }
                            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(r.kind, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        when {
                            r.isHealth -> Text("Sincroniza ao vivo via Health Connect.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            r.isYear -> Text("Atualiza todo dia à meia-noite.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            r.isSaudacao -> Text("Atualiza de manhã, à tarde e à noite.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            r.isFrase -> FilledTonalButton(onClick = { onEditFrase(r.id) }) { Text(if (r.frase.isNullOrBlank()) "Escrever" else "Editar frase") }
                            else -> {
                                FilledTonalButton(onClick = { onChange(r.id) }) { Text(if (r.label == null) "Escolher" else "Trocar app") }
                                if (r.label != null) {
                                    FilledTonalButton(onClick = { onChangeIcon(r.id) }) { Text("Trocar ícone") }
                                }
                            }
                        }
                    }
                    if (!r.isFrase && !r.isSaudacao && !r.isYear && r.isLock) {
                        Text("Ícone monocromático (exigido pela tela de bloqueio)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (!r.isFrase && !r.isSaudacao && !r.isYear) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Ícone monocromático", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = r.mono, enabled = r.label != null, onCheckedChange = { onMono(r.id, it) })
                        }
                    }
                }
            }
        }
    }
}

/** Escolha do ícone: original do app, galeria interna ou foto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPickerContent(
    subtitle: String,
    appIcon: ImageBitmap?,
    selected: String,
    mono: Boolean,
    onMono: (Boolean) -> Unit,
    onSelect: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onBack: () -> Unit,
    photoPreview: ImageBitmap? = null,
    showMono: Boolean = true,
    packs: List<IconPacks.Pack> = emptyList(),
    pack: String? = null,
    onPack: (String?) -> Unit = {},
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Trocar ícone", fontWeight = FontWeight.SemiBold)
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (showMono) Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Ícone monocromático", style = MaterialTheme.typography.bodyLarge)
                    Text("Branco ou preto, conforme o tema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = mono, onCheckedChange = onMono)
            } else Text(
                "Tela de bloqueio: sempre monocromático",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Text("Pacote de ícones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp, top = 4.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val chips = listOf<Pair<String?, String>>(null to "Padrão", IconPacks.ORIGINAL to "Original do app") + packs.map { it.pkg to it.label }
                chips.forEach { (key, label) ->
                    FilterChip(selected = pack == key, onClick = { onPack(key) }, label = { Text(label, maxLines = 1) })
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(4) }) {
                    Text("Ícone original", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(4) }) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onSelect("app") }
                            .then(if (selected == "app") Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (appIcon != null) Image(appIcon, contentDescription = "Ícone do app", modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Original do app", style = MaterialTheme.typography.bodyLarge)
                            Text("O ícone real instalado no celular", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected == "app") Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(4) }) {
                    Text("Da sua galeria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                }
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(4) }) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onPickPhoto)
                            .then(if (selected.startsWith("photo:")) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (photoPreview != null) {
                            Image(photoPreview, contentDescription = "Foto escolhida", modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                        } else {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Escolher foto", style = MaterialTheme.typography.bodyLarge)
                            Text("Recortada em quadrado, sem pedir permissão de armazenamento", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(4) }) {
                    Text("Galeria de ícones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                }
                items(BuiltinIcons.all, key = { it.id }) { ic ->
                    val key = "sym:${ic.id}"
                    val sel = selected == key
                    Column(
                        Modifier.clip(RoundedCornerShape(16.dp))
                            .then(if (sel) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
                            .clickable { onSelect(key) }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            painterResource(ic.res),
                            contentDescription = ic.label,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(ic.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Editor da frase do widget. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FraseEditorContent(
    subtitle: String,
    text: String,
    onText: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Frase", fontWeight = FontWeight.SemiBold)
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).fillMaxSize()) {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 160) onText(it) },
                modifier = Modifier.fillMaxWidth().height(160.dp),
                placeholder = { Text("Escreva uma frase") },
                supportingText = { Text("Aparece centralizada no widget 2x1. O tamanho se ajusta sozinho.") },
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onSave, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Salvar") }
        }
    }
}
