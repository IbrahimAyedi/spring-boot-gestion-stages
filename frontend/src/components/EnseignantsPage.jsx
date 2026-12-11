import { enseignantApi } from "../services/enseignantApi";
import GestionRessource from "./GestionRessource";

const libelles = {
  titre: "Liste des enseignants",
  chargement: "Chargement des enseignants…",
  ajouter: "Ajouter un enseignant",
  rechercher: "Rechercher un enseignant",
  vide: "Aucun enseignant enregistré.",
  compter: (nombre) => `${nombre} enseignant(s) enregistré(s)`,
};

const champs = [
  { nom: "nom", libelle: "Nom", requis: true, longueur: 255 },
  { nom: "prenom", libelle: "Prénom", requis: true, longueur: 255 },
  { nom: "email", libelle: "Email", type: "email", requis: true, longueur: 255 },
  { nom: "specialite", libelle: "Spécialité", longueur: 255 },
];

const identifier = ({ nom, prenom }) => `${prenom} ${nom}`;
const colonnes = [
  { cle: "nom", titre: "Enseignant", afficher: (fiche) => <strong>{identifier(fiche)}</strong> },
  { cle: "email", titre: "Email" },
  { cle: "specialite", titre: "Spécialité" },
];

export default function EnseignantsPage() {
  return (
    <GestionRessource
      service={enseignantApi} libelles={libelles} champs={champs} colonnes={colonnes}
      identifier={identifier}
      rechercherDans={(fiche) => [identifier(fiche), fiche.nom, fiche.email, fiche.specialite]}
    />
  );
}
