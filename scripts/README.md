# Scripts de desarrollo

Para probar el sistema con datos sin pasar por la interfaz. Son `bash` (en Windows, Git Bash) y necesitan
`curl`, `awk` y `openssl`, que vienen con Git Bash.

| Script | Para qué |
|---|---|
| `seed-admin.sh` | Crea la persona administradora (la primera no se puede crear por la API). |
| `token.sh` | Imprime un token para usar en tus propios `curl`. |
| `crear-donacion.sh` | Crea donaciones en el estado que pidas. |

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

Qué rol puede cada cosa (ver `ResourceServerConfig` de donaciones): cargar, asignar y marcar vencida son de la
persona administradora; **crear donantes y entidades por la API es solo del token de servicio**
(`scripts/token.sh servicio`), que es lo que usa el auth-service al registrar a alguien.
