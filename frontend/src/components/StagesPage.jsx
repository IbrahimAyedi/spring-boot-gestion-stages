import { ExternalLink } from "lucide-react";
import { getBackendUrl } from "../config/appConfig";
import useChargement from "../hooks/useChargement";
import { chargerAffectations, stageApi } from "../services/stageApi";
import AttenteGestion from "./AttenteGestion";
import FormulaireGestion from "./FormulaireGestion";
import GestionRessource from "./GestionRessource";

const libelles = {
  titre: "Liste des stages",
  chargement: "Chargement des stages…",
  ajouter: "Ajouter un stage",
  rechercher: "Rechercher un stage",
  vide: "Aucun stage enregistré.",
  compter: (nombre) => `${nombre} stage(s) enregistré(s)`,
};

const champsStage = [
  { nom: "sujet", libelle: "Sujet", requis: true, longueur: 255 },
  { nom: "dateDebut", libelle: "Date de début", type: "date", requis: true },
  { nom: "dateFin", libelle: "Date de fin", type: "date", requis: true },
];

const nomComplet = ({ prenom, nom }) => `${prenom} ${nom}`;
const identifier = ({ sujet }) => sujet;

function dateFrancaise(date) {
  return date.split("-").reverse().join("/");
}

const colonnes = [
  { cle: "sujet", titre: "Sujet", afficher: ({ sujet }) => <strong>{sujet}</strong> },
  { cle: "etudiant", titre: "Étudiant", afficher: ({ etudiant }) => nomComplet(etudiant) },
  { cle: "enseignant", titre: "Encadrant", afficher: ({ enseignant }) => nomComplet(enseignant) },
  { cle: "entreprise", titre: "Entreprise", afficher: ({ entreprise }) => entreprise.nom },
  { cle: "dateDebut", titre: "Début", afficher: ({ dateDebut }) => dateFrancaise(dateDebut) },
  { cle: "dateFin", titre: "Fin", afficher: ({ dateFin }) => dateFrancaise(dateFin) },
];

function FormulaireStage({ fiche, titre, onClose, onSave, onSaved }) {
  const { donnees, erreur, enCours, actualiser } = useChargement(chargerAffectations);
  if (enCours || erreur) {
    return (
      <AttenteGestion titre={titre} message="Chargement des affectations…"
        erreur={erreur} reessayer={erreur ? actualiser : undefined} onClose={onClose} />
    );
  }

  const { etudiants, enseignants, entreprises } = donnees;
  const options = [
    {
      nom: "etudiantId", libelle: "Étudiant", requis: true,
      options: etudiants.map(({ id, matricule, ...etudiant }) => ({
        id, libelle: `${nomComplet(etudiant)} · ${matricule}`,
      })),
    },
    {
      nom: "enseignantId", libelle: "Enseignant encadrant", requis: true,
      options: enseignants.map((fiche) => ({ id: fiche.id, libelle: nomComplet(fiche) })),
    },
    {
      nom: "entrepriseId", libelle: "Entreprise", requis: true,
      options: entreprises.map(({ id, nom }) => ({ id, libelle: nom })),
    },
  ];
  const manquantes = options.filter((champ) => champ.options.length === 0)
    .map((champ) => champ.libelle);
  if (manquantes.length) {
    return (
      <AttenteGestion titre={titre} onClose={onClose} reessayer={actualiser}
        message={`Ajoutez d’abord des fiches pour les affectations indisponibles (${manquantes.join(", ")}).`} />
    );
  }

  const valeurs = fiche && {
    sujet: fiche.sujet,
    dateDebut: fiche.dateDebut,
    dateFin: fiche.dateFin,
    etudiantId: fiche.etudiant.id,
    enseignantId: fiche.enseignant.id,
    entrepriseId: fiche.entreprise.id,
  };

  return (
    <FormulaireGestion
      titre={titre} fiche={valeurs} champs={[...champsStage, ...options]}
      onClose={onClose} onSave={onSave} onSaved={onSaved} validerDates
    />
  );
}

function DetailStage({ fiche, onClose }) {
  const { sujet, etudiant, enseignant, entreprise, dateDebut, dateFin } = fiche;
  return (
    <section className="student-form stage-detail" aria-label="Détail du stage">
      <h3>{sujet}</h3>
      <dl className="student-form-grid">
        <div><dt>Étudiant</dt><dd>{nomComplet(etudiant)} · {etudiant.matricule}</dd></div>
        <div><dt>Enseignant encadrant</dt><dd>{nomComplet(enseignant)}</dd></div>
        <div><dt>Entreprise</dt><dd>{entreprise.nom}</dd></div>
        <div><dt>Date de début</dt><dd>{dateFrancaise(dateDebut)}</dd></div>
        <div><dt>Date de fin</dt><dd>{dateFrancaise(dateFin)}</dd></div>
      </dl>
      <div className="form-actions">
        <button type="button" className="form-cancel" onClick={onClose}>Fermer</button>
        <a className="topbar-ssr-link" href={getBackendUrl("/stages")}>
          Ouvrir les stages dans Thymeleaf <ExternalLink size={15} aria-hidden="true" />
        </a>
      </div>
    </section>
  );
}

export default function StagesPage() {
  return (
    <GestionRessource
      service={stageApi} libelles={libelles} colonnes={colonnes} identifier={identifier}
      Formulaire={FormulaireStage} Detail={DetailStage}
      rechercherDans={({ sujet, etudiant, enseignant, entreprise, dateDebut, dateFin }) => [
        sujet, etudiant.nom, etudiant.prenom, nomComplet(etudiant), etudiant.matricule,
        nomComplet(enseignant), enseignant.nom, entreprise.nom,
        dateDebut, dateFin, dateFrancaise(dateDebut), dateFrancaise(dateFin),
      ]}
    />
  );
}
