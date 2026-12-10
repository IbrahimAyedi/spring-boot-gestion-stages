import EtudiantForm from "./EtudiantForm";
import { ajouterEtudiant } from "../services/etudiantApi";

export default function AjouterEtudiantForm({ onClose, onCreated }) {
  return (
    <EtudiantForm
      titre="Nouvel étudiant"
      description="Renseignez les informations de l'étudiant."
      libelleEnregistrer="Enregistrer l'étudiant"
      onClose={onClose}
      onSave={ajouterEtudiant}
      onSaved={onCreated}
    />
  );
}
