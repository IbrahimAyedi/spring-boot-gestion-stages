import Secrets from "./Secrets";
import { lireSecrets } from "../utils/acces";
import { useState } from "react";
import { GraduationCap, Save } from "lucide-react";
import useSoumission from "../hooks/useSoumission";
import ErreurEtudiant from "./ErreurEtudiant";
import ModalDialog from "./ModalDialog";

const LONGUEUR_MAX = 255;

const champs = [
  {
    name: "matricule",
    label: "Matricule",
    inputMode: "numeric",
    maxLength: 6,
    autoComplete: "off",
    hint: "6 chiffres (zéros initiaux conservés)",
  },
  { name: "nom", label: "Nom" },
  { name: "prenom", label: "Prénom" },
  { name: "email", label: "Email", type: "email" },
  { name: "filiere", label: "Filière", large: true },
];

export default function EtudiantForm({
  etudiant,
  titre,
  description,
  libelleEnregistrer,
  onClose,
  onSave,
  onSaved,
}) {
  const [form, setForm] = useState(() =>
    Object.fromEntries(champs.map(({ name }) => [name, etudiant?.[name] ?? ""]))
  );

  const [erreurs, setErreurs] = useState({});
  const {
    enCours: enregistrement,
    erreur: erreurServeur,
    soumettre,
    effacerErreur,
  } = useSoumission();

  function modifierChamp(name, value) {
    setForm((ancien) => ({
      ...ancien,
      [name]: name === "matricule" ? value.replace(/[^0-9]/g, "").slice(0, 6) : value,
    }));

    setErreurs((ancien) => ({
      ...ancien,
      [name]: "",
    }));

    effacerErreur();
  }

  function collerMatricule(event) {
    event.preventDefault();
    const { selectionStart, selectionEnd, value } = event.currentTarget;
    const debut = value.slice(0, selectionStart);
    const fin = value.slice(selectionEnd);
    const chiffres = event.clipboardData.getData("text").replace(/[^0-9]/g, "");

    const insertion = chiffres.slice(0, Math.max(0, 6 - debut.length - fin.length));
    if (insertion) {
      modifierChamp("matricule", debut + insertion + fin);
    }
  }

  function enregistrer(event) {
    event.preventDefault();

    const nouvellesErreurs = {};

    const donnees = Object.fromEntries(
      Object.entries(form).map(([cle, valeur]) => [
        cle,
        cle === "matricule" ? valeur : valeur.trim(),
      ])
    );

    for (const champ of champs) {
      if (
        champ.name !== "matricule" &&
        champ.name !== "filiere" &&
        !donnees[champ.name]
      ) {
        nouvellesErreurs[champ.name] = "Ce champ est obligatoire.";
      } else if (
        champ.name !== "matricule" &&
        donnees[champ.name].length > LONGUEUR_MAX
      ) {
        nouvellesErreurs[champ.name] = `Utilisez au maximum ${LONGUEUR_MAX} caractères.`;
      }
    }

    if (!/^[0-9]{6}$/.test(form.matricule)) {
      nouvellesErreurs.matricule =
        "Le matricule doit contenir exactement 6 chiffres.";
    }

    if (
      donnees.email &&
      !nouvellesErreurs.email &&
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(donnees.email)
    ) {
      nouvellesErreurs.email = "Veuillez saisir un email valide.";
    }

    if (!etudiant) {
      if (donnees.email?.length > 100) nouvellesErreurs.email = "100 caractères maximum pour le login.";
      lireSecrets(event.currentTarget, donnees, nouvellesErreurs);
    }
    setErreurs(nouvellesErreurs);

    const premierInvalide = Object.keys(nouvellesErreurs)[0];
    if (premierInvalide) {
      event.currentTarget.elements[premierInvalide]?.focus();
      return;
    }

    soumettre((signal) => onSave(donnees, signal), onSaved);
  }

  return (
    <ModalDialog
      titre={titre}
      sousTitre={description}
      icone={GraduationCap}
      taille="lg"
      bloque={enregistrement}
      ariaBusy={enregistrement}
      onClose={onClose}
    >
      <form className="sf-crud-form" onSubmit={enregistrer} noValidate>
        <p className="sf-form-hint">Les champs marqués * sont obligatoires.</p>

        <div className="sf-form-grid">
          {champs.map((champ) => {
            const obligatoire = champ.name !== "filiere";
            return (
              <div
                className={champ.large ? "sf-field is-full" : "sf-field"}
                key={champ.name}
              >
                <label htmlFor={champ.name}>
                  {champ.label}
                  {obligatoire && (
                    <span className="sf-required-mark" aria-hidden="true">
                      {" "}
                      *
                    </span>
                  )}
                </label>

                <input
                  id={champ.name}
                  name={champ.name}
                  data-sf-initial-focus={champ.name === "matricule" ? "" : undefined}
                  type={champ.type || "text"}
                  inputMode={champ.inputMode}
                  maxLength={champ.maxLength ?? LONGUEUR_MAX}
                  autoComplete={champ.autoComplete}
                  value={form[champ.name]}
                  onChange={(event) =>
                    modifierChamp(event.target.name, event.target.value)
                  }
                  onPaste={champ.name === "matricule" ? collerMatricule : undefined}
                  disabled={enregistrement}
                  aria-required={obligatoire}
                  aria-invalid={Boolean(erreurs[champ.name])}
                  aria-describedby={
                    erreurs[champ.name]
                      ? `${champ.name}-erreur`
                      : champ.hint
                        ? `${champ.name}-hint`
                        : undefined
                  }
                  placeholder={`Saisir ${champ.label.toLowerCase()}`}
                />

                {!etudiant && champ.name === "email" && <small>Cette adresse email sera utilisée comme identifiant de connexion.</small>}
                {champ.hint && !erreurs[champ.name] && (
                  <small className="sf-field-hint" id={`${champ.name}-hint`}>
                    {champ.hint}
                  </small>
                )}

                {erreurs[champ.name] && (
                  <small className="field-error" id={`${champ.name}-erreur`}>
                    {erreurs[champ.name]}
                  </small>
                )}
              </div>
            );
          })}
          {!etudiant && <Secrets erreurs={erreurs} bloque={enregistrement} />}
        </div>

        {erreurServeur && <ErreurEtudiant erreur={erreurServeur} />}

        <div className="sf-form-actions">
          <button
            type="button"
            className="sf-btn sf-btn-secondary"
            onClick={onClose}
            disabled={enregistrement}
          >
            Annuler
          </button>

          <button
            type="submit"
            className="sf-btn sf-btn-primary"
            disabled={enregistrement}
          >
            <Save size={15} aria-hidden="true" />
            <span>{enregistrement ? "Enregistrement…" : libelleEnregistrer}</span>
          </button>
        </div>
      </form>
    </ModalDialog>
  );
}
