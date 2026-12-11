import { Eye, Pencil, Plus, RefreshCw, Search, Trash2 } from "lucide-react";
import ErreurEtudiant from "./ErreurEtudiant";

function normaliser(texte) {
  return String(texte ?? "").normalize("NFD").replace(/\p{Diacritic}/gu, "")
    .toLocaleLowerCase("fr").trim();
}

export default function ListeGestion({
  liste, libelles, colonnes, identifier, rechercherDans,
  recherche, surRechercher, surAjouter, surModifier, surSupprimer, surConsulter,
  actionOuverte, succes, children,
}) {
  const { donnees = [], enCours, erreur, actualiser } = liste;
  const filtre = normaliser(recherche);
  const resultats = donnees.filter((fiche) =>
    normaliser(rechercherDans(fiche).join(" ")).includes(filtre)
  );

  return (
    <section className="students-panel" aria-label={libelles.titre}>
      <div className="students-toolbar">
        <div>
          <h2>{libelles.titre}</h2>
          <p aria-live="polite">
            {enCours ? "Chargement…" : erreur ? "Liste indisponible" : libelles.compter(donnees.length)}
          </p>
        </div>

        <div className="students-actions">
          <button type="button" className="form-submit" onClick={surAjouter}
            disabled={enCours || Boolean(erreur) || actionOuverte}>
            <Plus size={17} aria-hidden="true" />
            {libelles.ajouter}
          </button>
          <button type="button" className="students-refresh" onClick={actualiser}
            disabled={enCours || actionOuverte}>
            <RefreshCw size={16} aria-hidden="true" />
            Actualiser
          </button>
        </div>
      </div>

      {children}
      {succes && <p className="form-success" role="status">{succes}</p>}

      <div className="students-search">
        <Search size={19} aria-hidden="true" />
        <input
          type="search"
          placeholder={libelles.placeholder ?? libelles.rechercher}
          aria-label={libelles.rechercher}
          value={recherche}
          onChange={(event) => surRechercher(event.target.value)}
        />
      </div>

      {enCours ? (
        <div className="students-message" role="status">{libelles.chargement}</div>
      ) : erreur ? (
        <ErreurEtudiant erreur={erreur} />
      ) : resultats.length === 0 ? (
        <div className="students-message" role="status">
          {donnees.length === 0
            ? libelles.vide
            : libelles.sansResultat ?? "Aucun résultat pour cette recherche."}
        </div>
      ) : (
        <div className="students-table-wrapper" tabIndex={0} role="region"
          aria-label={libelles.titre}>
          <table className="students-table">
            <thead>
              <tr>
                {colonnes.map(({ cle, titre }) => <th key={cle} scope="col">{titre}</th>)}
                <th scope="col">Actions</th>
              </tr>
            </thead>
            <tbody>
              {resultats.map((fiche) => (
                <tr key={fiche.id}>
                  {colonnes.map(({ cle, afficher }) => (
                    <td key={cle}>{(afficher ? afficher(fiche) : fiche[cle]) || "—"}</td>
                  ))}
                  <td>
                    <div className="row-actions">
                      {surConsulter && (
                        <button type="button" className="student-edit" disabled={actionOuverte}
                          aria-label={`Consulter ${identifier(fiche)}`} onClick={() => surConsulter(fiche)}>
                          <Eye size={15} aria-hidden="true" />
                          Consulter
                        </button>
                      )}
                      <button type="button" className="student-edit" disabled={actionOuverte}
                        aria-label={`Modifier ${identifier(fiche)}`} onClick={() => surModifier(fiche)}>
                        <Pencil size={15} aria-hidden="true" />
                        Modifier
                      </button>
                      <button type="button" className="student-edit action-danger" disabled={actionOuverte}
                        aria-label={`Supprimer ${identifier(fiche)}`} onClick={() => surSupprimer(fiche)}>
                        <Trash2 size={15} aria-hidden="true" />
                        Supprimer
                      </button>
                    </div>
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
