import { LOGIN_URL } from "../config/appConfig";

export default function ErreurEtudiant({ erreur }) {
  return (
    <div className="students-error" role="alert">
      {erreur.message}
      {erreur.requiresAuth && (
        <>
          {" "}
          <a href={LOGIN_URL}>Ouvrir la page de connexion</a>
        </>
      )}
    </div>
  );
}
