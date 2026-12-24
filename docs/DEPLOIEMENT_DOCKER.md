# Déploiement Docker de Gestion des stages

Docker Compose lance trois services sur le réseau `gestion-stages_stages`.

| Service | Rôle | Port |
| --- | --- | --- |
| `frontend` | Nginx sert React sous `/admin/` et transmet les requêtes Thymeleaf et REST à Spring Boot. | `127.0.0.1:8080` par défaut, vers `80` dans le conteneur |
| `backend` | Spring Boot exécute le JAR sous Java 17 et se connecte à `jdbc:postgresql://db:5432/gestion_stages_docker`. | `8081` interne |
| `db` | PostgreSQL 17 utilise le volume nommé `gestion-stages_postgres-data`. | `5432` interne |

Le navigateur utilise une origine commune. La session `JSESSIONID` et les jetons CSRF Spring sont partagés entre Thymeleaf et React.

## Prérequis

Utilisez un moteur Docker local en mode conteneurs Linux, avec BuildKit et une version récente du plugin Docker Compose qui prend en charge `docker compose up --wait`. Les builds téléchargent les images de base et les dépendances Maven et npm. Préparez aussi un terminal compatible Bash, OpenSSL pour générer les mots de passe et Git pour cloner le dépôt. Java, Maven, Node.js et PostgreSQL sont fournis par les conteneurs.

Sous Windows, utilisez le terminal de la distribution WSL2 configurée pour Docker. Avec Docker Desktop en mode conteneurs Linux, activez l’intégration WSL pour cette distribution. Si WSL arrête votre distribution lorsqu’elle est inactive, gardez un terminal ouvert pendant la démonstration.

## Récupérer le code source

Clonez le dépôt GitHub et sélectionnez le tag ou le commit de livraison communiqué par l’équipe.

```bash
git clone https://github.com/IbrahimAyedi/spring-boot-gestion-stages.git
cd spring-boot-gestion-stages
read -r -p 'Tag ou commit de livraison : ' stages_release_ref
git switch --detach "$stages_release_ref"
```

Si l’équipe vous transmet une archive de livraison, extrayez-la et ouvrez un terminal dans le dossier qui contient `compose.yaml`. Avant de continuer, vérifiez que la version obtenue contient `compose.yaml`, les deux `Dockerfile` et `.env.example`.

## Préparer la configuration locale

```bash
docker context show
docker version
docker compose version
if [ ! -e .env ]; then
  cp .env.example .env
fi
```

Vérifiez que le port 8080 est libre. Sous Linux, utilisez `ss -lnt 'sport = :8080'`. Avec WSL2, vérifiez également les écoutes côté Windows avec `Get-NetTCPConnection -State Listen -LocalPort 8080` dans PowerShell.

| Variable dans `.env` | Utilisation |
| --- | --- |
| `HTTP_PORT` | Port HTTP local. Choisissez un autre port libre si `8080` est occupé. |
| `APP_DEMO_ENABLED` | `false` par défaut. Passez à `true` pour initialiser le jeu fictif sur une base vide. |
| `STAGES_SECRETS_DIR` | Répertoire des fichiers de secrets. Dans WSL, préférez un chemin absolu du système de fichiers Linux à un chemin sous `/mnt/c` ou `/mnt/d`. |

### Fichiers de secrets

Les commandes suivantes préparent cinq secrets indépendants. Elles conservent les fichiers déjà présents. Exécutez-les avec OpenSSL, puis reportez le chemin affiché dans `STAGES_SECRETS_DIR` dans `.env`.

```bash
(
  set -eu
  umask 077
  stages_secrets_dir="$HOME/.local/share/gestion-stages/compose-secrets"
  mkdir -p -m 700 "$stages_secrets_dir"
  chmod 700 "$stages_secrets_dir"
  for name in db_owner_password db_app_password demo_admin_password demo_enseignant_password demo_etudiant_password; do
    path="$stages_secrets_dir/$name"
    if [ ! -e "$path" ]; then
      password=$(openssl rand -hex 32)
      printf '%s' "$password" > "$path"
      unset password
    fi
    chmod 444 "$path"
  done
  printf '%s\n' "$stages_secrets_dir"
)
```

Chaque fichier contient un mot de passe sur une seule ligne, sans terminateur. PostgreSQL lit `db_owner_password` via `POSTGRES_PASSWORD_FILE`. Spring Boot lit `db_app_password` et les trois fichiers de démo via `configtree`. Compose monte ces fichiers en lecture seule. Sur l’hôte, le répertoire en mode `700` réserve leur accès au propriétaire. Le mode `444` permet aux processus non-root dans les conteneurs de lire les fichiers montés. Compose s’appuie sur des fichiers locaux, accessibles aussi à l’administrateur de l’hôte et du moteur Docker. Conservez ce répertoire et `.env` hors de Git et des contextes de build.

### Comptes de démonstration

Pour la soutenance, définissez `APP_DEMO_ENABLED=true` dans `.env` avant le premier démarrage avec démo. Le profil `docker` initialise la démo lorsque les neuf tables sont vides. Si les services tournent déjà, appliquez le changement avec `docker compose up -d --wait`. Avec `APP_DEMO_ENABLED=false`, l’amorçage est désactivé et les comptes déjà créés restent actifs. Les trois fichiers de démo sont montés quelle que soit la valeur du réglage. Aucune connexion aux bases locales DEV et TEST n’est requise.

| Rôle | Identifiant | Fichier du mot de passe |
| --- | --- | --- |
| ADMIN | `demo-admin` | `demo_admin_password` |
| ENSEIGNANT | `demo-enseignant-1` ou `demo-enseignant-2` | `demo_enseignant_password` |
| ÉTUDIANT | `demo-etudiant-1`, `demo-etudiant-2` ou `demo-etudiant-3` | `demo_etudiant_password` |

Les étudiants 1 et 2 ont un stage. Le troisième compte permet de présenter le portail sans stage. Consultez les fichiers de mots de passe en privé pour vous connecter.

## Construire et démarrer

Rendez le script d’initialisation lisible par l’utilisateur PostgreSQL du conteneur. Cette étape couvre aussi les archives extraites avec des permissions restrictives.

```bash
chmod a+r docker/postgres/init-app.sh
docker compose config --quiet
docker compose build
docker compose up -d --wait
docker compose ps
docker compose logs --tail=100
```

Le build Maven utilise le wrapper du projet et un JDK 21. Le JAR cible Java 17. Le packaging Docker omet les tests Maven. La suite complète s’exécute séparément avec une instance PostgreSQL TEST isolée. Le build React utilise `npm ci` avec `package-lock.json` et compile les ressources sans URL de backend imposée.

PostgreSQL crée le rôle applicatif `gestion_stages_docker_app` sur un volume vide. Ce rôle peut se connecter à `gestion_stages_docker` et créer les objets du schéma `public`, sans privilège de superutilisateur. Hibernate initialise puis actualise les neuf tables via la stratégie `update` du projet. Compose attend une requête SQL réussie avec le rôle applicatif avant de lancer Spring. Le contrôle HTTP de Spring utilise la page publique `/login`. Nginx démarre après ce contrôle et vérifie ensuite `/login` à travers le proxy.

Vérifiez que `docker compose ps` affiche les trois services `healthy`. Le port HTTP est accessible depuis la machine qui héberge le déploiement. Si vous avez changé `HTTP_PORT`, utilisez ce port dans les URL ci-dessous.

| URL par défaut | Accès |
| --- | --- |
| `http://127.0.0.1:8080/` | Accueil Thymeleaf |
| `http://127.0.0.1:8080/login` | Connexion commune |
| `http://127.0.0.1:8080/dashboard` | Tableau de bord Thymeleaf après connexion |
| `http://127.0.0.1:8080/admin/` | Administration React avec un compte ADMIN |
| `http://127.0.0.1:8080/mes-stages` | Portail ENSEIGNANT |
| `http://127.0.0.1:8080/mon-stage` | Portail ÉTUDIANT |

Gardez le même nom d’hôte pendant toute la session, car `127.0.0.1` et `localhost` ont des cookies distincts.

## Arrêter, redémarrer et diagnostiquer

Redémarrez les services avec `docker compose restart`. Le redémarrage du backend ferme les sessions Spring en mémoire. Après une modification de `.env`, exécutez `docker compose up -d --wait` pour appliquer la nouvelle configuration. Pour arrêter le déploiement et retirer ses conteneurs et son réseau, exécutez `docker compose down`. Le prochain `docker compose up -d --wait` réutilise le volume PostgreSQL et ses données. Supprimer le volume efface la base. Sauvegardez la base avant toute intervention sur ce volume.

- **Le port est occupé.** Choisissez un autre `HTTP_PORT` dans `.env`, puis relancez `docker compose up -d --wait`. Utilisez le nouveau port dans le navigateur.
- **Un service reste `unhealthy`.** Consultez `docker compose ps` puis `docker compose logs --tail=100 db backend frontend`. Vérifiez que `STAGES_SECRETS_DIR` et les cinq fichiers sont lisibles depuis le moteur et que leurs permissions correspondent à la configuration décrite plus haut.
- **PostgreSQL signale `Permission denied` pour `10-init-app.sh`.** Vérifiez les permissions du fichier `docker/postgres/init-app.sh` sur l’hôte. Si la première initialisation a échoué après la création du cluster, PostgreSQL conserve le volume partiellement initialisé et ignore le script au redémarrage. Préservez ce volume et utilisez un nouveau volume vide pour une première installation.
- **PostgreSQL refuse le mot de passe après un changement de fichier.** Les scripts PostgreSQL s’exécutent au premier démarrage du volume. Sur un volume existant, restaurez les fichiers associés ou mettez à jour les mots de passe des rôles dans PostgreSQL avant de remplacer les fichiers.
- **Le navigateur Windows ne joint pas le port.** Testez `curl -fsS http://127.0.0.1:8080/login` dans WSL2 en adaptant le port. Si cette requête fonctionne, vérifiez l’accès depuis Windows à `127.0.0.1` sur le même port.
- **React demande une connexion.** Connectez-vous à `/login` sur le même hôte et port avec un compte ADMIN, puis revenez à `/admin/`.
