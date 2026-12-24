/* ==========================================================================
   STAGEFLOW UI — INTERACTIONS SHELL SSR (TIROIR MOBILE, COMPTEURS, MOTION)
   ========================================================================== */

(function () {
  "use strict";

  var MOTION_KEY = "sf_motion_paused";

  function initMotionToggle() {
    var btn = document.querySelector("[data-sf-motion-toggle]");
    var saved = false;
    try {
      saved = window.sessionStorage.getItem(MOTION_KEY) === "1";
    } catch (_) {
      saved = false;
    }

    if (saved) {
      document.documentElement.classList.add("sf-motion-paused");
    }

    if (!btn) return;

    function syncButton() {
      var paused = document.documentElement.classList.contains("sf-motion-paused");
      btn.setAttribute("aria-pressed", paused ? "true" : "false");
      btn.setAttribute(
        "title",
        paused ? "Réactiver les animations décoratives" : "Suspendre les animations décoratives"
      );
    }

    syncButton();
    btn.addEventListener("click", function () {
      var paused = document.documentElement.classList.toggle("sf-motion-paused");
      try {
        window.sessionStorage.setItem(MOTION_KEY, paused ? "1" : "0");
      } catch (_) {
        // Ignorer si sessionStorage est indisponible
      }
      syncButton();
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
        closeBtn.focus();
      } else {
        var firstLink = sidebar.querySelector("a, button");
        if (firstLink) firstLink.focus();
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
          lastFocused.focus();
        } else {
          burger.focus();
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
    nodes.forEach(function (el) {
      var value = parseInt(el.textContent.trim(), 10);
      if (!Number.isNaN(value)) {
        el.textContent = formatter.format(value);
      }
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
    initMotionToggle();
    initMobileDrawer();
    formatStatCounters();
    initUserIdentity();
  });
})();
