
function messageHttp(response, details) {
  if (details) {
    return details;
  }

  switch (response.status) {
    case 400:
      return "Les données envoyées sont invalides.";
    case 403:
      return "Accès refusé ou jeton CSRF invalide/expiré. Vérifiez la session ADMIN.";
    case 404:
      return "Endpoint API introuvable. Vérifiez la version du backend déployée.";
    case 409:
      return "Un étudiant avec ce matricule ou cet email existe déjà.";
    default:
      return response.status >= 500
        ? `API indisponible (HTTP ${response.status}).`
        : `Réponse inattendue : HTTP ${response.status}.`;
  }
}

async function lireJson(response, messageIntrouvable) {
  if (response.redirected) {
    throw new Error("Session expirée. Reconnectez-vous avec le compte ADMIN.");
  }

  const type = response.headers.get("content-type") || "";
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
    throw new Error(
      type.includes("text/html")
        ? "Le serveur a renvoyé une page HTML. Vérifiez votre session ADMIN."
        : `Le serveur a renvoyé une réponse non JSON (HTTP ${response.status}).`
    );
  }

  return donnees;
}

async function demander(url, options) {
  try {
    return await fetch(url, options);
  } catch (error) {
    if (error instanceof TypeError) {
      throw new Error(
        "Impossible de joindre l'API. Vérifiez que le backend et le proxy Vite sont disponibles.",
        { cause: error }
      );
    }

    throw error;
  }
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
