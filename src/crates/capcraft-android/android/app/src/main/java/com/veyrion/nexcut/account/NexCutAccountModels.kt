package com.veyrion.nexcut.account

import java.text.NumberFormat
import java.util.Locale

data class AccountUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val balance: Long,
    val streakDays: Int,
    val longestStreak: Int,
    val lastDailyClaimDate: String?,
    val canClaimDaily: Boolean,
    val acceptedTermsAt: String,
    val createdAt: String,
    val ownedItemIds: Set<String>,
) {
    val isAdmin: Boolean get() = role == "admin"
}

data class CalendarDay(
    val day: Int,
    val rewardNc: Long,
    val bonusNc: Long,
    val totalNc: Long,
    val claimed: Boolean,
    val isToday: Boolean,
    val isMilestone: Boolean,
)

data class RewardsStatus(
    val todayUtc: String,
    val claimedToday: Boolean,
    val streakDays: Int,
    val longestStreak: Int,
    val nextDayNumber: Int,
    val dailyRewardNc: Long,
    val bonusDay7: Long,
    val bonusDay15: Long,
    val bonusDay30: Long,
    val rewardNewProject: Long,
    val rewardExportVideo: Long,
    val rewardFirstTool: Long,
    val rewardShareProject: Long,
    val calendar: List<CalendarDay>,
)

data class StoreItem(
    val id: String,
    val category: String,
    val name: String,
    val description: String,
    val price: Long,
    val isActive: Boolean,
    val isFeatured: Boolean,
    val assetKey: String,
    val owned: Boolean,
    val pricePaid: Long? = null,
    val purchasedAt: String? = null,
)

data class MissionItem(
    val id: String,
    val title: String,
    val description: String,
    val kind: String,
    val actionKey: String,
    val rewardNc: Long,
    val targetCount: Int,
    val progress: Int,
    val claimed: Boolean,
    val canClaim: Boolean,
    val isActive: Boolean = true,
    val expiresAt: String? = null,
)

data class CoinTransaction(
    val id: String,
    val amount: Long,
    val balanceAfter: Long,
    val kind: String,
    val description: String,
    val createdAt: String,
)

data class ToolPrice(
    val key: String,
    val category: String,
    val label: String,
    val price: Int,
)

data class ChargeResult(
    val chargedNc: Long,
    val balance: Long,
    val alreadyPaid: Boolean,
    val label: String,
)

data class PromoCodeRecord(
    val id: String,
    val code: String,
    val isSpecial: Boolean,
    /** 0 while unredeemed so rewards cannot be inspected before redeeming. */
    val rewardNc: Long,
    val status: String,
    val createdAt: String,
    val redeemedAt: String? = null,
    val cooldownDays: Int? = null,
)

data class CodeRewardTier(
    val id: String,
    val label: String,
    val amountNc: Long,
    val weight: Int,
    val isSpecial: Boolean,
    val adminOnly: Boolean,
    val isActive: Boolean,
)

data class CodeSystemConfig(
    val normalChancePct: Int,
    val bonusChancePct: Int,
    val normalRewardNc: Long,
    val adminMinRewardNc: Long,
    val cooldownMinDays: Int,
    val cooldownMaxDays: Int,
    val tiers: List<CodeRewardTier>,
)

data class CodeStatus(
    val activeCode: PromoCodeRecord?,
    val cooldownUntilMs: Long?,
    val remainingMs: Long,
    val cooldownDays: Int?,
    val canGenerate: Boolean,
    val canRedeem: Boolean,
    val history: List<PromoCodeRecord>,
)

data class CodeRedeemResult(
    val code: String,
    val rewardNc: Long,
    val isSpecial: Boolean,
    val cooldownDays: Int,
    val cooldownUntilMs: Long,
    val balance: Long,
    val status: CodeStatus,
)

data class AdminCodeHistoryItem(
    val code: String,
    val userName: String,
    val userEmail: String,
    val rewardNc: Long,
    val isSpecial: Boolean,
    val status: String,
    val createdAt: String,
    val redeemedAt: String?,
)

data class AdminOverview(
    val users: Int,
    val totalCoins: Long,
    val toolPricesCount: Int,
    val activeMissions: Int,
    val settings: Map<String, Int>,
)

data class AdminUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val balance: Long,
    val streakDays: Int,
    val longestStreak: Int,
    val createdAt: String,
)

data class AdminStatus(
    val email: String,
    val configured: Boolean,
    val envOverride: Boolean,
)

data class TrackResult(
    val grantedNc: Long,
    val balance: Long,
    val label: String,
)

data class DailyClaimResult(
    val grantedNc: Long,
    val bonusNc: Long,
    val totalGrantedNc: Long,
    val streakDays: Int,
    val balance: Long,
    val rewards: RewardsStatus,
    val user: AccountUser,
)

val ALLOWED_NC_PRICES: List<Int> = listOf(5, 10, 15, 20, 30, 50, 100)

val TOOL_PRICE_CATEGORY_LABELS: List<Pair<String, String>> = listOf(
    "all" to "Todo",
    "home" to "Inicio",
    "editor" to "Editor",
    "mod" to "Modificaciones",
    "export" to "Exportación",
)

fun toolPriceCategoryLabel(key: String): String =
    TOOL_PRICE_CATEGORY_LABELS.firstOrNull { it.first == key }?.second ?: key

val STORE_CATEGORY_LABELS: List<Pair<String, String>> = listOf(
    "all" to "Todo",
    "owned" to "Adquiridos",
    "effects" to "Efectos y filtros",
    "transitions" to "Transiciones",
    "templates" to "Plantillas",
    "fonts" to "Fuentes y texto",
    "animations" to "Animaciones",
    "stickers" to "Stickers",
    "packs" to "Paquetes",
    "premium_tools" to "Herramientas Pro",
    "extras" to "Extras",
)

val EDITABLE_CATEGORIES: List<Pair<String, String>> = STORE_CATEGORY_LABELS.filter { it.first != "all" && it.first != "owned" }

fun categoryLabel(key: String): String =
    STORE_CATEGORY_LABELS.firstOrNull { it.first == key }?.second ?: key

fun formatNc(amount: Long): String {
    val nf = NumberFormat.getIntegerInstance(Locale("es", "ES"))
    return nf.format(amount)
}

fun formatNcShort(amount: Long): String = when {
    amount >= 1_000_000L -> String.format(Locale.US, "%.1fM", amount / 1_000_000.0)
    amount >= 10_000L -> String.format(Locale.US, "%.1fk", amount / 1_000.0)
    else -> formatNc(amount)
}

const val NEXCUT_TERMS_TEXT = """TÉRMINOS Y CONDICIONES — CUENTA NEXCUT

1. Cuenta de usuario
Para usar el saldo de NEXCOINS (NC), las herramientas de pago, las misiones y las recompensas diarias es necesario crear una cuenta con correo válido y contraseña segura.

2. Moneda virtual NEXCOINS (NC)
NEXCOINS es una moneda virtual interna de NEXCUT utilizada directamente dentro de cada herramienta, efecto, filtro, ajuste, recurso y exportación de la aplicación. No tiene valor monetario fuera de NEXCUT ni puede canjearse por dinero real.

3. Precios transparentes
Cada herramienta, modificación, recurso y exportación muestra su precio en NEXCOINS antes de aplicarse o completarse. Las exportaciones únicamente se cobran cuando finalizan correctamente.

4. Integridad y seguridad
Todas las recompensas, rachas diarias, misiones, cobros e historial de saldo se validan de forma atómica dentro de la aplicación para evitar cobros duplicados.

5. Propiedad y licencia
NEXCUT es desarrollado bajo la identidad de VEYRION (Copyright © 2026 VEYRION)."""
