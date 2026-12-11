import EtudiantForm from "./EtudiantForm";
import { modifierEtudiant } from "../services/etudiantApi";

export default function ModifierEtudiantForm({ etudiant, onClose, onUpdated }) {
  return (
    <EtudiantForm
      etudiant={etudiant}
      titre="Modifier un étudiant"
      description={`${etudiant.prenom} ${etudiant.nom} · ${etudiant.matricule}`}
      libelleEnregistrer="Enregistrer les modifications"
      onClose={onClose}
      onSave={(donnees, signal) => modifierEtudiant(etudiant.id, donnees, signal)}
      onSaved={onUpdated}
    />
  );
}
