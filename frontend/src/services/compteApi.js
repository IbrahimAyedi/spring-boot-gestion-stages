import { apiPost } from "./apiClient";

/** @param {{action:string, email?:string, motDePasse?:string, confirmationMotDePasse?:string}} donnees */
export function gererCompte(groupe, id, donnees, signal) {
  return apiPost(`/api/${groupe}/${encodeURIComponent(id)}/compte`, donnees, {
    signal, expectedStatus: donnees.action === "creer" ? 201 : 204, sansCorps: true,
  });
}
