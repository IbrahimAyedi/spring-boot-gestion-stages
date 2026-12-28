import { UsersRound } from "lucide-react";
import { enseignantApi } from "../services/enseignantApi";
import { initialesPersonne } from "../utils/formatters";
import GestionRessource from "./GestionRessource";

const libelles = {
  titre: "Liste des enseignants",
  chargement: "Chargement des enseignants…",
  ajouter: "Ajouter un enseignant",
  rechercher: "Rechercher un enseignant",
  placeholder: "Rechercher par nom, prénom, email, spécialité…",
  vide: "Aucun enseignant enregistré.",
  sansResultat: "Aucun enseignant trouvé.",
  compter: (nombre) =>
    nombre > 1 ? `${nombre} enseignants enregistrés` : `${nombre} enseignant enregistré`,
};

const champs = [
  { nom: "nom", libelle: "Nom", requis: true, longueur: 255 },
  { nom: "prenom", libelle: "Prénom", requis: true, longueur: 255 },
  { nom: "email", libelle: "Email", type: "email", requis: true, longueur: 255 },
  { nom: "specialite", libelle: "Spécialité", longueur: 255 },
];

const identifier = ({ nom, prenom }) => `${prenom} ${nom}`;

const colonnes = [
  {
    cle: "nom",
    titre: "Enseignant",
    afficher: ({ prenom, nom }) => (
      <div className="sf-row-identity">
        <span className="sf-row-avatar is-violet" aria-hidden="true">
          {initialesPersonne(prenom, nom, "EN")}
        </span>
        <div className="sf-row-identity-text">
          <strong>
            {prenom} {nom}
          </strong>
        </div>
      </div>
    ),
  },
  { cle: "email", titre: "Email" },
  {
    cle: "specialite",
    titre: "Spécialité",
    afficher: ({ specialite }) =>
      specialite ? (
        <span className="sf-spec-pill">{specialite}</span>
      ) : (
        <span className="sf-empty-value">Non renseignée</span>
      ),
  },
];

export default function EnseignantsPage() {
  return (
    <GestionRessource
      groupe="enseignants"
      service={enseignantApi}
      libelles={libelles}
      champs={champs}
      colonnes={colonnes}
      identifier={identifier}
      icone={UsersRound}
      rechercherDans={(fiche) => [
        identifier(fiche),
        fiche.nom,
        fiche.prenom,
        fiche.email,
        fiche.specialite,
      ]}
    />
  );
}
