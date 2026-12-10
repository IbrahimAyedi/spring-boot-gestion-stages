import { ErreurAccesApi } from "../services/etudiantApi";

const urlConnexion = import.meta.env.DEV
  ? `http://${window.location.hostname}:8081/login`
  : "/login";

export default function ErreurEtudiant({ erreur }) {
  return (
    <div className="students-error" role="alert">
      {erreur.message}
      {erreur instanceof ErreurAccesApi && (
        <> <a href={urlConnexion}>Ouvrir la page de connexion</a></>
      )}
    </div>
  );
}
