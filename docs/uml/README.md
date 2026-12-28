# Conception UML de la gestion des stages

Ces diagrammes décrivent l’application de gestion des stages et du suivi des étudiants, réalisée par Ibrahim Ayedi et Noor Ksaier à l’Institut International de Technologie (2026–2027). Les vues suivent la version StageFlow et ses règles de suivi pédagogique.

Les fichiers `sources/` sont éditables. Les rendus `svg/` sont recommandés pour le rapport et l’impression. Les fichiers `png/` sont générés en haute définition avec le paramètre PlantUML `dpi 300`. La taille du texte à l’impression dépend des dimensions choisies dans le rapport.

## Inventaire du code avant la gestion automatique des comptes

Ces vues décrivent le suivi pédagogique et la navigation. Pour les ajouts ultérieurs (CompteService, contrôleurs, formulaires et composants de gestion des comptes), consulter le [rapport technique](../RAPPORT_COMPTES_STAGEFLOW.md).

| Ensemble | Décompte |
| --- | --- |
| Domaine | 9 entités JPA et 2 énumérations, dont `EtapeStage.StatutEtape` |
| Persistance | 9 interfaces spécialisant `JpaRepository<Entité, Long>` |
| Services | 13 classes, réparties entre 6 services administratifs, statistiques ou de sécurité et 7 services de suivi ou de portail |
| SSR | 13 contrôleurs MVC, 1 composant de présentation (`SuiviStageMvc`), 1 `@ControllerAdvice` (`CsrNavigationAdvice`) et 8 formulaires |
| REST | 11 contrôleurs et 51 couples méthode HTTP / chemin explicites, y compris les deux chemins de l’opération CSRF |
| DTO | 18 records de premier niveau dans `dto`, 3 records imbriqués dans `StageResponse` et 2 records imbriqués dans leurs contrôleurs (`CsrfResponse`, `SessionResponse`). `ApiError` est déclaré dans `GlobalExceptionHandler` ; `EtapeStageDonnees` et `LivrableDonnees` sont déclarés dans leurs services respectifs. |
| Configuration et exceptions | 5 classes dans `config` et 4 dans `exception`, dont `GlobalExceptionHandler` |
| React | 30 modules représentés dans la vue 07c (17 composants JSX, 2 hooks, 3 utilitaires, 8 modules HTTP et de configuration) |
| Déploiement | 3 services Compose, `frontend`, `backend` et `db` |

## Diagrammes et commentaires

### 01 — Cas d’utilisation

[Source PlantUML](sources/01-cas-utilisation.puml) · [SVG](svg/01-cas-utilisation.svg) · [PNG](png/01-cas-utilisation.png)

**Objectif.** Présenter les fonctions accessibles à chaque rôle. L’administrateur gère les référentiels, les affectations et le suivi. L’enseignant accède à ses stages, à leurs réunions et observations, et valide les étapes déclarées. L’étudiant consulte ses stages, déclare son avancement et dépose les informations ou liens de ses livrables.

**Choix de représentation.** Les cas sont regroupés par rôle. La connexion par formulaire et la session constituent un accès commun. Les contrôles d’affectation précisent quels stages un enseignant ou un étudiant peut consulter.

### 02 — Paquetages et dépendances

[Source PlantUML](sources/02-paquetages.puml) · [SVG](svg/02-paquetages.svg) · [PNG](png/02-paquetages.png)

**Objectif.** Montrer les dépendances entre les neuf paquetages Java représentés et les deux interfaces. Les contrôleurs MVC préparent les pages Thymeleaf. React appelle l’API REST et partage la même logique métier et la même persistance que le SSR.

**Choix de représentation.** Les flèches Java suivent les imports. La couche métier (`service`) et les DTO (`dto`) sont découplés des formulaires MVC (`controller.mvc.form`) via des records de commande (`EtapeStageDonnees`, `LivrableDonnees`). Les liens de rendu Thymeleaf et d’appel HTTP sont annotés.

### 03 — Classes métier

[Source PlantUML](sources/03-classes-metier.puml) · [SVG](svg/03-classes-metier.svg) · [PNG](png/03-classes-metier.png)

**Objectif.** Décrire les neuf entités et les types de leurs attributs. Le matricule d’un étudiant est une chaîne unique. Les courriels des étudiants et des enseignants sont uniques dans leurs tables respectives, comme le nom d’utilisateur dans `utilisateurs`. Un stage porte ses dates et ses affectations. Le service crée chaque étape à `A_FAIRE`. La déclaration de l’étudiant entraîne le passage à `EN_COURS`, puis la validation de l’encadrant affecté entraîne le passage à `VALIDEE`. Le formulaire administratif ne contient que le titre, la description et l’ordre.

**Choix de représentation.** Une flèche pleine indique le sens navigable de chaque association JPA. Les sept relations `ManyToOne` exigent une cible et permettent que celle-ci soit référencée par zéro à plusieurs sources. Les deux relations `OneToOne` de `Utilisateur` utilisent chacune une clé étrangère facultative et unique, d’où la multiplicité `0..1` aux deux extrémités. Le symbole d’imbrication de `StatutEtape` indique sa déclaration dans `EtapeStage`.

### 04 — Classes de persistance

[Source PlantUML](sources/04-classes-persistance.puml) · [SVG](svg/04-classes-persistance.svg) · [PNG](png/04-classes-persistance.png)

**Objectif.** Présenter les neuf repositories, leurs entités et les recherches spécifiques pour les listes, l’affectation et le suivi d’un stage.

**Choix de représentation.** L’héritage vers `JpaRepository` signale les opérations fournies par Spring Data sans les répéter. Les méthodes propres à `StageRepository` illustrent deux besoins, le chargement des affectations par `@EntityGraph` sur certaines lectures et le verrou pessimiste sur les lectures qui préparent des écritures liées au stage.

### 05 — Services administratifs, statistiques et authentification

[Source PlantUML](sources/05-classes-services.puml) · [SVG](svg/05-classes-services.svg) · [PNG](png/05-classes-services.png)

**Objectif.** Montrer les quatre services de gestion des référentiels et stages, les statistiques et la résolution des comptes Spring Security. `DashboardService` agrège huit repositories. `DatabaseUserDetailsService` charge les comptes depuis `UtilisateurRepository`.

**Choix de représentation.** Les méthodes et dépendances visibles permettent de suivre les contrôles de cohérence. `StageService` vérifie l’existence d’éléments de suivi sous verrou avant une suppression ou un changement d’étudiant.

### 05b — Services de suivi et portails

[Source PlantUML](sources/05b-classes-services-suivi.puml) · [SVG](svg/05b-classes-services-suivi.svg) · [PNG](png/05b-classes-services-suivi.png)

**Objectif.** Montrer comment les sept services résolvent les identités, vérifient la propriété des stages et traitent les étapes, réunions, observations et livrables.

**Choix de représentation.** La vue complète le diagramme 05 en se concentrant sur le suivi pédagogique. `SuiviStageService` regroupe contrôle d’accès et lectures dans des transactions `REPEATABLE_READ`. Le record `EspaceEtudiantService.SuiviStage` rassemble les informations présentées à l’étudiant.

### 06 — Contrôleurs MVC communs et administratifs

[Source PlantUML](sources/06-classes-ssr.puml) · [SVG](svg/06-classes-ssr.svg) · [PNG](png/06-classes-ssr.png)

**Objectif.** Présenter les sept contrôleurs de l’accueil, de la connexion, du tableau de bord et des écrans administratifs, ainsi que leurs quatre formulaires et les vues HTML correspondantes.

**Choix de représentation.** Les templates sont des artefacts. Les contrôleurs de formulaire exploitent les erreurs de liaison et de validation avant de choisir la vue ou de rediriger après une écriture réussie. `StageMvcController` charge les trois référentiels qui alimentent le formulaire d’affectation.

### 06b — Contrôleurs MVC du suivi et des portails

[Source PlantUML](sources/06b-classes-ssr-suivi-portails.puml) · [SVG](svg/06b-classes-ssr-suivi-portails.svg) · [PNG](png/06b-classes-ssr-suivi-portails.png)

**Objectif.** Présenter les six contrôleurs de suivi et de portail et les quatre autres formulaires. Après les contrôles d’accès, `SuiviStageMvc` prépare le stage et la navigation pour les vues. Les pages du suivi sont reliées à leurs services, dont les services de résolution de l’enseignant et de l’étudiant.

**Choix de représentation.** La séparation d’avec la vue 06 met en évidence les liens entre formulaires, contrôles d’affectation et vues propres à chaque espace. Les liens « rend » indiquent les familles de templates servies par chaque contrôleur.

### 07 — Contrôleurs REST d’administration et erreurs

[Source PlantUML](sources/07-classes-rest.puml) · [SVG](svg/07-classes-rest.svg) · [PNG](png/07-classes-rest.png)

**Objectif.** Documenter les six contrôleurs qui exposent les ressources administratives, les statistiques et le jeton CSRF, ainsi que les objets échangés et le format JSON des erreurs. Cette vue représente 23 opérations, dont les deux chemins de lecture du jeton.

**Choix de représentation.** Les DTO immuables matérialisent le contrat HTTP. Les records imbriqués dans `StageResponse` représentent les affectations retournées. `GlobalExceptionHandler` traduit notamment les erreurs de validation et les conflits en réponses JSON. Spring Security traite les refus issus de sa chaîne de filtres.

### 07b — Contrôleurs REST des portails et du suivi

[Source PlantUML](sources/07b-classes-rest-suivi-portails.puml) · [SVG](svg/07b-classes-rest-suivi-portails.svg) · [PNG](png/07b-classes-rest-suivi-portails.png)

**Objectif.** Décrire les cinq contrôleurs et leurs 28 opérations, dont `GET /api/me`, les lectures propres à chaque portail, la déclaration et la validation des étapes et les opérations destinées au suivi.

**Choix de représentation.** Les dépendances rendent visibles les vérifications de propriété déléguées aux services. Les contrôleurs réutilisent `StageResponse` pour les listes et le détail d’un stage. `SessionResponse` expose le nom et le rôle courants.

### 07c — Composants de l’interface React

[Source PlantUML](sources/07c-composants-csr-react.puml) · [SVG](svg/07c-composants-csr-react.svg) · [PNG](png/07c-composants-csr-react.png)

**Objectif.** Décrire l’interface React servie sous `/admin/`, depuis `App.jsx` et le contrôle de session jusqu’au tableau de bord et aux quatre écrans de gestion.

**Choix de représentation.** La vue distingue les composants JSX, les hooks, la configuration et les services HTTP. Les formulaires réutilisent `ModalDialog.jsx`. Les utilitaires `focus.js`, `formatters.js` et `preferences.js` gèrent respectivement le focus, le formatage et la synchronisation des préférences d’affichage. `apiClient.js` met en commun les requêtes de même origine, la récupération du jeton pour les mutations et le traitement des réponses de sécurité. Les interfaces côté serveur représentent des points d’entrée HTTP. `POST /logout` relève de Spring Security.

### 08 — Séquence SSR de consultation des stages affectés

[Source PlantUML](sources/08-sequence-ssr.puml) · [SVG](svg/08-sequence-ssr.svg) · [PNG](png/08-sequence-ssr.png)

**Objectif.** Suivre `GET /mes-stages`. Spring Security contrôle la session et le rôle. `MesStagesMvcController` transmet le nom authentifié à `MesStagesService`, qui retrouve le compte, vérifie son lien avec une fiche enseignant et demande à `StageRepository` ses stages triés par identifiant.

**Choix de représentation.** Le parcours montre à quel moment se produisent la redirection vers `/login` et le refus HTTP 403. Les lectures PostgreSQL sont décrites par leur intention. Spring MVC transmet à Thymeleaf le nom logique `mes-stages/index` et le modèle contenant les stages et le nom d’utilisateur.

### 09 — Séquence CSR de création d’un stage

[Source PlantUML](sources/09-sequence-csr.puml) · [SVG](svg/09-sequence-csr.svg) · [PNG](png/09-sequence-csr.png)

**Objectif.** Suivre un administrateur qui accède à React, ouvre le formulaire et crée un stage. La vérification par `GET /api/me` précède les trois lectures d’affectations en parallèle. Après validation locale, le client récupère le jeton via `GET /api/session/csrf`. `POST /api/stages` transmet le cookie, le jeton et le DTO. Spring Security contrôle l’accès. `StageService` valide les données, résout les trois références et appelle `saveAndFlush`. Le HTTP 201 contient un en-tête `Location` et un `StageResponse`. React ferme le formulaire et recharge `GET /api/stages`.

**Choix de représentation.** Les fragments d’interruption placent chaque erreur là où elle peut se produire. Le rejet local précède toute mutation. Une requête reçue peut donner lieu à un 401 ou un 403 au niveau sécurité, à un 400 lors de la lecture ou de la validation des données, à un 404 pour une affectation introuvable ou à un 409 si une affectation est supprimée entre la lecture et l’insertion. Après un 403 d’une mutation, le client peut relire la session pour déterminer l’état de l’interface. La demande de création est envoyée une seule fois.

### 10 — Déploiement Docker Compose

[Source PlantUML](sources/10-deploiement.puml) · [SVG](svg/10-deploiement.svg) · [PNG](png/10-deploiement.png)

**Objectif.** Montrer les trois services d’un déploiement local. Nginx sert les fichiers React et relaie les requêtes SSR et REST vers le backend Spring Boot sous Java 17. PostgreSQL 17 conserve les données dans un volume nommé.

**Choix de représentation.** Le réseau `gestion-stages_stages` relie les conteneurs. Seul Nginx est publié, sur `127.0.0.1:8080` par défaut. Les ports `8081` du backend et `5432` de PostgreSQL restent internes. Compose monte les secrets de chaque service en lecture seule sous `/run/secrets/`. Le backend les lit par `configtree:` et le conteneur PostgreSQL s’en sert pour initialiser les rôles. Les trois services forment un déploiement d’une application Spring Boot unique.

## Régénérer les diagrammes

Depuis la racine du dépôt, ouvrir un terminal Bash disposant du moteur Docker Linux. Sous Windows, utiliser le terminal Ubuntu WSL2 avec Docker actif. L’image officielle utilisée est PlantUML **1.2026.9**, avec Graphviz **14.0.1**. La génération a été vérifiée sur Linux amd64 avec le digest fixé ci-dessous. [Image officielle PlantUML](https://github.com/plantuml/plantuml/pkgs/container/plantuml) · [Options de la ligne de commande](https://plantuml.com/command-line)

```bash
set -eu
image='ghcr.io/plantuml/plantuml:1.2026.9@sha256:9b5071ab56a4192aac458ab4b0d42261c22c8109695894ae5be6013c3be6cac1'
uml_dir="$(pwd)/docs/uml"

docker version --format '{{.Server.Version}}'
docker pull "$image"
docker run --rm --pull never --network none "$image" --version
docker run --rm --pull never --network none --entrypoint dot "$image" -V
docker run --rm --pull never --network none "$image" --check-graphviz

mkdir -p "$uml_dir/svg" "$uml_dir/png"
run=(docker run --rm --pull never --network none
    --user "$(id -u):$(id -g)" --cpus 2
    -e JAVA_TOOL_OPTIONS=-XX:ActiveProcessorCount=2 -e PLANTUML_LIMIT_SIZE=12000
    --mount "type=bind,src=$uml_dir/sources,dst=/sources,readonly")

"${run[@]}" "$image" --check-syntax '/sources/*.puml'
for format in svg png; do
    "${run[@]}" --mount "type=bind,src=$uml_dir/$format,dst=/output" "$image" \
        --check-before-run --no-error-image --format "$format" \
        --output-dir /output '/sources/*.puml'
done
```

Le téléchargement de l’image est la seule étape qui utilise le réseau. Chaque conteneur de génération est temporaire et reçoit seulement les sources en lecture seule et le dossier de sortie du format demandé. Sur l’image testée, `dot -V` signale un avertissement sur le plugin GD. Le test de Graphviz et la génération des deux formats aboutissent avec cette image.

Pour le rapport, choisir le SVG et contrôler la taille du texte à l’échelle d’impression. Les vues 03 et 08 bénéficient du paysage. Les diagrammes de classes les plus détaillés et la séquence CSR peuvent être consultés par zones agrandies dans une annexe numérique ou présentés par extraits agrandis avec un renvoi au SVG complet.
