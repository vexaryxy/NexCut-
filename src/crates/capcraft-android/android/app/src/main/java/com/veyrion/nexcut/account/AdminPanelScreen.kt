package com.veyrion.nexcut.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.LucideIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.PrimaryButton
import com.veyrion.nexcut.ui.common.SecondaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Native Admin Panel: users, NC grants, password reset codes, store pricing, missions, events, and global rewards. */
@Composable
fun AdminPanelScreen(
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val token = NexCutEconomy.token
    val base = NexCutEconomy.apiBaseUrl
    var tab by remember { mutableStateOf("users") }
    var overview by remember { mutableStateOf<AdminOverview?>(null) }
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var storeItems by remember { mutableStateOf<List<StoreItem>>(emptyList()) }
    var missions by remember { mutableStateOf<List<MissionItem>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var grantTarget by remember { mutableStateOf<AdminUser?>(null) }
    var priceTarget by remember { mutableStateOf<StoreItem?>(null) }
    var showNewItem by remember { mutableStateOf(false) }
    var showNewMission by remember { mutableStateOf(false) }
    var showGiftAll by remember { mutableStateOf(false) }
    var resetResult by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun reloadAll() {
        val tok = token ?: return
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val ov = NexCutApi.adminOverview(base, tok)
                    val us = NexCutApi.adminUsers(base, tok, search.trim())
                    val st = NexCutApi.adminStoreItems(base, tok)
                    val ms = NexCutApi.adminMissions(base, tok)
                    listOf(ov, us, st, ms)
                }
            }.onSuccess { b ->
                overview = b[0] as AdminOverview
                @Suppress("UNCHECKED_CAST")
                users = b[1] as List<AdminUser>
                @Suppress("UNCHECKED_CAST")
                storeItems = b[2] as List<StoreItem>
                @Suppress("UNCHECKED_CAST")
                missions = b[3] as List<MissionItem>
            }.onFailure { onMessage(it.message ?: "Error al cargar el panel de administración.") }
        }
    }

    LaunchedEffect(Unit) { reloadAll() }
    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize().background(Palette.Black), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 680.dp).statusBarsPadding().navigationBarsPadding()) {
            // Top bar
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, Palette.HairlineSubtle, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.ChevronLeft, Palette.Text, size = 20.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text("Panel Admin", style = Type.Title, modifier = Modifier.weight(1f))
                Text(
                    "NEXCUT",
                    style = Type.Tiny.copy(color = Palette.OnAccent, fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Palette.Gold)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }

            // Overview KPIs
            overview?.let { ov ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdminStat("Usuarios", "${ov.users}", Modifier.weight(1f))
                    AdminStat("NC totales", formatNcShort(ov.totalCoins), Modifier.weight(1f))
                    AdminStat("Tienda", "${ov.activeStoreItems}", Modifier.weight(1f))
                    AdminStat("Misiones", "${ov.activeMissions}", Modifier.weight(1f))
                }
            }

            // Tabs
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "users" to "Usuarios",
                    "store" to "Tienda",
                    "missions" to "Misiones y eventos",
                    "rewards" to "Recompensas",
                ).forEach { (k, label) ->
                    val active = tab == k
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(Radii.Pill))
                            .background(if (active) Palette.Gold else Palette.SurfaceCard)
                            .border(0.75.dp, if (active) Palette.Gold else Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
                            .clickable { tab = k }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(
                            label,
                            style = Type.Small.copy(
                                color = if (active) Palette.OnAccent else Palette.TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (tab) {
                    "users" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NexCutTextField(search, { search = it }, "Buscar correo o nombre", modifier = Modifier.weight(1f))
                            SecondaryButton("Buscar") { reloadAll() }
                        }
                        PrimaryButton("Regalar NC a todos los usuarios", Modifier.fillMaxWidth()) { showGiftAll = true }
                        users.forEach { u ->
                            val shape = RoundedCornerShape(Radii.Card)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(Palette.SurfaceCard)
                                    .border(0.75.dp, Palette.HairlineSubtle, shape)
                                    .padding(14.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${u.name}${if (u.role == "admin") " · ADMIN" else ""}", style = Type.BodyStrong)
                                        Text(u.email, style = Type.Caption)
                                        Text("Saldo: ${formatNc(u.balance)} NC · Racha: ${u.streakDays} d", style = Type.Small.copy(color = Palette.Gold))
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PrimaryButton("Enviar NC", Modifier.weight(1f)) { grantTarget = u }
                                    SecondaryButton("Código clave", Modifier.weight(1f)) {
                                        val tok = token ?: return@SecondaryButton
                                        scope.launch {
                                            runCatching { withContext(Dispatchers.IO) { NexCutApi.adminGenerateResetCode(base, tok, u.id) } }
                                                .onSuccess { code -> resetResult = u.email to code }
                                                .onFailure { onMessage(it.message ?: "Error al generar código.") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "store" -> {
                        PrimaryButton("Añadir artículo a la tienda", Modifier.fillMaxWidth()) { showNewItem = true }
                        storeItems.forEach { item ->
                            val shape = RoundedCornerShape(Radii.Card)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(Palette.SurfaceCard)
                                    .border(0.75.dp, Palette.HairlineSubtle, shape)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, style = Type.BodyStrong)
                                    Text("${categoryLabel(item.category)} · ${if (item.isActive) "Activo" else "Oculto"}", style = Type.Caption)
                                }
                                Text("${formatNc(item.price)} NC", style = Type.BodyStrong.copy(color = Palette.Gold))
                                Spacer(Modifier.width(10.dp))
                                SecondaryButton("Editar") { priceTarget = item }
                            }
                        }
                    }

                    "missions" -> {
                        PrimaryButton("Crear misión o evento", Modifier.fillMaxWidth()) { showNewMission = true }
                        missions.forEach { m ->
                            val shape = RoundedCornerShape(Radii.Card)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(Palette.SurfaceCard)
                                    .border(0.75.dp, Palette.HairlineSubtle, shape)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.title, style = Type.BodyStrong)
                                    Text("${m.kind.uppercase()} · +${formatNc(m.rewardNc)} NC · Meta ${m.targetCount}", style = Type.Caption.copy(color = Palette.Gold))
                                }
                                SecondaryButton(if (m.isActive) "Pausar" else "Activar") {
                                    val tok = token ?: return@SecondaryButton
                                    scope.launch {
                                        runCatching { withContext(Dispatchers.IO) { NexCutApi.adminToggleMission(base, tok, m.id, !m.isActive) } }
                                            .onSuccess {
                                                reloadAll()
                                                onMessage("Misión actualizada")
                                            }
                                            .onFailure { onMessage(it.message ?: "Error al actualizar.") }
                                    }
                                }
                            }
                        }
                    }

                    "rewards" -> {
                        val s = overview?.settings ?: emptyMap()
                        RewardSettingsEditor(
                            initial = s,
                            onSave = { map ->
                                val tok = token ?: return@RewardSettingsEditor
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) { NexCutApi.adminUpdateSettings(base, tok, map) } }
                                        .onSuccess {
                                            reloadAll()
                                            NexCutEconomy.refreshSession()
                                            onMessage("Recompensas actualizadas")
                                        }
                                        .onFailure { onMessage(it.message ?: "Error al guardar.") }
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    grantTarget?.let { u ->
        AdminCoinDialog(
            title = "Enviar NC a ${u.name}",
            onDismiss = { grantTarget = null },
        ) { amount, reason ->
            grantTarget = null
            val tok = token ?: return@AdminCoinDialog
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { NexCutApi.adminGrantCoins(base, tok, u.id, amount, reason) } }
                    .onSuccess {
                        reloadAll()
                        NexCutEconomy.refreshSession()
                        onMessage("Saldo actualizado a ${formatNc(it)} NC")
                    }
                    .onFailure { onMessage(it.message ?: "Error al enviar NC.") }
            }
        }
    }

    if (showGiftAll) {
        AdminCoinDialog(
            title = "Regalo global (todos los usuarios)",
            onDismiss = { showGiftAll = false },
        ) { amount, reason ->
            showGiftAll = false
            val tok = token ?: return@AdminCoinDialog
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { NexCutApi.adminGiftAll(base, tok, amount.coerceAtLeast(1), reason) } }
                    .onSuccess { n ->
                        reloadAll()
                        NexCutEconomy.refreshSession()
                        onMessage("Regalo enviado a $n usuario(s)")
                    }
                    .onFailure { onMessage(it.message ?: "Error al enviar regalo.") }
            }
        }
    }

    priceTarget?.let { item ->
        AdminPriceDialog(item, onDismiss = { priceTarget = null }) { newPrice, active ->
            priceTarget = null
            val tok = token ?: return@AdminPriceDialog
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { NexCutApi.adminUpdateStoreItem(base, tok, item.id, newPrice, active) } }
                    .onSuccess {
                        reloadAll()
                        NexCutEconomy.refreshStorePublic()
                        onMessage("Precio actualizado")
                    }
                    .onFailure { onMessage(it.message ?: "Error al actualizar.") }
            }
        }
    }

    if (showNewItem) {
        AdminNewStoreItemDialog(onDismiss = { showNewItem = false }) { cat, name, desc, price ->
            showNewItem = false
            val tok = token ?: return@AdminNewStoreItemDialog
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        NexCutApi.adminCreateStoreItem(base, tok, cat, name, desc, price, featured = false)
                    }
                }.onSuccess {
                    reloadAll()
                    NexCutEconomy.refreshStorePublic()
                    onMessage("Artículo añadido")
                }.onFailure { onMessage(it.message ?: "Error al crear artículo.") }
            }
        }
    }

    if (showNewMission) {
        AdminNewMissionDialog(onDismiss = { showNewMission = false }) { title, desc, kind, action, reward, target ->
            showNewMission = false
            val tok = token ?: return@AdminNewMissionDialog
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        NexCutApi.adminCreateMission(base, tok, title, desc, kind, action, reward, target)
                    }
                }.onSuccess {
                    reloadAll()
                    onMessage("Misión/evento creado")
                }.onFailure { onMessage(it.message ?: "Error al crear misión.") }
            }
        }
    }

    resetResult?.let { (mail, code) ->
        Dialog(onDismissRequest = { resetResult = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            val shape = RoundedCornerShape(Radii.Dialog)
            Column(
                Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .clip(shape)
                    .background(Palette.SurfaceElevated)
                    .border(0.75.dp, Palette.HairlineStrong, shape)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Código temporal", style = Type.Title)
                Text("Correo: $mail", style = Type.Small)
                Text(code, style = Type.Display.copy(color = Palette.Gold, letterSpacing = 4.sp))
                Text("Válido por 15 minutos y de un solo uso.", style = Type.Caption)
                PrimaryButton("Cerrar", Modifier.fillMaxWidth()) { resetResult = null }
            }
        }
    }
}

@Composable
private fun AdminStat(label: String, value: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Radii.Tile)
    Column(
        modifier
            .clip(shape)
            .background(Palette.SurfaceCard)
            .border(0.75.dp, Palette.HairlineSubtle, shape)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = Type.BodyStrong.copy(color = Palette.Gold, fontSize = 15.sp))
        Text(label, style = Type.Tiny)
    }
}

@Composable
private fun RewardSettingsEditor(initial: Map<String, Int>, onSave: (Map<String, Int>) -> Unit) {
    var daily by remember(initial) { mutableStateOf((initial["daily_reward_nc"] ?: 2500).toString()) }
    var d7 by remember(initial) { mutableStateOf((initial["streak_7_bonus_nc"] ?: 5000).toString()) }
    var d15 by remember(initial) { mutableStateOf((initial["streak_15_bonus_nc"] ?: 12000).toString()) }
    var d30 by remember(initial) { mutableStateOf((initial["streak_30_bonus_nc"] ?: 30000).toString()) }
    var proj by remember(initial) { mutableStateOf((initial["reward_new_project_nc"] ?: 150).toString()) }
    var exp by remember(initial) { mutableStateOf((initial["reward_export_video_nc"] ?: 400).toString()) }
    var tool by remember(initial) { mutableStateOf((initial["reward_first_tool_nc"] ?: 100).toString()) }
    var share by remember(initial) { mutableStateOf((initial["reward_share_project_nc"] ?: 300).toString()) }

    val shape = RoundedCornerShape(Radii.Card)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.SurfaceCard)
            .border(0.75.dp, Palette.HairlineSubtle, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Configuración de recompensas (NC)", style = Type.BodyStrong)
        SettingField("Recompensa diaria", daily) { daily = it }
        SettingField("Bono racha 7 días", d7) { d7 = it }
        SettingField("Bono racha 15 días", d15) { d15 = it }
        SettingField("Bono racha 30 días", d30) { d30 = it }
        SettingField("Nuevo proyecto", proj) { proj = it }
        SettingField("Exportar vídeo", exp) { exp = it }
        SettingField("Primera vez herramienta", tool) { tool = it }
        SettingField("Compartir proyecto", share) { share = it }
        PrimaryButton("Guardar cambios", Modifier.fillMaxWidth()) {
            onSave(
                mapOf(
                    "daily_reward_nc" to (daily.toIntOrNull() ?: 2500),
                    "streak_7_bonus_nc" to (d7.toIntOrNull() ?: 5000),
                    "streak_15_bonus_nc" to (d15.toIntOrNull() ?: 12000),
                    "streak_30_bonus_nc" to (d30.toIntOrNull() ?: 30000),
                    "reward_new_project_nc" to (proj.toIntOrNull() ?: 150),
                    "reward_export_video_nc" to (exp.toIntOrNull() ?: 400),
                    "reward_first_tool_nc" to (tool.toIntOrNull() ?: 100),
                    "reward_share_project_nc" to (share.toIntOrNull() ?: 300),
                ),
            )
        }
    }
}

@Composable
private fun SettingField(label: String, value: String, onChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Type.Small.copy(color = Palette.Text), modifier = Modifier.weight(1f))
        NexCutTextField(value, { onChange(it.filter(Char::isDigit)) }, "0", modifier = Modifier.width(120.dp), keyboardType = KeyboardType.Number)
    }
}

@Composable
private fun AdminCoinDialog(title: String, onDismiss: () -> Unit, onConfirm: (Int, String) -> Unit) {
    var amount by remember { mutableStateOf("1000") }
    var reason by remember { mutableStateOf("Regalo de NEXCUT") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = Type.Title)
            NexCutTextField(amount, { amount = it.filter { ch -> ch.isDigit() || ch == '-' } }, "Cantidad NC", keyboardType = KeyboardType.Number)
            NexCutTextField(reason, { reason = it }, "Motivo")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton("Enviar", Modifier.weight(1f)) {
                    val v = amount.toIntOrNull() ?: return@PrimaryButton
                    onConfirm(v, reason.trim())
                }
            }
        }
    }
}

@Composable
private fun AdminPriceDialog(item: StoreItem, onDismiss: () -> Unit, onSave: (Long, Boolean) -> Unit) {
    var price by remember { mutableStateOf(item.price.toString()) }
    var active by remember { mutableStateOf(item.isActive) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(item.name, style = Type.Title)
            NexCutTextField(price, { price = it.filter(Char::isDigit) }, "Precio en NC", keyboardType = KeyboardType.Number)
            Row(Modifier.fillMaxWidth().clickable { active = !active }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (active) "Estado: Activo en tienda" else "Estado: Oculto", style = Type.Body, modifier = Modifier.weight(1f))
                Glyph(if (active) LucideIcons.CircleCheck else LucideIcons.CircleX, if (active) Palette.Accent else Palette.Danger, size = 20.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton("Guardar", Modifier.weight(1f)) {
                    val p = price.toLongOrNull() ?: return@PrimaryButton
                    onSave(p, active)
                }
            }
        }
    }
}

@Composable
private fun AdminNewStoreItemDialog(onDismiss: () -> Unit, onCreate: (String, String, String, Long) -> Unit) {
    var category by remember { mutableStateOf("effects") }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("1500") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Nuevo artículo", style = Type.Title)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EDITABLE_CATEGORIES.forEach { (k, label) ->
                    val on = category == k
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(Radii.Pill))
                            .background(if (on) Palette.Accent else Palette.SurfaceCard)
                            .clickable { category = k }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text(label, style = Type.Tiny.copy(color = if (on) Palette.OnAccent else Palette.TextSecondary)) }
                }
            }
            NexCutTextField(name, { name = it }, "Nombre")
            NexCutTextField(desc, { desc = it }, "Descripción")
            NexCutTextField(price, { price = it.filter(Char::isDigit) }, "Precio en NC", keyboardType = KeyboardType.Number)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton("Crear", Modifier.weight(1f)) {
                    val p = price.toLongOrNull() ?: return@PrimaryButton
                    if (name.trim().length >= 2) onCreate(category, name.trim(), desc.trim(), p)
                }
            }
        }
    }
}

@Composable
private fun AdminNewMissionDialog(onDismiss: () -> Unit, onCreate: (String, String, String, String, Long, Int) -> Unit) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("event") }
    var actionKey by remember { mutableStateOf("video_exported") }
    var reward by remember { mutableStateOf("2000") }
    var target by remember { mutableStateOf("1") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Nueva misión o evento", style = Type.Title)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("daily" to "Diaria", "weekly" to "Semanal", "event" to "Evento", "achievement" to "Logro").forEach { (k, label) ->
                    val on = kind == k
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(Radii.Pill))
                            .background(if (on) Palette.Gold else Palette.SurfaceCard)
                            .clickable { kind = k }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text(label, style = Type.Tiny.copy(color = if (on) Palette.OnAccent else Palette.TextSecondary)) }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "project_created" to "Crear proyecto",
                    "video_exported" to "Exportar",
                    "project_shared" to "Compartir",
                    "tool_used_any" to "Usar herramientas",
                ).forEach { (k, label) ->
                    val on = actionKey == k
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(Radii.Pill))
                            .background(if (on) Palette.Accent else Palette.SurfaceCard)
                            .clickable { actionKey = k }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text(label, style = Type.Tiny.copy(color = if (on) Palette.OnAccent else Palette.TextSecondary)) }
                }
            }
            NexCutTextField(title, { title = it }, "Título")
            NexCutTextField(desc, { desc = it }, "Descripción")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NexCutTextField(reward, { reward = it.filter(Char::isDigit) }, "Recompensa NC", Modifier.weight(1f), keyboardType = KeyboardType.Number)
                NexCutTextField(target, { target = it.filter(Char::isDigit) }, "Meta", Modifier.weight(0.6f), keyboardType = KeyboardType.Number)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton("Crear", Modifier.weight(1f)) {
                    val r = reward.toLongOrNull() ?: return@PrimaryButton
                    val t = target.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    if (title.trim().length >= 3) onCreate(title.trim(), desc.trim(), kind, actionKey, r, t)
                }
            }
        }
    }
}
