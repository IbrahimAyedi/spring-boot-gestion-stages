import { useEffect, useId, useRef } from "react";
import useSoumission from "../hooks/useSoumission";
import ErreurEtudiant from "./ErreurEtudiant";

export default function ConfirmationSuppression({ libelle, onClose, onDelete, onDeleted }) {
  const titre = useId();
  const annuler = useRef(null);
  const { enCours, erreur, soumettre } = useSoumission();

  useEffect(() => annuler.current?.focus(), []);

  function confirmer(event) {
    event.preventDefault();
    soumettre(onDelete, onDeleted);
  }

  return (
    <form className="student-form confirmation-suppression" onSubmit={confirmer}
      aria-labelledby={titre} aria-busy={enCours}>
      <h3 id={titre}>Confirmer la suppression</h3>
      <p>Voulez-vous supprimer <strong>{libelle}</strong> ? Cette action est définitive.</p>
      {erreur && <ErreurEtudiant erreur={erreur} />}

      <div className="form-actions">
        <button ref={annuler} type="button" className="form-cancel" onClick={onClose}
          disabled={enCours}>
          Annuler
        </button>
        <button type="submit" className="form-submit form-danger" disabled={enCours}>
          {enCours ? "Suppression…" : "Supprimer définitivement"}
        </button>
      </div>
    </form>
  );
}
