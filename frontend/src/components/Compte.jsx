import { useState } from "react";
import { KeyRound } from "lucide-react";
import useSoumission from "../hooks/useSoumission";
import { gererCompte } from "../services/compteApi";
import { lireSecrets } from "../utils/acces";
import ErreurEtudiant from "./ErreurEtudiant";
import ModalDialog from "./ModalDialog";
import Secrets from "./Secrets";

const actions = {
  creer: "Créer un compte",
  reinitialiser: "Réinitialiser le mot de passe",
  identifiant: "Modifier l’identifiant de connexion",
  activer: "Activer le compte",
  desactiver: "Désactiver le compte",
};

export default function Compte({ groupe, fiche, actualiser }) {
  const [action, choisir] = useState("");
  const [erreurs, setErreurs] = useState({});
  const { enCours, erreur, soumettre, effacerErreur } = useSoumission();
  const actif = fiche.compteActif;
  const options = actif == null ? ["creer"] :
    ["reinitialiser", "identifiant", actif ? "desactiver" : "activer"];

  function changer(valeur) {
    effacerErreur();
    setErreurs({});
    choisir(valeur);
  }

  function enregistrer(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const donnees = { action };
    const invalides = {};
    if (form.elements.email) donnees.email = form.elements.email.value.trim();
    lireSecrets(form, donnees, invalides);
    setErreurs(invalides);
    if (Object.keys(invalides).length) return;
    soumettre(signal => gererCompte(groupe, fiche.id, donnees, signal), () => {
      changer("");
      actualiser("Compte utilisateur mis à jour.");
    });
  }

  return <>
    <span className="sf-spec-pill">{actif == null ? "Aucun compte" : actif ? "Compte actif" : "Compte inactif"}</span>
    <button type="button" className="sf-account-link" onClick={() => changer(options[0])}>
      {actif == null ? actions.creer : "Gérer le compte"}
    </button>
    {action && (
      <ModalDialog titre={actions[action]} sousTitre={fiche.prenom + " " + fiche.nom}
        icone={KeyRound} taille="lg" bloque={enCours} onClose={() => changer("")}>
        <form key={action} className="sf-crud-form" onSubmit={enregistrer}>
          <div className="sf-form-grid">
            {options.length > 1 && <div className="sf-field is-full">
              <label>Action
                <select value={action} disabled={enCours} onChange={e => changer(e.target.value)}>
                  {options.map(a => <option key={a} value={a}>{actions[a]}</option>)}
                </select>
              </label>
            </div>}
            {["creer", "identifiant"].includes(action) && <div className="sf-field is-full">
              <label>Email de connexion *
                <input type="email" name="email" required maxLength={100} defaultValue={fiche.email} />
              </label>
              <small>L’adresse de la fiche reste inchangée.</small>
            </div>}
            {["creer", "reinitialiser"].includes(action) && <Secrets erreurs={erreurs} bloque={enCours} />}
          </div>
          {erreur && <ErreurEtudiant erreur={erreur} />}
          <div className="sf-form-actions">
            <button type="button" className="sf-btn sf-btn-secondary" disabled={enCours} onClick={() => changer("")}>Annuler</button>
            <button type="submit" className="sf-btn sf-btn-primary" disabled={enCours}>{actions[action]}</button>
          </div>
        </form>
      </ModalDialog>
    )}
  </>;
}
