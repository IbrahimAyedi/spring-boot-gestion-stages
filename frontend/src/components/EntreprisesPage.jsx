import { Building2 } from "lucide-react";
import { entrepriseApi } from "../services/entrepriseApi";
import GestionRessource from "./GestionRessource";

const libelles = {
  titre: "Liste des entreprises",
  chargement: "Chargement des entreprises…",
  ajouter: "Ajouter une entreprise",
  rechercher: "Rechercher une entreprise",
  placeholder: "Rechercher par nom, adresse, email, téléphone…",
  vide: "Aucune entreprise enregistrée.",
  sansResultat: "Aucune entreprise trouvée.",
  compter: (nombre) =>
    nombre > 1 ? `${nombre} entreprises enregistrées` : `${nombre} entreprise enregistrée`,
};

const champs = [
  { nom: "nom", libelle: "Nom", requis: true, longueur: 255 },
  { nom: "adresse", libelle: "Adresse", longueur: 255 },
  { nom: "email", libelle: "Email", type: "email", longueur: 255 },
  { nom: "telephone", libelle: "Téléphone", type: "tel", longueur: 255 },
];

const afficherOptionnel = (valeur, fallback = "Non renseigné") =>
  valeur ? valeur : <span className="sf-empty-value">{fallback}</span>;

const colonnes = [
  {
    cle: "nom",
    titre: "Entreprise",
    afficher: ({ nom }) => (
      <div className="sf-row-identity">
        <span className="sf-row-avatar is-cyan" aria-hidden="true">
          <Building2 size={17} />
        </span>
        <div className="sf-row-identity-text">
          <strong>{nom}</strong>
        </div>
      </div>
    ),
  },
  {
    cle: "adresse",
    titre: "Adresse",
    afficher: ({ adresse }) => afficherOptionnel(adresse, "Non renseignée"),
  },
  {
    cle: "email",
    titre: "Email",
    afficher: ({ email }) => afficherOptionnel(email, "Non renseigné"),
  },
  {
    cle: "telephone",
    titre: "Téléphone",
    afficher: ({ telephone }) =>
      telephone ? (
        <span className="sf-tel-value">{telephone}</span>
      ) : (
        <span className="sf-empty-value">Non renseigné</span>
      ),
  },
];

export default function EntreprisesPage() {
  return (
    <GestionRessource
      service={entrepriseApi}
      libelles={libelles}
      champs={champs}
      colonnes={colonnes}
      identifier={(fiche) => fiche.nom}
      icone={Building2}
      rechercherDans={({ nom, adresse, email, telephone }) => [
        nom,
        adresse,
        email,
        telephone,
      ]}
    />
  );
}
