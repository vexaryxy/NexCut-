import linksConfig from '../links.config.json';

export interface OfficialLinkRoute {
  id: string;
  path: string;
  target: string;
  statusCode: number;
  label: string;
  description: string;
}

export const OFFICIAL_DOMAIN: string = linksConfig.domain.replace(/\/+$/, '');

export const OFFICIAL_ROUTES: readonly OfficialLinkRoute[] = linksConfig.routes.map((route) => ({
  id: route.id,
  path: route.path.replace(/\/+$/, ''),
  target: route.target,
  statusCode: route.statusCode ?? linksConfig.defaultStatusCode ?? 301,
  label: route.label,
  description: route.description,
}));

export const OFFICIAL_LINK_BY_ID: Record<string, OfficialLinkRoute> = Object.fromEntries(
  OFFICIAL_ROUTES.map((route) => [route.id, route]),
);

export function getFullShortUrl(route: OfficialLinkRoute): string {
  return `${OFFICIAL_DOMAIN}${route.path}`;
}
