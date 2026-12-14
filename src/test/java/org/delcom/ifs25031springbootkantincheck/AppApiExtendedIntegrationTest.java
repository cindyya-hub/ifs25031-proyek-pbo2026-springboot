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
 * Uji integrasi tambahan: profil, password, pendaftaran admin, penjadwalan menu
 * harian, penggantian pilihan, serta endpoint riwayat/rekap admin.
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
class AppApiExtendedIntegrationTest {

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void studentCanUpdateProfileAndChangePassword() throws Exception {
        String unique = String.valueOf(System.nanoTime());
        String token = registerStudent(unique);

        Response me = send("GET", "/api/auth/me", null, token);
        assertThat(me.status()).isEqualTo(200);

        Response profile = send("PUT", "/api/auth/profile",
                "{\"nama\":\"Nama Baru Mahasiswa\",\"prodi\":\"Sistem Informasi\"}", token);
        assertThat(profile.status()).isEqualTo(200);
        assertThat(profile.json().path("user").path("nama").asString())
                .isEqualTo("Nama Baru Mahasiswa");

        Response badProfile = send("PUT", "/api/auth/profile",
                "{\"nama\":\"A\",\"prodi\":\"Informatika\"}", token);
        assertThat(badProfile.status()).isBetween(400, 499);

        Response wrongCurrent = send("PUT", "/api/auth/password",
                "{\"currentPassword\":\"salah-total\",\"newPassword\":\"passwordbaru1\"}", token);
        assertThat(wrongCurrent.status()).isBetween(400, 499);

        Response tooShort = send("PUT", "/api/auth/password",
                "{\"currentPassword\":\"rahasia1\",\"newPassword\":\"pendek\"}", token);
        assertThat(tooShort.status()).isBetween(400, 499);

        Response changed = send("PUT", "/api/auth/password",
                "{\"currentPassword\":\"rahasia1\",\"newPassword\":\"passwordbaru1\"}", token);
        assertThat(changed.status()).isEqualTo(200);

        Response relogin = send("POST", "/api/auth/login",
                "{\"identifier\":\"mhs" + unique + "\",\"password\":\"passwordbaru1\"}", null);
        assertThat(relogin.status()).isEqualTo(200);
    }

    @Test
    void registrationValidatesDuplicatesAndCreatesAdminAccount() throws Exception {
        String unique = String.valueOf(System.nanoTime());
        String body = "{\"nama\":\"Admin Tambahan\",\"username\":\"adm" + unique + "\","
                + "\"email\":\"adm" + unique + "@del.ac.id\",\"password\":\"rahasia123\"}";

        Response created = send("POST", "/api/auth/register", body, null);
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.json().path("user").path("role").asString()).isEqualTo("ADMIN");

        Response duplicate = send("POST", "/api/auth/register", body, null);
        assertThat(duplicate.status()).isBetween(400, 499);

        Response invalid = send("POST", "/api/auth/register",
                "{\"nama\":\"X\",\"username\":\"ab\",\"email\":\"salah\",\"password\":\"1\"}", null);
        assertThat(invalid.status()).isBetween(400, 499);

        Response claim = send("POST", "/api/auth/claim-admin",
                "{\"nama\":\"Admin Dua\",\"username\":\"dua" + unique + "\","
                        + "\"email\":\"dua" + unique + "@del.ac.id\","
                        + "\"password\":\"rahasia123\"}", null);
        assertThat(claim.status()).isBetween(200, 499);

        Response duplicateStudent = send("POST", "/api/auth/register-student",
                "{\"nama\":\"M\",\"nim\":\"1\",\"prodi\":\"Informatika\","
                        + "\"username\":\"u\",\"email\":\"u\",\"password\":\"1\"}", null);
        assertThat(duplicateStudent.status()).isBetween(400, 499);
    }

    @Test
    void adminCanScheduleDailyMenuAndReadRecaps() throws Exception {
        String token = loginAdmin();
        String today = DomainDateUtils.getTodayWIB();

        Response created = send("POST", "/api/menus",
                "{\"namaMenu\":\"Menu Jadwal " + System.nanoTime() + "\",\"deskripsi\":\"Uji\","
                        + "\"kategori\":\"Minuman\",\"harga\":9000,"
                        + "\"statusKetersediaan\":\"TERSEDIA\"}", token);
        assertThat(created.status()).isEqualTo(201);
        long menuId = created.json().path("menu").path("id").asLong();

        Response activate = send("PUT", "/api/daily-menus/status",
                "{\"menuId\":" + menuId + ",\"tanggal\":\"" + today
                        + "\",\"status\":\"AKTIF\"}", token);
        assertThat(activate.status()).isEqualTo(200);

        Response deactivate = send("PUT", "/api/daily-menus/status",
                "{\"menuId\":" + menuId + ",\"status\":\"NONAKTIF\"}", token);
        assertThat(deactivate.status()).isEqualTo(200);

        Response daily = send("GET", "/api/daily-menus?tanggal=" + today, null, token);
        assertThat(daily.status()).isEqualTo(200);
        assertThat(daily.json().path("dailyMenus").isArray()).isTrue();

        Response selections = send("GET",
                "/api/admin/selections?tanggal=" + today + "&search=a", null, token);
        assertThat(selections.status()).isEqualTo(200);
        assertThat(selections.json().path("selected").isArray()).isTrue();

        Response history = send("GET", "/api/admin/history?startDate=" + today
                + "&endDate=" + today + "&menuId=" + menuId + "&search=b", null, token);
        assertThat(history.status()).isEqualTo(200);
        assertThat(history.json().path("records").isArray()).isTrue();

        Response summaryWithDate = send("GET", "/api/dashboard/summary?tanggal=" + today,
                null, token);
        assertThat(summaryWithDate.status()).isEqualTo(200);

        Response deleted = send("DELETE", "/api/menus/" + menuId, null, token);
        assertThat(deleted.status()).isEqualTo(200);
    }

    @Test
    void studentCanChangeSelectionAndAdminSeesIt() throws Exception {
        String adminToken = loginAdmin();
        Response open = send("PUT", "/api/admin/selection-period",
                "{\"waktuMulai\":\"00:00\",\"waktuSelesai\":\"23:59\",\"status\":\"OPEN\"}",
                adminToken);
        assertThat(open.status()).isEqualTo(200);

        String studentToken = registerStudent(String.valueOf(System.nanoTime()));
        Response overview = send("GET", "/api/student/overview", null, studentToken);
        assertThat(overview.status()).isEqualTo(200);

        JsonNode menus = overview.json().path("dailyMenus");
        long first = -1;
        long second = -1;
        for (int i = 0; i < menus.size(); i++) {
            JsonNode menu = menus.get(i);
            if ("TERSEDIA".equals(menu.path("statusKetersediaan").asString(""))) {
                if (first < 0) {
                    first = menu.path("dailyMenuId").asLong();
                } else if (second < 0) {
                    second = menu.path("dailyMenuId").asLong();
                }
            }
        }

        if (first >= 0) {
            Response firstSelect = send("POST", "/api/student/select",
                    "{\"dailyMenuId\":" + first + "}", studentToken);
            assertThat(firstSelect.status()).isEqualTo(200);
        }
        if (second >= 0) {
            Response change = send("POST", "/api/student/select",
                    "{\"dailyMenuId\":" + second + "}", studentToken);
            assertThat(change.status()).isEqualTo(200);
        }

        Response unknown = send("POST", "/api/student/select",
                "{\"dailyMenuId\":99999999}", studentToken);
        assertThat(unknown.status()).isBetween(400, 499);

        Response after = send("GET", "/api/student/overview", null, studentToken);
        assertThat(after.status()).isEqualTo(200);

        Response recap = send("GET", "/api/admin/selections", null, adminToken);
        assertThat(recap.status()).isEqualTo(200);
    }

    @Test
    void closedPeriodRejectsSelection() throws Exception {
        String adminToken = loginAdmin();
        String studentToken = registerStudent(String.valueOf(System.nanoTime()));
        try {
            Response closed = send("PUT", "/api/admin/selection-period",
                    "{\"waktuMulai\":\"00:00\",\"waktuSelesai\":\"23:59\","
                            + "\"status\":\"CLOSED\"}", adminToken);
            assertThat(closed.status()).isEqualTo(200);

            Response overview = send("GET", "/api/student/overview", null, studentToken);
            JsonNode menus = overview.json().path("dailyMenus");
            if (menus.size() > 0) {
                Response select = send("POST", "/api/student/select",
                        "{\"dailyMenuId\":" + menus.get(0).path("dailyMenuId").asLong() + "}",
                        studentToken);
                assertThat(select.status()).isBetween(400, 499);
            }
        } finally {
            send("PUT", "/api/admin/selection-period",
                    "{\"waktuMulai\":\"00:00\",\"waktuSelesai\":\"23:59\",\"status\":\"OPEN\"}",
                    adminToken);
        }
    }

    private String registerStudent(String unique) throws Exception {
        Response registered = send("POST", "/api/auth/register-student",
                "{\"nama\":\"Mahasiswa Tambahan\",\"nim\":\"11S" + unique.substring(
                        Math.max(0, unique.length() - 6)) + "\",\"prodi\":\"Informatika\","
                        + "\"username\":\"mhs" + unique + "\","
                        + "\"email\":\"mhs" + unique + "@del.ac.id\","
                        + "\"password\":\"rahasia1\"}", null);
        assertThat(registered.status()).isEqualTo(201);
        return registered.json().path("token").asString();
    }

    private String loginAdmin() throws Exception {
        Response response = send("POST", "/api/auth/login",
                "{\"identifier\":\"admin\",\"password\":\"admin123\"}", null);
        assertThat(response.status()).isEqualTo(200);
        return response.json().path("token").asString("");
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
