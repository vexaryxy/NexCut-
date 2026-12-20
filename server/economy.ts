import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import type { NextFunction, Request, Response } from 'express';
import express from 'express';

const ADMIN_EMAIL = 'fedezyljx@gmail.com';
const ADMIN_NAME = 'NEXCUT';
const SESSION_TTL_MS = 30 * 24 * 60 * 60 * 1000; // 30 días
const RESET_CODE_TTL_MS = 15 * 60 * 1000; // 15 minutos
const TERMS_VERSION = '1.0';

const STORE_CATEGORIES = [
  'effects',
  'transitions',
  'templates',
  'fonts',
  'animations',
  'stickers',
  'packs',
  'premium_tools',
  'extras',
] as const;

type StoreCategory = (typeof STORE_CATEGORIES)[number];

interface UserRow {
  id: string;
  name: string;
  email: string;
  password_hash: string;
  role: 'user' | 'admin';
  accepted_terms_at: string;
  balance: number;
  streak_days: number;
  longest_streak: number;
  last_daily_claim_date: string | null;
  created_at: string;
}

interface StoreItemRow {
  id: string;
  category: StoreCategory;
  name: string;
  description: string;
  price: number;
  is_active: number;
  is_featured: number;
  asset_key: string;
  updated_at: string;
}

interface MissionRow {
  id: string;
  title: string;
  description: string;
  kind: 'daily' | 'weekly' | 'achievement' | 'event';
  action_key: string;
  reward_nc: number;
  target_count: number;
  is_active: number;
  expires_at: string | null;
  created_at: string;
}

interface AuthedRequest extends Request {
  authUser?: UserRow;
  authTokenHash?: string;
}

function hashPassword(password: string): string {
  const salt = crypto.randomBytes(16).toString('hex');
  const hash = crypto.scryptSync(password, salt, 64).toString('hex');
  return `${salt}:${hash}`;
}

function verifyPassword(password: string, stored: string): boolean {
  if (!stored || !stored.includes(':')) return false;
  const [salt, expectedHex] = stored.split(':');
  if (!salt || !expectedHex) return false;
  const actual = crypto.scryptSync(password, salt, 64);
  const expected = Buffer.from(expectedHex, 'hex');
  if (actual.length !== expected.length) return false;
  return crypto.timingSafeEqual(actual, expected);
}

function sha256(input: string): string {
  return crypto.createHash('sha256').update(input).digest('hex');
}

function todayUtc(): string {
  return new Date().toISOString().slice(0, 10);
}

function addDaysUtc(isoDate: string, delta: number): string {
  const d = new Date(`${isoDate}T00:00:00.000Z`);
  d.setUTCDate(d.getUTCDate() + delta);
  return d.toISOString().slice(0, 10);
}

function weekKeyUtc(): string {
  const now = new Date();
  const date = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
  const dayNum = date.getUTCDay() || 7;
  date.setUTCDate(date.getUTCDate() + 4 - dayNum);
  const yearStart = new Date(Date.UTC(date.getUTCFullYear(), 0, 1));
  const weekNo = Math.ceil(((date.getTime() - yearStart.getTime()) / 86400000 + 1) / 7);
  return `${date.getUTCFullYear()}-W${String(weekNo).padStart(2, '0')}`;
}

function isValidEmail(email: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email) && email.length <= 160;
}

function normalizeEmail(raw: unknown): string {
  return typeof raw === 'string' ? raw.trim().toLowerCase() : '';
}

function cleanText(raw: unknown, maxLen: number): string {
  return typeof raw === 'string' ? raw.trim().slice(0, maxLen) : '';
}

function toSafeInt(raw: unknown, min: number, max: number): number | null {
  const n = typeof raw === 'number' ? raw : Number(raw);
  if (!Number.isInteger(n) || n < min || n > max) return null;
  return n;
}

// Simple fixed-window in-memory rate limiter for auth endpoints
const rateBuckets = new Map<string, { count: number; resetAt: number }>();
function checkRateLimit(key: string, maxRequests: number, windowMs: number): boolean {
  const now = Date.now();
  const cur = rateBuckets.get(key);
  if (!cur || cur.resetAt <= now) {
    rateBuckets.set(key, { count: 1, resetAt: now + windowMs });
    return true;
  }
  if (cur.count >= maxRequests) return false;
  cur.count += 1;
  return true;
}

function authRateLimit(max: number, windowMs: number) {
  return (req: Request, res: Response, next: NextFunction) => {
    const ip = req.ip || req.socket.remoteAddress || 'unknown';
    if (!checkRateLimit(`${req.path}:${ip}`, max, windowMs)) {
      res.status(429).json({ error: 'Demasiados intentos. Espera unos minutos e inténtalo de nuevo.' });
      return;
    }
    next();
  };
}

const DEFAULT_SETTINGS: Record<string, number> = {
  daily_reward_nc: 2500,
  streak_7_bonus_nc: 5000,
  streak_15_bonus_nc: 12000,
  streak_30_bonus_nc: 30000,
  reward_new_project_nc: 150,
  reward_export_video_nc: 400,
  reward_first_tool_nc: 100,
  reward_share_project_nc: 300,
  daily_project_cap: 5,
  daily_export_cap: 5,
  daily_share_cap: 5,
  seasonal_gift_nc: 0,
};

const SEED_STORE_ITEMS: Array<Omit<StoreItemRow, 'is_active' | 'updated_at'>> = [
  // Efectos y filtros
  { id: 'fx-cinema-teal', category: 'effects', name: 'Cine Teal & Amber Pro', description: 'Gradación cinematográfica de alto contraste para reels y cortos.', price: 1800, is_featured: 1, asset_key: 'fx.cinema_teal' },
  { id: 'fx-vhs-retro', category: 'effects', name: 'VHS Retro 90s', description: 'Ruido analógico, aberración cromática y líneas de escaneo.', price: 1500, is_featured: 0, asset_key: 'fx.vhs_retro' },
  { id: 'fx-neon-glow', category: 'effects', name: 'Brillo Neón Urbano', description: 'Resplandor cian y magenta ideal para vídeos nocturnos.', price: 2200, is_featured: 1, asset_key: 'fx.neon_glow' },
  // Transiciones
  { id: 'tr-whip-zoom', category: 'transitions', name: 'Whip Zoom Dinámico', description: 'Transición rápida con desenfoque de movimiento suave.', price: 1200, is_featured: 1, asset_key: 'tr.whip_zoom' },
  { id: 'tr-glitch-cut', category: 'transitions', name: 'Corte Glitch RGB', description: 'Desplazamiento digital de fotogramas sincronizado al beat.', price: 1400, is_featured: 0, asset_key: 'tr.glitch_cut' },
  { id: 'tr-light-leak', category: 'transitions', name: 'Destello de Luz', description: 'Fuga de luz cálida cinematográfica entre clips.', price: 1600, is_featured: 0, asset_key: 'tr.light_leak' },
  // Plantillas de edición
  { id: 'tpl-reels-flash', category: 'templates', name: 'Plantilla Reels Flash', description: 'Ritmo vertical 9:16 con cortes automáticos y transiciones.', price: 2800, is_featured: 1, asset_key: 'tpl.reels_flash' },
  { id: 'tpl-travel-vlog', category: 'templates', name: 'Plantilla Vlog Viaje', description: 'Secuencia limpia con títulos editoriales y música ambiente.', price: 2400, is_featured: 0, asset_key: 'tpl.travel_vlog' },
  // Fuentes y estilos de texto
  { id: 'font-bebas-pack', category: 'fonts', name: 'Pack Títulos Impacto', description: 'Fuentes condensadas de alto impacto con sombras suaves.', price: 1100, is_featured: 0, asset_key: 'font.impact_pack' },
  { id: 'font-neon-styles', category: 'fonts', name: 'Estilos Texto Neón', description: 'Plantillas de subtítulos luminosos y bordes degradados.', price: 1500, is_featured: 1, asset_key: 'font.neon_styles' },
  // Animaciones
  { id: 'anim-kinetic-text', category: 'animations', name: 'Entrada Cinética Pro', description: 'Animaciones elásticas palabra por palabra para subtítulos.', price: 1700, is_featured: 0, asset_key: 'anim.kinetic_text' },
  { id: 'anim-camera-shake', category: 'animations', name: 'Pack Movimientos de Cámara', description: 'Curvas suaves de zoom, paneo y rebote profesional.', price: 1900, is_featured: 0, asset_key: 'anim.camera_shake' },
  // Stickers y elementos visuales
  { id: 'stk-winter-pack', category: 'stickers', name: 'Stickers Invierno y Luces', description: 'Adornos, copos, destellos y elementos festivos minimalistas.', price: 1000, is_featured: 1, asset_key: 'stk.winter_pack' },
  { id: 'stk-social-icons', category: 'stickers', name: 'Elementos Redes Sociales', description: 'Iconos animados de seguir, compartir, campana y flechas.', price: 900, is_featured: 0, asset_key: 'stk.social_icons' },
  // Paquetes de edición
  { id: 'pack-creator-pro', category: 'packs', name: 'Paquete Creador Total', description: 'Combina filtros cine, transiciones zoom y estilos de texto.', price: 5500, is_featured: 1, asset_key: 'pack.creator_total' },
  { id: 'pack-luts-night', category: 'packs', name: 'Paquete LUTs Nocturnos', description: '10 perfiles de color optimizados para escenas con poca luz.', price: 3200, is_featured: 0, asset_key: 'pack.luts_night' },
  // Herramientas y funciones premium
  { id: 'pro-4k-master', category: 'premium_tools', name: 'Preajustes Exportación 4K Pro', description: 'Perfiles de tasa de bits optimizados para máxima nitidez.', price: 6500, is_featured: 1, asset_key: 'pro.4k_presets' },
  { id: 'pro-auto-color', category: 'premium_tools', name: 'Auto-Color Inteligente', description: 'Balance automático de exposición y temperatura por escena.', price: 4200, is_featured: 0, asset_key: 'pro.auto_color' },
  // Otros contenidos adicionales
  { id: 'ext-sfx-whoosh', category: 'extras', name: 'Biblioteca SFX Whoosh & Hits', description: 'Efectos de sonido para transiciones, cortes y revelaciones.', price: 1300, is_featured: 0, asset_key: 'ext.sfx_whoosh' },
  { id: 'ext-overlays-dust', category: 'extras', name: 'Texturas Polvo y Película', description: 'Superposiciones 4K de grano fino y partículas sutiles.', price: 1600, is_featured: 0, asset_key: 'ext.overlays_dust' },
];

const SEED_MISSIONS: Array<Omit<MissionRow, 'is_active' | 'expires_at' | 'created_at'>> = [
  // Misiones diarias
  { id: 'daily-create-1', title: 'Crea un proyecto hoy', description: 'Inicia 1 nuevo proyecto de vídeo o foto en NEXCUT.', kind: 'daily', action_key: 'project_created', reward_nc: 500, target_count: 1 },
  { id: 'daily-export-1', title: 'Exporta un vídeo hoy', description: 'Completa la exportación de 1 vídeo o GIF.', kind: 'daily', action_key: 'video_exported', reward_nc: 800, target_count: 1 },
  { id: 'daily-share-1', title: 'Comparte tu creación', description: 'Usa la función oficial de compartir desde la pantalla de exportación.', kind: 'daily', action_key: 'project_shared', reward_nc: 600, target_count: 1 },
  // Desafíos semanales
  { id: 'weekly-export-3', title: 'Ritmo creador semanal', description: 'Exporta 3 vídeos durante la misma semana.', kind: 'weekly', action_key: 'video_exported', reward_nc: 2500, target_count: 3 },
  { id: 'weekly-tools-5', title: 'Explorador de herramientas', description: 'Prueba 5 herramientas diferentes del editor.', kind: 'weekly', action_key: 'tool_used_any', reward_nc: 2000, target_count: 5 },
  // Logros
  { id: 'ach-first-project', title: 'Primer proyecto', description: 'Crea tu primer proyecto en NEXCUT.', kind: 'achievement', action_key: 'project_created', reward_nc: 1000, target_count: 1 },
  { id: 'ach-first-export', title: 'Primera exportación', description: 'Exporta tu primer vídeo completo.', kind: 'achievement', action_key: 'video_exported', reward_nc: 1500, target_count: 1 },
  { id: 'ach-streak-7', title: 'Constancia de 7 días', description: 'Alcanza una racha de 7 días consecutivos.', kind: 'achievement', action_key: 'streak_days', reward_nc: 3000, target_count: 7 },
  // Eventos y concursos
  { id: 'evt-season-edit', title: 'Evento Edición Invernal', description: 'Crea y exporta un montaje usando al menos 1 herramienta del editor.', kind: 'event', action_key: 'video_exported', reward_nc: 3500, target_count: 1 },
];

export function createEconomyRouter(rootDir: string): express.Router {
  const dbPath = process.env.NEXCUT_DB_PATH
    ? path.resolve(rootDir, process.env.NEXCUT_DB_PATH)
    : path.join(rootDir, 'data', 'nexcut.sqlite');
  fs.mkdirSync(path.dirname(dbPath), { recursive: true });

  const db = new DatabaseSync(dbPath);
  db.exec('PRAGMA journal_mode = WAL;');
  db.exec('PRAGMA foreign_keys = ON;');
  db.exec('PRAGMA busy_timeout = 5000;');

  db.exec(`
    CREATE TABLE IF NOT EXISTS server_meta (
      key TEXT PRIMARY KEY,
      value TEXT NOT NULL
    );
    CREATE TABLE IF NOT EXISTS settings (
      key TEXT PRIMARY KEY,
      value TEXT NOT NULL
    );
    CREATE TABLE IF NOT EXISTS users (
      id TEXT PRIMARY KEY,
      name TEXT NOT NULL,
      email TEXT NOT NULL UNIQUE,
      password_hash TEXT NOT NULL,
      role TEXT NOT NULL DEFAULT 'user' CHECK (role IN ('user', 'admin')),
      accepted_terms_at TEXT NOT NULL,
      balance INTEGER NOT NULL DEFAULT 0 CHECK (balance >= 0),
      streak_days INTEGER NOT NULL DEFAULT 0,
      longest_streak INTEGER NOT NULL DEFAULT 0,
      last_daily_claim_date TEXT,
      created_at TEXT NOT NULL
    );
    CREATE TABLE IF NOT EXISTS sessions (
      token_hash TEXT PRIMARY KEY,
      user_id TEXT NOT NULL,
      expires_at INTEGER NOT NULL,
      created_at TEXT NOT NULL,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
    CREATE TABLE IF NOT EXISTS password_resets (
      code_hash TEXT PRIMARY KEY,
      user_id TEXT NOT NULL,
      expires_at INTEGER NOT NULL,
      used_at TEXT,
      created_at TEXT NOT NULL,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
    CREATE TABLE IF NOT EXISTS store_items (
      id TEXT PRIMARY KEY,
      category TEXT NOT NULL,
      name TEXT NOT NULL,
      description TEXT NOT NULL,
      price INTEGER NOT NULL CHECK (price >= 0),
      is_active INTEGER NOT NULL DEFAULT 1,
      is_featured INTEGER NOT NULL DEFAULT 0,
      asset_key TEXT NOT NULL,
      updated_at TEXT NOT NULL
    );
    CREATE TABLE IF NOT EXISTS user_purchases (
      user_id TEXT NOT NULL,
      item_id TEXT NOT NULL,
      price_paid INTEGER NOT NULL,
      purchased_at TEXT NOT NULL,
      PRIMARY KEY (user_id, item_id),
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
      FOREIGN KEY (item_id) REFERENCES store_items(id) ON DELETE CASCADE
    );
    CREATE TABLE IF NOT EXISTS transactions (
      id TEXT PRIMARY KEY,
      user_id TEXT NOT NULL,
      amount INTEGER NOT NULL,
      balance_after INTEGER NOT NULL,
      kind TEXT NOT NULL,
      description TEXT NOT NULL,
      idempotency_key TEXT UNIQUE,
      created_at TEXT NOT NULL,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
    CREATE TABLE IF NOT EXISTS missions (
      id TEXT PRIMARY KEY,
      title TEXT NOT NULL,
      description TEXT NOT NULL,
      kind TEXT NOT NULL CHECK (kind IN ('daily', 'weekly', 'achievement', 'event')),
      action_key TEXT NOT NULL,
      reward_nc INTEGER NOT NULL CHECK (reward_nc >= 0),
      target_count INTEGER NOT NULL CHECK (target_count >= 1),
      is_active INTEGER NOT NULL DEFAULT 1,
      expires_at TEXT,
      created_at TEXT NOT NULL
    );
    CREATE TABLE IF NOT EXISTS user_mission_claims (
      user_id TEXT NOT NULL,
      mission_id TEXT NOT NULL,
      period_key TEXT NOT NULL,
      reward_nc INTEGER NOT NULL,
      claimed_at TEXT NOT NULL,
      PRIMARY KEY (user_id, mission_id, period_key),
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
      FOREIGN KEY (mission_id) REFERENCES missions(id) ON DELETE CASCADE
    );
    CREATE TABLE IF NOT EXISTS user_events (
      user_id TEXT NOT NULL,
      event_key TEXT NOT NULL,
      count INTEGER NOT NULL DEFAULT 0,
      updated_at TEXT NOT NULL,
      PRIMARY KEY (user_id, event_key),
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
    CREATE INDEX IF NOT EXISTS idx_tx_user_created ON transactions(user_id, created_at DESC);
    CREATE INDEX IF NOT EXISTS idx_sessions_user ON sessions(user_id);
  `);

  function runInTx<T>(fn: () => T): T {
    db.exec('BEGIN IMMEDIATE');
    try {
      const result = fn();
      db.exec('COMMIT');
      return result;
    } catch (err) {
      db.exec('ROLLBACK');
      throw err;
    }
  }

  function getSettingNumber(key: string): number {
    const row = db.prepare('SELECT value FROM settings WHERE key = ?').get(key) as { value: string } | undefined;
    const parsed = row ? Number(row.value) : NaN;
    return Number.isFinite(parsed) && parsed >= 0 ? Math.floor(parsed) : (DEFAULT_SETTINGS[key] ?? 0);
  }

  function setSettingNumber(key: string, value: number): void {
    db.prepare(
      'INSERT INTO settings(key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value',
    ).run(key, String(Math.floor(value)));
  }

  function getAllSettings(): Record<string, number> {
    const out: Record<string, number> = {};
    for (const key of Object.keys(DEFAULT_SETTINGS)) {
      out[key] = getSettingNumber(key);
    }
    return out;
  }

  // One-time seed for settings, store catalog, and missions
  const nowIso = new Date().toISOString();
  const seeded = db.prepare('SELECT value FROM server_meta WHERE key = ?').get('seed_v1') as { value: string } | undefined;
  if (!seeded) {
    runInTx(() => {
      for (const [k, v] of Object.entries(DEFAULT_SETTINGS)) {
        db.prepare('INSERT OR IGNORE INTO settings(key, value) VALUES (?, ?)').run(k, String(v));
      }
      const insItem = db.prepare(`
        INSERT OR IGNORE INTO store_items(id, category, name, description, price, is_active, is_featured, asset_key, updated_at)
        VALUES (?, ?, ?, ?, ?, 1, ?, ?, ?)
      `);
      for (const item of SEED_STORE_ITEMS) {
        insItem.run(item.id, item.category, item.name, item.description, item.price, item.is_featured, item.asset_key, nowIso);
      }
      const insMission = db.prepare(`
        INSERT OR IGNORE INTO missions(id, title, description, kind, action_key, reward_nc, target_count, is_active, expires_at, created_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, 1, NULL, ?)
      `);
      for (const m of SEED_MISSIONS) {
        insMission.run(m.id, m.title, m.description, m.kind, m.action_key, m.reward_nc, m.target_count, nowIso);
      }
      db.prepare('INSERT OR REPLACE INTO server_meta(key, value) VALUES (?, ?)').run('seed_v1', nowIso);
    });
  }

  // Admin account provisioning: password ONLY comes from server env NEXCUT_ADMIN_PASSWORD or one-time setup
  const envAdminPass = process.env.NEXCUT_ADMIN_PASSWORD?.trim() ?? '';
  if (envAdminPass.length > 0) {
    const existingAdmin = db.prepare('SELECT id FROM users WHERE email = ?').get(ADMIN_EMAIL) as { id: string } | undefined;
    const hash = hashPassword(envAdminPass);
    if (existingAdmin) {
      db.prepare("UPDATE users SET name = ?, role = 'admin', password_hash = ? WHERE id = ?").run(
        ADMIN_NAME,
        hash,
        existingAdmin.id,
      );
    } else {
      db.prepare(`
        INSERT INTO users(id, name, email, password_hash, role, accepted_terms_at, balance, streak_days, longest_streak, last_daily_claim_date, created_at)
        VALUES (?, ?, ?, ?, 'admin', ?, 0, 0, 0, NULL, ?)
      `).run(crypto.randomUUID(), ADMIN_NAME, ADMIN_EMAIL, hash, nowIso, nowIso);
    }
  }

  function isAdminConfigured(): boolean {
    if ((process.env.NEXCUT_ADMIN_PASSWORD?.trim() ?? '').length > 0) return true;
    const row = db.prepare('SELECT password_hash FROM users WHERE email = ?').get(ADMIN_EMAIL) as { password_hash: string } | undefined;
    return Boolean(row && row.password_hash);
  }

  function issueSession(userId: string): string {
    const token = crypto.randomBytes(32).toString('base64url');
    const tokenHash = sha256(token);
    const now = new Date();
    db.prepare('INSERT INTO sessions(token_hash, user_id, expires_at, created_at) VALUES (?, ?, ?, ?)').run(
      tokenHash,
      userId,
      now.getTime() + SESSION_TTL_MS,
      now.toISOString(),
    );
    return token;
  }

  function getUserById(id: string): UserRow | undefined {
    return db.prepare('SELECT * FROM users WHERE id = ?').get(id) as UserRow | undefined;
  }

  function applyBalanceChange(
    userId: string,
    delta: number,
    kind: string,
    description: string,
    idempotencyKey?: string,
  ): { balanceAfter: number; txId: string } {
    if (idempotencyKey) {
      const existing = db.prepare('SELECT id, balance_after FROM transactions WHERE idempotency_key = ?').get(idempotencyKey) as
        | { id: string; balance_after: number }
        | undefined;
      if (existing) {
        throw Object.assign(new Error('Operación ya registrada anteriormente.'), { statusCode: 409 });
      }
    }
    const user = getUserById(userId);
    if (!user) throw Object.assign(new Error('Usuario no encontrado.'), { statusCode: 404 });
    const nextBalance = user.balance + delta;
    if (nextBalance < 0) {
      throw Object.assign(new Error('Saldo insuficiente de NEXCOINS.'), { statusCode: 400 });
    }
    db.prepare('UPDATE users SET balance = ? WHERE id = ?').run(nextBalance, userId);
    const txId = crypto.randomUUID();
    db.prepare(`
      INSERT INTO transactions(id, user_id, amount, balance_after, kind, description, idempotency_key, created_at)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    `).run(txId, userId, delta, nextBalance, kind, description, idempotencyKey ?? null, new Date().toISOString());
    return { balanceAfter: nextBalance, txId };
  }

  function publicUser(user: UserRow) {
    const ownedRows = db.prepare('SELECT item_id FROM user_purchases WHERE user_id = ?').all(user.id) as Array<{ item_id: string }>;
    const today = todayUtc();
    const canClaimDaily = user.last_daily_claim_date !== today;
    return {
      id: user.id,
      name: user.name,
      email: user.email,
      role: user.role,
      balance: user.balance,
      streakDays: user.streak_days,
      longestStreak: user.longest_streak,
      lastDailyClaimDate: user.last_daily_claim_date,
      canClaimDaily,
      acceptedTermsAt: user.accepted_terms_at,
      createdAt: user.created_at,
      ownedItemIds: ownedRows.map((r) => r.item_id),
    };
  }

  function getProgressForMission(userId: string, mission: MissionRow): { progress: number; periodKey: string; claimed: boolean } {
    const today = todayUtc();
    const week = weekKeyUtc();
    let periodKey = 'once';
    let eventKey = mission.action_key;

    if (mission.kind === 'daily') {
      periodKey = today;
      eventKey = `${mission.action_key}:day:${today}`;
    } else if (mission.kind === 'weekly') {
      periodKey = week;
      eventKey = `${mission.action_key}:week:${week}`;
    }

    let progress = 0;
    if (mission.action_key === 'streak_days') {
      const u = getUserById(userId);
      progress = u?.streak_days ?? 0;
    } else if (mission.action_key === 'tool_used_any') {
      const row = db
        .prepare("SELECT COUNT(*) AS cnt FROM user_events WHERE user_id = ? AND event_key LIKE 'tool_used:%'")
        .get(userId) as { cnt: number };
      progress = row?.cnt ?? 0;
    } else {
      const row = db
        .prepare('SELECT count FROM user_events WHERE user_id = ? AND event_key = ?')
        .get(userId, eventKey) as { count: number } | undefined;
      progress = row?.count ?? 0;
    }

    const claim = db
      .prepare('SELECT 1 AS ok FROM user_mission_claims WHERE user_id = ? AND mission_id = ? AND period_key = ?')
      .get(userId, mission.id, periodKey);

    return { progress, periodKey, claimed: Boolean(claim) };
  }

  function buildRewardsStatus(user: UserRow) {
    const today = todayUtc();
    const yesterday = addDaysUtc(today, -1);
    const settings = getAllSettings();
    const alreadyClaimedToday = user.last_daily_claim_date === today;
    const effectiveStreak = alreadyClaimedToday
      ? user.streak_days
      : user.last_daily_claim_date === yesterday
        ? user.streak_days
        : 0;
    const nextDay = alreadyClaimedToday ? effectiveStreak : (effectiveStreak % 30) + 1;
    const calendar = Array.from({ length: 30 }, (_, idx) => {
      const day = idx + 1;
      const bonus =
        day === 7
          ? settings.streak_7_bonus_nc
          : day === 15
            ? settings.streak_15_bonus_nc
            : day === 30
              ? settings.streak_30_bonus_nc
              : 0;
      const completed = alreadyClaimedToday
        ? day <= ((user.streak_days - 1) % 30) + 1
        : day <= effectiveStreak % 30;
      return {
        day,
        rewardNc: settings.daily_reward_nc,
        bonusNc: bonus,
        totalNc: settings.daily_reward_nc + bonus,
        claimed: completed,
        isToday: !alreadyClaimedToday && day === nextDay,
        isMilestone: bonus > 0,
      };
    });

    return {
      todayUtc: today,
      claimedToday: alreadyClaimedToday,
      streakDays: user.streak_days,
      longestStreak: user.longest_streak,
      nextDayNumber: nextDay,
      dailyRewardNc: settings.daily_reward_nc,
      bonuses: {
        day7: settings.streak_7_bonus_nc,
        day15: settings.streak_15_bonus_nc,
        day30: settings.streak_30_bonus_nc,
      },
      actionRewards: {
        newProject: settings.reward_new_project_nc,
        exportVideo: settings.reward_export_video_nc,
        firstTool: settings.reward_first_tool_nc,
        shareProject: settings.reward_share_project_nc,
      },
      calendar,
    };
  }

  function extractToken(req: Request): string | null {
    const auth = req.headers.authorization;
    if (!auth || !auth.startsWith('Bearer ')) return null;
    const token = auth.slice(7).trim();
    return token.length > 0 ? token : null;
  }

  function optionalAuth(req: AuthedRequest, _res: Response, next: NextFunction): void {
    const token = extractToken(req);
    if (!token) {
      next();
      return;
    }
    const tokenHash = sha256(token);
    const session = db.prepare('SELECT user_id, expires_at FROM sessions WHERE token_hash = ?').get(tokenHash) as
      | { user_id: string; expires_at: number }
      | undefined;
    if (session && session.expires_at > Date.now()) {
      const user = getUserById(session.user_id);
      if (user) {
        req.authUser = user;
        req.authTokenHash = tokenHash;
      }
    }
    next();
  }

  function requireAuth(req: AuthedRequest, res: Response, next: NextFunction): void {
    optionalAuth(req, res, () => {
      if (!req.authUser) {
        res.status(401).json({ error: 'Inicia sesión para continuar.' });
        return;
      }
      next();
    });
  }

  function requireAdmin(req: AuthedRequest, res: Response, next: NextFunction): void {
    requireAuth(req, res, () => {
      if (!req.authUser || req.authUser.role !== 'admin') {
        res.status(403).json({ error: 'Se requieren permisos de administrador.' });
        return;
      }
      next();
    });
  }

  const router = express.Router();
  router.use(express.json({ limit: '128kb' }));

  // ── Auth ──────────────────────────────────────────────────────────────────

  router.get('/auth/admin-status', (_req, res) => {
    res.json({
      email: ADMIN_EMAIL,
      configured: isAdminConfigured(),
      envOverride: (process.env.NEXCUT_ADMIN_PASSWORD?.trim() ?? '').length > 0,
    });
  });

  // First-run one-time admin setup (only allowed if NEXCUT_ADMIN_PASSWORD is unset AND admin has no password yet)
  router.post('/auth/admin-setup', authRateLimit(10, 15 * 60 * 1000), (req, res) => {
    if (isAdminConfigured()) {
      res.status(409).json({ error: 'La cuenta de administrador ya está configurada en el servidor.' });
      return;
    }
    const password = typeof req.body?.password === 'string' ? req.body.password : '';
    if (password.length < 8 || password.length > 128) {
      res.status(400).json({ error: 'La contraseña debe tener al menos 8 caracteres.' });
      return;
    }
    const now = new Date().toISOString();
    const userId = runInTx(() => {
      const existing = db.prepare('SELECT id, password_hash FROM users WHERE email = ?').get(ADMIN_EMAIL) as
        | { id: string; password_hash: string }
        | undefined;
      if (existing && existing.password_hash) {
        throw Object.assign(new Error('La cuenta de administrador ya fue configurada.'), { statusCode: 409 });
      }
      const hash = hashPassword(password);
      if (existing) {
        db.prepare("UPDATE users SET name = ?, role = 'admin', password_hash = ? WHERE id = ?").run(
          ADMIN_NAME,
          hash,
          existing.id,
        );
        return existing.id;
      }
      const id = crypto.randomUUID();
      db.prepare(`
        INSERT INTO users(id, name, email, password_hash, role, accepted_terms_at, balance, streak_days, longest_streak, last_daily_claim_date, created_at)
        VALUES (?, ?, ?, ?, 'admin', ?, 0, 0, 0, NULL, ?)
      `).run(id, ADMIN_NAME, ADMIN_EMAIL, hash, now, now);
      return id;
    });
    const token = issueSession(userId);
    const user = getUserById(userId)!;
    res.status(201).json({ token, user: publicUser(user) });
  });

  router.post('/auth/register', authRateLimit(15, 15 * 60 * 1000), (req, res) => {
    const name = cleanText(req.body?.name, 60);
    const email = normalizeEmail(req.body?.email);
    const password = typeof req.body?.password === 'string' ? req.body.password : '';
    const acceptedTerms = req.body?.acceptedTerms === true;

    if (name.length < 2) {
      res.status(400).json({ error: 'Escribe tu nombre (mínimo 2 caracteres).' });
      return;
    }
    if (!isValidEmail(email)) {
      res.status(400).json({ error: 'Introduce un correo electrónico válido.' });
      return;
    }
    if (email === ADMIN_EMAIL) {
      res.status(403).json({ error: 'Este correo está reservado para la cuenta oficial de administrador.' });
      return;
    }
    if (password.length < 8 || password.length > 128) {
      res.status(400).json({ error: 'La contraseña debe tener entre 8 y 128 caracteres.' });
      return;
    }
    if (!acceptedTerms) {
      res.status(400).json({ error: 'Debes aceptar los términos y condiciones para registrarte.' });
      return;
    }

    const exists = db.prepare('SELECT 1 FROM users WHERE email = ?').get(email);
    if (exists) {
      res.status(409).json({ error: 'Ya existe una cuenta registrada con ese correo electrónico.' });
      return;
    }

    const now = new Date().toISOString();
    const id = crypto.randomUUID();
    const hash = hashPassword(password);
    runInTx(() => {
      db.prepare(`
        INSERT INTO users(id, name, email, password_hash, role, accepted_terms_at, balance, streak_days, longest_streak, last_daily_claim_date, created_at)
        VALUES (?, ?, ?, ?, 'user', ?, 0, 0, 0, NULL, ?)
      `).run(id, name, email, hash, `${now}|v${TERMS_VERSION}`, now);
    });

    const token = issueSession(id);
    const user = getUserById(id)!;
    res.status(201).json({ token, user: publicUser(user) });
  });

  router.post('/auth/login', authRateLimit(20, 15 * 60 * 1000), (req, res) => {
    const email = normalizeEmail(req.body?.email);
    const password = typeof req.body?.password === 'string' ? req.body.password : '';
    if (!isValidEmail(email) || password.length === 0) {
      res.status(400).json({ error: 'Introduce tu correo electrónico y contraseña.' });
      return;
    }
    const user = db.prepare('SELECT * FROM users WHERE email = ?').get(email) as UserRow | undefined;
    if (!user || !verifyPassword(password, user.password_hash)) {
      res.status(401).json({ error: 'Correo o contraseña incorrectos.' });
      return;
    }
    const token = issueSession(user.id);
    res.json({ token, user: publicUser(user) });
  });

  router.post('/auth/logout', optionalAuth, (req: AuthedRequest, res) => {
    if (req.authTokenHash) {
      db.prepare('DELETE FROM sessions WHERE token_hash = ?').run(req.authTokenHash);
    }
    res.json({ ok: true });
  });

  router.get('/auth/me', requireAuth, (req: AuthedRequest, res) => {
    const user = getUserById(req.authUser!.id)!;
    res.json({ user: publicUser(user), rewards: buildRewardsStatus(user) });
  });

  router.post('/auth/forgot-password', authRateLimit(8, 15 * 60 * 1000), (req, res) => {
    const email = normalizeEmail(req.body?.email);
    if (!isValidEmail(email)) {
      res.status(400).json({ error: 'Introduce un correo electrónico válido.' });
      return;
    }
    const user = db.prepare('SELECT id FROM users WHERE email = ?').get(email) as { id: string } | undefined;
    if (user) {
      const code = String(crypto.randomInt(100000, 999999));
      const now = Date.now();
      db.prepare('INSERT INTO password_resets(code_hash, user_id, expires_at, used_at, created_at) VALUES (?, ?, ?, NULL, ?)').run(
        sha256(`${user.id}:${code}`),
        user.id,
        now + RESET_CODE_TTL_MS,
        new Date(now).toISOString(),
      );
    }
    // Always return the same neutral message so attackers cannot enumerate accounts
    res.json({
      ok: true,
      message: 'Si el correo existe, se generó un código temporal válido durante 15 minutos. Si no tienes correo configurado, solicítaselo al administrador de NEXCUT.',
    });
  });

  router.post('/auth/reset-password', authRateLimit(12, 15 * 60 * 1000), (req, res) => {
    const email = normalizeEmail(req.body?.email);
    const code = cleanText(req.body?.code, 12);
    const newPassword = typeof req.body?.newPassword === 'string' ? req.body.newPassword : '';
    if (!isValidEmail(email) || !/^\d{6}$/.test(code) || newPassword.length < 8 || newPassword.length > 128) {
      res.status(400).json({ error: 'Verifica el correo, el código de 6 dígitos y la nueva contraseña (mín. 8 caracteres).' });
      return;
    }
    const user = db.prepare('SELECT id FROM users WHERE email = ?').get(email) as { id: string } | undefined;
    if (!user) {
      res.status(400).json({ error: 'Código inválido o expirado.' });
      return;
    }
    const codeHash = sha256(`${user.id}:${code}`);
    runInTx(() => {
      const row = db
        .prepare('SELECT expires_at, used_at FROM password_resets WHERE code_hash = ? AND user_id = ?')
        .get(codeHash, user.id) as { expires_at: number; used_at: string | null } | undefined;
      if (!row || row.used_at || row.expires_at < Date.now()) {
        throw Object.assign(new Error('Código inválido o expirado.'), { statusCode: 400 });
      }
      db.prepare('UPDATE password_resets SET used_at = ? WHERE code_hash = ?').run(new Date().toISOString(), codeHash);
      db.prepare('UPDATE users SET password_hash = ? WHERE id = ?').run(hashPassword(newPassword), user.id);
      db.prepare('DELETE FROM sessions WHERE user_id = ?').run(user.id);
    });
    res.json({ ok: true, message: 'Contraseña actualizada correctamente. Ya puedes iniciar sesión.' });
  });

  // ── Rewards & Daily Streak ────────────────────────────────────────────────

  router.get('/rewards/status', requireAuth, (req: AuthedRequest, res) => {
    const user = getUserById(req.authUser!.id)!;
    res.json(buildRewardsStatus(user));
  });

  router.post('/rewards/claim-daily', requireAuth, (req: AuthedRequest, res) => {
    const userId = req.authUser!.id;
    const today = todayUtc();
    const yesterday = addDaysUtc(today, -1);

    const result = runInTx(() => {
      const user = getUserById(userId)!;
      if (user.last_daily_claim_date === today) {
        throw Object.assign(new Error('Ya reclamaste tu recompensa diaria hoy. Vuelve mañana.'), { statusCode: 409 });
      }
      const settings = getAllSettings();
      const nextStreak = user.last_daily_claim_date === yesterday ? user.streak_days + 1 : 1;
      const longest = Math.max(user.longest_streak, nextStreak);
      const baseNc = settings.daily_reward_nc;

      let bonusNc = 0;
      let bonusLabel = '';
      if (nextStreak === 7) {
        bonusNc = settings.streak_7_bonus_nc;
        bonusLabel = 'Bonificación racha 7 días';
      } else if (nextStreak === 15) {
        bonusNc = settings.streak_15_bonus_nc;
        bonusLabel = 'Bonificación racha 15 días';
      } else if (nextStreak === 30) {
        bonusNc = settings.streak_30_bonus_nc;
        bonusLabel = 'Bonificación racha 30 días';
      }

      db.prepare('UPDATE users SET streak_days = ?, longest_streak = ?, last_daily_claim_date = ? WHERE id = ?').run(
        nextStreak,
        longest,
        today,
        userId,
      );

      let latest = applyBalanceChange(
        userId,
        baseNc,
        'daily_reward',
        `Recompensa diaria (día ${nextStreak})`,
        `daily:${userId}:${today}`,
      );

      if (bonusNc > 0) {
        latest = applyBalanceChange(
          userId,
          bonusNc,
          'streak_bonus',
          bonusLabel,
          `streak_bonus:${userId}:${nextStreak}:${today}`,
        );
      }

      return {
        grantedNc: baseNc,
        bonusNc,
        totalGrantedNc: baseNc + bonusNc,
        streakDays: nextStreak,
        balance: latest.balanceAfter,
      };
    });

    const refreshed = getUserById(userId)!;
    res.json({ ...result, rewards: buildRewardsStatus(refreshed), user: publicUser(refreshed) });
  });

  // ── Missions, Challenges, Achievements & Events ───────────────────────────

  router.get('/missions', requireAuth, (req: AuthedRequest, res) => {
    const userId = req.authUser!.id;
    const rows = db
      .prepare('SELECT * FROM missions WHERE is_active = 1 ORDER BY kind, reward_nc DESC')
      .all() as MissionRow[];
    const now = Date.now();
    const list = rows
      .filter((m) => !m.expires_at || Date.parse(m.expires_at) > now)
      .map((m) => {
        const st = getProgressForMission(userId, m);
        return {
          id: m.id,
          title: m.title,
          description: m.description,
          kind: m.kind,
          actionKey: m.action_key,
          rewardNc: m.reward_nc,
          targetCount: m.target_count,
          progress: Math.min(st.progress, m.target_count),
          claimed: st.claimed,
          canClaim: !st.claimed && st.progress >= m.target_count,
          expiresAt: m.expires_at,
        };
      });
    res.json({ missions: list });
  });

  router.post('/missions/:id/claim', requireAuth, (req: AuthedRequest, res) => {
    const userId = req.authUser!.id;
    const missionId = cleanText(req.params.id, 80);

    const out = runInTx(() => {
      const mission = db.prepare('SELECT * FROM missions WHERE id = ? AND is_active = 1').get(missionId) as MissionRow | undefined;
      if (!mission) throw Object.assign(new Error('Misión no disponible.'), { statusCode: 404 });
      if (mission.expires_at && Date.parse(mission.expires_at) <= Date.now()) {
        throw Object.assign(new Error('Esta misión o evento ya ha finalizado.'), { statusCode: 400 });
      }
      const st = getProgressForMission(userId, mission);
      if (st.claimed) throw Object.assign(new Error('Ya reclamaste esta recompensa.'), { statusCode: 409 });
      if (st.progress < mission.target_count) {
        throw Object.assign(new Error('Todavía no completaste los requisitos de esta misión.'), { statusCode: 400 });
      }
      db.prepare(`
        INSERT INTO user_mission_claims(user_id, mission_id, period_key, reward_nc, claimed_at)
        VALUES (?, ?, ?, ?, ?)
      `).run(userId, mission.id, st.periodKey, mission.reward_nc, new Date().toISOString());

      const { balanceAfter } = applyBalanceChange(
        userId,
        mission.reward_nc,
        `mission_${mission.kind}`,
        mission.title,
        `mission:${userId}:${mission.id}:${st.periodKey}`,
      );
      return { rewardNc: mission.reward_nc, balance: balanceAfter };
    });

    res.json(out);
  });

  // Track real editor actions and award server-validated NEXCOINS with anti-spam limits
  router.post('/events/track', requireAuth, (req: AuthedRequest, res) => {
    const userId = req.authUser!.id;
    const action = cleanText(req.body?.action, 40);
    const detail = cleanText(req.body?.detail, 80).replace(/[^a-zA-Z0-9_.:-]/g, '_');
    const clientEventId = cleanText(req.body?.eventId, 100);
    const allowed = new Set(['project_created', 'video_exported', 'project_shared', 'tool_used']);
    if (!allowed.has(action)) {
      res.status(400).json({ error: 'Acción no válida.' });
      return;
    }

    const today = todayUtc();
    const week = weekKeyUtc();
    const now = new Date().toISOString();

    const bumpEvent = (key: string) => {
      db.prepare(`
        INSERT INTO user_events(user_id, event_key, count, updated_at)
        VALUES (?, ?, 1, ?)
        ON CONFLICT(user_id, event_key) DO UPDATE SET count = count + 1, updated_at = excluded.updated_at
      `).run(userId, key, now);
    };

    const result = runInTx(() => {
      const settings = getAllSettings();
      let grantedNc = 0;
      let label = '';

      if (action === 'tool_used') {
        if (!detail) {
          return { grantedNc: 0, balance: getUserById(userId)!.balance, label: '' };
        }
        const toolKey = `tool_used:${detail}`;
        const existing = db.prepare('SELECT count FROM user_events WHERE user_id = ? AND event_key = ?').get(userId, toolKey) as
          | { count: number }
          | undefined;
        if (!existing) {
          bumpEvent(toolKey);
          grantedNc = settings.reward_first_tool_nc;
          label = `Primera vez usando herramienta: ${detail}`;
          if (grantedNc > 0) {
            applyBalanceChange(userId, grantedNc, 'tool_first_use', label, `tool:${userId}:${detail}`);
          }
        }
        return { grantedNc, balance: getUserById(userId)!.balance, label };
      }

      const dayKey = `${action}:day:${today}`;
      const weekKey = `${action}:week:${week}`;
      const dayRow = db.prepare('SELECT count FROM user_events WHERE user_id = ? AND event_key = ?').get(userId, dayKey) as
        | { count: number }
        | undefined;
      const dayCount = dayRow?.count ?? 0;

      // Deduplicate repeated retries using clientEventId
      const idempKey = clientEventId ? `evt:${userId}:${action}:${clientEventId}` : undefined;
      if (idempKey) {
        const dup = db.prepare('SELECT 1 FROM transactions WHERE idempotency_key = ?').get(idempKey);
        if (dup) {
          return { grantedNc: 0, balance: getUserById(userId)!.balance, label: '' };
        }
      }

      bumpEvent(action);
      bumpEvent(dayKey);
      bumpEvent(weekKey);

      const cap =
        action === 'project_created'
          ? settings.daily_project_cap
          : action === 'video_exported'
            ? settings.daily_export_cap
            : settings.daily_share_cap;

      const reward =
        action === 'project_created'
          ? settings.reward_new_project_nc
          : action === 'video_exported'
            ? settings.reward_export_video_nc
            : settings.reward_share_project_nc;

      if (dayCount < cap && reward > 0) {
        grantedNc = reward;
        label =
          action === 'project_created'
            ? 'Nuevo proyecto creado'
            : action === 'video_exported'
              ? 'Vídeo exportado'
              : 'Proyecto compartido';
        applyBalanceChange(userId, grantedNc, action, label, idempKey);
      }

      return { grantedNc, balance: getUserById(userId)!.balance, label };
    });

    res.json(result);
  });

  // ── Store & Purchases ─────────────────────────────────────────────────────

  router.get('/store/items', optionalAuth, (req: AuthedRequest, res) => {
    const category = cleanText(req.query.category, 40);
    const items = category
      ? (db.prepare('SELECT * FROM store_items WHERE is_active = 1 AND category = ? ORDER BY is_featured DESC, price ASC').all(category) as StoreItemRow[])
      : (db.prepare('SELECT * FROM store_items WHERE is_active = 1 ORDER BY is_featured DESC, category, price ASC').all() as StoreItemRow[]);

    const ownedSet = new Set<string>();
    if (req.authUser) {
      const owned = db.prepare('SELECT item_id FROM user_purchases WHERE user_id = ?').all(req.authUser.id) as Array<{ item_id: string }>;
      for (const r of owned) ownedSet.add(r.item_id);
    }

    res.json({
      categories: STORE_CATEGORIES,
      items: items.map((i) => ({
        id: i.id,
        category: i.category,
        name: i.name,
        description: i.description,
        price: i.price,
        isActive: i.is_active === 1,
        isFeatured: i.is_featured === 1,
        assetKey: i.asset_key,
        owned: ownedSet.has(i.id),
      })),
    });
  });

  router.get('/store/owned', requireAuth, (req: AuthedRequest, res) => {
    const rows = db
      .prepare(`
        SELECT s.*, p.price_paid, p.purchased_at
        FROM user_purchases p
        JOIN store_items s ON s.id = p.item_id
        WHERE p.user_id = ?
        ORDER BY p.purchased_at DESC
      `)
      .all(req.authUser!.id) as Array<StoreItemRow & { price_paid: number; purchased_at: string }>;

    res.json({
      items: rows.map((i) => ({
        id: i.id,
        category: i.category,
        name: i.name,
        description: i.description,
        price: i.price,
        pricePaid: i.price_paid,
        purchasedAt: i.purchased_at,
        assetKey: i.asset_key,
        owned: true,
      })),
    });
  });

  router.post('/store/purchase', requireAuth, (req: AuthedRequest, res) => {
    const userId = req.authUser!.id;
    const itemId = cleanText(req.body?.itemId, 80);
    if (!itemId) {
      res.status(400).json({ error: 'Artículo no válido.' });
      return;
    }

    const result = runInTx(() => {
      const item = db.prepare('SELECT * FROM store_items WHERE id = ? AND is_active = 1').get(itemId) as StoreItemRow | undefined;
      if (!item) throw Object.assign(new Error('Este artículo no está disponible en la tienda.'), { statusCode: 404 });

      const alreadyOwned = db
        .prepare('SELECT 1 FROM user_purchases WHERE user_id = ? AND item_id = ?')
        .get(userId, item.id);
      if (alreadyOwned) {
        throw Object.assign(new Error('Ya adquiriste este artículo.'), { statusCode: 409 });
      }

      // Price ALWAYS read from the server database (never from client)
      const { balanceAfter } = applyBalanceChange(
        userId,
        -item.price,
        'store_purchase',
        `Compra: ${item.name}`,
        `purchase:${userId}:${item.id}`,
      );

      db.prepare('INSERT INTO user_purchases(user_id, item_id, price_paid, purchased_at) VALUES (?, ?, ?, ?)').run(
        userId,
        item.id,
        item.price,
        new Date().toISOString(),
      );

      return { itemId: item.id, assetKey: item.asset_key, pricePaid: item.price, balance: balanceAfter };
    });

    const user = getUserById(userId)!;
    res.json({ ...result, user: publicUser(user) });
  });

  // ── Transaction History ───────────────────────────────────────────────────

  router.get('/transactions', requireAuth, (req: AuthedRequest, res) => {
    const limit = Math.min(Math.max(Number(req.query.limit) || 50, 1), 100);
    const rows = db
      .prepare('SELECT id, amount, balance_after, kind, description, created_at FROM transactions WHERE user_id = ? ORDER BY created_at DESC LIMIT ?')
      .all(req.authUser!.id, limit) as Array<{
      id: string;
      amount: number;
      balance_after: number;
      kind: string;
      description: string;
      created_at: string;
    }>;

    res.json({
      transactions: rows.map((t) => ({
        id: t.id,
        amount: t.amount,
        balanceAfter: t.balance_after,
        kind: t.kind,
        description: t.description,
        createdAt: t.created_at,
      })),
    });
  });

  // ── Admin Panel (strict RBAC: role === 'admin') ───────────────────────────

  router.get('/admin/overview', requireAdmin, (_req, res) => {
    const userCount = (db.prepare('SELECT COUNT(*) AS cnt FROM users').get() as { cnt: number }).cnt;
    const totalCoins = (db.prepare('SELECT COALESCE(SUM(balance), 0) AS total FROM users').get() as { total: number }).total;
    const storeCount = (db.prepare('SELECT COUNT(*) AS cnt FROM store_items WHERE is_active = 1').get() as { cnt: number }).cnt;
    const missionCount = (db.prepare('SELECT COUNT(*) AS cnt FROM missions WHERE is_active = 1').get() as { cnt: number }).cnt;
    res.json({
      users: userCount,
      totalCoins,
      activeStoreItems: storeCount,
      activeMissions: missionCount,
      settings: getAllSettings(),
    });
  });

  router.get('/admin/users', requireAdmin, (req, res) => {
    const q = cleanText(req.query.q, 80).toLowerCase();
    const rows = q
      ? (db
          .prepare('SELECT id, name, email, role, balance, streak_days, longest_streak, created_at FROM users WHERE lower(email) LIKE ? OR lower(name) LIKE ? ORDER BY created_at DESC LIMIT 100')
          .all(`%${q}%`, `%${q}%`) as UserRow[])
      : (db
          .prepare('SELECT id, name, email, role, balance, streak_days, longest_streak, created_at FROM users ORDER BY created_at DESC LIMIT 100')
          .all() as UserRow[]);
    res.json({
      users: rows.map((u) => ({
        id: u.id,
        name: u.name,
        email: u.email,
        role: u.role,
        balance: u.balance,
        streakDays: u.streak_days,
        longestStreak: u.longest_streak,
        createdAt: u.created_at,
      })),
    });
  });

  router.post('/admin/users/:id/grant-coins', requireAdmin, (req: AuthedRequest, res) => {
    const targetId = cleanText(req.params.id, 80);
    const amount = toSafeInt(req.body?.amount, -1_000_000, 1_000_000);
    const reason = cleanText(req.body?.reason, 120) || 'Ajuste del administrador';
    if (amount === null || amount === 0) {
      res.status(400).json({ error: 'Indica una cantidad entera distinta de cero.' });
      return;
    }
    const result = runInTx(() =>
      applyBalanceChange(targetId, amount, amount > 0 ? 'admin_grant' : 'admin_adjust', reason),
    );
    res.json({ ok: true, balance: result.balanceAfter });
  });

  router.post('/admin/users/:id/reset-code', requireAdmin, (req, res) => {
    const targetId = cleanText(req.params.id, 80);
    const target = getUserById(targetId);
    if (!target) {
      res.status(404).json({ error: 'Usuario no encontrado.' });
      return;
    }
    const code = String(crypto.randomInt(100000, 999999));
    const now = Date.now();
    db.prepare('INSERT INTO password_resets(code_hash, user_id, expires_at, used_at, created_at) VALUES (?, ?, ?, NULL, ?)').run(
      sha256(`${target.id}:${code}`),
      target.id,
      now + RESET_CODE_TTL_MS,
      new Date(now).toISOString(),
    );
    res.json({ ok: true, email: target.email, code, expiresInMinutes: 15 });
  });

  router.post('/admin/gift-all', requireAdmin, (req, res) => {
    const amount = toSafeInt(req.body?.amount, 1, 500_000);
    const reason = cleanText(req.body?.reason, 120) || 'Regalo especial de NEXCUT';
    if (amount === null) {
      res.status(400).json({ error: 'Indica una cantidad válida entre 1 y 500.000 NC.' });
      return;
    }
    const recipients = runInTx(() => {
      const users = db.prepare('SELECT id FROM users').all() as Array<{ id: string }>;
      for (const u of users) {
        applyBalanceChange(u.id, amount, 'special_gift', reason);
      }
      return users.length;
    });
    res.json({ ok: true, recipients, amount });
  });

  router.get('/admin/store/items', requireAdmin, (_req, res) => {
    const items = db.prepare('SELECT * FROM store_items ORDER BY category, price ASC').all() as StoreItemRow[];
    res.json({
      items: items.map((i) => ({
        id: i.id,
        category: i.category,
        name: i.name,
        description: i.description,
        price: i.price,
        isActive: i.is_active === 1,
        isFeatured: i.is_featured === 1,
        assetKey: i.asset_key,
      })),
    });
  });

  router.post('/admin/store/items', requireAdmin, (req, res) => {
    const category = cleanText(req.body?.category, 40) as StoreCategory;
    const name = cleanText(req.body?.name, 80);
    const description = cleanText(req.body?.description, 220);
    const price = toSafeInt(req.body?.price, 0, 10_000_000);
    const assetKey = cleanText(req.body?.assetKey, 80) || `custom.${Date.now()}`;
    const isFeatured = req.body?.isFeatured === true ? 1 : 0;

    if (!STORE_CATEGORIES.includes(category) || name.length < 2 || price === null) {
      res.status(400).json({ error: 'Revisa categoría, nombre y precio válido en NC.' });
      return;
    }
    const id = `${category}-${crypto.randomUUID().slice(0, 8)}`;
    db.prepare(`
      INSERT INTO store_items(id, category, name, description, price, is_active, is_featured, asset_key, updated_at)
      VALUES (?, ?, ?, ?, ?, 1, ?, ?, ?)
    `).run(id, category, name, description, price, isFeatured, assetKey, new Date().toISOString());
    res.status(201).json({ ok: true, id });
  });

  router.patch('/admin/store/items/:id', requireAdmin, (req, res) => {
    const id = cleanText(req.params.id, 80);
    const existing = db.prepare('SELECT * FROM store_items WHERE id = ?').get(id) as StoreItemRow | undefined;
    if (!existing) {
      res.status(404).json({ error: 'Artículo no encontrado.' });
      return;
    }
    const price = req.body?.price !== undefined ? toSafeInt(req.body.price, 0, 10_000_000) : existing.price;
    if (price === null) {
      res.status(400).json({ error: 'Precio inválido.' });
      return;
    }
    const name = req.body?.name !== undefined ? cleanText(req.body.name, 80) || existing.name : existing.name;
    const description =
      req.body?.description !== undefined ? cleanText(req.body.description, 220) : existing.description;
    const isActive = req.body?.isActive !== undefined ? (req.body.isActive ? 1 : 0) : existing.is_active;
    const isFeatured = req.body?.isFeatured !== undefined ? (req.body.isFeatured ? 1 : 0) : existing.is_featured;

    db.prepare(`
      UPDATE store_items SET name = ?, description = ?, price = ?, is_active = ?, is_featured = ?, updated_at = ? WHERE id = ?
    `).run(name, description, price, isActive, isFeatured, new Date().toISOString(), id);
    res.json({ ok: true });
  });

  router.get('/admin/missions', requireAdmin, (_req, res) => {
    const rows = db.prepare('SELECT * FROM missions ORDER BY created_at DESC').all() as MissionRow[];
    res.json({
      missions: rows.map((m) => ({
        id: m.id,
        title: m.title,
        description: m.description,
        kind: m.kind,
        actionKey: m.action_key,
        rewardNc: m.reward_nc,
        targetCount: m.target_count,
        isActive: m.is_active === 1,
        expiresAt: m.expires_at,
      })),
    });
  });

  router.post('/admin/missions', requireAdmin, (req, res) => {
    const title = cleanText(req.body?.title, 80);
    const description = cleanText(req.body?.description, 220);
    const kind = cleanText(req.body?.kind, 20);
    const actionKey = cleanText(req.body?.actionKey, 40) || 'video_exported';
    const rewardNc = toSafeInt(req.body?.rewardNc, 1, 500_000);
    const targetCount = toSafeInt(req.body?.targetCount, 1, 100);
    const expiresAt = typeof req.body?.expiresAt === 'string' && req.body.expiresAt.trim() ? req.body.expiresAt.trim() : null;

    if (title.length < 3 || !['daily', 'weekly', 'achievement', 'event'].includes(kind) || rewardNc === null || targetCount === null) {
      res.status(400).json({ error: 'Datos de misión o evento inválidos.' });
      return;
    }
    const id = `${kind}-${crypto.randomUUID().slice(0, 8)}`;
    db.prepare(`
      INSERT INTO missions(id, title, description, kind, action_key, reward_nc, target_count, is_active, expires_at, created_at)
      VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, ?)
    `).run(id, title, description, kind, actionKey, rewardNc, targetCount, expiresAt, new Date().toISOString());
    res.status(201).json({ ok: true, id });
  });

  router.patch('/admin/missions/:id', requireAdmin, (req, res) => {
    const id = cleanText(req.params.id, 80);
    const existing = db.prepare('SELECT * FROM missions WHERE id = ?').get(id) as MissionRow | undefined;
    if (!existing) {
      res.status(404).json({ error: 'Misión no encontrada.' });
      return;
    }
    const rewardNc = req.body?.rewardNc !== undefined ? toSafeInt(req.body.rewardNc, 0, 500_000) : existing.reward_nc;
    const targetCount = req.body?.targetCount !== undefined ? toSafeInt(req.body.targetCount, 1, 100) : existing.target_count;
    if (rewardNc === null || targetCount === null) {
      res.status(400).json({ error: 'Valores inválidos.' });
      return;
    }
    const isActive = req.body?.isActive !== undefined ? (req.body.isActive ? 1 : 0) : existing.is_active;
    const title = req.body?.title !== undefined ? cleanText(req.body.title, 80) || existing.title : existing.title;
    const description =
      req.body?.description !== undefined ? cleanText(req.body.description, 220) : existing.description;

    db.prepare('UPDATE missions SET title = ?, description = ?, reward_nc = ?, target_count = ?, is_active = ? WHERE id = ?').run(
      title,
      description,
      rewardNc,
      targetCount,
      isActive,
      id,
    );
    res.json({ ok: true });
  });

  router.get('/admin/settings', requireAdmin, (_req, res) => {
    res.json({ settings: getAllSettings() });
  });

  router.patch('/admin/settings', requireAdmin, (req, res) => {
    const body = (req.body ?? {}) as Record<string, unknown>;
    runInTx(() => {
      for (const key of Object.keys(DEFAULT_SETTINGS)) {
        if (body[key] !== undefined) {
          const val = toSafeInt(body[key], 0, 1_000_000);
          if (val !== null) setSettingNumber(key, val);
        }
      }
    });
    res.json({ ok: true, settings: getAllSettings() });
  });

  // Clean error handler returning safe JSON messages
  router.use((err: Error & { statusCode?: number }, _req: Request, res: Response, _next: NextFunction) => {
    const status = err.statusCode && err.statusCode >= 400 && err.statusCode < 600 ? err.statusCode : 500;
    if (status >= 500) {
      console.error('NEXCUT economy API error:', err.message);
    }
    res.status(status).json({
      error: status >= 500 ? 'Ocurrió un error en el servidor. Inténtalo nuevamente.' : err.message,
    });
  });

  return router;
}
