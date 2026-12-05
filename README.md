# spring-boot-gestion-stages
Mini-projet Spring Boot - Gestion des stages et suivi des étudiants - IIT 2026/2027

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
Le bootstrap explicite utilise les trois secrets `APP_*_PASSWORD` pour initialiser les comptes.

L'`ETUDIANT` accède à `/mon-stage` pour consulter ses stages, étapes et livrables. Il peut aussi
enregistrer un livrable sous forme de métadonnées avec une description ou un lien HTTP(S) optionnel;
aucun fichier n'est téléversé. Son identité et ses stages sont résolus côté serveur depuis son compte
authentifié, et le détail vérifie l'appartenance du stage avant de charger ses étapes et livrables.
