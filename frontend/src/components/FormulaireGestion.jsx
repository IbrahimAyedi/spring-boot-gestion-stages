import Secrets from "./Secrets";
import { lireSecrets } from "../utils/acces";
import { useId, useState } from "react";
import { PencilLine, PlusCircle, Save } from "lucide-react";
import useSoumission from "../hooks/useSoumission";
import ErreurEtudiant from "./ErreurEtudiant";
import ModalDialog from "./ModalDialog";

export default function FormulaireGestion({
  titre,
  sousTitre,
  icone,
  champs,
  fiche,
  onClose,
  onSave,
  onSaved,
  validerDates,
  avecCompte = false,
}) {
  const [valeurs, setValeurs] = useState(() =>
    Object.fromEntries(champs.map(({ nom }) => [nom, String(fiche?.[nom] ?? "")]))
  );
  const [erreurs, setErreurs] = useState({});
  const { enCours, erreur, soumettre, effacerErreur } = useSoumission();
  const id = useId();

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

    if (
      validerDates &&
      !erreursChamps.dateDebut &&
      !erreursChamps.dateFin &&
      saisie.dateFin < saisie.dateDebut
    ) {
      erreursChamps.dateFin =
        "La date de fin doit être égale ou postérieure à la date de début.";
    }
    if (avecCompte) {
      if (saisie.email?.length > 100) erreursChamps.email = "100 caractères maximum pour le login.";
      lireSecrets(formulaire, saisie, erreursChamps);
    }
    setErreurs(erreursChamps);
    const premierInvalide = Object.keys(erreursChamps)[0];
    if (premierInvalide) {
      formulaire.elements[premierInvalide]?.focus();
      return;
    }

    soumettre((signal) => onSave(saisie, signal), onSaved);
  }

  const IconeDialog = icone || (fiche ? PencilLine : PlusCircle);

  return (
    <ModalDialog
      titre={titre}
      sousTitre={
        sousTitre ||
        (fiche
          ? "Mettez à jour les informations puis enregistrez."
          : "Complétez les champs obligatoires marqués d’un astérisque.")
      }
      icone={IconeDialog}
      taille="lg"
      bloque={enCours}
      ariaBusy={enCours}
      onClose={onClose}
    >
      <form className="sf-crud-form" onSubmit={enregistrer} noValidate>
        <p className="sf-form-hint">Les champs marqués * sont obligatoires.</p>

        <div className="sf-form-grid">
          {champs.map(
            (
              { nom, libelle, requis, type = "text", longueur, options, large },
              index
            ) => {
              const champId = `${id}-${nom}`;
              const attributs = {
                id: champId,
                name: nom,
                "data-sf-initial-focus": index === 0 ? "" : undefined,
                value: valeurs[nom],
                onChange: changer,
                disabled: enCours,
                required: requis,
                "aria-required": requis || undefined,
                "aria-invalid": Boolean(erreurs[nom]),
                "aria-describedby": erreurs[nom] ? `${champId}-erreur` : undefined,
              };

              return (
                <div
                  className={large ? "sf-field is-full" : "sf-field"}
                  key={nom}
                >
                  <label htmlFor={champId}>
                    {libelle}
                    {requis && (
                      <span className="sf-required-mark" aria-hidden="true">
                        {" "}
                        *
                      </span>
                    )}
                  </label>

                  {options ? (
                    <select {...attributs}>
                      <option value="">Sélectionner</option>
                      {options.map(({ id: optId, libelle: optLibelle }) => (
                        <option key={optId} value={optId}>
                          {optLibelle}
                        </option>
                      ))}
                    </select>
                  ) : (
                    <input
                      {...attributs}
                      type={type}
                      maxLength={longueur}
                      placeholder={
                        type === "date"
                          ? undefined
                          : `Saisir ${libelle.toLowerCase()}`
                      }
                    />
                  )}

                  {avecCompte && nom === "email" && <small>Cette adresse email sera utilisée comme identifiant de connexion.</small>}
                  {erreurs[nom] && (
                    <small className="field-error" id={`${champId}-erreur`}>
                      {erreurs[nom]}
                    </small>
                  )}
                </div>
              );
            }
          )}
          {avecCompte && <Secrets erreurs={erreurs} bloque={enCours} />}
        </div>

        {erreur && <ErreurEtudiant erreur={erreur} />}

        <div className="sf-form-actions">
          <button
            type="button"
            className="sf-btn sf-btn-secondary"
            onClick={onClose}
            disabled={enCours}
          >
            Annuler
          </button>
          <button
            type="submit"
            className="sf-btn sf-btn-primary"
            disabled={enCours}
          >
            <Save size={15} aria-hidden="true" />
            <span>{enCours ? "Enregistrement…" : "Enregistrer"}</span>
          </button>
        </div>
      </form>
    </ModalDialog>
  );
}
