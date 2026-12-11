
export class ErreurAccesApi extends Error {}

const messageConnexion = "Session absente ou expirée. Reconnectez-vous avec le compte ADMIN.";

function messageHttp(response, details) {
  if (details) {
    return details;
  }

  switch (response.status) {
    case 400:
      return "Les données envoyées sont invalides.";
    case 404:
      return "Ressource API introuvable.";
    case 409:
      return "Un étudiant avec ce matricule ou cet email existe déjà.";
    default:
      return response.status >= 500
        ? `API indisponible (HTTP ${response.status}).`
        : `Réponse inattendue : HTTP ${response.status}.`;
  }
}

async function lireJson(response, messageIntrouvable) {
  if (response.redirected || response.status === 401) {
    throw new ErreurAccesApi(messageConnexion);
  }
  if (response.status === 403) {
    throw new ErreurAccesApi(
      "Accès refusé ou jeton CSRF expiré. Reconnectez-vous avec le compte ADMIN."
    );
  }

  const type = response.headers.get("content-type") || "";
  if (response.ok && type.includes("text/html")) {
    throw new ErreurAccesApi(messageConnexion);
  }
  let donnees;

  if (type.includes("application/json")) {
    try {
      donnees = await response.json();
    } catch (error) {
      throw new Error("La réponse JSON du serveur est invalide.", {
        cause: error,
      });
    }
  }

  if (!response.ok) {
    const details = donnees?.message || (response.status === 404 ? messageIntrouvable : undefined);
    throw new Error(messageHttp(response, details));
  }

  if (!type.includes("application/json")) {
    throw new Error(`Le serveur a renvoyé une réponse non JSON (HTTP ${response.status}).`);
  }

  return donnees;
}

async function demander(url, options) {
  try {
    return await fetch(url, options);
  } catch (error) {
    if (error instanceof TypeError) {
      throw new Error(
        "Impossible de joindre l'API. Vérifiez que le serveur est disponible.",
        { cause: error }
      );
    }

    throw error;
  }
}

export async function listerEtudiants(signal) {
  const response = await demander("/api/etudiants", {
    credentials: "same-origin",
    signal,
    headers: { Accept: "application/json" },
  });
  const etudiants = await lireJson(response);
  if (!Array.isArray(etudiants)) {
    throw new Error("Réponse API invalide.");
  }
  return etudiants;
}

async function obtenirCsrf() {
  const csrfResponse = await demander("/api/csrf", {
    credentials: "same-origin",
    headers: { Accept: "application/json" },
    cache: "no-store",
  });
  const csrf = await lireJson(csrfResponse);

  if (
    typeof csrf?.headerName !== "string" ||
    !csrf.headerName ||
    typeof csrf.token !== "string" ||
    !csrf.token
  ) {
    throw new Error("Jeton CSRF invalide.");
  }

  return csrf;
}

async function enregistrerEtudiant(url, method, donnees, statutAttendu, messageIntrouvable) {
  const csrf = await obtenirCsrf();
  const response = await demander(url, {
    method,
    credentials: "same-origin",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(donnees),
  });

  const etudiant = await lireJson(response, messageIntrouvable);
  if (response.status !== statutAttendu) {
    throw new Error(messageHttp(response));
  }
  return etudiant;
}

export function ajouterEtudiant(donnees) {
  return enregistrerEtudiant("/api/etudiants", "POST", donnees, 201);
}

export async function modifierEtudiant(id, donnees) {
  const etudiant = await enregistrerEtudiant(
    `/api/etudiants/${encodeURIComponent(id)}`,
    "PUT",
    donnees,
    200,
    "Étudiant introuvable."
  );

  if (
    etudiant?.id !== id ||
    typeof etudiant.matricule !== "string" ||
    typeof etudiant.nom !== "string" ||
    typeof etudiant.prenom !== "string" ||
    typeof etudiant.email !== "string"
  ) {
    throw new Error("La réponse de modification ne contient pas l’étudiant attendu.");
  }
  return etudiant;
}
