import { useEffect, useState } from "react";
import {
  ArrowRight,
  BriefcaseBusiness,
  Building2,
  CalendarDays,
  ClipboardCheck,
  FileText,
  GraduationCap,
  MessageSquare,
  RefreshCw,
  UsersRound,
} from "lucide-react";
import useChargement from "../hooks/useChargement";
import { lireStatistiques } from "../services/statistiquesApi";
import ErreurEtudiant from "./ErreurEtudiant";

const cartesPrincipales = [
  {
    cle: "etudiants",
    titre: "Étudiants",
    actionLabel: "Voir les étudiants",
    cible: "Étudiants",
    accent: "cyan",
    icone: GraduationCap,
  },
  {
    cle: "enseignants",
    titre: "Enseignants",
    actionLabel: "Voir les enseignants",
    cible: "Enseignants",
    accent: "indigo",
    icone: UsersRound,
  },
  {
    cle: "entreprises",
    titre: "Entreprises",
    actionLabel: "Voir les entreprises",
    cible: "Entreprises",
    accent: "violet",
    icone: Building2,
  },
  {
    cle: "stages",
    titre: "Stages",
    actionLabel: "Voir les stages",
    cible: "Stages",
    accent: "pink",
    icone: BriefcaseBusiness,
  },
];

const cartesSuivi = [
  {
    cle: "reunions",
    titre: "Réunions",
    sousTitre: "Réunions de suivi",
    accent: "cyan",
    icone: CalendarDays,
  },
  {
    cle: "observations",
    titre: "Observations",
    sousTitre: "Observations enregistrées",
    accent: "indigo",
    icone: MessageSquare,
  },
  {
    cle: "etapes",
    titre: "Étapes",
    sousTitre: "Étapes pédagogiques",
    accent: "success",
    icone: ClipboardCheck,
  },
  {
    cle: "livrables",
    titre: "Livrables",
    sousTitre: "Documents référencés",
    accent: "violet",
    icone: FileText,
  },
];

const formatNombre = new Intl.NumberFormat("fr");

function animationsDesactivees() {
  if (typeof document === "undefined") return true;
  if (document.documentElement.classList.contains("sf-motion-paused")) return true;
  return Boolean(window.matchMedia?.("(prefers-reduced-motion: reduce)").matches);
}

function CompteurAnime({ valeur }) {
  const cible = Number(valeur) || 0;
  const [affiche, setAffiche] = useState(() =>
    animationsDesactivees() || cible <= 0 ? cible : 0
  );

  useEffect(() => {
    const syncInstant = () => {
      if (animationsDesactivees()) setAffiche(cible);
    };

    const reducedQuery = window.matchMedia?.("(prefers-reduced-motion: reduce)");
    window.addEventListener("sf-motion-change", syncInstant);
    reducedQuery?.addEventListener?.("change", syncInstant);

    if (animationsDesactivees() || cible <= 0) {
      const id = window.requestAnimationFrame(() => setAffiche(cible));
      return () => {
        window.cancelAnimationFrame(id);
        window.removeEventListener("sf-motion-change", syncInstant);
        reducedQuery?.removeEventListener?.("change", syncInstant);
      };
    }

    let rafId = 0;
    let debut = null;
    const duree = Math.min(420, Math.max(220, 180 + cible * 10));

    function etape(ts) {
      if (animationsDesactivees()) {
        setAffiche(cible);
        return;
      }
      if (debut === null) debut = ts;
      const progression = Math.min(1, (ts - debut) / duree);
      const easeOut = 1 - Math.pow(1 - progression, 3);
      setAffiche(Math.round(cible * easeOut));
      if (progression < 1) {
        rafId = window.requestAnimationFrame(etape);
      } else {
        setAffiche(cible);
      }
    }

    rafId = window.requestAnimationFrame(etape);
    return () => {
      window.cancelAnimationFrame(rafId);
      window.removeEventListener("sf-motion-change", syncInstant);
      reducedQuery?.removeEventListener?.("change", syncInstant);
    };
  }, [cible]);

  return <>{formatNombre.format(affiche)}</>;
}

function SkeletonStats() {
  return (
    <div className="sf-stats-grid" role="status" aria-label="Chargement des statistiques">
      {Array.from({ length: 4 }).map((_, index) => (
        <div className="sf-skeleton-card" key={index}>
          <div className="sf-stat-top">
            <div className="sf-skeleton" style={{ width: "48%", height: 14 }} />
            <div className="sf-skeleton" style={{ width: 40, height: 40, borderRadius: 11 }} />
          </div>
          <div className="sf-skeleton" style={{ width: "36%", height: 32 }} />
          <div className="sf-skeleton" style={{ width: "58%", height: 12 }} />
        </div>
      ))}
    </div>
  );
}

export default function StatistiquesDashboard({ onNavigate }) {
  const { donnees, erreur, enCours, actualiser } = useChargement(lireStatistiques);

  return (
    <>
      <section className="sf-reveal sf-delay-1" aria-labelledby="titre-statistiques">
        <div className="sf-section-head">
          <div>
            <h2 id="titre-statistiques">Statistiques générales</h2>
            <p>Compteurs consolidés en temps réel depuis l’API Spring Boot.</p>
          </div>
          {erreur && (
            <button type="button" className="students-refresh" onClick={actualiser}>
              <RefreshCw size={15} aria-hidden="true" />
              Réessayer
            </button>
          )}
        </div>

        {enCours && <SkeletonStats />}
        {erreur && <ErreurEtudiant erreur={erreur} />}

        {donnees && (
          <div className="sf-stats-grid">
            {cartesPrincipales.map(({ cle, titre, actionLabel, cible, accent, icone: Icone }) => (
              <button
                type="button"
                className="sf-stat-card is-interactive"
                key={cle}
                data-accent={accent}
                onClick={() => onNavigate?.(cible)}
              >
                <div className="sf-stat-top">
                  <span className="sf-stat-label">{titre}</span>
                  <div className="sf-stat-icon">
                    <Icone size={20} aria-hidden="true" />
                  </div>
                </div>
                <strong className="sf-stat-value">
                  <CompteurAnime valeur={donnees[cle]} />
                </strong>
                <span className="sf-stat-foot">
                  <span>{actionLabel}</span>
                  <ArrowRight size={15} aria-hidden="true" />
                </span>
              </button>
            ))}
          </div>
        )}
      </section>

      <section className="sf-reveal sf-delay-2" aria-labelledby="titre-suivi-stats">
        <div className="sf-section-head">
          <div>
            <h2 id="titre-suivi-stats">Suivi pédagogique</h2>
            <p>Activités enregistrées sur l’ensemble des stages.</p>
          </div>
        </div>

        {enCours && <SkeletonStats />}

        {donnees && (
          <div className="sf-stats-grid">
            {cartesSuivi.map(({ cle, titre, sousTitre, accent, icone: Icone }) => (
              <article className="sf-stat-card" key={cle} data-accent={accent}>
                <div className="sf-stat-top">
                  <span className="sf-stat-label">{titre}</span>
                  <div className="sf-stat-icon">
                    <Icone size={20} aria-hidden="true" />
                  </div>
                </div>
                <strong className="sf-stat-value">
                  <CompteurAnime valeur={donnees[cle]} />
                </strong>
                <span className="sf-stat-foot is-muted">{sousTitre}</span>
              </article>
            ))}
          </div>
        )}
      </section>
    </>
  );
}
