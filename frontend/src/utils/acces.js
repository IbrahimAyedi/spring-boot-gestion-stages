export function lireSecrets(formulaire, donnees, erreurs) {
  const champ = formulaire.elements.motDePasse;
  const confirmation = formulaire.elements.confirmationMotDePasse;
  if (!champ) return;
  const secret = champ.value;
  if (!/\S/u.test(secret)) erreurs.motDePasse = "Le mot de passe est obligatoire.";
  else if ([...secret].length < 12) erreurs.motDePasse = "Saisissez au moins 12 caractères.";
  else if (new TextEncoder().encode(secret).length > 72)
    erreurs.motDePasse = "Limite de 72 octets UTF-8 dépassée.";
  if (!confirmation.value || confirmation.value !== secret)
    erreurs.confirmationMotDePasse = "Les mots de passe ne correspondent pas.";
  donnees.motDePasse = secret;
  donnees.confirmationMotDePasse = confirmation.value;
  champ.value = "";
  confirmation.value = "";
}
