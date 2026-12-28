# StageFlow — comptes pédagogiques et recette du 28 décembre 2026

Le scénario complet a été exécuté sous Chrome avec des données fictives isolées. Les artefacts déployés correspondent aux artefacts testés.

## 1. Diagnostic initial

Branche `develop`. Le dépôt contenait déjà des modifications et des fichiers non suivis, notamment dans les contrôleurs, la sécurité, les services, l’interface et les documents UML. Le travail a été fait sur cet état, sans réinitialisation Git, commit, fusion ni publication. La liste en section 4 distingue les fichiers touchés pendant cette intervention des autres travaux locaux.

Les contrôleurs MVC et REST ajoutaient la fiche seule. Spring Security cherchait une ligne dans `utilisateurs`. Les deux chemins d’initialisation ne créent de comptes que sur des données initiales. Ils n’interviennent pas à chaque création de fiche. Les portails utilisaient déjà les bonnes relations. Le client Vite utilise React en JavaScript et JSX. Le projet ne contient pas de chaîne TypeScript à adapter.

## 2. Problèmes identifiés

- Pas de création atomique ni de gestion de l’accès depuis les listes. L’ancienne protection contre toute suppression de compte aurait bloqué toutes les nouvelles fiches.
- Le login est limité à 100 caractères, l’adresse de fiche à 255. Certains identifiants historiques sont indépendants de l’adresse.
- Les tests PostgreSQL utilisaient un schéma recréé à chaque contexte. Le client React ne disposait pas de commande de test.
- La base de démonstration avait sept identifiants distincts après normalisation et aucune incohérence de rôle ou de lien. Ses contraintes uniques et clés étrangères étaient présentes. Aucune migration applicative nécessaire.

## 3. Fonctionnalités livrées

Un administrateur crée une fiche et son accès actif, attribue les stages, rattache un compte aux anciennes fiches, modifie explicitement le login, réinitialise le secret et active ou désactive l’accès. Les deux interfaces indiquent « Compte actif », « Compte inactif » ou « Aucun compte ». La suppression confirmée conserve la protection des stages. Aucune inscription publique, aucun compte d’entreprise. Les règles de suivi sont conservées.

## 4. Fichiers de la fonctionnalité comptes (hors travaux connexes)

- Modifié — `docs/API_REST.md`
- Créé — `docs/RAPPORT_COMPTES_STAGEFLOW.md`
- Modifié — `frontend/package.json`
- Modifié — `frontend/src/App.css`
- Créé — `frontend/src/components/Compte.jsx`
- Modifié — `frontend/src/components/ConfirmationSuppression.jsx`
- Modifié — `frontend/src/components/EnseignantsPage.jsx`
- Modifié — `frontend/src/components/EtudiantForm.jsx`
- Modifié — `frontend/src/components/EtudiantsPage.jsx`
- Modifié — `frontend/src/components/FormulaireGestion.jsx`
- Modifié — `frontend/src/components/GestionRessource.jsx`
- Créé — `frontend/src/components/Secrets.jsx`
- Modifié — `frontend/src/services/apiClient.js`
- Créé — `frontend/src/services/compteApi.js`
- Modifié — `frontend/src/services/enseignantApi.js`
- Modifié — `frontend/src/services/etudiantApi.js`
- Créé — `frontend/src/utils/acces.js`
- Créé — `frontend/test/acces.test.js`
- Créé — `scripts/test-comptes.cjs`
- Modifié — `src/main/java/tn/iit/gestionstages/config/SecurityConfig.java`
- Créé — `src/main/java/tn/iit/gestionstages/controller/mvc/CompteMvcController.java`
- Modifié — `src/main/java/tn/iit/gestionstages/controller/mvc/EnseignantMvcController.java`
- Modifié — `src/main/java/tn/iit/gestionstages/controller/mvc/EtudiantMvcController.java`
- Modifié — `src/main/java/tn/iit/gestionstages/controller/mvc/form/EnseignantForm.java`
- Modifié — `src/main/java/tn/iit/gestionstages/controller/mvc/form/EtudiantForm.java`
- Créé — `src/main/java/tn/iit/gestionstages/controller/rest/CompteRestController.java`
- Modifié — `src/main/java/tn/iit/gestionstages/controller/rest/EnseignantRestController.java`
- Modifié — `src/main/java/tn/iit/gestionstages/controller/rest/EtudiantRestController.java`
- Créé — `src/main/java/tn/iit/gestionstages/dto/CompteRequest.java`
- Modifié — `src/main/java/tn/iit/gestionstages/dto/EnseignantRequest.java`
- Modifié — `src/main/java/tn/iit/gestionstages/dto/EnseignantResponse.java`
- Modifié — `src/main/java/tn/iit/gestionstages/dto/EtudiantRequest.java`
- Modifié — `src/main/java/tn/iit/gestionstages/dto/EtudiantResponse.java`
- Modifié — `src/main/java/tn/iit/gestionstages/entity/Enseignant.java`
- Modifié — `src/main/java/tn/iit/gestionstages/entity/Etudiant.java`
- Modifié — `src/main/java/tn/iit/gestionstages/entity/Utilisateur.java`
- Modifié — `src/main/java/tn/iit/gestionstages/repository/UtilisateurRepository.java`
- Créé — `src/main/java/tn/iit/gestionstages/service/CompteService.java`
- Modifié — `src/main/java/tn/iit/gestionstages/service/DatabaseUserDetailsService.java`
- Modifié — `src/main/java/tn/iit/gestionstages/service/EnseignantService.java`
- Modifié — `src/main/java/tn/iit/gestionstages/service/EtudiantService.java`
- Modifié — `src/main/resources/static/css/stageflow-management.css`
- Modifié — `src/main/resources/static/js/stageflow-management.js`
- Créé — `src/main/resources/templates/compte.html`
- Modifié — `src/main/resources/templates/enseignants/form.html`
- Modifié — `src/main/resources/templates/enseignants/list.html`
- Modifié — `src/main/resources/templates/etudiants/form.html`
- Modifié — `src/main/resources/templates/etudiants/list.html`
- Modifié — `src/main/resources/templates/fragments/management.html`
- Modifié — `src/test/java/tn/iit/gestionstages/GestionStagesApplicationTests.java`
- Modifié — `src/test/java/tn/iit/gestionstages/LoginTomcatPostgresTest.java`
- Modifié — `src/test/java/tn/iit/gestionstages/StageRestPostgresTest.java`
- Modifié — `src/test/java/tn/iit/gestionstages/SuiviRestPostgresTest.java`
- Modifié — `src/test/java/tn/iit/gestionstages/SuiviSsrPostgresTest.java`
- Modifié — `src/test/java/tn/iit/gestionstages/config/CsrNavigationTest.java`
- Modifié — `src/test/java/tn/iit/gestionstages/config/EnseignantRestControllerTest.java`
- Modifié — `src/test/java/tn/iit/gestionstages/config/EtudiantRestControllerTest.java`
- Modifié — `src/test/java/tn/iit/gestionstages/config/PostgresTestConfiguration.java`
- Modifié — `src/test/java/tn/iit/gestionstages/config/SecurityConfigTest.java`
- Créé — `src/test/java/tn/iit/gestionstages/service/CompteServiceTest.java`

## 5. Modifications par couche

| Couche | Mise en œuvre |
| --- | --- |
| Domaine | Les fiches exposent un indicateur nullable en lecture seule via Hibernate `@Formula`. Aucun champ de mot de passe sur les fiches. Le getter du hash utilisateur est exclu de JSON. |
| Persistance | Recherche par clé de fiche, vérification du login sans distinction de casse, verrou en écriture sur la fiche existante, synchronisation explicite des écritures avec PostgreSQL. |
| Métier | `CompteService` coordonne les deux services de fiche. Leurs méthodes d’écriture sont internes au paquet. Les contrôleurs passent par le service transactionnel. La violation concurrente de contrainte unique produit un conflit. |
| Thymeleaf | Champ email unique, section d’accès, boutons œil, contraintes, erreurs, contrôle de double envoi, pages de gestion via les listes. Aucun attribut de valeur sur les champs secrets. |
| REST | Requêtes et réponses séparées, champs sensibles en écriture seule et représentation textuelle masquée. Un contrôleur commun traite les actions de compte. |
| React | Les formulaires étudiant et générique réutilisent les champs secrets. Le dialogue de compte réemploie les composants et le verrou de soumission. Les valeurs sont effacées à la lecture et ne passent pas par le stockage navigateur. Le client gère les succès sans corps. |
| Sécurité | La règle terminale ADMIN existante protège toutes les routes concernées. Session, CSRF et BCrypt sont conservés. Recherche du login exact en priorité, puis de l’email normalisé. Le registre Spring Security expire les sessions concernées après validation de la transaction. |

## 6. Relations et autorisations

`Utilisateur` possède deux relations `@OneToOne` facultatives, uniques et munies de clés étrangères. Une création ETUDIANT renseigne uniquement `etudiant_id`. ENSEIGNANT renseigne uniquement `enseignant_id`. ADMIN ne nécessite aucun de ces liens et ne peut pas être administré par ces routes. Le choix exclusif est assuré par le service. PostgreSQL conserve ses contrôles de rôle, d’unicité et de référence, sans ajout de contrainte conditionnelle.

`Stage` référence un étudiant, un enseignant et une entreprise par trois `@ManyToOne`. Les étapes, réunions, observations et livrables référencent chacun un stage. Les services des portails résolvent le compte connecté, son rôle et sa fiche, puis interrogent les stages par clé de fiche. Les identifiants de compte et de fiche peuvent différer. Plusieurs stages sont possibles. Les contrôles sont réévalués après réaffectation, y compris dans une session déjà ouverte. Un étudiant ne peut pas être remplacé après le début du suivi. Le changement d’encadrant reste possible.

## 7. Atomicité et suppression

La transaction Spring englobe l’enregistrement de la fiche, la vérification du login, la validation du secret et l’insertion du compte. Une exception métier non contrôlée annule les écritures, même déjà synchronisées par `flush`. Deux créations concurrentes sont départagées par les contraintes PostgreSQL. Une séquence peut laisser un trou en cas d’annulation.

Sur une fiche existante, la gestion verrouille la ligne et recherche le compte par la clé étrangère de la fiche. La suppression exige une confirmation pour le compte lié et contrôle le rôle et l’absence du lien opposé. Le compte et la fiche sont retirés dans la même transaction. Le refus du service de fiche en présence de stages annule aussi le retrait du compte. Les contraintes restent actives et il n’y a aucune suppression en cascade du suivi. La désactivation conserve tout le dossier.

## 8. Secret et identifiant

Les adresses sont normalisées par `trim` et conversion en minuscules avec `Locale.ROOT`, puis contrôlées par Jakarta Validation. Le secret doit être non blanc, contenir au moins 12 points de code, occuper au plus 72 octets UTF-8 et correspondre exactement à sa confirmation. Les espaces sont conservés. Le service appelle une seule fois l’encodeur BCrypt pour une création ou une réinitialisation. Une modification ordinaire ne touche jamais au hash. Le changement d’adresse suit le login uniquement si l’ancien login était identique à l’ancienne adresse. L’action « Modifier l’identifiant de connexion » change le login seul.

## 9. Contrat HTTP

Voir [le contrat détaillé](API_REST.md). Dans ce tableau, G représente `etudiants` ou `enseignants`, et id désigne une fiche.

| Routes pour chacun des deux groupes | Effet |
| --- | --- |
| GET /api/G et /api/G/{id} | Ajout de `compteActif` avec trois états |
| POST /api/G | 201, profil et compte, `motDePasse` et `confirmationMotDePasse` requis |
| PUT /api/G/{id} | 200, profil seul avec synchronisation contrôlée |
| DELETE /api/G/{id}?confirmer=true | 204, suppression contrôlée |
| POST /api/G/{id}/compte | Nouvelle opération, `creer` renvoie 201, `identifiant`, `reinitialiser`, `activer` et `desactiver` renvoient 204 |
| GET /G, /G/nouveau, /G/{id}/modifier | Listes et formulaires SSR |
| POST /G, /G/{id}/modifier, /G/{id}/supprimer | Écritures SSR avec jeton CSRF |
| GET et POST /G/{id}/compte | Nouvelle page SSR et actions de compte |

Les erreurs REST sont 400, 401, 403, 404 ou 409 selon la validation, la session, les droits, l’existence et les conflits. Les secrets restent dans les corps de requêtes.

## 10. Recette

| Exécution finale | Réussis | Échecs | Erreurs | Ignorés |
| --- | ---: | ---: | ---: | ---: |
| Maven Windows, compilation Java 17, 1 min 05 | 287 | 0 | 0 | 0 |
| Maven Ubuntu WSL, 4 min 13 | 287 | 0 | 0 | 0 |
| Node, tests du formulaire | 3 | 0 | 0 | 0 |

**290 tests distincts**, 577 exécutions sur les deux plateformes et Node. Les deux exécutions Maven couvrent la même suite. Les 77 tests PostgreSQL par exécution se répartissent entre contexte (1), connexion Tomcat (1), stages et comptes (45), suivi REST (23) et suivi SSR (7). Aucune suite disponible laissée de côté. Les builds finaux ont utilisé un JDK 21 avec compilation ciblant Java 17. L’image finale exécute Java 17. Windows a également été vérifié sur une copie temporaire des sources finales pour éviter un conflit sur le répertoire de compilation WSL.

- Première passe Maven de 280 tests avec 5 échecs et 1 erreur. Les tests attendaient l’ancien refus de suppression, omettaient les mots de passe ou visaient explicitement le schéma public. Après adaptation, 284 ont réussi puis trois contrôles supplémentaires ont porté la suite à 287.
- Écart de procédure lors du premier lancement. Les nettoyages préexistants de tests ont exécuté `TRUNCATE` uniquement dans le PostgreSQL de test isolé en mémoire. Ils ont ensuite été remplacés par le retrait des seules données fictives du schéma de test. Aucun de ces nettoyages n’a visé la démonstration. Les cinq contextes utilisent désormais `update` sur un schéma neuf par contexte, sans recréation automatique.
- `npm ci`, `npm test`, `npm run lint` et `npm run build` réussis. Vite signale deux feuilles CSS servies à l’exécution. Les deux URL ont renvoyé 200 derrière Nginx.
- Chrome piloté par Playwright Core hors dépendances applicatives. Création SSR puis lecture CSR, création CSR puis lecture SSR, connexions réelles, suivi, statistiques et changement de secret validés. Un premier contrôle additionnel utilisait un sélecteur de déconnexion SSR dans React. Le scénario corrigé a été rejoué intégralement sur une nouvelle instance. Contrôle complémentaire réussi pour la création étudiant CSR, la désactivation et la réactivation SSR, la suppression CSR puis la création enseignant SSR et son portail vide.
- Docker de test initialement bloqué par les permissions des fichiers de test. Les permissions de ces seuls fichiers ont été adaptées dans un répertoire privé. Les instances suivantes ont démarré normalement. Les conteneurs de recette ont été arrêtés. Aucun volume supprimé.
- Contrôles automatisés des conflits simultanés, du rollback, des droits, du CSRF, de la protection ADMIN, de la conservation des affectations, du refus de l’ancien mot de passe et de l’expiration de sessions. Les parcours navigateur sont comptabilisés séparément.

## 11. Conservation et livraison

La restauration de la sauvegarde dans une instance PostgreSQL 17 isolée a reproduit les empreintes des neuf tables. Les empreintes avant et après déploiement concordent également. Les affectations existantes sont conservées. Les contrôles sans session ont confirmé la disponibilité des pages publiques, la redirection des pages protégées et la réponse 401 de `/api/me`.

## 12. Déroulé de soutenance

1. Ouvrir la connexion et utiliser le compte administrateur. Depuis le tableau de bord SSR, ouvrir Étudiants puis Ajouter.
2. Saisir Ahmed Trabelsi, un matricule disponible sur six chiffres (000010 en recette), GLID et `ahmed.trabelsi@example.com`. Montrer l’œil et la confirmation. Saisir un secret unique puis enregistrer. Vérifier le message et le badge actif.
3. Basculer vers React, ouvrir Étudiants et retrouver Ahmed. Ouvrir Enseignants, ajouter Sami Ben Ali, spécialité Génie logiciel, `sami.benali@example.com`, avec un secret distinct. Revenir à la liste SSR des enseignants.
4. Créer Digital Solutions, Sfax, Tunisie, `contact@digital-solutions.example`. Ouvrir Stages puis Ajouter. Sélectionner Ahmed, Sami et cette entreprise. Saisir « Développement d'une application de gestion des commandes », du 1er décembre 2026 au 30 avril 2027.
5. Ouvrir le suivi du stage. Ajouter l’étape « Conception commandes » d’ordre 1. Se déconnecter.
6. Se connecter avec l’adresse d’Ahmed. Ouvrir Mon stage puis le détail. Déclarer « Modèle des commandes prêt » et déposer le livrable « Schéma commandes », avec description et lien. Se déconnecter.
7. Se connecter avec l’adresse de Sami. Ouvrir Mes stages, vérifier le seul stage affecté et lire l’avancement. Créer une réunion « Point de conception ». Ajouter une observation « Schéma cohérent » et une recommandation « Ajouter les tests ». Valider l’étape puis se déconnecter.
8. Revenir comme Ahmed. Montrer l’observation, la recommandation et les 100 % obtenus avec une seule étape validée. Revenir comme administrateur pour contrôler le tableau de bord.
9. Sur les données isolées, les totaux constatés sont quatre étudiants, trois enseignants, trois entreprises, trois stages, cinq étapes, trois réunions, trois observations et trois livrables. Ces chiffres sont propres à la recette.
10. Dans React, choisir Gérer le compte et réinitialiser le mot de passe. Montrer le refus de l’ancien, puis l’accès au même dossier avec le nouveau. Pour une ancienne fiche sans accès, choisir Créer un compte. Aucun nouvel étudiant ni stage n’est nécessaire.

## 13. Rejouer les tests

Préparer la base PostgreSQL dédiée aux tests selon [le guide du projet](../README.md) et fournir GESTION_STAGES_TEST_DB_PASSWORD via l’environnement. Exécuter `./mvnw clean verify` depuis la racine ou `.\mvnw.cmd clean verify` sous Windows. Dans `frontend`, exécuter successivement `npm ci`, `npm test`, `npm run lint` et `npm run build`.

Le scénario navigateur écrit des données. Préparer une instance de recette neuve avec le jeu fictif de démonstration sur `http://127.0.0.1:18473`, avec une base et des secrets distincts. Installer Chrome et rendre `playwright-core` accessible à Node.js via `NODE_PATH` depuis une installation temporaire. Injecter le secret administrateur de cette instance dans `QA_ADMIN` pour ce processus uniquement. Exécuter `node scripts/test-comptes.cjs` depuis la racine. Les mots de passe des deux profils sont générés en mémoire à chaque exécution.

## 14. Modifications conseillées pour le mémoire LaTeX

- Ajouter aux exigences fonctionnelles la création conjointe, le rattachement, la gestion du login, la réinitialisation, l’activation et la suppression contrôlée. Préciser l’exclusion des entreprises.
- Dans les cas d’utilisation, rattacher ces actions à ADMIN et inclure la création du compte dans l’ajout d’un étudiant ou enseignant.
- Dans le diagramme de classes, conserver les deux liens optionnels 0..1 et annoter leur exclusivité selon le rôle. Ajouter le service de compte, le DTO de commande et le statut dérivé. Ne pas représenter le secret en clair comme attribut persistant.
- Ajouter deux séquences. La première suit le POST, la validation, les deux insertions et l’alternative de rollback. La seconde suit la connexion, la résolution de la fiche, l’affectation, la déclaration et la validation. Illustrer la révocation après commit lors du reset.
- Décrire BCrypt, les limites caractères et octets, CSRF, sessions et permissions par affectation. Mettre à jour les tableaux REST avec les deux opérations et la confirmation de suppression.
- Remplacer les captures des créations SSR et React, listes, gestion du compte, affectation, avancement, observation et validation. Masquer toute donnée de connexion sensible.
- Rapporter les résultats de la section 10, distinguer données fictives et données conservées et préciser la méthode de sauvegarde.

## 15. Questions possibles du jury

**Pourquoi séparer compte et fiche ?** Le compte porte l’authentification. Les stages référencent la fiche, qui reste disponible même en cas de désactivation.

**Que se passe-t-il si deux administrateurs utilisent le même email ?** Le contrôle préalable facilite le message. La contrainte unique tranche le conflit concurrent et la transaction perdante est annulée.

**Un navigateur peut-il imposer ADMIN ?** Les actions de création ne lisent aucun rôle du client. Le type de fiche fixe le rôle. Les opérations sur une liaison incohérente sont refusées.

**Comment prouver que le mot de passe fonctionne ?** Les tests emploient `PasswordEncoder.matches`, puis soumettent les identifiants au véritable formulaire Spring Security. Après réinitialisation, l’ancien secret échoue et le nouveau ouvre la même fiche.

**Pourquoi ne pas comparer les adresses pour filtrer les stages ?** Une adresse peut changer, un login historique peut différer et les identifiants proviennent de tables distinctes. La clé étrangère de fiche est la référence métier.

**Pourquoi une désactivation ?** Elle révoque les sessions au prochain accès et bloque les nouvelles connexions tout en conservant les preuves pédagogiques.

## 16. Limites

Les essais authentifiés ont utilisé des comptes fictifs. Le premier script exploratoire a temporairement enregistré deux secrets fictifs en clair dans un fichier local hors dépôt. Le contenu a été neutralisé, les conteneurs correspondants sont arrêtés et le script livré génère les deux secrets en mémoire. Aucun secret réel de la démo n’a été copié dans ce fichier. Aucun mot de passe réel n’a été essayé ou réinitialisé sur la démo. Les vérifications de celle-ci portent sur les données, les artefacts, la santé et les routes publiques ou protégées sans session. Les contrôles navigateur ont porté sur Chrome de bureau. Pas de matrice exhaustive de navigateurs, écrans ou thèmes. Le registre de sessions est local au backend unique. La démo utilise HTTP sur la boucle locale.

## 17. Verdict

**GO — fonctionnalité vérifiée pour la soutenance locale.** Le parcours de création, les deux connexions, le filtrage des stages, la validation, la relecture et la réinitialisation ont été exercés. Les données de démonstration sont inchangées.
