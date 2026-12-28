import { useLayoutEffect, useRef } from "react";
import {
  CheckCircle2,
  Eye,
  Pencil,
  Plus,
  RefreshCw,
  Search,
  Trash2,
  X,
} from "lucide-react";
import ErreurEtudiant from "./ErreurEtudiant";

function normaliser(texte) {
  return String(texte ?? "")
    .normalize("NFD")
    .replace(/\p{Diacritic}/gu, "")
    .toLocaleLowerCase("fr")
    .trim();
}

function rendreCellule(colonne, fiche) {
  const valeur = colonne.afficher ? colonne.afficher(fiche) : fiche[colonne.cle];
  if (valeur === null || valeur === undefined || valeur === "") {
    return <span className="sf-empty-value">—</span>;
  }
  return valeur;
}

function SkeletonChargement({ chargement }) {
  return (
    <div className="sf-crud-skeletons" role="status" aria-label={chargement}>
      <span className="sr-only">{chargement}</span>
      {[0, 1, 2, 3, 4].map((index) => (
        <div className="sf-skeleton-row" key={index} aria-hidden="true">
          <div className="sf-skeleton sf-skel-avatar" />
          <div className="sf-skeleton-lines">
            <div className="sf-skeleton sf-skel-title" />
            <div className="sf-skeleton sf-skel-sub" />
          </div>
          <div className="sf-skeleton sf-skel-pill" />
          <div className="sf-skeleton sf-skel-btn" />
        </div>
      ))}
    </div>
  );
}

export default function ListeGestion({
  liste,
  libelles,
  colonnes,
  identifier,
  rechercherDans,
  recherche,
  surRechercher,
  surAjouter,
  surModifier,
  surSupprimer,
  surConsulter,
  actionOuverte,
  succes,
  children,
}) {
  const { donnees = [], enCours, erreur, actualiser } = liste;
  const filtre = normaliser(recherche);
  const resultats = donnees.filter((fiche) =>
    normaliser(rechercherDans(fiche).join(" ")).includes(filtre)
  );
  const estFiltre = filtre.length > 0;
  const declencheur = useRef(null);
  const titre = useRef(null);

  useLayoutEffect(() => {
    if (actionOuverte || !declencheur.current) return;

    const bouton = declencheur.current;
    declencheur.current = null;
    bouton.focus({ preventScroll: true });
    if (document.activeElement !== bouton) titre.current?.focus({ preventScroll: true });
  }, [actionOuverte]);

  function ouvrir(event, action, fiche) {
    declencheur.current = event.currentTarget;
    action(fiche);
  }

  function rendreBoutonsActions(fiche, compact = false) {
    const label = identifier(fiche);
    return (
      <div className={compact ? "sf-card-actions" : "sf-row-actions"}>
        {surConsulter && (
          <button
            type="button"
            className="sf-action-btn"
            disabled={actionOuverte}
            aria-label={`Consulter ${label}`}
            onClick={(event) => ouvrir(event, surConsulter, fiche)}
          >
            <Eye size={15} aria-hidden="true" />
            <span>Consulter</span>
          </button>
        )}
        <button
          type="button"
          className="sf-action-btn"
          disabled={actionOuverte}
          aria-label={`Modifier ${label}`}
          onClick={(event) => ouvrir(event, surModifier, fiche)}
        >
          <Pencil size={15} aria-hidden="true" />
          <span>Modifier</span>
        </button>
        <button
          type="button"
          className="sf-action-btn is-danger"
          disabled={actionOuverte}
          aria-label={`Supprimer ${label}`}
          onClick={(event) => ouvrir(event, surSupprimer, fiche)}
        >
          <Trash2 size={15} aria-hidden="true" />
          <span>Supprimer</span>
        </button>
      </div>
    );
  }

  return (
    <section className="sf-crud-panel" aria-label={libelles.titre}>
      <div className="sf-crud-toolbar">
        <div className="sf-crud-toolbar-info">
          <div className="sf-crud-title-row">
            <h2 ref={titre} tabIndex={-1}>{libelles.titre}</h2>
            {!enCours && !erreur && (
              <span className="sf-badge sf-badge-info" aria-live="polite">
                {estFiltre
                  ? `${resultats.length} / ${donnees.length}`
                  : libelles.compter(donnees.length)}
              </span>
            )}
          </div>
          <p className="sf-crud-subtitle">
            {enCours
              ? libelles.chargement
              : erreur
                ? "Impossible de récupérer les données."
                : libelles.compter(donnees.length)}
          </p>
        </div>

        <div className="sf-crud-actions">
          <button
            type="button"
            className="sf-btn sf-btn-primary sf-crud-add-btn"
            onClick={(event) => ouvrir(event, surAjouter)}
            disabled={enCours || Boolean(erreur) || actionOuverte}
          >
            <Plus size={17} aria-hidden="true" />
            <span>{libelles.ajouter}</span>
          </button>

          <button
            type="button"
            className="sf-btn sf-btn-secondary sf-crud-refresh-btn"
            onClick={actualiser}
            disabled={enCours || actionOuverte}
          >
            <RefreshCw size={15} className={enCours ? "spin-slow" : undefined} aria-hidden="true" />
            <span>Actualiser</span>
          </button>
        </div>
      </div>

      {succes && (
        <div className="sf-alert sf-alert-success sf-crud-alert sf-crud-status-banner" role="status">
          <CheckCircle2 size={18} className="sf-crud-alert-icon" aria-hidden="true" />
          <span>{succes}</span>
        </div>
      )}

      <div className="sf-crud-search-row">
        <div className="sf-crud-search">
          <Search size={18} className="sf-crud-search-icon" aria-hidden="true" />
          <input
            type="search"
            placeholder={libelles.placeholder ?? libelles.rechercher}
            aria-label={libelles.rechercher}
            value={recherche}
            onChange={(event) => surRechercher(event.target.value)}
          />
          {estFiltre && (
            <button
              type="button"
              className="sf-crud-search-clear"
              onClick={() => surRechercher("")}
              aria-label="Effacer la recherche"
            >
              <X size={15} aria-hidden="true" />
            </button>
          )}
        </div>
      </div>

      {children}

      {enCours ? (
        <SkeletonChargement chargement={libelles.chargement} />
      ) : erreur ? (
        <ErreurEtudiant erreur={erreur} />
      ) : resultats.length === 0 ? (
        <div className="sf-empty-state" role="status">
          <img
            className="sf-empty-illustration"
            src={estFiltre ? "/images/illustrations/empty-search.svg" : "/images/illustrations/empty-stages.svg"}
            alt=""
            width="240"
            height="180"
            loading="lazy"
            decoding="async"
          />
          <h3>
            {donnees.length === 0
              ? libelles.vide
              : libelles.sansResultat ?? "Aucun résultat pour cette recherche."}
          </h3>
          <p>
            {donnees.length === 0
              ? "Ajoutez une première fiche pour alimenter ce module."
              : "Modifiez ou réinitialisez les termes de votre recherche."}
          </p>
          <div className="sf-empty-actions">
            {estFiltre ? (
              <button
                type="button"
                className="sf-btn sf-btn-secondary"
                onClick={() => surRechercher("")}
              >
                Réinitialiser la recherche
              </button>
            ) : (
              <button
                type="button"
                className="sf-btn sf-btn-primary"
                onClick={(event) => ouvrir(event, surAjouter)}
                disabled={actionOuverte}
              >
                <Plus size={16} aria-hidden="true" />
                <span>{libelles.ajouter}</span>
              </button>
            )}
          </div>
        </div>
      ) : (
        <>
          {/* Tableau desktop (>= 769px) */}
          <div
            className="sf-crud-table-wrap"
            tabIndex={0}
            role="region"
            aria-label={libelles.titre}
          >
            <table className="sf-crud-table">
              <thead>
                <tr>
                  {colonnes.map(({ cle, titre }) => (
                    <th key={cle} scope="col">
                      {titre}
                    </th>
                  ))}
                  <th scope="col" className="is-actions-col">
                    Actions
                  </th>
                </tr>
              </thead>
              <tbody>
                {resultats.map((fiche) => (
                  <tr key={fiche.id}>
                    {colonnes.map((colonne) => (
                      <td key={colonne.cle}>{rendreCellule(colonne, fiche)}</td>
                    ))}
                    <td className="is-actions-cell">
                      {rendreBoutonsActions(fiche, false)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Cartes empilées mobile (<= 768px) */}
          <div className="sf-crud-cards" aria-label={libelles.titre}>
            {resultats.map((fiche) => {
              const [colPrincipal, ...autresColonnes] = colonnes;
              return (
                <article className="sf-crud-mobile-card" key={fiche.id}>
                  <div className="sf-crud-mobile-head">
                    {rendreCellule(colPrincipal, fiche)}
                  </div>

                  <dl className="sf-crud-mobile-meta">
                    {autresColonnes.map((colonne) => (
                      <div className="sf-crud-mobile-row" key={colonne.cle}>
                        <dt>{colonne.titre}</dt>
                        <dd>{rendreCellule(colonne, fiche)}</dd>
                      </div>
                    ))}
                  </dl>

                  {rendreBoutonsActions(fiche, true)}
                </article>
              );
            })}
          </div>
        </>
      )}
    </section>
  );
}
