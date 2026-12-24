export function bouclerFocus(event, zone) {
  if (event.key !== "Tab") return;

  const elements = [...zone.querySelectorAll("a[href], button, input, select, textarea, [tabindex]")]
    .filter((element) =>
      element.tabIndex >= 0 &&
      !element.matches(":disabled") &&
      element.getClientRects().length > 0 &&
      getComputedStyle(element).visibility === "visible"
    );
  const premier = elements[0];
  const dernier = elements.at(-1);
  const actif = document.activeElement;

  if (!elements.includes(actif) || actif === (event.shiftKey ? premier : dernier)) {
    event.preventDefault();
    (event.shiftKey ? dernier : premier)?.focus();
  }
}
