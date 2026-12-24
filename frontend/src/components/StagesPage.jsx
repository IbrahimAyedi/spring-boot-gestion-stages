import {
  BriefcaseBusiness,
  Building2,
  Calendar,
  ExternalLink,
  GraduationCap,
  UsersRound,
} from "lucide-react";
import { getBackendUrl } from "../config/appConfig";
import useChargement from "../hooks/useChargement";
import { chargerAffectations, stageApi } from "../services/stageApi";
import { dateFrancaise } from "../utils/formatters";
import AttenteGestion from "./AttenteGestion";
import FormulaireGestion from "./FormulaireGestion";
import GestionRessource from "./GestionRessource";
import ModalDialog from "./ModalDialog";

const libelles = {
  titre: "Liste des stages",
  chargement: "Chargement des stages…",
  ajouter: "Ajouter un stage",
  rechercher: "Rechercher un stage",
  placeholder: "Rechercher par sujet, étudiant, encadrant, entreprise, date…",
  vide: "Aucun stage enregistré.",
  sansResultat: "Aucun stage trouvé.",
  compter: (nombre) =>
    nombre > 1 ? `${nombre} stages enregistrés` : `${nombre} stage enregistré`,
};

const champsStage = [
  { nom: "sujet", libelle: "Sujet", requis: true, longueur: 255, large: true },
  { nom: "dateDebut", libelle: "Date de début", type: "date", requis: true },
  { nom: "dateFin", libelle: "Date de fin", type: "date", requis: true },
];

const nomComplet = ({ prenom, nom }) => `${prenom} ${nom}`;
const identifier = ({ sujet }) => sujet;

const colonnes = [
  {
    cle: "sujet",
    titre: "Sujet",
    afficher: ({ sujet }) => (
      <div className="sf-row-identity">
        <span className="sf-row-avatar is-indigo" aria-hidden="true">
          <BriefcaseBusiness size={16} />
        </span>
        <div className="sf-row-identity-text">
          <strong>{sujet}</strong>
        </div>
      </div>
    ),
  },
  {
    cle: "etudiant",
    titre: "Étudiant",
    afficher: ({ etudiant }) => (
      <div className="sf-cell-stack">
        <span>{nomComplet(etudiant)}</span>
        <small>{etudiant.matricule}</small>
      </div>
    ),
  },
  {
    cle: "enseignant",
    titre: "Encadrant",
    afficher: ({ enseignant }) => nomComplet(enseignant),
  },
  {
    cle: "entreprise",
    titre: "Entreprise",
    afficher: ({ entreprise }) => entreprise.nom,
  },
  {
    cle: "dateDebut",
    titre: "Début",
    afficher: ({ dateDebut }) => (
      <span className="sf-date-chip">{dateFrancaise(dateDebut)}</span>
    ),
  },
  {
    cle: "dateFin",
    titre: "Fin",
    afficher: ({ dateFin }) => (
      <span className="sf-date-chip">{dateFrancaise(dateFin)}</span>
    ),
  },
];

function FormulaireStage({ fiche, titre, onClose, onSave, onSaved }) {
  const { donnees, erreur, enCours, actualiser } = useChargement(chargerAffectations);
  if (enCours || erreur) {
    return (
      <AttenteGestion
        titre={titre}
        message="Chargement des affectations…"
        erreur={erreur}
        reessayer={erreur ? actualiser : undefined}
        onClose={onClose}
      />
    );
  }

  const { etudiants, enseignants, entreprises } = donnees;
  const options = [
    {
      nom: "etudiantId",
      libelle: "Étudiant",
      requis: true,
      options: etudiants.map(({ id, matricule, ...etudiant }) => ({
        id,
        libelle: `${nomComplet(etudiant)} · ${matricule}`,
      })),
    },
    {
      nom: "enseignantId",
      libelle: "Enseignant encadrant",
      requis: true,
      options: enseignants.map((ens) => ({
        id: ens.id,
        libelle: nomComplet(ens),
      })),
    },
    {
      nom: "entrepriseId",
      libelle: "Entreprise",
      requis: true,
      large: true,
      options: entreprises.map(({ id, nom }) => ({ id, libelle: nom })),
    },
  ];
  const manquantes = options
    .filter((champ) => champ.options.length === 0)
    .map((champ) => champ.libelle);
  if (manquantes.length) {
    return (
      <AttenteGestion
        titre={titre}
        onClose={onClose}
        reessayer={actualiser}
        message={`Ajoutez d’abord des fiches pour les affectations indisponibles (${manquantes.join(", ")}).`}
      />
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
      titre={titre}
      icone={BriefcaseBusiness}
      fiche={valeurs}
      champs={[...champsStage, ...options]}
      onClose={onClose}
      onSave={onSave}
      onSaved={onSaved}
      validerDates
    />
  );
}

function DetailStage({ fiche, onClose }) {
  const { sujet, etudiant, enseignant, entreprise, dateDebut, dateFin } = fiche;
  return (
    <ModalDialog
      titre={sujet}
      sousTitre="Détail complet du stage et de ses affectations"
      icone={BriefcaseBusiness}
      taille="lg"
      onClose={onClose}
    >
      <div className="sf-stage-detail-body">
        <dl className="sf-detail-grid">
          <div className="sf-detail-item">
            <dt>
              <GraduationCap size={14} aria-hidden="true" />
              <span>Étudiant affecté</span>
            </dt>
            <dd>
              <strong>{nomComplet(etudiant)}</strong>
              <code className="sf-code-badge">{etudiant.matricule}</code>
            </dd>
          </div>

          <div className="sf-detail-item">
            <dt>
              <UsersRound size={14} aria-hidden="true" />
              <span>Enseignant encadrant</span>
            </dt>
            <dd>
              <strong>{nomComplet(enseignant)}</strong>
            </dd>
          </div>

          <div className="sf-detail-item is-full">
            <dt>
              <Building2 size={14} aria-hidden="true" />
              <span>Entreprise d’accueil</span>
            </dt>
            <dd>
              <strong>{entreprise.nom}</strong>
            </dd>
          </div>

          <div className="sf-detail-item">
            <dt>
              <Calendar size={14} aria-hidden="true" />
              <span>Date de début</span>
            </dt>
            <dd>
              <span className="sf-date-chip">{dateFrancaise(dateDebut)}</span>
            </dd>
          </div>

          <div className="sf-detail-item">
            <dt>
              <Calendar size={14} aria-hidden="true" />
              <span>Date de fin</span>
            </dt>
            <dd>
              <span className="sf-date-chip">{dateFrancaise(dateFin)}</span>
            </dd>
          </div>
        </dl>

        <div className="sf-detail-ssr-note">
          <span>
            Le suivi pédagogique détaillé (étapes, réunions, observations, livrables) est
            accessible depuis l’interface Thymeleaf.
          </span>
        </div>

        <div className="sf-form-actions">
          <button type="button" className="sf-btn sf-btn-secondary" onClick={onClose}>
            Fermer
          </button>
          <a className="sf-btn sf-btn-primary" href={getBackendUrl("/stages")}>
            <span>Ouvrir les stages dans Thymeleaf</span>
            <ExternalLink size={15} aria-hidden="true" />
          </a>
        </div>
      </div>
    </ModalDialog>
  );
}

export default function StagesPage() {
  return (
    <GestionRessource
      service={stageApi}
      libelles={libelles}
      colonnes={colonnes}
      identifier={identifier}
      icone={BriefcaseBusiness}
      Formulaire={FormulaireStage}
      Detail={DetailStage}
      rechercherDans={({
        sujet,
        etudiant,
        enseignant,
        entreprise,
        dateDebut,
        dateFin,
      }) => [
        sujet,
        etudiant.nom,
        etudiant.prenom,
        nomComplet(etudiant),
        etudiant.matricule,
        nomComplet(enseignant),
        enseignant.nom,
        entreprise.nom,
        dateDebut,
        dateFin,
        dateFrancaise(dateDebut),
        dateFrancaise(dateFin),
      ]}
    />
  );
}
