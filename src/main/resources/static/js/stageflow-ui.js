/* ==========================================================================
   STAGEFLOW UI — INTERACTIONS SHELL SSR, THÈME CLAIR/SOMBRE, COMPTEURS & MOTION
   ========================================================================== */

(function () {
  "use strict";

  var MOTION_KEY = "sf_motion_paused";
  var THEME_KEY = "sf_theme";
  var reducedMotionQuery = window.matchMedia
    ? window.matchMedia("(prefers-reduced-motion: reduce)")
    : null;
  var darkSchemeQuery = window.matchMedia
    ? window.matchMedia("(prefers-color-scheme: dark)")
    : null;

  function animationsDesactivees() {
    return (
      document.documentElement.classList.contains("sf-motion-paused") ||
      Boolean(reducedMotionQuery && reducedMotionQuery.matches)
    );
  }

  function readCookie(name) {
    try {
      var escaped = name.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      var match = document.cookie.match(new RegExp("(?:^|;\\s*)" + escaped + "=([^;]+)"));
      return match ? decodeURIComponent(match[1]) : null;
    } catch (_) {
      return null;
    }
  }

  function writePreferenceCookie(name, value) {
    try {
      document.cookie =
        name + "=" + encodeURIComponent(value) + "; path=/; max-age=31536000; SameSite=Lax";
    } catch (_) {
      // Ignorer si les cookies sont restreints
    }
  }

  function hasExplicitThemePreference() {
    var fromCookie = readCookie(THEME_KEY);
    if (fromCookie === "light" || fromCookie === "dark") return true;
    try {
      var saved = window.localStorage.getItem(THEME_KEY);
      return saved === "light" || saved === "dark";
    } catch (_) {
      return false;
    }
  }

  function resolveTheme() {
    var fromCookie = readCookie(THEME_KEY);
    if (fromCookie === "light" || fromCookie === "dark") return fromCookie;
    try {
      var saved = window.localStorage.getItem(THEME_KEY);
      if (saved === "light" || saved === "dark") return saved;
    } catch (_) {
      // Ignorer si localStorage est indisponible
    }
    return darkSchemeQuery && darkSchemeQuery.matches ? "dark" : "light";
  }

  function persistThemePreference(theme) {
    writePreferenceCookie(THEME_KEY, theme);
    try {
      window.localStorage.setItem(THEME_KEY, theme);
    } catch (_) {
      // Ignorer si localStorage est indisponible
    }
  }

  function applyTheme(theme, withTransition) {
    var root = document.documentElement;
    if (withTransition && !animationsDesactivees()) {
      root.classList.add("sf-theme-transitioning");
      window.setTimeout(function () {
        root.classList.remove("sf-theme-transitioning");
      }, 240);
    }
    root.setAttribute("data-theme", theme);
    syncThemeButtons(theme);
  }

  function syncThemeButtons(theme) {
    var nextLabel =
      theme === "dark" ? "Passer au thème clair" : "Passer au thème sombre";
    document.querySelectorAll("[data-sf-theme-toggle]").forEach(function (btn) {
      btn.setAttribute("aria-pressed", theme === "dark" ? "true" : "false");
      btn.setAttribute("title", nextLabel);
      btn.setAttribute("aria-label", nextLabel);
      var sunIcon = btn.querySelector("[data-sf-theme-sun]");
      var moonIcon = btn.querySelector("[data-sf-theme-moon]");
      var textNode = btn.querySelector("[data-sf-theme-label]");
      if (sunIcon) sunIcon.hidden = theme !== "dark";
      if (moonIcon) moonIcon.hidden = theme === "dark";
      if (textNode) textNode.textContent = theme === "dark" ? "Clair" : "Sombre";
    });
  }

  function syncThemeFromEnvironment(withTransition) {
    var next = resolveTheme();
    var current = document.documentElement.getAttribute("data-theme");
    if (next !== current) {
      applyTheme(next, withTransition);
    } else {
      syncThemeButtons(next);
    }
    if (readCookie(THEME_KEY) === next) {
      try {
        window.localStorage.setItem(THEME_KEY, next);
      } catch (_) {
        // Ignorer si localStorage est indisponible
      }
    }
  }

  function initThemeToggle() {
    var current = resolveTheme();
    applyTheme(current, false);
    if (hasExplicitThemePreference()) {
      persistThemePreference(current);
    }

    document.querySelectorAll("[data-sf-theme-toggle]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        var isDark = document.documentElement.getAttribute("data-theme") === "dark";
        var next = isDark ? "light" : "dark";
        persistThemePreference(next);
        applyTheme(next, true);
      });
    });

    if (darkSchemeQuery && typeof darkSchemeQuery.addEventListener === "function") {
      darkSchemeQuery.addEventListener("change", function (event) {
        if (hasExplicitThemePreference()) return;
        applyTheme(event.matches ? "dark" : "light", true);
      });
    }

    window.addEventListener("storage", function (event) {
      if (event.key === THEME_KEY && (event.newValue === "light" || event.newValue === "dark")) {
        writePreferenceCookie(THEME_KEY, event.newValue);
        applyTheme(event.newValue, false);
      }
    });

    window.addEventListener("pageshow", function () {
      syncThemeFromEnvironment(false);
    });
    window.addEventListener("focus", function () {
      syncThemeFromEnvironment(false);
    });
    document.addEventListener("visibilitychange", function () {
      if (!document.hidden) syncThemeFromEnvironment(false);
    });

    document.addEventListener("click", function (event) {
      var link = event.target.closest ? event.target.closest("a[href]") : null;
      if (!link) return;
      var href = link.getAttribute("href");
      if (!href || href.charAt(0) === "#") return;
      try {
        var targetUrl = new URL(link.href, window.location.href);
        if (targetUrl.origin !== window.location.origin) {
          var activeTheme =
            document.documentElement.getAttribute("data-theme") === "dark" ? "dark" : "light";
          persistThemePreference(activeTheme);
          if (targetUrl.hostname !== window.location.hostname) {
            var motionPaused = document.documentElement.classList.contains("sf-motion-paused");
            event.preventDefault();
            targetUrl.searchParams.set(THEME_KEY, activeTheme);
            targetUrl.searchParams.set("sf_motion", motionPaused ? "1" : "0");
            window.location.assign(targetUrl.toString());
          }
        }
      } catch (_) {
        // Ignorer les URL non analysables
      }
    });
  }

  function resolveMotionPaused() {
    var fromCookie = readCookie(MOTION_KEY);
    if (fromCookie === "1" || fromCookie === "0") return fromCookie === "1";
    try {
      var fromLocal = window.localStorage.getItem(MOTION_KEY);
      if (fromLocal === "1" || fromLocal === "0") return fromLocal === "1";
    } catch (_) {
      // Ignorer si localStorage est indisponible
    }
    try {
      return window.sessionStorage.getItem(MOTION_KEY) === "1";
    } catch (_) {
      return false;
    }
  }

  function persistMotionPreference(paused) {
    var serialized = paused ? "1" : "0";
    writePreferenceCookie(MOTION_KEY, serialized);
    try {
      window.localStorage.setItem(MOTION_KEY, serialized);
    } catch (_) {
      // Ignorer si localStorage est indisponible
    }
    try {
      window.sessionStorage.setItem(MOTION_KEY, serialized);
    } catch (_) {
      // Ignorer si sessionStorage est indisponible
    }
  }

  function initMotionToggle() {
    var buttons = document.querySelectorAll("[data-sf-motion-toggle]");

    function syncMotionFromEnvironment() {
      var paused = resolveMotionPaused();
      document.documentElement.classList.toggle("sf-motion-paused", paused);
      syncButtons();
    }

    function syncButtons() {
      var paused = document.documentElement.classList.contains("sf-motion-paused");
      var label = paused
        ? "Réactiver les animations décoratives"
        : "Suspendre les animations décoratives";
      buttons.forEach(function (btn) {
        btn.setAttribute("aria-pressed", paused ? "true" : "false");
        btn.setAttribute("title", label);
        btn.setAttribute("aria-label", label);
        var pauseIcon = btn.querySelector("[data-sf-motion-pause]");
        var playIcon = btn.querySelector("[data-sf-motion-play]");
        if (pauseIcon) pauseIcon.hidden = paused;
        if (playIcon) playIcon.hidden = !paused;
      });
    }

    syncMotionFromEnvironment();

    window.addEventListener("storage", function (event) {
      if (event.key === MOTION_KEY && (event.newValue === "0" || event.newValue === "1")) {
        writePreferenceCookie(MOTION_KEY, event.newValue);
        document.documentElement.classList.toggle("sf-motion-paused", event.newValue === "1");
        syncButtons();
      }
    });
    window.addEventListener("pageshow", syncMotionFromEnvironment);
    window.addEventListener("focus", syncMotionFromEnvironment);
    document.addEventListener("visibilitychange", function () {
      if (!document.hidden) syncMotionFromEnvironment();
    });

    if (!buttons.length) return;

    buttons.forEach(function (btn) {
      btn.addEventListener("click", function () {
        var paused = document.documentElement.classList.toggle("sf-motion-paused");
        persistMotionPreference(paused);
        syncButtons();
      });
    });
  }

  function initMobileDrawer() {
    var sidebar = document.getElementById("sf-sidebar");
    var burger = document.querySelector("[data-sf-burger]");
    var closeBtn = document.querySelector("[data-sf-sidebar-close]");
    var backdrop = document.querySelector("[data-sf-backdrop]");
    var main = document.querySelector(".sf-shell > .sf-main");

    if (!sidebar || !burger || !backdrop || !main) return;

    var lastFocused = null;
    var mobile = window.matchMedia("(max-width: 1024px)");

    function isOpen() {
      return sidebar.classList.contains("is-open");
    }

    function openDrawer() {
      if (!mobile.matches) return;
      lastFocused = document.activeElement;
      sidebar.inert = false;
      sidebar.classList.add("is-open");
      backdrop.classList.add("is-open");
      burger.setAttribute("aria-expanded", "true");
      document.body.style.overflow = "hidden";
      if (closeBtn) {
        closeBtn.focus({ preventScroll: true });
      } else {
        var firstLink = sidebar.querySelector("a, button");
        if (firstLink) firstLink.focus({ preventScroll: true });
      }
      main.inert = true;
    }

    function closeDrawer(restoreFocus) {
      if (!isOpen()) return;
      sidebar.classList.remove("is-open");
      backdrop.classList.remove("is-open");
      burger.setAttribute("aria-expanded", "false");
      document.body.style.overflow = "";
      main.inert = false;
      if (restoreFocus) {
        if (lastFocused && typeof lastFocused.focus === "function" && document.contains(lastFocused)) {
          lastFocused.focus({ preventScroll: true });
        } else {
          burger.focus({ preventScroll: true });
        }
      }
      sidebar.inert = mobile.matches;
    }

    burger.addEventListener("click", function () {
      if (isOpen()) {
        closeDrawer(true);
      } else {
        openDrawer();
      }
    });

    if (closeBtn) {
      closeBtn.addEventListener("click", function () {
        closeDrawer(true);
      });
    }

    backdrop.addEventListener("click", function () {
      closeDrawer(true);
    });

    sidebar.querySelectorAll("a").forEach(function (link) {
      link.addEventListener("click", function () {
        closeDrawer(false);
      });
    });

    document.addEventListener("keydown", function (event) {
      if (!isOpen()) return;
      if (event.key === "Escape") {
        event.preventDefault();
        closeDrawer(true);
      }
      if (event.key !== "Tab") return;
      var items = Array.from(sidebar.querySelectorAll("a[href], button:not(:disabled)"));
      var first = items[0];
      var last = items[items.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
      }
    });

    function syncDrawer() {
      if (!mobile.matches && isOpen()) {
        closeDrawer(false);
      }
      sidebar.inert = mobile.matches && !isOpen();
    }

    mobile.addEventListener("change", syncDrawer);
    syncDrawer();
  }

  function formatStatCounters() {
    var nodes = document.querySelectorAll("[data-sf-count]");
    if (!nodes.length) return;

    var formatter = new Intl.NumberFormat("fr");
    var animate = !animationsDesactivees() && typeof window.requestAnimationFrame === "function";

    nodes.forEach(function (el) {
      var target = parseInt(el.textContent.trim(), 10);
      if (Number.isNaN(target)) return;

      if (!animate || target <= 0) {
        el.textContent = formatter.format(target);
        return;
      }

      var duration = Math.min(420, Math.max(220, 180 + target * 10));
      var start = null;
      el.textContent = "0";

      function step(ts) {
        if (animationsDesactivees()) {
          el.textContent = formatter.format(target);
          return;
        }
        if (start === null) start = ts;
        var progress = Math.min(1, (ts - start) / duration);
        var eased = 1 - Math.pow(1 - progress, 3);
        el.textContent = formatter.format(Math.round(target * eased));
        if (progress < 1) {
          window.requestAnimationFrame(step);
        } else {
          el.textContent = formatter.format(target);
        }
      }

      window.requestAnimationFrame(step);
    });
  }

  function initiales(username) {
    if (!username) return "SF";
    var parts = String(username).trim().split(/[\s._-]+/).filter(Boolean);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return String(username).slice(0, 2).toUpperCase();
  }

  function initUserIdentity() {
    var needsHydration = document.querySelector("[data-sf-user-hydrate]");
    if (!needsHydration || typeof window.fetch !== "function") return;

    window
      .fetch("/api/me", { credentials: "same-origin", cache: "no-store" })
      .then(function (res) {
        if (!res.ok) return null;
        return res.json();
      })
      .then(function (data) {
        if (!data || typeof data.username !== "string" || !data.username.trim()) return;
        var username = data.username.trim();
        var init = initiales(username);
        document.querySelectorAll("[data-sf-username]").forEach(function (el) {
          el.textContent = username;
        });
        document.querySelectorAll("[data-sf-initials]").forEach(function (el) {
          el.textContent = init;
        });
      })
      .catch(function () {
        // Fallback silencieux sur le libellé de rôle rendu par Thymeleaf
      });
  }

  document.addEventListener("DOMContentLoaded", function () {
    initThemeToggle();
    initMotionToggle();
    initMobileDrawer();
    formatStatCounters();
    initUserIdentity();
  });
})();
