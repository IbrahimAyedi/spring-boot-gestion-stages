# spring-boot-gestion-stages
Mini-projet Spring Boot - Gestion des stages et suivi des étudiants - IIT 2026/2027

Voir le [rapport technique des comptes](docs/RAPPORT_COMPTES_STAGEFLOW.md) et le [contrat REST](docs/API_REST.md).

## Développement local et tests PostgreSQL

Utilisez le JDK 21 et `mvnw.cmd` sous Windows. Le POM conserve une cible Java 17.
Les commandes de cette section utilisent PostgreSQL sur `127.0.0.1:5432` et des bases dédiées,
à préparer au préalable avec les rôles correspondants.

| Usage | Profil | Base | Rôle PostgreSQL | Variable du mot de passe |
|---|---|---|---|---|
| Développement | `local` | `gestion_stages_dev` | `gestion_stages_dev_app` | `GESTION_STAGES_DEV_DB_PASSWORD` |
| Tests avec PostgreSQL | `test`, activé par le test de contexte | `gestion_stages_test` | `gestion_stages_test_app` | `GESTION_STAGES_TEST_DB_PASSWORD` |

Dans le terminal du projet, ajoutez le JDK 21 au début du `PATH` de la session après avoir
pointé `JAVA_HOME` vers ce JDK. Pour saisir les mots de passe nécessaires dans ce même terminal
sans les écrire dans un fichier ni dans l'historique PowerShell, utilisez cette fonction.

```powershell
$env:Path = "$(Join-Path $env:JAVA_HOME 'bin');$env:Path"
function Saisir-Secret([string]$Nom) {
    $secret = Read-Host $Nom -AsSecureString
    $adresse = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    try {
        [Environment]::SetEnvironmentVariable(
            $Nom, [Runtime.InteropServices.Marshal]::PtrToStringBSTR($adresse), 'Process'
        )
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($adresse)
        $secret.Dispose()
    }
}
```

Pour les tests unitaires et MVC seuls, utilisez `.\mvnw.cmd '-Dtest=*Test,!*PostgresTest' test`.
Ce filtre exclut les trois classes `*PostgresTest` et la classe `GestionStagesApplicationTests`.
Pour la suite complète, exécutez `Saisir-Secret GESTION_STAGES_TEST_DB_PASSWORD` puis
`.\mvnw.cmd clean test`. Le test de contexte contrôle la base, le rôle et l'absence d'objets
utilisateur avant l'ouverture de JPA. Il verrouille la base de test pendant le contexte.
Hibernate crée le schéma pour ce test et le retire à la fermeture. Si le test s'interrompt
et laisse des objets, le prochain lancement s'arrête avant toute suppression.
Les variables génériques de datasource ne choisissent pas la destination de ce test.

Pour le développement, exécutez `Saisir-Secret GESTION_STAGES_DEV_DB_PASSWORD`, puis
`.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'`. Le profil contrôle la connexion
avant l'initialisation JPA et écoute sur `127.0.0.1:8081`. La procédure Windows ci-dessous
continue d'utiliser la configuration historique lorsqu'elle est lancée sans ce profil.

Pour amorcer la démonstration locale, saisissez aussi les trois secrets suivants, un par rôle.

```powershell
Saisir-Secret GESTION_STAGES_DEMO_ADMIN_PASSWORD
Saisir-Secret GESTION_STAGES_DEMO_ENSEIGNANT_PASSWORD
Saisir-Secret GESTION_STAGES_DEMO_ETUDIANT_PASSWORD
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local' '-Dspring-boot.run.arguments=--app.demo.enabled=true'
```

Le jeu fictif initialise une base de développement vide. Les comptes `demo-admin`,
`demo-enseignant-1`, `demo-enseignant-2`, `demo-etudiant-1` et `demo-etudiant-2` permettent
de vérifier deux affectations distinctes. Le compte `demo-etudiant-3` est lié à un profil
sans stage. L'initialisation est facultative et ignore une base contenant déjà des données.
Fermez le terminal de travail pour effacer les variables de sa session.

## Essayer StageFlow avec les trois rôles

**Docker Compose** — Pour une installation neuve, suivre [la préparation des cinq fichiers de secrets](docs/DEPLOIEMENT_DOCKER.md#fichiers-de-secrets).
Renseigner `STAGES_SECRETS_DIR` et `APP_DEMO_ENABLED=true` dans le fichier local `.env`.
Choisir un nom de projet Compose inédit et un port HTTP libre pour isoler le volume. Depuis la racine, sous Bash ou WSL, lancer par exemple sur le port 8080 libre

```bash
docker compose -p stageflow-demo config --quiet
docker compose -p stageflow-demo up -d --build --wait
docker compose -p stageflow-demo ps
```

Ouvrir `http://127.0.0.1:8080/login` en adaptant le port à `HTTP_PORT`.
Utiliser les [comptes de démonstration](docs/DEPLOIEMENT_DOCKER.md#comptes-de-démonstration) dans des sessions distinctes ou se déconnecter entre les rôles.

1. Avec `demo-admin`, ouvrir le dashboard SSR, passer à React sous `/admin/`, puis revenir à `/stages`. Créer une étape sur le stage de l’étudiant 1 avec un ordre libre. Son statut initial est `A_FAIRE`.
2. Avec `demo-etudiant-1`, ouvrir `/mon-stage` et déclarer l’avancement de cette étape. Le statut devient `EN_COURS`.
3. Avec `demo-enseignant-1`, ouvrir `/mes-stages` et valider la déclaration. Le statut devient `VALIDEE`. L’édition administrative préserve le statut, le commentaire et la date.

Le jeu de démonstration crée les fiches et leurs liens dans une transaction sur une base vide. Si des données existent, utiliser un nouveau projet Compose pour un essai propre. Ne pas supprimer le volume existant. La commande `docker compose -p stageflow-demo down` conserve le volume.

**SSR et React séparés** — Lancer Spring avec le profil `local` décrit plus haut (`app.csr.url=http://127.0.0.1:5173/`). Se connecter sur `http://127.0.0.1:8081/login`. Dans un second terminal, depuis `frontend`, exécuter `npm ci` puis `npm run dev -- --host 127.0.0.1`. Ouvrir `http://127.0.0.1:5173/` (ou utiliser le bouton « Basculer vers React CSR » depuis le dashboard ADMIN) dans le même navigateur en conservant impérativement le même nom d’hôte `127.0.0.1` (sans mélanger `localhost` et `127.0.0.1`, afin de partager `JSESSIONID` et le jeton CSRF). Le proxy Vite relaie `/api`, `/logout`, `/css` et `/images` vers `127.0.0.1:8081`. Vite DevTools est désactivé par défaut (`VITE_DEVTOOLS_ENABLED=true` pour l’activer avec son code OTP). Pour contrôler le frontend, exécuter `npm run lint` et `npm run build`. Les avertissements Vite sur les deux CSS StageFlow sont attendus car Spring les sert à l’exécution.

## Exécuter le serveur sous Windows

GestionStages écoute sur `http://localhost:8081`. La datasource utilise `localhost:5433`, la base
`gestion_stages_db` et le rôle `gestion_stages_app`. Le Planificateur de tâches lance le JAR sous le
compte Windows qui possède le coffre DPAPI. Cette tâche fonctionne indépendamment de PowerShell et
de VS Code. Avec le déclencheur standard, Windows la lance à l'ouverture de session du compte.
L'application locale est indisponible tant que l'ordinateur est éteint ou en veille.

### Première installation et déploiement

Depuis la racine du projet, dans Windows PowerShell, utilisez le compte qui exécutera la tâche.

```powershell
mvn -DskipTests package
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\windows\GestionStages.ps1 install
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\windows\GestionStages.ps1 secrets
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\windows\GestionStages.ps1 start
```

Si Maven ne retrouve pas ses dépendances, vérifiez `settings.xml` et le dépôt local configuré
pour votre environnement. Évitez d'ajouter au dépôt des chemins absolus propres à un poste.
Pour déployer un nouveau JAR, exécutez `stop`, recompilez, puis exécutez `install` et `start`.
Le script déploie une copie privée du JAR dans `%LOCALAPPDATA%\GestionStages`, à l'écart de `target`.

`secrets` demande une fois les mots de passe existants pour `DB_PASSWORD`, `APP_ADMIN_PASSWORD`,
`APP_ENSEIGNANT_PASSWORD` et `APP_ETUDIANT_PASSWORD` avec saisie masquée. Le coffre est chiffré par
DPAPI pour le compte Windows courant. Le dossier est réservé à ce compte et à `SYSTEM` par ACL.
Après une modification des identifiants, relancez `secrets`, puis `restart`. La tâche transmet les
secrets à la JVM par son environnement de processus.

### Commandes quotidiennes

```powershell
$gestion = '.\scripts\windows\GestionStages.ps1'
& $gestion start
& $gestion stop
& $gestion restart
& $gestion status
& $gestion logs
& $gestion logs -Follow
```

Ces commandes peuvent aussi être passées à `powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File`.
La tâche `GestionStages` ignore les demandes simultanées et réessaie jusqu'à dix fois à une minute
d'intervalle après un échec. L'arrêt ferme le contexte Spring et attend les requêtes en cours. Il
suspend le lancement automatique jusqu'à la prochaine commande `start` ou `restart`.
Les fichiers `application.log` et `launcher.log` se trouvent dans `%LOCALAPPDATA%\GestionStages`.

Un service Windows s'intègre au gestionnaire de services et peut se lancer avant l'ouverture de
session. Son installation nécessite une élévation, un programme compatible avec le gestionnaire
de services et un compte capable d'accéder au coffre. Le Planificateur fournit le lancement et les
relances sous le compte utilisateur avec les composants Windows existants.

Pour un lancement avant l'ouverture de session, lancez `install -AtBoot` depuis une console
administrateur du même compte Windows après avoir arrêté GestionStages. Le Planificateur demande
une fois le mot de passe Windows et exécute la tâche avec des privilèges limités. Ce mode dépend du
droit Windows d'ouverture de session en tant que tâche. Lors d'un redéploiement dans ce mode,
repassez `-AtBoot` pour conserver ce déclencheur.

### Vérifier l'installation

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\windows\Verify-GestionStages.ps1
```

La vérification utilise le coffre du compte courant et `psql` de PostgreSQL 17. Elle contrôle la
connexion à la base, les colonnes et contraintes de `utilisateurs`, les associations enseignant/stage
et étudiant/stage, le processus à l'écoute sur 8081, les pages CRUD ADMIN, et les listes et formulaires
de réunions et observations. Elle vérifie aussi le filtrage des propriétaires, l'empty state étudiant,
les refus sur les stages d'un autre propriétaire et entre les rôles, les modifications/suppressions
réservées à ADMIN avec CSRF valide, les redirections anonymes et la déconnexion.
Les POST de création ne sont pas exécutés par cette vérification live pour ne pas modifier les
données métier; leur autorisation et le CSRF sont couverts par les tests MockMvc.
Pour le test Maven du contexte Spring, la base locale doit être joignable et `DB_PASSWORD` doit
être disponible dans le processus Maven.

`pg_isready -h localhost -p 5433 -d gestion_stages_db` vérifie la disponibilité du serveur.
`psql` avec `gestion_stages_app` permet de vérifier l'authentification. `28P01` correspond à un
échec d'authentification, y compris lorsque le processus Spring reçoit une valeur incorrecte faute
de variable configurée. Hibernate peut ensuite signaler un dialecte indéterminé faute de métadonnées JDBC.
Le mode `ddl-auto=update` crée les objets manquants, dont `utilisateurs` si le rôle possède les droits
nécessaires. Les échecs DDL interrompent le démarrage et figurent dans les journaux.

### Authentification en base

Spring Security charge les comptes de `public.utilisateurs` via `DatabaseUserDetailsService`.
La connexion vérifie le hachage BCrypt et exige un compte actif. Les trois rôles peuvent accéder
au tableau de bord. Les modules de gestion sont réservés au rôle `ADMIN`.
Hors démonstration et hors profils `local` et `test`, l’option `app.bootstrap.users=true` est réservée à une installation disposant déjà des fiches métier. Ne pas la combiner avec la démo.
Avant le premier démarrage, vérifier les identifiants dans les tables `enseignants` et `etudiants` de la base cible. Fournir explicitement `APP_ENSEIGNANT_ID` et `APP_ETUDIANT_ID` ainsi que les trois secrets `APP_ADMIN_PASSWORD`, `APP_ENSEIGNANT_PASSWORD` et `APP_ETUDIANT_PASSWORD` au processus Spring.
Si la table des comptes est vide, l’amorçage vérifie les deux fiches avant d’enregistrer les comptes `admin`, `enseignant` et `etudiant`. Une fiche manquante interrompt l’opération. Une table de comptes déjà peuplée est laissée intacte. Désactiver l’option après initialisation. Toute association existante manquante doit être vérifiée individuellement par le responsable de la base.

L'`ETUDIANT` accède à `/mon-stage` pour consulter ses stages, étapes et livrables. Il peut aussi
enregistrer un livrable sous forme de métadonnées avec une description ou un lien HTTP(S) optionnel;
aucun fichier n'est téléversé. Son identité et ses stages sont résolus côté serveur depuis son compte
authentifié, et le détail vérifie l'appartenance du stage avant de charger ses étapes et livrables.
