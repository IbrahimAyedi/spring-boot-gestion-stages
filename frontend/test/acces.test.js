import test from "node:test";
import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { lireSecrets } from "../src/utils/acces.js";

function lire(secret, confirmation = secret) {
  const elements = { motDePasse: { value: secret }, confirmationMotDePasse: { value: confirmation } };
  const donnees = {};
  const erreurs = {};
  lireSecrets({ elements }, donnees, erreurs);
  assert.equal(elements.motDePasse.value.length + elements.confirmationMotDePasse.value.length, 0);
  return { donnees, erreurs };
}

test("conserve les espaces et efface les champs", () => {
  const secret = " " + randomUUID() + " ";
  const { donnees, erreurs } = lire(secret);
  assert.ok(donnees.motDePasse === secret);
  assert.deepEqual(erreurs, {});
});

test("contrôle les points de code et les octets UTF-8", () => {
  assert.ok(lire("😀".repeat(11)).erreurs.motDePasse);
  assert.deepEqual(lire("é".repeat(36)).erreurs, {});
  assert.ok(lire("é".repeat(37)).erreurs.motDePasse);
});

test("refuse les valeurs vides et les confirmations différentes", () => {
  assert.ok(lire("").erreurs.motDePasse);
  assert.ok(lire(randomUUID(), randomUUID()).erreurs.confirmationMotDePasse);
});
