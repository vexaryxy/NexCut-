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
import kotlinx.coroutines.launch

/** Native Admin Panel: users, NC grants, password reset codes, store pricing, missions, events, and global rewards. */
@Composable
fun AdminPanelScreen(
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf("users") }
    var overview by remember { mutableStateOf<AdminOverview?>(null) }
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var toolPrices by remember { mutableStateOf<List<ToolPrice>>(emptyList()) }
    var missions by remember { mutableStateOf<List<MissionItem>>(emptyList()) }
    var codeConfig by remember { mutableStateOf<CodeSystemConfig?>(null) }
    var recentCodes by remember { mutableStateOf<List<AdminCodeHistoryItem>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var priceFilter by remember { mutableStateOf("all") }
    var priceSearch by remember { mutableStateOf("") }
    var grantTarget by remember { mutableStateOf<AdminUser?>(null) }
    var priceTarget by remember { mutableStateOf<ToolPrice?>(null) }
    var tierTarget by remember { mutableStateOf<CodeRewardTier?>(null) }
    var showNewTier by remember { mutableStateOf(false) }
    var showNewMission by remember { mutableStateOf(false) }
    var showGiftAll by remember { mutableStateOf(false) }
    var resetResult by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun reloadAll() {
        scope.launch {
            runCatching {
                val ov = NexCutEconomy.adminOverview()
                val us = NexCutEconomy.adminUsers(search.trim())
                val tp = NexCutEconomy.adminToolPrices()
                val ms = NexCutEconomy.adminMissions()
                val cc = NexCutEconomy.adminCodeConfig()
                val rc = NexCutEconomy.adminRecentCodes()
                listOf(ov, us, tp, ms, cc, rc)
            }.onSuccess { b ->
                overview = b[0] as AdminOverview
                @Suppress("UNCHECKED_CAST")
                users = b[1] as List<AdminUser>
                @Suppress("UNCHECKED_CAST")
                toolPrices = b[2] as List<ToolPrice>
                @Suppress("UNCHECKED_CAST")
                missions = b[3] as List<MissionItem>
                codeConfig = b[4] as CodeSystemConfig
                @Suppress("UNCHECKED_CAST")
                recentCodes = b[5] as List<AdminCodeHistoryItem>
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
                    AdminStat("Precios", "${ov.toolPricesCount}", Modifier.weight(1f))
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
                    "prices" to "Precios",
                    "codes" to "Códigos",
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
                                        scope.launch {
                                            runCatching { NexCutEconomy.adminGenerateResetCode(u.id) }
                                                .onSuccess { code -> resetResult = u.email to code }
                                                .onFailure { onMessage(it.message ?: "Error al generar código.") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "prices" -> {
                        NexCutTextField(priceSearch, { priceSearch = it }, "Buscar herramienta, efecto o exportación")
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TOOL_PRICE_CATEGORY_LABELS.forEach { (k, label) ->
                                val on = priceFilter == k
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(Radii.Pill))
                                        .background(if (on) Palette.Accent else Palette.SurfaceCard)
                                        .border(0.75.dp, if (on) Palette.Accent else Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
                                        .clickable { priceFilter = k }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        label,
                                        style = Type.Tiny.copy(
                                            color = if (on) Palette.OnAccent else Palette.TextSecondary,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }
                        val q = priceSearch.trim()
                        val filtered = toolPrices.filter { item ->
                            (priceFilter == "all" || item.category == priceFilter) &&
                                (q.isEmpty() || item.label.contains(q, ignoreCase = true) || item.key.contains(q, ignoreCase = true))
                        }
                        filtered.forEach { item ->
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
                                    Text(item.label, style = Type.BodyStrong)
                                    Text("${toolPriceCategoryLabel(item.category)} · ${item.key}", style = Type.Caption)
                                }
                                CoinPriceBadge(price = item.price)
                                Spacer(Modifier.width(10.dp))
                                SecondaryButton("Editar") { priceTarget = item }
                            }
                        }
                    }

                    "codes" -> {
                        val cfg = codeConfig
                        if (cfg != null) {
                            CodeSystemSettingsEditor(
                                config = cfg,
                                onSave = { normalPct, normalNc, adminMinNc, cdMin, cdMax ->
                                    scope.launch {
                                        runCatching {
                                            NexCutEconomy.adminUpdateCodeSettings(
                                                normalChancePct = normalPct,
                                                normalRewardNc = normalNc,
                                                adminMinNc = adminMinNc,
                                                cooldownMinDays = cdMin,
                                                cooldownMaxDays = cdMax,
                                            )
                                        }.onSuccess {
                                            reloadAll()
                                            NexCutEconomy.refreshCodeStatus()
                                            onMessage("Configuración de códigos guardada")
                                        }.onFailure { onMessage(it.message ?: "Error al guardar configuración.") }
                                    }
                                },
                            )

                            PrimaryButton("Añadir nivel especial", Modifier.fillMaxWidth()) { showNewTier = true }

                            Text(
                                "NIVELES DE RECOMPENSA (10.000 NC+)",
                                style = Type.Section,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                            )
                            cfg.tiers.forEach { tier ->
                                val shape = RoundedCornerShape(Radii.Card)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(Palette.SurfaceCard)
                                        .border(
                                            0.75.dp,
                                            if (tier.isActive) Palette.Gold.copy(alpha = 0.28f) else Palette.HairlineSubtle,
                                            shape,
                                        )
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(tier.label, style = Type.BodyStrong)
                                            if (tier.adminOnly) {
                                                Text(
                                                    "ADMIN",
                                                    style = Type.Tiny.copy(
                                                        color = Palette.OnAccent,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.sp,
                                                    ),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Palette.Gold)
                                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                                )
                                            }
                                            if (!tier.isActive) {
                                                Text(
                                                    "PAUSADO",
                                                    style = Type.Tiny.copy(color = Palette.Danger, fontSize = 8.sp),
                                                )
                                            }
                                        }
                                        Text(
                                            "${formatNc(tier.amountNc)} NC · Peso: ${tier.weight}${if (tier.isSpecial) " · Especial" else ""}",
                                            style = Type.Caption.copy(color = Palette.Gold),
                                        )
                                    }
                                    SecondaryButton("Editar") { tierTarget = tier }
                                }
                            }
                        }

                        Text(
                            "CÓDIGOS RECIENTES",
                            style = Type.Section,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )
                        if (recentCodes.isEmpty()) {
                            Text("Aún no se han generado códigos.", style = Type.Small, modifier = Modifier.padding(8.dp))
                        } else {
                            recentCodes.forEach { rc ->
                                val shape = RoundedCornerShape(Radii.Tile)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(Palette.SurfaceCard)
                                        .border(0.75.dp, Palette.HairlineSubtle, shape)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            rc.code,
                                            style = Type.BodyStrong.copy(
                                                color = if (rc.rewardNc >= 10_000L) Palette.Gold else Color.White,
                                                fontSize = 13.sp,
                                            ),
                                        )
                                        Text(
                                            "${rc.userEmail} · ${(rc.redeemedAt ?: rc.createdAt).take(16).replace('T', ' ')}",
                                            style = Type.Caption,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "+${formatNc(rc.rewardNc)} NC",
                                            style = Type.BodyStrong.copy(
                                                color = if (rc.status == "redeemed") Color(0xFF4ADE80) else Palette.TextSecondary,
                                                fontSize = 12.5.sp,
                                            ),
                                        )
                                        Text(
                                            if (rc.status == "redeemed") "Canjeado" else "Activo",
                                            style = Type.Tiny.copy(
                                                color = if (rc.status == "redeemed") Palette.Accent else Palette.Gold,
                                            ),
                                        )
                                    }
                                }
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
                                    scope.launch {
                                        runCatching { NexCutEconomy.adminToggleMission(m.id, !m.isActive) }
                                            .onSuccess {
                                                reloadAll()
                                                NexCutEconomy.refreshSession()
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
                                scope.launch {
                                    runCatching { NexCutEconomy.adminUpdateSettings(map) }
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
            scope.launch {
                runCatching { NexCutEconomy.adminGrantCoins(u.id, amount, reason) }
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
            scope.launch {
                runCatching { NexCutEconomy.adminGiftAll(amount.coerceAtLeast(1), reason) }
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
        AdminToolPriceDialog(item, onDismiss = { priceTarget = null }) { newPrice ->
            priceTarget = null
            scope.launch {
                runCatching { NexCutEconomy.adminUpdateToolPrice(item.key, newPrice) }
                    .onSuccess {
                        reloadAll()
                        onMessage("Precio actualizado a $newPrice NC")
                    }
                    .onFailure { onMessage(it.message ?: "Error al actualizar precio.") }
            }
        }
    }

    if (showNewMission) {
        AdminNewMissionDialog(onDismiss = { showNewMission = false }) { title, desc, kind, action, reward, target ->
            showNewMission = false
            scope.launch {
                runCatching {
                    NexCutEconomy.adminCreateMission(title, desc, kind, action, reward, target)
                }.onSuccess {
                    reloadAll()
                    NexCutEconomy.refreshSession()
                    onMessage("Misión/evento creado")
                }.onFailure { onMessage(it.message ?: "Error al crear misión.") }
            }
        }
    }

    tierTarget?.let { tier ->
        AdminEditTierDialog(
            tier = tier,
            onDismiss = { tierTarget = null },
        ) { amountNc, weight, active ->
            tierTarget = null
            scope.launch {
                runCatching {
                    NexCutEconomy.adminUpdateCodeTier(tier.id, amountNc, weight, active)
                }.onSuccess {
                    reloadAll()
                    onMessage("Nivel actualizado")
                }.onFailure { onMessage(it.message ?: "Error al actualizar nivel.") }
            }
        }
    }

    if (showNewTier) {
        AdminNewTierDialog(
            onDismiss = { showNewTier = false },
        ) { label, amountNc, weight, isSpecial, adminOnly ->
            showNewTier = false
            scope.launch {
                runCatching {
                    NexCutEconomy.adminCreateCodeTier(label, amountNc, weight, isSpecial, adminOnly)
                }.onSuccess {
                    reloadAll()
                    onMessage("Nivel especial creado")
                }.onFailure { onMessage(it.message ?: "Error al crear nivel.") }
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
private fun AdminToolPriceDialog(item: ToolPrice, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var selected by remember(item) { mutableStateOf(item.price) }
    var custom by remember(item) { mutableStateOf(item.price.toString()) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(item.label, style = Type.Title)
            Text("${toolPriceCategoryLabel(item.category)} · ${item.key}", style = Type.Caption)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ALLOWED_NC_PRICES.forEach { tier ->
                    val on = selected == tier
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(Radii.Pill))
                            .background(if (on) Palette.Gold else Palette.SurfaceCard)
                            .border(0.75.dp, if (on) Palette.Gold else Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
                            .clickable {
                                selected = tier
                                custom = tier.toString()
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(
                            "$tier NC",
                            style = Type.Tiny.copy(
                                color = if (on) Palette.OnAccent else Palette.Gold,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
            NexCutTextField(
                custom,
                {
                    val clean = it.filter(Char::isDigit)
                    custom = clean
                    clean.toIntOrNull()?.let { v -> selected = v }
                },
                "Precio en NC",
                keyboardType = KeyboardType.Number,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton("Guardar", Modifier.weight(1f)) {
                    val p = custom.toIntOrNull() ?: return@PrimaryButton
                    onSave(p)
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

@Composable
private fun CodeSystemSettingsEditor(
    config: CodeSystemConfig,
    onSave: (Int, Long, Long, Int, Int) -> Unit,
) {
    var normalPct by remember(config) { mutableStateOf(config.normalChancePct.toString()) }
    var normalNc by remember(config) { mutableStateOf(config.normalRewardNc.toString()) }
    var adminMinNc by remember(config) { mutableStateOf(config.adminMinRewardNc.toString()) }
    var cdMin by remember(config) { mutableStateOf(config.cooldownMinDays.toString()) }
    var cdMax by remember(config) { mutableStateOf(config.cooldownMaxDays.toString()) }

    val bonusPct = (100 - (normalPct.toIntOrNull() ?: config.normalChancePct).coerceIn(0, 100)).coerceIn(0, 100)
    val shape = RoundedCornerShape(Radii.Card)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.SurfaceCard)
            .border(0.75.dp, Palette.Gold.copy(alpha = 0.28f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Probabilidades y espera de códigos", style = Type.BodyStrong)
        Text(
            "Probabilidad actual: ${normalPct.ifEmpty { "0" }}% normal · $bonusPct% premio mayor (10.000 NC+)",
            style = Type.Caption.copy(color = Palette.Gold),
        )
        SettingField("Probabilidad normal (%)", normalPct) { normalPct = it.take(3) }
        SettingField("Recompensa normal (NC)", normalNc) { normalNc = it }
        SettingField("Mínimo Admin (NC)", adminMinNc) { adminMinNc = it }
        SettingField("Espera mínima (días)", cdMin) { cdMin = it.take(2) }
        SettingField("Espera máxima (días)", cdMax) { cdMax = it.take(2) }
        PrimaryButton("Guardar reglas", Modifier.fillMaxWidth()) {
            val pct = (normalPct.toIntOrNull() ?: 90).coerceIn(0, 100)
            val norm = (normalNc.toLongOrNull() ?: 5_000L).coerceAtLeast(100L)
            val aMin = (adminMinNc.toLongOrNull() ?: 10_000L).coerceAtLeast(10_000L)
            val minD = (cdMin.toIntOrNull() ?: 1).coerceIn(1, 30)
            val maxD = (cdMax.toIntOrNull() ?: 10).coerceIn(minD, 60)
            onSave(pct, norm, aMin, minD, maxD)
        }
    }
}

@Composable
private fun AdminEditTierDialog(
    tier: CodeRewardTier,
    onDismiss: () -> Unit,
    onSave: (Long, Int, Boolean) -> Unit,
) {
    var amount by remember(tier) { mutableStateOf(tier.amountNc.toString()) }
    var weight by remember(tier) { mutableStateOf(tier.weight.toString()) }
    var active by remember(tier) { mutableStateOf(tier.isActive) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(22.dp)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.Gold.copy(alpha = 0.4f), shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Editar nivel: ${tier.label}", style = Type.Title)
            SettingField("Recompensa (NC)", amount) { amount = it }
            SettingField("Peso relativo", weight) { weight = it.take(4) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Palette.SurfaceCard)
                    .clickable { active = !active }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Estado del nivel", style = Type.Small.copy(color = Color.White), modifier = Modifier.weight(1f))
                Text(
                    if (active) "Activo" else "Pausado",
                    style = Type.BodyStrong.copy(color = if (active) Color(0xFF4ADE80) else Palette.Danger, fontSize = 13.sp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton("Guardar", Modifier.weight(1f)) {
                    val amt = (amount.toLongOrNull() ?: return@PrimaryButton).coerceAtLeast(10_000L)
                    val w = (weight.toIntOrNull() ?: 1).coerceIn(1, 1000)
                    onSave(amt, w, active)
                }
            }
        }
    }
}

@Composable
private fun AdminNewTierDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Long, Int, Boolean, Boolean) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("25000") }
    var weight by remember { mutableStateOf("5") }
    var isSpecial by remember { mutableStateOf(true) }
    var adminOnly by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(22.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.Gold.copy(alpha = 0.4f), shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Nuevo nivel especial", style = Type.Title)
            NexCutTextField(label, { label = it }, "Nombre (ej. Premio Diamante)")
            SettingField("Cantidad (NC, mín. 10000)", amount) { amount = it }
            SettingField("Peso relativo", weight) { weight = it.take(4) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(Radii.Pill))
                        .background(if (isSpecial) Palette.Gold else Palette.SurfaceCard)
                        .border(0.75.dp, if (isSpecial) Palette.Gold else Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
                        .clickable { isSpecial = !isSpecial }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (isSpecial) "Especial: Sí" else "Especial: No",
                        style = Type.Tiny.copy(color = if (isSpecial) Palette.OnAccent else Palette.TextSecondary, fontWeight = FontWeight.Bold),
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(Radii.Pill))
                        .background(if (adminOnly) Palette.Accent else Palette.SurfaceCard)
                        .border(0.75.dp, if (adminOnly) Palette.Accent else Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
                        .clickable { adminOnly = !adminOnly }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (adminOnly) "Solo Admin" else "Todos",
                        style = Type.Tiny.copy(color = if (adminOnly) Palette.OnAccent else Palette.TextSecondary, fontWeight = FontWeight.Bold),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton("Crear", Modifier.weight(1f)) {
                    val amt = (amount.toLongOrNull() ?: return@PrimaryButton).coerceAtLeast(10_000L)
                    val w = (weight.toIntOrNull() ?: 1).coerceIn(1, 1000)
                    if (label.trim().length >= 2) {
                        onCreate(label.trim(), amt, w, isSpecial, adminOnly)
                    }
                }
            }
        }
    }
}
