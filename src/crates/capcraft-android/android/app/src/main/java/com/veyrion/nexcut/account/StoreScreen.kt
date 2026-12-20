package com.veyrion.nexcut.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.LucideIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.ConfirmDialog
import com.veyrion.nexcut.ui.common.PrimaryButton
import com.veyrion.nexcut.ui.common.pressScale
import kotlinx.coroutines.launch

/** Internal NEXCOINS store integrated directly into HomeScreen. */
@Composable
fun StoreScreen(
    onOpenAccount: () -> Unit,
    onOpenRewards: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf("all") }
    var pendingPurchase by remember { mutableStateOf<StoreItem?>(null) }

    LaunchedEffect(Unit) {
        NexCutEconomy.refreshStorePublic()
        if (NexCutEconomy.isSignedIn) NexCutEconomy.refreshSession()
    }

    val allItems = NexCutEconomy.storeItems
    val filtered = remember(allItems, selectedCategory, NexCutEconomy.user?.ownedItemIds) {
        when (selectedCategory) {
            "all" -> allItems
            "owned" -> allItems.filter { it.owned || NexCutEconomy.isOwned(it.id) }
            else -> allItems.filter { it.category == selectedCategory }
        }
    }

    Box(Modifier.fillMaxSize().background(Palette.Black), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 680.dp).statusBarsPadding()) {
            // Header
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Tienda NEXCOINS", style = Type.Display.copy(fontSize = 22.sp))
                    Text("Desbloquea efectos, transiciones, fuentes y packs", style = Type.Caption)
                }
                CoinBalanceChip(
                    balance = NexCutEconomy.balance,
                    signedIn = NexCutEconomy.isSignedIn,
                    onClick = if (NexCutEconomy.isSignedIn) onOpenRewards else onOpenAccount,
                )
            }

            // Category chips
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                STORE_CATEGORY_LABELS.forEach { (key, label) ->
                    val active = selectedCategory == key
                    val shape = RoundedCornerShape(Radii.Pill)
                    Box(
                        Modifier
                            .clip(shape)
                            .background(if (active) Palette.Accent else Palette.SurfaceCard)
                            .border(
                                0.75.dp,
                                if (active) Palette.Accent else Palette.HairlineSubtle,
                                shape,
                            )
                            .clickable { selectedCategory = key }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(
                            label,
                            style = Type.Small.copy(
                                color = if (active) Palette.OnAccent else Palette.TextSecondary,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (selectedCategory == "owned") "Aún no has adquirido ningún artículo."
                        else "No hay artículos disponibles en esta categoría.",
                        style = Type.Body.copy(color = Palette.TextSecondary),
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val owned = item.owned || NexCutEconomy.isOwned(item.id)
                        StoreItemCard(item, owned) {
                            if (!NexCutEconomy.isSignedIn) {
                                onOpenAccount()
                            } else if (!owned) {
                                pendingPurchase = item
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }

    pendingPurchase?.let { item ->
        ConfirmDialog(
            text = "¿Desbloquear «${item.name}» por ${formatNc(item.price)} NC?",
            confirm = "Comprar",
            onDismiss = { pendingPurchase = null },
        ) {
            pendingPurchase = null
            scope.launch {
                NexCutEconomy.purchase(item)
                    .onSuccess { onMessage("¡Desbloqueado! ${item.name}") }
                    .onFailure { onMessage(it.message ?: "No se pudo completar la compra.") }
            }
        }
    }
}

@Composable
private fun StoreItemCard(item: StoreItem, owned: Boolean, onAction: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Radii.Card)
    val icon = when (item.category) {
        "effects" -> LucideIcons.WandSparkles
        "transitions" -> LucideIcons.Layers
        "templates" -> LucideIcons.Grid3x3
        "fonts" -> LucideIcons.FileText
        "animations" -> LucideIcons.Sparkles
        "stickers" -> LucideIcons.Star
        "packs" -> LucideIcons.Palette
        "premium_tools" -> LucideIcons.Settings2
        else -> LucideIcons.Download
    }
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(src, 0.985f)
            .clip(shape)
            .background(Palette.SurfaceCard)
            .border(
                0.75.dp,
                if (owned) Palette.Accent.copy(alpha = 0.35f)
                else if (item.isFeatured) Palette.Gold.copy(alpha = 0.32f)
                else Palette.HairlineSubtle,
                shape,
            )
            .clickable(interactionSource = src, indication = null, onClick = onAction)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (owned) Palette.AccentSoft else Color(0xFF1B1F29)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, if (owned) Palette.Accent else Palette.Gold, size = 21.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.name,
                    style = Type.BodyStrong.copy(fontSize = 14.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (item.isFeatured && !owned) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "TOP",
                        style = Type.Tiny.copy(color = Palette.OnAccent, fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Palette.Gold)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            Text(categoryLabel(item.category), style = Type.Caption.copy(color = Palette.Accent))
            Spacer(Modifier.height(2.dp))
            Text(item.description, style = Type.Small, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        if (owned) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Radii.Pill))
                    .background(Palette.AccentSoft)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(LucideIcons.Unlock, Palette.Accent, size = 13.dp)
                Spacer(Modifier.width(4.dp))
                Text("Tuyo", style = Type.Small.copy(color = Palette.Accent, fontWeight = FontWeight.SemiBold))
            }
        } else {
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NexCoinMark(size = 13.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        formatNc(item.price),
                        style = Type.BodyStrong.copy(color = Palette.Gold, fontSize = 13.5.sp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Palette.Accent)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text("Comprar", style = Type.Tiny.copy(color = Palette.OnAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp))
                }
            }
        }
    }
}
