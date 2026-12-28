import { AlertTriangle, Trash2 } from "lucide-react";
import useSoumission from "../hooks/useSoumission";
import ErreurEtudiant from "./ErreurEtudiant";
import ModalDialog from "./ModalDialog";

export default function ConfirmationSuppression({
  libelle,
  pedagogique,
  onClose,
  onDelete,
  onDeleted,
}) {
  const { enCours, erreur, soumettre } = useSoumission();

  function confirmer(event) {
    event.preventDefault();
    soumettre(onDelete, onDeleted);
  }

  return (
    <ModalDialog
      titre="Confirmer la suppression"
      sousTitre="Action irréversible"
      icone={AlertTriangle}
      variante="danger"
      taille="sm"
      bloque={enCours}
      ariaBusy={enCours}
      onClose={onClose}
    >
      <form className="sf-confirm-form" onSubmit={confirmer}>
        <div className="sf-confirm-box">
          <p>
            Voulez-vous supprimer définitivement la ressource suivante ?
          </p>
          <strong className="sf-confirm-target">{libelle}</strong>
          <span className="sf-confirm-note">
            {pedagogique && "Le compte associé sera supprimé. En présence de stages, désactivez le compte. "}
            Les contraintes d’intégrité et dépendances associées restent contrôlées par le serveur.
          </span>
        </div>

        {erreur && <ErreurEtudiant erreur={erreur} />}

        <div className="sf-form-actions">
          <button
            data-sf-initial-focus
            type="button"
            className="sf-btn sf-btn-secondary"
            onClick={onClose}
            disabled={enCours}
          >
            Annuler
          </button>
          <button
            type="submit"
            className="sf-btn sf-btn-danger-solid"
            disabled={enCours}
          >
            <Trash2 size={15} aria-hidden="true" />
            <span>{enCours ? "Suppression…" : "Supprimer définitivement"}</span>
          </button>
        </div>
      </form>
    </ModalDialog>
  );
}
