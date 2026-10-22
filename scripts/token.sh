#!/usr/bin/env bash
# Imprime un token de acceso para probar las APIs con curl (solo para desarrollo).
#
# Uso:  scripts/token.sh admin       token de la persona administradora (hace el login por detrás)
#       scripts/token.sh servicio    token de servicio (el que usan los backends entre sí)
#
# Ejemplo:  TOKEN=$(scripts/token.sh admin)
#           curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8081/donaciones
#
# Requisitos: el stack levantado y el .env con AUTH_SERVICE_CLIENT_SECRET. Para "admin" además:
#   AUTH_ADMIN_EMAIL, AUTH_ADMIN_PASSWORD y AUTH_WEB_CLIENT_SECRET (ver scripts/seed-admin.sh).
# Los tokens duran 5 minutos. Necesita curl y openssl (vienen con Git Bash).
set -euo pipefail
cd "$(dirname "$0")/.."

source scripts/_env.sh

AUTH="${AUTH_URL:-http://localhost:8085}"
WEB="${WEB_URL:-http://localhost:8080}"

extraer_token() {
  local token
  token=$(sed -n 's/.*"access_token" *: *"\([^"]*\)".*/\1/p' | head -1)
  [ -n "$token" ] || { echo "No se pudo obtener el token: $1" >&2; exit 1; }
  printf '%s\n' "$token"
}

servicio() {
  : "${AUTH_SERVICE_CLIENT_SECRET:?Definir AUTH_SERVICE_CLIENT_SECRET en .env}"
  curl -s -u "donatrack-service:$AUTH_SERVICE_CLIENT_SECRET" \
    -d grant_type=client_credentials -d scope=donatrack.internal "$AUTH/oauth2/token" \
    | extraer_token "revisá AUTH_SERVICE_CLIENT_SECRET y que el auth-service esté levantado"
}

# Replica lo que hace el navegador contra el auth-service: código de autorización con PKCE, login y canje del código.
admin() {
  : "${AUTH_ADMIN_EMAIL:?Definir AUTH_ADMIN_EMAIL en .env (ver scripts/seed-admin.sh)}"
  : "${AUTH_ADMIN_PASSWORD:?Definir AUTH_ADMIN_PASSWORD en .env}"
  : "${AUTH_WEB_CLIENT_SECRET:?Definir AUTH_WEB_CLIENT_SECRET en .env}"
  local verifier challenge redirect authorize csrf siguiente ubicacion code
  jar=$(mktemp); trap 'rm -f "${jar:-}"' EXIT   # jar global: el trap corre al salir del script
  verifier=$(openssl rand -base64 72 | tr -dc 'A-Za-z0-9' | head -c 64)
  challenge=$(printf '%s' "$verifier" | openssl dgst -sha256 -binary | openssl base64 -A | tr '+/' '-_' | tr -d '=')
  redirect="$WEB/login/oauth2/code/donatrack"
  authorize="$AUTH/oauth2/authorize?response_type=code&client_id=donatrack-web&scope=openid%20profile%20donatrack.api&redirect_uri=$redirect&state=cli&nonce=cli&code_challenge=$challenge&code_challenge_method=S256"

  # 1) Sin sesión, el auth guarda el pedido y manda al login.
  curl -s -c "$jar" -b "$jar" -o /dev/null "$authorize" || true
  # 2) Formulario de login: de ahí sale el token CSRF.
  csrf=$(curl -s -c "$jar" -b "$jar" "$AUTH/auth/login?role=ADMIN" \
    | sed -n 's/.*name="_csrf" value="\([^"]*\)".*/\1/p' | head -1) || true
  [ -n "$csrf" ] || { echo "No se pudo abrir el login del auth-service en $AUTH." \
    "¿Está levantado el stack? El auth tarda cerca de 30 segundos en arrancar: esperá y reintentá." >&2; exit 1; }
  # 3) Login. Si sale bien redirige al pedido guardado.
  siguiente=$(curl -s -c "$jar" -b "$jar" -o /dev/null -w '%{redirect_url}' -X POST "$AUTH/auth/login" \
    --data-urlencode "_csrf=$csrf" --data-urlencode "email=$AUTH_ADMIN_EMAIL" \
    --data-urlencode "password=$AUTH_ADMIN_PASSWORD" -d role=ADMIN) || true
  case "$siguiente" in
    *oauth2/authorize*) ;;
    *) echo "El login falló: revisá AUTH_ADMIN_EMAIL y AUTH_ADMIN_PASSWORD, y que la cuenta exista" \
            "(recreá el auth-service tras editar el .env)." >&2; exit 1 ;;
  esac
  # 4) Se retoma la autorización: responde con una redirección que trae el código (no hace falta seguirla).
  ubicacion=$(curl -s -c "$jar" -b "$jar" -o /dev/null -w '%{redirect_url}' "$siguiente") || true
  code=$(printf '%s' "$ubicacion" | sed -n 's/.*[?&]code=\([^&]*\).*/\1/p')
  [ -n "$code" ] || { echo "El auth-service no devolvió un código de autorización." >&2; exit 1; }
  # 5) Se canjea el código por el token, como lo hace el web-service.
  curl -s -u "donatrack-web:$AUTH_WEB_CLIENT_SECRET" -d grant_type=authorization_code \
    --data-urlencode "code=$code" --data-urlencode "redirect_uri=$redirect" -d "code_verifier=$verifier" \
    "$AUTH/oauth2/token" | extraer_token "revisá AUTH_WEB_CLIENT_SECRET"
}

case "${1:-}" in
  admin) admin ;;
  servicio) servicio ;;
  *) echo "Uso: scripts/token.sh admin|servicio" >&2; exit 1 ;;
esac
