#!/usr/bin/env bash
# Prepara una entidad con cuenta de acceso y una entrega EN_TRASLADO para probar evidencias fotográficas.
# Uso: bash scripts/seed-demo-fotos.sh
set -eEuo pipefail
shopt -s inherit_errexit 2>/dev/null || true
cd "$(dirname "$0")/.."

source scripts/_env.sh

AUTH="${AUTH_URL:-http://localhost:8085}"
DONACIONES="${DONACIONES_URL:-http://localhost:8081}"
LOGISTICA="${LOGISTICA_URL:-http://localhost:8084}"
NOMBRE="Entidad Demo Fotos"
EMAIL="entidad.demo.fotos@donatrack.local"
PASSWORD="EntidadFotos2026!"
COOKIE=$(mktemp)
trap 'rm -f "$COOKIE"' EXIT

die() { echo "$*" >&2; exit 1; }
esperar() {
  local url=$1 nombre=$2
  for _ in {1..30}; do
    # Una respuesta 401/404 también confirma que el servicio ya aceptó conexiones.
    curl -sS --max-time 2 "$url" >/dev/null 2>&1 && return 0
    sleep 1
  done
  die "$nombre no respondió en $url."
}

esperar "$AUTH/auth/login" "Auth"
esperar "$DONACIONES/donaciones" "Donaciones"
esperar "$LOGISTICA/rutas" "Logística"

ADMIN=$(bash scripts/token.sh admin)
campo() { awk -v nivel="$1" -v clave="$2" -f scripts/json-raiz.awk; }
api() {
  local base=$1 metodo=$2 ruta=$3 cuerpo=${4:-} args=() resp codigo
  [ -z "$cuerpo" ] || args=(--data-binary @-)
  resp=$(printf '%s' "$cuerpo" | curl -s -w '\n%{http_code}' -X "$metodo" -H "Authorization: Bearer $ADMIN" \
    -H 'Content-Type: application/json' ${args[@]+"${args[@]}"} "$base$ruta") \
    || die "No se pudo conectar con $base."
  codigo=${resp##*$'\n'}; resp=${resp%$'\n'*}
  [ "$codigo" -lt 400 ] || die "Error HTTP $codigo en $metodo $ruta: ${resp:0:300}"
  printf '%s' "$resp"
}
entidades() {
  api "$DONACIONES" GET /entidades-beneficiarias
}
id_entidad() {
  # Cada entidad se serializa con id inmediatamente antes de latitud; se evita depender de jq.
  sed -n "s/.*\"razonSocial\":\"$NOMBRE\".*\"id\":\([0-9][0-9]*\),\"latitud\".*/\1/p"
}

ENTIDAD=$(entidades | id_entidad | tail -1)
NUEVA=0
if [ -z "$ENTIDAD" ]; then
  NUEVA=1
  pagina=$(curl -fsS -c "$COOKIE" "$AUTH/auth/registro?role=ENTIDAD")
  csrf=$(printf '%s' "$pagina" | sed -n 's/.*name="_csrf" value="\([^"]*\)".*/\1/p' | head -1)
  [ -n "$csrf" ] || die "Auth no entregó el token CSRF para registrar la entidad."

  codigo=$(curl -sS -o /dev/null -w '%{http_code}' -b "$COOKIE" -c "$COOKIE" -X POST "$AUTH/auth/registro" \
    --data-urlencode "_csrf=$csrf" \
    --data-urlencode 'role=ENTIDAD' \
    --data-urlencode 'persona=juridica' \
    --data-urlencode "razonSocial=$NOMBRE" \
    --data-urlencode 'direccion=Av. Medrano 951, CABA' \
    --data-urlencode "email=$EMAIL" \
    --data-urlencode "password=$PASSWORD" \
    --data-urlencode "confirmPassword=$PASSWORD" \
    --data-urlencode 'contacts[0].tipo=EMAIL' \
    --data-urlencode "contacts[0].detalle=$EMAIL" \
    --data-urlencode 'defaultContact=0')
  [ "$codigo" -ge 300 ] && [ "$codigo" -lt 400 ] \
    || die "No se pudo registrar la entidad demo (HTTP $codigo)."

  for _ in {1..10}; do
    ENTIDAD=$(entidades | id_entidad | tail -1)
    [ -n "$ENTIDAD" ] && break
    sleep 1
  done
  [ -n "$ENTIDAD" ] || die "La cuenta se creó, pero no se encontró su entidad en Donaciones."
fi

if [ "$NUEVA" = 1 ]; then
  bash scripts/crear-donacion.sh todos --entidad "$ENTIDAD"
fi

# No crear otra ruta si la entidad ya tiene una entrega que puede confirmar y documentar.
RUTAS=$(api "$LOGISTICA" GET /rutas)
if ! printf '%s' "$RUTAS" | grep -q "\"entidadBeneficiariaId\":\"$ENTIDAD\".*\"estado\":\"EN_TRASLADO\""; then
  ENTIDAD_JSON=$(api "$DONACIONES" GET "/entidades-beneficiarias/$ENTIDAD")
  NOMBRE_ENTIDAD=$(printf '%s' "$ENTIDAD_JSON" | campo 1 razonSocial)
  DIRECCION_ENTIDAD=$(printf '%s' "$ENTIDAD_JSON" | campo 1 direccion)
  PATENTE=FOTO001
  CAMIONES=$(api "$LOGISTICA" GET /camiones)
  CAMION=$(printf '%s' "$CAMIONES" | grep -o "\"id\":\"[^\"]*\",\"patente\":\"$PATENTE\"" \
    | sed 's/^"id":"\([^"]*\)".*/\1/' | head -1 || true)
  if [ -z "$CAMION" ]; then
    CAMION=$(api "$LOGISTICA" POST /camiones "$(printf \
      '{"patente":"%s","capacidadVolumen":1000.0,"altura":2.5,"capacidadCarga":2000.0}' "$PATENTE")" | campo 1 id)
    [ -n "$CAMION" ] || die "No se pudo crear el camión de la demo de fotos."
  fi

  DONACION=$(bash scripts/crear-donacion.sh lista-para-entregar --solo-id --entidad "$ENTIDAD")
  ENTREGA_ID="fotos-$(date +%s)"
  RUTA=$(api "$LOGISTICA" POST /rutas "$(printf \
    '{"camionId":"%s","estado":"PLANIFICADA","fechaOperativa":"%s","destinos":[{"orden":1,"entregas":[{"id":"%s","codigoEntrega":"%s","donacionId":"%s","entidadBeneficiariaId":"%s","entidadBeneficiariaNombre":"%s","direccionDestino":"%s","estado":"PENDIENTE","fechaProgramada":"%s"}]}]}' \
    "$CAMION" "$(date +%F)" "$ENTREGA_ID" "$DONACION" "$DONACION" "$ENTIDAD" "$NOMBRE_ENTIDAD" "$DIRECCION_ENTIDAD" "$(date +%F)")" | campo 1 id)
  [ -n "$RUTA" ] || die "La API no devolvió el id de la ruta de fotos."
  api "$LOGISTICA" POST "/rutas/$RUTA/iniciar" '{"identificadorChofer":"chofer-demo-fotos"}' >/dev/null
  echo "Ruta $RUTA iniciada con el camión $PATENTE para cargar fotos."
fi

echo
echo "Demo de fotos lista."
echo "Entidad: #$ENTIDAD ($NOMBRE)"
echo "Email: $EMAIL"
echo "Contraseña: $PASSWORD"
echo "Ingresá en: $AUTH/auth/login?role=ENTIDAD"
echo "Probá las fotos en: ${WEB_URL:-http://localhost:8080}/entidad/donaciones"
