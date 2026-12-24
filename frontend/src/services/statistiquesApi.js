import { ApiError, apiGet } from "./apiClient";

const compteurs = [
  "etudiants", "enseignants", "entreprises", "stages",
  "reunions", "observations", "etapes", "livrables",
];

export async function lireStatistiques(signal) {
  const statistiques = await apiGet("/api/statistiques", { signal });
  if (!compteurs.every((cle) => Number.isInteger(statistiques?.[cle]) && statistiques[cle] >= 0)) {
    throw new ApiError("Les statistiques reçues sont invalides.");
  }
  return statistiques;
}
