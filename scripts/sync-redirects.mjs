import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const rootDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const configPath = path.join(rootDir, 'links.config.json');

const config = JSON.parse(fs.readFileSync(configPath, 'utf8'));

if (!config || typeof config.domain !== 'string' || !config.domain.startsWith('https://')) {
  throw new Error('links.config.json: "domain" must be an https:// URL');
}
if (!Array.isArray(config.routes) || config.routes.length === 0) {
  throw new Error('links.config.json: "routes" must be a non-empty array');
}

const seenPaths = new Set();
const routes = config.routes.map((route) => {
  const statusCode = route.statusCode ?? config.defaultStatusCode ?? 301;
  if (typeof route.path !== 'string' || !route.path.startsWith('/') || route.path === '/') {
    throw new Error(`Invalid route path: ${JSON.stringify(route.path)}`);
  }
  const normalizedPath = route.path.replace(/\/+$/, '');
  if (seenPaths.has(normalizedPath.toLowerCase())) {
    throw new Error(`Duplicate route path: ${normalizedPath}`);
  }
  seenPaths.add(normalizedPath.toLowerCase());

  if (typeof route.target !== 'string' || !route.target.startsWith('https://')) {
    throw new Error(`Route "${normalizedPath}" target must use https://`);
  }
  if (statusCode !== 301) {
    throw new Error(`Route "${normalizedPath}" must use HTTP 301 permanent redirect`);
  }
  return {
    id: route.id,
    path: normalizedPath,
    target: route.target,
    statusCode,
    label: route.label,
    description: route.description,
  };
});

// 1. public/_redirects (Cloudflare Pages & Netlify native edge HTTP 301)
const netlifyLines = [
  '# Generated automatically from links.config.json — do not edit manually.',
  '# Run `npm run sync:links` after adding or updating routes.',
  '',
];
for (const r of routes) {
  netlifyLines.push(`${r.path} ${r.target} ${r.statusCode}`);
  netlifyLines.push(`${r.path}/ ${r.target} ${r.statusCode}`);
}
netlifyLines.push('/* /index.html 200');
fs.mkdirSync(path.join(rootDir, 'public'), { recursive: true });
fs.writeFileSync(path.join(rootDir, 'public', '_redirects'), `${netlifyLines.join('\n')}\n`, 'utf8');

// 2. vercel.json (Vercel native HTTPS + permanent HTTP 301 redirects)
const vercelRedirects = [];
for (const r of routes) {
  vercelRedirects.push({
    source: r.path,
    destination: r.target,
    statusCode: r.statusCode,
  });
  vercelRedirects.push({
    source: `${r.path}/`,
    destination: r.target,
    statusCode: r.statusCode,
  });
}
const vercelConfig = {
  trailingSlash: false,
  redirects: vercelRedirects,
  rewrites: [{ source: '/(.*)', destination: '/index.html' }],
};
fs.writeFileSync(path.join(rootDir, 'vercel.json'), `${JSON.stringify(vercelConfig, null, 2)}\n`, 'utf8');

// 3. firebase.json (Firebase Hosting native HTTPS + HTTP 301 redirects)
const firebaseRedirects = [];
for (const r of routes) {
  firebaseRedirects.push({
    source: r.path,
    destination: r.target,
    type: r.statusCode,
  });
  firebaseRedirects.push({
    source: `${r.path}/`,
    destination: r.target,
    type: r.statusCode,
  });
}
const firebaseConfig = {
  hosting: {
    public: 'dist',
    ignore: ['firebase.json', '**/.*', '**/node_modules/**'],
    redirects: firebaseRedirects,
    rewrites: [{ source: '**', destination: '/index.html' }],
  },
};
fs.writeFileSync(path.join(rootDir, 'firebase.json'), `${JSON.stringify(firebaseConfig, null, 2)}\n`, 'utf8');

// 4. deploy/nginx-nexcut.conf (Self-hosted Nginx HTTPS + HTTP 301 redirects)
const host = new URL(config.domain).host;
const nginxLocations = routes
  .map(
    (r) => `    location ~* ^${r.path}/?$ {
        return 301 ${r.target};
    }`
  )
  .join('\n\n');

const nginxConf = `# Generated automatically from links.config.json — do not edit manually.
# Run \`npm run sync:links\` after adding or updating routes.

server {
    listen 80;
    listen [::]:80;
    server_name ${host} www.${host};
    return 301 https://${host}$request_uri;
}

server {
    listen 443 ssl http2;
    listen [::]:443 ssl http2;
    server_name www.${host};

    ssl_certificate     /etc/letsencrypt/live/${host}/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/${host}/privkey.pem;

    return 301 https://${host}$request_uri;
}

server {
    listen 443 ssl http2;
    listen [::]:443 ssl http2;
    server_name ${host};

    ssl_certificate     /etc/letsencrypt/live/${host}/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/${host}/privkey.pem;

    root /var/www/nexcut/dist;
    index index.html;

    # Official NEXCUT short links (permanent HTTP 301, no intermediate page)
${nginxLocations}

    location / {
        try_files $uri $uri/ /index.html;
    }
}
`;
fs.mkdirSync(path.join(rootDir, 'deploy'), { recursive: true });
fs.writeFileSync(path.join(rootDir, 'deploy', 'nginx-nexcut.conf'), nginxConf, 'utf8');

console.log(`Synced ${routes.length} official 301 redirect route(s) for ${config.domain}`);
