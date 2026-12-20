# Sistema Oficial de Enlaces — NEXCUT

Dominio principal: `https://nexcut.com/`

## Rutas oficiales actuales (HTTP 301 permanente)

| Ruta corta | Destino exacto | Código |
| --- | --- | --- |
| `https://nexcut.com/github` | `https://github.com/VeyrionOS/` | `301` |
| `https://nexcut.com/download` | `https://github.com/VeyrionOS/NexCut-apk` | `301` |
| `https://nexcut.com/support` | `https://wa.me/5491162424280` | `301` |

## Cómo añadir nuevas rutas

1. Edita únicamente `links.config.json` en la raíz del proyecto agregando un nuevo objeto dentro de `"routes"`:

```json
{
  "id": "nueva-ruta",
  "path": "/nueva-ruta",
  "target": "https://destino-exacto.com/",
  "statusCode": 301,
  "label": "Nombre corto",
  "description": "Descripción breve"
}
```

2. Ejecuta:

```bash
npm run sync:links
```

Esto valida todas las URLs (HTTPS obligatorio, rutas únicas y código `301`) y regenera automáticamente:

- `public/_redirects` (Cloudflare Pages / Netlify)
- `vercel.json` (Vercel)
- `firebase.json` (Firebase Hosting)
- `deploy/nginx-nexcut.conf` (servidor Nginx con HTTPS y redirección de HTTP a HTTPS)

`server.ts` y la web en `web/links.ts` leen `links.config.json` directamente, por lo que no hace falta tocar código adicional.

## Despliegue en `nexcut.com`

- **Cloudflare Pages / Netlify:** despliega la salida `dist/`. El archivo `public/_redirects` aplica las redirecciones HTTP 301 directamente en el borde con HTTPS.
- **Vercel:** importa el repositorio; `vercel.json` aplica las redirecciones HTTP 301 permanentes con HTTPS automático.
- **Firebase Hosting:** ejecuta `firebase deploy --only hosting`; `firebase.json` aplica las redirecciones HTTP 301.
- **VPS / Nginx:** usa `deploy/nginx-nexcut.conf` con tu certificado SSL de `nexcut.com` (por ejemplo, Let's Encrypt) para forzar HTTPS y servir las redirecciones 301 sin página intermedia.
- **Node.js:** ejecuta `npm run build` y luego `NODE_ENV=production npm start` (`server.ts` aplica HTTPS detrás de proxy y responde HTTP 301 directo).
