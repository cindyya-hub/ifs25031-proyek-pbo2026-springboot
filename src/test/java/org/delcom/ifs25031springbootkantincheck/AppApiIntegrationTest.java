package org.delcom.ifs25031springbootkantincheck;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uji integrasi HTTP end-to-end dengan database H2 in-memory (mode PostgreSQL).
 * Menjalankan Tomcat sungguhan pada port acak sehingga interceptor, controller,
 * dan repository JDBC ikut teruji.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "DB_URL=jdbc:h2:mem:kantincheck-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "SESSION_SECRET=rahasia-uji-integrasi-yang-cukup-panjang",
        "ADMIN_PASSCODE=",
        "GEMINI_API_KEY=",
        "GEMINI_MODEL=",
        "OPENAI_API_KEY=",
        "OPENAI_BASE_URL=",
        "OPENAI_MODEL=",
        "logging.level.root=WARN"
})
class AppApiIntegrationTest {

    private static final String ADMIN_PASSWORD = "admin123";

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void bootstrapStatusIsPublicAndSeedsAdmin() throws Exception {
        Response response = send("GET", "/api/auth/bootstrap-status", null, null);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.json().path("hasAdmin").asBoolean()).isTrue();
        assertThat(response.json().path("passcodeConfigured").asBoolean()).isFalse();
    }

    @Test
    void protectedEndpointRejectsMissingToken() throws Exception {
        Response response = send("GET", "/api/menus", null, null);

        assertThat(response.status()).isEqualTo(401);
        assertThat(response.json().path("error").asString("")).contains("Sesi login");
    }

    @Test
    void loginRejectsInvalidCredentials() throws Exception {
        Response response = send("POST", "/api/auth/login",
                "{\"identifier\":\"admin\",\"password\":\"salah\"}", null);

        assertThat(response.status()).isEqualTo(401);
        assertThat(response.json().path("error").asString("")).isNotEmpty();
    }

    @Test
    void adminCanReadAllDashboardEndpoints() throws Exception {
        String token = loginAdmin();

        for (String path : new String[]{
                "/api/auth/me",
                "/api/menus",
                "/api/daily-menus",
                "/api/settings",
                "/api/dashboard/summary",
                "/api/admin/selections",
                "/api/admin/history"}) {
            Response response = send("GET", path, null, token);
            assertThat(response.status()).as("GET " + path).isEqualTo(200);
        }

        Response summary = send("GET", "/api/dashboard/summary", null, token);
        assertThat(summary.json().path("tanggal").asString())
                .isEqualTo(DomainDateUtils.getTodayWIB());
        assertThat(summary.json().path("stats").path("totalMahasiswa").asInt())
                .isGreaterThanOrEqualTo(0);
        assertThat(summary.json().path("weeklyTrend").size()).isEqualTo(7);
    }

    @Test
    void studentPortalIsForbiddenForAdmin() throws Exception {
        String token = loginAdmin();

        Response response = send("GET", "/api/student/overview", null, token);

        assertThat(response.status()).isEqualTo(403);
        assertThat(response.json().path("error").asString("")).contains("Mahasiswa");
    }

    @Test
    void googleLoginReturnsUnauthorizedWithoutToken() throws Exception {
        Response response = send("POST", "/api/auth/google", "{}", null);

        assertThat(response.status()).isEqualTo(401);
        assertThat(response.json().path("error").asString("")).isNotEmpty();
    }

    @Test
    void menuCrudAndSettingsPersistThroughJdbc() throws Exception {
        String token = loginAdmin();

        Response created = send("POST", "/api/menus",
                "{\"namaMenu\":\"Menu Integrasi\",\"deskripsi\":\"Uji\","
                        + "\"kategori\":\"Menu Spesial\",\"harga\":11000,"
                        + "\"statusKetersediaan\":\"TERSEDIA\"}", token);
        assertThat(created.status()).isEqualTo(201);
        long id = created.json().path("menu").path("id").asLong();
        assertThat(created.json().path("menu").path("foto").asString(""))
                .startsWith("/src/assets/images/");

        Response updated = send("PUT", "/api/menus/" + id,
                "{\"harga\":12500,\"statusKetersediaan\":\"HABIS\"}", token);
        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.json().path("menu").path("harga").asInt()).isEqualTo(12500);
        assertThat(updated.json().path("menu").path("statusKetersediaan").asString())
                .isEqualTo("HABIS");

        Response settings = send("PUT", "/api/settings",
                "{\"campus_name\":\"Institut Teknologi Del\","
                        + "\"canteen_slogan\":\"Slogan Integrasi\"}", token);
        assertThat(settings.status()).isEqualTo(200);
        assertThat(settings.json().path("settings").path("canteen_slogan").asString())
                .isEqualTo("Slogan Integrasi");

        Response deleted = send("DELETE", "/api/menus/" + id, null, token);
        assertThat(deleted.status()).isEqualTo(200);
        assertThat(deleted.json().path("deleted").asBoolean()).isTrue();
    }

    @Test
    void studentCanRegisterViewOverviewAndSelectMenu() throws Exception {
        String adminToken = loginAdmin();

        Response period = send("PUT", "/api/admin/selection-period",
                "{\"waktuMulai\":\"00:00\",\"waktuSelesai\":\"23:59\",\"status\":\"OPEN\"}",
                adminToken);
        assertThat(period.status()).isEqualTo(200);

        String unique = String.valueOf(System.nanoTime());
        Response registered = send("POST", "/api/auth/register-student",
                "{\"nama\":\"Mahasiswa Integrasi\",\"nim\":\"11S" + unique.substring(
                        Math.max(0, unique.length() - 6)) + "\",\"prodi\":\"Informatika\","
                        + "\"username\":\"mhs" + unique + "\","
                        + "\"email\":\"mhs" + unique + "@del.ac.id\","
                        + "\"password\":\"rahasia1\"}", null);
        assertThat(registered.status()).isEqualTo(201);
        String studentToken = registered.json().path("token").asString();
        assertThat(registered.json().path("user").path("role").asString())
                .isEqualTo("STUDENT");

        Response overview = send("GET", "/api/student/overview", null, studentToken);
        assertThat(overview.status()).isEqualTo(200);
        assertThat(overview.json().path("history").isArray()).isTrue();
        assertThat(overview.json().path("period").path("tanggal").asString())
                .isEqualTo(DomainDateUtils.getTodayWIB());

        Long dailyMenuId = pickAvailableDailyMenuId(overview.json());
        if (dailyMenuId != null) {
            Response selection = send("POST", "/api/student/select",
                    "{\"dailyMenuId\":" + dailyMenuId + "}", studentToken);
            assertThat(selection.status()).isEqualTo(200);
            assertThat(selection.json().path("selection").path("dailyMenuId").asLong())
                    .isEqualTo(dailyMenuId);
        }
    }

    @Test
    void aiInsightsUseStatisticalFallbackWithoutApiKey() throws Exception {
        String token = loginAdmin();

        Response response = send("POST", "/api/admin/ai-insights", null, token);

        assertThat(response.status()).isEqualTo(200);
        JsonNode insights = response.json().path("insights");
        assertThat(insights.path("source").asString()).isEqualTo("statistical-fallback");
        assertThat(insights.path("rekomendasiMenu").size()).isEqualTo(3);
    }

    private Long pickAvailableDailyMenuId(JsonNode overview) {
        JsonNode menus = overview.path("dailyMenus");
        for (int index = 0; index < menus.size(); index++) {
            JsonNode menu = menus.get(index);
            if ("TERSEDIA".equals(menu.path("statusKetersediaan").asString(""))) {
                return menu.path("dailyMenuId").asLong();
            }
        }
        return null;
    }

    private String loginAdmin() throws Exception {
        Response response = send("POST", "/api/auth/login",
                "{\"identifier\":\"admin\",\"password\":\"" + ADMIN_PASSWORD + "\"}", null);
        assertThat(response.status()).isEqualTo(200);
        String token = response.json().path("token").asString("");
        assertThat(token).isNotEmpty();
        return token;
    }

    private Response send(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        }

        HttpResponse<String> response = http.send(
                builder.build(), HttpResponse.BodyHandlers.ofString());
        JsonNode json = mapper.readTree(
                response.body() == null || response.body().isBlank() ? "{}" : response.body());
        return new Response(response.statusCode(), json);
    }

    private record Response(int status, JsonNode json) {
    }
}
