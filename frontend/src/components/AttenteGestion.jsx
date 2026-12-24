import { Info, RefreshCw } from "lucide-react";
import ErreurEtudiant from "./ErreurEtudiant";
import ModalDialog from "./ModalDialog";

export default function AttenteGestion({
  titre,
  message,
  erreur,
  reessayer,
  onClose,
}) {
  return (
    <ModalDialog
      titre={titre}
      sousTitre={erreur ? "Impossible de charger les données" : "Préparation de la fiche"}
      icone={Info}
      variante={erreur ? "danger" : "default"}
      taille="sm"
      onClose={onClose}
    >
      {erreur ? (
        <ErreurEtudiant erreur={erreur} />
      ) : (
        <div className="sf-crud-wait" role="status">
          <RefreshCw size={18} className="spin-slow" aria-hidden="true" />
          <span>{message}</span>
        </div>
      )}

      <div className="sf-form-actions">
        <button type="button" className="sf-btn sf-btn-secondary" onClick={onClose}>
          Fermer
        </button>
        {reessayer && (
          <button type="button" className="sf-btn sf-btn-primary" onClick={reessayer}>
            <RefreshCw size={15} aria-hidden="true" />
            <span>Réessayer</span>
          </button>
        )}
      </div>
    </ModalDialog>
  );
}
