/* ==========================================================================
   STAGEFLOW PUBLIC — INTERACTIONS LANDING PAGE & LOGIN
   ========================================================================== */

(function () {
  "use strict";

  var reducedMotionQuery = window.matchMedia
    ? window.matchMedia("(prefers-reduced-motion: reduce)")
    : null;

  function animationsDesactivees() {
    return (
      document.documentElement.classList.contains("sf-motion-paused") ||
      Boolean(reducedMotionQuery && reducedMotionQuery.matches)
    );
  }

  function initPublicDrawer() {
    var drawer = document.getElementById("sf-pub-drawer");
    var burger = document.querySelector("[data-sf-pub-burger]");
    var closeBtn = document.querySelector("[data-sf-pub-close]");
    var backdrop = document.querySelector("[data-sf-pub-backdrop]");

    if (!drawer || !burger || !closeBtn || !backdrop) return;

    var background = document.querySelectorAll(".sf-pub-nav, .sf-pub-page > main, .sf-pub-footer");
    var mobile = window.matchMedia("(max-width: 960px)");

    function isOpen() {
      return drawer.classList.contains("is-open");
    }

    function openDrawer() {
      drawer.inert = false;
      drawer.classList.add("is-open");
      backdrop.classList.add("is-open");
      burger.setAttribute("aria-expanded", "true");
      document.body.style.overflow = "hidden";
      closeBtn.focus();
      background.forEach(function (element) { element.inert = true; });
    }

    function closeDrawer(restoreFocus) {
      if (!isOpen()) return;
      drawer.classList.remove("is-open");
      backdrop.classList.remove("is-open");
      burger.setAttribute("aria-expanded", "false");
      document.body.style.overflow = "";
      background.forEach(function (element) { element.inert = false; });
      if (restoreFocus) burger.focus();
      drawer.inert = true;
    }

    burger.addEventListener("click", function () {
      if (isOpen()) {
        closeDrawer(true);
      } else {
        openDrawer();
      }
    });

    closeBtn.addEventListener("click", function () {
      closeDrawer(true);
    });

    backdrop.addEventListener("click", function () {
      closeDrawer(true);
    });

    drawer.querySelectorAll("a").forEach(function (link) {
      link.addEventListener("click", function () {
        closeDrawer(false);
        if (!link.hash) return;
        var target = document.getElementById(link.hash.slice(1));
        if (target) {
          target.tabIndex = -1;
          target.focus({ preventScroll: true });
        }
      });
    });

    document.addEventListener("keydown", function (event) {
      if (!isOpen()) return;
      if (event.key === "Escape") {
        event.preventDefault();
        closeDrawer(true);
      }
      if (event.key !== "Tab") return;
      var items = drawer.querySelectorAll("a[href], button:not(:disabled)");
      var first = items[0];
      var last = items[items.length - 1];
      if (document.activeElement === (event.shiftKey ? first : last)) {
        event.preventDefault();
        (event.shiftKey ? last : first).focus();
      }
    });

    mobile.addEventListener("change", function () {
      if (!mobile.matches && isOpen()) closeDrawer(false);
    });
    drawer.inert = true;
  }

  function initScrollReveal() {
    var nodes = document.querySelectorAll("[data-sf-reveal]");
    if (!nodes.length) return;

    if (
      animationsDesactivees() ||
      typeof window.IntersectionObserver !== "function"
    ) {
      return;
    }

    var viewportHeight = window.innerHeight || document.documentElement.clientHeight || 800;

    function revealNode(el) {
      el.classList.remove("sf-reveal-pending");
      el.classList.add("is-revealed");
    }

    function revealVisibleNodes() {
      var vh = window.innerHeight || document.documentElement.clientHeight || 800;
      nodes.forEach(function (el) {
        if (!el.classList.contains("sf-reveal-pending")) return;
        var rect = el.getBoundingClientRect();
        if (rect.top <= vh + 120) {
          revealNode(el);
        }
      });
    }

    nodes.forEach(function (el) {
      var rect = el.getBoundingClientRect();
      if (rect.top > viewportHeight * 0.94) {
        el.classList.add("sf-reveal-pending");
      }
    });

    var observer = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            revealNode(entry.target);
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.01, rootMargin: "160px 0px 120px 0px" }
    );

    nodes.forEach(function (el) {
      if (el.classList.contains("sf-reveal-pending")) {
        observer.observe(el);
      }
    });

    window.addEventListener("scroll", revealVisibleNodes, { passive: true });
    window.addEventListener("hashchange", revealVisibleNodes);
  }

  function initPasswordToggle() {
    var toggle = document.querySelector("[data-sf-pwd-toggle]");
    var input = document.getElementById("password");
    if (!toggle || !input) return;

    var eyeOpen = toggle.querySelector("[data-sf-eye-open]");
    var eyeOff = toggle.querySelector("[data-sf-eye-off]");

    function sync(visible) {
      input.type = visible ? "text" : "password";
      toggle.setAttribute("aria-pressed", visible ? "true" : "false");
      toggle.setAttribute(
        "title",
        visible ? "Masquer le mot de passe" : "Afficher le mot de passe"
      );
      if (eyeOpen) eyeOpen.hidden = visible;
      if (eyeOff) eyeOff.hidden = !visible;
    }

    sync(false);

    toggle.addEventListener("click", function () {
      sync(input.type === "password");
    });
  }

  function initActiveSectionLinks() {
    var links = Array.prototype.slice.call(
      document.querySelectorAll("[data-sf-pub-link]")
    );
    if (!links.length || typeof window.IntersectionObserver !== "function") return;

    var sections = links
      .map(function (link) {
        var href = link.getAttribute("href");
        return href && href.charAt(0) === "#" ? document.querySelector(href) : null;
      })
      .filter(Boolean);

    if (!sections.length) return;

    var observer = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (!entry.isIntersecting) return;
          var id = "#" + entry.target.id;
          links.forEach(function (link) {
            link.classList.toggle("is-active", link.getAttribute("href") === id);
          });
        });
      },
      { rootMargin: "-35% 0px -55% 0px" }
    );

    sections.forEach(function (sec) {
      observer.observe(sec);
    });
  }

  document.addEventListener("DOMContentLoaded", function () {
    initPublicDrawer();
    initScrollReveal();
    initPasswordToggle();
    initActiveSectionLinks();
  });
})();
