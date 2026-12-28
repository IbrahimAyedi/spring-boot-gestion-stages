import {
  ApiError,
  apiDelete,
  apiGet,
  apiPost,
  apiPut,
} from "./apiClient";

export async function listerEtudiants(signal) {
  const etudiants = await apiGet("/api/etudiants", { signal });
  if (!Array.isArray(etudiants)) {
    throw new ApiError("Réponse API invalide.");
  }
  return etudiants;
}

export function supprimerEtudiant(id, signal) {
  return apiDelete(`/api/etudiants/${encodeURIComponent(id)}?confirmer=true`, { signal });
}

export function ajouterEtudiant(donnees, signal) {
  return apiPost("/api/etudiants", donnees, {
    expectedStatus: 201,
    signal,
  });
}

export async function modifierEtudiant(id, donnees, signal) {
  const etudiant = await apiPut(
    `/api/etudiants/${encodeURIComponent(id)}`,
    donnees,
    {
      expectedStatus: 200,
      notFoundMessage: "Étudiant introuvable.",
      signal,
    }
  );

  if (
    etudiant?.id !== id ||
    typeof etudiant.matricule !== "string" ||
    typeof etudiant.nom !== "string" ||
    typeof etudiant.prenom !== "string" ||
    typeof etudiant.email !== "string"
  ) {
    throw new ApiError(
      "La réponse de modification ne contient pas l’étudiant attendu."
    );
  }

  return etudiant;
}
