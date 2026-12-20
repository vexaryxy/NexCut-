package com.veyrion.nexcut.account

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.veyrion.nexcut.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Process-wide reactive controller for the user's NEXCUT account, persistent session,
 * NEXCOINS balance, daily streak, store catalog, missions, transactions, and admin status.
 */
object NexCutEconomy {
    private const val PREFS_NAME = "nexcut_account_session"
    private const val KEY_TOKEN = "session_token"
    private const val KEY_API_BASE = "api_base_url"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var prefs: SharedPreferences? = null
    private val trackedToolsThisProcess = mutableSetOf<String>()

    var apiBaseUrl by mutableStateOf(BuildConfig.NEXCUT_API_BASE)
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

    fun isOwned(itemId: String): Boolean = user?.ownedItemIds?.contains(itemId) == true

    fun isAssetUnlocked(assetKey: String): Boolean {
        val owned = user?.ownedItemIds ?: return false
        return storeItems.any { it.assetKey == assetKey && (it.owned || it.id in owned) }
    }

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        val savedBase = p.getString(KEY_API_BASE, null)?.takeIf { it.startsWith("https://") || it.startsWith("http://10.0.2.2") || it.startsWith("http://localhost") }
        if (savedBase != null) apiBaseUrl = savedBase
        token = p.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

        scope.launch {
            loadAdminStatus()
            if (token != null) {
                refreshSession()
            } else {
                refreshStorePublic()
            }
        }
    }

    fun updateServerUrl(newUrl: String): Result<Unit> {
        val trimmed = newUrl.trim().trimEnd('/')
        val valid = trimmed.startsWith("https://") ||
            trimmed.startsWith("http://localhost") ||
            trimmed.startsWith("http://127.0.0.1") ||
            trimmed.startsWith("http://10.0.2.2")
        if (!valid) {
            return Result.failure(IllegalArgumentException("Usa una URL segura https:// válida."))
        }
        apiBaseUrl = trimmed
        prefs?.edit()?.putString(KEY_API_BASE, trimmed)?.apply()
        scope.launch {
            loadAdminStatus()
            if (token != null) refreshSession() else refreshStorePublic()
        }
        return Result.success(Unit)
    }

    private fun saveToken(newToken: String?) {
        token = newToken
        prefs?.edit()?.apply {
            if (newToken.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, newToken)
            apply()
        }
    }

    suspend fun loadAdminStatus() {
        runCatching {
            withContext(Dispatchers.IO) { NexCutApi.adminStatus(apiBaseUrl) }
        }.onSuccess { status ->
            adminStatus = status
        }
    }

    suspend fun refreshStorePublic() {
        runCatching {
            withContext(Dispatchers.IO) { NexCutApi.storeItems(apiBaseUrl, token) }
        }.onSuccess { items ->
            storeItems = items
        }
    }

    suspend fun refreshSession() {
        val t = token ?: return
        runCatching {
            withContext(Dispatchers.IO) {
                val (u, r) = NexCutApi.me(apiBaseUrl, t)
                val items = runCatching { NexCutApi.storeItems(apiBaseUrl, t) }.getOrDefault(emptyList())
                val m = runCatching { NexCutApi.missions(apiBaseUrl, t) }.getOrDefault(emptyList())
                val tx = runCatching { NexCutApi.transactions(apiBaseUrl, t) }.getOrDefault(emptyList())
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
            if (err is ApiException && err.statusCode == 401) {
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
            val (tok, u) = withContext(Dispatchers.IO) {
                NexCutApi.register(apiBaseUrl, name, email, password, acceptedTerms)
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
            val (tok, u) = withContext(Dispatchers.IO) {
                NexCutApi.login(apiBaseUrl, email, password)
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
            val (tok, u) = withContext(Dispatchers.IO) {
                NexCutApi.adminSetup(apiBaseUrl, password)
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
        val base = apiBaseUrl
        saveToken(null)
        user = null
        rewards = null
        missions = emptyList()
        transactions = emptyList()
        trackedToolsThisProcess.clear()
        if (!tok.isNullOrBlank()) {
            scope.launch { NexCutApi.logout(base, tok) }
        }
        scope.launch { refreshStorePublic() }
    }

    suspend fun forgotPassword(email: String): Result<String> =
        runCatching { withContext(Dispatchers.IO) { NexCutApi.forgotPassword(apiBaseUrl, email) } }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<String> =
        runCatching { withContext(Dispatchers.IO) { NexCutApi.resetPassword(apiBaseUrl, email, code, newPassword) } }

    suspend fun claimDaily(): Result<DailyClaimResult> {
        val tok = token ?: return Result.failure(IllegalStateException("Inicia sesión para reclamar."))
        busy = true
        return runCatching {
            val res = withContext(Dispatchers.IO) { NexCutApi.claimDaily(apiBaseUrl, tok) }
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
            val updated = withContext(Dispatchers.IO) { NexCutApi.purchaseItem(apiBaseUrl, tok, item.id) }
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
            val (granted, newBal) = withContext(Dispatchers.IO) { NexCutApi.claimMission(apiBaseUrl, tok, mission.id) }
            user = user?.copy(balance = newBal)
            refreshTransactionsAndMissions()
            lastNotice = "+${formatNc(granted)} NC por misión completada"
            granted
        }.also { busy = false }
    }

    private suspend fun refreshTransactionsAndMissions() {
        val tok = token ?: return
        runCatching {
            val (m, tx) = withContext(Dispatchers.IO) {
                NexCutApi.missions(apiBaseUrl, tok) to NexCutApi.transactions(apiBaseUrl, tok)
            }
            missions = m
            transactions = tx
        }
    }

    /**
     * Fire-and-forget server-verified event tracker for real editor actions:
     * `project_created`, `video_exported`, `project_shared`, and `tool_used`.
     * Never blocks editing or playback.
     */
    fun trackAction(action: String, detail: String? = null, eventId: String? = null) {
        val tok = token ?: return
        if (action == "tool_used" && !detail.isNullOrBlank()) {
            if (!trackedToolsThisProcess.add(detail)) return
        }
        val base = apiBaseUrl
        scope.launch {
            runCatching { NexCutApi.trackEvent(base, tok, action, detail, eventId) }
                .onSuccess { res ->
                    user = user?.copy(balance = res.balance)
                    if (res.grantedNc > 0) {
                        lastNotice = "+${formatNc(res.grantedNc)} NC · ${res.label}"
                        refreshTransactionsAndMissions()
                    }
                }
        }
    }

    suspend fun refreshLedgerAndMissions() = refreshTransactionsAndMissions()
}
