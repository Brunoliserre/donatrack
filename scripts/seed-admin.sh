#!/usr/bin/env bash
# Siembra un administrador en donaciones y muestra qué poner en el .env para crear su cuenta de login.
#
# Por qué existe: POST /administradores exige un ADMIN, así que el primero no se puede crear por la API.
# Es idempotente: si ya existe un administrador con ese nombre, reutiliza su id.
#
# Uso:       scripts/seed-admin.sh [nombre_usuario]      (por defecto: admin)
# Requisitos: el stack levantado (docker compose up -d), con donaciones-service iniciado al menos una vez
#             (crea las tablas), y el .env con MYSQL_ROOT_PASSWORD.
set -euo pipefail
cd "$(dirname "$0")/.."

NOMBRE="${1:-admin}"
[[ "$NOMBRE" =~ ^[A-Za-z0-9._-]{1,50}$ ]] || {
  echo "Nombre inválido: usar letras, números, punto, guion y guion bajo (máximo 50)." >&2; exit 1; }
[ -f .env ] || { echo "Falta el archivo .env (ver .env.example)." >&2; exit 1; }
source scripts/_env.sh
: "${MYSQL_ROOT_PASSWORD:?Definir MYSQL_ROOT_PASSWORD en .env}"

DOCKER=docker
# En WSL sin integración de Docker Desktop, docker.exe sí puede hablar con el daemon de Windows.
if grep -qi microsoft /proc/version 2>/dev/null && command -v docker.exe >/dev/null 2>&1; then
  DOCKER=docker.exe
fi

# La contraseña viaja por variable de entorno (MYSQL_PWD) y no por argumento, para que no aparezca en la lista de procesos.
sql() {
  "$DOCKER" compose exec -T -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql mysql -uroot -N -B donaciones_db -e "$1" < /dev/null
}

sql "INSERT INTO administradores (nombre_usuario)
     SELECT '$NOMBRE' FROM DUAL
     WHERE NOT EXISTS (SELECT 1 FROM administradores WHERE nombre_usuario = '$NOMBRE');" || {
  echo "No se pudo escribir en donaciones_db.administradores. ¿Está el stack levantado y donaciones-service iniciado?" >&2; exit 1; }
ID=$(sql "SELECT administrador_id FROM administradores WHERE nombre_usuario = '$NOMBRE' ORDER BY administrador_id LIMIT 1;")

echo "Administrador '$NOMBRE' listo en donaciones, con id $ID."
echo
echo "Para crear su cuenta de login, agregá estas líneas al .env (elegí un email y una contraseña de 8 a 72 caracteres):"
echo "  AUTH_ADMIN_EMAIL=<email>"
echo "  AUTH_ADMIN_PASSWORD=<contraseña>"
echo "  AUTH_ADMIN_BUSINESS_ID=$ID"
echo "y recreá el auth-service:   docker compose up -d auth-service"
echo "(Cuando la cuenta ya exista, podés volver a vaciar esas tres variables.)"
