/**
 * Retourne deux initiales majuscules à partir du prénom et du nom (ou nom seul).
 */
export function initialesPersonne(prenom, nom, fallback = "SF") {
  const parties = [prenom, nom]
    .filter((val) => typeof val === "string" && val.trim().length > 0)
    .map((val) => val.trim());

  if (parties.length >= 2) {
    return (parties[0][0] + parties[1][0]).toUpperCase();
  }
  if (parties.length === 1) {
    return parties[0].slice(0, 2).toUpperCase();
  }
  return fallback;
}

/**
 * Formate une date ISO (AAAA-MM-JJ) au format français JJ/MM/AAAA.
 */
export function dateFrancaise(date) {
  if (!date || typeof date !== "string") return "—";
  return date.split("-").reverse().join("/");
}
