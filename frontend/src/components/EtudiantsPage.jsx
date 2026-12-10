
import { useEffect, useState } from "react";
import {
  Search,
  RefreshCw,
  GraduationCap,
  Plus,
  Pencil,
} from "lucide-react";

import AjouterEtudiantForm from "./AjouterEtudiantForm";
import ModifierEtudiantForm from "./ModifierEtudiantForm";

export default function EtudiantsPage() {
  const [etudiants, setEtudiants] = useState([]);
  const [recherche, setRecherche] = useState("");
  const [loading, setLoading] = useState(true);
  const [erreur, setErreur] = useState("");
  const [succes, setSucces] = useState("");
  const [formulaire, setFormulaire] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function chargerEtudiants() {
      setLoading(true);
      setErreur("");

      try {
        const response = await fetch("/api/etudiants", {
          credentials: "same-origin",
          signal: controller.signal,
          headers: { Accept: "application/json" },
        });

        if (!response.ok) {
          throw new Error(`Erreur HTTP ${response.status}`);
        }

        const type =
          response.headers.get("content-type") || "";

        if (!type.includes("application/json")) {
          throw new Error(
            "Session expirée. Reconnectez-vous en ADMIN."
          );
        }

        const data = await response.json();

        if (!Array.isArray(data)) {
          throw new Error("Réponse API invalide.");
        }

        setEtudiants(data);
      } catch (error) {
        if (!controller.signal.aborted) {
          setErreur(error.message);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    chargerEtudiants();

    return () => controller.abort();
  }, [refreshKey]);

  function etudiantAjoute() {
    setRecherche("");
    setFormulaire(null);
    setSucces("Étudiant ajouté avec succès !");
    setLoading(true);
    setErreur("");
    setRefreshKey((valeur) => valeur + 1);
  }

  function ouvrirFormulaire(formulaireChoisi) {
    setSucces("");
    setFormulaire(formulaireChoisi);
  }

  function etudiantModifie(etudiantEnregistre) {
    setEtudiants((liste) =>
      liste.map((etudiant) =>
        etudiant.id === etudiantEnregistre.id ? etudiantEnregistre : etudiant
      )
    );
    setFormulaire(null);
    setSucces("Étudiant modifié avec succès !");
  }

  const resultats = etudiants.filter((etudiant) => {
    const texte = [
      etudiant.matricule,
      etudiant.nom,
      etudiant.prenom,
      etudiant.email,
      etudiant.filiere,
    ]
      .filter(Boolean)
      .join(" ")
      .toLowerCase();

    return texte.includes(
      recherche.toLowerCase().trim()
    );
  });

  return (
    <section className="students-panel">
      <div className="students-toolbar">
        <div>
          <h2>Liste des étudiants</h2>
          <p>
            {loading
              ? "Chargement des étudiants..."
              : erreur
                ? "Liste indisponible"
                : `${etudiants.length} étudiant(s) enregistré(s)`}
          </p>
        </div>

        <div className="students-actions">
          <button
            type="button"
            className="form-submit"
            onClick={() => ouvrirFormulaire({ mode: "ajout" })}
            disabled={Boolean(formulaire)}
          >
            <Plus size={17} />
            Ajouter un étudiant
          </button>

          <button
            type="button"
            className="students-refresh"
            onClick={() =>
              setRefreshKey((valeur) => valeur + 1)
            }
            disabled={loading || Boolean(formulaire)}
          >
            <RefreshCw size={16} />
            Actualiser
          </button>
        </div>
      </div>

      {/* Formulaire placé sous la barre d'actions */}
      {formulaire?.mode === "ajout" && (
        <AjouterEtudiantForm
          onClose={() => setFormulaire(null)}
          onCreated={etudiantAjoute}
        />
      )}

      {formulaire?.mode === "modification" && (
        <ModifierEtudiantForm
          etudiant={formulaire.etudiant}
          onClose={() => setFormulaire(null)}
          onUpdated={etudiantModifie}
        />
      )}

      {succes && (
        <p className="form-success" role="status">
          {succes}
        </p>
      )}

      <div className="students-search">
        <Search size={19} />

        <input
          type="search"
          placeholder="Rechercher par nom, matricule, filière..."
          aria-label="Rechercher un étudiant"
          value={recherche}
          onChange={(event) =>
            setRecherche(event.target.value)
          }
        />
      </div>

      {loading ? (
        <div className="students-message">
          Chargement des étudiants...
        </div>
      ) : erreur ? (
        <div className="students-error" role="alert">
          {erreur}
        </div>
      ) : resultats.length === 0 ? (
        <div className="students-message">
          Aucun étudiant trouvé.
        </div>
      ) : (
        <div className="students-table-wrapper">
          <table className="students-table">
            <thead>
              <tr>
                <th>Étudiant</th>
                <th>Matricule</th>
                <th>Filière</th>
                <th>Email</th>
                <th scope="col">Actions</th>
              </tr>
            </thead>

            <tbody>
              {resultats.map((etudiant) => (
                <tr key={etudiant.id}>
                  <td>
                    <div className="student-identity">
                      <span className="student-avatar">
                        <GraduationCap size={18} />
                      </span>

                      <strong>
                        {etudiant.prenom} {etudiant.nom}
                      </strong>
                    </div>
                  </td>

                  <td>{etudiant.matricule}</td>

                  <td>
                    <span className="student-filiere">
                      {etudiant.filiere || "—"}
                    </span>
                  </td>

                  <td>{etudiant.email}</td>
                  <td>
                    <button
                      type="button"
                      className="student-edit"
                      aria-label={`Modifier ${etudiant.prenom} ${etudiant.nom} (${etudiant.matricule})`}
                      disabled={Boolean(formulaire)}
                      onClick={() => ouvrirFormulaire({ mode: "modification", etudiant })}
                    >
                      <Pencil size={15} aria-hidden="true" />
                      Modifier
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
