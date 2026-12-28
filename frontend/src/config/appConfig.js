const configuredBaseUrl = import.meta.env.VITE_BACKEND_URL?.trim().replace(/\/+$/, "");

/**
 * Construit une URL vers le backend Spring Boot.
 * En développement, pointe vers le port 8081 sur le même nom d'hôte afin de partager le cookie de session.
 * En production (même origine), utilise des chemins relatifs sauf configuration explicite.
 */
export function getBackendUrl(path = "/") {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;

  if (configuredBaseUrl) {
    return `${configuredBaseUrl}${normalizedPath}`;
  }

  if (import.meta.env.DEV) {
    const hostname = typeof window !== "undefined" ? window.location.hostname : "localhost";
    return `http://${hostname}:8081${normalizedPath}`;
  }

  return normalizedPath;
}

export const PUBLIC_HOME_URL = getBackendUrl("/");
export const LOGIN_URL = getBackendUrl("/login");
export const LOGOUT_REDIRECT_URL = getBackendUrl("/login?logout");
export const SSR_DASHBOARD_URL = getBackendUrl("/dashboard");
export const SSR_ENSEIGNANT_URL = getBackendUrl("/mes-stages");
export const SSR_ETUDIANT_URL = getBackendUrl("/mon-stage");
