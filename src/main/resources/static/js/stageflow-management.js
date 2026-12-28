(function () {
  "use strict";

  function initDeleteDialogs() {
    document.querySelectorAll("[data-sf-delete]").forEach(function (trigger) {
      var dialog = document.getElementById(trigger.getAttribute("aria-controls"));
      if (!dialog || typeof dialog.showModal !== "function") return;

      trigger.disabled = false;
      trigger.addEventListener("click", function () {
        dialog.showModal();
      });
      dialog.querySelector("[data-sf-cancel]").addEventListener("click", function () {
        if (!dialog.querySelector("form").hasAttribute("aria-busy")) dialog.close();
      });
      dialog.addEventListener("cancel", function (event) {
        if (dialog.querySelector("form").hasAttribute("aria-busy")) event.preventDefault();
      });
      dialog.addEventListener("close", function () {
        trigger.focus({ preventScroll: true });
      });
    });
  }

  function initSubmitLocks() {
    var forms = document.querySelectorAll("[data-sf-submit-once]");
    forms.forEach(function (form) {
      form.addEventListener("submit", function (event) {
        if (form.hasAttribute("aria-busy")) {
          event.preventDefault();
          return;
        }
        if (event.defaultPrevented) return;
        form.setAttribute("aria-busy", "true");
        if (event.submitter) event.submitter.setAttribute("aria-disabled", "true");
      });
    });

    window.addEventListener("pageshow", function () {
      forms.forEach(function (form) {
        form.removeAttribute("aria-busy");
        form.querySelectorAll("[aria-disabled]").forEach(function (control) {
          control.removeAttribute("aria-disabled");
        });
      });
    });
  }

  initDeleteDialogs();
  initSubmitLocks();
})();

document.querySelectorAll("[data-secret]").forEach(function (button) {
  button.addEventListener("click", function () {
    const field = document.getElementById(button.getAttribute("aria-controls"));
    const show = field.type === "password";
    field.type = show ? "text" : "password";
    button.setAttribute("aria-pressed", String(show));
    button.setAttribute("aria-label", (show ? "Masquer" : "Afficher") + " le mot de passe");
  });
});

window.addEventListener("pagehide", function () {
  document.querySelectorAll("[autocomplete=new-password]").forEach(function (field) {
    field.value = "";
    field.type = "password";
  });
});
