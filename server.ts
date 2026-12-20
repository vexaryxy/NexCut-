import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import express from 'express';
import { createEconomyRouter } from './server/economy.ts';

const rootDir = path.dirname(fileURLToPath(import.meta.url));
const isProduction = process.env.NODE_ENV === 'production';
const port = Number(process.env.PORT || 3000);

interface LinkRoute {
  id: string;
  path: string;
  target: string;
  statusCode?: number;
  label: string;
  description: string;
}

interface LinksConfig {
  domain: string;
  defaultStatusCode?: number;
  routes: LinkRoute[];
}

function loadRedirectMap(): Map<string, { target: string; statusCode: number }> {
  const configPath = path.join(rootDir, 'links.config.json');
  const raw = JSON.parse(fs.readFileSync(configPath, 'utf8')) as LinksConfig;
  const map = new Map<string, { target: string; statusCode: number }>();

  for (const route of raw.routes) {
    if (!route.path.startsWith('/') || !route.target.startsWith('https://')) {
      continue;
    }
    const normalized = route.path.replace(/\/+$/, '').toLowerCase();
    map.set(normalized, {
      target: route.target,
      statusCode: route.statusCode ?? raw.defaultStatusCode ?? 301,
    });
  }

  return map;
}

function isLocalHost(hostHeader: string | undefined): boolean {
  if (!hostHeader) return true;
  const hostname = hostHeader.split(':')[0]?.toLowerCase() ?? '';
  return hostname === 'localhost' || hostname === '127.0.0.1' || hostname === '::1';
}

async function startServer(): Promise<void> {
  const app = express();
  const redirectMap = loadRedirectMap();

  app.disable('x-powered-by');
  app.set('trust proxy', 1);

  // Enforce HTTPS with HTTP 301 behind a reverse proxy in production
  if (isProduction) {
    app.use((req, res, next) => {
      const forwardedProto = req.headers['x-forwarded-proto'];
      const host = req.headers.host;
      if (forwardedProto === 'http' && host && !isLocalHost(host)) {
        res.redirect(301, `https://${host}${req.originalUrl}`);
        return;
      }
      next();
    });
  }

  // Official NEXCUT short links: direct permanent HTTP 301 redirects (no intermediate page)
  app.use((req, res, next) => {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      next();
      return;
    }
    const normalizedPath = req.path.length > 1 ? req.path.replace(/\/+$/, '').toLowerCase() : '/';
    const entry = redirectMap.get(normalizedPath);
    if (!entry) {
      next();
      return;
    }

    res.setHeader('Location', entry.target);
    res.setHeader('Cache-Control', 'public, max-age=3600');
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.status(entry.statusCode).end();
  });

  // Official NEXCUT account, NEXCOINS, store, rewards, and admin REST API
  app.use('/api/v1', createEconomyRouter(rootDir));

  if (!isProduction) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      root: rootDir,
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.join(rootDir, 'dist');
    app.use(express.static(distDir));
    app.get(/.*/, (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  app.listen(port, '0.0.0.0', () => {
    console.log(`NEXCUT server listening on http://0.0.0.0:${port} (${redirectMap.size} 301 routes)`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
