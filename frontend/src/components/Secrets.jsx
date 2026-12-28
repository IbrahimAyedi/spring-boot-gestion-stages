import { useState } from "react";
import { Eye, EyeOff } from "lucide-react";

function Secret({ nom, titre, erreur, bloque }) {
  const [visible, montrer] = useState(false);
  const Icone = visible ? EyeOff : Eye;
  return (
    <div className="sf-field">
      <label htmlFor={nom}>{titre} *</label>
      <div className="sf-secret">
        <input id={nom} name={nom} type={visible ? "text" : "password"}
          required autoComplete="new-password" disabled={bloque} aria-invalid={!!erreur} />
        <button type="button" className="sf-btn sf-btn-secondary"
          aria-label={visible ? "Masquer le mot de passe" : "Afficher le mot de passe"}
          onClick={() => montrer(!visible)}><Icone size={16} /></button>
      </div>
      {erreur && <small className="field-error">{erreur}</small>}
    </div>
  );
}

export default function Secrets({ erreurs, bloque }) {
  return <>
    <div className="sf-field is-full">
      <strong>Accès à la plateforme</strong>
      <small>12 caractères minimum, 72 octets UTF-8 maximum.</small>
    </div>
    <Secret nom="motDePasse" titre="Mot de passe" erreur={erreurs.motDePasse} bloque={bloque} />
    <Secret nom="confirmationMotDePasse" titre="Confirmer le mot de passe"
      erreur={erreurs.confirmationMotDePasse} bloque={bloque} />
  </>;
}
