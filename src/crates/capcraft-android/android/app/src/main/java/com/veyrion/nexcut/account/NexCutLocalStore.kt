package com.veyrion.nexcut.account

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Local exception for validation and authentication errors returned by [NexCutLocalStore]. */
class LocalAuthException(message: String, val statusCode: Int = 400) : Exception(message)

/**
 * Fully offline, on-device SQLite authentication store for the NEXCUT APK.
 * Uses salted PBKDF2WithHmacSHA256 password hashing, SHA-256 session tokens,
 * parameterized queries, and atomic transactions with zero network dependencies.
 */
class NexCutLocalStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val random = SecureRandom()

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        createAuthTables(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 4) {
            db.execSQL("PRAGMA foreign_keys=OFF")
            db.beginTransaction()
            try {
                // Drop all obsolete virtual currency, rewards, promo codes, store, and password reset tables.
                val obsoleteTables = listOf(
                    "password_resets",
                    "store_items",
                    "user_purchases",
                    "transactions",
                    "missions",
                    "user_mission_claims",
                    "user_events",
                    "tool_prices",
                    "tool_charges",
                    "code_reward_tiers",
                    "reward_codes",
                    "user_code_cooldowns",
                    "settings",
                )
                obsoleteTables.forEach { table ->
                    db.execSQL("DROP TABLE IF EXISTS $table")
                }

                // Rebuild users without obsolete balance/streak/role columns while preserving accounts and sessions.
                db.execSQL("ALTER TABLE users RENAME TO users_old")
                db.execSQL(
                    """
                    CREATE TABLE users (
                        id TEXT PRIMARY KEY,
                        name TEXT NOT NULL,
                        email TEXT NOT NULL UNIQUE,
                        password_hash TEXT NOT NULL,
                        accepted_terms_at TEXT NOT NULL,
                        created_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO users (id, name, email, password_hash, accepted_terms_at, created_at)
                    SELECT id, name, email, password_hash, accepted_terms_at, created_at
                    FROM users_old
                    WHERE password_hash IS NOT NULL AND length(password_hash) > 0
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE IF EXISTS users_old")

                // Ensure sessions table exists and remove orphaned rows if any legacy user had no password.
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sessions (
                        token_hash TEXT PRIMARY KEY,
                        user_id TEXT NOT NULL,
                        expires_at_ms INTEGER NOT NULL,
                        created_at TEXT NOT NULL,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("DELETE FROM sessions WHERE user_id NOT IN (SELECT id FROM users)")
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
                db.execSQL("PRAGMA foreign_keys=ON")
            }
        } else {
            createAuthTables(db)
        }
    }

    private fun createAuthTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS users (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                accepted_terms_at TEXT NOT NULL,
                created_at TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS sessions (
                token_hash TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                expires_at_ms INTEGER NOT NULL,
                created_at TEXT NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
    }

    fun register(
        nameRaw: String,
        emailRaw: String,
        password: String,
        acceptedTerms: Boolean,
    ): Pair<String, AccountUser> {
        val name = nameRaw.trim()
        val email = emailRaw.trim().lowercase(Locale.US)
        if (name.length < 2) {
            throw LocalAuthException("Introduce un nombre válido (mínimo 2 caracteres).", 400)
        }
        if (!EMAIL_REGEX.matches(email)) {
            throw LocalAuthException("Introduce un correo electrónico válido.", 400)
        }
        if (password.length < 8) {
            throw LocalAuthException("La contraseña debe tener al menos 8 caracteres.", 400)
        }
        if (!acceptedTerms) {
            throw LocalAuthException("Debes aceptar los términos y condiciones.", 400)
        }

        val db = writableDatabase
        val id = UUID.randomUUID().toString()
        val now = nowIso()
        val hash = hashPassword(password)

        db.beginTransaction()
        try {
            db.rawQuery("SELECT id FROM users WHERE email = ? LIMIT 1", arrayOf(email)).use { c ->
                if (c.moveToFirst()) {
                    throw LocalAuthException("Ya existe una cuenta con ese correo electrónico.", 409)
                }
            }
            val values = ContentValues().apply {
                put("id", id)
                put("name", name)
                put("email", email)
                put("password_hash", hash)
                put("accepted_terms_at", now)
                put("created_at", now)
            }
            db.insertOrThrow("users", null, values)
            val token = createSessionTx(db, id)
            db.setTransactionSuccessful()
            return token to AccountUser(
                id = id,
                name = name,
                email = email,
                acceptedTermsAt = now,
                createdAt = now,
            )
        } finally {
            db.endTransaction()
        }
    }

    fun login(emailRaw: String, password: String): Pair<String, AccountUser> {
        val email = emailRaw.trim().lowercase(Locale.US)
        if (email.isEmpty() || password.isEmpty()) {
            throw LocalAuthException("Completa tu correo y contraseña.", 400)
        }
        val db = writableDatabase
        db.rawQuery(
            "SELECT id, name, email, password_hash, accepted_terms_at, created_at FROM users WHERE email = ? LIMIT 1",
            arrayOf(email),
        ).use { c ->
            if (!c.moveToFirst()) {
                throw LocalAuthException("Correo o contraseña incorrectos.", 401)
            }
            val storedHash = c.getString(3)
            if (!verifyPassword(password, storedHash)) {
                throw LocalAuthException("Correo o contraseña incorrectos.", 401)
            }
            val user = AccountUser(
                id = c.getString(0),
                name = c.getString(1),
                email = c.getString(2),
                acceptedTermsAt = c.getString(4),
                createdAt = c.getString(5),
            )
            val token = createSessionTx(db, user.id)
            return token to user
        }
    }

    fun me(token: String): AccountUser {
        val db = readableDatabase
        return requireSessionUser(db, token)
    }

    fun logout(token: String) {
        if (token.isBlank()) return
        writableDatabase.delete("sessions", "token_hash = ?", arrayOf(sha256(token)))
    }

    private fun createSessionTx(db: SQLiteDatabase, userId: String): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        val rawToken = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val nowMs = System.currentTimeMillis()
        val expiresMs = nowMs + SESSION_TTL_MS
        val values = ContentValues().apply {
            put("token_hash", sha256(rawToken))
            put("user_id", userId)
            put("expires_at_ms", expiresMs)
            put("created_at", nowIso())
        }
        db.insertOrThrow("sessions", null, values)
        db.delete("sessions", "expires_at_ms < ?", arrayOf(nowMs.toString()))
        return rawToken
    }

    private fun requireSessionUser(db: SQLiteDatabase, token: String): AccountUser {
        if (token.isBlank()) throw LocalAuthException("Sesión no iniciada.", 401)
        val hash = sha256(token)
        val nowMs = System.currentTimeMillis()
        db.rawQuery(
            """
            SELECT u.id, u.name, u.email, u.accepted_terms_at, u.created_at, s.expires_at_ms
            FROM sessions s
            INNER JOIN users u ON u.id = s.user_id
            WHERE s.token_hash = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(hash),
        ).use { c ->
            if (!c.moveToFirst()) {
                throw LocalAuthException("Sesión inválida o cerrada.", 401)
            }
            val expires = c.getLong(5)
            if (expires < nowMs) {
                throw LocalAuthException("Tu sesión ha expirado. Inicia sesión nuevamente.", 401)
            }
            return c.toAccountUser()
        }
    }

    private fun Cursor.toAccountUser(): AccountUser = AccountUser(
        id = getString(0),
        name = getString(1),
        email = getString(2),
        acceptedTermsAt = getString(3),
        createdAt = getString(4),
    )

    private fun hashPassword(password: String): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val keyB64 = Base64.encodeToString(key, Base64.NO_WRAP)
        return listOf("pbkdf2", PBKDF2_ITERATIONS, saltB64, keyB64).joinToString("$")
    }

    private fun verifyPassword(password: String, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }.getOrNull() ?: return false
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, expected.size * 8)
        val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return MessageDigest.isEqual(actual, expected)
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    companion object {
        private const val DB_NAME = "nexcut_local.db"
        private const val DB_VERSION = 4
        private const val SESSION_TTL_MS = 180L * 24L * 60L * 60L * 1000L
        private const val PBKDF2_ITERATIONS = 120_000
        private const val PBKDF2_KEY_BITS = 256
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}
