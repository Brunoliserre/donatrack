# DonaTrack

Plataforma para gestionar donaciones de punta a punta: desde que una persona dona un bien hasta que la entidad
beneficiaria confirma que lo recibió. Asigna cada donación a la necesidad más compatible, planifica las rutas de
reparto, muestra el camión en un mapa y reconoce a quienes donan con misiones, insignias y un ranking mensual.

Trabajo Práctico Anual de **Diseño de Sistemas** (UTN FRBA, 2026), hecho en equipo.

<!-- Capturas: guardarlas en docs/capturas/ y descomentar
![Portada](docs/capturas/portada.png)
![Seguimiento del camión en el mapa](docs/capturas/seguimiento.png)
-->

## Qué puede hacer cada rol

| Rol | Funciones |
| --- | --- |
| **Donante** | Ver sus donaciones y su historial, seguir el camión en el mapa, completar misiones y ganar insignias |
| **Entidad beneficiaria** | Publicar necesidades, seguir las entregas, confirmar la recepción y cargar fotos |
| **Administración** | Registrar donaciones, asignarlas, planificar rutas y gestionar camiones y choferes |
| **Chofer** | Ver sus rutas e iniciarlas |

## Arquitectura

Cinco servicios y una aplicación web. Cada servicio tiene su propia base y se comunican por HTTP.

```mermaid
flowchart LR
  N[Navegador] --> W[web-service<br/>Thymeleaf]
  N --> A[auth-service<br/>OAuth2 / OIDC]
  W --> D[donaciones-service]
  W --> L[logistica-service]
  W --> I[incentivos-service]
  W --> T[notificaciones-service]
  L --> D
  I --> D
  D --> T
  L --> T
  I --> T
  D --> M1[(MySQL)]
  I --> M2[(MySQL)]
  T --> M3[(MySQL)]
  L --> M4[(MongoDB)]
  L --> S[(MinIO<br/>fotos)]
  L <--> P[Planificador<br/>externo]
```

| Servicio | Puerto | Responsabilidad |
| --- | --- | --- |
| `web-service` | 8080 | Interfaz web, con Thymeleaf |
| `donaciones-service` | 8081 | Donantes, entidades, donaciones, necesidades y asignación |
| `notificaciones-service` | 8082 | Avisos por email, SMS y WhatsApp, y campanita en la web |
| `incentivos-service` | 8083 | Misiones, insignias y ranking mensual |
| `logistica-service` | 8084 | Camiones, choferes, rutas, GPS y fotos de las entregas |
| `auth-service` | 8085 | Cuentas, inicio de sesión y emisión de tokens |

## Stack

**Java 21** · **Spring Boot** · **Spring Security** (OAuth2 / OIDC) · **Spring Data** JPA y MongoDB · **MySQL** ·
**MongoDB** · **MinIO** · **Thymeleaf** · **GraphQL** · **Swagger** (OpenAPI) · **JUnit** · **Docker Compose**

## Lo más interesante

- **Autorización por rol y por dueño.** Donde corresponde, tener el rol no alcanza: el id del recurso de la ruta tiene que
  coincidir con el del token.
- **Inicio de sesión con OAuth2.** La web usa Authorization Code con PKCE y los servicios se autentican entre sí con
  Client Credentials. También se puede entrar con Google.
- **Asignación con varios algoritmos.** Cada algoritmo arma su propio ranking de necesidades y se proponen las que
  aparecen entre las diez mejores de todos. Para sumar un criterio alcanza con implementar una interfaz (*Strategy*).
- **Ciclo de vida de la donación con *State*.** Cada estado define qué transiciones admite. Una inválida responde `409`.
- **Planificación asincrónica.** El proveedor externo recibe el pedido y devuelve las rutas por un webhook firmado con
  HMAC. Para trabajar en local hay un planificador simulado que procesa el resultado por el mismo camino.
- **GPS con clave por dispositivo.** Cada camión tiene su clave, que se muestra una sola vez. Se guarda solo su hash.

## Cómo correrlo

Necesitás Docker con Docker Compose y Bash. La primera vez tarda, porque compila todos los servicios.

**1. Creá el `.env`:**

```bash
cp .env.example .env
```

Completá estas variables. Para generar cada secreto podés usar `openssl rand -hex 32`:

| Variable | Valor |
| --- | --- |
| `MYSQL_ROOT_PASSWORD`, `MYSQL_PASSWORD` | Las contraseñas que quieras |
| `AUTH_WEB_CLIENT_SECRET`, `AUTH_SERVICE_CLIENT_SECRET` | Dos secretos distintos, de 32 a 72 caracteres |
| `PLANIFICADOR_API_KEY`, `PLANIFICADOR_CLIENT_SECRET` | Cualquier texto, si usás el modo simulado |
| `PLANIFICADOR_MODO` | `simulado` (está dos veces en el archivo: dejá una sola) |
| `SEED_DEMO` | `true`, para cargar datos de demostración |

**2. Levantá todo:**

```bash
docker compose up -d --build
```

**3. Creá la cuenta de administración:**

```bash
bash scripts/seed-admin.sh
```

El script muestra tres líneas para agregar al `.env`. Después, recreá el servicio de autenticación:

```bash
docker compose up -d auth-service
```

La web queda en **http://localhost:8080** y los correos de prueba se ven en http://localhost:8025.

Para simular un camión en movimiento y verlo en el mapa: `bash scripts/simular-camion.sh`. El resto de los scripts está
en [scripts/README.md](scripts/README.md).

## Tests

Cada servicio se prueba por separado. Por ejemplo:

```bash
mvn -f donaciones-service/pom.xml test
```

## Equipo

<!-- Completar nombres y links a GitHub -->
- **Bruno Liserre** ([@Brunoliserre](https://github.com/Brunoliserre))
- **Mateo González**
- **Pedro Camicia**
- **Ramiro Álvarez**
- **Noelia Aversa**
- **Juan García**

### Mi parte

<!-- Bruno: revisar y borrar lo que no corresponda -->
- **Seguridad:** autorización por rol y por dueño del recurso, ingreso con Google y recuperación de contraseña.
- **Logística:** migración a MongoDB, integración con el planificador externo y su webhook, rutas, choferes y GPS.
- **Notificaciones:** envío por email, SMS y WhatsApp, y campanita en la web.
