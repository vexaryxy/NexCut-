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
 * Process-wide reactive controller for the user's NEXCUT account and persistent session.
 * Runs 100% locally on-device with zero external server links or network timeouts.
 */
object NexCutAuth {
    private const val PREFS_NAME = "nexcut_account_session"
    private const val KEY_TOKEN = "session_token"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var prefs: SharedPreferences? = null
    private var store: NexCutLocalStore? = null

    var ready by mutableStateOf(false)
        private set

    var token by mutableStateOf<String?>(null)
        private set

    var user by mutableStateOf<AccountUser?>(null)
        private set

    var lastError by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set

    val isSignedIn: Boolean get() = user != null && !token.isNullOrBlank()

    private fun requireStore(): NexCutLocalStore =
        store ?: throw LocalAuthException("Almacenamiento de cuentas aún no inicializado.", 500)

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
                if (savedToken != null) {
                    val meUser = runCatching { db.me(savedToken) }.getOrNull()
                    withContext(Dispatchers.Main) {
                        if (meUser != null) {
                            user = meUser
                        } else {
                            saveToken(null)
                            user = null
                        }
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

    suspend fun refreshSession() {
        val db = store ?: return
        val t = token ?: return
        runCatching { withContext(Dispatchers.IO) { db.me(t) } }
            .onSuccess { user = it }
            .onFailure { err ->
                if (err is LocalAuthException && err.statusCode == 401) {
                    saveToken(null)
                    user = null
                }
            }
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        acceptedTerms: Boolean,
    ): Result<AccountUser> {
        busy = true
        lastError = null
        return runCatching {
            val db = requireStore()
            val (tok, u) = withContext(Dispatchers.IO) {
                db.register(name, email, password, acceptedTerms)
            }
            saveToken(tok)
            user = u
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
            u
        }.onFailure { lastError = it.message ?: "No se pudo iniciar sesión." }
            .also { busy = false }
    }

    fun logout() {
        val tok = token
        val db = store
        saveToken(null)
        user = null
        if (!tok.isNullOrBlank() && db != null) {
            scope.launch { runCatching { db.logout(tok) } }
        }
    }
}
