# Scripts de desarrollo

Para probar el sistema con datos sin pasar por la interfaz. Son `bash` (en Windows, Git Bash) y necesitan
`curl`, `awk` y `openssl`, que vienen con Git Bash.

| Script | Para qué |
|---|---|
| `seed-admin.sh` | Crea la persona administradora (la primera no se puede crear por la API). |
| `token.sh` | Imprime un token para usar en tus propios `curl`. |
| `crear-donacion.sh` | Crea donaciones en el estado que pidas. |
| `probar-planificacion.sh` | Prepara administrador, donaciones asignadas, camión y chofer para planificar desde Admin. |
| `simular-camion.sh` | Pone un camión en camino y manda su GPS, para ver el mapa de seguimiento. |
| `seed-demo-fotos.sh` | Prepara una entidad y una entrega en traslado para cargar y publicar fotos. |

## Primera vez

1. Levantar el stack: `docker compose up -d`.
2. Crear la administradora: `scripts/seed-admin.sh`. Muestra tres líneas para el `.env`
   (`AUTH_ADMIN_EMAIL`, `AUTH_ADMIN_PASSWORD`, `AUTH_ADMIN_BUSINESS_ID`). Agregarlas y recrear el auth:
   `docker compose up -d auth-service`.
3. El `.env` también necesita `AUTH_WEB_CLIENT_SECRET` y `AUTH_SERVICE_CLIENT_SECRET` (ya los exige el compose).

## Crear donaciones

```bash
scripts/crear-donacion.sh entregada            # una donación entregada (la que cuenta en la landing)
scripts/crear-donacion.sh todos                # una en cada estado
scripts/crear-donacion.sh asignada -n 3        # tres asignadas
scripts/crear-donacion.sh entregada --donante 2 --entidad 2 --cantidad 10 --descripcion "Camperas"
scripts/crear-donacion.sh --ayuda
```

Estados: `en-deposito`, `vencida`, `asignada`, `lista-para-entregar`, `en-traslado`, `entregada`, `fallida`.

Cosas que conviene saber:

- **`fallida` termina en `EN_DEPOSITO`.** Es lo que hace el dominio: la entrega fallida queda en el historial
  (`EN_TRASLADO -> ENTREGA_FALLIDA -> EN_DEPOSITO`) y la donación vuelve al depósito para reasignarse. El script
  comprueba que la falla esté en el historial.
- **Si no hay donantes o entidades**, el script crea uno de prueba. Con `--donante` y `--entidad` se eligen.
- **Para asignar crea una necesidad** en la entidad, de una subcategoría propia ("Mobiliario de prueba") y por la misma
  cantidad que se dona, así queda satisfecha y no se acumulan necesidades abiertas (el matchmaking solo muestra las
  10 mejores de cada algoritmo, y una necesidad que empata con más de 10 anteriores quedaría afuera).
- **Verifica el resultado:** al terminar vuelve a leer la donación y falla si no quedó en el estado pedido.
- **La landing:** suben "donaciones entregadas" y "bienes distribuidos". "Entidades beneficiadas" sale de las rutas de
  logística, y este script no las crea.

## Simular un camión (mapa de seguimiento)

Las pantallas `/donante/seguimiento` y `/entidad/seguimiento` muestran en un mapa el camión que trae las entregas de
la persona. Sin reportes GPS no hay nada que dibujar, y no hay otra forma práctica de generarlos:

```bash
scripts/simular-camion.sh                       # 24 posiciones, una cada 5 segundos
scripts/simular-camion.sh --pasos 60 --cada 2   # más largo y más rápido
scripts/simular-camion.sh --entidad 2           # hacia otra entidad
scripts/simular-camion.sh --entregar            # al final, la entidad confirma la recepción
```

Hace, con la API real: crea una donación `lista-para-entregar` hacia la entidad, arma una ruta con el camión de
la simulación y una entrega de esa donación, la **inicia** (la donación pasa a `EN_TRASLADO`) y manda las posiciones
por un recorrido de Buenos Aires (Puerto Madero a Caballito). Al empezar imprime con qué cuenta ingresar para verlo:
la de la entidad (o el donante) cuyo id figura en el mensaje.

- **El camión es propio** (patente `SIM001`, dispositivo `SIM-GPS-001`): la primera vez se crea y después se
  reutiliza. Los reportes tienen que ser del dispositivo de su camión, así que no se puede usar uno cualquiera.
- **Cada GPS se autentica con una clave** propia, en el header `X-Dispositivo-Clave`. La clave se genera al dar de
  alta el camión con GPS (o con `POST /camiones/{id}/dispositivo-gps/clave`) y se muestra una sola vez; logística
  guarda solo su hash. El simulador le genera una clave nueva a su camión en cada corrida. Sin la clave correcta,
  `/gps/reportes` responde 401. Desde la web, en *Camiones* se carga el GPS y se genera o regenera la clave.
- **Cada corrida deja una ruta iniciada** (y una donación en tránsito o entregada). Con `--entregar` la ruta
  sigue `INICIADA` y la entrega queda `ENTREGADA`; sin él, el camión queda en su última posición.
- **La hora de los reportes va en hora de Argentina** (UTC-3), la zona en la que corren los servicios (`TZ` en
  `docker-compose.yaml`). Los campos de fecha del sistema no llevan zona, así que todos los servicios y quien los
  consulta tienen que estar en la misma; el servidor exige que el reporte sea de hace menos de 10 minutos.
- **Configuración regional en español:** con coma decimal (`es_AR`) `awk` lee y escribe mal los decimales y el JSON
  queda inválido. Los scripts fuerzan `LC_ALL=C` en ese paso; si agregás cálculos numéricos con `awk`, hacé lo mismo.
- Con `--solo-id`, `crear-donacion.sh` imprime únicamente el id de la donación (el resto va por stderr); es lo que
  usa el simulador.

## Planificar las rutas

Las rutas salen de planificar las donaciones **asignadas** con los camiones: todos los días a las 3:00, o con
*Planificar ahora* en Admin → Rutas. Cada entrega lleva adónde va (la dirección y la ubicación de la entidad) y cuánto
ocupa (el peso y el volumen que se cargan con cada bien; si se dejan vacíos se estiman: 1 kg y 0,02 m³ por unidad).

- **La ubicación de la entidad** se obtiene de su dirección con Georef, la API pública de direcciones del gobierno. Lo
  que va después de la coma se toma como provincia (`Av. Corrientes 1234, CABA`); sin provincia se busca en CABA. Las
  entidades viejas se ubican solas al arrancar donaciones. Si Georef no encuentra la dirección, la entidad queda sin
  ubicación y sus donaciones no se planifican (*Planificar ahora* lo avisa): corregir la dirección de la entidad.
- **`PLANIFICADOR_MODO`** en el `.env`:
  - `externo` (por defecto): el proveedor de la cátedra. Recibe el pedido y devuelve el resultado **por webhook** a la
    URL de callback registrada para el grupo (`http://localhost:8084/webhook`), que desde internet no se alcanza. Para
    probarlo en local hace falta un túnel público, por ejemplo `cloudflared tunnel --url http://localhost:8084`, y
    registrar el grupo con esa URL + `/webhook` (`POST /api/v1/groups` del proveedor, que da otras claves).
  - `simulado`: arma las rutas en el momento (reparte respetando la capacidad de los camiones y ordena las paradas por
    cercanía) y las procesa igual que si hubieran llegado por webhook. Para la demo y el desarrollo local.
- Para cambiar de modo: editar el `.env` y `docker compose up -d logistica-service`.
- Lo que no entra en ningún camión queda asignado y lo toma la próxima planificación.

### Prueba automatizada local

El siguiente script prepara una prueba para ejecutar manualmente *Planificar ahora*: crea donaciones en
`ASIGNACION_REALIZADA`, un camión libre y un chofer asignado a ese camión. No invoca el planificador ni crea rutas:
el administrador debe iniciar el proceso desde la pantalla de rutas.

```bash
bash scripts/probar-planificacion.sh
```

Acepta `-n N`, `--entidad ID` y `--donante ID`. La entidad debe tener coordenadas válidas; el script las verifica.
Una ruta `PLANIFICADA` aún no tiene chofer iniciador: el chofer asignado al camión debe iniciarla desde *Mis rutas*.

## Los mismos pasos a mano, con curl

Para entender qué hace el script o probar una sola llamada. Los tokens duran 5 minutos.

```bash
ADMIN=$(scripts/token.sh admin)         # persona administradora (hace el login OIDC por detrás)
H=(-H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json")
API=http://localhost:8081
ID_ADMIN=1                               # AUTH_ADMIN_BUSINESS_ID del .env
```

```bash
# 1) Cargar la donación en el depósito (solo una persona administradora, y solo con su propio id)
curl -s "${H[@]}" -X POST $API/administradores/$ID_ADMIN/carga-donacion/1 -d '{
  "descripcion": "Donacion de prueba",
  "bienes": [{ "descripcion": "Sillas", "foto": "", "cantidad": 3, "unidadMedida": { "nombre": "UNIDAD" },
    "subcategoria": { "nombre": "Mobiliario de prueba", "categoria": { "nombre": "Muebles", "sabeEstado": true }, "esPerecedera": false },
    "usado": false }]
}'
# La respuesta es un arreglo; el id de la donación es el "id" del objeto de primer nivel (los demás son de bienes/donante).

# 2) Una necesidad compatible en una entidad (misma subcategoría; la cantidad se pone igual a la donada)
curl -s "${H[@]}" -X POST $API/necesidades/entidad/1/extraordinaria -d '{
  "descripcion": "Sillas para el comedor", "cantidadRequerida": 3,
  "subcategoria": { "nombre": "Mobiliario de prueba", "categoria": { "nombre": "Muebles", "sabeEstado": true }, "esPerecedera": false }
}'

# 3) Asignar: primero el matchmaking, después confirmar la asignación a la necesidad
curl -s "${H[@]}" -X POST $API/donaciones/ID_DONACION/ejecutar-matchmaking
curl -s "${H[@]}" -X POST $API/donaciones/ID_DONACION/confirmar-asignacion/ID_NECESIDAD

# 4) Avanzar el estado (las puede hacer una persona administradora o el token de servicio)
curl -s "${H[@]}" -X POST $API/donaciones/ID_DONACION/lista-para-entregar
curl -s "${H[@]}" -X POST $API/donaciones/ID_DONACION/iniciar-traslado
curl -s "${H[@]}" -X POST $API/donaciones/ID_DONACION/confirmar-entrega
#    o bien: curl -s "${H[@]}" -X POST $API/donaciones/ID_DONACION/reportar-entrega-fallida -d '{"justificacion":"Nadie en casa"}'

# Marcar vencida desde el depósito
curl -s "${H[@]}" -X POST $API/administradores/$ID_ADMIN/marcar-vencida/ID_DONACION -d '{"justificacion":"Vencida"}'
```

**En Windows (Git Bash) no pongas tildes ni eñes en los `curl` con `-d`:** `curl.exe` recodifica los argumentos y la
API responde `400 Bad Request` (con el mismo texto sin tilde da 200). Para texto con acentos mandá el cuerpo por stdin:

```bash
printf '%s' '{"descripcion":"Donación de prueba", ...}' | curl -s "${H[@]}" -X POST $API/... --data-binary @-
```

`scripts/crear-donacion.sh` ya lo hace así, por eso acepta `--descripcion "Sillón para niños"` sin problemas.

## Probar evidencias fotográficas

Con el stack levantado y la cuenta administradora configurada, ejecutar:

```bash
scripts/seed-demo-fotos.sh
```

El script crea o reutiliza una entidad de demostración y deja una entrega en traslado. Se ingresa con las credenciales
que muestra el script, se cargan imágenes desde **Donaciones asignadas**, se confirma la recepción y se elige cuáles
publicar en la galería del landing.

Qué rol puede cada cosa (ver `ResourceServerConfig` de donaciones): cargar, asignar y marcar vencida son de la
persona administradora; **crear donantes y entidades por la API es solo del token de servicio**
(`scripts/token.sh servicio`), que es lo que usa el auth-service al registrar a alguien.
