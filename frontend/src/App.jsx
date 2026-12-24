import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import {
  ArrowLeftRight,
  ArrowRight,
  BriefcaseBusiness,
  Building2,
  CheckCircle2,
  ChevronRight,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Menu,
  PauseCircle,
  Sparkles,
  UsersRound,
  X,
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
import { bouclerFocus } from "./utils/focus";
import "./App.css";

const MOTION_STORAGE_KEY = "sf_motion_paused";

const navigation = [
  {
    id: "Tableau de bord",
    icon: LayoutDashboard,
    title: "Tableau de bord",
  },
  {
    id: "Étudiants",
    icon: GraduationCap,
    page: EtudiantsPage,
    theme: "blue",
    title: "Gestion des étudiants",
    description: "Consultez et administrez les dossiers étudiants.",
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
    description: "Administration des entreprises d’accueil.",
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
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [motionPaused, setMotionPaused] = useState(() => {
    try {
      return window.sessionStorage.getItem(MOTION_STORAGE_KEY) === "1";
    } catch {
      return false;
    }
  });

  const burgerRef = useRef(null);
  const closeDrawerRef = useRef(null);
  const titrePageRef = useRef(null);
  const focusTitre = useRef(false);

  useEffect(() => {
    document.documentElement.classList.toggle("sf-motion-paused", motionPaused);
    try {
      window.sessionStorage.setItem(MOTION_STORAGE_KEY, motionPaused ? "1" : "0");
    } catch {
      // Ignorer si sessionStorage est indisponible
    }
  }, [motionPaused]);

  const fermerTiroir = useCallback((restaurerFocus = false) => {
    setDrawerOpen(false);
    if (restaurerFocus) {
      window.requestAnimationFrame(() => burgerRef.current?.focus());
    }
  }, []);

  const ouvrirTiroir = useCallback(() => {
    setDrawerOpen(true);
  }, []);

  useLayoutEffect(() => {
    if (drawerOpen) closeDrawerRef.current?.focus();
  }, [drawerOpen]);

  useLayoutEffect(() => {
    if (!focusTitre.current) return;
    focusTitre.current = false;
    titrePageRef.current?.focus();
  }, [activePage]);

  useEffect(() => {
    if (!drawerOpen) return;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    function onKeyDown(event) {
      if (event.key === "Escape") {
        event.preventDefault();
        fermerTiroir(true);
      }
    }

    function onResize() {
      if (window.innerWidth > 1024) {
        fermerTiroir(false);
      }
    }

    document.addEventListener("keydown", onKeyDown);
    window.addEventListener("resize", onResize);
    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", onKeyDown);
      window.removeEventListener("resize", onResize);
    };
  }, [drawerOpen, fermerTiroir]);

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
      setDrawerOpen(false);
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
    setDrawerOpen(false);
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

  function naviguerVers(pageId) {
    if (pageId === activePage) {
      if (drawerOpen) fermerTiroir(true);
      return;
    }
    focusTitre.current = true;
    setActivePage(pageId);
    fermerTiroir(false);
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
  const initials = initialesUtilisateur(utilisateur.username);

  return (
    <div className="sf-shell sf-react-shell">
      <div
        className={drawerOpen ? "sf-backdrop is-open" : "sf-backdrop"}
        onClick={() => fermerTiroir(true)}
        aria-hidden="true"
      />

      {/* ===== SIDEBAR UNIFIÉE STAGEFLOW ===== */}
      <aside
        id="sf-sidebar"
        className={drawerOpen ? "sf-sidebar is-open" : "sf-sidebar"}
        aria-label="Navigation principale"
        onKeyDown={drawerOpen ? (event) => bouclerFocus(event, event.currentTarget) : undefined}
      >
        <div className="sf-brand">
          <img
            className="sf-brand-mark"
            src="/images/stageflow-mark.svg"
            alt="StageFlow"
            width="42"
            height="42"
          />
          <div className="sf-brand-text">
            <span className="sf-brand-name">
              Stage<span>Flow</span>
            </span>
            <span className="sf-brand-space">Administration</span>
          </div>
          <button
            ref={closeDrawerRef}
            type="button"
            className="sf-sidebar-close"
            onClick={() => fermerTiroir(true)}
            aria-label="Fermer le menu"
          >
            <X size={18} aria-hidden="true" />
          </button>
        </div>

        <div className="sf-nav-section">
          <p className="sf-nav-label">Navigation</p>
          <nav className="sf-nav-list" aria-label="Menu principal">
            {navigation.map(({ id, icon: Icon }) => {
              const active = activePage === id;
              return (
                <button
                  key={id}
                  type="button"
                  className={active ? "sf-nav-item is-active" : "sf-nav-item"}
                  aria-current={active ? "page" : undefined}
                  onClick={() => naviguerVers(id)}
                >
                  <Icon size={18} aria-hidden="true" />
                  <span>{id}</span>
                  {active && (
                    <ChevronRight className="sf-nav-chevron" size={15} aria-hidden="true" />
                  )}
                </button>
              );
            })}
          </nav>
        </div>

        <div className="sf-bridge-card">
          <div className="sf-bridge-head">
            <span>Interface</span>
            <span className="sf-bridge-mode">React CSR</span>
          </div>
          <a className="sf-bridge-link" href={SSR_DASHBOARD_URL}>
            <span>Basculer vers Thymeleaf SSR</span>
            <ArrowLeftRight size={15} aria-hidden="true" />
          </a>
        </div>

        <div className="sf-sidebar-footer">
          <div className="sf-sidebar-user">
            <div className="sf-avatar" aria-hidden="true">
              {initials}
            </div>
            <div className="sf-user-info">
              <strong>{utilisateur.username}</strong>
              <span>Administrateur</span>
            </div>
          </div>

          <button
            type="button"
            className="sf-logout-full"
            onClick={gererDeconnexion}
          >
            <LogOut size={16} aria-hidden="true" />
            <span>Déconnexion</span>
          </button>

          <div className="sf-sidebar-academic">
            <span>IIT · 2026/2027</span>
            <span>StageFlow</span>
          </div>
        </div>
      </aside>

      {/* ===== CONTENU PRINCIPAL ===== */}
      <div className="sf-main" inert={drawerOpen}>
        <header className="sf-topbar">
          <div className="sf-topbar-left">
            <button
              ref={burgerRef}
              type="button"
              className="sf-burger"
              aria-controls="sf-sidebar"
              aria-expanded={drawerOpen}
              aria-label={drawerOpen ? "Fermer le menu" : "Ouvrir le menu"}
              onClick={drawerOpen ? () => fermerTiroir(true) : ouvrirTiroir}
            >
              <Menu size={20} aria-hidden="true" />
            </button>

            <div className="sf-topbar-title-group">
              <nav className="sf-breadcrumb" aria-label="Fil d'Ariane">
                <span>StageFlow</span>
                <span>/</span>
                <span>Administration</span>
                <span>/</span>
                <strong aria-current="page">{activePage}</strong>
              </nav>
              <p className="sf-topbar-title">{pageCourante.title}</p>
            </div>
          </div>

          <div className="sf-topbar-right">
            <button
              type="button"
              className="sf-motion-btn"
              aria-pressed={motionPaused}
              title={
                motionPaused
                  ? "Réactiver les animations décoratives"
                  : "Suspendre les animations décoratives"
              }
              aria-label="Suspendre les animations décoratives"
              onClick={() => setMotionPaused((prev) => !prev)}
            >
              <PauseCircle size={17} aria-hidden="true" />
            </button>

            <a
              className="sf-switch-pill"
              href={SSR_DASHBOARD_URL}
              title="Basculer vers l'interface Thymeleaf"
            >
              <ArrowLeftRight size={15} aria-hidden="true" />
              <span>Interface Thymeleaf</span>
            </a>

            <div className="sf-user-chip">
              <div className="sf-avatar" aria-hidden="true">
                {initials}
              </div>
              <div className="sf-user-chip-meta">
                <strong>{utilisateur.username}</strong>
                <span>Administrateur</span>
              </div>
            </div>

            <button
              type="button"
              className="sf-logout-chip"
              onClick={gererDeconnexion}
              title="Se déconnecter"
            >
              <LogOut size={15} aria-hidden="true" />
              <span>Déconnexion</span>
            </button>
          </div>
        </header>

        <main className="sf-content">
          {erreurDeconnexion && (
            <div className="students-error topbar-alert" role="alert">
              {erreurDeconnexion}
            </div>
          )}

          {isHome ? (
            <div className="sf-bento">
              <section className="sf-hero sf-reveal">
                <div className="sf-hero-content">
                  <span className="sf-eyebrow">
                    <Sparkles size={14} aria-hidden="true" />
                    <span>STAGEFLOW · ADMINISTRATION REACT</span>
                  </span>

                  <h1 ref={titrePageRef} tabIndex={-1}>
                    Pilotez vos <span className="sf-text-gradient">stages</span> en temps réel.
                  </h1>

                  <p>
                    Un espace centralisé pour administrer les étudiants, les encadrants pédagogiques, les entreprises d’accueil et l’organisation des stages.
                  </p>

                  <div className="sf-hero-actions">
                    <button
                      type="button"
                      className="sf-btn sf-btn-primary"
                      onClick={() => naviguerVers("Stages")}
                    >
                      <span>Gérer les stages</span>
                      <ArrowRight size={17} aria-hidden="true" />
                    </button>
                    <a className="sf-btn sf-btn-secondary" href={SSR_DASHBOARD_URL}>
                      <ArrowLeftRight size={16} aria-hidden="true" />
                      <span>Ouvrir le dashboard Thymeleaf</span>
                    </a>
                  </div>
                </div>

                <div className="sf-hero-stage" aria-hidden="true">
                  <div className="sf-hero-3d-wrap">
                    <img
                      className="sf-hero-illustration"
                      src="/images/stageflow-hero-3d.svg"
                      alt=""
                      width="360"
                      height="280"
                    />
                    <div className="sf-float-chip chip-top">
                      <CheckCircle2 size={15} />
                      <span>8 indicateurs réels</span>
                    </div>
                    <div className="sf-float-chip chip-bottom">
                      <BriefcaseBusiness size={15} />
                      <span>IIT · 2026 / 2027</span>
                    </div>
                  </div>
                </div>
              </section>

              <StatistiquesDashboard onNavigate={naviguerVers} />

              <section className="sf-reveal sf-delay-3" aria-labelledby="titre-modules">
                <div className="sf-section-head">
                  <div>
                    <h2 id="titre-modules">Modules de gestion</h2>
                    <p>Accès direct aux quatre référentiels administratifs REST.</p>
                  </div>
                </div>

                <div className="sf-modules-grid">
                  {modules.map(({ id, title, description, icon: Icon, theme }) => (
                    <button
                      key={id}
                      type="button"
                      className="sf-module-card"
                      onClick={() => naviguerVers(id)}
                    >
                      <span className={theme === "purple" ? "sf-module-icon is-violet" : "sf-module-icon"}>
                        <Icon size={24} aria-hidden="true" />
                      </span>

                      <span className="sf-module-body">
                        <strong>{title}</strong>
                        <span>{description}</span>
                      </span>

                      <ArrowRight className="sf-module-arrow" size={18} aria-hidden="true" />
                    </button>
                  ))}
                </div>
              </section>
            </div>
          ) : (
            <div className="sf-react-fade" key={activePage}>
              <section className="sf-page-head">
                <div className="sf-page-head-icon">
                  <ActiveIcon size={26} aria-hidden="true" />
                </div>
                <div>
                  <span className="sf-eyebrow">ESPACE DE GESTION</span>
                  <h1 ref={titrePageRef} tabIndex={-1}>{pageCourante.title}</h1>
                  <p>{pageCourante.description}</p>
                </div>
              </section>

              <PageGestion />
            </div>
          )}

          <footer className="sf-footer">
            <span>
              Gestion des stages et du suivi des étudiants · Institut International de Technologie — 2026/2027
            </span>
            <span>Interface StageFlow (React CSR)</span>
          </footer>
        </main>
      </div>
    </div>
  );
}

export default App;
