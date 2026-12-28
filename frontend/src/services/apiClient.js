const MESSAGE_SESSION_REQUISE =
  "Authentification requise ou session expirée. Veuillez vous reconnecter avec un compte administrateur.";

const erreursHttp = {
  400: ["VALIDATION_ERROR", "Les données envoyées sont invalides."],
  401: ["UNAUTHORIZED", MESSAGE_SESSION_REQUISE],
  403: ["FORBIDDEN", "Accès interdit. Vous n'avez pas les droits nécessaires."],
  404: ["NOT_FOUND", "La ressource demandée est introuvable."],
  409: ["CONFLICT", "Conflit détecté avec les données existantes."],
};

let requetesAdmin = null;
let gestionnaireSessionExpiree = null;

export class ApiError extends Error {
  constructor(message, { status = null, code = "API_ERROR", cause } = {}) {
    super(message, { cause });
    this.name = "ApiError";
    this.status = status;
    this.code = code;
    this.requiresAuth = status === 401;
    this.isNetworkError = code === "NETWORK_ERROR";
  }
}

export function definirAccesAdminAutorise(autorise) {
  if (autorise) {
    requetesAdmin ??= new AbortController();
  } else {
    requetesAdmin?.abort();
    requetesAdmin = null;
  }
}

export function definirGestionnaireSessionExpiree(handler) {
  gestionnaireSessionExpiree = handler;
}

function notifierSessionInvalide(raison) {
  definirAccesAdminAutorise(false);
  gestionnaireSessionExpiree?.(raison);
}

function erreurHttp(status, details, notFoundMessage) {
  const [code, message] = erreursHttp[status] ??
    (status >= 500
      ? ["SERVER_ERROR", "Une erreur serveur est survenue. Veuillez réessayer plus tard."]
      : ["HTTP_ERROR", `Réponse inattendue du serveur (HTTP ${status}).`]);

  return new ApiError(
    details || (status === 404 && notFoundMessage) || message,
    { status, code }
  );
}

export async function executerFetch(url, options) {
  try {
    return await fetch(url, { credentials: "same-origin", ...options });
  } catch (error) {
    if (error instanceof TypeError) {
      throw new ApiError(
        "Impossible de joindre le serveur. Vérifiez votre connexion ou réessayez plus tard.",
        { status: 0, code: "NETWORK_ERROR", cause: error }
      );
    }
    throw error;
  }
}

function typeJson(response) {
  const type = response.headers.get("content-type")?.split(";")[0].trim().toLowerCase();
  return type === "application/json" || Boolean(type?.endsWith("+json"));
}

function redirectionConnexion(response) {
  return response.redirected && new URL(response.url).pathname === "/login";
}

async function lireErreurHttp(response, signal, notFoundMessage) {
  let details;
  if (response.status < 500 && typeJson(response)) {
    const corps = await response.json().catch(() => null);
    signal?.throwIfAborted();
    if (typeof corps?.message === "string") details = corps.message;
  }
  return erreurHttp(response.status, details, notFoundMessage);
}

async function lireJson(response, signal) {
  try {
    if (!typeJson(response)) {
      throw new TypeError("Type de contenu non JSON");
    }
    const donnees = await response.json();
    signal?.throwIfAborted();
    return donnees;
  } catch (cause) {
    signal?.throwIfAborted();
    throw new ApiError("La réponse JSON du serveur est invalide.", {
      status: response.status,
      code: "INVALID_RESPONSE",
      cause,
    });
  }
}

// Une lecture distingue un changement de session d'un refus de la mutation.
// La mutation initiale n'est jamais renvoyée.
async function analyserRefus403(signal, mutation) {
  let session;
  try {
    session = await apiGet("/api/me", { requiresAdmin: false, signal });
  } catch (error) {
    signal?.throwIfAborted();
    if (error.status === 401) {
      notifierSessionInvalide("expired");
      return error;
    }
  }

  signal?.throwIfAborted();
  if (["ENSEIGNANT", "ETUDIANT"].includes(session?.role)) {
    notifierSessionInvalide("forbidden");
  }
  if (session?.role === "ADMIN" && mutation) {
    return new ApiError(
      "Action refusée. Actualisez la page si le jeton CSRF a expiré.",
      { status: 403, code: "CSRF_OR_FORBIDDEN" }
    );
  }
  return erreurHttp(403);
}

export async function obtenirJetonCsrf(signal) {
  const donnees = await apiGet("/api/session/csrf", {
    signal,
    requiresAdmin: false,
  });
  if (
    typeof donnees?.headerName !== "string" ||
    !donnees.headerName ||
    typeof donnees?.token !== "string" ||
    !donnees.token
  ) {
    throw new ApiError("Jeton CSRF invalide reçu du serveur.", {
      code: "INVALID_CSRF",
    });
  }
  return donnees;
}

async function executerRequete(url, options) {
  const { method, body, requiresAdmin = true, expectedStatus, notFoundMessage } = options;
  let { signal } = options;
  if (requiresAdmin) {
    if (!requetesAdmin) throw erreurHttp(401);
    signal = signal
      ? AbortSignal.any([signal, requetesAdmin.signal])
      : requetesAdmin.signal;
  }
  signal?.throwIfAborted();

  const mutation = method !== "GET";
  const headers = { Accept: "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (mutation) {
    try {
      const csrf = await obtenirJetonCsrf(signal);
      headers[csrf.headerName] = csrf.token;
    } catch (error) {
      if (requiresAdmin && error.status === 401 && !signal.aborted) {
        notifierSessionInvalide("expired");
      }
      throw error;
    }
  }
  signal?.throwIfAborted();

  const response = await executerFetch(url, {
    method,
    signal,
    cache: mutation ? undefined : "no-store",
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  signal?.throwIfAborted();

  if (response.status === 401 || redirectionConnexion(response)) {
    if (requiresAdmin) notifierSessionInvalide("expired");
    throw erreurHttp(401);
  }
  if (requiresAdmin && response.status === 403) {
    throw await analyserRefus403(signal, mutation);
  }
  if (!response.ok) {
    throw await lireErreurHttp(response, signal, notFoundMessage);
  }
  if (expectedStatus && response.status !== expectedStatus) {
    throw new ApiError(`Statut inattendu du serveur (HTTP ${response.status}).`, {
      status: response.status,
      code: "UNEXPECTED_STATUS",
    });
  }
  return response.status === 204 || options.sansCorps ? null : lireJson(response, signal);
}

export function apiGet(url, options = {}) {
  return executerRequete(url, { ...options, method: "GET" });
}

export function apiPost(url, body, options = {}) {
  return executerRequete(url, { ...options, method: "POST", body });
}

export function apiPut(url, body, options = {}) {
  return executerRequete(url, { ...options, method: "PUT", body });
}

export function apiDelete(url, options = {}) {
  return executerRequete(url, { ...options, method: "DELETE", expectedStatus: 204 });
}
