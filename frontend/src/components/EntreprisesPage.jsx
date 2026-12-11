import { entrepriseApi } from "../services/entrepriseApi";
import GestionRessource from "./GestionRessource";

const libelles = {
  titre: "Liste des entreprises",
  chargement: "Chargement des entreprises…",
  ajouter: "Ajouter une entreprise",
  rechercher: "Rechercher une entreprise",
  vide: "Aucune entreprise enregistrée.",
  compter: (nombre) => `${nombre} entreprise(s) enregistrée(s)`,
};

const champs = [
  { nom: "nom", libelle: "Nom", requis: true, longueur: 255 },
  { nom: "adresse", libelle: "Adresse", longueur: 255 },
  { nom: "email", libelle: "Email", type: "email", longueur: 255 },
  { nom: "telephone", libelle: "Téléphone", type: "tel", longueur: 255 },
];

const colonnes = [
  { cle: "nom", titre: "Entreprise", afficher: ({ nom }) => <strong>{nom}</strong> },
  { cle: "adresse", titre: "Adresse" },
  { cle: "email", titre: "Email" },
  { cle: "telephone", titre: "Téléphone" },
];

export default function EntreprisesPage() {
  return (
    <GestionRessource
      service={entrepriseApi} libelles={libelles} champs={champs} colonnes={colonnes}
      identifier={(fiche) => fiche.nom}
      rechercherDans={({ nom, adresse, email, telephone }) => [nom, adresse, email, telephone]}
    />
  );
}
