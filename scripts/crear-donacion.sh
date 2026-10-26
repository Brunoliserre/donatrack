#!/usr/bin/env bash
# Crea donaciones de prueba en el estado que se pida, usando la API real y sus permisos reales.
#
# Uso:  scripts/crear-donacion.sh <estado> [opciones]
#
# Estados:
#   en-deposito          recién cargada en el depósito
#   vencida              marcada como vencida
#   asignada             asignada a una entidad (se crea una necesidad compatible y se corre el matchmaking)
#   lista-para-entregar  asignada y lista para salir
#   en-traslado          en camino
#   entregada            entregada (es la que cuenta en la landing)
#   fallida              entrega fallida: queda registrada en el historial y la donación vuelve al depósito
#   todos                una donación en cada estado
#
# Opciones:
#   --donante ID         id del donante (por defecto el primero; si no hay ninguno, se crea uno)
#   --entidad ID         id de la entidad destino (por defecto la primera; si no hay ninguna, se crea una)
#   --cantidad N         cantidad de unidades del bien (por defecto 3)
#   --descripcion TXT    descripción del bien (por defecto "Sillas de prueba")
#   -n N                 cuántas donaciones crear de ese estado (por defecto 1)
#   --solo-id            imprime únicamente el id de cada donación creada (el resto va por stderr); para otros scripts
#   -h, --ayuda          muestra esta ayuda
#
# Requisitos: el stack levantado y, en el .env, una persona administradora (ver scripts/seed-admin.sh):
#   AUTH_ADMIN_EMAIL, AUTH_ADMIN_PASSWORD, AUTH_ADMIN_BUSINESS_ID y AUTH_WEB_CLIENT_SECRET.
# Necesita bash, curl, awk y openssl (vienen con Git Bash). Para las URLs se pueden usar DONACIONES_URL,
# AUTH_URL y WEB_URL si el stack no está en localhost.
#
# Las acciones se hacen con el token de la persona administradora (cargar, asignar y cambiar el estado), igual
# que desde la aplicación. Solo crear un donante o una entidad que no existan usa el token de servicio.
# Ojo: la landing cuenta "entidades beneficiadas" desde las rutas de logística; este script solo crea
# donaciones, así que esa cifra no cambia (la de "donaciones entregadas" y "bienes distribuidos" sí).
set -eEuo pipefail
shopt -s inherit_errexit 2>/dev/null || true
# Si algo falla sin mensaje propio, al menos se sabe dónde se detuvo (en vez de cortar en silencio).
# MARCA se llena cuando ya se explicó el error, para no repetirlo desde cada subshell.
MARCA=$(mktemp); trap 'rm -f "$MARCA"' EXIT
trap '[ -s "$MARCA" ] || echo "  (el script se detuvo en la línea $LINENO)" >&2' ERR
cd "$(dirname "$0")/.."
source scripts/_env.sh

DONACIONES="${DONACIONES_URL:-http://localhost:8081}"
ADMIN_ID="${ADMIN_ID:-${AUTH_ADMIN_BUSINESS_ID:-}}"
ESTADOS="en-deposito vencida asignada lista-para-entregar en-traslado entregada fallida"
# Subcategoría propia de las pruebas: el matchmaking solo considera necesidades de la misma subcategoría, así las
# necesidades de otros datos no se mezclan con las de este script.
SUBCATEGORIA='{"nombre":"Mobiliario de prueba","categoria":{"nombre":"Muebles","sabeEstado":true},"esPerecedera":false}'

die() { echo "$*" >&2; echo x > "$MARCA"; exit 1; }
uso() { sed -n '2,/^set -euo/p' "$0" | sed '$d' | sed 's/^# \{0,1\}//'; }
numero() { [[ "$2" =~ ^[0-9]+$ ]] && [ "$2" -gt 0 ] || die "$1 debe ser un número entero positivo (recibí '$2')."; }
json_texto() { local s=$1; s=${s//\\/\\\\}; s=${s//\"/\\\"}; printf '%s' "$s"; }
id_raiz() { awk -v nivel="$1" -f scripts/id-raiz.awk; }   # nivel 1: objeto; nivel 2: primer objeto de un arreglo

ESTADO=""; DONANTE=""; ENTIDAD=""; CANTIDAD=3; DESCRIPCION="Sillas de prueba"; VECES=1; SOLO_ID=0
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--ayuda) uso; exit 0 ;;
    --solo-id)     SOLO_ID=1; shift ;;
    --donante)     [ $# -ge 2 ] || die "Falta el valor de --donante."; numero --donante "$2"; DONANTE=$2; shift 2 ;;
    --entidad)     [ $# -ge 2 ] || die "Falta el valor de --entidad."; numero --entidad "$2"; ENTIDAD=$2; shift 2 ;;
    --cantidad)    [ $# -ge 2 ] || die "Falta el valor de --cantidad."; numero --cantidad "$2"; CANTIDAD=$2; shift 2 ;;
    --descripcion) [ $# -ge 2 ] || die "Falta el valor de --descripcion."; DESCRIPCION=$2; shift 2 ;;
    -n)            [ $# -ge 2 ] || die "Falta el valor de -n."; numero -n "$2"; VECES=$2; shift 2 ;;
    -*) die "Opción desconocida: $1 (probá --ayuda)." ;;
    *)  [ -z "$ESTADO" ] || die "Se indicó más de un estado ('$ESTADO' y '$1')."; ESTADO=$1; shift ;;
  esac
done
[ -n "$ESTADO" ] || { uso >&2; exit 1; }
case " $ESTADOS todos " in *" $ESTADO "*) ;; *) die "Estado desconocido: '$ESTADO'. Estados: $ESTADOS todos." ;; esac
[ -n "$ADMIN_ID" ] || die "Falta AUTH_ADMIN_BUSINESS_ID en el .env: corré scripts/seed-admin.sh y seguí sus instrucciones."

ADMIN=$(bash scripts/token.sh admin)
SERVICIO=""

# api METODO RUTA [CUERPO] -> imprime la respuesta; si el HTTP es >= 400 corta con el detalle. Usa el token de la
# persona administradora, o el de servicio si TOKEN_DE=servicio.
api() {
  local metodo=$1 ruta=$2 cuerpo=${3:-} token=$ADMIN args=() resp codigo
  if [ "${TOKEN_DE:-}" = servicio ]; then
    [ -n "$SERVICIO" ] || SERVICIO=$(bash scripts/token.sh servicio)
    token=$SERVICIO
  fi
  # El cuerpo va por stdin y no como argumento: en Windows curl.exe recodifica los argumentos y las tildes
  # llegan como bytes inválidos (la API responde 400). Por stdin pasan intactos.
  [ -z "$cuerpo" ] || args=(--data-binary @-)
  resp=$(printf '%s' "$cuerpo" | curl -s -w '\n%{http_code}' -X "$metodo" -H "Authorization: Bearer $token" \
    -H 'Content-Type: application/json' ${args[@]+"${args[@]}"} "$DONACIONES$ruta") \
    || die "No se pudo conectar con $DONACIONES (¿está levantado el stack?)."
  codigo=${resp##*$'\n'}; resp=${resp%$'\n'*}
  if [ "$codigo" -ge 400 ]; then
    local ayuda=""
    case "$codigo" in
      401) ayuda=" (token inválido o vencido: duran 5 minutos)" ;;
      403) ayuda=" (sin permiso; si es una carga o marcar vencida, ADMIN_ID debe ser el id de la cuenta administradora que inició sesión)" ;;
    esac
    die "Error HTTP $codigo en $metodo $ruta: ${resp:0:300}$ayuda"
  fi
  printf '%s' "$resp"
}

resolver_donante() {
  [ -z "$DONANTE" ] || return 0
  DONANTE=$(api GET /donantes | id_raiz 2)
  [ -z "$DONANTE" ] || return 0
  DONANTE=$(TOKEN_DE=servicio api POST /donantes "$(printf \
    '{"tipoDonante":"HUMANO","nombreRazonSocial":"Donante de prueba","documento":%s,"tipoDocumento":"DNI","direccion":"Calle Falsa 123","genero":"Otro"}' \
    $((90000000 + RANDOM)))" | id_raiz 1)
  echo "No había donantes: se creó el donante de prueba #$DONANTE." >&2
}

resolver_entidad() {
  [ -z "$ENTIDAD" ] || return 0
  ENTIDAD=$(api GET /entidades-beneficiarias | id_raiz 2)
  [ -z "$ENTIDAD" ] || return 0
  ENTIDAD=$(TOKEN_DE=servicio api POST /entidades-beneficiarias \
    '{"razonSocial":"Comedor de prueba","direccion":"Av. Medrano 951, CABA"}' | id_raiz 1)
  echo "No había entidades: se creó la entidad de prueba #$ENTIDAD." >&2
}

cargar() {   # imprime el id de la donación creada (queda EN_DEPOSITO)
  api POST "/administradores/$ADMIN_ID/carga-donacion/$DONANTE" "$(printf \
    '{"descripcion":"Donación de prueba (script)","bienes":[{"descripcion":"%s","foto":"","cantidad":%s,"unidadMedida":{"nombre":"UNIDAD"},"subcategoria":%s,"usado":false}]}' \
    "$(json_texto "$DESCRIPCION")" "$CANTIDAD" "$SUBCATEGORIA")" | id_raiz 2
}

asignar() {   # necesidad compatible en la entidad -> matchmaking -> confirmar la asignación
  local donacion=$1 necesidad
  # Pide exactamente lo que se dona: al asignarla queda satisfecha y deja de ser candidata. Si quedaran necesidades
  # abiertas se irían acumulando y, pasadas 10, el matchmaking (top 10 de cada algoritmo) dejaría afuera a las nuevas.
  necesidad=$(api POST "/necesidades/entidad/$ENTIDAD/extraordinaria" "$(printf \
    '{"descripcion":"Necesidad de prueba (script)","cantidadRequerida":%s,"subcategoria":%s}' \
    "$CANTIDAD" "$SUBCATEGORIA")" | id_raiz 1)
  [ -n "$necesidad" ] || die "No se pudo crear la necesidad en la entidad #$ENTIDAD."
  api POST "/donaciones/$donacion/ejecutar-matchmaking" >/dev/null
  api POST "/donaciones/$donacion/confirmar-asignacion/$necesidad" >/dev/null
}

estado_esperado() {
  case "$1" in
    en-deposito) echo EN_DEPOSITO ;;           vencida) echo VENCIDA ;;
    asignada) echo ASIGNACION_REALIZADA ;;     lista-para-entregar) echo LISTO_PARA_ENTREGAR ;;
    en-traslado) echo EN_TRASLADO ;;           entregada) echo ENTREGADA ;;
    fallida) echo EN_DEPOSITO ;;   # ENTREGA_FALLIDA es de paso: la donación vuelve al depósito
  esac
}

crear() {   # crear ESTADO -> deja una donación en ese estado y la verifica
  local estado=$1 id real destino
  id=$(cargar)
  [ -n "$id" ] || die "La API no devolvió el id de la donación creada."
  case "$estado" in
    vencida) api POST "/administradores/$ADMIN_ID/marcar-vencida/$id" '{"justificacion":"Vencida (script de prueba)"}' >/dev/null ;;
    asignada|lista-para-entregar|en-traslado|entregada|fallida) asignar "$id" ;;
  esac
  case "$estado" in lista-para-entregar|en-traslado|entregada|fallida) api POST "/donaciones/$id/lista-para-entregar" >/dev/null ;; esac
  case "$estado" in en-traslado|entregada|fallida) api POST "/donaciones/$id/iniciar-traslado" >/dev/null ;; esac
  case "$estado" in
    entregada) api POST "/donaciones/$id/confirmar-entrega" >/dev/null ;;
    fallida)   api POST "/donaciones/$id/reportar-entrega-fallida" '{"justificacion":"Nadie en el domicilio (script de prueba)"}' >/dev/null ;;
  esac
  # No se confía en que la API hizo lo pedido: se vuelve a leer la donación y se compara.
  local lectura; lectura=$(api GET "/donaciones/$id")
  real=$(printf '%s' "$lectura" | grep -o '"estado":{"tipo":"[A-Z_]*"}' | head -1 | sed 's/.*"tipo":"\([A-Z_]*\)".*/\1/' || true)
  [ "$real" = "$(estado_esperado "$estado")" ] \
    || die "La donación #$id quedó en '${real:-?}' y se esperaba '$(estado_esperado "$estado")'."
  # Sin entidad el campo viene en null: grep no encuentra nada y eso no es un error.
  if [ "$estado" = fallida ]; then   # el estado actual no la distingue de una recién cargada: se mira el historial
    local historial; historial=$(api GET "/donaciones/$id/historial")
    [[ "$historial" == *'"estadoNuevo":"ENTREGA_FALLIDA"'* ]] \
      || die "La donación #$id no tiene la entrega fallida en su historial."
    real="$real (con entrega fallida)"
  fi
  destino=$(printf '%s' "$lectura" | grep -o '"entidadBeneficiariaDestino":"[^"]*"' | head -1 | sed 's/.*:"\(.*\)"/\1/' || true)
  local resumen
  resumen=$(printf 'Donación #%-4s %-22s donante #%s%s' "$id" "$real" "$DONANTE" "${destino:+  -> $destino}")
  if [ "$SOLO_ID" = 1 ]; then echo "$resumen" >&2; echo "$id"; else echo "$resumen"; fi
}

resolver_donante
case "$ESTADO" in todos|asignada|lista-para-entregar|en-traslado|entregada|fallida) resolver_entidad ;; esac

lista=$ESTADO; [ "$ESTADO" != todos ] || lista=$ESTADOS
for estado in $lista; do
  for ((i = 0; i < VECES; i++)); do crear "$estado"; done
done
[ "$SOLO_ID" = 1 ] || echo "Listo. Podés verlas en las pantallas de la administración o con: curl -H \"Authorization: Bearer \$(scripts/token.sh admin)\" $DONACIONES/donaciones"
