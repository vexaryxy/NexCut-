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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.LucideIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.PrimaryButton
import kotlinx.coroutines.launch

/** Daily streak reward calendar, missions, weekly challenges, events, achievements, and coin ledger. */
@Composable
fun RewardsScreen(
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var section by remember { mutableStateOf("daily") }

    LaunchedEffect(Unit) {
        if (NexCutEconomy.isSignedIn) NexCutEconomy.refreshSession()
    }

    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize().background(Palette.Black), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 640.dp).statusBarsPadding().navigationBarsPadding()) {
            // Header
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
                Text("Recompensas", style = Type.Title, modifier = Modifier.weight(1f))
                CoinBalanceChip(NexCutEconomy.balance, NexCutEconomy.isSignedIn, onOpenAccount)
            }

            if (!NexCutEconomy.isSignedIn) {
                Column(
                    Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FlameStreakMark(size = 56.dp, active = true)
                    Spacer(Modifier.height(14.dp))
                    Text("Reclama 2.500 NC cada día", style = Type.Title, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Inicia sesión o crea tu cuenta para guardar tu racha, completar misiones y recibir bonificaciones en los días 7, 15 y 30.",
                        style = Type.Small.copy(textAlign = TextAlign.Center, lineHeight = 19.sp),
                    )
                    Spacer(Modifier.height(20.dp))
                    PrimaryButton("Iniciar sesión o registrarse", Modifier.fillMaxWidth(), onClick = onOpenAccount)
                }
                return@Column
            }

            val rewards = NexCutEconomy.rewards
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Streak hero banner
                val heroShape = RoundedCornerShape(Radii.Card)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF281409), Palette.SurfaceCard)))
                        .border(0.75.dp, Color(0xFFFF9F43).copy(alpha = 0.42f), heroShape)
                        .padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FlameStreakMark(size = 38.dp, active = (rewards?.streakDays ?: 0) > 0 || rewards?.claimedToday == false)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${rewards?.streakDays ?: 0} días de racha",
                                style = Type.Display.copy(fontSize = 22.sp),
                            )
                            Text(
                                "Récord: ${rewards?.longestStreak ?: 0} días · Diario: ${formatNc(rewards?.dailyRewardNc ?: 2500L)} NC",
                                style = Type.Caption.copy(color = Color(0xFFFFC98B)),
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    val canClaim = rewards?.claimedToday == false
                    PrimaryButton(
                        label = if (canClaim) "Reclamar +${formatNc(rewards?.dailyRewardNc ?: 2500L)} NC"
                        else "Recompensa diaria reclamada",
                        enabled = canClaim && !NexCutEconomy.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        scope.launch {
                            NexCutEconomy.claimDaily()
                                .onSuccess { res ->
                                    val msg = if (res.bonusNc > 0) "+${formatNc(res.totalGrantedNc)} NC (incluye bono de racha)"
                                    else "+${formatNc(res.grantedNc)} NC reclamados"
                                    onMessage(msg)
                                }
                                .onFailure { onMessage(it.message ?: "No se pudo reclamar hoy.") }
                        }
                    }
                }

                RewardCodesCard(
                    compact = false,
                    onMessage = onMessage,
                )

                // 30-day milestone calendar
                if (rewards != null) {
                    val calShape = RoundedCornerShape(Radii.Card)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(calShape)
                            .background(Palette.SurfaceCard)
                            .border(0.75.dp, Palette.HairlineSubtle, calShape)
                            .padding(14.dp),
                    ) {
                        Text("Calendario de 30 días", style = Type.BodyStrong)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Bonos: Día 7 (+${formatNc(rewards.bonusDay7)}) · Día 15 (+${formatNc(rewards.bonusDay15)}) · Día 30 (+${formatNc(rewards.bonusDay30)}) NC",
                            style = Type.Caption.copy(color = Palette.Gold),
                        )
                        Spacer(Modifier.height(12.dp))
                        rewards.calendar.chunked(6).forEach { weekRow ->
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                weekRow.forEach { d ->
                                    val bg = when {
                                        d.claimed -> Palette.AccentSoft
                                        d.isToday -> Color(0x33FF9F43)
                                        d.isMilestone -> Color(0x26FFD166)
                                        else -> Palette.SurfaceDark
                                    }
                                    val stroke = when {
                                        d.claimed -> Palette.Accent.copy(alpha = 0.55f)
                                        d.isToday -> Color(0xFFFF9F43)
                                        d.isMilestone -> Palette.Gold.copy(alpha = 0.55f)
                                        else -> Palette.HairlineSubtle
                                    }
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(bg)
                                            .border(0.75.dp, stroke, RoundedCornerShape(9.dp))
                                            .padding(vertical = 7.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            "D${d.day}",
                                            style = Type.Tiny.copy(
                                                color = if (d.isMilestone) Palette.Gold else Palette.Text,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                        if (d.claimed) {
                                            Glyph(LucideIcons.Check, Palette.Accent, size = 12.dp)
                                        } else if (d.isMilestone) {
                                            Text(
                                                "+${formatNcShort(d.bonusNc)}",
                                                style = Type.Tiny.copy(color = Palette.Gold, fontSize = 8.5.sp),
                                                maxLines = 1,
                                            )
                                        } else {
                                            Text(
                                                formatNcShort(d.rewardNc),
                                                style = Type.Tiny.copy(color = Palette.TextTertiary, fontSize = 8.5.sp),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sub-tabs: Missions / Weekly / Events / Achievements / History
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "daily" to "Misiones diarias",
                        "weekly" to "Desafíos",
                        "event" to "Eventos",
                        "achievement" to "Logros",
                        "codes" to "Códigos",
                        "history" to "Historial",
                    ).forEach { (k, label) ->
                        val active = section == k
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(Radii.Pill))
                                .background(if (active) Palette.Accent else Palette.SurfaceCard)
                                .border(0.75.dp, if (active) Palette.Accent else Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
                                .clickable { section = k }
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

                if (section == "codes") {
                    val codeHistory = NexCutEconomy.codeStatus?.history.orEmpty()
                    if (codeHistory.isEmpty()) {
                        Text(
                            "Aún no has canjeado códigos de recompensa. Pulsa «Generar código» arriba para empezar.",
                            style = Type.Small,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        codeHistory.forEach { rec ->
                            val s = RoundedCornerShape(Radii.Tile)
                            val major = rec.rewardNc >= 10_000L
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(s)
                                    .background(if (major) Color(0xFF1E1708) else Palette.SurfaceCard)
                                    .border(
                                        0.75.dp,
                                        if (major) Palette.Gold.copy(alpha = 0.45f) else Palette.HairlineSubtle,
                                        s,
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            rec.code,
                                            style = Type.BodyStrong.copy(
                                                fontSize = 13.5.sp,
                                                color = if (major) Palette.Gold else Color.White,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (rec.isSpecial || rec.rewardNc >= 15_000L) {
                                            Text(
                                                "ESPECIAL",
                                                style = Type.Tiny.copy(
                                                    color = Palette.OnAccent,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 8.sp,
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Palette.Gold)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    val dateStr = (rec.redeemedAt ?: rec.createdAt).take(16).replace('T', ' ')
                                    val cdStr = rec.cooldownDays?.let { " · Espera ${it}d" }.orEmpty()
                                    Text("$dateStr$cdStr", style = Type.Caption)
                                }
                                Text(
                                    "+${formatNc(rec.rewardNc)} NC",
                                    style = Type.BodyStrong.copy(
                                        color = if (major) Palette.Gold else Color(0xFF4ADE80),
                                    ),
                                )
                            }
                        }
                    }
                } else if (section == "history") {
                    val txList = NexCutEconomy.transactions
                    if (txList.isEmpty()) {
                        Text("Aún no tienes movimientos registrados.", style = Type.Small, modifier = Modifier.padding(12.dp))
                    } else {
                        txList.forEach { tx ->
                            val s = RoundedCornerShape(Radii.Tile)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(s)
                                    .background(Palette.SurfaceCard)
                                    .border(0.75.dp, Palette.HairlineSubtle, s)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(tx.description, style = Type.BodyStrong.copy(fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Saldo final: ${formatNc(tx.balanceAfter)} NC · ${tx.createdAt.take(16).replace('T', ' ')}", style = Type.Caption)
                                }
                                Text(
                                    "${if (tx.amount >= 0) "+" else ""}${formatNc(tx.amount)} NC",
                                    style = Type.BodyStrong.copy(
                                        color = if (tx.amount >= 0) Color(0xFF4ADE80) else Palette.Danger,
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    val list = NexCutEconomy.missions.filter { it.kind == section }
                    if (list.isEmpty()) {
                        Text("No hay misiones activas en esta sección ahora mismo.", style = Type.Small, modifier = Modifier.padding(12.dp))
                    } else {
                        list.forEach { m ->
                            MissionCard(m) {
                                scope.launch {
                                    NexCutEconomy.claimMission(m)
                                        .onSuccess { onMessage("+${formatNc(it)} NC reclamados") }
                                        .onFailure { onMessage(it.message ?: "No se pudo reclamar.") }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun MissionCard(m: MissionItem, onClaim: () -> Unit) {
    val shape = RoundedCornerShape(Radii.Card)
    val frac = (m.progress.toFloat() / m.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.SurfaceCard)
            .border(0.75.dp, if (m.canClaim) Palette.Gold.copy(alpha = 0.5f) else Palette.HairlineSubtle, shape)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.title, style = Type.BodyStrong)
                Spacer(Modifier.height(2.dp))
                Text(m.description, style = Type.Small)
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                NexCoinMark(size = 14.dp)
                Spacer(Modifier.width(4.dp))
                Text("+${formatNc(m.rewardNc)}", style = Type.BodyStrong.copy(color = Palette.Gold, fontSize = 13.sp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(frac)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (m.claimed) Color(0xFF4ADE80) else Palette.Accent),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text("${m.progress}/${m.targetCount}", style = Type.Caption)
            Spacer(Modifier.width(10.dp))
            when {
                m.claimed -> Text("Reclamada", style = Type.Tiny.copy(color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold))
                m.canClaim -> Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Palette.Gold)
                        .clickable(onClick = onClaim)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text("Reclamar", style = Type.Tiny.copy(color = Palette.OnAccent, fontWeight = FontWeight.Bold))
                }
                else -> Text("En curso", style = Type.Tiny.copy(color = Palette.TextTertiary))
            }
        }
    }
}
