#!/bin/sh
set -e

# Asigna passwords a los usuarios de aplicacion a partir de variables de
# entorno. Este script solo se usa en el arranque local de docker-compose.
run_sql() {
    # $1 = nombre de la variable de entorno, $2 = rol.
    # psql lee el secreto del entorno con \getenv y lo cita con :'pwd', evitando
    # interpolarlo en la linea de comandos y escapando comillas correctamente.
    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<SQL
\getenv pwd $1
ALTER ROLE $2 PASSWORD :'pwd';
SQL
}

if [ -n "$VEGAPUNK_DB_PASSWORD" ]; then
    run_sql VEGAPUNK_DB_PASSWORD vegapunk_app
fi
if [ -n "$FRANKY_DB_PASSWORD" ]; then
    run_sql FRANKY_DB_PASSWORD franky_app
fi
if [ -n "$ROBIN_DB_PASSWORD" ]; then
    run_sql ROBIN_DB_PASSWORD robin_app
fi
