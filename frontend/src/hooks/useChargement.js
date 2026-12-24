import { useEffect, useState } from "react";

export default function useChargement(charger) {
  const [tentative, setTentative] = useState(0);
  const [resultat, setResultat] = useState(null);

  useEffect(() => {
    const controller = new AbortController();

    async function lire() {
      try {
        const donnees = await charger(controller.signal);
        if (!controller.signal.aborted) {
          setResultat({ charger, tentative, donnees });
        }
      } catch (erreur) {
        if (!controller.signal.aborted && erreur.name !== "AbortError") {
          setResultat({ charger, tentative, erreur });
        }
      }
    }

    lire();
    return () => controller.abort();
  }, [charger, tentative]);

  const actuel = resultat?.charger === charger && resultat.tentative === tentative
    ? resultat
    : null;

  return {
    donnees: actuel?.donnees,
    erreur: actuel?.erreur,
    enCours: actuel === null,
    actualiser: () => setTentative((valeur) => valeur + 1),
  };
}
