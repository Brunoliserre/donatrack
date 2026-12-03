package ar.edu.utn.frba.dds.web;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Servidor HTTP real de prueba: ejercita URL, JSON y deserialización de los clientes. */
final class ApiFixture implements AutoCloseable {
    static final class Request {
        private final String method;
        private final String path;
        private final String query;
        private final String body;
        private final String authorization;
        private final String contentType;

        Request(String method, String path, String query, String body, String authorization,
                String contentType) {
            this.method = method;
            this.path = path;
            this.query = query;
            this.body = body;
            this.authorization = authorization;
            this.contentType = contentType;
        }

        String method() { return method; }
        String path() { return path; }
        String query() { return query; }
        String body() { return body; }
        String authorization() { return authorization; }
        String contentType() { return contentType; }
    }
    static final String IMPORT_JOB_ID = "11111111-1111-1111-1111-111111111111";
    static final String IMPORT_PENDING_JOB_ID = "22222222-2222-2222-2222-222222222222";
    final List<Request> requests = new CopyOnWriteArrayList<>();
    volatile boolean unavailable;
    volatile boolean empty;
    /** El seguimiento GPS de las rutas responde 503, sin que falle el resto de logística. */
    volatile boolean seguimientoCaido;
    /** El camión existe pero todavía no reportó ninguna posición. */
    volatile boolean seguimientoSinUbicacion;
    /** /rutas suma una ruta PLANIFICADA (la que el chofer puede iniciar). */
    volatile boolean rutaPlanificada;
    /** El chofer de la sesión todavía no tiene camión asignado. */
    volatile boolean choferSinCamion;
    /** Los cambios de estado de donaciones responden 409: el dominio rechaza la transición. */
    volatile boolean transicionInvalida;
    /** /donaciones devuelve la donación todavía en depósito. */
    volatile boolean donacionEnDeposito;
    /** La ruta en curso del fixture ya terminó (todas sus entregas resueltas). */
    volatile boolean rutaTerminada;
    volatile boolean fotosDeEvidencia;
    /** "Planificar ahora" falla porque el planificador externo no responde (logística devuelve 409). */
    volatile boolean planificadorCaido;
    /** El matchmaking no encuentra ninguna necesidad compatible. */
    volatile boolean rankingVacio;
    volatile boolean rankingMensualVacio;
    private final HttpServer server;

    ApiFixture() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            requests.add(new Request(method, path, exchange.getRequestURI().getQuery(),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
                    exchange.getRequestHeaders().getFirst("Authorization"),
                    exchange.getRequestHeaders().getFirst("Content-Type")));
            int status = unavailable || path.contains("/999/") || (seguimientoCaido && path.endsWith("/seguimiento")) ? 503
                    : transicionInvalida && method.equals("POST") && path.matches("/donaciones/[0-9]+/[a-z-]+") ? 409
                    : planificadorCaido && path.equals("/planificaciones/ahora") ? 409
                    : isImportStart(method, path) ? 202 : 200;
            String body = status == 503 || status == 409 ? "{\"internalSecret\":\"must-not-be-rendered\"}"
                    : empty ? (path.equals("/public/landing") ? "{}" : "[]") : response(method, path);
            if (status == 200 && !empty && path.equals("/donaciones")
                    && "estado=ENTREGADA".equals(exchange.getRequestURI().getQuery())) {
                body = "[" + DONACION.replace("ASIGNACION_REALIZADA", "ENTREGADA")
                        .replace("\"campoAdicional\":\"compatible\"", "\"historialEstados\":[{\"fecha\":\""
                                + java.time.LocalDate.now() + "\",\"estadoNuevo\":\"ENTREGADA\"}]") + "]";
            }
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    String url() { return "http://127.0.0.1:" + server.getAddress().getPort(); }
    @Override public void close() { server.stop(0); }

    private static boolean isImportStart(String method, String path) {
        return method.equals("POST") && path.matches("/administradores/\\d+/importar-donantes");
    }

    private static boolean isImportStatus(String method, String path) {
        return method.equals("GET") && path.matches("/administradores/\\d+/importar-donantes/[0-9a-fA-F-]+");
    }

    private String response(String method, String path) {
        if (isImportStart(method, path)) return importStart();
        if (isImportStatus(method, path)) {
            return path.endsWith(IMPORT_PENDING_JOB_ID) ? importPending() : importCompleted();
        }
        if (method.equals("POST") && path.equals("/camiones/cam1/dispositivo-gps/clave")) {
            return """
                    {"id":"cam1","patente":"AA123BB","capacidadVolumen":20.0,"altura":3.2,"capacidadCarga":2000.0,
                     "identificadorGps":"GPS-AA","gpsConClave":true,"claveDispositivo":"clave-regenerada-123"}
                    """;
        }
        if (method.equals("POST") && path.matches("/administradores/[0-9]+/registrar-donante")) {
            return "{\"id\":7,\"nombreRazonSocial\":\"Persona de prueba\",\"tipoDonante\":\"HUMANO\"}";
        }
        if (method.equals("POST") && path.matches("/administradores/[0-9]+/carga-donacion/[0-9]+")) {
            return "[" + DONACION + "," + DONACION.replace("\"id\":10,", "\"id\":11,")
                    .replace("\"nombre\":\"Sillas\"", "\"nombre\":\"Mesas\"").replace("\"cantidad\":6", "\"cantidad\":1") + "]";
        }
        if (method.equals("GET") && path.equals("/notificaciones/mias")) {
            return "[{\"id\":3,\"tipo\":\"ENTREGA_EXITOSA\",\"mensaje\":\"La donación fue entregada\",\"leida\":false,"
                    + "\"fecha\":\"2026-10-20\"}]";
        }
        if (method.equals("POST") && path.equals("/planificaciones/ahora")) {
            return "{\"donaciones\":2,\"camiones\":1,\"sinUbicacion\":1,\"requestIds\":[\"req-1\"]}";
        }
        if (method.equals("POST") && path.equals("/api/choferes")) {
            return "{\"choferId\":8,\"email\":\"nuevo@flota.com\",\"passwordTemporal\":\"Temporal-12345\"}";
        }
        if (method.equals("PUT") && path.equals("/camiones/cam1")) {
            // Como logística: con otro GPS, la respuesta trae la clave nueva del dispositivo.
            String body = requests.get(requests.size() - 1).body();
            boolean otroGps = body.contains("\"identificador\"") && !body.contains("\"GPS-AA\"");
            return """
                    {"id":"cam1","patente":"AA123BB","capacidadVolumen":20.0,"altura":3.2,"capacidadCarga":2000.0,
                     "identificadorGps":%s,"gpsConClave":%s%s}
                    """.formatted(otroGps ? "\"GPS-NUEVO\"" : body.contains("\"GPS-AA\"") ? "\"GPS-AA\"" : "null",
                    body.contains("\"identificador\""), otroGps ? ",\"claveDispositivo\":\"clave-reemplazo-456\"" : "");
        }
        if (!method.equals("GET")) return "{}";
        return switch (path) {
            case "/donaciones" -> "[" + (donacionEnDeposito ? DONACION.replace("ASIGNACION_REALIZADA", "EN_DEPOSITO") : DONACION) + "]";
            case "/donaciones/10" -> DONACION;
            case "/donaciones/20" -> DONACION.replace("\"id\":1,\"nombreRazonSocial\"", "\"id\":2,\"nombreRazonSocial\"");
            case "/donaciones/10/historial" -> """
                    [{"fecha":"2026-10-10","estadoAnterior":"EN_DEPOSITO","estadoNuevo":"ASIGNACION_REALIZADA","justificacion":"Validada"}]
                    """;
            case "/entidades-beneficiarias" -> "[" + ENTIDAD + "]";
            case "/entidades-beneficiarias/1" -> ENTIDAD;
            case "/donantes" -> "[{\"id\":1,\"nombreRazonSocial\":\"Donante real\",\"tipoDonante\":\"HUMANO\",\"tipoDocumento\":\"DNI\",\"documento\":12345678}]";
            case "/donantes/selector" -> "{\"donantes\":[{\"id\":1,\"nombreRazonSocial\":\"Donante real\",\"tipoDonante\":\"HUMANO\",\"tipoDocumento\":\"DNI\",\"documento\":12345678}],\"hayMas\":false}";
            case "/public/landing" -> landing();
            case "/donaciones/10/ranking" -> rankingVacio ? "{\"resultados\":[]}"
                    : "{\"resultados\":[{\"necesidad\":" + NECESIDAD + ",\"score\":0.9,\"posicion\":1}]}";
            case "/rankings/mensual" -> rankingMensualVacio
                    ? "{\"periodo\":\"2026-10\",\"cerrado\":false,\"entradas\":[]}"
                    : """
                    {"periodo":"2026-10","cerrado":false,"entradas":[
                      {"posicion":1,"donanteId":1,"misionesCumplidas":3,"donaciones":5},
                      {"posicion":2,"donanteId":99,"misionesCumplidas":1,"donaciones":2}]}
                    """;
            case "/donantes/1/metricas" -> """
                    {"nombreUsuario":"Donante real","categoriaActual":"SOSTENEDOR","totalDonacionesHistorico":5,
                     "donacionesExitosas":3,"totalBienesDonados":42,"totalOrganizacionesAyudadas":2,
                     "posicionRankingActivos":3,"actividadesMensuales":[
                       {"periodo":"%s","cantidadDonaciones":2,"misionesCumplidas":1},
                       {"periodo":"%s","cantidadDonaciones":3,"misionesCumplidas":0}]}
                    """.formatted(java.time.YearMonth.now().minusMonths(1), java.time.YearMonth.now());
            case "/donantes/1/misiones/estado" -> """
                    [{"orden":1,"nombre":"Primera ayuda","tipo":"DONACIONES_EXITOSAS","categoriaDonante":"COLABORADOR",
                      "estado":"COMPLETADA","progreso":1,"objetivo":1,"meta":1,"distanciaRestante":0,
                      "fechaCumplimiento":"2026-10-10","insignia":"Solidario","descripcion":"Completaste tu primera donación"},
                     {"orden":2,"nombre":"Donacion generosa","tipo":"HABIL_DONADOR","categoriaDonante":"SOSTENEDOR",
                      "estado":"EN_CURSO","progreso":3,"objetivo":5,"meta":6,"distanciaRestante":3,
                      "fechaCumplimiento":null,"insignia":"Multiple","descripcion":"Una donación de más de 5 artículos"},
                     {"orden":3,"nombre":"Racha sostenida","tipo":"RACHA","categoriaDonante":"TRANSFORMADOR",
                      "estado":"BLOQUEADA","progreso":0,"objetivo":3,"meta":3,"distanciaRestante":3,
                      "fechaCumplimiento":null,"insignia":"Constancia","descripcion":"Donaste 3 meses seguidos"}]
                    """;
            case "/donantes/1/insignias" -> """
                    [{"insigniaId":7,"nombre":"Solidario","textoDescriptivo":"Primera donación","fechaObtencion":"2026-10-10","visibleEnPerfil":false,"fechaPublicacion":"2026-10-11","textoPublicacion":"¡Usuario de prueba obtuvo la insignia \\"Solidario\\" en DonaTrack! Primera donación","imagenUrl":"/images/insignia-default.svg"}]
                    """;
            case "/rankings/mensual/destacados" -> """
                    {"periodo":"2026-09","destacados":[
                      {"posicion":1,"nombreUsuario":"Ana Destacada","categoria":"SOSTENEDOR","misionesCumplidas":2,"insigniasVisibles":["Primer aporte"]},
                      {"posicion":2,"nombreUsuario":"Beto Segundo","categoria":"COLABORADOR","misionesCumplidas":1,"insigniasVisibles":[]}]}
                    """;
            case "/metricas/globales" -> """
                    {"totalDonaciones":68,"totalDonantes":9,"donantesPorCategoria":{"COLABORADOR":6,"SOSTENEDOR":3,"TRANSFORMADOR":0},
                     "evolucionMensual":[{"periodo":"%s","donaciones":51,"misionesCumplidas":4}]}
                    """.formatted(java.time.YearMonth.now());
            case "/rutas/ruta1/seguimiento" -> seguimientoSinUbicacion
                    ? "{\"rutaId\":\"ruta1\",\"patenteCamion\":\"AA123BB\",\"ubicacion\":null,\"avance\":0.0}"
                    : """
                    {"rutaId":"ruta1","patenteCamion":"AA123BB","avance":50.0,
                     "ubicacion":{"latitud":-34.6037,"longitud":-58.3816,"velocidadKmH":38.5,"fechaHora":"2026-10-23T15:30:00"}}
                    """;
            case "/categorias" -> """
                    [{"nombre":"Abrigo","sabeEstado":true,"subcategorias":[{"nombre":"Frazadas","esPerecedera":false}]},
                     {"nombre":"Mobiliario","sabeEstado":true,"subcategorias":[{"nombre":"Mesas","esPerecedera":false},{"nombre":"Sillas","esPerecedera":false}]}]
                    """;
            case "/choferes" -> "[" + chofer() + "]";
            case "/choferes/yo" -> chofer();
            case "/camiones/cam1" -> """
                    {"id":"cam1","patente":"AA123BB","capacidadVolumen":20.0,"altura":3.2,"capacidadCarga":2000.0,
                     "identificadorGps":"GPS-AA","gpsConClave":true}
                    """;
            case "/camiones" -> """
                    [{"id":"cam1","patente":"AA123BB","capacidadVolumen":20.0,"altura":3.2,"capacidadCarga":2000.0,
                      "identificadorGps":"GPS-AA","gpsConClave":true},
                     {"id":"cam2","patente":"AC456DE","capacidadVolumen":10.0,"altura":2.5,"capacidadCarga":800.0,
                      "identificadorGps":null,"gpsConClave":false}]
                    """;
            case "/rutas" -> rutas();
            case "/rutas-originales" -> (rutaPlanificada ? """
                    [{"id":"ruta2","camionId":"cam1","estado":"PLANIFICADA","fechaOperativa":"2026-10-24",
                      "destinos":[{"orden":1,"entregas":[
                        {"id":"ent5","codigoEntrega":"ENT-005","donacionId":"50","entidadBeneficiariaId":"3","entidadBeneficiariaNombre":"Comedor Norte","direccionDestino":"Av. Rivadavia 5000","estado":"PENDIENTE"}]}]},
                     {"id":"ruta3","camionId":"cam1","estado":"FINALIZADA","fechaOperativa":"2026-10-01","destinos":[]},
                    """ : "[") + """
                    {"id":"ruta1","camionId":"cam1","estado":"INICIADA","fechaOperativa":"2026-10-20",
                      "identificadorChofer":"7","fechaHoraInicio":"2026-10-20T08:15:00",
                      "destinos":[{"orden":1,"entregas":[
                        {"id":"ent1","codigoEntrega":"ENT-001","donacionId":"10","entidadBeneficiariaId":"1","entidadBeneficiariaNombre":"Escuela real","direccionDestino":"Medrano 951","estado":"EN_TRASLADO","fechaProgramada":"2026-10-20"},
                        {"id":"ent2","codigoEntrega":"ENT-AJENA","donacionId":"99","entidadBeneficiariaId":"2","estado":"PENDIENTE"}]}]}]
                    """;
            default -> "[]";
        };
    }

    /** Con rutaTerminada, la ruta en curso pasa a FINALIZADA con hora de fin y sus entregas quedan resueltas. */
    private String rutas() {
        String rutas = response("GET", "/rutas-originales");
        if (!rutaTerminada) return rutas;
        rutas = rutas.replace("\"estado\":\"INICIADA\"", "\"estado\":\"FINALIZADA\",\"fechaHoraFin\":\"2026-10-20T13:40:00\"")
                .replace("\"estado\":\"EN_TRASLADO\"", "\"estado\":\"ENTREGADA\"")
                .replace("\"donacionId\":\"99\",\"entidadBeneficiariaId\":\"2\",\"estado\":\"PENDIENTE\"",
                        "\"donacionId\":\"99\",\"entidadBeneficiariaId\":\"2\",\"estado\":\"NO_RECIBIDA\"");
        return fotosDeEvidencia
                ? rutas.replace("\"fechaProgramada\":\"2026-10-20\"", "\"fechaProgramada\":\"2026-10-20\",\"fotos\":[{\"id\":\"foto-1\",\"contentType\":\"image/jpeg\",\"tamanioBytes\":100,\"publicada\":false}]")
                : rutas;
    }

    private String chofer() {
        return choferSinCamion
                ? "{\"id\":7,\"nombre\":\"Ana Chofer\",\"email\":\"ana@flota.com\",\"camionId\":null,\"patenteCamion\":null}"
                : "{\"id\":7,\"nombre\":\"Ana Chofer\",\"email\":\"ana@flota.com\",\"camionId\":\"cam1\",\"patenteCamion\":\"AA123BB\"}";
    }

    private static String importStart() {
        return """
                {"id":"%s","estado":"EN_COLA","nombreArchivo":"donantes.csv","totalFilas":2,
                 "filasLeidas":0,"resultado":null,"error":null}
                """.formatted(IMPORT_JOB_ID);
    }

    private static String importPending() {
        return """
                {"id":"%s","estado":"EN_COLA","nombreArchivo":"donantes.csv","totalFilas":2,
                 "filasLeidas":0,"resultado":null,"error":null}
                """.formatted(IMPORT_PENDING_JOB_ID);
    }

    private static String importCompleted() {
        return """
                {"id":"%s","estado":"COMPLETADA","nombreArchivo":"donantes.csv","totalFilas":2,
                 "filasLeidas":2,"resultado":{"procesados":2,"creados":1,"actualizados":1,
                 "omitidos":0,"errores":[]},"error":null}
                """.formatted(IMPORT_JOB_ID);
    }

    private static String landing() {
        return """
                {"donacionesEntregadas":1,"bienesDistribuidos":6,"donantesRegistrados":1,
                 "fechasIncompletas":false,
                 "recientes":[{"descripcion":"Sillas para aula","categoria":"Mobiliario","destino":"Escuela real","fecha":"%s"}],
                 "mapa":[{"entidad":"Escuela real","direccion":"Medrano 951","latitud":-34.5986,"longitud":-58.4202,
                          "donaciones":1,"bienes":6,"categorias":["Mobiliario"],"ultimaEntrega":"%s"}],
                 "entidadesBeneficiadas":1}
                """.formatted(java.time.LocalDate.now(), java.time.LocalDate.now());
    }

    private static final String NECESIDAD = """
            {"id":5,"descripcion":"Sillas para aula","cantidadRequerida":10,"subcategoria":{"id":2,"nombre":"Sillas","categoria":{"nombre":"Mobiliario"}},"asignaciones":[],
             "satisfecha":false,"cantidadRecibida":4,"cantidadPendiente":6,"entidadBeneficiariaId":1,"entidadBeneficiariaNombre":"Escuela real"}
            """;
    /** Ya cubierta: el donante no la ve; la entidad, sí, marcada. */
    private static final String NECESIDAD_CUBIERTA = """
            {"id":6,"descripcion":"Mesas ya cubiertas","cantidadRequerida":3,"subcategoria":{"id":3,"nombre":"Mesas","categoria":{"nombre":"Mobiliario"}},"asignaciones":[],
             "satisfecha":true,"cantidadRecibida":3,"cantidadPendiente":0}
            """;
    private static final String ENTIDAD = "{\"id\":1,\"razonSocial\":\"Escuela real\",\"direccion\":\"Medrano 951\",\"necesidades\":[" + NECESIDAD + "," + NECESIDAD_CUBIERTA + "]}";
    private static final String DONACION = """
            {"id":10,"donante":{"id":1,"nombreRazonSocial":"Donante real","tipoDonante":"HUMANO"},
             "primerBien":{"descripcion":"Sillas <script>alert(1)</script>","cantidad":6},
             "subcategoria":{"id":2,"nombre":"Sillas","categoria":{"nombre":"Mobiliario"}},
             "cantidad":6,"estado":{"tipo":"ASIGNACION_REALIZADA"},"entidadBeneficiariaDestino":"Escuela real",
             "fechaDeAsignacion":"2026-10-10","campoAdicional":"compatible"}
            """;
}
