import { useEffect, useId, useRef, useState } from "react";
import useSoumission from "../hooks/useSoumission";
import ErreurEtudiant from "./ErreurEtudiant";

export default function FormulaireGestion({
  titre, champs, fiche, onClose, onSave, onSaved, validerDates,
}) {
  const [valeurs, setValeurs] = useState(() => Object.fromEntries(
    champs.map(({ nom }) => [nom, String(fiche?.[nom] ?? "")])
  ));
  const [erreurs, setErreurs] = useState({});
  const { enCours, erreur, soumettre, effacerErreur } = useSoumission();
  const id = useId();
  const premierChamp = useRef(null);

  useEffect(() => premierChamp.current?.focus(), []);

  function changer(event) {
    const { name, value } = event.target;
    setValeurs((anciennes) => ({ ...anciennes, [name]: value }));
    setErreurs((anciennes) => ({
      ...anciennes,
      [name]: "",
      ...(name === "dateDebut" ? { dateFin: "" } : {}),
    }));
    effacerErreur();
  }

  function enregistrer(event) {
    event.preventDefault();
    const formulaire = event.currentTarget;
    const saisie = {};
    const erreursChamps = {};

    for (const { nom, requis, options, type, longueur } of champs) {
      const valeur = valeurs[nom].trim();
      saisie[nom] = valeur || null;

      if (!valeur) {
        if (requis) erreursChamps[nom] = "Ce champ est obligatoire.";
      } else if (options) {
        const choix = options.find((option) => String(option.id) === valeur);
        if (choix) saisie[nom] = choix.id;
        else erreursChamps[nom] = "Sélectionnez une fiche disponible.";
      } else if (longueur && valeur.length > longueur) {
        erreursChamps[nom] = `Utilisez au maximum ${longueur} caractères.`;
      } else if (type === "email" && formulaire.elements[nom].validity.typeMismatch) {
        erreursChamps[nom] = "Veuillez saisir une adresse email valide.";
      } else if (type === "date" && !/^\d{4}-\d{2}-\d{2}$/.test(valeur)) {
        erreursChamps[nom] = "Saisissez une date au format AAAA-MM-JJ.";
      }
    }

    if (validerDates && !erreursChamps.dateDebut && !erreursChamps.dateFin
        && saisie.dateFin < saisie.dateDebut) {
      erreursChamps.dateFin = "La date de fin doit être égale ou postérieure à la date de début.";
    }
    setErreurs(erreursChamps);
    const premierInvalide = Object.keys(erreursChamps)[0];
    if (premierInvalide) {
      formulaire.elements[premierInvalide]?.focus();
      return;
    }

    soumettre((signal) => onSave(saisie, signal), onSaved);
  }

  return (
    <form className="student-form" onSubmit={enregistrer} noValidate
      aria-busy={enCours} aria-labelledby={`${id}-titre`}>
      <h3 id={`${id}-titre`}>{titre}</h3>
      <div className="student-form-grid">
        {champs.map(({ nom, libelle, requis, type = "text", longueur, options }, index) => {
          const champId = `${id}-${nom}`;
          const attributs = {
            id: champId,
            name: nom,
            ref: index === 0 ? premierChamp : undefined,
            value: valeurs[nom],
            onChange: changer,
            disabled: enCours,
            required: requis,
            "aria-invalid": Boolean(erreurs[nom]),
            "aria-describedby": erreurs[nom] ? `${champId}-erreur` : undefined,
          };

          return (
            <div className="student-field" key={nom}>
              <label htmlFor={champId}>{libelle}{requis && " *"}</label>
              {options ? (
                <select {...attributs}>
                  <option value="">Sélectionner</option>
                  {options.map(({ id, libelle }) => <option key={id} value={id}>{libelle}</option>)}
                </select>
              ) : (
                <input {...attributs} type={type} maxLength={longueur} />
              )}
              {erreurs[nom] && (
                <small className="field-error" id={`${champId}-erreur`}>{erreurs[nom]}</small>
              )}
            </div>
          );
        })}
      </div>
      {erreur && <ErreurEtudiant erreur={erreur} />}
      <div className="form-actions">
        <button type="button" className="form-cancel" onClick={onClose} disabled={enCours}>
          Annuler
        </button>
        <button type="submit" className="form-submit" disabled={enCours}>
          {enCours ? "Enregistrement…" : "Enregistrer"}
        </button>
      </div>
    </form>
  );
}
