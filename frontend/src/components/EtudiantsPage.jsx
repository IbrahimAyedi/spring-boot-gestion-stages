import Compte from "./Compte";
import { useState } from "react";
import { GraduationCap } from "lucide-react";
import useChargement from "../hooks/useChargement";
import { listerEtudiants, supprimerEtudiant } from "../services/etudiantApi";
import { initialesPersonne } from "../utils/formatters";
import AjouterEtudiantForm from "./AjouterEtudiantForm";
import ConfirmationSuppression from "./ConfirmationSuppression";
import ListeGestion from "./ListeGestion";
import ModifierEtudiantForm from "./ModifierEtudiantForm";

const libelles = {
  titre: "Liste des étudiants",
  chargement: "Chargement des étudiants…",
  ajouter: "Ajouter un étudiant",
  rechercher: "Rechercher un étudiant",
  placeholder: "Rechercher par nom, matricule, email, filière…",
  vide: "Aucun étudiant enregistré.",
  sansResultat: "Aucun étudiant trouvé.",
  compter: (nombre) =>
    nombre > 1 ? `${nombre} étudiants enregistrés` : `${nombre} étudiant enregistré`,
};

const identifier = ({ prenom, nom, matricule }) => `${prenom} ${nom} (${matricule})`;

const colonnes = [
  {
    cle: "nom",
    titre: "Étudiant",
    afficher: ({ prenom, nom }) => (
      <div className="sf-row-identity">
        <span className="sf-row-avatar" aria-hidden="true">
          {initialesPersonne(prenom, nom, "ET")}
        </span>
        <div className="sf-row-identity-text">
          <strong>
            {prenom} {nom}
          </strong>
        </div>
      </div>
    ),
  },
  {
    cle: "matricule",
    titre: "Matricule",
    afficher: ({ matricule }) => <code className="sf-code-badge">{matricule}</code>,
  },
  {
    cle: "filiere",
    titre: "Filière",
    afficher: ({ filiere }) =>
      filiere ? (
        <span className="sf-filiere-pill">{filiere}</span>
      ) : (
        <span className="sf-empty-value">Non renseignée</span>
      ),
  },
  { cle: "email", titre: "Email" },
];

export default function EtudiantsPage() {
  const liste = useChargement(listerEtudiants);
  const [recherche, setRecherche] = useState("");
  const [succes, setSucces] = useState("");
  const [formulaire, setFormulaire] = useState(null);

  function ouvrir(mode, etudiant) {
    setSucces("");
    setFormulaire({ mode, etudiant });
  }

  function fermer() {
    setFormulaire(null);
  }

  function actualiserApres(message) {
    fermer();
    setSucces(message);
    liste.actualiser();
  }

  return (
    <ListeGestion
      liste={liste}
      libelles={libelles}
      colonnes={[...colonnes, {
        cle: "compte", titre: "Compte",
        afficher: fiche => <Compte groupe={"etudiants"} fiche={fiche} actualiser={actualiserApres} />,
      }]}
      identifier={identifier}
      rechercherDans={({ matricule, nom, prenom, email, filiere }) => [
        matricule,
        nom,
        prenom,
        `${prenom} ${nom}`,
        email,
        filiere,
      ]}
      recherche={recherche}
      surRechercher={setRecherche}
      surAjouter={() => ouvrir("ajout")}
      surModifier={(etudiant) => ouvrir("modification", etudiant)}
      surSupprimer={(etudiant) => ouvrir("suppression", etudiant)}
      actionOuverte={Boolean(formulaire)}
      succes={succes}
      icone={GraduationCap}
    >
      {formulaire?.mode === "ajout" && (
        <AjouterEtudiantForm
          onClose={fermer}
          onCreated={() => {
            setRecherche("");
            actualiserApres("Étudiant et compte utilisateur créés avec succès.");
          }}
        />
      )}
      {formulaire?.mode === "modification" && (
        <ModifierEtudiantForm
          etudiant={formulaire.etudiant}
          onClose={fermer}
          onUpdated={() => actualiserApres("Étudiant modifié avec succès.")}
        />
      )}
      {formulaire?.mode === "suppression" && (
        <ConfirmationSuppression
          pedagogique={true}
          libelle={identifier(formulaire.etudiant)}
          onClose={fermer}
          onDelete={(signal) => supprimerEtudiant(formulaire.etudiant.id, signal)}
          onDeleted={() => actualiserApres("Étudiant supprimé avec succès.")}
        />
      )}
    </ListeGestion>
  );
}
