import Compte from "./Compte";
import { useCallback, useState } from "react";
import useChargement from "../hooks/useChargement";
import AttenteGestion from "./AttenteGestion";
import ConfirmationSuppression from "./ConfirmationSuppression";
import FormulaireGestion from "./FormulaireGestion";
import ListeGestion from "./ListeGestion";

function LectureFiche({ consulter, id, onClose, children }) {
  const charger = useCallback((signal) => consulter(id, signal), [consulter, id]);
  const { donnees, erreur, enCours, actualiser } = useChargement(charger);

  if (enCours || erreur) {
    return (
      <AttenteGestion
        titre="Détail de la fiche"
        message="Chargement de la fiche…"
        erreur={erreur}
        reessayer={erreur ? actualiser : undefined}
        onClose={onClose}
      />
    );
  }
  return children(donnees);
}

export default function GestionRessource({
  service,
  groupe,
  libelles,
  colonnes,
  identifier,
  rechercherDans,
  champs,
  icone,
  Formulaire = FormulaireGestion,
  Detail,
}) {
  const liste = useChargement(service.lister);
  const [recherche, setRecherche] = useState("");
  const [action, setAction] = useState(null);
  const [succes, setSucces] = useState("");

  function ouvrir(type, fiche) {
    setSucces("");
    setAction({ type, fiche });
  }

  function fermer() {
    setAction(null);
  }

  function actualiserApres(message) {
    fermer();
    setSucces(message);
    liste.actualiser();
  }

  function editer(fiche) {
    return (
      <Formulaire
        avecCompte={!!groupe && !fiche}
        titre={fiche ? `Modifier — ${identifier(fiche)}` : libelles.ajouter}
        icone={icone}
        champs={champs}
        fiche={fiche}
        onClose={fermer}
        onSave={
          fiche
            ? (donnees, signal) => service.modifier(fiche.id, donnees, signal)
            : service.ajouter
        }
        onSaved={() => {
          if (!fiche) setRecherche("");
          actualiserApres(fiche ? "Modification enregistrée." : groupe ? "Enseignant et compte utilisateur créés avec succès." : "Ajout enregistré.");
        }}
      />
    );
  }

  return (
    <ListeGestion
      liste={liste}
      libelles={libelles}
      colonnes={groupe ? [...colonnes, {
        cle: "compte", titre: "Compte",
        afficher: fiche => <Compte groupe={groupe} fiche={fiche} actualiser={actualiserApres} />,
      }] : colonnes}
      identifier={identifier}
      rechercherDans={rechercherDans}
      recherche={recherche}
      surRechercher={setRecherche}
      surAjouter={() => ouvrir("ajout")}
      surModifier={(fiche) => ouvrir("modification", fiche)}
      surSupprimer={(fiche) => ouvrir("suppression", fiche)}
      surConsulter={Detail && ((fiche) => ouvrir("detail", fiche))}
      actionOuverte={Boolean(action)}
      succes={succes}
      icone={icone}
    >
      {action?.type === "ajout" && editer()}
      {(action?.type === "modification" || action?.type === "detail") && (
        <LectureFiche consulter={service.consulter} id={action.fiche.id} onClose={fermer}>
          {(fiche) =>
            action.type === "detail" ? (
              <Detail fiche={fiche} onClose={fermer} />
            ) : (
              editer(fiche)
            )
          }
        </LectureFiche>
      )}
      {action?.type === "suppression" && (
        <ConfirmationSuppression
          pedagogique={!!groupe}
          libelle={identifier(action.fiche)}
          onClose={fermer}
          onDelete={(signal) => service.supprimer(action.fiche.id, signal)}
          onDeleted={() => actualiserApres("Suppression effectuée.")}
        />
      )}
    </ListeGestion>
  );
}
