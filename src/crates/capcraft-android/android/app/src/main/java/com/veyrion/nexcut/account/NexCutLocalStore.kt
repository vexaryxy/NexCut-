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
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Local exception for validation, auth, and balance errors returned by [NexCutLocalStore]. */
class LocalEconomyException(message: String, val statusCode: Int = 400) : Exception(message)

/**
 * Fully offline, on-device SQLite account & NEXCOINS engine for the NEXCUT APK.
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
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS settings (
                key TEXT PRIMARY KEY,
                value INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS users (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                password_hash TEXT,
                role TEXT NOT NULL DEFAULT 'user',
                balance INTEGER NOT NULL DEFAULT 0 CHECK (balance >= 0),
                streak_days INTEGER NOT NULL DEFAULT 0,
                longest_streak INTEGER NOT NULL DEFAULT 0,
                last_daily_claim_date TEXT,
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
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS password_resets (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                code_hash TEXT NOT NULL,
                expires_at_ms INTEGER NOT NULL,
                used INTEGER NOT NULL DEFAULT 0,
                created_at TEXT NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS store_items (
                id TEXT PRIMARY KEY,
                category TEXT NOT NULL,
                name TEXT NOT NULL,
                description TEXT NOT NULL,
                price INTEGER NOT NULL CHECK (price >= 0),
                is_active INTEGER NOT NULL DEFAULT 1,
                is_featured INTEGER NOT NULL DEFAULT 0,
                asset_key TEXT NOT NULL,
                created_at TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_purchases (
                user_id TEXT NOT NULL,
                item_id TEXT NOT NULL,
                price_paid INTEGER NOT NULL,
                purchased_at TEXT NOT NULL,
                PRIMARY KEY (user_id, item_id),
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                FOREIGN KEY (item_id) REFERENCES store_items(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS transactions (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                amount INTEGER NOT NULL,
                balance_after INTEGER NOT NULL,
                kind TEXT NOT NULL,
                description TEXT NOT NULL,
                created_at TEXT NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS missions (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                kind TEXT NOT NULL,
                action_key TEXT NOT NULL,
                reward_nc INTEGER NOT NULL CHECK (reward_nc >= 0),
                target_count INTEGER NOT NULL CHECK (target_count >= 1),
                is_active INTEGER NOT NULL DEFAULT 1,
                expires_at TEXT,
                created_at TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_mission_claims (
                user_id TEXT NOT NULL,
                mission_id TEXT NOT NULL,
                period_key TEXT NOT NULL,
                claimed_at TEXT NOT NULL,
                PRIMARY KEY (user_id, mission_id, period_key),
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                FOREIGN KEY (mission_id) REFERENCES missions(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_events (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                action_key TEXT NOT NULL,
                detail TEXT,
                event_id TEXT NOT NULL,
                event_date TEXT NOT NULL,
                created_at TEXT NOT NULL,
                UNIQUE (user_id, action_key, event_id),
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tool_prices (
                key TEXT PRIMARY KEY,
                category TEXT NOT NULL,
                label TEXT NOT NULL,
                price INTEGER NOT NULL CHECK (price >= 0)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tool_charges (
                user_id TEXT NOT NULL,
                charge_key TEXT NOT NULL,
                price_paid INTEGER NOT NULL,
                created_at TEXT NOT NULL,
                PRIMARY KEY (user_id, charge_key),
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS code_reward_tiers (
                id TEXT PRIMARY KEY,
                label TEXT NOT NULL,
                amount_nc INTEGER NOT NULL CHECK (amount_nc >= 1),
                weight INTEGER NOT NULL CHECK (weight >= 0),
                is_special INTEGER NOT NULL DEFAULT 0,
                admin_only INTEGER NOT NULL DEFAULT 0,
                is_active INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reward_codes (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                code TEXT NOT NULL UNIQUE,
                code_hash TEXT NOT NULL UNIQUE,
                is_special INTEGER NOT NULL DEFAULT 0,
                reward_nc INTEGER NOT NULL CHECK (reward_nc >= 1),
                status TEXT NOT NULL DEFAULT 'generated',
                created_at TEXT NOT NULL,
                redeemed_at TEXT,
                cooldown_days INTEGER,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_code_cooldowns (
                user_id TEXT PRIMARY KEY,
                cooldown_until_ms INTEGER NOT NULL,
                cooldown_days INTEGER NOT NULL,
                last_redeemed_at TEXT NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    private fun seedInitialData(db: SQLiteDatabase) {
        val now = nowIso()

        val defaultSettings = mapOf(
            "daily_reward_nc" to 2500,
            "streak_7_bonus_nc" to 5000,
            "streak_15_bonus_nc" to 12000,
            "streak_30_bonus_nc" to 30000,
            "reward_new_project_nc" to 150,
            "reward_export_video_nc" to 400,
            "reward_first_tool_nc" to 100,
            "reward_share_project_nc" to 300,
            "daily_cap_project" to 5,
            "daily_cap_export" to 5,
            "daily_cap_share" to 5,
            "code_normal_chance_pct" to 90,
            "code_normal_reward_nc" to 5000,
            "code_admin_min_nc" to 10000,
            "code_cooldown_min_days" to 1,
            "code_cooldown_max_days" to 10,
        )
        defaultSettings.forEach { (k, v) ->
            val cv = ContentValues().apply {
                put("key", k)
                put("value", v)
            }
            db.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }

        val codeTiers = listOf(
            CodeRewardTier("tier_10k", "Bono mayor 10.000 NC", 10_000L, 50, isSpecial = false, adminOnly = false, isActive = true),
            CodeRewardTier("tier_15k", "Especial 15.000 NC", 15_000L, 25, isSpecial = true, adminOnly = false, isActive = true),
            CodeRewardTier("tier_20k", "Especial 20.000 NC", 20_000L, 15, isSpecial = true, adminOnly = false, isActive = true),
            CodeRewardTier("tier_30k", "Especial 30.000 NC", 30_000L, 7, isSpecial = true, adminOnly = false, isActive = true),
            CodeRewardTier("tier_50k", "Especial 50.000 NC", 50_000L, 3, isSpecial = true, adminOnly = false, isActive = true),
            CodeRewardTier("admin_75k", "Especial Admin 75.000 NC", 75_000L, 5, isSpecial = true, adminOnly = true, isActive = true),
            CodeRewardTier("admin_100k", "Especial Admin 100.000 NC", 100_000L, 2, isSpecial = true, adminOnly = true, isActive = true),
        )
        codeTiers.forEach { t ->
            val cv = ContentValues().apply {
                put("id", t.id)
                put("label", t.label)
                put("amount_nc", t.amountNc)
                put("weight", t.weight)
                put("is_special", if (t.isSpecial) 1 else 0)
                put("admin_only", if (t.adminOnly) 1 else 0)
                put("is_active", if (t.isActive) 1 else 0)
            }
            db.insertWithOnConflict("code_reward_tiers", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }

        // Official admin account record created with NULL password_hash (configured once via first-run setup).
        val adminCv = ContentValues().apply {
            put("id", "admin_nexcut")
            put("name", ADMIN_NAME)
            put("email", ADMIN_EMAIL)
            putNull("password_hash")
            put("role", "admin")
            put("balance", 0L)
            put("streak_days", 0)
            put("longest_streak", 0)
            put("accepted_terms_at", now)
            put("created_at", now)
        }
        db.insertWithOnConflict("users", null, adminCv, SQLiteDatabase.CONFLICT_IGNORE)

        val storeSeeds = listOf(
            StoreSeed("fx_cyber_glow", "effects", "Brillo Ciber Neón", "Halo cian cinematográfico para clips nocturnos.", 1800, true, "fx:cyber_glow"),
            StoreSeed("fx_retro_vhs", "effects", "Filtro VHS 90s", "Textura analógica suave con aberración cromática.", 1500, false, "fx:retro_vhs"),
            StoreSeed("fx_cinema_lut", "effects", "LUT Cine Frío", "Gradación profesional de tonos azules y piel natural.", 2200, true, "fx:cinema_lut"),
            StoreSeed("tr_flash_cut", "transitions", "Transición Flash Blanco", "Destello limpio sincronizado al corte.", 1200, false, "tr:flash_cut"),
            StoreSeed("tr_whip_zoom", "transitions", "Zoom Rápido Pro", "Movimiento dinámico de entrada y salida.", 1600, true, "tr:whip_zoom"),
            StoreSeed("tr_glitch_slice", "transitions", "Corte Glitch", "Desplazamiento digital corto entre escenas.", 1900, false, "tr:glitch_slice"),
            StoreSeed("tpl_reel_beat", "templates", "Plantilla Reel Ritmo", "Secuencia vertical lista para cortes al beat.", 2800, true, "tpl:reel_beat"),
            StoreSeed("tpl_vlog_clean", "templates", "Plantilla Vlog Limpio", "Intro minimalista, títulos y cierre listos.", 2400, false, "tpl:vlog_clean"),
            StoreSeed("font_display_pro", "fonts", "Fuente Titular Urbano", "Tipografía pesada ideal para subtítulos virales.", 1100, false, "font:display_pro"),
            StoreSeed("font_neon_script", "fonts", "Estilo Texto Neón", "Trazos luminosos con sombra personalizable.", 1400, true, "font:neon_script"),
            StoreSeed("anim_bounce_in", "animations", "Entrada Rebote Suave", "Animación elástica para textos y stickers.", 1300, false, "anim:bounce_in"),
            StoreSeed("anim_wave_glow", "animations", "Pulso Luminoso", "Ciclo sutil de brillo para títulos y capas.", 1500, false, "anim:wave_glow"),
            StoreSeed("stk_arrow_pack", "stickers", "Stickers Flechas Pro", "24 flechas y marcadores animados minimalistas.", 1000, false, "stk:arrow_pack"),
            StoreSeed("stk_winter_pack", "stickers", "Stickers Invierno", "Copos, destellos y adornos oscuros elegantes.", 1400, true, "stk:winter_pack"),
            StoreSeed("pack_creator_kit", "packs", "Paquete Creador Total", "Colección combinada de filtros, fuentes y transiciones.", 4500, true, "pack:creator_kit"),
            StoreSeed("pack_music_fx", "packs", "Paquete Edición Musical", "Cortes rápidos, flashes y destellos rítmicos.", 3600, false, "pack:music_fx"),
            StoreSeed("tool_auto_grade", "premium_tools", "Colorimetría Avanzada", "Perfiles extendidos de color y curvas finas.", 5500, true, "tool:auto_grade"),
            StoreSeed("tool_voice_studio", "premium_tools", "Estudio de Voz Pro", "Perfiles extra de claridad y presencia vocal.", 4800, false, "tool:voice_studio"),
            StoreSeed("extra_badge_gold", "extras", "Insignia Creador Oro", "Distintivo visual exclusivo para tu perfil NEXCUT.", 2000, false, "extra:badge_gold"),
            StoreSeed("extra_outro_dark", "extras", "Cierre Oscuro Premium", "Tarjeta final minimalista sin distracciones.", 1700, false, "extra:outro_dark"),
        )
        storeSeeds.forEach { s ->
            val cv = ContentValues().apply {
                put("id", s.id)
                put("category", s.category)
                put("name", s.name)
                put("description", s.description)
                put("price", s.price)
                put("is_active", 1)
                put("is_featured", if (s.featured) 1 else 0)
                put("asset_key", s.assetKey)
                put("created_at", now)
            }
            db.insertWithOnConflict("store_items", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }

        val missionSeeds = listOf(
            MissionSeed("daily_project", "Crea un proyecto nuevo", "Abre un proyecto nuevo en el editor hoy.", "daily", "project_created", 300, 1),
            MissionSeed("daily_export", "Exporta un vídeo", "Completa una exportación de vídeo o GIF hoy.", "daily", "video_exported", 600, 1),
            MissionSeed("daily_tool", "Explora una herramienta", "Abre una herramienta distinta del editor.", "daily", "tool_used", 250, 1),
            MissionSeed("weekly_3_projects", "Desafío semanal: 3 proyectos", "Crea 3 proyectos durante esta semana.", "weekly", "project_created", 1200, 3),
            MissionSeed("weekly_3_exports", "Desafío semanal: 3 vídeos", "Exporta 3 vídeos o GIFs esta semana.", "weekly", "video_exported", 1800, 3),
            MissionSeed("event_creator", "Evento de temporada", "Exporta y comparte una creación oficial.", "event", "project_shared", 1500, 1),
            MissionSeed("ach_first_project", "Logro: Primer paso", "Crea tu primer proyecto en NEXCUT.", "achievement", "project_created", 500, 1),
            MissionSeed("ach_first_export", "Logro: Primera entrega", "Exporta tu primer vídeo con NEXCUT.", "achievement", "video_exported", 1000, 1),
            MissionSeed("ach_5_tools", "Logro: Editor versátil", "Prueba 5 herramientas diferentes del editor.", "achievement", "tool_used", 1200, 5),
        )
        missionSeeds.forEach { m ->
            val cv = ContentValues().apply {
                put("id", m.id)
                put("title", m.title)
                put("description", m.description)
                put("kind", m.kind)
                put("action_key", m.actionKey)
                put("reward_nc", m.rewardNc)
                put("target_count", m.targetCount)
                put("is_active", 1)
                put("created_at", now)
            }
            db.insertWithOnConflict("missions", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }

        val priceSeeds = listOf(
            // Home tools & submenus
            ToolPrice("tool:autocut", "home", "AutoCut", 50),
            ToolPrice("tool:retouch", "home", "Retocar", 30),
            ToolPrice("tool:phototools", "home", "Herramientas de foto", 10),
            ToolPrice("tool:camera", "home", "Grabar vídeo", 15),
            ToolPrice("tool:enhance", "home", "Automejora", 50),
            ToolPrice("tool:cover", "home", "Portada", 15),
            ToolPrice("tool:captions", "home", "Subtítulos", 50),
            ToolPrice("tool:removebg", "home", "Quitar fondo", 100),
            ToolPrice("tool:speed", "home", "Velocidad", 15),
            ToolPrice("tool:audiotools", "home", "Herramientas de audio", 10),
            ToolPrice("tool:collage", "home", "Collage", 30),
            ToolPrice("tool:lighting", "home", "Luz inteligente", 30),
            ToolPrice("tool:framecapture", "home", "Capturar fotograma", 15),
            ToolPrice("tool:enhancevoice", "home", "Mejorar voz", 30),
            // Editor dock tools
            ToolPrice("tool:edit", "editor", "Editar clip", 5),
            ToolPrice("tool:audio", "editor", "Audio", 10),
            ToolPrice("tool:text", "editor", "Texto", 10),
            ToolPrice("tool:effects", "editor", "Efectos", 20),
            ToolPrice("tool:overlay", "editor", "Superponer", 15),
            ToolPrice("tool:filters", "editor", "Filtros", 15),
            ToolPrice("tool:adjust", "editor", "Ajustar", 15),
            ToolPrice("tool:stickers", "editor", "Stickers", 10),
            ToolPrice("tool:transcript", "editor", "Transcribir", 50),
            ToolPrice("tool:ratio", "editor", "Proporción", 10),
            ToolPrice("tool:background", "editor", "Fondo", 15),
            ToolPrice("tool:extracted", "editor", "Extraer audio", 20),
            ToolPrice("tool:sounds", "editor", "Sonidos", 10),
            ToolPrice("tool:soundfx", "editor", "Efectos de sonido", 15),
            ToolPrice("tool:voiceover", "editor", "Grabar voz", 20),
            ToolPrice("tool:texttoaudio", "editor", "Texto a voz", 30),
            ToolPrice("tool:autocaptions", "editor", "Subtítulos automáticos", 50),
            ToolPrice("tool:draw", "editor", "Dibujar", 15),
            ToolPrice("tool:texttemplate", "editor", "Plantillas de texto", 30),
            ToolPrice("tool:autolyrics", "editor", "Letras automáticas", 50),
            ToolPrice("tool:addoverlay", "editor", "Añadir capa", 15),
            ToolPrice("tool:filterlayer", "editor", "Capa de filtros", 20),
            ToolPrice("tool:adjustlayer", "editor", "Capa de ajustes", 20),
            ToolPrice("tool:videoeffects", "editor", "Efectos de vídeo", 30),
            ToolPrice("tool:bodyeffects", "editor", "Efectos de cuerpo", 50),
            ToolPrice("tool:bgcolor", "editor", "Color de fondo", 10),
            ToolPrice("tool:bgimage", "editor", "Imagen de fondo", 15),
            ToolPrice("tool:bgblur", "editor", "Desenfoque de fondo", 20),
            ToolPrice("tool:entercaptions", "editor", "Escribir subtítulos", 15),
            ToolPrice("tool:captiontemplates", "editor", "Plantillas de subtítulos", 30),
            ToolPrice("tool:importcaptions", "editor", "Importar subtítulos", 10),
            ToolPrice("tool:exportcaptions", "editor", "Exportar subtítulos", 15),
            ToolPrice("tool:normal", "editor", "Velocidad normal", 10),
            ToolPrice("tool:curve", "editor", "Curva de velocidad", 30),
            ToolPrice("tool:rotate", "editor", "Rotar", 5),
            ToolPrice("tool:mirror", "editor", "Espejo", 5),
            ToolPrice("tool:advanced", "editor", "Avanzado", 30),
            ToolPrice("tool:autoremove", "editor", "Eliminación automática", 100),
            ToolPrice("tool:customremove", "editor", "Eliminación personalizada", 100),
            ToolPrice("tool:chroma", "editor", "Croma", 50),
            ToolPrice("tool:changebg", "editor", "Cambiar fondo", 50),
            ToolPrice("tool:split", "editor", "Dividir", 5),
            ToolPrice("tool:duplicate", "editor", "Duplicar", 5),
            ToolPrice("tool:delete", "editor", "Eliminar", 5),
            ToolPrice("tool:graphs", "editor", "Gráficas", 30),
            ToolPrice("tool:layer", "editor", "Capas", 10),
            ToolPrice("tool:animation", "editor", "Animación", 20),
            ToolPrice("tool:multiselect", "editor", "Selección múltiple", 10),
            ToolPrice("tool:basic", "editor", "Básico", 10),
            ToolPrice("tool:tracking", "editor", "Rastreo", 50),
            ToolPrice("tool:style", "editor", "Estilo", 15),
            ToolPrice("tool:editcaptions", "editor", "Editar subtítulos", 15),
            ToolPrice("tool:tts", "editor", "Texto a voz", 30),
            ToolPrice("tool:volume", "editor", "Volumen", 5),
            ToolPrice("tool:blend", "editor", "Fusión", 20),
            ToolPrice("tool:beats", "editor", "Ritmo", 20),
            ToolPrice("tool:crop", "editor", "Recortar", 10),
            ToolPrice("tool:replace", "editor", "Reemplazar", 10),
            ToolPrice("tool:tooverlay", "editor", "Mover a capa", 10),
            ToolPrice("tool:tomain", "editor", "Mover a principal", 10),
            ToolPrice("tool:enhancequality", "editor", "Mejorar calidad", 100),
            ToolPrice("tool:relight", "editor", "Reiluminar", 50),
            ToolPrice("tool:opacity", "editor", "Opacidad", 10),
            ToolPrice("tool:motionblur", "editor", "Desenfoque de movimiento", 50),
            ToolPrice("tool:transform", "editor", "Transformar", 10),
            ToolPrice("tool:autoreframe", "editor", "Reencuadre automático", 50),
            ToolPrice("tool:stabilize", "editor", "Estabilizar", 50),
            ToolPrice("tool:cameratracking", "editor", "Rastreo de cámara", 100),
            ToolPrice("tool:recover", "editor", "Recuperar audio", 10),
            ToolPrice("tool:extract", "editor", "Extraer audio", 20),
            ToolPrice("tool:isolate", "editor", "Aislar voz", 100),
            ToolPrice("tool:noise", "editor", "Reducir ruido", 30),
            ToolPrice("tool:voice", "editor", "Efectos de voz", 30),
            ToolPrice("tool:freeze", "editor", "Congelar fotograma", 15),
            ToolPrice("tool:reverse", "editor", "Invertir", 30),
            ToolPrice("tool:mask", "editor", "Máscara", 30),
            ToolPrice("tool:record", "editor", "Grabar voz", 20),
            ToolPrice("tool:fade", "editor", "Fundido", 10),
            ToolPrice("tool:lasting", "editor", "Durar todo el vídeo", 5),
            ToolPrice("tool:texteffects", "editor", "Efectos de texto", 20),
            ToolPrice("tool:autosplit", "editor", "Autodividir texto", 20),
            ToolPrice("tool:object", "editor", "Objeto de efecto", 15),
            ToolPrice("tool:addtext", "editor", "Añadir texto", 10),
            ToolPrice("tool:unlink", "editor", "Desenlazar / Enlazar", 5),
            // Modifications & Resources
            ToolPrice("mod:filter", "mod", "Aplicar filtro", 15),
            ToolPrice("mod:effect", "mod", "Aplicar efecto", 20),
            ToolPrice("mod:audio_fx", "mod", "Aplicar efecto de voz", 30),
            ToolPrice("mod:transition", "mod", "Aplicar transición", 20),
            ToolPrice("mod:animation", "mod", "Aplicar animación", 20),
            ToolPrice("mod:font", "mod", "Aplicar fuente", 10),
            ToolPrice("mod:text_style", "mod", "Estilo o look de texto", 15),
            ToolPrice("mod:sticker", "mod", "Añadir sticker", 10),
            ToolPrice("mod:sound", "mod", "Usar sonido", 15),
            ToolPrice("mod:soundfx", "mod", "Usar efecto de sonido", 15),
            ToolPrice("mod:adjust", "mod", "Ajustes de color", 15),
            ToolPrice("mod:preset", "mod", "Aplicar ajuste predefinido", 20),
            ToolPrice("mod:template", "mod", "Usar plantilla", 30),
            ToolPrice("mod:bg", "mod", "Cambiar fondo", 20),
            ToolPrice("mod:cleaner", "mod", "Limpieza de audio", 30),
            // Exports & Share
            ToolPrice("export:video_480", "export", "Exportar vídeo 480p", 15),
            ToolPrice("export:video_720", "export", "Exportar vídeo 720p", 30),
            ToolPrice("export:video_1080", "export", "Exportar vídeo 1080p", 50),
            ToolPrice("export:video_1440", "export", "Exportar vídeo 2K", 100),
            ToolPrice("export:video_2160", "export", "Exportar vídeo 4K", 100),
            ToolPrice("export:gif", "export", "Exportar GIF", 20),
            ToolPrice("export:photo", "export", "Guardar foto", 10),
            ToolPrice("export:share", "export", "Compartir exportación", 5),
        )
        priceSeeds.forEach { tp ->
            val cv = ContentValues().apply {
                put("key", tp.key)
                put("category", tp.category)
                put("label", tp.label)
                put("price", tp.price)
            }
            db.insertWithOnConflict("tool_prices", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    // ── Public Auth & Account API ──

    fun adminStatus(): AdminStatus {
        val db = readableDatabase
        db.rawQuery("SELECT password_hash FROM users WHERE email = ? LIMIT 1", arrayOf(ADMIN_EMAIL)).use { c ->
            val configured = c.moveToFirst() && !c.isNull(0) && c.getString(0).isNotBlank()
            return AdminStatus(email = ADMIN_EMAIL, configured = configured, envOverride = false)
        }
    }

    fun setupAdmin(password: String): Pair<String, AccountUser> {
        if (password.length < 8) throw LocalEconomyException("La contraseña debe tener al menos 8 caracteres.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            val adminId = db.rawQuery(
                "SELECT id, password_hash FROM users WHERE email = ? LIMIT 1",
                arrayOf(ADMIN_EMAIL),
            ).use { c ->
                if (!c.moveToFirst()) throw LocalEconomyException("Cuenta de administrador no disponible.", 404)
                if (!c.isNull(1) && c.getString(1).isNotBlank()) {
                    throw LocalEconomyException("La contraseña inicial de administrador ya fue configurada.", 409)
                }
                c.getString(0)
            }
            val cv = ContentValues().apply {
                put("password_hash", hashPassword(password))
                put("role", "admin")
                put("name", ADMIN_NAME)
            }
            db.update("users", cv, "id = ?", arrayOf(adminId))
            val token = createSessionLocked(db, adminId)
            val user = loadUserLocked(db, adminId)
            db.setTransactionSuccessful()
            return token to user
        } finally {
            db.endTransaction()
        }
    }

    fun register(name: String, email: String, password: String, acceptedTerms: Boolean): Pair<String, AccountUser> {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanName.length < 2) throw LocalEconomyException("Introduce tu nombre (mínimo 2 caracteres).")
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".") || cleanEmail.length < 5) {
            throw LocalEconomyException("Introduce un correo electrónico válido.")
        }
        if (password.length < 8) throw LocalEconomyException("La contraseña debe tener al menos 8 caracteres.")
        if (!acceptedTerms) throw LocalEconomyException("Debes aceptar los términos y condiciones.")
        if (cleanEmail == ADMIN_EMAIL) {
            throw LocalEconomyException("Este correo está reservado para la cuenta de administrador.", 403)
        }

        val db = writableDatabase
        db.beginTransaction()
        try {
            db.rawQuery("SELECT id FROM users WHERE email = ? LIMIT 1", arrayOf(cleanEmail)).use { c ->
                if (c.moveToFirst()) throw LocalEconomyException("Ya existe una cuenta registrada con ese correo.", 409)
            }
            val id = "usr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val now = nowIso()
            val cv = ContentValues().apply {
                put("id", id)
                put("name", cleanName.take(60))
                put("email", cleanEmail)
                put("password_hash", hashPassword(password))
                put("role", "user")
                put("balance", 0L)
                put("streak_days", 0)
                put("longest_streak", 0)
                put("accepted_terms_at", now)
                put("created_at", now)
            }
            db.insertOrThrow("users", null, cv)
            val token = createSessionLocked(db, id)
            val user = loadUserLocked(db, id)
            db.setTransactionSuccessful()
            return token to user
        } finally {
            db.endTransaction()
        }
    }

    fun login(email: String, password: String): Pair<String, AccountUser> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || password.isBlank()) {
            throw LocalEconomyException("Completa tu correo y contraseña.")
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val row = db.rawQuery(
                "SELECT id, password_hash FROM users WHERE email = ? LIMIT 1",
                arrayOf(cleanEmail),
            ).use { c ->
                if (!c.moveToFirst()) throw LocalEconomyException("Correo o contraseña incorrectos.", 401)
                c.getString(0) to (if (c.isNull(1)) null else c.getString(1))
            }
            val (userId, storedHash) = row
            if (storedHash.isNullOrBlank()) {
                if (cleanEmail == ADMIN_EMAIL) {
                    throw LocalEconomyException("Configura primero la contraseña inicial del administrador.", 403)
                }
                throw LocalEconomyException("Correo o contraseña incorrectos.", 401)
            }
            if (!verifyPassword(password, storedHash)) {
                throw LocalEconomyException("Correo o contraseña incorrectos.", 401)
            }
            val token = createSessionLocked(db, userId)
            val user = loadUserLocked(db, userId)
            db.setTransactionSuccessful()
            return token to user
        } finally {
            db.endTransaction()
        }
    }

    fun logout(token: String) {
        if (token.isBlank()) return
        writableDatabase.delete("sessions", "token_hash = ?", arrayOf(sha256Hex(token)))
    }

    fun me(token: String): Pair<AccountUser, RewardsStatus> {
        val db = readableDatabase
        val userId = requireUserId(db, token)
        val user = loadUserLocked(db, userId)
        val rewards = buildRewardsStatusLocked(db, user)
        return user to rewards
    }

    fun forgotPassword(email: String): String {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (!cleanEmail.contains("@")) throw LocalEconomyException("Introduce un correo electrónico válido.")
        // Do not leak whether an account exists or expose reset codes directly without admin verification.
        return "Si el correo está registrado, solicita un código temporal de 6 dígitos al administrador desde el Panel Admin."
    }

    fun resetPassword(email: String, code: String, newPassword: String): String {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanCode = code.trim()
        if (!cleanEmail.contains("@")) throw LocalEconomyException("Introduce un correo electrónico válido.")
        if (cleanCode.length != 6 || !cleanCode.all(Char::isDigit)) {
            throw LocalEconomyException("El código debe tener 6 dígitos.")
        }
        if (newPassword.length < 8) {
            throw LocalEconomyException("La nueva contraseña debe tener al menos 8 caracteres.")
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userId = db.rawQuery("SELECT id FROM users WHERE email = ? LIMIT 1", arrayOf(cleanEmail)).use { c ->
                if (!c.moveToFirst()) throw LocalEconomyException("Código inválido o expirado.", 400)
                c.getString(0)
            }
            val codeHash = sha256Hex(cleanCode)
            val nowMs = System.currentTimeMillis()
            val resetId = db.rawQuery(
                """
                SELECT id FROM password_resets
                WHERE user_id = ? AND code_hash = ? AND used = 0 AND expires_at_ms > ?
                ORDER BY created_at DESC LIMIT 1
                """.trimIndent(),
                arrayOf(userId, codeHash, nowMs.toString()),
            ).use { c ->
                if (!c.moveToFirst()) throw LocalEconomyException("Código inválido o expirado.", 400)
                c.getString(0)
            }
            db.update("password_resets", ContentValues().apply { put("used", 1) }, "id = ?", arrayOf(resetId))
            db.update(
                "users",
                ContentValues().apply { put("password_hash", hashPassword(newPassword)) },
                "id = ?",
                arrayOf(userId),
            )
            // Invalidate old sessions for security after password reset.
            db.delete("sessions", "user_id = ?", arrayOf(userId))
            db.setTransactionSuccessful()
            return "Contraseña actualizada. Inicia sesión con tu nueva clave."
        } finally {
            db.endTransaction()
        }
    }

    // ── Daily Rewards & Streak ──

    fun claimDaily(token: String): DailyClaimResult {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userId = requireUserId(db, token)
            val current = loadUserLocked(db, userId)
            val today = todayUtc()
            if (current.lastDailyClaimDate == today) {
                throw LocalEconomyException("Ya reclamaste la recompensa diaria de hoy. Vuelve mañana.", 409)
            }
            val settings = loadSettingsLocked(db)
            val dailyBase = (settings["daily_reward_nc"] ?: 2500).toLong()
            val yesterday = yesterdayUtc()
            val newStreak = if (current.lastDailyClaimDate == yesterday) current.streakDays + 1 else 1
            val longest = maxOf(current.longestStreak, newStreak)
            val bonus = milestoneBonus(newStreak, settings)
            val totalGranted = dailyBase + bonus

            val newBalance = adjustBalanceLocked(
                db = db,
                userId = userId,
                delta = totalGranted,
                kind = "daily_reward",
                description = if (bonus > 0) {
                    "Recompensa diaria + bono de racha ($newStreak días)"
                } else {
                    "Recompensa diaria (día $newStreak)"
                },
            )
            val cv = ContentValues().apply {
                put("streak_days", newStreak)
                put("longest_streak", longest)
                put("last_daily_claim_date", today)
            }
            db.update("users", cv, "id = ?", arrayOf(userId))
            val updatedUser = loadUserLocked(db, userId)
            val rewards = buildRewardsStatusLocked(db, updatedUser)
            db.setTransactionSuccessful()
            return DailyClaimResult(
                grantedNc = dailyBase,
                bonusNc = bonus,
                totalGrantedNc = totalGranted,
                streakDays = newStreak,
                balance = newBalance,
                rewards = rewards,
                user = updatedUser,
            )
        } finally {
            db.endTransaction()
        }
    }

    // ── Direct Tool & Modification Pricing / Charging ──

    fun toolPrices(): List<ToolPrice> {
        val db = readableDatabase
        val list = mutableListOf<ToolPrice>()
        db.rawQuery(
            "SELECT key, category, label, price FROM tool_prices ORDER BY category ASC, label ASC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(ToolPrice(c.getString(0), c.getString(1), c.getString(2), c.getInt(3)))
            }
        }
        return list
    }

    fun chargedKeys(token: String?): Set<String> {
        if (token.isNullOrBlank()) return emptySet()
        val db = readableDatabase
        val uid = findUserIdOrNull(db, token) ?: return emptySet()
        val set = mutableSetOf<String>()
        db.rawQuery(
            "SELECT charge_key FROM tool_charges WHERE user_id = ?",
            arrayOf(uid),
        ).use { c ->
            while (c.moveToNext()) set.add(c.getString(0))
        }
        return set
    }

    fun chargeTool(token: String, priceKey: String, chargeKey: String, label: String): ChargeResult {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userId = requireUserId(db, token)
            val alreadyPaid = db.rawQuery(
                "SELECT 1 FROM tool_charges WHERE user_id = ? AND charge_key = ? LIMIT 1",
                arrayOf(userId, chargeKey),
            ).use { it.moveToFirst() }
            if (alreadyPaid) {
                val bal = currentBalanceLocked(db, userId)
                db.setTransactionSuccessful()
                return ChargeResult(chargedNc = 0L, balance = bal, alreadyPaid = true, label = label)
            }

            val priceRow = db.rawQuery(
                "SELECT price, label FROM tool_prices WHERE key = ? LIMIT 1",
                arrayOf(priceKey),
            ).use { c ->
                if (c.moveToFirst()) c.getInt(0) to c.getString(1) else null
            }
            val price = (priceRow?.first ?: 10).coerceAtLeast(0).toLong()
            val cleanLabel = label.trim().ifBlank { priceRow?.second ?: priceKey }.take(120)
            val bal = currentBalanceLocked(db, userId)
            if (price > 0L && bal < price) {
                throw LocalEconomyException(
                    "NEXCOINS insuficientes. Necesitas ${formatNc(price)} NC (tienes ${formatNc(bal)} NC).",
                    402,
                )
            }
            val nextBal = if (price > 0L) {
                adjustBalanceLocked(
                    db = db,
                    userId = userId,
                    delta = -price,
                    kind = "tool_charge",
                    description = cleanLabel,
                )
            } else bal
            val cv = ContentValues().apply {
                put("user_id", userId)
                put("charge_key", chargeKey.take(200))
                put("price_paid", price)
                put("created_at", nowIso())
            }
            db.insertWithOnConflict("tool_charges", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
            db.setTransactionSuccessful()
            return ChargeResult(chargedNc = price, balance = nextBal, alreadyPaid = false, label = cleanLabel)
        } finally {
            db.endTransaction()
        }
    }

    // ── Missions & Event Tracking ──

    fun missions(token: String): List<MissionItem> {
        val db = readableDatabase
        val userId = requireUserId(db, token)
        return loadMissionsLocked(db, userId)
    }

    fun claimMission(token: String, missionId: String): Pair<Long, Long> {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userId = requireUserId(db, token)
            val m = db.rawQuery(
                """
                SELECT id, title, kind, action_key, reward_nc, target_count, is_active
                FROM missions WHERE id = ? LIMIT 1
                """.trimIndent(),
                arrayOf(missionId),
            ).use { c ->
                if (!c.moveToFirst() || c.getInt(6) != 1) {
                    throw LocalEconomyException("La misión no está disponible.", 404)
                }
                MissionRow(
                    id = c.getString(0),
                    title = c.getString(1),
                    kind = c.getString(2),
                    actionKey = c.getString(3),
                    rewardNc = c.getLong(4),
                    targetCount = c.getInt(5),
                )
            }
            val periodKey = periodKeyFor(m.kind)
            db.rawQuery(
                "SELECT 1 FROM user_mission_claims WHERE user_id = ? AND mission_id = ? AND period_key = ? LIMIT 1",
                arrayOf(userId, m.id, periodKey),
            ).use { c ->
                if (c.moveToFirst()) throw LocalEconomyException("Ya reclamaste esta recompensa.", 409)
            }
            val progress = missionProgressLocked(db, userId, m.actionKey, m.kind)
            if (progress < m.targetCount) {
                throw LocalEconomyException("Aún no completaste el objetivo (${progress}/${m.targetCount}).")
            }
            val cv = ContentValues().apply {
                put("user_id", userId)
                put("mission_id", m.id)
                put("period_key", periodKey)
                put("claimed_at", nowIso())
            }
            db.insertOrThrow("user_mission_claims", null, cv)
            val newBal = adjustBalanceLocked(
                db = db,
                userId = userId,
                delta = m.rewardNc,
                kind = "mission",
                description = "Misión: ${m.title}",
            )
            db.setTransactionSuccessful()
            return m.rewardNc to newBal
        } finally {
            db.endTransaction()
        }
    }

    fun trackEvent(token: String, action: String, detail: String?, eventId: String?): TrackResult {
        val allowed = setOf("project_created", "video_exported", "project_shared", "tool_used")
        if (action !in allowed) throw LocalEconomyException("Acción no válida.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userId = requireUserId(db, token)
            val today = todayUtc()
            val normalizedDetail = detail?.trim()?.take(160).orEmpty()
            val dedupeId = when {
                action == "tool_used" && normalizedDetail.isNotBlank() -> normalizedDetail
                !eventId.isNullOrBlank() -> eventId.trim().take(160)
                else -> UUID.randomUUID().toString()
            }
            val alreadyExists = db.rawQuery(
                "SELECT 1 FROM user_events WHERE user_id = ? AND action_key = ? AND event_id = ? LIMIT 1",
                arrayOf(userId, action, dedupeId),
            ).use { it.moveToFirst() }
            if (alreadyExists) {
                val bal = currentBalanceLocked(db, userId)
                db.setTransactionSuccessful()
                return TrackResult(0L, bal, "")
            }

            val cv = ContentValues().apply {
                put("id", "ev_${UUID.randomUUID().toString().replace("-", "").take(16)}")
                put("user_id", userId)
                put("action_key", action)
                put("detail", normalizedDetail)
                put("event_id", dedupeId)
                put("event_date", today)
                put("created_at", nowIso())
            }
            db.insertOrThrow("user_events", null, cv)

            val settings = loadSettingsLocked(db)
            val todayCount = countEventsTodayLocked(db, userId, action, today)
            val (grant, label) = when (action) {
                "project_created" -> {
                    val cap = settings["daily_cap_project"] ?: 5
                    if (todayCount <= cap) (settings["reward_new_project_nc"] ?: 150).toLong() to "Nuevo proyecto"
                    else 0L to ""
                }
                "video_exported" -> {
                    val cap = settings["daily_cap_export"] ?: 5
                    if (todayCount <= cap) (settings["reward_export_video_nc"] ?: 400).toLong() to "Vídeo exportado"
                    else 0L to ""
                }
                "project_shared" -> {
                    val cap = settings["daily_cap_share"] ?: 5
                    if (todayCount <= cap) (settings["reward_share_project_nc"] ?: 300).toLong() to "Proyecto compartido"
                    else 0L to ""
                }
                "tool_used" -> {
                    (settings["reward_first_tool_nc"] ?: 100).toLong() to "Nueva herramienta"
                }
                else -> 0L to ""
            }
            val newBal = if (grant > 0L) {
                adjustBalanceLocked(db, userId, grant, "activity", label)
            } else {
                currentBalanceLocked(db, userId)
            }
            db.setTransactionSuccessful()
            return TrackResult(grant, newBal, label)
        } finally {
            db.endTransaction()
        }
    }

    // ── Reward Codes System (CSPRNG, Single-Use, Per-User Random Cooldown) ──

    fun codeStatus(token: String): CodeStatus {
        val db = readableDatabase
        val userId = requireUserId(db, token)
        return loadCodeStatusLocked(db, userId)
    }

    fun generateCode(token: String): CodeStatus {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userId = requireUserId(db, token)
            val nowMs = System.currentTimeMillis()
            val cd = loadCooldownLocked(db, userId)
            if (cd != null && cd.first > nowMs) {
                throw LocalEconomyException(
                    "Debes esperar a que termine tu cuenta regresiva para generar un nuevo código.",
                    429,
                )
            }
            // If the user already has an unredeemed code, keep returning it instead of stacking codes.
            val hasActive = db.rawQuery(
                "SELECT 1 FROM reward_codes WHERE user_id = ? AND status = 'generated' LIMIT 1",
                arrayOf(userId),
            ).use { it.moveToFirst() }
            if (hasActive) {
                val st = loadCodeStatusLocked(db, userId)
                db.setTransactionSuccessful()
                return st
            }

            // Identify admin strictly from DB role column (never from UI or email comparison).
            val role = db.rawQuery("SELECT role FROM users WHERE id = ? LIMIT 1", arrayOf(userId)).use { c ->
                if (c.moveToFirst()) c.getString(0) else "user"
            }
            val isAdmin = role == "admin"
            val settings = loadSettingsLocked(db)
            val (rewardNc, isSpecial) = rollCodeRewardLocked(db, isAdmin, settings)

            var code: String
            var codeHash: String
            var attempts = 0
            do {
                code = buildRandomCode(isSpecial)
                codeHash = sha256Hex(code)
                val exists = db.rawQuery(
                    "SELECT 1 FROM reward_codes WHERE code_hash = ? LIMIT 1",
                    arrayOf(codeHash),
                ).use { it.moveToFirst() }
                attempts++
            } while (exists && attempts < 20)
            if (attempts >= 20) throw LocalEconomyException("No se pudo generar un código único. Intenta de nuevo.", 500)

            val cv = ContentValues().apply {
                put("id", "cod_${UUID.randomUUID().toString().replace("-", "").take(16)}")
                put("user_id", userId)
                put("code", code)
                put("code_hash", codeHash)
                put("is_special", if (isSpecial) 1 else 0)
                put("reward_nc", rewardNc)
                put("status", "generated")
                put("created_at", nowIso())
            }
            db.insertOrThrow("reward_codes", null, cv)
            val st = loadCodeStatusLocked(db, userId)
            db.setTransactionSuccessful()
            return st
        } finally {
            db.endTransaction()
        }
    }

    fun redeemCode(token: String, rawCode: String): CodeRedeemResult {
        val normalized = rawCode.trim().uppercase(Locale.US)
        if (!CODE_REGEX.matches(normalized)) {
            throw LocalEconomyException("Formato de código inválido. Usa el formato XXXX-XXXX-XXXX.")
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userId = requireUserId(db, token)
            val nowMs = System.currentTimeMillis()
            val cd = loadCooldownLocked(db, userId)
            if (cd != null && cd.first > nowMs) {
                throw LocalEconomyException(
                    "Tu cuenta aún está en tiempo de espera antes del próximo canje.",
                    429,
                )
            }
            val codeHash = sha256Hex(normalized)
            val row = db.rawQuery(
                """
                SELECT id, user_id, reward_nc, is_special, status
                FROM reward_codes
                WHERE code_hash = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(codeHash),
            ).use { c ->
                if (!c.moveToFirst()) throw LocalEconomyException("Código no encontrado o inválido.", 404)
                CodeRow(
                    id = c.getString(0),
                    userId = c.getString(1),
                    rewardNc = c.getLong(2),
                    isSpecial = c.getInt(3) == 1,
                    status = c.getString(4),
                )
            }
            if (row.userId != userId) {
                throw LocalEconomyException("Este código pertenece a otra cuenta.", 403)
            }
            if (row.status != "generated") {
                throw LocalEconomyException("Este código ya fue canjeado.", 409)
            }

            // Re-check role-based floor atomically inside transaction.
            val role = db.rawQuery("SELECT role FROM users WHERE id = ? LIMIT 1", arrayOf(userId)).use { c ->
                if (c.moveToFirst()) c.getString(0) else "user"
            }
            val settings = loadSettingsLocked(db)
            val adminMin = (settings["code_admin_min_nc"] ?: 10_000).coerceAtLeast(10_000).toLong()
            val finalReward = if (role == "admin") maxOf(row.rewardNc, adminMin) else row.rewardNc
            val finalSpecial = finalReward >= 10_000L

            val minDays = (settings["code_cooldown_min_days"] ?: 1).coerceIn(1, 30)
            val maxDays = (settings["code_cooldown_max_days"] ?: 10).coerceIn(minDays, 60)
            val cooldownDays = minDays + random.nextInt(maxDays - minDays + 1)
            val cooldownUntilMs = nowMs + cooldownDays.toLong() * 86_400_000L
            val now = nowIso()

            val updatedRows = db.update(
                "reward_codes",
                ContentValues().apply {
                    put("status", "redeemed")
                    put("redeemed_at", now)
                    put("cooldown_days", cooldownDays)
                    put("reward_nc", finalReward)
                },
                "id = ? AND status = 'generated'",
                arrayOf(row.id),
            )
            if (updatedRows == 0) {
                throw LocalEconomyException("Este código ya fue canjeado.", 409)
            }

            db.insertWithOnConflict(
                "user_code_cooldowns",
                null,
                ContentValues().apply {
                    put("user_id", userId)
                    put("cooldown_until_ms", cooldownUntilMs)
                    put("cooldown_days", cooldownDays)
                    put("last_redeemed_at", now)
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )

            val newBalance = adjustBalanceLocked(
                db = db,
                userId = userId,
                delta = finalReward,
                kind = "code_reward",
                description = if (finalReward >= 15_000L) {
                    "Código especial canjeado: $normalized"
                } else {
                    "Código canjeado: $normalized"
                },
            )
            val status = loadCodeStatusLocked(db, userId)
            db.setTransactionSuccessful()
            return CodeRedeemResult(
                code = normalized,
                rewardNc = finalReward,
                isSpecial = finalSpecial,
                cooldownDays = cooldownDays,
                cooldownUntilMs = cooldownUntilMs,
                balance = newBalance,
                status = status,
            )
        } finally {
            db.endTransaction()
        }
    }

    private fun rollCodeRewardLocked(
        db: SQLiteDatabase,
        isAdmin: Boolean,
        settings: Map<String, Int>,
    ): Pair<Long, Boolean> {
        val normalChance = (settings["code_normal_chance_pct"] ?: 90).coerceIn(0, 100)
        val normalReward = (settings["code_normal_reward_nc"] ?: 5_000).coerceAtLeast(100).toLong()
        val adminMin = (settings["code_admin_min_nc"] ?: 10_000).coerceAtLeast(10_000).toLong()

        val allTiers = loadCodeTiersLocked(db).filter { it.isActive && it.weight > 0 }
        if (isAdmin) {
            val adminPool = allTiers.filter { it.amountNc >= adminMin }
            val picked = weightedPick(adminPool)
            if (picked != null) return picked.amountNc to picked.isSpecial
            return adminMin to true
        }

        val roll = random.nextInt(100)
        if (roll < normalChance) {
            return normalReward to false
        }
        val bonusPool = allTiers.filter { !it.adminOnly && it.amountNc >= 10_000L }
        val picked = weightedPick(bonusPool)
        if (picked != null) return picked.amountNc to picked.isSpecial
        return 10_000L to false
    }

    private fun weightedPick(pool: List<CodeRewardTier>): CodeRewardTier? {
        val total = pool.sumOf { it.weight }
        if (total <= 0) return null
        var r = random.nextInt(total)
        for (tier in pool) {
            r -= tier.weight
            if (r < 0) return tier
        }
        return pool.lastOrNull()
    }

    private fun buildRandomCode(isSpecial: Boolean): String {
        fun chars(count: Int): String = buildString(count) {
            repeat(count) { append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)]) }
        }
        return if (isSpecial) {
            "NEXC-${chars(4)}-${chars(4)}"
        } else {
            "${chars(4)}-${chars(4)}-${chars(4)}"
        }
    }

    private fun loadCooldownLocked(db: SQLiteDatabase, userId: String): Pair<Long, Int>? =
        db.rawQuery(
            "SELECT cooldown_until_ms, cooldown_days FROM user_code_cooldowns WHERE user_id = ? LIMIT 1",
            arrayOf(userId),
        ).use { c ->
            if (c.moveToFirst()) c.getLong(0) to c.getInt(1) else null
        }

    private fun loadCodeTiersLocked(db: SQLiteDatabase): List<CodeRewardTier> {
        val list = mutableListOf<CodeRewardTier>()
        db.rawQuery(
            """
            SELECT id, label, amount_nc, weight, is_special, admin_only, is_active
            FROM code_reward_tiers
            ORDER BY admin_only ASC, amount_nc ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CodeRewardTier(
                        id = c.getString(0),
                        label = c.getString(1),
                        amountNc = c.getLong(2),
                        weight = c.getInt(3),
                        isSpecial = c.getInt(4) == 1,
                        adminOnly = c.getInt(5) == 1,
                        isActive = c.getInt(6) == 1,
                    ),
                )
            }
        }
        return list
    }

    private fun loadCodeStatusLocked(db: SQLiteDatabase, userId: String): CodeStatus {
        val nowMs = System.currentTimeMillis()
        val cd = loadCooldownLocked(db, userId)
        val remaining = if (cd != null && cd.first > nowMs) cd.first - nowMs else 0L
        val inCooldown = remaining > 0L

        val active = db.rawQuery(
            """
            SELECT id, code, is_special, status, created_at
            FROM reward_codes
            WHERE user_id = ? AND status = 'generated'
            ORDER BY created_at DESC LIMIT 1
            """.trimIndent(),
            arrayOf(userId),
        ).use { c ->
            if (c.moveToFirst()) {
                // Intentionally keep rewardNc = 0 while unredeemed.
                PromoCodeRecord(
                    id = c.getString(0),
                    code = c.getString(1),
                    isSpecial = false,
                    rewardNc = 0L,
                    status = c.getString(3),
                    createdAt = c.getString(4),
                )
            } else null
        }

        val history = mutableListOf<PromoCodeRecord>()
        db.rawQuery(
            """
            SELECT id, code, is_special, reward_nc, status, created_at, redeemed_at, cooldown_days
            FROM reward_codes
            WHERE user_id = ? AND status = 'redeemed'
            ORDER BY redeemed_at DESC
            LIMIT 50
            """.trimIndent(),
            arrayOf(userId),
        ).use { c ->
            while (c.moveToNext()) {
                history.add(
                    PromoCodeRecord(
                        id = c.getString(0),
                        code = c.getString(1),
                        isSpecial = c.getInt(2) == 1,
                        rewardNc = c.getLong(3),
                        status = c.getString(4),
                        createdAt = c.getString(5),
                        redeemedAt = if (c.isNull(6)) null else c.getString(6),
                        cooldownDays = if (c.isNull(7)) null else c.getInt(7),
                    ),
                )
            }
        }

        return CodeStatus(
            activeCode = if (inCooldown) null else active,
            cooldownUntilMs = if (inCooldown) cd?.first else null,
            remainingMs = remaining,
            cooldownDays = if (inCooldown) cd?.second else null,
            canGenerate = !inCooldown,
            canRedeem = !inCooldown,
            history = history,
        )
    }

    fun transactions(token: String): List<CoinTransaction> {
        val db = readableDatabase
        val userId = requireUserId(db, token)
        val list = mutableListOf<CoinTransaction>()
        db.rawQuery(
            """
            SELECT id, amount, balance_after, kind, description, created_at
            FROM transactions
            WHERE user_id = ?
            ORDER BY created_at DESC
            LIMIT 100
            """.trimIndent(),
            arrayOf(userId),
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CoinTransaction(
                        id = c.getString(0),
                        amount = c.getLong(1),
                        balanceAfter = c.getLong(2),
                        kind = c.getString(3),
                        description = c.getString(4),
                        createdAt = c.getString(5),
                    ),
                )
            }
        }
        return list
    }

    // ── Admin Panel API (RBAC verified) ──

    fun adminOverview(token: String): AdminOverview {
        val db = readableDatabase
        requireAdmin(db, token)
        val users = scalarInt(db, "SELECT COUNT(*) FROM users")
        val totalCoins = scalarLong(db, "SELECT COALESCE(SUM(balance), 0) FROM users")
        val toolPricesCount = scalarInt(db, "SELECT COUNT(*) FROM tool_prices")
        val activeMissions = scalarInt(db, "SELECT COUNT(*) FROM missions WHERE is_active = 1")
        return AdminOverview(users, totalCoins, toolPricesCount, activeMissions, loadSettingsLocked(db))
    }

    fun adminUsers(token: String, query: String): List<AdminUser> {
        val db = readableDatabase
        requireAdmin(db, token)
        val q = query.trim()
        val sql: String
        val args: Array<String>?
        if (q.isEmpty()) {
            sql = "SELECT id, name, email, role, balance, streak_days, longest_streak, created_at FROM users ORDER BY created_at DESC LIMIT 200"
            args = null
        } else {
            val like = "%$q%"
            sql = "SELECT id, name, email, role, balance, streak_days, longest_streak, created_at FROM users WHERE name LIKE ? OR email LIKE ? ORDER BY created_at DESC LIMIT 200"
            args = arrayOf(like, like)
        }
        val list = mutableListOf<AdminUser>()
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(
                    AdminUser(
                        id = c.getString(0),
                        name = c.getString(1),
                        email = c.getString(2),
                        role = c.getString(3),
                        balance = c.getLong(4),
                        streakDays = c.getInt(5),
                        longestStreak = c.getInt(6),
                        createdAt = c.getString(7),
                    ),
                )
            }
        }
        return list
    }

    fun adminGrantCoins(token: String, targetUserId: String, amount: Int, reason: String): Long {
        if (amount == 0) throw LocalEconomyException("Introduce una cantidad distinta de 0.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            val newBal = adjustBalanceLocked(
                db = db,
                userId = targetUserId,
                delta = amount.toLong(),
                kind = "admin_grant",
                description = reason.trim().ifBlank { "Ajuste de administrador" }.take(120),
            )
            db.setTransactionSuccessful()
            return newBal
        } finally {
            db.endTransaction()
        }
    }

    fun adminGenerateResetCode(token: String, targetUserId: String): String {
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            val code = String.format(Locale.US, "%06d", random.nextInt(1_000_000))
            val cv = ContentValues().apply {
                put("id", "rst_${UUID.randomUUID().toString().replace("-", "").take(16)}")
                put("user_id", targetUserId)
                put("code_hash", sha256Hex(code))
                put("expires_at_ms", System.currentTimeMillis() + 15L * 60L * 1000L)
                put("used", 0)
                put("created_at", nowIso())
            }
            db.insertOrThrow("password_resets", null, cv)
            db.setTransactionSuccessful()
            return code
        } finally {
            db.endTransaction()
        }
    }

    fun adminGiftAll(token: String, amount: Int, reason: String): Int {
        if (amount <= 0) throw LocalEconomyException("El regalo debe ser mayor que 0 NC.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            val ids = mutableListOf<String>()
            db.rawQuery("SELECT id FROM users", null).use { c ->
                while (c.moveToNext()) ids.add(c.getString(0))
            }
            val desc = reason.trim().ifBlank { "Regalo global de NEXCUT" }.take(120)
            ids.forEach { uid ->
                adjustBalanceLocked(db, uid, amount.toLong(), "event_gift", desc)
            }
            db.setTransactionSuccessful()
            return ids.size
        } finally {
            db.endTransaction()
        }
    }

    fun adminToolPrices(token: String): List<ToolPrice> {
        val db = readableDatabase
        requireAdmin(db, token)
        return toolPrices()
    }

    fun adminUpdateToolPrice(token: String, key: String, price: Int) {
        if (price < 0) throw LocalEconomyException("El precio no puede ser negativo.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            val rows = db.update(
                "tool_prices",
                ContentValues().apply { put("price", price) },
                "key = ?",
                arrayOf(key),
            )
            if (rows == 0) throw LocalEconomyException("Herramienta no encontrada.", 404)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun adminCodeConfig(token: String): CodeSystemConfig {
        val db = readableDatabase
        requireAdmin(db, token)
        val s = loadSettingsLocked(db)
        val normalChance = (s["code_normal_chance_pct"] ?: 90).coerceIn(0, 100)
        return CodeSystemConfig(
            normalChancePct = normalChance,
            bonusChancePct = 100 - normalChance,
            normalRewardNc = (s["code_normal_reward_nc"] ?: 5_000).toLong(),
            adminMinRewardNc = (s["code_admin_min_nc"] ?: 10_000).toLong(),
            cooldownMinDays = (s["code_cooldown_min_days"] ?: 1).coerceIn(1, 30),
            cooldownMaxDays = (s["code_cooldown_max_days"] ?: 10).coerceIn(1, 60),
            tiers = loadCodeTiersLocked(db),
        )
    }

    fun adminUpdateCodeSettings(
        token: String,
        normalChancePct: Int,
        normalRewardNc: Long,
        adminMinNc: Long,
        cooldownMinDays: Int,
        cooldownMaxDays: Int,
    ) {
        if (normalChancePct !in 0..100) throw LocalEconomyException("La probabilidad debe estar entre 0 % y 100 %.")
        if (normalRewardNc < 100L) throw LocalEconomyException("La recompensa normal debe ser de al menos 100 NC.")
        if (adminMinNc < 10_000L) throw LocalEconomyException("El mínimo para administrador es 10.000 NC.")
        if (cooldownMinDays < 1 || cooldownMaxDays < cooldownMinDays || cooldownMaxDays > 60) {
            throw LocalEconomyException("Rango de espera inválido (mínimo 1 día, máximo 60).")
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            mapOf(
                "code_normal_chance_pct" to normalChancePct,
                "code_normal_reward_nc" to normalRewardNc.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                "code_admin_min_nc" to adminMinNc.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                "code_cooldown_min_days" to cooldownMinDays,
                "code_cooldown_max_days" to cooldownMaxDays,
            ).forEach { (k, v) ->
                db.insertWithOnConflict(
                    "settings",
                    null,
                    ContentValues().apply { put("key", k); put("value", v) },
                    SQLiteDatabase.CONFLICT_REPLACE,
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun adminUpdateCodeTier(token: String, tierId: String, amountNc: Long, weight: Int, isActive: Boolean) {
        if (amountNc < 100L) throw LocalEconomyException("El importe debe ser de al menos 100 NC.")
        if (weight < 0) throw LocalEconomyException("El peso de probabilidad no puede ser negativo.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            val rows = db.update(
                "code_reward_tiers",
                ContentValues().apply {
                    put("amount_nc", amountNc)
                    put("weight", weight)
                    put("is_active", if (isActive) 1 else 0)
                },
                "id = ?",
                arrayOf(tierId),
            )
            if (rows == 0) throw LocalEconomyException("Nivel de recompensa no encontrado.", 404)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun adminCreateCodeTier(token: String, label: String, amountNc: Long, weight: Int, isSpecial: Boolean, adminOnly: Boolean) {
        if (label.trim().length < 2) throw LocalEconomyException("Introduce un nombre válido.")
        if (amountNc < 10_000L) throw LocalEconomyException("Los niveles especiales deben ser de al menos 10.000 NC.")
        if (weight < 0) throw LocalEconomyException("Peso inválido.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            db.insertOrThrow(
                "code_reward_tiers",
                null,
                ContentValues().apply {
                    put("id", "tier_${UUID.randomUUID().toString().replace("-", "").take(10)}")
                    put("label", label.trim().take(60))
                    put("amount_nc", amountNc)
                    put("weight", weight)
                    put("is_special", if (isSpecial) 1 else 0)
                    put("admin_only", if (adminOnly) 1 else 0)
                    put("is_active", 1)
                },
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun adminRecentCodes(token: String): List<AdminCodeHistoryItem> {
        val db = readableDatabase
        requireAdmin(db, token)
        val list = mutableListOf<AdminCodeHistoryItem>()
        db.rawQuery(
            """
            SELECT rc.code, u.name, u.email, rc.reward_nc, rc.is_special, rc.status, rc.created_at, rc.redeemed_at
            FROM reward_codes rc
            INNER JOIN users u ON u.id = rc.user_id
            ORDER BY rc.created_at DESC
            LIMIT 100
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    AdminCodeHistoryItem(
                        code = c.getString(0),
                        userName = c.getString(1),
                        userEmail = c.getString(2),
                        rewardNc = c.getLong(3),
                        isSpecial = c.getInt(4) == 1,
                        status = c.getString(5),
                        createdAt = c.getString(6),
                        redeemedAt = if (c.isNull(7)) null else c.getString(7),
                    ),
                )
            }
        }
        return list
    }

    fun adminMissions(token: String): List<MissionItem> {
        val db = readableDatabase
        requireAdmin(db, token)
        val list = mutableListOf<MissionItem>()
        db.rawQuery(
            "SELECT id, title, description, kind, action_key, reward_nc, target_count, is_active, expires_at FROM missions ORDER BY kind ASC, title ASC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    MissionItem(
                        id = c.getString(0),
                        title = c.getString(1),
                        description = c.getString(2),
                        kind = c.getString(3),
                        actionKey = c.getString(4),
                        rewardNc = c.getLong(5),
                        targetCount = c.getInt(6),
                        progress = 0,
                        claimed = false,
                        canClaim = false,
                        isActive = c.getInt(7) == 1,
                        expiresAt = if (c.isNull(8)) null else c.getString(8),
                    ),
                )
            }
        }
        return list
    }

    fun adminCreateMission(token: String, title: String, description: String, kind: String, actionKey: String, rewardNc: Long, targetCount: Int) {
        if (title.trim().length < 2) throw LocalEconomyException("Introduce un título válido.")
        if (rewardNc < 0L || targetCount < 1) throw LocalEconomyException("Recompensa o meta inválida.")
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            val cv = ContentValues().apply {
                put("id", "msn_${UUID.randomUUID().toString().replace("-", "").take(12)}")
                put("title", title.trim().take(80))
                put("description", description.trim().take(200))
                put("kind", kind)
                put("action_key", actionKey)
                put("reward_nc", rewardNc)
                put("target_count", targetCount)
                put("is_active", 1)
                put("created_at", nowIso())
            }
            db.insertOrThrow("missions", null, cv)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun adminToggleMission(token: String, missionId: String, active: Boolean) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            val rows = db.update(
                "missions",
                ContentValues().apply { put("is_active", if (active) 1 else 0) },
                "id = ?",
                arrayOf(missionId),
            )
            if (rows == 0) throw LocalEconomyException("Misión no encontrada.", 404)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun adminUpdateSettings(token: String, updates: Map<String, Int>) {
        val allowed = setOf(
            "daily_reward_nc",
            "streak_7_bonus_nc",
            "streak_15_bonus_nc",
            "streak_30_bonus_nc",
            "reward_new_project_nc",
            "reward_export_video_nc",
            "reward_first_tool_nc",
            "reward_share_project_nc",
        )
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireAdmin(db, token)
            updates.forEach { (k, v) ->
                if (k in allowed && v >= 0) {
                    val cv = ContentValues().apply {
                        put("key", k)
                        put("value", v)
                    }
                    db.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ── Internal Helpers ──

    private fun createSessionLocked(db: SQLiteDatabase, userId: String): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        val token = bytes.joinToString("") { "%02x".format(it) }
        val cv = ContentValues().apply {
            put("token_hash", sha256Hex(token))
            put("user_id", userId)
            put("expires_at_ms", System.currentTimeMillis() + SESSION_TTL_MS)
            put("created_at", nowIso())
        }
        db.insertOrThrow("sessions", null, cv)
        return token
    }

    private fun findUserIdOrNull(db: SQLiteDatabase, token: String): String? {
        if (token.isBlank()) return null
        return db.rawQuery(
            "SELECT user_id FROM sessions WHERE token_hash = ? AND expires_at_ms > ? LIMIT 1",
            arrayOf(sha256Hex(token), System.currentTimeMillis().toString()),
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }

    private fun requireUserId(db: SQLiteDatabase, token: String): String =
        findUserIdOrNull(db, token) ?: throw LocalEconomyException("Tu sesión expiró. Inicia sesión de nuevo.", 401)

    private fun requireAdmin(db: SQLiteDatabase, token: String): String {
        val uid = requireUserId(db, token)
        val role = db.rawQuery("SELECT role FROM users WHERE id = ? LIMIT 1", arrayOf(uid)).use { c ->
            if (c.moveToFirst()) c.getString(0) else ""
        }
        if (role != "admin") throw LocalEconomyException("Acceso restringido a administradores.", 403)
        return uid
    }

    private fun loadUserLocked(db: SQLiteDatabase, userId: String): AccountUser {
        val owned = mutableSetOf<String>()
        db.rawQuery("SELECT item_id FROM user_purchases WHERE user_id = ?", arrayOf(userId)).use { c ->
            while (c.moveToNext()) owned.add(c.getString(0))
        }
        val today = todayUtc()
        return db.rawQuery(
            """
            SELECT id, name, email, role, balance, streak_days, longest_streak, last_daily_claim_date, accepted_terms_at, created_at
            FROM users WHERE id = ? LIMIT 1
            """.trimIndent(),
            arrayOf(userId),
        ).use { c ->
            if (!c.moveToFirst()) throw LocalEconomyException("Usuario no encontrado.", 404)
            val lastClaim = if (c.isNull(7)) null else c.getString(7)
            AccountUser(
                id = c.getString(0),
                name = c.getString(1),
                email = c.getString(2),
                role = c.getString(3),
                balance = c.getLong(4),
                streakDays = c.getInt(5),
                longestStreak = c.getInt(6),
                lastDailyClaimDate = lastClaim,
                canClaimDaily = lastClaim != today,
                acceptedTermsAt = c.getString(8),
                createdAt = c.getString(9),
                ownedItemIds = owned,
            )
        }
    }

    private fun loadSettingsLocked(db: SQLiteDatabase): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        db.rawQuery("SELECT key, value FROM settings", null).use { c ->
            while (c.moveToNext()) map[c.getString(0)] = c.getInt(1)
        }
        return map
    }

    private fun currentBalanceLocked(db: SQLiteDatabase, userId: String): Long =
        db.rawQuery("SELECT balance FROM users WHERE id = ? LIMIT 1", arrayOf(userId)).use { c ->
            if (!c.moveToFirst()) throw LocalEconomyException("Usuario no encontrado.", 404)
            c.getLong(0)
        }

    private fun adjustBalanceLocked(
        db: SQLiteDatabase,
        userId: String,
        delta: Long,
        kind: String,
        description: String,
    ): Long {
        val cur = currentBalanceLocked(db, userId)
        val next = cur + delta
        if (next < 0L) throw LocalEconomyException("Saldo insuficiente para completar la operación.")
        db.update("users", ContentValues().apply { put("balance", next) }, "id = ?", arrayOf(userId))
        val tx = ContentValues().apply {
            put("id", "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")
            put("user_id", userId)
            put("amount", delta)
            put("balance_after", next)
            put("kind", kind)
            put("description", description)
            put("created_at", nowIso())
        }
        db.insertOrThrow("transactions", null, tx)
        return next
    }

    private fun buildRewardsStatusLocked(db: SQLiteDatabase, user: AccountUser): RewardsStatus {
        val settings = loadSettingsLocked(db)
        val dailyBase = (settings["daily_reward_nc"] ?: 2500).toLong()
        val b7 = (settings["streak_7_bonus_nc"] ?: 5000).toLong()
        val b15 = (settings["streak_15_bonus_nc"] ?: 12000).toLong()
        val b30 = (settings["streak_30_bonus_nc"] ?: 30000).toLong()
        val today = todayUtc()
        val claimedToday = user.lastDailyClaimDate == today
        val streak = user.streakDays
        val nextDayNumber = if (claimedToday) streak.coerceAtLeast(1) else ((streak % 30) + 1)
        val claimedInCycle = if (streak == 0) 0 else if (streak % 30 == 0 && claimedToday) 30 else streak % 30

        val calendar = (1..30).map { day ->
            val bonus = when (day) {
                7 -> b7
                15 -> b15
                30 -> b30
                else -> 0L
            }
            CalendarDay(
                day = day,
                rewardNc = dailyBase,
                bonusNc = bonus,
                totalNc = dailyBase + bonus,
                claimed = day <= claimedInCycle || (streak > 0 && claimedToday && day == 30 && streak % 30 == 0),
                isToday = !claimedToday && day == nextDayNumber,
                isMilestone = bonus > 0L,
            )
        }
        return RewardsStatus(
            todayUtc = today,
            claimedToday = claimedToday,
            streakDays = streak,
            longestStreak = user.longestStreak,
            nextDayNumber = nextDayNumber,
            dailyRewardNc = dailyBase,
            bonusDay7 = b7,
            bonusDay15 = b15,
            bonusDay30 = b30,
            rewardNewProject = (settings["reward_new_project_nc"] ?: 150).toLong(),
            rewardExportVideo = (settings["reward_export_video_nc"] ?: 400).toLong(),
            rewardFirstTool = (settings["reward_first_tool_nc"] ?: 100).toLong(),
            rewardShareProject = (settings["reward_share_project_nc"] ?: 300).toLong(),
            calendar = calendar,
        )
    }

    private fun loadMissionsLocked(db: SQLiteDatabase, userId: String): List<MissionItem> {
        val list = mutableListOf<MissionItem>()
        db.rawQuery(
            """
            SELECT id, title, description, kind, action_key, reward_nc, target_count, is_active, expires_at
            FROM missions WHERE is_active = 1
            ORDER BY kind ASC, reward_nc ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val kind = c.getString(3)
                val actionKey = c.getString(4)
                val target = c.getInt(6)
                val periodKey = periodKeyFor(kind)
                val claimed = db.rawQuery(
                    "SELECT 1 FROM user_mission_claims WHERE user_id = ? AND mission_id = ? AND period_key = ? LIMIT 1",
                    arrayOf(userId, id, periodKey),
                ).use { it.moveToFirst() }
                val progress = missionProgressLocked(db, userId, actionKey, kind)
                list.add(
                    MissionItem(
                        id = id,
                        title = c.getString(1),
                        description = c.getString(2),
                        kind = kind,
                        actionKey = actionKey,
                        rewardNc = c.getLong(5),
                        targetCount = target,
                        progress = progress.coerceAtMost(target),
                        claimed = claimed,
                        canClaim = !claimed && progress >= target,
                        isActive = c.getInt(7) == 1,
                        expiresAt = if (c.isNull(8)) null else c.getString(8),
                    ),
                )
            }
        }
        return list
    }

    private fun missionProgressLocked(db: SQLiteDatabase, userId: String, actionKey: String, kind: String): Int =
        when (kind) {
            "daily" -> scalarInt(
                db,
                "SELECT COUNT(*) FROM user_events WHERE user_id = ? AND action_key = ? AND event_date = ?",
                arrayOf(userId, actionKey, todayUtc()),
            )
            "weekly" -> scalarInt(
                db,
                "SELECT COUNT(*) FROM user_events WHERE user_id = ? AND action_key = ? AND event_date >= ?",
                arrayOf(userId, actionKey, weekStartUtc()),
            )
            else -> scalarInt(
                db,
                "SELECT COUNT(*) FROM user_events WHERE user_id = ? AND action_key = ?",
                arrayOf(userId, actionKey),
            )
        }

    private fun countEventsTodayLocked(db: SQLiteDatabase, userId: String, actionKey: String, today: String): Int =
        scalarInt(
            db,
            "SELECT COUNT(*) FROM user_events WHERE user_id = ? AND action_key = ? AND event_date = ?",
            arrayOf(userId, actionKey, today),
        )

    private fun milestoneBonus(streak: Int, settings: Map<String, Int>): Long = when (streak) {
        7 -> (settings["streak_7_bonus_nc"] ?: 5000).toLong()
        15 -> (settings["streak_15_bonus_nc"] ?: 12000).toLong()
        30 -> (settings["streak_30_bonus_nc"] ?: 30000).toLong()
        else -> 0L
    }

    private fun hashPassword(password: String): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return "${Base64.encodeToString(salt, Base64.NO_WRAP)}:${Base64.encodeToString(hash, Base64.NO_WRAP)}"
    }

    private fun verifyPassword(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val salt = runCatching { Base64.decode(parts[0], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[1], Base64.NO_WRAP) }.getOrNull() ?: return false
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, expected.size * 8)
        val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return MessageDigest.isEqual(expected, actual)
    }

    private fun sha256Hex(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun scalarInt(db: SQLiteDatabase, sql: String, args: Array<String>? = null): Int =
        db.rawQuery(sql, args).use { c: Cursor -> if (c.moveToFirst()) c.getInt(0) else 0 }

    private fun scalarLong(db: SQLiteDatabase, sql: String, args: Array<String>? = null): Long =
        db.rawQuery(sql, args).use { c: Cursor -> if (c.moveToFirst()) c.getLong(0) else 0L }

    private fun periodKeyFor(kind: String): String = when (kind) {
        "daily" -> todayUtc()
        "weekly" -> weekStartUtc()
        else -> "once"
    }

    private fun nowIso(): String = isoFormat().format(Date())

    private fun todayUtc(): String = dateFormat().format(Date())

    private fun yesterdayUtc(): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return dateFormat().format(cal.time)
    }

    private fun weekStartUtc(): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        return dateFormat().format(cal.time)
    }

    private fun dateFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    private fun isoFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    private data class StoreSeed(
        val id: String,
        val category: String,
        val name: String,
        val description: String,
        val price: Long,
        val featured: Boolean,
        val assetKey: String,
    )

    private data class MissionSeed(
        val id: String,
        val title: String,
        val description: String,
        val kind: String,
        val actionKey: String,
        val rewardNc: Long,
        val targetCount: Int,
    )

    private data class MissionRow(
        val id: String,
        val title: String,
        val kind: String,
        val actionKey: String,
        val rewardNc: Long,
        val targetCount: Int,
    )

    private data class CodeRow(
        val id: String,
        val userId: String,
        val rewardNc: Long,
        val isSpecial: Boolean,
        val status: String,
    )

    companion object {
        private const val DB_NAME = "nexcut_economy.db"
        private const val DB_VERSION = 3
        private const val PBKDF2_ITERATIONS = 120_000
        private const val SESSION_TTL_MS = 30L * 24L * 60L * 60L * 1000L
        private const val CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        private val CODE_REGEX = Regex("^[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}$")
        const val ADMIN_EMAIL = "fedezyljx@gmail.com"
        const val ADMIN_NAME = "NEXCUT"
    }
}
