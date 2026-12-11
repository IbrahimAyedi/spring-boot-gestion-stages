import { useEffect, useRef, useState } from "react";
import ErreurEtudiant from "./ErreurEtudiant";

const champs = [
  {
    name: "matricule",
    label: "Matricule",
    inputMode: "numeric",
    maxLength: 6,
    autoComplete: "off",
  },
  { name: "nom", label: "Nom" },
  { name: "prenom", label: "Prénom" },
  { name: "email", label: "Email", type: "email" },
  { name: "filiere", label: "Filière" },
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
  const [erreurServeur, setErreurServeur] = useState(null);
  const [enregistrement, setEnregistrement] = useState(false);
  const soumissionEnCours = useRef(null);
  const champMatricule = useRef(null);

  useEffect(() => {
    if (etudiant) {
      champMatricule.current.focus();
    }
  }, [etudiant]);

  useEffect(() => () => soumissionEnCours.current?.abort(), []);

  function modifierChamp(name, value) {
    setForm((ancien) => ({
      ...ancien,
      [name]: name === "matricule" ? value.replace(/[^0-9]/g, "").slice(0, 6) : value,
    }));

    setErreurs((ancien) => ({
      ...ancien,
      [name]: "",
    }));

    setErreurServeur(null);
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

  async function enregistrer(event) {
    event.preventDefault();

    if (soumissionEnCours.current) {
      return;
    }

    const nouvellesErreurs = {};

    const donnees = Object.fromEntries(
      Object.entries(form).map(([cle, valeur]) => [
        cle,
        cle === "matricule" ? valeur : valeur.trim(),
      ])
    );

    // Validation côté React
    for (const champ of champs) {
      if (
        champ.name !== "matricule" &&
        champ.name !== "filiere" &&
        !donnees[champ.name]
      ) {
        nouvellesErreurs[champ.name] =
          "Ce champ est obligatoire.";
      }
    }

    if (!/^[0-9]{6}$/.test(form.matricule)) {
      nouvellesErreurs.matricule =
        "Le matricule doit contenir exactement 6 chiffres.";
    }

    if (
      donnees.email &&
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(donnees.email)
    ) {
      nouvellesErreurs.email =
        "Veuillez saisir un email valide.";
    }

    setErreurs(nouvellesErreurs);

    if (Object.keys(nouvellesErreurs).length > 0) {
      return;
    }

    const controller = new AbortController();
    soumissionEnCours.current = controller;
    setEnregistrement(true);
    setErreurServeur(null);

    try {
      const resultat = await onSave(donnees, controller.signal);
      if (!controller.signal.aborted) onSaved(resultat);
    } catch (error) {
      if (!controller.signal.aborted && error.name !== "AbortError") {
        setErreurServeur(error);
      }
    } finally {
      soumissionEnCours.current = null;
      if (!controller.signal.aborted) setEnregistrement(false);
    }
  }

  return (
    <form
      className="student-form"
      onSubmit={enregistrer}
      noValidate
      aria-busy={enregistrement}
    >
      <h3>{titre}</h3>
      <p>{description}</p>

      <div className="student-form-grid">
        {champs.map((champ) => (
          <div className="student-field" key={champ.name}>
            <label htmlFor={champ.name}>
              {champ.label}
              {champ.name !== "filiere" && " *"}
            </label>

            <input
              id={champ.name}
              name={champ.name}
              ref={champ.name === "matricule" ? champMatricule : undefined}
              type={champ.type || "text"}
              inputMode={champ.inputMode}
              maxLength={champ.maxLength}
              autoComplete={champ.autoComplete}
              value={form[champ.name]}
              onChange={(event) => modifierChamp(event.target.name, event.target.value)}
              onPaste={champ.name === "matricule" ? collerMatricule : undefined}
              disabled={enregistrement}
              aria-required={champ.name !== "filiere"}
              aria-invalid={Boolean(erreurs[champ.name])}
              aria-describedby={erreurs[champ.name] ? `${champ.name}-erreur` : undefined}
              placeholder={`Saisir ${champ.label.toLowerCase()}`}
            />

            {erreurs[champ.name] && (
              <small className="field-error" id={`${champ.name}-erreur`}>
                {erreurs[champ.name]}
              </small>
            )}
          </div>
        ))}
      </div>

      {erreurServeur && <ErreurEtudiant erreur={erreurServeur} />}

      <div className="form-actions">
        <button
          type="button"
          className="form-cancel"
          onClick={onClose}
          disabled={enregistrement}
        >
          Annuler
        </button>

        <button
          type="submit"
          className="form-submit"
          disabled={enregistrement}
        >
          {enregistrement
            ? "Enregistrement..."
            : libelleEnregistrer}
        </button>
      </div>
    </form>
  );
}
