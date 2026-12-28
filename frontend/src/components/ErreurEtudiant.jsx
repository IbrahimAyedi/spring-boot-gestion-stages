import { AlertCircle, ExternalLink } from "lucide-react";
import { LOGIN_URL } from "../config/appConfig";
import { naviguerAvecTheme } from "../utils/preferences";

export default function ErreurEtudiant({ erreur }) {
  return (
    <div className="sf-alert sf-alert-error sf-crud-alert" role="alert">
      <AlertCircle size={18} className="sf-crud-alert-icon" aria-hidden="true" />
      <div className="sf-crud-alert-body">
        <span>{erreur.message}</span>
        {erreur.requiresAuth && (
          <a
            className="sf-crud-alert-link"
            href={LOGIN_URL}
            onClick={(event) => naviguerAvecTheme(event, LOGIN_URL)}
          >
            <span>Ouvrir la page de connexion</span>
            <ExternalLink size={14} aria-hidden="true" />
          </a>
        )}
      </div>
    </div>
  );
}
