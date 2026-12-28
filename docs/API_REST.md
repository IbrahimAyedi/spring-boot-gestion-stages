# API REST de gestion des stages

Spring Boot écoute en local sur `http://localhost:8081`. Les contrôleurs `controller/rest` exposent les routes JSON sous `/api`. Les contrôleurs `controller/mvc` rendent les pages Thymeleaf. Les deux interfaces utilisent les mêmes services métier, les mêmes repositories Spring Data JPA et la même base PostgreSQL. Les réponses REST utilisent des DTO qui définissent les champs transmis au navigateur.

L’API compte **53 opérations explicites**, une par couple méthode et route. Ce total comprend les deux routes CSRF, les deux portails, les ressources administratives et les ressources de suivi. Les trois opérations de connexion et de déconnexion sont également décrites ci-dessous. Elles utilisent des pages HTML, des formulaires et des redirections.

## Session et protection CSRF

| Méthode et route | Accès | Paramètres ou corps | Résultat |
| --- | --- | --- | --- |
| `GET /login` | Public | Aucun. Les indicateurs `?error` et `?logout` affichent un message. | `200` avec le formulaire HTML et son champ CSRF `_csrf`. |
| `POST /login` | Public, avec CSRF | Formulaire `application/x-www-form-urlencoded` avec `username`, `password` et `_csrf`. | Connexion réussie avec redirection vers `/dashboard` (`302` dans le test Tomcat direct, `303` observé sous Docker Compose). Si elle échoue, `302` vers `/login?error` dans le test Tomcat direct. `403` si le jeton CSRF est absent ou invalide. |
| `GET /api/me` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Aucun. | `200` avec `SessionResponse` et `Cache-Control: no-store`. |
| `GET /api/session/csrf` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Aucun. | `200` avec `CsrfResponse` et `Cache-Control: no-store`. |
| `GET /api/csrf` | `ADMIN` | Aucun. Route conservée pour compatibilité. | `200` avec le même `CsrfResponse` et `Cache-Control: no-store`. |
| `POST /logout` | Public dans la configuration, avec CSRF | Aucun corps JSON. Transmettre le jeton CSRF par son en-tête ou par le champ `_csrf` d’un formulaire. | Invalidation de la session et redirection vers `/login?logout` (`302` dans le test Tomcat direct, `303` observé sous Docker Compose). `403` si le jeton CSRF est absent ou invalide. |

`SessionResponse` contient deux chaînes toujours présentes. `username` est le nom de connexion issu de la session, limité à 100 caractères dans le compte utilisateur. `role` vaut `ADMIN`, `ENSEIGNANT` ou `ETUDIANT`. Spring Security refuse les comptes inactifs à la connexion. Le navigateur transmet le cookie de session `JSESSIONID` automatiquement. Les réponses JSON de session donnent l’identité et le rôle, et le cookie porte l’identifiant de session.

```json
{"username":"admin.exemple","role":"ADMIN"}
```

`CsrfResponse` contient deux chaînes toujours présentes. `headerName` est le nom d’en-tête fourni par Spring Security et `token` est le jeton opaque généré pour la session. L’application fixe ces valeurs côté serveur. Le client emploie la valeur de `headerName` telle quelle et traite le jeton comme une chaîne sans longueur fixe.

```json
{"headerName":"X-CSRF-TOKEN","token":"valeur-fictive"}
```

Après la connexion, appeler `GET /api/me`, puis récupérer un jeton avec `GET /api/session/csrf` avant un `POST`, un `PUT` ou un `DELETE`. Envoyer le jeton dans l’en-tête indiqué, avec le cookie de la même session. Utiliser `Content-Type: application/json` pour les opérations qui attendent du JSON. Après une nouvelle connexion, récupérer un jeton associé à la nouvelle session. Pour la page de connexion elle-même, utiliser le jeton du formulaire Thymeleaf. Une lecture API anonyme reçoit un `401` JSON. Une lecture anonyme d’une page SSR protégée redirige vers `/login`.

### Depuis React et modes de lancement

Deux modes d’exécution sont pris en charge :

1. **Développement local séparé (Windows natif)** : Spring Boot écoute sur `http://127.0.0.1:8081` (profil `local`) et le serveur de développement Vite écoute sur `http://127.0.0.1:5173`. Le proxy Vite ([`frontend/vite.config.js`](../frontend/vite.config.js)) relaie `/api`, `/logout`, `/css` et `/images` vers `http://127.0.0.1:8081`.
   - Ouvrir `http://127.0.0.1:8081/login`, se connecter en `ADMIN`, puis utiliser le lien SSR vers React (`app.csr.url=http://127.0.0.1:5173/`) ou ouvrir directement `http://127.0.0.1:5173/`.
   - **Cohérence d’hôte obligatoire** : utiliser systématiquement `127.0.0.1` (et non un mélange `localhost` / `127.0.0.1`), car les navigateurs isolent le cookie `JSESSIONID` et le jeton CSRF par nom d’hôte exact.
2. **Déploiement intégré (Docker Compose + Nginx)** : Nginx écoute sur `http://127.0.0.1:8080` (origine unique), sert le build React sous `/admin/` (`app.csr.url=/admin/`) et relaie les routes SSR, `/api/**` et `/logout` vers le backend `backend:8081`.

Dans les deux modes, les appels React utilisent des URL relatives et `credentials: "same-origin"`. Le lien vers l’interface Thymeleaf pointe vers `/dashboard` (via `appConfig.js`), et la navigation dans React s’appuie sur le rôle renvoyé par `/api/me` tandis que Spring Security contrôle chaque accès côté serveur.

## Conventions HTTP et JSON

- `{id}` et `{stageId}` sont des entiers de type `Long` dans le chemin. Dans une sous-ressource, `{stageId}` identifie le stage et `{id}` l’élément de suivi. Les opérations JSON ci-dessous n’attendent aucun paramètre de requête. La session détermine l’identité de l’utilisateur.
- Un `GET` de collection renvoie un tableau JSON, éventuellement vide. Les listes ne sont pas paginées et la recherche des écrans React se fait sur les données reçues. Un `PUT` attend le DTO de modification complet. Un `201` renvoie le DTO créé avec un en-tête `Location`. Un `204` a un corps vide.
- Dans les tableaux, « vide » signifie que l’opération ne reçoit aucun corps ou ne renvoie aucun corps selon la colonne. Pour chaque route API protégée, les règles communes `401` et `403` de la section [Erreurs](#erreurs) s’ajoutent aux statuts propres à l’opération.
- Une chaîne obligatoire signalée « non blanche » doit contenir au moins un caractère autre qu’un espace. Les champs facultatifs des DTO peuvent être omis ou envoyés à `null`, sous réserve des règles métier indiquées. Dans les réponses, ils peuvent valoir `null`.
- Les dates `LocalDate` sont des chaînes ISO `AAAA-MM-JJ`. Pour un `LocalDateTime`, utiliser une chaîne `AAAA-MM-JJTHH:mm:ss` sans fuseau horaire. Les valeurs renvoyées peuvent contenir des fractions de seconde. Les identifiants et ordres sont des nombres entiers JSON.

## Ressources administratives

Toutes les opérations de cette section sont réservées à `ADMIN`.

### Comptes pédagogiques

Seul ADMIN administre les profils et comptes. Les requêtes d’écriture exigent la session et le jeton obtenu par `GET /api/session/csrf`. Les routes ci-dessous utilisent `{groupe}` pour `etudiants` ou `enseignants`. L’identifiant numérique est celui de la fiche.

- `POST /api/{groupe}` crée ensemble la fiche et son compte actif. Ajouter aux champs de la fiche les chaînes obligatoires `motDePasse` et `confirmationMotDePasse`. Minimum 12 points de code, maximum 72 octets UTF-8, valeurs identiques et non blanches, espaces conservés. Le serveur fixe le rôle. L’adresse de connexion est normalisée en minuscules, sans espaces périphériques, et limitée à 100 caractères.
- `GET`, `POST` et `PUT` des profils renvoient aussi `compteActif` qui vaut `true`, `false` ou `null` en l’absence de compte. Aucun secret ni hash dans les réponses.
- `PUT /api/{groupe}/{id}` reçoit les seuls champs du profil. Il conserve le secret et synchronise le login uniquement si celui-ci correspondait exactement à l’ancienne adresse. Une adresse indépendante du login peut atteindre 255 caractères.
- `DELETE /api/{groupe}/{id}?confirmer=true` supprime fiche et compte lié si aucune dépendance pédagogique ne les protège. Sans confirmation, une fiche avec compte renvoie `409`.
- `POST /api/etudiants/{id}/compte` et `POST /api/enseignants/{id}/compte` acceptent un objet JSON contenant `action` et les champs indiqués ci-dessous. Leur réponse de succès est vide.

| action | Autres champs | Statut |
| --- | --- | --- |
| `creer` | `email`, `motDePasse`, `confirmationMotDePasse` | 201 |
| `reinitialiser` | `motDePasse`, `confirmationMotDePasse` | 204 |
| `identifiant` | `email` de connexion uniquement | 204 |
| `activer`, `desactiver` | Aucun | 204 |

Les erreurs possibles sont 400 (validation), 401 (session absente), 403 (rôle ou CSRF), 404 (fiche ou compte absent) et 409 (doublon ou dépendance). Après validation de la transaction, les sessions existantes sont révoquées au changement de login, à la réinitialisation, à la désactivation et à la suppression. La prochaine requête impose une reconnexion.

### Étudiants

| Méthode et route | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- |
| `GET /api/etudiants` | Vide | `200` `EtudiantResponse[]` | — |
| `GET /api/etudiants/{id}` | Vide | `200` `EtudiantResponse` | `400`, `404` |
| `POST /api/etudiants` | `EtudiantRequest` | `201` `EtudiantResponse` | `400`, `409` |
| `PUT /api/etudiants/{id}` | `EtudiantRequest` | `200` `EtudiantResponse` | `400`, `404`, `409` |
| `DELETE /api/etudiants/{id}` | Vide | `204` vide | `400`, `404`, `409` |

`EtudiantRequest` contient les champs suivants, tous de type chaîne.

| Champ | Présence | Contraintes |
| --- | --- | --- |
| `matricule` | Obligatoire | Exactement six chiffres ASCII. Conserver les zéros initiaux. Valeur unique. |
| `nom`, `prenom` | Obligatoires | Non blancs, 255 caractères au maximum chacun. |
| `email` | Obligatoire | Non blanc, format d’adresse email, valeur unique, 255 caractères au maximum. |
| `filiere` | Facultatif | Texte libre de 255 caractères au maximum. |

La création et la modification renvoient `400` si un champ dépasse la longueur autorisée. `EtudiantResponse` contient les mêmes champs, avec la même nullabilité, et un `id` entier généré par le serveur. Un matricule ou un email déjà utilisé produit un `409` lorsqu’il est détecté par le service. La modification et la suppression exigent un `id` strictement positif.

La suppression renvoie `409` si un stage ou une autre dépendance pédagogique référence encore l’étudiant. Cette réponse couvre également un rattachement enregistré pendant la suppression. Le refus préserve l’étudiant et les données qui le référencent.

```json
{"matricule":"001234","nom":"Diallo","prenom":"Amina","email":"amina@example.test","filiere":"Informatique","motDePasse":"<saisie privée>","confirmationMotDePasse":"<même saisie>"}
```

Après création, la réponse ajoute l’identifiant et le statut du compte.

```json
{"id":12,"compteActif":true,"matricule":"001234","nom":"Diallo","prenom":"Amina","email":"amina@example.test","filiere":"Informatique"}
```

### Enseignants

| Méthode et route | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- |
| `GET /api/enseignants` | Vide | `200` `EnseignantResponse[]` | — |
| `GET /api/enseignants/{id}` | Vide | `200` `EnseignantResponse` | `400`, `404` |
| `POST /api/enseignants` | `EnseignantRequest` | `201` `EnseignantResponse` | `400`, `409` |
| `PUT /api/enseignants/{id}` | `EnseignantRequest` | `200` `EnseignantResponse` | `400`, `404`, `409` |
| `DELETE /api/enseignants/{id}` | Vide | `204` vide | `400`, `404`, `409` |

`EnseignantRequest` contient `nom`, `prenom` et `email`, trois chaînes obligatoires non blanches de 255 caractères au maximum. `email` doit avoir le format d’une adresse email et être unique. `specialite` est une chaîne facultative de 255 caractères au maximum. `EnseignantResponse` reprend ces quatre champs et un `id` entier généré par le serveur.

Un doublon d’email produit un `409`. La suppression d’un enseignant affecté à un stage produit également un `409`.

```json
{"nom":"Salah","prenom":"Alex","email":"alex@example.test","specialite":"Génie logiciel","motDePasse":"<saisie privée>","confirmationMotDePasse":"<même saisie>"}
```

Les lectures de collection renvoient un tableau, par exemple `[{"id":7,"compteActif":true,"nom":"Salah","prenom":"Alex","email":"alex@example.test","specialite":"Génie logiciel"}]`.

### Entreprises

| Méthode et route | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- |
| `GET /api/entreprises` | Vide | `200` `EntrepriseResponse[]` | — |
| `GET /api/entreprises/{id}` | Vide | `200` `EntrepriseResponse` | `400`, `404` |
| `POST /api/entreprises` | `EntrepriseRequest` | `201` `EntrepriseResponse` | `400` |
| `PUT /api/entreprises/{id}` | `EntrepriseRequest` | `200` `EntrepriseResponse` | `400`, `404` |
| `DELETE /api/entreprises/{id}` | Vide | `204` vide | `400`, `404`, `409` |

`EntrepriseRequest` contient `nom`, une chaîne obligatoire non blanche, et `adresse`, `email`, `telephone`, trois chaînes facultatives. Les quatre champs sont limités à 255 caractères. `email` est validé comme adresse email lorsqu’il est renseigné. Aucun format particulier n’est imposé à `telephone` et le service n’impose pas l’unicité du nom ou de l’email. `EntrepriseResponse` reprend ces champs et un `id` entier généré par le serveur. Une entreprise associée à un stage ne peut être supprimée (`409`).

```json
{"nom":"Atelier Horizon","adresse":"12 rue des Jardins","email":"contact@example.test","telephone":"+216 00 000 000"}
```

### Stages et affectations

| Méthode et route | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- |
| `GET /api/stages` | Vide | `200` `StageResponse[]`, par date de début décroissante | — |
| `GET /api/stages/{id}` | Vide | `200` `StageResponse` | `400`, `404` |
| `POST /api/stages` | `StageRequest` | `201` `StageResponse` | `400`, `404`, `409` |
| `PUT /api/stages/{id}` | `StageRequest` | `200` `StageResponse` | `400`, `404`, `409` |
| `DELETE /api/stages/{id}` | Vide | `204` vide | `400`, `404`, `409` |

| Champ de `StageRequest` | Type | Contraintes |
| --- | --- | --- |
| `sujet` | Chaîne | Obligatoire, non blanche, 255 caractères au maximum. |
| `dateDebut`, `dateFin` | Dates ISO | Obligatoires. `dateFin` est égale ou postérieure à `dateDebut`. |
| `etudiantId`, `enseignantId`, `entrepriseId` | Entiers | Obligatoires et associés à des fiches existantes. |

`StageResponse` contient `id` (entier généré), `sujet`, `dateDebut`, `dateFin` et trois objets toujours présents, assemblés à partir des affectations enregistrées. `etudiant` (`EtudiantAffecte`) contient `id` (entier), `matricule`, `nom` et `prenom` (chaînes). `enseignant` (`EnseignantAffecte`) contient `id` (entier), `nom` et `prenom` (chaînes). `entreprise` (`EntrepriseAffectee`) contient `id` (entier) et `nom` (chaîne). Ces chaînes reprennent les champs des fiches correspondantes.

Une fiche référencée introuvable lors de la résolution des affectations produit un `404`. Une fiche supprimée entre la recherche et l’enregistrement peut produire un `409`. Le serveur refuse la suppression du stage et le changement d’étudiant avec un `409` dès qu’une étape, une réunion, une observation ou un livrable existe. Les autres modifications, dont le changement d’enseignant, restent permises selon les règles habituelles si l’étudiant reste le même. L’identifiant du stage et ses éléments de suivi sont conservés lors d’une modification autorisée.

Exemple de requête

```json
{"sujet":"Suivi des stocks","dateDebut":"2027-02-01","dateFin":"2027-05-31","etudiantId":12,"enseignantId":7,"entrepriseId":4}
```

Exemple de réponse

```json
{
  "id": 42,
  "sujet": "Suivi des stocks",
  "dateDebut": "2027-02-01",
  "dateFin": "2027-05-31",
  "etudiant": {"id":12,"matricule":"001234","nom":"Diallo","prenom":"Amina"},
  "enseignant": {"id":7,"nom":"Salah","prenom":"Alex"},
  "entreprise": {"id":4,"nom":"Atelier Horizon"}
}
```

### Statistiques

| Méthode et route | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- |
| `GET /api/statistiques` | Vide | `200` `StatistiquesResponse` | — |

`StatistiquesResponse` contient huit entiers `Long` toujours présents. Le serveur compte les enregistrements dans les mêmes repositories que le tableau de bord Thymeleaf. Chaque valeur peut être zéro.

```json
{"etudiants":12,"enseignants":4,"entreprises":5,"stages":8,"reunions":6,"observations":9,"etapes":24,"livrables":7}
```

## Portails et suivi pédagogique

Pour un `ENSEIGNANT` ou un `ETUDIANT`, l’accès au suivi exige un compte actif lié à la personne affectée. Un stage inaccessible à ce titre produit un `403`, y compris lorsqu’il est absent. Pour un appel d’administration, l’absence d’un stage ou d’un élément requis produit un `404`.

### Portails

| Méthode et route | Rôle | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- | --- |
| `GET /api/enseignant/stages` | `ENSEIGNANT` | Vide | `200` `StageResponse[]`, par identifiant croissant | — |
| `GET /api/enseignant/stages/{stageId}` | `ENSEIGNANT` | Vide | `200` `StageResponse` | `400` |
| `GET /api/etudiant/stages` | `ETUDIANT` | Vide | `200` `StageResponse[]`, par date de début décroissante | — |
| `GET /api/etudiant/stages/{stageId}` | `ETUDIANT` | Vide | `200` `StageResponse` | `400` |

Les listes contiennent uniquement les stages de l’utilisateur connecté. Le détail de stage utilise le même DTO que le CRUD administratif. Les éléments de suivi sont disponibles sur les routes ci-dessous.

### Étapes, déclaration d’avancement et validation

| Méthode et route | Rôle | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- | --- |
| `GET /api/stages/{stageId}/etapes` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Vide | `200` `EtapeStageResponse[]`, par ordre croissant | `400`, `404` |
| `GET /api/stages/{stageId}/etapes/{id}` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Vide | `200` `EtapeStageResponse` | `400`, `404` |
| `POST /api/stages/{stageId}/etapes` | `ADMIN` | `EtapeStageRequest` | `201` `EtapeStageResponse` | `400`, `404` |
| `PUT /api/stages/{stageId}/etapes/{id}` | `ADMIN` | `EtapeStageRequest` | `200` `EtapeStageResponse` | `400`, `404` |
| `DELETE /api/stages/{stageId}/etapes/{id}` | `ADMIN` | Vide | `204` vide | `400`, `404` |
| `POST /api/etudiant/stages/{stageId}/etapes/{id}/declarer` | `ETUDIANT` | `AvancementRequest` | `200` `EtapeStageResponse` | `400`, `409` |
| `POST /api/enseignant/stages/{stageId}/etapes/{id}/valider` | `ENSEIGNANT` | Vide | `200` `EtapeStageResponse` | `400`, `409` |

`EtapeStageRequest` contient `titre` (chaîne obligatoire non blanche, 255 caractères au maximum), `description` (chaîne facultative, 2 000 caractères au maximum) et `ordre` (entier obligatoire strictement positif). L’ordre est unique dans le stage. Une collision d’ordre retourne `400`. `AvancementRequest` contient `commentaire`, une chaîne obligatoire non blanche de 2 000 caractères au maximum. La définition REST d’une étape accepte uniquement `titre`, `description` et `ordre` comme champs modifiables.

`EtapeStageResponse` reprend les trois champs de définition et ajoute `id` (entier généré), `statut` (chaîne obligatoire, `A_FAIRE`, `EN_COURS` ou `VALIDEE`), `commentaireAvancement` (chaîne facultative de 2 000 caractères au maximum) et `dateValidation` (date ISO, nullable). Le serveur initialise le statut à `A_FAIRE`. Une déclaration sur une étape `A_FAIRE` ou `EN_COURS` enregistre le commentaire et passe le statut à `EN_COURS`. L’enseignant peut valider une étape `EN_COURS` qui contient une déclaration. Le serveur passe alors le statut à `VALIDEE` et renseigne la date du jour. Un état incompatible produit un `409`. Pour la déclaration et la validation, un identifiant d’étape absent ou rattaché à un autre stage produit un `403`. Le `GET` de détail du suivi renvoie `404` dans ce cas, après le contrôle d’accès au stage.

```json
{"titre":"Préparer le prototype","description":"Réaliser une première maquette","ordre":1}
```

```json
{"commentaire":"La maquette est prête pour la revue."}
```

```json
{"id":3,"titre":"Préparer le prototype","description":"Réaliser une première maquette","ordre":1,"statut":"VALIDEE","commentaireAvancement":"La maquette est prête pour la revue.","dateValidation":"2027-03-03"}
```

### Réunions

| Méthode et route | Rôle | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- | --- |
| `GET /api/stages/{stageId}/reunions` | `ADMIN`, `ENSEIGNANT` | Vide | `200` `ReunionResponse[]`, par date de réunion décroissante | `400`, `404` pour `ADMIN` si le stage est absent |
| `GET /api/stages/{stageId}/reunions/{id}` | `ADMIN`, `ENSEIGNANT` | Vide | `200` `ReunionResponse` | `400`, `404` pour `ADMIN` si la réunion est absente de ce stage |
| `POST /api/stages/{stageId}/reunions` | `ADMIN`, `ENSEIGNANT` | `ReunionRequest` | `201` `ReunionResponse` | `400`, `404` pour `ADMIN` si le stage est absent |
| `PUT /api/stages/{stageId}/reunions/{id}` | `ADMIN`, `ENSEIGNANT` | `ReunionRequest` | `200` `ReunionResponse` | `400`, `404` pour `ADMIN` |
| `DELETE /api/stages/{stageId}/reunions/{id}` | `ADMIN`, `ENSEIGNANT` | Vide | `204` vide | `400`, `404` pour `ADMIN` |

`ReunionRequest` contient `sujet` (chaîne obligatoire non blanche, 255 caractères au maximum), `dateReunion` (date et heure locales obligatoires, fournies par le client) et `compteRendu` (chaîne facultative, 2 000 caractères au maximum). `ReunionResponse` reprend ces champs et un `id` entier généré. Pour l’enseignant, une réunion absente ou rattachée à un autre stage donne `403`, même si l’enseignant est affecté au stage de l’URL.

```json
{"sujet":"Revue du prototype","dateReunion":"2027-03-03T10:30:00","compteRendu":"Les écrans principaux sont prêts."}
```

### Observations et recommandations

| Méthode et route | Rôle | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- | --- |
| `GET /api/stages/{stageId}/observations` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Vide | `200` `ObservationResponse[]`, par date d’observation décroissante | `400`, `404` |
| `GET /api/stages/{stageId}/observations/{id}` | `ADMIN`, `ENSEIGNANT`, `ETUDIANT` | Vide | `200` `ObservationResponse` | `400`, `404` |
| `POST /api/stages/{stageId}/observations` | `ADMIN`, `ENSEIGNANT` | `ObservationRequest` | `201` `ObservationResponse` | `400`, `404` |
| `PUT /api/stages/{stageId}/observations/{id}` | `ADMIN` | `ObservationRequest` | `200` `ObservationResponse` | `400`, `404` |
| `DELETE /api/stages/{stageId}/observations/{id}` | `ADMIN` | Vide | `204` vide | `400`, `404` |

`ObservationRequest` contient `contenu` (chaîne obligatoire non blanche, 2 000 caractères au maximum), `recommandation` (chaîne facultative, 2 000 caractères au maximum) et `dateObservation` (date et heure locales obligatoires, fournies par le client). `ObservationResponse` reprend ces champs et un `id` entier généré. Une observation absente du stage dans l’URL produit un `404` si l’accès au stage a été accordé. La recommandation est un champ de l’observation.

```json
{"contenu":"Le scénario principal a été présenté.","recommandation":"Documenter les cas limites.","dateObservation":"2027-03-03T11:15:00"}
```

### Livrables

| Méthode et route | Rôle | Corps | Succès et réponse | Autres statuts propres à l’opération |
| --- | --- | --- | --- | --- |
| `GET /api/stages/{stageId}/livrables` | `ADMIN`, `ETUDIANT` | Vide | `200` `LivrableResponse[]`, par date de dépôt décroissante | `400`, `404` |
| `GET /api/stages/{stageId}/livrables/{id}` | `ADMIN`, `ETUDIANT` | Vide | `200` `LivrableResponse` | `400`, `404` |
| `POST /api/stages/{stageId}/livrables` | `ADMIN` | `LivrableRequest` | `201` `LivrableResponse` | `400`, `404` |
| `PUT /api/stages/{stageId}/livrables/{id}` | `ADMIN` | `LivrableRequest` | `200` `LivrableResponse` | `400`, `404` |
| `DELETE /api/stages/{stageId}/livrables/{id}` | `ADMIN` | Vide | `204` vide | `400`, `404` |
| `POST /api/etudiant/stages/{stageId}/livrables` | `ETUDIANT` | `LivrableRequest` | `201` `LivrableResponse` | `400` |

`LivrableRequest` contient `titre` (chaîne obligatoire non blanche, 255 caractères au maximum), `description` (chaîne de 2 000 caractères au maximum) et `lien` (chaîne de 1 000 caractères au maximum). Au moins l’un des champs `description` et `lien` doit être renseigné. Un lien renseigné doit être une URL HTTP ou HTTPS valide avec un nom d’hôte. Le dépôt enregistre ces métadonnées en JSON. `LivrableResponse` reprend ces champs et ajoute `id` (entier généré) et `dateDepot` (date et heure locales générées par le serveur lors du dépôt et conservées lors d’une modification). Le serveur retire les espaces autour d’un lien et met son schéma en minuscules. Un lien vide est enregistré à `null`. Pour les deux créations, `Location` pointe vers `/api/stages/{stageId}/livrables/{id}`.

```json
{"titre":"Rapport intermédiaire","description":"Version pour relecture","lien":"https://example.test/rapport"}
```

Le serveur ajoute l’identifiant et la date de dépôt à la réponse de création.

```json
{"id":9,"titre":"Rapport intermédiaire","description":"Version pour relecture","lien":"https://example.test/rapport","dateDepot":"2027-03-03T12:00:00"}
```

### Visibilité après une réaffectation

Le serveur vérifie l’absence de suivi et change l’affectation dans la même transaction, sous le verrou utilisé par les écritures de suivi. Après un changement autorisé, l’ancien étudiant perd l’accès et le nouvel étudiant accède au stage, qui est encore sans suivi au moment du changement. Un refus conserve l’affectation et le suivi existants. La même règle s’applique via REST et dans l’interface Thymeleaf. Les réunions sont réservées à l’administration et à l’enseignant affecté.

La base conserve seulement l’affectation actuelle. L’absence d’un historique d’affectation empêche de vérifier rétrospectivement la visibilité du suivi lors d’anciens changements.

## Erreurs

Les erreurs traitées par les contrôleurs REST et les refus de sécurité sur `/api` utilisent `ApiError`. Les quatre champs sont toujours présents dans ce format. `status` est un entier, `error` est le libellé HTTP en anglais, `message` est un texte lisible en français et `timestamp` est une date-heure locale produite par le serveur. Les libellés et la date sont calculés côté serveur.

```json
{"status":403,"error":"Forbidden","message":"Accès interdit.","timestamp":"2027-03-03T11:15:00"}
```

| Statut | Comportement |
| --- | --- |
| `200 OK` | Lecture ou modification réussie avec un corps JSON pour les opérations API correspondantes. |
| `201 Created` | Création réussie avec le DTO créé et le chemin de la ressource dans `Location`. |
| `204 No Content` | Suppression réussie avec un corps vide. |
| `400 Bad Request` | Corps JSON illisible, valeur de chemin non convertible, validation du DTO ou règle métier de saisie. La validation du DTO renvoie uniquement la première erreur de champ dans `message`, sous la forme `champ : message`. |
| `401 Unauthorized` | Authentification requise. Une lecture protégée sans session reçoit `Authentification requise.` |
| `403 Forbidden` | Rôle insuffisant, stage inaccessible, refus de propriété, ou jeton CSRF absent ou invalide. Sur `/api`, le message commun est `Accès interdit.` Une mutation anonyme dépourvue de CSRF peut recevoir `403` avant le contrôle de session. |
| `404 Not Found` | Ressource introuvable pour une opération autorisée, selon les règles de la route. |
| `409 Conflict` | Doublon signalé par le service, changement d’étudiant sur un stage déjà suivi, modification incompatible avec l’état d’une étape, suppression bloquée ou conflit d’intégrité explicitement traduit par un service. |

Une URL non mappée, une méthode non prise en charge ou une exception technique hors des cas gérés peut produire un autre format d’erreur. Le client doit traiter le statut HTTP, lire `message` si le serveur fournit du JSON, puis afficher un message de secours si nécessaire. Pour une mutation refusée avec `403`, `/api/me` permet de vérifier si la session a expiré ou si le rôle ne convient pas. Le code `403` seul ne permet pas d’identifier un refus CSRF.
