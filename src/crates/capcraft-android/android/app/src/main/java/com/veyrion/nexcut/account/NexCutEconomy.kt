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

    var storeItems by mutableStateOf<List<StoreItem>>(emptyList())
        private set

    var missions by mutableStateOf<List<MissionItem>>(emptyList())
        private set

    var transactions by mutableStateOf<List<CoinTransaction>>(emptyList())
        private set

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

    fun isOwned(itemId: String): Boolean = user?.ownedItemIds?.contains(itemId) == true

    fun isAssetUnlocked(assetKey: String): Boolean {
        val owned = user?.ownedItemIds ?: return false
        return storeItems.any { it.assetKey == assetKey && (it.owned || it.id in owned) }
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
                val items = db.storeItems(savedToken)
                if (savedToken != null) {
                    val meResult = runCatching { db.me(savedToken) }.getOrNull()
                    if (meResult != null) {
                        val ms = db.missions(savedToken)
                        val tx = db.transactions(savedToken)
                        withContext(Dispatchers.Main) {
                            adminStatus = status
                            user = meResult.first
                            rewards = meResult.second
                            storeItems = items
                            missions = ms
                            transactions = tx
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            saveToken(null)
                            adminStatus = status
                            storeItems = items
                            user = null
                            rewards = null
                            missions = emptyList()
                            transactions = emptyList()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        adminStatus = status
                        storeItems = items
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

    suspend fun refreshStorePublic() {
        val db = store ?: return
        val tok = token
        runCatching { withContext(Dispatchers.IO) { db.storeItems(tok) } }
            .onSuccess { storeItems = it }
    }

    suspend fun refreshSession() {
        val db = store ?: return
        val t = token ?: return
        runCatching {
            withContext(Dispatchers.IO) {
                val (u, r) = db.me(t)
                val items = db.storeItems(t)
                val m = db.missions(t)
                val tx = db.transactions(t)
                listOf(u, r, items, m, tx)
            }
        }.onSuccess { bundle ->
            @Suppress("UNCHECKED_CAST")
            user = bundle[0] as AccountUser
            rewards = bundle[1] as RewardsStatus
            @Suppress("UNCHECKED_CAST")
            storeItems = bundle[2] as List<StoreItem>
            @Suppress("UNCHECKED_CAST")
            missions = bundle[3] as List<MissionItem>
            @Suppress("UNCHECKED_CAST")
            transactions = bundle[4] as List<CoinTransaction>
        }.onFailure { err ->
            if (err is LocalEconomyException && err.statusCode == 401) {
                saveToken(null)
                user = null
                rewards = null
                missions = emptyList()
                transactions = emptyList()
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
        missions = emptyList()
        transactions = emptyList()
        trackedToolsThisProcess.clear()
        if (!tok.isNullOrBlank() && db != null) {
            scope.launch { runCatching { db.logout(tok) } }
        }
        scope.launch { refreshStorePublic() }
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

    suspend fun purchase(item: StoreItem): Result<AccountUser> {
        val tok = token ?: return Result.failure(IllegalStateException("Inicia sesión para comprar."))
        busy = true
        return runCatching {
            val updated = withContext(Dispatchers.IO) { requireStore().purchaseItem(tok, item.id) }
            user = updated
            storeItems = storeItems.map { if (it.id == item.id) it.copy(owned = true) else it }
            refreshTransactionsAndMissions()
            lastNotice = "Desbloqueado: ${item.name}"
            updated
        }.also { busy = false }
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

    suspend fun adminStoreItems(): List<StoreItem> =
        withContext(Dispatchers.IO) { requireStore().adminStoreItems(token.orEmpty()) }

    suspend fun adminCreateStoreItem(category: String, name: String, description: String, price: Long, featured: Boolean) {
        withContext(Dispatchers.IO) {
            requireStore().adminCreateStoreItem(token.orEmpty(), category, name, description, price, featured)
        }
    }

    suspend fun adminUpdateStoreItem(itemId: String, price: Long, active: Boolean) {
        withContext(Dispatchers.IO) {
            requireStore().adminUpdateStoreItem(token.orEmpty(), itemId, price, active)
        }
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

    suspend fun refreshLedgerAndMissions() = refreshTransactionsAndMissions()
}
