import { ApiError, apiGet, executerFetch, obtenirJetonCsrf } from "./apiClient";

const ROLES_VALIDES = new Set(["ADMIN", "ENSEIGNANT", "ETUDIANT"]);

/**
 * Vérifie la session courante via GET /api/me.
 * Retourne l'utilisateur { username, role } si connecté,
 * ou null si la session est absente / expirée (HTTP 401).
 * Lève une ApiError pour les erreurs réseau ou serveur.
 */
export async function verifierSession(signal) {
  try {
    const session = await apiGet("/api/me", {
      signal,
      requiresAdmin: false,
    });

    if (
      typeof session?.username !== "string" ||
      !session.username.trim() ||
      !ROLES_VALIDES.has(session?.role)
    ) {
      throw new ApiError("Réponse de session invalide reçue du serveur.", {
        code: "INVALID_RESPONSE",
      });
    }

    return {
      username: session.username,
      role: session.role,
    };
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return null;
    }

    throw error;
  }
}

/**
 * Déconnecte l'utilisateur via POST /logout avec un jeton CSRF valide,
 * puis vérifie que GET /api/me renvoie bien 401.
 */
export async function deconnecter() {
  let csrf;
  try {
    csrf = await obtenirJetonCsrf();
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return;
    }
    throw error;
  }

  const response = await executerFetch("/logout", {
    method: "POST",
    redirect: "manual",
    headers: {
      [csrf.headerName]: csrf.token,
    },
  });

  if (response.status === 403) {
    throw new ApiError(
      "La déconnexion a été refusée (jeton CSRF invalide ou expiré).",
      {
        status: 403,
        code: "FORBIDDEN",
      }
    );
  }

  const deconnexionAcceptee =
    response.type === "opaqueredirect" ||
    response.ok ||
    (response.status >= 300 && response.status < 400);

  if (!deconnexionAcceptee) {
    throw new ApiError(
      `Échec de la déconnexion (HTTP ${response.status}).`,
      { status: response.status }
    );
  }

  const sessionApres = await verifierSession();
  if (sessionApres !== null) {
    throw new ApiError(
      "La session est restée active après la tentative de déconnexion."
    );
  }
}
