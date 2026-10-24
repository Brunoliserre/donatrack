#!/usr/bin/env bash
# Simula un camión en camino para poder ver el mapa de seguimiento (/donante/seguimiento y /entidad/seguimiento).
#
# Uso:  scripts/simular-camion.sh [opciones]
#
# Qué hace, con la API real:
#   1. crea una donación lista para entregar (scripts/crear-donacion.sh),
#   2. arma una ruta con un camión existente y una entrega de esa donación hacia una entidad, y la inicia
#      (la donación pasa a EN_TRASLADO),
#   3. manda posiciones GPS por un recorrido de Buenos Aires, una cada pocos segundos, con la hora actual.
#
# Opciones:
#   --entidad ID     entidad destino (por defecto la primera)
#   --donante ID     donante de la donación (por defecto el primero)
#   --pasos N        cuántas posiciones enviar (por defecto 24)
#   --cada SEG       segundos entre posiciones (por defecto 5)
#   --entregar       al terminar confirma la recepción: la entrega y la donación pasan a ENTREGADA
#   -h, --ayuda      muestra esta ayuda
#
# Para verlo, ingresá con la cuenta de la entidad (o del donante) cuyo id se imprime al empezar.
# Requisitos: los de scripts/crear-donacion.sh. Usa un camión propio (patente SIM001) que crea la primera vez.
# Variables: DONACIONES_URL, LOGISTICA_URL (por defecto localhost:8081 y localhost:8084).
# La hora de cada reporte se manda en hora de Argentina (ART, UTC-3), que es la zona en la que corren los servicios
# (ver TZ en docker-compose.yaml). El servidor la compara con su reloj y exige que sea de hace menos de 10 minutos;
# si corrés los servicios fuera de Docker en otra zona, ajustá TZ en el servicio o la hora que manda este script.
set -eEuo pipefail
shopt -s inherit_errexit 2>/dev/null || true
cd "$(dirname "$0")/.."
source scripts/_env.sh

DONACIONES="${DONACIONES_URL:-http://localhost:8081}"
LOGISTICA="${LOGISTICA_URL:-http://localhost:8084}"
# Un recorrido por la Ciudad de Buenos Aires (latitud,longitud): Puerto Madero hasta Caballito.
RECORRIDO="-34.6118,-58.3637 -34.6083,-58.3712 -34.6037,-58.3816 -34.6092,-58.4057 -34.6040,-58.4202 -34.6190,-58.4400"

MARCA=$(mktemp); TMP=$(mktemp); trap 'rm -f "$MARCA" "$TMP"' EXIT
trap '[ -s "$MARCA" ] || echo "  (el script se detuvo en la línea $LINENO)" >&2' ERR
die() { echo "$*" >&2; echo x > "$MARCA"; exit 1; }
uso() { sed -n '2,/^set -eEuo/p' "$0" | sed '$d' | sed 's/^# \{0,1\}//'; }
numero() { [[ "$2" =~ ^[0-9]+$ ]] && [ "$2" -gt 0 ] || die "$1 debe ser un número entero positivo (recibí '$2')."; }
campo() { awk -v nivel="$1" -v clave="$2" -f scripts/json-raiz.awk; }   # nivel 1: objeto; nivel 2: primero de un arreglo

PASOS=24; CADA=5; DONANTE=""; ENTIDAD=""; ENTREGAR=0
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--ayuda) uso; exit 0 ;;
    --entregar) ENTREGAR=1; shift ;;
    --entidad) [ $# -ge 2 ] || die "Falta el valor de --entidad."; numero --entidad "$2"; ENTIDAD=$2; shift 2 ;;
    --donante) [ $# -ge 2 ] || die "Falta el valor de --donante."; numero --donante "$2"; DONANTE=$2; shift 2 ;;
    --pasos)   [ $# -ge 2 ] || die "Falta el valor de --pasos.";   numero --pasos "$2";   PASOS=$2;   shift 2 ;;
    --cada)    [ $# -ge 2 ] || die "Falta el valor de --cada.";    numero --cada "$2";    CADA=$2;    shift 2 ;;
    *) die "Argumento desconocido: $1 (probá --ayuda)." ;;
  esac
done

ADMIN=$(bash scripts/token.sh admin)

# api BASE METODO RUTA [CUERPO] -> imprime la respuesta; con HTTP >= 400 corta con el detalle.
# El cuerpo va por stdin: en Windows curl.exe recodifica los argumentos y las tildes llegan mal.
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

# --- 1) entidad destino y camión
if [ -z "$ENTIDAD" ]; then
  ENTIDAD=$(api "$DONACIONES" GET /entidades-beneficiarias | campo 2 id)
  [ -n "$ENTIDAD" ] || die "No hay entidades beneficiarias: registrá una o corré scripts/crear-donacion.sh asignada (crea una de prueba)."
fi
ENTIDAD_JSON=$(api "$DONACIONES" GET "/entidades-beneficiarias/$ENTIDAD")
NOMBRE_ENTIDAD=$(printf '%s' "$ENTIDAD_JSON" | campo 1 razonSocial)
DIRECCION_ENTIDAD=$(printf '%s' "$ENTIDAD_JSON" | campo 1 direccion)
# El camión de la simulación es propio: la API no expone el dispositivo GPS de un camión, y los reportes tienen que
# ser del dispositivo de su camión. Se crea la primera vez (con un dispositivo conocido) y después se reutiliza.
PATENTE=SIM001
DISPOSITIVO=SIM-GPS-001
CAMIONES=$(api "$LOGISTICA" GET /camiones)   # aparte: si falla la llamada, se corta acá y no se confunde con "no hay camión"
CAMION=$(printf '%s' "$CAMIONES" | grep -o "\"id\":\"[^\"]*\",\"patente\":\"$PATENTE\"" \
  | sed 's/^"id":"\([^"]*\)".*/\1/' | head -1 || true)
if [ -z "$CAMION" ]; then
  CAMION=$(api "$LOGISTICA" POST /camiones "$(printf \
    '{"patente":"%s","capacidadVolumen":1000.0,"altura":2.5,"capacidadCarga":2000.0,"dispositivoGPS":{"identificador":"%s","activo":true,"frecuenciaReporteSegundos":5}}' \
    "$PATENTE" "$DISPOSITIVO")" | campo 1 id)
  [ -n "$CAMION" ] || die "No se pudo crear el camión de la simulación."
  echo "Se creó el camión de la simulación ($PATENTE, dispositivo $DISPOSITIVO)."
fi
# Cada GPS se autentica con la clave de su dispositivo (header X-Dispositivo-Clave), que se muestra una sola vez.
# El camión es de la simulación: en cada corrida se le genera una clave nueva y se usa esa.
CLAVE_GPS=$(api "$LOGISTICA" POST "/camiones/$CAMION/dispositivo-gps/clave" | campo 1 claveDispositivo)
[ -n "$CLAVE_GPS" ] || die "No se pudo generar la clave del GPS del camión $PATENTE."

# --- 2) la donación, lista para entregar
if ! DONACION=$(bash scripts/crear-donacion.sh lista-para-entregar --solo-id --entidad "$ENTIDAD" \
      ${DONANTE:+--donante "$DONANTE"} 2>"$TMP"); then
  cat "$TMP" >&2; die "No se pudo crear la donación."
fi
DONANTE_USADO=$(sed -n 's/.*donante #\([0-9]*\).*/\1/p' "$TMP" | head -1)
echo "Donación #$DONACION lista para entregar a '$NOMBRE_ENTIDAD' (entidad #$ENTIDAD, donante #${DONANTE_USADO:-?})."

# --- 3) la ruta, iniciada
ENTREGA_ID="sim-$(date +%s)"
RUTA=$(api "$LOGISTICA" POST /rutas "$(printf \
  '{"camionId":"%s","estado":"PLANIFICADA","fechaOperativa":"%s","destinos":[{"orden":1,"entregas":[{"id":"%s","codigoEntrega":"%s","donacionId":"%s","entidadBeneficiariaId":"%s","entidadBeneficiariaNombre":"%s","direccionDestino":"%s","estado":"PENDIENTE","fechaProgramada":"%s"}]}]}' \
  "$CAMION" "$(date +%F)" "$ENTREGA_ID" "$DONACION" "$DONACION" "$ENTIDAD" "$NOMBRE_ENTIDAD" "$DIRECCION_ENTIDAD" "$(date +%F)")" \
  | campo 1 id)
[ -n "$RUTA" ] || die "La API no devolvió el id de la ruta creada."
api "$LOGISTICA" POST "/rutas/$RUTA/iniciar" '{"identificadorChofer":"chofer-simulado"}' >/dev/null
echo "Ruta $RUTA iniciada con el camión $PATENTE (la donación pasa a EN_TRASLADO)."
echo
echo "Para verlo ingresá como la entidad #$ENTIDAD en  http://localhost:8080/entidad/seguimiento"
echo "o como el donante #${DONANTE_USADO:-?} en  http://localhost:8080/donante/seguimiento"
echo

# --- 4) las posiciones, interpoladas a lo largo del recorrido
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
trap 'echo; echo "Detenido. La ruta $RUTA quedó iniciada (el camión se queda en su última posición)."; exit 0' INT
paso=0
while read -r lat lon; do
  paso=$((paso + 1))
  cuerpo=$(printf '{"rutaId":"%s","identificadorDispositivo":"%s","latitud":%s,"longitud":%s,"velocidadKmH":%s,"fechaHora":"%s"}' \
    "$RUTA" "$DISPOSITIVO" "$lat" "$lon" "$((28 + RANDOM % 17))" "$(TZ=ART3 date +%Y-%m-%dT%H:%M:%S)")
  resp=$(printf '%s' "$cuerpo" | curl -s -w '\n%{http_code}' -X POST -H 'Content-Type: application/json' \
    -H "X-Dispositivo-Clave: $CLAVE_GPS" --data-binary @- "$LOGISTICA/gps/reportes") \
    || die "No se pudo conectar con $LOGISTICA."
  codigo=${resp##*$'\n'}
  [ "$codigo" -lt 400 ] || die "El GPS rechazó el reporte (HTTP $codigo): ${resp%$'\n'*}"
  printf '  %2d/%d  camión en %s, %s\n' "$paso" "$PASOS" "$lat" "$lon"
  if [ "$paso" -lt "$PASOS" ]; then sleep "$CADA"; fi
done < <(puntos)

# --- 5) opcional: la entidad confirma la recepción
if [ "$ENTREGAR" = 1 ]; then
  ADMIN=$(bash scripts/token.sh admin)   # el anterior pudo vencer: duran 5 minutos
  api "$LOGISTICA" POST "/rutas/$RUTA/entregas/$ENTREGA_ID/confirmar-recepcion" >/dev/null
  echo "Recepción confirmada: la entrega y la donación #$DONACION quedaron ENTREGADAS."
else
  echo "Listo. El camión queda en su última posición; con --entregar se confirma también la recepción."
fi
