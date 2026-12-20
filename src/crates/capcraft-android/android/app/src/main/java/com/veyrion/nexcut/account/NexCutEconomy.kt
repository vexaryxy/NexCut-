package com.veyrion.nexcut.account

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Process-wide reactive controller for the user's NEXCUT account, persistent session,
 * NEXCOINS balance, daily streak, store catalog, missions, transactions, and admin panel.
 * Runs 100% locally on-device with zero external server links or network timeouts.
 */
object NexCutEconomy {
    private const val PREFS_NAME = "nexcut_account_session"
    private const val KEY_TOKEN = "session_token"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var prefs: SharedPreferences? = null
    private var store: NexCutLocalStore? = null
    private val trackedToolsThisProcess = mutableSetOf<String>()

    var ready by mutableStateOf(false)
        private set

    var token by mutableStateOf<String?>(null)
        private set

    var user by mutableStateOf<AccountUser?>(null)
        private set

    var rewards by mutableStateOf<RewardsStatus?>(null)
        private set

    var toolPriceItems by mutableStateOf<List<ToolPrice>>(emptyList())
        private set

    var toolPrices by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    var chargedKeys by mutableStateOf<Set<String>>(emptySet())
        private set

    var missions by mutableStateOf<List<MissionItem>>(emptyList())
        private set

    var transactions by mutableStateOf<List<CoinTransaction>>(emptyList())
        private set

    var codeStatus by mutableStateOf<CodeStatus?>(null)
        private set

    var lastCodeRedeem by mutableStateOf<CodeRedeemResult?>(null)

    var adminStatus by mutableStateOf<AdminStatus?>(null)
        private set

    var lastError by mutableStateOf<String?>(null)
    var lastNotice by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set

    val isSignedIn: Boolean get() = user != null && !token.isNullOrBlank()
    val balance: Long get() = user?.balance ?: 0L
    val streakDays: Int get() = user?.streakDays ?: 0
    val canClaimDaily: Boolean get() = user?.canClaimDaily == true
    val isAdmin: Boolean get() = user?.isAdmin == true

    internal fun requireStore(): NexCutLocalStore =
        store ?: throw LocalEconomyException("Almacenamiento de cuentas aún no inicializado.", 500)

    fun priceOf(key: String, fallback: Int = 10): Int = toolPrices[key] ?: fallback

    fun isCharged(chargeKey: String): Boolean = chargeKey in chargedKeys

    fun canAfford(priceKey: String, chargeKey: String? = null, fallback: Int = 10): Boolean {
        if (chargeKey != null && chargeKey in chargedKeys) return true
        return balance >= priceOf(priceKey, fallback).toLong()
    }

    fun exportPriceKey(isGif: Boolean, isPhoto: Boolean, resolution: Int): String = when {
        isPhoto -> "export:photo"
        isGif -> "export:gif"
        resolution <= 480 -> "export:video_480"
        resolution <= 720 -> "export:video_720"
        resolution <= 1080 -> "export:video_1080"
        resolution <= 1440 -> "export:video_1440"
        else -> "export:video_2160"
    }

    fun init(context: Context) {
        if (prefs != null) return
        val appCtx = context.applicationContext
        val p = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        val db = NexCutLocalStore(appCtx)
        store = db
        val savedToken = p.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
        token = savedToken

        scope.launch {
            runCatching {
                val status = db.adminStatus()
                val prices = db.toolPrices()
                val priceMap = prices.associate { it.key to it.price }
                if (savedToken != null) {
                    val meResult = runCatching { db.me(savedToken) }.getOrNull()
                    if (meResult != null) {
                        val ms = db.missions(savedToken)
                        val tx = db.transactions(savedToken)
                        val paid = db.chargedKeys(savedToken)
                        val cs = runCatching { db.codeStatus(savedToken) }.getOrNull()
                        withContext(Dispatchers.Main) {
                            adminStatus = status
                            user = meResult.first
                            rewards = meResult.second
                            toolPriceItems = prices
                            toolPrices = priceMap
                            chargedKeys = paid
                            missions = ms
                            transactions = tx
                            codeStatus = cs
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            saveToken(null)
                            adminStatus = status
                            toolPriceItems = prices
                            toolPrices = priceMap
                            chargedKeys = emptySet()
                            user = null
                            rewards = null
                            missions = emptyList()
                            transactions = emptyList()
                            codeStatus = null
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        adminStatus = status
                        toolPriceItems = prices
                        toolPrices = priceMap
                        chargedKeys = emptySet()
                        codeStatus = null
                    }
                }
            }
            withContext(Dispatchers.Main) { ready = true }
        }
    }

    private fun saveToken(newToken: String?) {
        token = newToken
        prefs?.edit()?.apply {
            if (newToken.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, newToken)
            apply()
        }
    }

    suspend fun loadAdminStatus() {
        val db = store ?: return
        runCatching { withContext(Dispatchers.IO) { db.adminStatus() } }
            .onSuccess { adminStatus = it }
    }

    suspend fun refreshToolPrices() {
        val db = store ?: return
        runCatching { withContext(Dispatchers.IO) { db.toolPrices() } }
            .onSuccess { list ->
                toolPriceItems = list
                toolPrices = list.associate { it.key to it.price }
            }
    }

    suspend fun refreshSession() {
        val db = store ?: return
        val t = token ?: return
        runCatching {
            withContext(Dispatchers.IO) {
                val (u, r) = db.me(t)
                val prices = db.toolPrices()
                val m = db.missions(t)
                val tx = db.transactions(t)
                val paid = db.chargedKeys(t)
                val cs = db.codeStatus(t)
                listOf(u, r, prices, m, tx, paid, cs)
            }
        }.onSuccess { bundle ->
            @Suppress("UNCHECKED_CAST")
            user = bundle[0] as AccountUser
            rewards = bundle[1] as RewardsStatus
            @Suppress("UNCHECKED_CAST")
            val prices = bundle[2] as List<ToolPrice>
            toolPriceItems = prices
            toolPrices = prices.associate { it.key to it.price }
            @Suppress("UNCHECKED_CAST")
            missions = bundle[3] as List<MissionItem>
            @Suppress("UNCHECKED_CAST")
            transactions = bundle[4] as List<CoinTransaction>
            @Suppress("UNCHECKED_CAST")
            chargedKeys = bundle[5] as Set<String>
            codeStatus = bundle[6] as CodeStatus
        }.onFailure { err ->
            if (err is LocalEconomyException && err.statusCode == 401) {
                saveToken(null)
                user = null
                rewards = null
                chargedKeys = emptySet()
                missions = emptyList()
                transactions = emptyList()
                codeStatus = null
            }
        }
    }

    suspend fun register(name: String, email: String, password: String, acceptedTerms: Boolean): Result<AccountUser> {
        busy = true
        lastError = null
        return runCatching {
            val db = requireStore()
            val (tok, u) = withContext(Dispatchers.IO) {
                db.register(name, email, password, acceptedTerms)
            }
            saveToken(tok)
            user = u
            refreshSession()
            u
        }.onFailure { lastError = it.message ?: "No se pudo crear la cuenta." }
            .also { busy = false }
    }

    suspend fun login(email: String, password: String): Result<AccountUser> {
        busy = true
        lastError = null
        return runCatching {
            val db = requireStore()
            val (tok, u) = withContext(Dispatchers.IO) {
                db.login(email, password)
            }
            saveToken(tok)
            user = u
            refreshSession()
            u
        }.onFailure { lastError = it.message ?: "No se pudo iniciar sesión." }
            .also { busy = false }
    }

    suspend fun setupAdmin(password: String): Result<AccountUser> {
        busy = true
        lastError = null
        return runCatching {
            val db = requireStore()
            val (tok, u) = withContext(Dispatchers.IO) {
                db.setupAdmin(password)
            }
            saveToken(tok)
            user = u
            loadAdminStatus()
            refreshSession()
            u
        }.onFailure { lastError = it.message ?: "No se pudo configurar la cuenta de administrador." }
            .also { busy = false }
    }

    fun logout() {
        val tok = token
        val db = store
        saveToken(null)
        user = null
        rewards = null
        chargedKeys = emptySet()
        missions = emptyList()
        transactions = emptyList()
        codeStatus = null
        lastCodeRedeem = null
        trackedToolsThisProcess.clear()
        if (!tok.isNullOrBlank() && db != null) {
            scope.launch { runCatching { db.logout(tok) } }
        }
        scope.launch { refreshToolPrices() }
    }

    suspend fun forgotPassword(email: String): Result<String> =
        runCatching { withContext(Dispatchers.IO) { requireStore().forgotPassword(email) } }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<String> =
        runCatching { withContext(Dispatchers.IO) { requireStore().resetPassword(email, code, newPassword) } }

    suspend fun claimDaily(): Result<DailyClaimResult> {
        val tok = token ?: return Result.failure(IllegalStateException("Inicia sesión para reclamar."))
        busy = true
        return runCatching {
            val res = withContext(Dispatchers.IO) { requireStore().claimDaily(tok) }
            user = res.user
            rewards = res.rewards
            refreshTransactionsAndMissions()
            lastNotice = if (res.bonusNc > 0) {
                "+${formatNc(res.totalGrantedNc)} NC (incluye bono de racha)"
            } else {
                "+${formatNc(res.grantedNc)} NC reclamados"
            }
            res
        }.also { busy = false }
    }

    /**
     * Atomically charges the user for a tool, modification, resource, or completed export.
     * Duplicate calls with the same [chargeKey] never deduct twice.
     */
    suspend fun chargeTool(priceKey: String, chargeKey: String, label: String): Result<ChargeResult> {
        val tok = token ?: return Result.failure(IllegalStateException("Inicia sesión para continuar."))
        return runCatching {
            val res = withContext(Dispatchers.IO) {
                requireStore().chargeTool(tok, priceKey, chargeKey, label)
            }
            user = user?.copy(balance = res.balance)
            chargedKeys = chargedKeys + chargeKey
            if (!res.alreadyPaid && res.chargedNc > 0L) {
                refreshTransactionsAndMissions()
                lastNotice = "-${formatNc(res.chargedNc)} NC · ${res.label}"
            }
            res
        }.onFailure { err ->
            lastNotice = err.message ?: "NEXCOINS insuficientes."
        }
    }

    /**
     * Helper for non-suspend editor callbacks: charges [priceKey] once for [chargeKey]
     * and invokes [onSuccess] on the main thread, or [onError] if balance is insufficient.
     */
    fun chargeAndRun(
        priceKey: String,
        chargeKey: String,
        label: String,
        onError: ((String) -> Unit)? = null,
        onSuccess: (ChargeResult) -> Unit,
    ) {
        scope.launch {
            val res = chargeTool(priceKey, chargeKey, label)
            withContext(Dispatchers.Main) {
                res.onSuccess(onSuccess)
                    .onFailure { err ->
                        val msg = err.message ?: "NEXCOINS insuficientes."
                        if (onError != null) onError(msg) else lastNotice = msg
                    }
            }
        }
    }

    suspend fun claimMission(mission: MissionItem): Result<Long> {
        val tok = token ?: return Result.failure(IllegalStateException("Inicia sesión para reclamar."))
        busy = true
        return runCatching {
            val (granted, newBal) = withContext(Dispatchers.IO) { requireStore().claimMission(tok, mission.id) }
            user = user?.copy(balance = newBal)
            refreshTransactionsAndMissions()
            lastNotice = "+${formatNc(granted)} NC por misión completada"
            granted
        }.also { busy = false }
    }

    private suspend fun refreshTransactionsAndMissions() {
        val db = store ?: return
        val tok = token ?: return
        runCatching {
            val (m, tx) = withContext(Dispatchers.IO) {
                db.missions(tok) to db.transactions(tok)
            }
            missions = m
            transactions = tx
        }
    }

    /**
     * Fire-and-forget local event tracker for real editor actions:
     * `project_created`, `video_exported`, `project_shared`, and `tool_used`.
     * Never blocks editing or playback.
     */
    fun trackAction(action: String, detail: String? = null, eventId: String? = null) {
        val db = store ?: return
        val tok = token ?: return
        if (action == "tool_used" && !detail.isNullOrBlank()) {
            if (!trackedToolsThisProcess.add(detail)) return
        }
        scope.launch {
            runCatching { db.trackEvent(tok, action, detail, eventId) }
                .onSuccess { res ->
                    withContext(Dispatchers.Main) {
                        user = user?.copy(balance = res.balance)
                        if (res.grantedNc > 0) {
                            lastNotice = "+${formatNc(res.grantedNc)} NC · ${res.label}"
                        }
                    }
                    if (res.grantedNc > 0) {
                        refreshTransactionsAndMissions()
                    }
                }
        }
    }

    // ── Local Admin Operations (RBAC checked inside NexCutLocalStore) ──

    suspend fun adminOverview(): AdminOverview =
        withContext(Dispatchers.IO) { requireStore().adminOverview(token.orEmpty()) }

    suspend fun adminUsers(query: String): List<AdminUser> =
        withContext(Dispatchers.IO) { requireStore().adminUsers(token.orEmpty(), query) }

    suspend fun adminGrantCoins(userId: String, amount: Int, reason: String): Long =
        withContext(Dispatchers.IO) { requireStore().adminGrantCoins(token.orEmpty(), userId, amount, reason) }

    suspend fun adminGenerateResetCode(userId: String): String =
        withContext(Dispatchers.IO) { requireStore().adminGenerateResetCode(token.orEmpty(), userId) }

    suspend fun adminGiftAll(amount: Int, reason: String): Int =
        withContext(Dispatchers.IO) { requireStore().adminGiftAll(token.orEmpty(), amount, reason) }

    suspend fun adminToolPrices(): List<ToolPrice> =
        withContext(Dispatchers.IO) { requireStore().adminToolPrices(token.orEmpty()) }

    suspend fun adminUpdateToolPrice(key: String, price: Int) {
        withContext(Dispatchers.IO) {
            requireStore().adminUpdateToolPrice(token.orEmpty(), key, price)
        }
        refreshToolPrices()
    }

    suspend fun adminMissions(): List<MissionItem> =
        withContext(Dispatchers.IO) { requireStore().adminMissions(token.orEmpty()) }

    suspend fun adminCreateMission(title: String, description: String, kind: String, actionKey: String, rewardNc: Long, targetCount: Int) {
        withContext(Dispatchers.IO) {
            requireStore().adminCreateMission(token.orEmpty(), title, description, kind, actionKey, rewardNc, targetCount)
        }
    }

    suspend fun adminToggleMission(missionId: String, active: Boolean) {
        withContext(Dispatchers.IO) {
            requireStore().adminToggleMission(token.orEmpty(), missionId, active)
        }
    }

    suspend fun adminUpdateSettings(updates: Map<String, Int>) {
        withContext(Dispatchers.IO) {
            requireStore().adminUpdateSettings(token.orEmpty(), updates)
        }
    }

    suspend fun refreshCodeStatus() {
        val db = store ?: return
        val tok = token ?: return
        runCatching { withContext(Dispatchers.IO) { db.codeStatus(tok) } }
            .onSuccess { codeStatus = it }
    }

    suspend fun generateCode(): Result<CodeStatus> {
        val tok = token ?: return Result.failure(IllegalStateException("Inicia sesión para generar un código."))
        busy = true
        return runCatching {
            val st = withContext(Dispatchers.IO) { requireStore().generateCode(tok) }
            codeStatus = st
            st
        }.also { busy = false }
    }

    suspend fun redeemCode(rawCode: String): Result<CodeRedeemResult> {
        val tok = token ?: return Result.failure(IllegalStateException("Inicia sesión para canjear un código."))
        busy = true
        return runCatching {
            val res = withContext(Dispatchers.IO) { requireStore().redeemCode(tok, rawCode) }
            user = user?.copy(balance = res.balance)
            codeStatus = res.status
            lastCodeRedeem = res
            refreshTransactionsAndMissions()
            lastNotice = "+${formatNc(res.rewardNc)} NC por código canjeado"
            res
        }.also { busy = false }
    }

    suspend fun adminCodeConfig(): CodeSystemConfig =
        withContext(Dispatchers.IO) { requireStore().adminCodeConfig(token.orEmpty()) }

    suspend fun adminUpdateCodeSettings(
        normalChancePct: Int,
        normalRewardNc: Long,
        adminMinNc: Long,
        cooldownMinDays: Int,
        cooldownMaxDays: Int,
    ) {
        withContext(Dispatchers.IO) {
            requireStore().adminUpdateCodeSettings(token.orEmpty(), normalChancePct, normalRewardNc, adminMinNc, cooldownMinDays, cooldownMaxDays)
        }
    }

    suspend fun adminUpdateCodeTier(tierId: String, amountNc: Long, weight: Int, isActive: Boolean) {
        withContext(Dispatchers.IO) {
            requireStore().adminUpdateCodeTier(token.orEmpty(), tierId, amountNc, weight, isActive)
        }
    }

    suspend fun adminCreateCodeTier(label: String, amountNc: Long, weight: Int, isSpecial: Boolean, adminOnly: Boolean) {
        withContext(Dispatchers.IO) {
            requireStore().adminCreateCodeTier(token.orEmpty(), label, amountNc, weight, isSpecial, adminOnly)
        }
    }

    suspend fun adminRecentCodes(): List<AdminCodeHistoryItem> =
        withContext(Dispatchers.IO) { requireStore().adminRecentCodes(token.orEmpty()) }

    suspend fun refreshLedgerAndMissions() = refreshTransactionsAndMissions()
}
