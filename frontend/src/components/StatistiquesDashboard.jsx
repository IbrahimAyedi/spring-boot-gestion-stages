import {
  Building2, BriefcaseBusiness, CalendarDays, ClipboardCheck,
  FileText, GraduationCap, MessageSquare, UsersRound,
} from "lucide-react";
import useChargement from "../hooks/useChargement";
import { lireStatistiques } from "../services/statistiquesApi";
import ErreurEtudiant from "./ErreurEtudiant";

const cartes = [
  { cle: "etudiants", titre: "Étudiants", icone: GraduationCap },
  { cle: "enseignants", titre: "Enseignants", icone: UsersRound },
  { cle: "entreprises", titre: "Entreprises", icone: Building2 },
  { cle: "stages", titre: "Stages", icone: BriefcaseBusiness },
  { cle: "reunions", titre: "Réunions", icone: CalendarDays },
  { cle: "observations", titre: "Observations", icone: MessageSquare },
  { cle: "etapes", titre: "Étapes", icone: ClipboardCheck },
  { cle: "livrables", titre: "Livrables", icone: FileText },
];

const formatNombre = new Intl.NumberFormat("fr");

export default function StatistiquesDashboard() {
  const { donnees, erreur, enCours, actualiser } = useChargement(lireStatistiques);

  return (
    <section aria-labelledby="titre-statistiques">
      <div className="section-heading section-heading-with-action">
        <h2 id="titre-statistiques">Vue d’ensemble</h2>
        {erreur && (
          <button type="button" className="students-refresh" onClick={actualiser}>Réessayer</button>
        )}
      </div>
      {enCours && <div className="students-message" role="status">Chargement des statistiques…</div>}
      {erreur && <ErreurEtudiant erreur={erreur} />}
      {donnees && (
        <div className="stats-grid">
          {cartes.map(({ cle, titre, icone: Icone }) => (
            <article className="stat-card" key={cle}>
              <div className="stat-top">
                <span className="stat-label">{titre}</span>
                <div className="stat-icon"><Icone size={21} aria-hidden="true" /></div>
              </div>
              <strong className="stat-value">{formatNombre.format(donnees[cle])}</strong>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}
