export const MOTION_STORAGE_KEY = "sf_motion_paused";
export const THEME_STORAGE_KEY = "sf_theme";

export function readPreferenceCookie(name) {
  try {
    const escaped = name.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
    const match = document.cookie.match(new RegExp(`(?:^|;\\s*)${escaped}=([^;]+)`));
    return match ? decodeURIComponent(match[1]) : null;
  } catch {
    return null;
  }
}

export function writePreferenceCookie(name, value) {
  try {
    document.cookie = `${name}=${encodeURIComponent(value)}; path=/; max-age=31536000; SameSite=Lax`;
  } catch {
    // Ignorer si les cookies sont restreints
  }
}

export function hasExplicitThemePreference() {
  const fromCookie = readPreferenceCookie(THEME_STORAGE_KEY);
  if (fromCookie === "light" || fromCookie === "dark") return true;
  try {
    const saved = window.localStorage.getItem(THEME_STORAGE_KEY);
    return saved === "light" || saved === "dark";
  } catch {
    return false;
  }
}

export function resolveInitialTheme() {
  const fromCookie = readPreferenceCookie(THEME_STORAGE_KEY);
  if (fromCookie === "light" || fromCookie === "dark") return fromCookie;
  try {
    const saved = window.localStorage.getItem(THEME_STORAGE_KEY);
    if (saved === "light" || saved === "dark") return saved;
  } catch {
    // Ignorer si localStorage est indisponible
  }
  if (window.matchMedia?.("(prefers-color-scheme: dark)").matches) {
    return "dark";
  }
  return "light";
}

export function persistThemePreference(theme) {
  const valid = theme === "dark" ? "dark" : "light";
  writePreferenceCookie(THEME_STORAGE_KEY, valid);
  try {
    window.localStorage.setItem(THEME_STORAGE_KEY, valid);
  } catch {
    // Ignorer si localStorage est indisponible
  }
}

export function persistMotionPreference(paused) {
  const serialized = paused ? "1" : "0";
  writePreferenceCookie(MOTION_STORAGE_KEY, serialized);
  try {
    window.localStorage.setItem(MOTION_STORAGE_KEY, serialized);
  } catch {
    // Ignorer si localStorage est indisponible
  }
  try {
    window.sessionStorage.setItem(MOTION_STORAGE_KEY, serialized);
  } catch {
    // Ignorer si sessionStorage est indisponible
  }
}

export function resolveInitialMotionPaused() {
  const fromCookie = readPreferenceCookie(MOTION_STORAGE_KEY);
  if (fromCookie === "1" || fromCookie === "0") return fromCookie === "1";
  try {
    const saved = window.localStorage.getItem(MOTION_STORAGE_KEY);
    if (saved === "1" || saved === "0") return saved === "1";
  } catch {
    // Ignorer si localStorage est indisponible
  }
  try {
    return window.sessionStorage.getItem(MOTION_STORAGE_KEY) === "1";
  } catch {
    return false;
  }
}

export function naviguerAvecTheme(event, url, theme) {
  const activeTheme =
    theme === "dark" || theme === "light"
      ? theme
      : document.documentElement.getAttribute("data-theme") === "dark"
        ? "dark"
        : "light";
  const motionPaused = document.documentElement.classList.contains("sf-motion-paused");
  persistThemePreference(activeTheme);
  persistMotionPreference(motionPaused);
  try {
    const target = new URL(url, window.location.href);
    if (target.hostname !== window.location.hostname) {
      event.preventDefault();
      target.searchParams.set(THEME_STORAGE_KEY, activeTheme);
      target.searchParams.set("sf_motion", motionPaused ? "1" : "0");
      window.location.assign(target.toString());
    }
  } catch {
    // Conserver la navigation standard
  }
}
