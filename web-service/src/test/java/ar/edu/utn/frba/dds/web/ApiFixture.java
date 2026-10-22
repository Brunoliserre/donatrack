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

        Request(String method, String path, String query, String body, String authorization) {
            this.method = method;
            this.path = path;
            this.query = query;
            this.body = body;
            this.authorization = authorization;
        }

        String method() { return method; }
        String path() { return path; }
        String query() { return query; }
        String body() { return body; }
        String authorization() { return authorization; }
    }
    final List<Request> requests = new CopyOnWriteArrayList<>();
    volatile boolean unavailable;
    volatile boolean empty;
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
                    exchange.getRequestHeaders().getFirst("Authorization")));
            int status = unavailable || path.contains("/999/") ? 503 : 200;
            String body = status == 503 ? "{\"internalSecret\":\"must-not-be-rendered\"}"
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

    private String response(String method, String path) {
        if (!method.equals("GET")) return "{}";
        return switch (path) {
            case "/donaciones" -> "[" + DONACION + "]";
            case "/donaciones/10" -> DONACION;
            case "/donaciones/20" -> DONACION.replace("\"id\":1,\"nombreRazonSocial\"", "\"id\":2,\"nombreRazonSocial\"");
            case "/donaciones/10/historial" -> """
                    [{"fecha":"2026-10-10","estadoAnterior":"EN_DEPOSITO","estadoNuevo":"ASIGNACION_REALIZADA","justificacion":"Validada"}]
                    """;
            case "/entidades-beneficiarias" -> "[" + ENTIDAD + "]";
            case "/entidades-beneficiarias/1" -> ENTIDAD;
            case "/donantes" -> "[{\"id\":1,\"nombreRazonSocial\":\"Donante real\",\"tipoDonante\":\"HUMANO\"}]";
            case "/public/landing" -> landing();
            case "/donaciones/10/ranking" -> "{\"resultados\":[{\"necesidad\":" + NECESIDAD + ",\"score\":0.9,\"posicion\":1}]}";
            case "/donantes/1/metricas" -> """
                    {"categoriaActual":"BRONCE","totalDonacionesHistorico":5,"totalOrganizacionesAyudadas":2,"posicionRankingActivos":3,"actividadesMensuales":[]}
                    """;
            case "/donantes/1/misiones" -> """
                    [{"nombre":"Primera ayuda","categoriaDonante":"BRONCE","objetivo":1,"fechaCumplimiento":"2026-10-10","insigniaOtorgada":"Solidario"}]
                    """;
            case "/donantes/1/insignias" -> """
                    [{"nombre":"Solidario","textoDescriptivo":"Primera donación","fechaObtencion":"2026-10-10","visibleEnPerfil":true}]
                    """;
            case "/camiones" -> """
                    [{"id":"cam1","patente":"AA123BB","capacidadVolumen":20.0,"altura":3.2,"capacidadCarga":2000.0}]
                    """;
            case "/rutas" -> """
                    [{"id":"ruta1","camionId":"cam1","estado":"INICIADA","fechaOperativa":"2026-10-20",
                      "destinos":[{"orden":1,"entregas":[
                        {"id":"ent1","codigoEntrega":"ENT-001","donacionId":"10","entidadBeneficiariaId":"1","entidadBeneficiariaNombre":"Escuela real","direccionDestino":"Medrano 951","estado":"EN_TRASLADO","fechaProgramada":"2026-10-20"},
                        {"id":"ent2","codigoEntrega":"ENT-AJENA","donacionId":"99","entidadBeneficiariaId":"2","estado":"PENDIENTE"}]}]}]
                    """;
            default -> "[]";
        };
    }

    private static String landing() {
        return """
                {"donacionesEntregadas":1,"bienesDistribuidos":6,"donantesRegistrados":1,
                 "fechasIncompletas":false,
                 "recientes":[{"descripcion":"Sillas para aula","categoria":"Mobiliario","destino":"Escuela real","fecha":"%s"}],
                 "entidadesBeneficiadas":1}
                """.formatted(java.time.LocalDate.now());
    }

    private static final String NECESIDAD = """
            {"id":5,"descripcion":"Sillas para aula","cantidadRequerida":10,"subcategoria":{"id":2,"nombre":"Sillas","categoria":{"nombre":"Mobiliario"}},"asignaciones":[]}
            """;
    private static final String ENTIDAD = "{\"id\":1,\"razonSocial\":\"Escuela real\",\"direccion\":\"Medrano 951\",\"necesidades\":[" + NECESIDAD + "]}";
    private static final String DONACION = """
            {"id":10,"donante":{"id":1,"nombreRazonSocial":"Donante real","tipoDonante":"HUMANO"},
             "primerBien":{"descripcion":"Sillas <script>alert(1)</script>","cantidad":6},
             "subcategoria":{"id":2,"nombre":"Sillas","categoria":{"nombre":"Mobiliario"}},
             "cantidad":6,"estado":{"tipo":"ASIGNACION_REALIZADA"},"entidadBeneficiariaDestino":"Escuela real",
             "fechaDeAsignacion":"2026-10-10","campoAdicional":"compatible"}
            """;
}
