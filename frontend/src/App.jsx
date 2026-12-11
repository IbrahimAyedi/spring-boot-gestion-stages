import { useCallback, useEffect, useState } from "react";
import {
  ArrowRight,
  BriefcaseBusiness,
  Building2,
  ChevronRight,
  CircleCheck,
  ExternalLink,
  GraduationCap,
  Layers3,
  LayoutDashboard,
  LogOut,
  ShieldCheck,
  UsersRound,
} from "lucide-react";

import EcranSession from "./components/EcranSession";
import EnseignantsPage from "./components/EnseignantsPage";
import EntreprisesPage from "./components/EntreprisesPage";
import EtudiantsPage from "./components/EtudiantsPage";
import StagesPage from "./components/StagesPage";
import StatistiquesDashboard from "./components/StatistiquesDashboard";
import {
  LOGOUT_REDIRECT_URL,
  SSR_DASHBOARD_URL,
} from "./config/appConfig";
import {
  definirAccesAdminAutorise,
  definirGestionnaireSessionExpiree,
} from "./services/apiClient";
import { deconnecter, verifierSession } from "./services/authService";
import "./App.css";

const navigation = [
  {
    id: "Tableau de bord",
    icon: LayoutDashboard,
  },
  {
    id: "Étudiants",
    icon: GraduationCap,
    page: EtudiantsPage,
    theme: "blue",
    title: "Gestion des étudiants",
    description: "Consultez et gérez les dossiers étudiants.",
  },
  {
    id: "Enseignants",
    icon: UsersRound,
    page: EnseignantsPage,
    theme: "purple",
    title: "Gestion des enseignants",
    description: "Administration des encadrants pédagogiques.",
  },
  {
    id: "Entreprises",
    icon: Building2,
    page: EntreprisesPage,
    theme: "blue",
    title: "Gestion des entreprises",
    description: "Administration des entreprises d'accueil.",
  },
  {
    id: "Stages",
    icon: BriefcaseBusiness,
    page: StagesPage,
    theme: "purple",
    title: "Gestion des stages",
    description: "Organisation des stages et des affectations.",
  },
];

const modules = navigation.filter(({ page }) => page);

function initialesUtilisateur(username) {
  if (!username) return "AD";
  const parties = username.trim().split(/[\s._-]+/).filter(Boolean);
  if (parties.length >= 2) {
    return (parties[0][0] + parties[1][0]).toUpperCase();
  }
  return username.slice(0, 2).toUpperCase();
}

function App() {
  const [etatSession, setEtatSession] = useState({ etat: "chargement" });
  const [activePage, setActivePage] = useState("Tableau de bord");
  const [erreurDeconnexion, setErreurDeconnexion] = useState("");
  const [verificationNonce, setVerificationNonce] = useState(0);

  const relancerVerification = useCallback(() => {
    definirAccesAdminAutorise(false);
    setErreurDeconnexion("");
    setEtatSession({ etat: "chargement" });
    setVerificationNonce((n) => n + 1);
  }, []);

  useEffect(() => {
    definirGestionnaireSessionExpiree((raison) => {
      setActivePage("Tableau de bord");
      setErreurDeconnexion("");
      if (raison === "forbidden") {
        relancerVerification();
      } else {
        setEtatSession({ etat: "non_connecte", expiree: true });
      }
    });

    return () => {
      definirGestionnaireSessionExpiree(null);
      definirAccesAdminAutorise(false);
    };
  }, [relancerVerification]);

  useEffect(() => {
    const controller = new AbortController();

    async function chargerSession() {
      try {
        const utilisateur = await verifierSession(controller.signal);
        if (controller.signal.aborted) return;
        definirAccesAdminAutorise(utilisateur?.role === "ADMIN");

        if (!utilisateur) {
          setEtatSession({ etat: "non_connecte", expiree: false });
        } else if (utilisateur.role === "ADMIN") {
          setEtatSession({ etat: "autorise", utilisateur });
        } else {
          setEtatSession({ etat: "acces_refuse", utilisateur });
        }
      } catch (error) {
        if (!controller.signal.aborted) {
          setEtatSession({ etat: "erreur", erreur: error });
        }
      }
    }

    chargerSession();

    return () => controller.abort();
  }, [verificationNonce]);

  async function gererDeconnexion() {
    definirAccesAdminAutorise(false);
    setEtatSession({ etat: "deconnexion" });
    setActivePage("Tableau de bord");
    setErreurDeconnexion("");

    try {
      await deconnecter();
      setEtatSession({ etat: "non_connecte", expiree: false });
      window.location.assign(LOGOUT_REDIRECT_URL);
    } catch (error) {
      setErreurDeconnexion(
        error?.message || "Impossible de finaliser la déconnexion."
      );
      setEtatSession({ etat: "chargement" });
      setVerificationNonce((n) => n + 1);
    }
  }

  if (etatSession.etat !== "autorise") {
    return (
      <EcranSession
        etatSession={etatSession}
        onReverifier={relancerVerification}
        onDeconnecter={gererDeconnexion}
        erreurDeconnexion={erreurDeconnexion}
      />
    );
  }

  const { utilisateur } = etatSession;
  const pageCourante =
    navigation.find((item) => item.id === activePage) || navigation[0];
  const isHome = pageCourante.id === "Tableau de bord";
  const ActiveIcon = pageCourante.icon;
  const PageGestion = pageCourante.page;

  return (
    <div className="app-shell">
      {/* Navigation latérale */}
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-logo">
            <GraduationCap size={25} />
          </div>
          <div className="brand-text">
            <strong>Gestion des stages</strong>
            <span>Espace administrateur</span>
          </div>
        </div>

        <div className="sidebar-menu">
          <p className="menu-label">MENU PRINCIPAL</p>

          <nav aria-label="Navigation principale">
            {navigation.map(({ id, icon: Icon }) => (
              <button
                key={id}
                type="button"
                className={activePage === id ? "nav-link active" : "nav-link"}
                aria-current={activePage === id ? "page" : undefined}
                onClick={() => setActivePage(id)}
              >
                <Icon size={19} />
                <span>{id}</span>
                {activePage === id && (
                  <ChevronRight className="nav-chevron" size={16} />
                )}
              </button>
            ))}
          </nav>
        </div>

        <div className="sidebar-bottom">
          <div className="sidebar-info-icon">
            <ShieldCheck size={21} />
          </div>
          <strong>Projet universitaire</strong>
          <p>Architecture Spring Boot, React et PostgreSQL.</p>
          <span className="sidebar-tag">IIT · 2026 / 2027</span>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div className="breadcrumb">
            <span>Administration</span>
            <ChevronRight size={15} />
            <strong>{activePage}</strong>
          </div>

          <div className="topbar-right">
            <a
              className="topbar-ssr-link"
              href={SSR_DASHBOARD_URL}
              title="Basculer vers l'interface Thymeleaf"
            >
              <span>Interface Thymeleaf</span>
              <ExternalLink size={14} aria-hidden="true" />
            </a>

            <div className="user-session-badge">
              <div className="profile-avatar" aria-hidden="true">
                {initialesUtilisateur(utilisateur.username)}
              </div>
              <div className="user-session-meta">
                <strong>{utilisateur.username}</strong>
                <span>Administrateur</span>
              </div>
            </div>

            <button
              type="button"
              className="logout-button"
              onClick={gererDeconnexion}
            >
              <LogOut size={15} aria-hidden="true" />
              <span>Déconnexion</span>
            </button>
          </div>
        </header>

        <div className="page-container">
          {erreurDeconnexion && (
            <div className="students-error topbar-alert" role="alert">
              {erreurDeconnexion}
            </div>
          )}

          {isHome ? (
            <>
              {/* Présentation du tableau de bord */}
              <section className="hero">
                <div className="hero-content">
                  <span className="hero-eyebrow">
                    PLATEFORME DE GESTION ACADÉMIQUE
                  </span>

                  <h1>
                    Simplifiez le suivi
                    <br />
                    de vos stages.
                  </h1>

                  <p>
                    Un espace centralisé pour organiser les étudiants, les
                    encadrants, les entreprises et le suivi pédagogique des
                    stages.
                  </p>

                  <button
                    className="hero-button"
                    type="button"
                    onClick={() => setActivePage("Étudiants")}
                  >
                    Explorer les étudiants
                    <ArrowRight size={18} />
                  </button>
                </div>

                <div className="hero-visual" aria-hidden="true">
                  <div className="visual-circle">
                    <Layers3 size={64} strokeWidth={1.4} />
                  </div>

                  <span className="floating-icon icon-one">
                    <GraduationCap size={24} />
                  </span>

                  <span className="floating-icon icon-two">
                    <BriefcaseBusiness size={23} />
                  </span>

                  <span className="floating-icon icon-three">
                    <CircleCheck size={23} />
                  </span>
                </div>
              </section>

              <StatistiquesDashboard />

              <div className="section-heading modules-heading">
                <div>
                  <h2>Modules de gestion</h2>
                </div>
              </div>

              <div className="modules-grid">
                {modules.map(
                  ({
                    id,
                    title,
                    description,
                    icon: Icon,
                    theme,
                  }) => (
                    <button
                      key={id}
                      className="module-card"
                      type="button"
                      onClick={() => setActivePage(id)}
                    >
                      <span className={`module-icon ${theme}`}>
                        <Icon size={26} />
                      </span>

                      <span className="module-info">
                        <strong>{title}</strong>
                        <span>{description}</span>
                      </span>

                      <ArrowRight className="module-arrow" size={20} />
                    </button>
                  )
                )}
              </div>
            </>
          ) : (
            <>
              <section className="page-title">
                <div className="page-title-icon">
                  <ActiveIcon size={28} />
                </div>

                <div>
                  <span className="page-eyebrow">ESPACE DE GESTION</span>
                  <h1>{pageCourante.title}</h1>
                  <p>{pageCourante.description}</p>
                </div>
              </section>

              <PageGestion />
            </>
          )}

          <footer className="footer">
            <span>Gestion des stages · Projet universitaire</span>
            <span>Espace administrateur React</span>
          </footer>
        </div>
      </main>
    </div>
  );
}

export default App;
