import { apiDelete, apiGet, apiPost, apiPut } from "./apiClient";

const collection = "/api/enseignants";

export const enseignantApi = {
  lister: (signal) => apiGet(collection, { signal }),
  consulter: (id, signal) => apiGet(`${collection}/${id}`, { signal }),
  ajouter: (donnees, signal) => apiPost(collection, donnees, { signal, expectedStatus: 201 }),
  modifier: (id, donnees, signal) =>
    apiPut(`${collection}/${id}`, donnees, { signal, expectedStatus: 200 }),
  supprimer: (id, signal) => apiDelete(`${collection}/${id}?confirmer=true`, { signal }),
};
