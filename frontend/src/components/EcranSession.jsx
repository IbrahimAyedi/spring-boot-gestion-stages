import {
  ExternalLink,
  Lock,
  LogOut,
  RefreshCw,
  ShieldAlert,
  WifiOff,
} from "lucide-react";
import {
  LOGIN_URL,
  SSR_DASHBOARD_URL,
  SSR_ENSEIGNANT_URL,
  SSR_ETUDIANT_URL,
} from "../config/appConfig";

function libelleRole(role) {
  if (role === "ENSEIGNANT") return "Enseignant";
  if (role === "ETUDIANT") return "Étudiant";
  return role;
}

function lienEspaceSsr(role) {
  if (role === "ENSEIGNANT") {
    return { url: SSR_ENSEIGNANT_URL, libelle: "Accéder à mon espace enseignant (SSR)" };
  }
  if (role === "ETUDIANT") {
    return { url: SSR_ETUDIANT_URL, libelle: "Accéder à mon espace étudiant (SSR)" };
  }
  return { url: SSR_DASHBOARD_URL, libelle: "Accéder à l’interface Thymeleaf" };
}

function BrandStageFlow() {
  return (
    <div className="sf-session-brand">
      <img src="/images/stageflow-mark.svg" alt="StageFlow" width="36" height="36" />
      <span>
        Stage<em>Flow</em>
      </span>
    </div>
  );
}

export default function EcranSession({
  etatSession,
  onReverifier,
  onDeconnecter,
  erreurDeconnexion,
}) {
  if (etatSession.etat === "chargement" || etatSession.etat === "deconnexion") {
    const deconnexion = etatSession.etat === "deconnexion";
    return (
      <main className="session-gate">
        <section className="session-card sf-reveal" aria-busy="true" aria-live="polite">
          <BrandStageFlow />
          <div className="session-icon info">
            <RefreshCw size={28} className="spin-slow" aria-hidden="true" />
          </div>
          <span className="session-eyebrow">
            {deconnexion ? "DÉCONNEXION EN COURS" : "VÉRIFICATION EN COURS"}
          </span>
          <h1>{deconnexion ? "Fermeture de la session…" : "Contrôle de la session…"}</h1>
          <p>
            {deconnexion
              ? "Fermeture de votre session auprès du serveur Spring Boot."
              : "Vérification de votre authentification et de vos droits d’accès auprès du serveur Spring Boot."}
          </p>
        </section>
      </main>
    );
  }

  if (etatSession.etat === "non_connecte") {
    const expiree = Boolean(etatSession.expiree);
    return (
      <main className="session-gate">
        <section className="session-card sf-reveal" role="region" aria-labelledby="titre-connexion">
          <BrandStageFlow />
          <div className="session-icon auth">
            <Lock size={28} aria-hidden="true" />
          </div>
          <span className="session-eyebrow">ESPACE ADMINISTRATEUR</span>
          <h1 id="titre-connexion">
            {expiree ? "Session expirée" : "Connexion requise"}
          </h1>
          <p>
            {expiree
              ? "Votre session a expiré ou a été fermée. Veuillez vous reconnecter avec un compte administrateur pour continuer."
              : "L’interface React est réservée à l’administration. Connectez-vous via Spring Security avec un compte ADMIN pour y accéder."}
          </p>

          <div className="session-actions">
            <a className="session-primary-btn" href={LOGIN_URL}>
              Se connecter
              <ExternalLink size={16} aria-hidden="true" />
            </a>
            <button
              type="button"
              className="session-secondary-btn"
              onClick={onReverifier}
            >
              <RefreshCw size={16} aria-hidden="true" />
              Vérifier la session
            </button>
          </div>

          {import.meta.env.DEV && (
            <p className="session-hint">
              En développement local, authentifiez-vous sur{" "}
              <code>{LOGIN_URL}</code> puis revenez sur cette page.
            </p>
          )}
        </section>
      </main>
    );
  }

  if (etatSession.etat === "acces_refuse") {
    const { utilisateur } = etatSession;
    const espaceSsr = lienEspaceSsr(utilisateur.role);

    return (
      <main className="session-gate">
        <section className="session-card sf-reveal" role="alert" aria-labelledby="titre-refus">
          <BrandStageFlow />
          <div className="session-icon forbidden">
            <ShieldAlert size={28} aria-hidden="true" />
          </div>
          <span className="session-eyebrow">ACCÈS INTERDIT</span>
          <h1 id="titre-refus">Espace réservé à l’administration</h1>
          <p>
            Vous êtes connecté en tant que <strong>{utilisateur.username}</strong>{" "}
            (rôle <strong>{libelleRole(utilisateur.role)}</strong>). L’interface
            React est réservée au rôle <strong>ADMIN</strong>.
          </p>

          {erreurDeconnexion && (
            <div className="session-error-box" role="alert">
              {erreurDeconnexion}
            </div>
          )}

          <div className="session-actions">
            <a className="session-primary-btn" href={espaceSsr.url}>
              {espaceSsr.libelle}
              <ExternalLink size={16} aria-hidden="true" />
            </a>
            <a className="session-secondary-btn" href={SSR_DASHBOARD_URL}>
              Tableau de bord Thymeleaf
            </a>
            <button
              type="button"
              className="session-danger-btn"
              onClick={onDeconnecter}
            >
              <LogOut size={16} aria-hidden="true" />
              Se déconnecter
            </button>
          </div>
        </section>
      </main>
    );
  }

  const erreur = etatSession.erreur;
  const estReseau = Boolean(erreur?.isNetworkError);

  return (
    <main className="session-gate">
      <section className="session-card sf-reveal" role="alert" aria-labelledby="titre-erreur">
        <BrandStageFlow />
        <div className="session-icon forbidden">
          <WifiOff size={28} aria-hidden="true" />
        </div>
        <span className="session-eyebrow">
          {estReseau ? "ERREUR RÉSEAU" : "ERREUR TECHNIQUE"}
        </span>
        <h1 id="titre-erreur">
          {estReseau
            ? "Serveur inaccessible"
            : "Impossible de vérifier la session"}
        </h1>
        <p>
          {erreur?.message ||
            "Une erreur est survenue lors de la vérification de votre session."}
        </p>

        <div className="session-actions">
          <button
            type="button"
            className="session-primary-btn"
            onClick={onReverifier}
          >
            <RefreshCw size={16} aria-hidden="true" />
            Réessayer
          </button>
        </div>
      </section>
    </main>
  );
}
