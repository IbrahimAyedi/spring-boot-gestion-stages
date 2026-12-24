#!/bin/sh
(
    set -eu
    app_password=$(cat /run/secrets/db_app_password)
    if [ -z "$app_password" ]; then
        echo 'Le fichier db_app_password doit contenir un mot de passe.' >&2
        exit 1
    fi
    export app_password

    psql -X --set=ON_ERROR_STOP=1 --single-transaction \
        --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'SQL'
\getenv app_password app_password
CREATE ROLE gestion_stages_docker_app LOGIN PASSWORD :'app_password';
REVOKE CONNECT ON DATABASE gestion_stages_docker FROM PUBLIC;
GRANT CONNECT ON DATABASE gestion_stages_docker TO gestion_stages_docker_app;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE, CREATE ON SCHEMA public TO gestion_stages_docker_app;
SQL
)
