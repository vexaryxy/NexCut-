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

data class AdminOverview(
    val users: Int,
    val totalCoins: Long,
    val activeStoreItems: Int,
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
Para usar el saldo de NEXCOINS (NC), la tienda, las misiones y las recompensas diarias es necesario crear una cuenta con correo válido y contraseña segura.

2. Moneda virtual NEXCOINS (NC)
NEXCOINS es una moneda virtual interna de NEXCUT utilizada exclusivamente para desbloquear y adquirir recursos y contenido adicional dentro de la aplicación. No tiene valor monetario fuera de NEXCUT ni puede canjearse por dinero real.

3. Funciones básicas gratuitas
Las herramientas esenciales de edición de vídeo y foto en NEXCUT permanecen disponibles de forma gratuita.

4. Integridad y seguridad
Todas las recompensas, rachas diarias, misiones, compras e historial de saldo se validan de forma segura dentro de la aplicación. Cualquier intento de duplicación, manipulación o uso indebido puede resultar en el ajuste de saldo o suspensión de la cuenta.

5. Propiedad y licencia
NEXCUT es desarrollado bajo la identidad de VEYRION (Copyright © 2026 VEYRION)."""
