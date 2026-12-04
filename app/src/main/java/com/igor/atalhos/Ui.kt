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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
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
)

@Composable
fun AtalhosTheme(mode: ThemeMode = ThemeMode.SISTEMA, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val resolved = mode.resolve(systemDark)
    val ctx = LocalContext.current
    val dynamic = android.os.Build.VERSION.SDK_INT >= 31 && !isRobolectric() && mode == ThemeMode.SISTEMA
    val green = Color(0xFF0B7A5B)
    val mint = Color(0xFF4DD0A8)
    val scheme = when (resolved) {
        ResolvedTheme.CLARO ->
            if (dynamic) dynamicLightColorScheme(ctx)
            else lightColorScheme(primary = green, background = Color(0xFFFAF9FD), surface = Color(0xFFFAF9FD))
        ResolvedTheme.ESCURO ->
            if (dynamic) dynamicDarkColorScheme(ctx)
            else darkColorScheme(primary = mint, onPrimary = Color(0xFF00382A), background = Color(0xFF121318), surface = Color(0xFF121318))
        ResolvedTheme.AMOLED ->
            darkColorScheme(
                primary = mint,
                onPrimary = Color(0xFF00382A),
                background = Color.Black,
                surface = Color.Black,
                surfaceVariant = Color(0xFF121212),
                secondaryContainer = Color(0xFF0A1F18),
                onSecondaryContainer = Color(0xFFD4F5EA),
            )
    }
    MaterialTheme(colorScheme = scheme, content = content)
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
            Row(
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
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
) {
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("Atalhos Bloqueio", fontWeight = FontWeight.SemiBold) }) }) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Como adicionar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Na tela de bloqueio: toque e segure, escolha Editar, depois Widgets › Atalhos Bloqueio (1x1, 2x1, Frase ou Saudação).", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onLockSettings) { Text("Ajustes do bloqueio") }
                            OutlinedButton(onClick = onPinHome) { Text("Tela inicial") }
                        }
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Aparência", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("O tema vale para o app e para o fundo dos widgets.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { m ->
                                FilterChip(
                                    selected = theme == m,
                                    onClick = { onTheme(m) },
                                    label = { Text(m.label()) },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Conta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (account == null) {
                            Text("Entre com o Google para a saudação usar seu nome.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) { Text("Entrar com Google") }
                            if (!signInMessage.isNullOrBlank()) {
                                Text(signInMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (accountPhoto != null) {
                                    Image(accountPhoto, contentDescription = null, modifier = Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape))
                                } else {
                                    Box(Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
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
                            }
                            OutlinedButton(onClick = onSignOut) { Text("Sair") }
                        }
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Nome na saudação", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Aparece no widget Saudação: “Bom dia, …”.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NameSource.entries.forEach { src ->
                                FilterChip(selected = nameSource == src, onClick = { onNameSource(src) }, label = { Text(src.label()) })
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
            item { Text("Seus widgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            if (rows.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text("Nenhum widget adicionado ainda", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(rows, key = { it.id }) { r ->
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    r.isFrase -> r.frase?.ifBlank { null } ?: "Nenhuma frase ainda"
                                    else -> r.label ?: "Nenhum app escolhido"
                                }
                                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(r.kind, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when {
                                r.isSaudacao -> Text("Atualiza de manhã, à tarde e à noite.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                r.isFrase -> OutlinedButton(onClick = { onEditFrase(r.id) }) { Text(if (r.frase.isNullOrBlank()) "Escrever" else "Editar frase") }
                                else -> {
                                    OutlinedButton(onClick = { onChange(r.id) }) { Text(if (r.label == null) "Escolher" else "Trocar app") }
                                    if (r.label != null) {
                                        OutlinedButton(onClick = { onChangeIcon(r.id) }) { Text("Trocar ícone") }
                                    }
                                }
                            }
                        }
                        if (!r.isFrase && !r.isSaudacao) {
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
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Ícone monocromático", style = MaterialTheme.typography.bodyLarge)
                    Text("Branco ou preto, conforme o tema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = mono, onCheckedChange = onMono)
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
