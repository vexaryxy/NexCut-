import { useEffect, useState } from 'react';
import {
  ArrowUpRight,
  Check,
  Copy,
  Download,
  ExternalLink,
  FolderGit2,
  Link2,
  MessageCircle,
} from 'lucide-react';
import {
  OFFICIAL_DOMAIN,
  OFFICIAL_LINK_BY_ID,
  OFFICIAL_ROUTES,
  getFullShortUrl,
} from './links';

const OWNER_URL = OFFICIAL_LINK_BY_ID.github?.path ?? '/github';
const DOWNLOAD_URL = OFFICIAL_LINK_BY_ID.download?.path ?? '/download';
const SUPPORT_URL = OFFICIAL_LINK_BY_ID.support?.path ?? '/support';
const REPO_URL = OFFICIAL_LINK_BY_ID.download?.target ?? 'https://github.com/VeyrionOS/NexCut-apk';
const RELEASES_URL = `${REPO_URL}/releases`;
const ACTIONS_URL = `${REPO_URL}/actions`;
const APP_VERSION = 'v31.9.0-VN';
const WEB_VERSION = '3.0-VN';
const API_RELEASES_URL = 'https://api.github.com/repos/VeyrionOS/NexCut_Apk/releases';

const LICENSE_TEXT = `NEXCUT SOFTWARE LICENSE
VEYRION — VERSION 1.0
Copyright © 2026 VEYRION. All rights reserved.

1. PROPIEDAD INTELECTUAL
NEXCUT es un proyecto de software desarrollado y personalizado bajo la identidad de VEYRION.
El nombre NEXCUT, su identidad visual, logotipos, diseños originales y materiales propios están protegidos por las leyes aplicables de propiedad intelectual.

2. PERMISO DE USO
Se permite a los usuarios descargar, instalar y utilizar NEXCUT para fines personales y comerciales, de acuerdo con las condiciones de esta licencia.

3. RESTRICCIONES
Sin autorización previa del titular de los derechos correspondientes, no se permite:
- Redistribuir copias modificadas de los componentes originales de VEYRION cuando estén protegidos por esta licencia.
- Utilizar la identidad, el nombre o los logotipos de NEXCUT para crear versiones que aparenten ser oficiales.
- Eliminar los avisos de copyright de los materiales originales de VEYRION.
- Comercializar o sublicenciar los materiales propietarios de VEYRION.

4. COMPONENTES DE TERCEROS
Los componentes, bibliotecas y códigos procedentes de terceros mantienen sus respectivas licencias originales.
Esta licencia no modifica ni sustituye los derechos concedidos por dichas licencias.

5. GARANTÍA Y RESPONSABILIDAD
NEXCUT se proporciona tal como está, sin garantías de funcionamiento ininterrumpido o ausencia de errores, en la medida permitida por la legislación aplicable.

6. DERECHOS RESERVADOS
Todos los derechos no concedidos expresamente en esta licencia quedan reservados a sus respectivos titulares.

7. AUTOR Y TITULAR DE LA IDENTIDAD
Nombre: VEYRION
Software: NEXCUT
Licencia: NEXCUT Software License
Versión: 1.0
Año: 2026
Copyright © 2026 VEYRION. All rights reserved.`;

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

const INSTALL_STEPS = [
  {
    number: '01.',
    title: 'Descarga el archivo APK',
    body: 'Pulsa el botón principal para obtener la versión más reciente publicada en GitHub Releases o en las compilaciones de Actions.',
  },
  {
    number: '02.',
    title: 'Permite la instalación',
    body: 'Abre el archivo descargado en tu teléfono y autoriza la instalación desde tu navegador o gestor de archivos si Android lo solicita.',
  },
  {
    number: '03.',
    title: 'Instala y abre NexCut',
    body: 'Confirma la instalación para empezar a editar vídeo y foto de forma local en tu dispositivo con Android 10 o superior.',
  },
];

const IDENTITY_ROWS = [
  { label: 'Nombre', value: 'VEYRION' },
  { label: 'Software', value: 'NEXCUT' },
  { label: 'Licencia', value: 'NEXCUT Software License' },
  { label: 'Versión', value: '1.0' },
  { label: 'Año', value: '2026' },
];

const LICENSE_CLAUSES = [
  {
    heading: '1. Propiedad intelectual',
    paragraphs: [
      'NEXCUT es un proyecto de software desarrollado y personalizado bajo la identidad de VEYRION.',
      'El nombre NEXCUT, su identidad visual, logotipos, diseños originales y materiales propios están protegidos por las leyes aplicables de propiedad intelectual.',
    ],
  },
  {
    heading: '2. Permiso de uso',
    paragraphs: [
      'Se permite a los usuarios descargar, instalar y utilizar NEXCUT para fines personales y comerciales, de acuerdo con las condiciones de esta licencia.',
    ],
  },
  {
    heading: '3. Restricciones',
    intro: 'Sin autorización previa del titular de los derechos correspondientes, no se permite:',
    items: [
      'Redistribuir copias modificadas de los componentes originales de VEYRION cuando estén protegidos por esta licencia.',
      'Utilizar la identidad, el nombre o los logotipos de NEXCUT para crear versiones que aparenten ser oficiales.',
      'Eliminar los avisos de copyright de los materiales originales de VEYRION.',
      'Comercializar o sublicenciar los materiales propietarios de VEYRION.',
    ],
  },
  {
    heading: '4. Componentes de terceros',
    paragraphs: [
      'Los componentes, bibliotecas y códigos procedentes de terceros mantienen sus respectivas licencias originales.',
      'Esta licencia no modifica ni sustituye los derechos concedidos por dichas licencias.',
    ],
  },
  {
    heading: '5. Garantía y responsabilidad',
    paragraphs: [
      'NEXCUT se proporciona tal como está, sin garantías de funcionamiento ininterrumpido o ausencia de errores, en la medida permitida por la legislación aplicable.',
    ],
  },
  {
    heading: '6. Derechos reservados',
    paragraphs: [
      'Todos los derechos no concedidos expresamente en esta licencia quedan reservados a sus respectivos titulares.',
    ],
  },
];

function formatMb(bytes: number): string {
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function NexCutMark({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 108 108"
      fill="none"
      aria-hidden="true"
      className={className}
    >
      <rect width="108" height="108" rx="22" fill="#000000" />
      <path
        d="M36 30H43.2L64.8 64.2V30H72V78H64.8L43.2 43.8V78H36V30Z"
        fill="#FFFFFF"
      />
    </svg>
  );
}

export function App() {
  const [release, setRelease] = useState<ReleaseInfo | null>(null);
  const [loading, setLoading] = useState(true);
  const [copied, setCopied] = useState(false);
  const [copiedLinkId, setCopiedLinkId] = useState<string | null>(null);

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
        // Fallback to direct GitHub links
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  const primaryHref = release?.apk?.browser_download_url ?? DOWNLOAD_URL;
  const primaryLabel = release?.apk ? 'Descargar APK en GitHub' : 'Descargar NexCut';

  const copyText = async (value: string) => {
    try {
      await navigator.clipboard.writeText(value);
    } catch {
      const textarea = document.createElement('textarea');
      textarea.value = value;
      textarea.style.position = 'fixed';
      textarea.style.opacity = '0';
      document.body.appendChild(textarea);
      textarea.select();
      try {
        document.execCommand('copy');
      } finally {
        document.body.removeChild(textarea);
      }
    }
  };

  const handleCopyLicense = async () => {
    await copyText(LICENSE_TEXT);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 2200);
  };

  const handleCopyShortLink = async (id: string, fullUrl: string) => {
    await copyText(fullUrl);
    setCopiedLinkId(id);
    window.setTimeout(() => setCopiedLinkId((cur) => (cur === id ? null : cur)), 2000);
  };

  return (
    <div className="min-h-screen bg-[#09090B] text-[#F4F4F5] flex flex-col">
      <header className="sticky top-0 z-20 h-16 border-b border-white/[0.08] bg-[#09090B]/95 backdrop-blur">
        <div className="mx-auto flex h-full max-w-6xl items-center justify-between gap-8 px-5 sm:px-8">
          <a
            href="#descarga"
            className="font-display text-lg font-bold tracking-tight text-white whitespace-nowrap shrink-0"
          >
            NexCut
          </a>

          <nav
            aria-label="Navegación principal"
            className="hidden md:flex items-center gap-7 text-sm font-medium text-[#A1A1AA]"
          >
            <a
              href="#descarga"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Descarga
            </a>
            <a
              href="#instalacion"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Instalación
            </a>
            <a
              href="#enlaces"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Enlaces
            </a>
            <a
              href="#licencia"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Licencia
            </a>
            <a
              href={OWNER_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              GitHub
            </a>
            <a
              href={SUPPORT_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Soporte
            </a>
          </nav>

          <a
            href={primaryHref}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex h-10 items-center justify-center rounded-lg bg-[#00CAE0] px-4 text-sm font-semibold text-[#09090B] transition-all duration-150 hover:brightness-110 whitespace-nowrap shrink-0"
          >
            Descargar APK
          </a>
        </div>
      </header>

      <main className="flex-1">
        <section
          id="descarga"
          className="mx-auto max-w-6xl px-5 py-16 sm:px-8 sm:py-24 lg:py-28"
        >
          <div className="grid grid-cols-1 items-stretch gap-12 lg:grid-cols-12 lg:gap-14">
            <div className="flex flex-col justify-center lg:col-span-7">
              <p className="text-sm font-medium tracking-wide text-[#A1A1AA]">
                <a
                  href={OWNER_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="hover:text-white transition-colors duration-150"
                >
                  Veyrion
                </a>
                <span aria-hidden="true" className="mx-2 text-[#52525B]">·</span>
                <span className="font-mono tabular-nums text-[#D4D4D8]">{APP_VERSION}</span>
                <span aria-hidden="true" className="mx-2 text-[#52525B]">·</span>
                <span>Android 10 o superior</span>
              </p>

              <h1
                className="mt-5 text-[clamp(2.25rem,4.5vw,3.75rem)] font-bold leading-[1.08] tracking-[-0.03em] text-white max-w-2xl"
                style={{ textWrap: 'balance' }}
              >
                Descarga oficial de NexCut para Android
              </h1>

              <p className="mt-5 max-w-xl text-base leading-[1.65] text-[#B4B4BC] sm:text-lg">
                Editor de vídeo y foto que procesa tus proyectos directamente en el
                dispositivo. Obtén el archivo APK desde el repositorio oficial en GitHub
                y revisa su licencia de uso y copyright bajo la identidad de VEYRION.
              </p>

              <div className="mt-9 flex flex-wrap items-center gap-5">
                <a
                  href={primaryHref}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex h-12 items-center justify-center gap-2.5 rounded-lg bg-[#00CAE0] px-6 text-sm font-semibold text-[#09090B] transition-all duration-150 hover:brightness-110 whitespace-nowrap shrink-0"
                >
                  <Download className="h-4 w-4" aria-hidden="true" />
                  <span>{primaryLabel}</span>
                </a>

                <a
                  href="#licencia"
                  className="inline-flex h-12 items-center gap-1.5 text-sm font-medium text-[#D4D4D8] underline decoration-white/25 underline-offset-4 transition-colors duration-150 hover:text-white hover:decoration-white whitespace-nowrap shrink-0"
                >
                  <span>Ver licencia y copyright</span>
                </a>
              </div>

              <p className="mt-10 text-xs text-[#8E8E98]">
                Copyright © 2026 VEYRION. All rights reserved.
              </p>
            </div>

            <div className="lg:col-span-5">
              <div className="flex h-full flex-col justify-between rounded-2xl border border-white/[0.1] bg-[#111114] p-6 sm:p-8">
                <div>
                  <div className="flex items-center gap-4">
                    <NexCutMark className="h-16 w-16 shrink-0 border border-white/[0.12] rounded-[14px]" />
                    <div className="min-w-0">
                      <h2 className="text-xl font-bold tracking-tight text-white">
                        NexCut
                      </h2>
                      <p className="mt-1 text-sm text-[#A1A1AA]">
                        <span>VEYRION</span>
                        <span aria-hidden="true" className="mx-1.5 text-[#52525B]">·</span>
                        <span className="font-mono tabular-nums text-[#D4D4D8]">
                          {APP_VERSION}
                        </span>
                      </p>
                    </div>
                  </div>

                  <div className="mt-8 border-t border-white/[0.08] pt-6">
                    {loading ? (
                      <p className="text-sm text-[#A1A1AA]">
                        Buscando última versión en GitHub...
                      </p>
                    ) : release?.apk ? (
                      <div className="space-y-2">
                        <p className="text-sm font-medium text-white break-all font-mono">
                          {release.apk.name}
                        </p>
                        <p className="text-xs text-[#A1A1AA] font-mono tabular-nums">
                          <span>Versión {release.tagName}</span>
                          <span aria-hidden="true" className="mx-2 text-[#52525B]">·</span>
                          <span>{formatMb(release.apk.size)}</span>
                          <span aria-hidden="true" className="mx-2 text-[#52525B]">·</span>
                          <span>arm64-v8a</span>
                        </p>
                      </div>
                    ) : (
                      <div className="space-y-2">
                        <p className="text-sm font-medium text-white">
                          Paquete Android disponible en GitHub
                        </p>
                        <p className="text-sm leading-relaxed text-[#A1A1AA]">
                          Accede a GitHub Releases o a las compilaciones de Actions
                          para descargar el archivo{' '}
                          <span className="font-mono text-[#D4D4D8]">.apk</span> más
                          reciente.
                        </p>
                      </div>
                    )}
                  </div>
                </div>

                <div className="mt-8 space-y-5 border-t border-white/[0.08] pt-6">
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <a
                      href={RELEASES_URL}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-white/[0.12] bg-[#18181C] px-4 text-sm font-medium text-white transition-colors duration-150 hover:bg-[#202026] whitespace-nowrap shrink-0"
                    >
                      <ExternalLink className="h-4 w-4 text-[#A1A1AA]" aria-hidden="true" />
                      <span>Releases</span>
                    </a>
                    <a
                      href={ACTIONS_URL}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex h-11 items-center justify-center gap-2 rounded-lg border border-white/[0.12] bg-[#18181C] px-4 text-sm font-medium text-white transition-colors duration-150 hover:bg-[#202026] whitespace-nowrap shrink-0"
                    >
                      <FolderGit2 className="h-4 w-4 text-[#A1A1AA]" aria-hidden="true" />
                      <span>Actions</span>
                    </a>
                  </div>

                  <div className="flex items-center justify-between gap-4 text-xs text-[#A1A1AA]">
                    <span>Repositorio APK</span>
                    <a
                      href={DOWNLOAD_URL}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1 font-mono text-[#00CAE0] hover:underline whitespace-nowrap shrink-0"
                    >
                      <span>VeyrionOS/NexCut-apk</span>
                      <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                    </a>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <section
          id="instalacion"
          className="border-t border-white/[0.08] py-16 sm:py-20"
        >
          <div className="mx-auto max-w-6xl px-5 sm:px-8">
            <div className="max-w-xl">
              <h2 className="text-2xl font-bold tracking-tight text-white sm:text-3xl">
                Cómo instalar el APK en Android
              </h2>
              <p className="mt-3 text-base leading-relaxed text-[#A1A1AA]">
                Sigue estos pasos para instalar NexCut directamente desde GitHub en
                cualquier teléfono compatible.
              </p>
            </div>

            <div className="mt-12 grid grid-cols-1 gap-10 md:grid-cols-3 md:gap-8">
              {INSTALL_STEPS.map((step) => (
                <div
                  key={step.number}
                  className="border-t border-white/[0.12] pt-6"
                >
                  <p className="font-mono text-sm font-medium tabular-nums text-[#00CAE0]">
                    {step.number}
                  </p>
                  <h3 className="mt-3 text-lg font-semibold text-white">
                    {step.title}
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#A1A1AA]">
                    {step.body}
                  </p>
                </div>
              ))}
            </div>
          </div>
        </section>

        <section
          id="enlaces"
          className="border-t border-white/[0.08] py-16 sm:py-20"
        >
          <div className="mx-auto max-w-6xl px-5 sm:px-8">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
              <div className="max-w-xl">
                <p className="font-mono text-xs font-medium tracking-wide text-[#00CAE0]">
                  {OFFICIAL_DOMAIN}/
                </p>
                <h2 className="mt-2 text-2xl font-bold tracking-tight text-white sm:text-3xl">
                  Enlaces oficiales de NEXCUT
                </h2>
                <p className="mt-2 text-sm leading-relaxed text-[#A1A1AA] sm:text-base">
                  Rutas cortas con redirección permanente HTTP 301 sobre HTTPS, listas
                  para abrir desde cualquier navegador o dispositivo.
                </p>
              </div>
            </div>

            <div className="mt-10 grid grid-cols-1 gap-4 md:grid-cols-3">
              {OFFICIAL_ROUTES.map((route) => {
                const fullUrl = getFullShortUrl(route);
                const isCopied = copiedLinkId === route.id;
                const Icon =
                  route.id === 'download'
                    ? Download
                    : route.id === 'support'
                      ? MessageCircle
                      : Link2;

                return (
                  <article
                    key={route.id}
                    className="flex h-full flex-col justify-between rounded-2xl border border-white/[0.1] bg-[#111114] p-5 sm:p-6"
                  >
                    <div>
                      <div className="flex items-center justify-between gap-3">
                        <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-white/[0.1] bg-[#18181C] text-[#00CAE0]">
                          <Icon className="h-4 w-4" aria-hidden="true" />
                        </span>
                        <span className="rounded-md border border-white/[0.08] bg-[#18181C] px-2 py-1 font-mono text-[11px] font-medium text-[#D4D4D8]">
                          HTTP {route.statusCode}
                        </span>
                      </div>

                      <h3 className="mt-4 text-base font-semibold text-white">
                        {route.label}
                      </h3>
                      <p className="mt-1 text-sm text-[#A1A1AA]">
                        {route.description}
                      </p>

                      <div className="mt-4 space-y-1.5 border-t border-white/[0.08] pt-4 text-xs">
                        <p className="font-mono font-medium text-[#00CAE0] break-all">
                          {fullUrl}
                        </p>
                        <p className="font-mono text-[#71717A] break-all">
                          → {route.target}
                        </p>
                      </div>
                    </div>

                    <div className="mt-5 flex items-center gap-2.5">
                      <a
                        href={route.path}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex h-9 flex-1 items-center justify-center gap-1.5 rounded-lg bg-[#00CAE0] px-3 text-xs font-semibold text-[#09090B] transition-all duration-150 hover:brightness-110 whitespace-nowrap"
                      >
                        <span>Abrir</span>
                        <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                      </a>
                      <button
                        type="button"
                        onClick={() => handleCopyShortLink(route.id, fullUrl)}
                        className="inline-flex h-9 items-center justify-center gap-1.5 rounded-lg border border-white/[0.12] bg-[#18181C] px-3 text-xs font-medium text-white transition-colors duration-150 hover:bg-[#222228] whitespace-nowrap"
                        aria-label={`Copiar ${fullUrl}`}
                      >
                        {isCopied ? (
                          <>
                            <Check className="h-3.5 w-3.5 text-[#00CAE0]" aria-hidden="true" />
                            <span>Copiado</span>
                          </>
                        ) : (
                          <>
                            <Copy className="h-3.5 w-3.5 text-[#A1A1AA]" aria-hidden="true" />
                            <span>Copiar</span>
                          </>
                        )}
                      </button>
                    </div>
                  </article>
                );
              })}
            </div>
          </div>
        </section>

        <section
          id="licencia"
          className="border-t border-white/[0.08] bg-[#0D0D10] py-16 sm:py-24"
        >
          <div className="mx-auto max-w-6xl px-5 sm:px-8">
            <div className="flex flex-col gap-6 border-b border-white/[0.08] pb-8 sm:flex-row sm:items-end sm:justify-between">
              <div>
                <p className="text-sm font-medium text-[#A1A1AA]">
                  <span>VEYRION</span>
                  <span aria-hidden="true" className="mx-2 text-[#52525B]">·</span>
                  <span>Versión 1.0</span>
                </p>
                <h2 className="mt-2 text-2xl font-bold tracking-tight text-white sm:text-3xl">
                  NEXCUT Software License
                </h2>
                <p className="mt-2 text-sm text-[#A1A1AA]">
                  Copyright © 2026 VEYRION. All rights reserved.
                </p>
              </div>

              <button
                type="button"
                onClick={handleCopyLicense}
                className="inline-flex h-11 items-center justify-center gap-2 self-start rounded-lg border border-white/[0.14] bg-[#16161A] px-4 text-sm font-medium text-white transition-colors duration-150 hover:bg-[#1E1E24] whitespace-nowrap shrink-0 sm:self-auto"
              >
                {copied ? (
                  <>
                    <Check className="h-4 w-4 text-[#00CAE0]" aria-hidden="true" />
                    <span>Licencia copiada</span>
                  </>
                ) : (
                  <>
                    <Copy className="h-4 w-4 text-[#A1A1AA]" aria-hidden="true" />
                    <span>Copiar licencia</span>
                  </>
                )}
              </button>
            </div>

            <div className="mt-10 grid grid-cols-1 gap-12 lg:grid-cols-12">
              <div className="space-y-8 lg:col-span-8">
                {LICENSE_CLAUSES.map((clause) => (
                  <article key={clause.heading} className="space-y-3">
                    <h3 className="text-base font-semibold tracking-tight text-white">
                      {clause.heading}
                    </h3>
                    {clause.paragraphs?.map((paragraph) => (
                      <p
                        key={paragraph}
                        className="max-w-[68ch] text-[15px] leading-[1.7] text-[#C4C4CC]"
                      >
                        {paragraph}
                      </p>
                    ))}
                    {clause.intro && (
                      <p className="max-w-[68ch] text-[15px] leading-[1.7] text-[#C4C4CC]">
                        {clause.intro}
                      </p>
                    )}
                    {clause.items && (
                      <ul className="max-w-[68ch] space-y-2 pl-5 text-[15px] leading-[1.65] text-[#C4C4CC] list-disc marker:text-[#52525B]">
                        {clause.items.map((item) => (
                          <li key={item}>{item}</li>
                        ))}
                      </ul>
                    )}
                  </article>
                ))}
              </div>

              <aside className="lg:col-span-4">
                <div className="rounded-2xl border border-white/[0.1] bg-[#111114] p-6">
                  <h3 className="text-base font-semibold text-white">
                    7. Autor y titular de la identidad
                  </h3>
                  <dl className="mt-5 divide-y divide-white/[0.08] text-sm">
                    {IDENTITY_ROWS.map((row) => (
                      <div
                        key={row.label}
                        className="flex items-center justify-between gap-4 py-3 first:pt-0 last:pb-0"
                      >
                        <dt className="text-[#A1A1AA]">{row.label}</dt>
                        <dd
                          className={`text-right font-medium text-white ${
                            row.label === 'Versión' || row.label === 'Año'
                              ? 'font-mono tabular-nums'
                              : ''
                          }`}
                        >
                          {row.value}
                        </dd>
                      </div>
                    ))}
                  </dl>
                  <p className="mt-6 border-t border-white/[0.08] pt-5 text-xs leading-relaxed text-[#A1A1AA]">
                    Copyright © 2026 VEYRION. All rights reserved.
                  </p>
                </div>
              </aside>
            </div>
          </div>
        </section>
      </main>

      <footer className="border-t border-white/[0.08] bg-[#09090B]">
        <div className="mx-auto flex max-w-6xl flex-col gap-6 px-5 py-10 sm:flex-row sm:items-center sm:justify-between sm:px-8">
          <div className="space-y-1">
            <p className="font-display text-base font-bold tracking-tight text-white">
              NexCut
            </p>
            <p className="text-xs text-[#8E8E98]">
              Creado por{' '}
              <a
                href={OWNER_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="text-[#D4D4D8] hover:text-white underline decoration-white/25 underline-offset-2 transition-colors duration-150"
              >
                Veyrion
              </a>{' '}
              · Web <span className="font-mono tabular-nums text-[#D4D4D8]">{WEB_VERSION}</span> · Copyright © 2026 VEYRION. All rights reserved.
            </p>
          </div>

          <nav
            aria-label="Enlaces del pie de página"
            className="flex flex-wrap items-center gap-6 text-sm text-[#A1A1AA]"
          >
            <a
              href="#descarga"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Descarga
            </a>
            <a
              href="#instalacion"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Instalación
            </a>
            <a
              href="#enlaces"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Enlaces
            </a>
            <a
              href="#licencia"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Licencia
            </a>
            <a
              href={OWNER_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              GitHub
            </a>
            <a
              href={SUPPORT_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="hover:text-white transition-colors duration-150 whitespace-nowrap shrink-0"
            >
              Soporte
            </a>
          </nav>
        </div>
      </footer>
    </div>
  );
}

export default App;
