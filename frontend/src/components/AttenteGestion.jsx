import ErreurEtudiant from "./ErreurEtudiant";

export default function AttenteGestion({ titre, message, erreur, reessayer, onClose }) {
  return (
    <section className="student-form">
      <h3>{titre}</h3>
      {erreur ? <ErreurEtudiant erreur={erreur} /> : <p role="status">{message}</p>}
      <div className="form-actions">
        <button type="button" className="form-cancel" onClick={onClose}>Fermer</button>
        {reessayer && (
          <button type="button" className="students-refresh" onClick={reessayer}>Réessayer</button>
        )}
      </div>
    </section>
  );
}
