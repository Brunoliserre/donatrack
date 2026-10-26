#!/usr/bin/env bash
# Prepara datos para que un administrador ejecute luego "Planificar ahora" desde la aplicación.
#
# Uso: bash scripts/probar-planificacion.sh [opciones]
#
# Crea o reutiliza el administrador de negocio, donaciones asignadas a una entidad, un camión libre y un chofer
# asignado a ese camión. No invoca el planificador ni crea rutas: el administrador debe ejecutarlo desde Admin -> Rutas.
#
# Opciones:
#   -n N             cantidad de donaciones asignadas a crear (por defecto 2)
#   --entidad ID     entidad destino; debe tener coordenadas válidas
#   --donante ID     donante de las donaciones
#   -h, --ayuda      muestra esta ayuda
set -eEuo pipefail
shopt -s inherit_errexit 2>/dev/null || true
cd "$(dirname "$0")/.."
source scripts/_env.sh

LOGISTICA="${LOGISTICA_URL:-http://localhost:8084}"
DONACIONES="${DONACIONES_URL:-http://localhost:8081}"
MARCA=$(mktemp)
trap 'rm -f "$MARCA"' EXIT
trap '[ -s "$MARCA" ] || echo "  (el script se detuvo en la línea $LINENO)" >&2' ERR

die() { echo "$*" >&2; echo x > "$MARCA"; exit 1; }
uso() { sed -n '2,/^set -eEuo/p' "$0" | sed '$d' | sed 's/^# \{0,1\}//'; }
numero() { [[ "$2" =~ ^[0-9]+$ ]] && [ "$2" -gt 0 ] || die "$1 debe ser un entero positivo (recibí '$2')."; }
campo() { awk -v nivel="$1" -v clave="$2" -f scripts/json-raiz.awk; }

DONANTE=""; ENTIDAD=""; CANTIDAD=2
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--ayuda) uso; exit 0 ;;
    -n)         [ $# -ge 2 ] || die "Falta el valor de -n."; numero -n "$2"; CANTIDAD=$2; shift 2 ;;
    --entidad)  [ $# -ge 2 ] || die "Falta el valor de --entidad."; numero --entidad "$2"; ENTIDAD=$2; shift 2 ;;
    --donante)  [ $# -ge 2 ] || die "Falta el valor de --donante."; numero --donante "$2"; DONANTE=$2; shift 2 ;;
    *) die "Argumento desconocido: $1 (probá --ayuda)." ;;
  esac
done

echo "Verificando administrador de negocio..."
salida_admin=$(bash scripts/seed-admin.sh admin) || die "No se pudo preparar el administrador de negocio."
id_admin=$(printf '%s' "$salida_admin" | sed -n 's/.*con id \([0-9][0-9]*\).*/\1/p' | head -1)
[ -n "$id_admin" ] || die "No se pudo obtener el id del administrador creado."
[ "${AUTH_ADMIN_BUSINESS_ID:-}" = "$id_admin" ] || die \
  "AUTH_ADMIN_BUSINESS_ID=${AUTH_ADMIN_BUSINESS_ID:-vacío} no coincide con el administrador #$id_admin. Actualizá .env y recreá auth-service."

ADMIN=$(bash scripts/token.sh admin)
SERVICIO=$(bash scripts/token.sh servicio)

# api TOKEN BASE METODO RUTA [CUERPO] -> respuesta; corta ante HTTP >= 400.
api() {
  local token=$1 base=$2 metodo=$3 ruta=$4 cuerpo=${5:-} args=() resp codigo
  [ -z "$cuerpo" ] || args=(--data-binary @-)
  resp=$(printf '%s' "$cuerpo" | curl -s -w '\n%{http_code}' -X "$metodo" \
    -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
    ${args[@]+"${args[@]}"} "$base$ruta") \
    || die "No se pudo conectar con $base (¿está levantado el stack?)."
  codigo=${resp##*$'\n'}; resp=${resp%$'\n'*}
  [ "$codigo" -lt 400 ] || die "Error HTTP $codigo en $metodo $ruta: ${resp:0:300}"
  printf '%s' "$resp"
}

PREFIJO="P$(date +%s | tail -c 7)"
PATENTE="$PREFIJO"
camion=$(api "$ADMIN" "$LOGISTICA" POST /camiones "$(printf \
  '{"patente":"%s","capacidadVolumen":100000.0,"altura":2.5,"capacidadCarga":100000.0}' "$PATENTE")" \
  | campo 1 id)
[ -n "$camion" ] || die "La API no devolvió el id del camión de prueba."

chofer=$(api "$SERVICIO" "$LOGISTICA" POST /choferes "$(printf \
  '{"nombre":"Chofer planificación %s","email":"chofer-plan-%s@example.test","camionId":"%s"}' \
  "$PREFIJO" "$PREFIJO" "$camion")")
nombre_chofer=$(printf '%s' "$chofer" | campo 1 nombre)
[ -n "$nombre_chofer" ] || die "La API no devolvió el chofer de prueba."

echo "Camión preparado: $PATENTE ($camion)"
echo "Chofer disponible: $nombre_chofer, asignado al camión $PATENTE"
echo "Creando $CANTIDAD donación(es) asignada(s)..."
args=(asignada --solo-id -n "$CANTIDAD")
[ -z "$ENTIDAD" ] || args+=(--entidad "$ENTIDAD")
[ -z "$DONANTE" ] || args+=(--donante "$DONANTE")
mapfile -t DONACIONES_CREADAS < <(bash scripts/crear-donacion.sh "${args[@]}")
[ "${#DONACIONES_CREADAS[@]}" -eq "$CANTIDAD" ] || die "No se pudieron crear todas las donaciones de prueba."

for donacion in "${DONACIONES_CREADAS[@]}"; do
  lectura=$(api "$ADMIN" "$DONACIONES" GET "/donaciones/$donacion")
  estado=$(printf '%s' "$lectura" | grep -o '"estado":{"tipo":"[A-Z_]*"}' | head -1 \
    | sed 's/.*"tipo":"\([A-Z_]*\)".*/\1/' || true)
  [ "$estado" = ASIGNACION_REALIZADA ] \
    || die "La donación #$donacion quedó en '${estado:-?}', se esperaba ASIGNACION_REALIZADA."
  printf '%s' "$lectura" | grep -q '"latitud":[-0-9]' \
    || die "La entidad destino de la donación #$donacion no tiene coordenadas. Usá --entidad con una entidad ubicada."
done

echo
echo "Preparación completada. Donaciones asignadas: ${DONACIONES_CREADAS[*]}"
echo "Ahora ingresá como administrador y ejecutá 'Planificar ahora' en http://localhost:8080/admin/rutas"
echo "El planificador podrá usar el camión $PATENTE; el chofer $nombre_chofer podrá iniciar su ruta desde 'Mis rutas'."
