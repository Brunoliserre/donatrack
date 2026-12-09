#!/usr/bin/env bash
# Envía reportes GPS de un camión que ya tiene una ruta iniciada, sin crear donaciones, camiones ni rutas.
#
# Uso:  scripts/mover-camion.sh (--camion ID | --ruta ID) [opciones]
#
# Qué hace, con la API real:
#   1. si se pasa --ruta sin --camion, consulta la ruta para obtener su camión (y verifica que esté INICIADA),
#   2. obtiene el identificador del GPS del camión (y genera una clave nueva salvo que se pase --clave),
#   3. manda posiciones GPS por un recorrido de Buenos Aires, una cada pocos segundos, con la hora actual.
#
# Opciones:
#   --camion ID      ID del camión que está en curso (opcional si se pasa --ruta)
#   --ruta ID        ID de la ruta iniciada (opcional si se pasa --camion; si se omite, el backend busca la ruta activa)
#   --clave CLAVE    clave actual del dispositivo GPS (si no se indica, genera una nueva con la API)
#   --pasos N        cuántas posiciones enviar (por defecto 24)
#   --cada SEG       segundos entre posiciones (por defecto 5)
#   -h, --ayuda      muestra esta ayuda
#
# Requisitos: curl, awk, openssl (Git Bash en Windows), archivo .env y stack levantado.
# Variables: LOGISTICA_URL (por defecto http://localhost:8084).
# La hora de cada reporte se manda en hora de Argentina (ART, UTC-3), que es la zona en la que corren los servicios.
set -eEuo pipefail
shopt -s inherit_errexit 2>/dev/null || true
cd "$(dirname "$0")/.."
source scripts/_env.sh

LOGISTICA="${LOGISTICA_URL:-http://localhost:8084}"
# Un recorrido por la Ciudad de Buenos Aires (latitud,longitud): Puerto Madero hasta Caballito.
RECORRIDO="-34.6118,-58.3637 -34.6083,-58.3712 -34.6037,-58.3816 -34.6092,-58.4057 -34.6040,-58.4202 -34.6190,-58.4400"

MARCA=$(mktemp); trap 'rm -f "$MARCA"' EXIT
trap '[ -s "$MARCA" ] || echo "  (el script se detuvo en la línea $LINENO)" >&2' ERR
die() { echo "$*" >&2; echo x > "$MARCA"; exit 1; }
uso() { sed -n '2,/^set -eEuo/p' "$0" | sed '$d' | sed 's/^# \{0,1\}//'; }
numero() { [[ "$2" =~ ^[0-9]+$ ]] && [ "$2" -gt 0 ] || die "$1 debe ser un número entero positivo (recibí '$2')."; }
campo() { awk -v nivel="$1" -v clave="$2" -f scripts/json-raiz.awk; }   # nivel 1: objeto; nivel 2: primero de un arreglo

CAMION=""; RUTA=""; CLAVE_GPS=""; PASOS=24; CADA=5
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--ayuda) uso; exit 0 ;;
    --camion) [ $# -ge 2 ] || die "Falta el valor de --camion."; CAMION=$2; shift 2 ;;
    --ruta)   [ $# -ge 2 ] || die "Falta el valor de --ruta.";   RUTA=$2;   shift 2 ;;
    --clave)  [ $# -ge 2 ] || die "Falta el valor de --clave.";  CLAVE_GPS=$2; shift 2 ;;
    --pasos)  [ $# -ge 2 ] || die "Falta el valor de --pasos.";  numero --pasos "$2"; PASOS=$2; shift 2 ;;
    --cada)   [ $# -ge 2 ] || die "Falta el valor de --cada.";   numero --cada "$2";  CADA=$2;  shift 2 ;;
    *) die "Argumento desconocido: $1 (probá --ayuda)." ;;
  esac
done

[ -n "$CAMION" ] || [ -n "$RUTA" ] || die "Tenés que indicar --camion ID o --ruta ID (probá --ayuda)."

ADMIN=$(bash scripts/token.sh admin)

# api BASE METODO RUTA [CUERPO] -> imprime la respuesta; con HTTP >= 400 corta con el detalle.
api() {
  local base=$1 metodo=$2 ruta=$3 cuerpo=${4:-} args=() resp codigo
  [ -z "$cuerpo" ] || args=(--data-binary @-)
  resp=$(printf '%s' "$cuerpo" | curl -s -w '\n%{http_code}' -X "$metodo" -H "Authorization: Bearer $ADMIN" \
    -H 'Content-Type: application/json' ${args[@]+"${args[@]}"} "$base$ruta") \
    || die "No se pudo conectar con $base (¿está levantado el stack?)."
  codigo=${resp##*$'\n'}; resp=${resp%$'\n'*}
  [ "$codigo" -lt 400 ] || die "Error HTTP $codigo en $metodo $ruta: ${resp:0:300}"
  printf '%s' "$resp"
}

# --- 1) resolver camión y verificar ruta si se pasó --ruta
if [ -n "$RUTA" ]; then
  RUTA_JSON=$(api "$LOGISTICA" GET "/rutas/$RUTA")
  ESTADO_RUTA=$(printf '%s' "$RUTA_JSON" | campo 1 estado)
  [ "$ESTADO_RUTA" = "INICIADA" ] || die "La ruta $RUTA está en estado '$ESTADO_RUTA' (tiene que estar INICIADA)."
  CAMION_DE_RUTA=$(printf '%s' "$RUTA_JSON" | campo 1 camionId)
  [ -n "$CAMION_DE_RUTA" ] || die "La ruta $RUTA no tiene un camión asignado."
  if [ -n "$CAMION" ] && [ "$CAMION" != "$CAMION_DE_RUTA" ]; then
    die "El camión $CAMION no coincide con el de la ruta $RUTA ($CAMION_DE_RUTA)."
  fi
  CAMION="$CAMION_DE_RUTA"
fi

# --- 2) obtener identificador de GPS (y clave si no se pasó --clave)
if [ -z "$CLAVE_GPS" ]; then
  CAMION_JSON=$(api "$LOGISTICA" POST "/camiones/$CAMION/dispositivo-gps/clave")
  CLAVE_GPS=$(printf '%s' "$CAMION_JSON" | campo 1 claveDispositivo)
  [ -n "$CLAVE_GPS" ] || die "No se pudo generar la clave del GPS del camión $CAMION."
else
  CAMION_JSON=$(api "$LOGISTICA" GET "/camiones/$CAMION")
fi

PATENTE=$(printf '%s' "$CAMION_JSON" | campo 1 patente)
DISPOSITIVO=$(printf '%s' "$CAMION_JSON" | campo 1 identificadorGps)
[ -n "$DISPOSITIVO" ] || die "El camión $CAMION (${PATENTE:-sin patente}) no tiene un dispositivo GPS configurado."

echo "Enviando $PASOS posiciones cada ${CADA}s para el camión ${PATENTE:-$CAMION} (ID: $CAMION, GPS: $DISPOSITIVO)${RUTA:+, ruta: $RUTA}."

# --- 3) enviar posiciones interpoladas a lo largo del recorrido
puntos() {
  # LC_ALL=C: con la configuración regional en español (coma decimal) awk lee y escribe mal los decimales
  # y el JSON queda inválido. Pasa en Windows y Linux en español.
  LC_ALL=C awk -v n="$PASOS" -v pts="$RECORRIDO" 'BEGIN {
    m = split(pts, p, " "); for (i = 1; i <= m; i++) { split(p[i], c, ","); la[i] = c[1]; lo[i] = c[2] }
    for (k = 0; k < n; k++) {
      t = (n == 1) ? 0 : k / (n - 1) * (m - 1); i = int(t); if (i >= m - 1) i = m - 2; f = t - i
      printf "%.6f %.6f\n", la[i+1] + (la[i+2] - la[i+1]) * f, lo[i+1] + (lo[i+2] - lo[i+1]) * f
    }
  }'
}

trap 'echo; echo "Detenido. El camión queda en su última posición."; exit 0' INT
paso=0
while read -r lat lon; do
  paso=$((paso + 1))
  if [ -n "$RUTA" ]; then
    cuerpo=$(printf '{"rutaId":"%s","identificadorDispositivo":"%s","latitud":%s,"longitud":%s,"velocidadKmH":%s,"fechaHora":"%s"}' \
      "$RUTA" "$DISPOSITIVO" "$lat" "$lon" "$((28 + RANDOM % 17))" "$(TZ=ART3 date +%Y-%m-%dT%H:%M:%S)")
  else
    cuerpo=$(printf '{"identificadorDispositivo":"%s","latitud":%s,"longitud":%s,"velocidadKmH":%s,"fechaHora":"%s"}' \
      "$DISPOSITIVO" "$lat" "$lon" "$((28 + RANDOM % 17))" "$(TZ=ART3 date +%Y-%m-%dT%H:%M:%S)")
  fi
  resp=$(printf '%s' "$cuerpo" | curl -s -w '\n%{http_code}' -X POST -H 'Content-Type: application/json' \
    -H "X-Dispositivo-Clave: $CLAVE_GPS" --data-binary @- "$LOGISTICA/gps/reportes") \
    || die "No se pudo conectar con $LOGISTICA."
  codigo=${resp##*$'\n'}
  [ "$codigo" -lt 400 ] || die "El GPS rechazó el reporte (HTTP $codigo): ${resp%$'\n'*}"
  printf '  %2d/%d  camión en %s, %s\n' "$paso" "$PASOS" "$lat" "$lon"
  if [ "$paso" -lt "$PASOS" ]; then sleep "$CADA"; fi
done < <(puntos)

echo "Listo. El camión queda en su última posición."
