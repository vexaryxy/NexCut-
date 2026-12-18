import { useEffect, useState } from 'react';
import {
  CheckCircle2,
  Download,
  ExternalLink,
  FolderGit2,
  ShieldCheck,
  Smartphone,
} from 'lucide-react';

const REPO_URL = 'https://github.com/vexaryxy/NexCut-';
const RELEASES_URL = `${REPO_URL}/releases`;
const LATEST_RELEASE_URL = `${REPO_URL}/releases/latest`;
const ACTIONS_URL = `${REPO_URL}/actions`;
const API_RELEASES_URL = 'https://api.github.com/repos/vexaryxy/NexCut-/releases';

interface ApkAsset {
  name: string;
  size: number;
  browser_download_url: string;
}

interface ReleaseInfo {
  tagName: string;
  htmlUrl: string;
  apk: ApkAsset | null;
}

function formatMb(bytes: number): string {
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function App() {
  const [release, setRelease] = useState<ReleaseInfo | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    fetch(API_RELEASES_URL)
      .then((res) => (res.ok ? res.json() : []))
      .then((list: Array<{ tag_name?: string; html_url?: string; assets?: ApkAsset[] }>) => {
        if (!active || !Array.isArray(list) || list.length === 0) return;
        const first = list[0];
        const apk =
          first.assets?.find((a) => a.name.toLowerCase().endsWith('.apk')) ?? null;
        setRelease({
          tagName: first.tag_name || 'latest',
          htmlUrl: first.html_url || RELEASES_URL,
          apk,
        });
      })
      .catch(() => {
        // Fallback silently to direct GitHub links
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  const primaryHref = release?.apk?.browser_download_url ?? LATEST_RELEASE_URL;

  return (
    <div className="min-h-screen bg-[#0D0D0D] text-white flex flex-col items-center justify-center px-4 py-10">
      <main className="w-full max-w-lg rounded-2xl border border-[#2A2A2A] bg-[#141414] p-6 sm:p-8 shadow-2xl">
        <div className="flex items-center gap-4">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-[#00CAE0]/15 border border-[#00CAE0]/40 text-[#00CAE0]">
            <Smartphone className="h-7 w-7" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-2xl font-bold tracking-tight text-white">NexCut</h1>
              <span className="rounded-md bg-[#242424] px-2 py-0.5 text-xs font-medium text-[#00CAE0]">
                {release ? release.tagName : 'Android APK'}
              </span>
            </div>
            <p className="mt-0.5 text-sm text-[#A3A3A3]">
              Instalación directa desde GitHub
            </p>
          </div>
        </div>

        <div className="mt-6 rounded-xl border border-[#262626] bg-[#1A1A1A] p-4">
          {loading ? (
            <p className="text-sm text-[#A3A3A3]">Buscando última versión en GitHub...</p>
          ) : release?.apk ? (
            <div className="flex items-center justify-between gap-3">
              <div className="min-w-0">
                <p className="truncate text-sm font-semibold text-white">
                  {release.apk.name}
                </p>
                <p className="mt-0.5 text-xs text-[#A3A3A3]">
                  Versión {release.tagName} · {formatMb(release.apk.size)} · arm64-v8a
                </p>
              </div>
              <CheckCircle2 className="h-5 w-5 shrink-0 text-[#00CAE0]" />
            </div>
          ) : (
            <div>
              <p className="text-sm font-medium text-white">
                Descarga el APK oficial desde GitHub
              </p>
              <p className="mt-1 text-xs text-[#A3A3A3]">
                Abre GitHub Releases o GitHub Actions del repositorio para obtener el archivo{' '}
                <code className="text-[#D4D4D4]">.apk</code>.
              </p>
            </div>
          )}

          <div className="mt-4 flex flex-col gap-2.5">
            <a
              href={primaryHref}
              target="_blank"
              rel="noopener noreferrer"
              className="flex h-11 w-full items-center justify-center gap-2 rounded-xl bg-[#00CAE0] px-4 text-sm font-semibold text-[#1E2129] transition hover:brightness-110"
            >
              <Download className="h-4 w-4" />
              <span>
                {release?.apk ? 'Descargar APK en GitHub' : 'Ir a Releases en GitHub'}
              </span>
            </a>

            <div className="grid grid-cols-2 gap-2">
              <a
                href={RELEASES_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="flex h-10 items-center justify-center gap-1.5 rounded-xl border border-[#2E2E2E] bg-[#242424] px-3 text-xs font-medium text-white transition hover:bg-[#2E2E2E]"
              >
                <ExternalLink className="h-3.5 w-3.5 text-[#A3A3A3]" />
                <span>Todas las versiones</span>
              </a>
              <a
                href={ACTIONS_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="flex h-10 items-center justify-center gap-1.5 rounded-xl border border-[#2E2E2E] bg-[#242424] px-3 text-xs font-medium text-white transition hover:bg-[#2E2E2E]"
              >
                <FolderGit2 className="h-3.5 w-3.5 text-[#A3A3A3]" />
                <span>Compilaciones (Actions)</span>
              </a>
            </div>
          </div>
        </div>

        <div className="mt-6 space-y-3">
          <h2 className="text-xs font-semibold uppercase tracking-wider text-[#A3A3A3]">
            Cómo instalar el APK en Android
          </h2>
          <ol className="space-y-2.5 text-sm text-[#D4D4D4]">
            <li className="flex items-start gap-2.5">
              <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-[#242424] text-xs font-semibold text-[#00CAE0]">
                1
              </span>
              <span>Pulsa el botón superior para descargar el archivo APK desde GitHub.</span>
            </li>
            <li className="flex items-start gap-2.5">
              <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-[#242424] text-xs font-semibold text-[#00CAE0]">
                2
              </span>
              <span>Abre el archivo descargado y permite la instalación de aplicaciones desde tu navegador si Android lo solicita.</span>
            </li>
            <li className="flex items-start gap-2.5">
              <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-[#242424] text-xs font-semibold text-[#00CAE0]">
                3
              </span>
              <span>Pulsa <strong>Instalar</strong> y abre <strong>NexCut</strong> en tu dispositivo (Android 10+).</span>
            </li>
          </ol>
        </div>

        <div className="mt-6 flex items-center justify-between border-t border-[#262626] pt-4 text-xs text-[#8A8B91]">
          <span className="flex items-center gap-1.5">
            <ShieldCheck className="h-4 w-4 text-[#00CAE0]" />
            Repositorio oficial en GitHub
          </span>
          <a
            href={REPO_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="text-[#00CAE0] hover:underline"
          >
            vexaryxy/NexCut-
          </a>
        </div>
      </main>
    </div>
  );
}

export default App;
