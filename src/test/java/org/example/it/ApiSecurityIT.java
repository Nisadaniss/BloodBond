package org.example.it;

import org.example.entity.*;
import org.example.enums.*;
import org.example.support.DatabaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** HTTP üzerinden: kimlik doğrulama, rol yetkileri ve tüm uç noktalar. */
class ApiSecurityIT extends DatabaseTest {
    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();
    private Hospital first;
    private Hospital second;

    @BeforeEach
    void data() {
        first = hospital("h@test.com", "Fırat", "Elazığ");
        second = hospital("h2@test.com", "Sehir", "Elazığ");
        donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
        staff("verify@test.com", first, true, false, false);
        staff("stock@test.com", first, false, true, false);
        staff("transfer@test.com", first, false, false, true);
        staff("none@test.com", first, false, false, false);
    }

    private HttpResponse<String> call(String method, String path, String email, String json)
            throws IOException, InterruptedException {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (json != null) builder.header("Content-Type", "application/json");
        if (email != null) {
            builder.header("Authorization", "Basic " + Base64.getEncoder()
                    .encodeToString((email + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8)));
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String ok(String method, String path, String email, String json)
            throws IOException, InterruptedException {
        var response = call(method, path, email, json);
        assertEquals(200, response.statusCode(), method + " " + path + " -> " + response.body());
        return response.body();
    }

    private static long id(String json) {
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(json);
        assertTrue(m.find(), json);
        return Long.parseLong(m.group(1));
    }

    @ParameterizedTest(name = "{0} {1} [{2}] -> {3}")
    @CsvSource(nullValues = "-", value = {
            "GET, /, -, 200",
            "GET, /index.html, -, 200",
            "GET, /app.js, -, 200",
            "GET, /api/me, -, 401",
            "GET, /api/me, yok@test.com, 401",
            "GET, /api/me, d@test.com, 200",
            "GET, /api/users/me, d@test.com, 200",
            "GET, /api/hospitals, d@test.com, 200",
            "GET, /api/donors/me, d@test.com, 200",
            "GET, /api/donors/me, h@test.com, 403",
            "GET, /api/donations, h@test.com, 403",
            "GET, /api/brotherhood, verify@test.com, 403",
            "POST, /api/brotherhood/alert, h@test.com, 403",
            "GET, /api/emergencies, d@test.com, 200",
            "GET, /api/hospital/stock, d@test.com, 403",
            "GET, /api/hospital/stock, none@test.com, 200",
            "POST, /api/hospital/stock/1/remove?units=1&reason=x, d@test.com, 403",
            "POST, /api/hospital/stock/1/remove?units=1&reason=x, verify@test.com, 403",
            "POST, /api/hospital/stock/1/remove?units=1&reason=x, transfer@test.com, 403",
            "GET, /api/hospital/staff, stock@test.com, 403",
            "GET, /api/hospital/staff, h@test.com, 200",
            "POST, /api/hospital/campaigns, verify@test.com, 403",
            "PUT, /api/hospital/donations/1/approve?bloodGroup=A_POS, stock@test.com, 403",
            "PUT, /api/hospital/donations/1/reject?reason=x, none@test.com, 403",
            "GET, /api/hospital/transfers, stock@test.com, 403",
            "GET, /api/hospital/transfers, transfer@test.com, 200",
            "POST, /api/hospital/requests, verify@test.com, 403",
            "PUT, /api/hospital/requests/1/fulfill, transfer@test.com, 403",
            "GET, /api/hospital/requests, verify@test.com, 200",
            "POST, /api/campaigns/1/participation, h@test.com, 403"
    })
    @DisplayName("Uç noktaların yetki tablosu")
    void request_whenKullaniciRolu_beklenenDurum(String method, String path, String email, int status)
            throws Exception {
        assertEquals(status, call(method, path, email, null).statusCode());
    }

    @Test
    @DisplayName("Kayıt, giriş ve profil")
    void register_whenGecerli_girisYapilabilir() throws Exception {
        String body = "{\"email\":\"yeni@test.com\",\"password\":\"" + PASSWORD + "\",\"role\":\"DONOR\"}";

        assertEquals(201, call("POST", "/api/users/register", null, body).statusCode());
        assertEquals(400, call("POST", "/api/users/register", null, body).statusCode());
        ok("PUT", "/api/donors/me", "yeni@test.com", "{\"fullName\":\"Yeni\",\"birthDate\":\"1999-01-01\","
                + "\"bloodGroup\":\"O_POS\",\"weightKg\":60,\"city\":\"Elazığ\",\"brotherhoodConsent\":false}");
        assertTrue(ok("GET", "/api/donors/me", "yeni@test.com", null).contains("\"fullName\":\"Yeni\""));
        assertEquals("\"YOK\"", ok("GET", "/api/donors/me/level", "yeni@test.com", null));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"email\":\"bozuk\",\"password\":\"123456789\",\"role\":\"DONOR\"}",
            "{\"email\":\"a@test.com\",\"password\":\"kisa\",\"role\":\"DONOR\"}",
            "{\"email\":\"a@test.com\",\"password\":\"123456789\",\"role\":\"HOSPITAL\"}"
    })
    @DisplayName("Geçersiz kayıt reddedilir")
    void register_whenGecersiz_400(String body) throws Exception {
        assertEquals(400, call("POST", "/api/users/register", null, body).statusCode());
    }

    @Test
    @DisplayName("Randevu, ret, iptal ve onay uç noktaları")
    void donationEndpoints_whenAkis_durumlarDogru() throws Exception {
        String body = "{\"hospitalId\":" + first.getId() + ",\"component\":\"ERYTHROCYTE\",\"appointmentAt\":\""
                + LocalDate.now().plusDays(2).atTime(10, 0) + ":00\",\"healthConfirmed\":true}";
        long a = id(ok("POST", "/api/donations", "d@test.com", body));
        var early = call("PUT", "/api/hospital/donations/" + a + "/approve?bloodGroup=A_POS", "h@test.com", null);
        assertEquals(400, early.statusCode());
        assertEquals("Bağış randevu gününden önce onaylanamaz", early.body());
        assertTrue(ok("GET", "/api/hospital/donations", "verify@test.com", null).contains("PENDING"));
        ok("PUT", "/api/donations/" + a + "/cancel", "d@test.com", null);

        long b = id(ok("POST", "/api/donations", "d@test.com", body));
        ok("PUT", "/api/hospital/donations/" + b + "/reject?reason=Dusuk", "verify@test.com", null);

        DonorProfile donor = donorProfiles.findAll().getFirst();
        long c = donation(donor, first, LocalDateTime.now().minusHours(1)).getId();
        ok("PUT", "/api/hospital/donations/" + c + "/approve?bloodGroup=A_POS", "verify@test.com", null);

        assertTrue(ok("GET", "/api/donations", "d@test.com", null).contains("APPROVED"));
        assertTrue(ok("GET", "/api/hospital/stock", "h@test.com", null).contains("\"units\":1"));
        assertTrue(ok("GET", "/api/notifications", "d@test.com", null).startsWith("["));
    }

    @Test
    @DisplayName("Stok çıkışı uç noktası")
    void stockEndpoint_whenYetkili_duser() throws Exception {
        long s = stock(first, BloodGroup.A_POS, 3, 10).getId();
        String reason = URLEncoder.encode("İmha edildi", StandardCharsets.UTF_8);

        assertTrue(ok("POST", "/api/hospital/stock/" + s + "/remove?units=1&reason=" + reason,
                "stock@test.com", null).contains("\"units\":2"));
        assertEquals(400, call("POST", "/api/hospital/stock/" + s + "/remove?units=9&reason=x",
                "h@test.com", null).statusCode());
        assertEquals(400, call("POST", "/api/hospital/stock/" + s + "/remove?units=1&reason=x",
                "h2@test.com", null).statusCode());
    }

    @Test
    @DisplayName("Talep, acil yanıt ve yanıt listesi uç noktaları")
    void requestEndpoints_whenAcil_yanitAlinir() throws Exception {
        String body = "{\"bloodGroup\":\"A_POS\",\"component\":\"ERYTHROCYTE\",\"units\":1,\"emergency\":true}";
        long r = id(ok("POST", "/api/hospital/requests", "stock@test.com", body));

        assertTrue(ok("GET", "/api/emergencies", "d@test.com", null).contains("Fırat"));
        ok("POST", "/api/emergencies/" + r + "/respond?canCome=true", "d@test.com", null);
        assertTrue(ok("GET", "/api/hospital/requests/" + r + "/responses", "h@test.com", null)
                .contains("05550000000"));
        assertEquals(400, call("PUT", "/api/hospital/requests/" + r + "/fulfill", "h@test.com", null)
                .statusCode());
        ok("PUT", "/api/hospital/requests/" + r + "/cancel", "stock@test.com", null);
        assertTrue(ok("GET", "/api/hospital/requests", "h@test.com", null).contains("CANCELLED"));

        String notes = ok("GET", "/api/notifications", "d@test.com", null);
        ok("PUT", "/api/notifications/" + id(notes) + "/read", "d@test.com", null);
    }

    @Test
    @DisplayName("Transfer uç noktaları")
    void transferEndpoints_whenAkis_onayVeRet() throws Exception {
        stock(second, BloodGroup.A_POS, 2, 10);
        String create = "/api/hospital/transfers?fromHospitalId=" + second.getId()
                + "&bloodGroup=A_POS&component=ERYTHROCYTE&units=1";

        long a = id(ok("POST", create, "transfer@test.com", null));
        ok("PUT", "/api/hospital/transfers/" + a + "/approve", "h2@test.com", null);
        long b = id(ok("POST", create, "h@test.com", null));
        ok("PUT", "/api/hospital/transfers/" + b + "/reject", "h2@test.com", null);

        String list = ok("GET", "/api/hospital/transfers", "h@test.com", null);
        assertTrue(list.contains("APPROVED") && list.contains("REJECTED"));
    }

    @Test
    @DisplayName("Kampanya, personel ve rapor uç noktaları")
    void hospitalEndpoints_whenSahip_calisir() throws Exception {
        long c = id(ok("POST", "/api/hospital/campaigns", "h@test.com", "{\"title\":\"Bahar\",\"eventDate\":\""
                + LocalDate.now().plusDays(3) + "\",\"capacity\":2}"));
        ok("POST", "/api/campaigns/" + c + "/participation", "d@test.com", null);
        ok("DELETE", "/api/campaigns/" + c + "/participation", "d@test.com", null);
        assertTrue(ok("GET", "/api/campaigns", "d@test.com", null).contains("Bahar"));

        long s = id(ok("POST", "/api/hospital/staff", "h@test.com", "{\"email\":\"yeni@test.com\",\"password\":\""
                + PASSWORD + "\",\"canVerify\":false,\"canManageStock\":false,\"canTransfer\":false}"));
        assertEquals(403, call("GET", "/api/hospital/transfers", "yeni@test.com", null).statusCode());
        ok("PUT", "/api/hospital/staff/" + s + "?canVerify=false&canManageStock=false&canTransfer=true",
                "h@test.com", null);
        ok("GET", "/api/hospital/transfers", "yeni@test.com", null);

        String range = "?from=" + LocalDate.now().minusDays(1) + "&to=" + LocalDate.now();
        ok("GET", "/api/hospital/reports" + range, "h@test.com", null);
        var csv = call("GET", "/api/hospital/reports/csv" + range, "h@test.com", null);
        assertTrue(csv.headers().firstValue("Content-Type").orElse("").startsWith("text/csv"));
        assertTrue(csv.body().contains("Kategori;Ayrıntı;Değer"));
    }

    @Test
    @DisplayName("Kan kardeşliği uç noktaları")
    void brotherhoodEndpoints_whenAkis_calisir() throws Exception {
        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Malatya", true);
        DonorProfile b = donor("b@test.com", BloodGroup.B_POS, "Malatya", true);
        for (DonorProfile d : new DonorProfile[]{a, b}) {
            approvedDonation(d, first, 100);
            approvedDonation(d, first, 200);
        }

        assertTrue(ok("POST", "/api/brotherhood/match", "a@test.com", null).endsWith("1"));
        long m = jdbc.queryForObject("SELECT id FROM brotherhood_matches", Long.class);
        ok("PUT", "/api/brotherhood/" + m + "/accept", "a@test.com", null);
        ok("PUT", "/api/brotherhood/" + m + "/accept", "b@test.com", null);
        assertTrue(ok("POST", "/api/brotherhood/alert", "a@test.com", null).endsWith("1"));
        assertTrue(ok("GET", "/api/brotherhood", "b@test.com", null).contains("ACTIVE"));
        ok("PUT", "/api/brotherhood/" + m + "/end", "b@test.com", null);
        assertEquals(400, call("PUT", "/api/brotherhood/" + m + "/reject", "a@test.com", null).statusCode());
    }

    @Test
    @DisplayName("Talep karşılama ve teklif reddetme uç noktaları")
    void endpoints_whenBasarili_200() throws Exception {
        stock(first, BloodGroup.A_POS, 1, 10);
        long r = id(ok("POST", "/api/hospital/requests", "h@test.com",
                "{\"bloodGroup\":\"A_POS\",\"component\":\"ERYTHROCYTE\",\"units\":1,\"emergency\":false}"));
        assertTrue(ok("PUT", "/api/hospital/requests/" + r + "/fulfill", "h@test.com", null)
                .contains("FULFILLED"));

        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Malatya", true);
        DonorProfile b = donor("b@test.com", BloodGroup.B_POS, "Malatya", true);
        jdbc.update("INSERT INTO brotherhood_matches (donor1_id, donor2_id) VALUES (?, ?)",
                a.getId(), b.getId());
        long m = jdbc.queryForObject("SELECT id FROM brotherhood_matches", Long.class);
        assertEquals("\"REJECTED\"", ok("PUT", "/api/brotherhood/" + m + "/reject", "a@test.com", null));
    }
}
