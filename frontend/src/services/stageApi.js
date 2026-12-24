import { apiDelete, apiGet, apiPost, apiPut } from "./apiClient";
import { enseignantApi } from "./enseignantApi";
import { entrepriseApi } from "./entrepriseApi";
import { listerEtudiants } from "./etudiantApi";

const collection = "/api/stages";

export const stageApi = {
  lister: (signal) => apiGet(collection, { signal }),
  consulter: (id, signal) => apiGet(`${collection}/${id}`, { signal }),
  ajouter: (donnees, signal) => apiPost(collection, donnees, { signal, expectedStatus: 201 }),
  modifier: (id, donnees, signal) =>
    apiPut(`${collection}/${id}`, donnees, { signal, expectedStatus: 200 }),
  supprimer: (id, signal) => apiDelete(`${collection}/${id}`, { signal }),
};

export async function chargerAffectations(signal) {
  const [etudiants, enseignants, entreprises] = await Promise.all([
    listerEtudiants(signal),
    enseignantApi.lister(signal),
    entrepriseApi.lister(signal),
  ]);
  return { etudiants, enseignants, entreprises };
}
