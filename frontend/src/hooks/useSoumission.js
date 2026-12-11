import { useEffect, useRef, useState } from "react";

export default function useSoumission() {
  const requete = useRef(null);
  const [enCours, setEnCours] = useState(false);
  const [erreur, setErreur] = useState(null);

  useEffect(() => () => requete.current?.abort(), []);

  async function soumettre(executer, surSucces) {
    if (requete.current) return;

    const controller = new AbortController();
    requete.current = controller;
    setEnCours(true);
    setErreur(null);

    try {
      const resultat = await executer(controller.signal);
      if (!controller.signal.aborted) surSucces(resultat);
    } catch (error) {
      if (!controller.signal.aborted && error.name !== "AbortError") {
        setErreur(error);
      }
    } finally {
      requete.current = null;
      if (!controller.signal.aborted) setEnCours(false);
    }
  }

  return { enCours, erreur, soumettre, effacerErreur: () => setErreur(null) };
}
