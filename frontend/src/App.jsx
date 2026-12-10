
import EtudiantsPage from "./components/EtudiantsPage";
import { useState } from "react";
import {
  LayoutDashboard,
  GraduationCap,
  BriefcaseBusiness,
  UsersRound,
  ChevronRight,
  ArrowRight,
  ShieldCheck,
  Database,
  Layers3,
  CircleCheck,
} from "lucide-react";
import "./App.css";

const navigation = [
  { label: "Accueil", icon: LayoutDashboard },
  { label: "Étudiants", icon: GraduationCap },
  { label: "Stages", icon: BriefcaseBusiness },
];

const statistics = [
  { label: "Étudiants", icon: GraduationCap },
  { label: "Stages", icon: BriefcaseBusiness },
  { label: "Encadrants", icon: UsersRound },
];

const modules = [
  {
    label: "Étudiants",
    title: "Gestion des étudiants",
    description:
      "Consulter les dossiers et gérer les informations des étudiants.",
    icon: GraduationCap,
    theme: "blue",
  },
  {
    label: "Stages",
    title: "Suivi des stages",
    description:
      "Organiser les stages et suivre leur progression.",
    icon: BriefcaseBusiness,
    theme: "purple",
  },
];

function App() {
  const [activePage, setActivePage] = useState("Accueil");

  const isHome = activePage === "Accueil";
  const ActiveIcon =
    activePage === "Étudiants"
      ? GraduationCap
      : BriefcaseBusiness;

  return (
    <div className="app-shell">
      {/* SIDEBAR */}
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-logo">
            <GraduationCap size={25} />
          </div>
          <div className="brand-text">
            <strong>Gestion des stages</strong>
            <span>Suivi académique</span>
          </div>
        </div>

        <div className="sidebar-menu">
          <p className="menu-label">MENU PRINCIPAL</p>

          <nav aria-label="Navigation principale">
            {navigation.map(({ label, icon: Icon }) => (
              <button
                key={label}
                type="button"
                className={
                  activePage === label
                    ? "nav-link active"
                    : "nav-link"
                }
                aria-current={
                  activePage === label ? "page" : undefined
                }
                onClick={() => setActivePage(label)}
              >
                <Icon size={19} />
                <span>{label}</span>
                {activePage === label && (
                  <ChevronRight
                    className="nav-chevron"
                    size={16}
                  />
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
          <p>
            Architecture Spring Boot, React et PostgreSQL.
          </p>
          <span className="sidebar-tag">
            IIT · 2026 / 2027
          </span>
        </div>
      </aside>

      {/* MAIN CONTENT */}
      <main className="main-content">
        <header className="topbar">
          <div className="breadcrumb">
            <span>Espace de gestion</span>
            <ChevronRight size={15} />
            <strong>{activePage}</strong>
          </div>

          <div className="topbar-right">
            <span className="development-status">
              <span className="status-dot" />
              Développement local
            </span>
            <div className="profile-avatar">GS</div>
          </div>
        </header>

        <div className="page-container">
          {isHome ? (
            <>
              {/* HERO */}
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
                    Un espace centralisé pour organiser les
                    étudiants, les stages et leur suivi
                    pédagogique.
                  </p>

                  <button
                    className="hero-button"
                    type="button"
                    onClick={() =>
                      setActivePage("Étudiants")
                    }
                  >
                    Explorer les étudiants
                    <ArrowRight size={18} />
                  </button>
                </div>

                <div
                  className="hero-visual"
                  aria-hidden="true"
                >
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

              {/* STATISTICS */}
              <div className="section-heading">
                <div>
                  <h2>Vue d’ensemble</h2>
                  <p>
                    Les indicateurs seront actualisés
                    après la connexion REST.
                  </p>
                </div>
              </div>

              <div className="stats-grid">
                {statistics.map(({ label, icon: Icon }) => (
                  <article
                    className="stat-card"
                    key={label}
                  >
                    <div className="stat-top">
                      <span className="stat-label">
                        {label}
                      </span>
                      <div className="stat-icon">
                        <Icon size={21} />
                      </div>
                    </div>

                    <strong className="stat-value">
                      —
                    </strong>

                    <span className="stat-note">
                      Données à synchroniser
                    </span>
                  </article>
                ))}
              </div>

              {/* MODULES */}
              <div className="section-heading modules-heading">
                <div>
                  <h2>Modules de gestion</h2>
                  <p>
                    Accédez aux espaces principaux
                    de la plateforme.
                  </p>
                </div>
              </div>

              <div className="modules-grid">
                {modules.map(
                  ({
                    label,
                    title,
                    description,
                    icon: Icon,
                    theme,
                  }) => (
                    <button
                      key={label}
                      className="module-card"
                      type="button"
                      onClick={() =>
                        setActivePage(label)
                      }
                    >
                      <span
                        className={`module-icon ${theme}`}
                      >
                        <Icon size={26} />
                      </span>

                      <span className="module-info">
                        <strong>{title}</strong>
                        <span>{description}</span>
                      </span>

                      <ArrowRight
                        className="module-arrow"
                        size={20}
                      />
                    </button>
                  )
                )}
              </div>

              {/* INFO */}
              <div className="info-banner">
                <Database size={20} />
                <span>
                  La connexion avec l’API Spring Boot
                  sera intégrée à la prochaine étape.
                </span>
              </div>
            </>
          ) : (
            <>
              {/* MODULE PAGE */}
              <section className="page-title">
                <div className="page-title-icon">
                  <ActiveIcon size={28} />
                </div>

                <div>
                  <span className="page-eyebrow">
                    ESPACE DE GESTION
                  </span>
                  <h1>
                    {activePage === "Étudiants"
                      ? "Gestion des étudiants"
                      : "Gestion des stages"}
                  </h1>
                  <p>
                    {activePage === "Étudiants"
                      ? "Consultez et gérez les dossiers étudiants."
                      : "Consultez et suivez les stages."}
                  </p>
                </div>
              </section>

             {activePage === "Étudiants" ? (
  <EtudiantsPage />
) : (
  <section className="module-placeholder">
    <div className="placeholder-icon">
      <Database size={32} />
    </div>

    <h2>Module Stages</h2>
    <p>
      La gestion des stages sera connectée
      à son API REST dans une prochaine étape.
    </p>

    <span className="endpoint-label">
      API Stages à préparer
    </span>
  </section>
)}
            </>
          )}

          <footer className="footer">
            <span>
              Gestion des stages · Projet universitaire
            </span>
            <span>Version locale</span>
          </footer>
        </div>
      </main>
    </div>
  );
}

export default App;
