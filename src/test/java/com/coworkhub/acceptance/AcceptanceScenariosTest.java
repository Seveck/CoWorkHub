package com.coworkhub.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Escenarios de aceptación de la sección 7 contra la API completa (HTTP, JWT y MySQL).
 * Usa los datos de import.sql; las reservas nuevas se crean en 2030 para no chocar con ellos.
 * Requiere MySQL en ejecución, igual que la aplicación.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AcceptanceScenariosTest {

    private static final long LAURA = 3;          // plan Empresarial, sin cuenta: reserva el personal
    private static final long SALA_ANDES = 1;     // sede Centro (07:00 a 20:00), capacidad 10
    private static final long OFICINA_CARIBE = 2; // sede Centro, capacidad 4

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    private String admin;
    private String ana;

    @BeforeEach
    void login() throws Exception {
        admin = token("admin", "admin123");
        ana = token("ana", "ana123");
    }

    @Test
    void scenario01_bookFreeRoomWithTwoServicesReturnsCost() throws Exception {
        Response response = post("/api/reservas", admin, booking(OFICINA_CARIBE, "2030-03-04T09:00", "2030-03-04T11:00",
                """
                , "servicios": [{"servicioId": 1, "cantidad": 3}, {"servicioId": 2, "cantidad": 10}]"""));

        assertThat(response.status()).isEqualTo(201);
        assertThat(response.body().get("costoServicios").decimalValue()).isEqualByComparingTo("20000");
        assertThat(response.body().get("costoTotal").decimalValue())
                .isEqualByComparingTo(response.body().get("costoSala").decimalValue().add(new BigDecimal("20000")));
        assertThat(response.body().get("servicios")).hasSize(2);
    }

    @Test
    void scenario02_overlappingBookingIsRejected() throws Exception {
        assertThat(post("/api/reservas", admin, booking(SALA_ANDES, "2030-03-05T09:00", "2030-03-05T11:00", "")).status())
                .isEqualTo(201);

        Response overlap = post("/api/reservas", admin, booking(SALA_ANDES, "2030-03-05T10:00", "2030-03-05T12:00", ""));

        assertError(overlap, 409, "RN-01");
    }

    @Test
    void scenario03_bookingThatStartsWhenAnotherEndsIsAccepted() throws Exception {
        assertThat(post("/api/reservas", admin, booking(SALA_ANDES, "2030-03-06T09:00", "2030-03-06T10:00", "")).status())
                .isEqualTo(201);

        assertThat(post("/api/reservas", admin, booking(SALA_ANDES, "2030-03-06T10:00", "2030-03-06T11:00", "")).status())
                .isEqualTo(201);
    }

    @Test
    void scenario04_45MinutesOrOutsideOpeningHoursIsRejected() throws Exception {
        assertError(post("/api/reservas", admin, booking(SALA_ANDES, "2030-03-07T09:00", "2030-03-07T09:45", "")), 409, "RN-02");
        assertError(post("/api/reservas", admin, booking(SALA_ANDES, "2030-03-07T06:00", "2030-03-07T07:30", "")), 409, "RN-03");
    }

    /** Las reservas 14, 15 y 16 de import.sql empiezan entre 1,5 y 2 h, entre 5 y 5,5 h y entre 30 y 30,5 h después del arranque. */
    @Test
    void scenarios05to07_cancellationDependsOnAdvance() throws Exception {
        Response at30h = post("/api/reservas/16/cancelar", admin, null);
        assertThat(at30h.status()).isEqualTo(200);
        assertThat(at30h.body().get("cargoCancelacion").decimalValue()).isEqualByComparingTo("0");
        assertThat(at30h.body().get("horasDevueltas").booleanValue()).isTrue();

        BigDecimal roomCost = get("/api/reservas/15", admin).body().get("costoSala").decimalValue();
        Response at5h = post("/api/reservas/15/cancelar", admin, null);
        assertThat(at5h.status()).isEqualTo(200);
        assertThat(at5h.body().get("cargoCancelacion").decimalValue())
                .isEqualByComparingTo(roomCost.divide(new BigDecimal("2")));
        assertThat(at5h.body().get("horasDevueltas").booleanValue()).isFalse();

        assertError(post("/api/reservas/14/cancelar", admin, null), 409, "RN-08");
    }

    @Test
    void scenario08_confirmingCancelledBookingIsRejected() throws Exception {
        assertError(post("/api/reservas/6/confirmar", admin, null), 409, "RN-09");
    }

    @Test
    void scenario09_memberCannotReadAnotherMembersBooking() throws Exception {
        assertThat(get("/api/reservas/8", ana).status()).isEqualTo(200);   // de Ana
        assertError(get("/api/reservas/9", ana), 403, "ACCESO_DENEGADO"); // de Carlos
    }

    @Test
    void scenario10_missingOrTamperedTokenIsRejected() throws Exception {
        assertError(get("/api/salas", null), 401, "NO_AUTENTICADO");

        String[] parts = ana.split("\\.");
        String tampered = parts[0] + "." + parts[1] + "." + new StringBuilder(parts[2]).reverse();
        assertError(get("/api/salas", tampered), 401, "NO_AUTENTICADO");
    }

    @Test
    void scenario11_deletingRoomWithFutureBookingsIsRejected() throws Exception {
        assertError(delete("/api/salas/" + SALA_ANDES, admin), 409, "RN-12");
    }

    @Test
    void scenario12_locationWithoutNameIsRejected() throws Exception {
        Response response = post("/api/sedes", admin, """
                {"ciudad": "Cali", "direccion": "Calle 5 # 10-20", "horaApertura": "08:00", "horaCierre": "18:00"}""");

        assertError(response, 400, "VALIDACION");
    }

    @Test
    void scenario13_simultaneousRequestsForSameSlotCreateOnlyOneBooking() throws Exception {
        String body = booking(OFICINA_CARIBE, "2030-03-08T14:00", "2030-03-08T16:00", "");
        int requests = 10;
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < requests; i++) {
            calls.add(() -> {
                start.await();
                return post("/api/reservas", admin, body).status();
            });
        }

        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> futures = calls.stream().map(pool::submit).toList();
            start.countDown();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
        }

        assertThat(statuses).containsOnlyOnce(201);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(requests - 1);
    }

    @Test
    void scenario14_listSuspendedMembers() throws Exception {
        Response response = get("/api/miembros?estado=SUSPENDED", admin);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.body()).isNotEmpty();
        response.body().forEach(member -> assertThat(member.get("estado").stringValue()).isEqualTo("SUSPENDED"));
        assertThat(response.body().findValuesAsString("nombreCompleto")).containsExactly("Jorge Ramírez");
    }

    // --- utilidades ---------------------------------------------------------------------------

    private record Response(int status, JsonNode body) {
    }

    private static String booking(long roomId, String start, String end, String extra) {
        return """
                {"salaId": %d, "miembroId": %d, "inicio": "%s:00", "fin": "%s:00", "asistentes": 2%s}"""
                .formatted(roomId, LAURA, start, end, extra);
    }

    private void assertError(Response response, int status, String code) {
        assertThat(response.status()).isEqualTo(status);
        assertThat(response.body().get("codigo").stringValue()).isEqualTo(code);
        assertThat(response.body().get("error").stringValue()).isNotBlank();
        assertThat(response.body().get("timestamp").stringValue()).endsWith("Z");
    }

    private String token(String user, String password) throws Exception {
        Response response = post("/auth/login", null, """
                {"usuario": "%s", "contrasena": "%s"}""".formatted(user, password));
        assertThat(response.status()).isEqualTo(200);
        return response.body().get("token").stringValue();
    }

    private Response get(String path, String token) throws Exception {
        return send(request(path, token).GET());
    }

    private Response delete(String path, String token) throws Exception {
        return send(request(path, token).DELETE());
    }

    private Response post(String path, String token, String body) throws Exception {
        HttpRequest.Builder builder = request(path, token).header("Content-Type", "application/json");
        return send(builder.POST(body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body)));
    }

    private HttpRequest.Builder request(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private Response send(HttpRequest.Builder builder) throws Exception {
        HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        String text = response.body();
        return new Response(response.statusCode(), text == null || text.isBlank() ? null : json.readTree(text));
    }
}
