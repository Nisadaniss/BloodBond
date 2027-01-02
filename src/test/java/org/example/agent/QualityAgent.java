package org.example.agent;

import org.example.BloodbondApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.w3c.dom.Element;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Yapay zekâ destekli test ajanı. Sırasıyla:
 * test raporlarını ve kapsamı okur, uygulamayı bellek içi H2 ile açıp sabit kurallarla ve
 * Gemini'nin ürettiği senaryolarla dener, sonucu target/agent/report.md dosyasına yazar.
 *
 * Çıkış kodu 1 (pipeline durur): başarısız test, sabit kural ihlali, sunucu hatası (5xx),
 * düşük kapsam. Gemini'nin yalnızca farklı beklediği cevaplar ve Gemini'ye ulaşılamaması durdurmaz.
 * Anahtar: GEMINI_API_KEY ortam değişkeni.
 */
public class QualityAgent {
    private static final String MODEL = env("AGENT_MODEL", "gemini-3.5-flash-lite");
    private static final String API = env("GEMINI_BASE_URL", "https://generativelanguage.googleapis.com");
    private static final String KEY = env("GEMINI_API_KEY", "");
    private static final double MIN_COVERAGE = Double.parseDouble(env("COVERAGE_MIN", "90"));
    private static final Path OUT = Path.of("target/agent");
    private static final Path LOG = OUT.resolve("app.log");
    private static final String PASSWORD = "Agent12345!";

    private static final JsonMapper JSON = new JsonMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20)).build();

    private final StringBuilder report = new StringBuilder();
    private final List<String> blockers = new ArrayList<>();
    private String llmError;
    private String baseUrl;
    private long hospitalId;

    public static void main(String[] args) throws Exception {
        System.exit(new QualityAgent().run());
    }

    int run() throws Exception {
        Files.createDirectories(OUT);
        Files.deleteIfExists(LOG);
        section("Test sonuçları", this::testResults);
        section("Kod kapsamı", this::coverage);
        section("Uygulama üzerinde senaryolar", this::scenarios);

        StringBuilder head = new StringBuilder("# AI Agent Kalite Raporu - ")
                .append(LocalDateTime.now().withNano(0)).append("\n\n**Sonuç: ")
                .append(blockers.isEmpty() ? "GEÇTİ" : "BAŞARISIZ").append("**\n");
        blockers.forEach(b -> head.append("- ").append(b).append('\n'));
        if (llmError != null) {
            head.append("\n> Yapay zekâ adımları tamamlanamadı: ").append(llmError).append('\n');
            System.out.println("::warning::AI Agent Gemini'ye ulaşamadı: " + llmError.replace('\n', ' '));
        }
        String text = head.append(report).toString();
        Files.writeString(OUT.resolve("report.md"), text);
        String summary = System.getenv("GITHUB_STEP_SUMMARY");
        if (summary != null) {
            Files.writeString(Path.of(summary), text, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        System.out.println(text);
        return blockers.isEmpty() ? 0 : 1;
    }

    private interface Step {
        void run() throws Exception;
    }

    private void section(String title, Step step) {
        report.append("\n## ").append(title).append('\n');
        try {
            step.run();
        } catch (Exception e) {
            blockers.add(title + " adımı çalışamadı: " + e.getMessage());
            report.append("Adım çalışamadı: ").append(e).append('\n');
        }
    }

    // ---------- 1. Test raporları ----------

    private void testResults() throws Exception {
        int total = 0, failed = 0, skipped = 0;
        StringBuilder failures = new StringBuilder();
        for (Path file : find(Path.of("target"), n -> n.startsWith("TEST-") && n.endsWith(".xml"))) {
            var doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());
            var cases = doc.getElementsByTagName("testcase");
            for (int i = 0; i < cases.getLength(); i++) {
                Element test = (Element) cases.item(i);
                total++;
                if (test.getElementsByTagName("skipped").getLength() > 0) skipped++;
                var problem = test.getElementsByTagName("failure");
                if (problem.getLength() == 0) problem = test.getElementsByTagName("error");
                if (problem.getLength() > 0) {
                    failed++;
                    failures.append(test.getAttribute("classname")).append('.')
                            .append(test.getAttribute("name")).append('\n')
                            .append(cut(problem.item(0).getTextContent(), 800)).append("\n\n");
                }
            }
        }
        if (total == 0) {
            report.append("Test raporu bulunamadı (önce testleri çalıştır).\n");
            return;
        }
        report.append("Toplam: ").append(total).append(" | Başarısız: ").append(failed)
                .append(" | Atlanan: ").append(skipped).append('\n');
        history(total, failed);
        if (failed > 0) {
            blockers.add(failed + " test başarısız");
            report.append("\n```\n").append(cut(failures.toString(), 3000)).append("\n```\n")
                    .append("\n### Kök neden analizi (yapay zekâ)\n")
                    .append(ask("Aşağıdaki Java testleri başarısız oldu. Benzer hataları grupla, olası "
                            + "kök nedeni ve düzeltme önerisini Türkçe ve kısa yaz.\n\n"
                            + cut(failures.toString(), 6000)
                            + "\nSon kod değişiklikleri:\n" + cut(gitDiff(), 5000), false));
        }
    }

    private void history(int total, int failed) throws IOException {
        Path history = Path.of("agent-history.csv");
        if (Files.exists(history) && !Files.readAllLines(history).isEmpty()) {
            String[] last = Files.readAllLines(history).getLast().split(",");
            report.append("Önceki kayda göre test: ")
                    .append(String.format("%+d", total - Integer.parseInt(last[1])))
                    .append(", başarısız: ")
                    .append(String.format("%+d", failed - Integer.parseInt(last[2]))).append('\n');
        }
        Files.writeString(history, LocalDateTime.now() + "," + total + "," + failed + "\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    // ---------- 2. Kapsam (JaCoCo) ----------

    private void coverage() throws Exception {
        List<Path> files = find(Path.of("target"), "jacoco.csv"::equals);
        if (files.isEmpty()) {
            report.append("JaCoCo raporu bulunamadı (mvn test jacoco:report).\n");
            return;
        }
        long covered = 0, missed = 0;
        Map<String, Integer> gaps = new LinkedHashMap<>();
        for (String line : Files.readAllLines(files.getFirst()).stream().skip(1).toList()) {
            String[] c = line.split(",");
            int lineMissed = Integer.parseInt(c[7]);
            int branchMissed = Integer.parseInt(c[5]);
            missed += lineMissed;
            covered += Integer.parseInt(c[8]);
            if (lineMissed + branchMissed > 0) gaps.put(c[1] + "." + c[2], lineMissed + branchMissed);
        }
        double percent = 100.0 * covered / Math.max(1, covered + missed);
        report.append(String.format(Locale.ROOT, "Birim testi satır kapsamı: %%%.1f (sınır %%%.0f)%n",
                percent, MIN_COVERAGE));
        if (percent < MIN_COVERAGE) {
            blockers.add(String.format(Locale.ROOT, "Kapsam sınırın altında: %%%.1f", percent));
        }
        if (gaps.isEmpty()) {
            report.append("Kapsanmayan satır veya dal yok.\n\n### Eksik senaryo önerileri (yapay zekâ)\n")
                    .append(ask("Aşağıdaki servis sınıfları ve test metot adları verildi. Testlerde "
                            + "olmayan en önemli en fazla 5 durumu Türkçe maddeler halinde yaz: durum ve "
                            + "beklenen sonuç. Kod yazma, kodda olmayan davranış uydurma.\n\n"
                            + cut(sources("src/main/java/org/example/service"), 30000)
                            + "\nMevcut testler:\n" + cut(testNames(), 12000), false));
            return;
        }
        var worst = gaps.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(3).toList();
        for (var gap : worst) {
            report.append("- ").append(gap.getKey()).append(": ")
                    .append(gap.getValue()).append(" eksik satır/dal\n");
            Path source = Path.of("src/main/java", gap.getKey().replace('.', '/') + ".java");
            if (!Files.exists(source)) continue;
            String prompt = ask("Aşağıdaki Java sınıfında test edilmeyen satır veya dallar var. Bunları "
                    + "kapatacak bir test yazdırmak için Markdown prompt dosyası üret. Bölümler: Rol, "
                    + "Görev, Bağlam, Senaryo (Given/When/Then), Kurallar (src/main değiştirilmez, test "
                    + "gevşetilmez), Kabul kriterleri. Türkçe yaz.\n\n" + Files.readString(source), false);
            Path dir = Files.createDirectories(OUT.resolve("prompts"));
            String name = gap.getKey().substring(gap.getKey().lastIndexOf('.') + 1);
            Files.writeString(dir.resolve(name + ".prompt.md"), prompt);
        }
        report.append("\nPrompt dosyaları: target/agent/prompts\n");
    }

    // ---------- 3. Senaryolar ----------

    private record Scenario(String name, String user, String method, String path,
                            String body, int expected) {
    }

    private record Reply(int status, String body) {
    }

    private void scenarios() throws Exception {
        // Ayarlar komut satırından verilir: ajan her zaman bellek içi veritabanında çalışır
        try (ConfigurableApplicationContext app = SpringApplication.run(BloodbondApplication.class,
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:mem:agent;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--spring.jpa.hibernate.ddl-auto=validate",
                "--spring.jpa.show-sql=false",
                "--spring.sql.init.mode=always",
                "--spring.sql.init.encoding=UTF-8",
                "--spring.sql.init.schema-locations=classpath:db/schema.sql",
                "--logging.file.name=" + LOG)) {
            baseUrl = "http://localhost:" + ((WebServerApplicationContext) app).getWebServer().getPort();
            seed(app.getBean(JdbcTemplate.class));
            fixedRules();
            generatedScenarios();
        }
    }

    private void seed(JdbcTemplate jdbc) throws Exception {
        jdbc.update("INSERT INTO hospitals (user_id, name, city) "
                + "SELECT id, 'Ajan Hastanesi', 'Elazığ' FROM users WHERE email = 'hastane@test.com'");
        hospitalId = jdbc.queryForObject("SELECT MIN(id) FROM hospitals", Long.class);
        donor("donor", 70, LocalDate.now().minusYears(30));
        donor("zayif", 40, LocalDate.now().minusYears(30));
        donor("cocuk", 70, LocalDate.now().minusYears(16));
    }

    private void donor(String user, int weight, LocalDate birth) throws Exception {
        String register = "{\"email\":\"" + user + "@agent.test\",\"password\":\"" + PASSWORD
                + "\",\"role\":\"DONOR\"}";
        require(call("none", "POST", "/api/users/register", register), 201);
        require(call(user, "PUT", "/api/donors/me", "{\"fullName\":\"" + user + "\",\"birthDate\":\""
                + birth + "\",\"bloodGroup\":\"A_POS\",\"weightKg\":" + weight
                + ",\"city\":\"Elazığ\",\"brotherhoodConsent\":false}"), 200);
    }

    private static void require(Reply reply, int status) {
        if (reply.status() != status) {
            throw new IllegalStateException("Hazırlık isteği başarısız: " + reply.status() + " " + reply.body());
        }
    }

    private static String profile(String name, String city) {
        return "{\"fullName\":\"" + name + "\",\"birthDate\":\"" + LocalDate.now().minusYears(30)
                + "\",\"bloodGroup\":\"A_POS\",\"weightKg\":70,\"city\":\"" + city
                + "\",\"brotherhoodConsent\":false}";
    }

    private String appointment(int daysAhead, boolean healthy) {
        return "{\"hospitalId\":" + hospitalId + ",\"component\":\"ERYTHROCYTE\",\"appointmentAt\":\""
                + LocalDate.now().plusDays(daysAhead).atTime(10, 0) + ":00\",\"healthConfirmed\":"
                + healthy + "}";
    }

    /** Açık iş ve yetki kuralları: yapay zekâya bırakılmaz, ihlal pipeline'ı durdurur. */
    private void fixedRules() throws Exception {
        String register = "{\"email\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}";
        List<Scenario> rules = List.of(
                new Scenario("Girişsiz randevu listesi", "none", "GET", "/api/donations", null, 401),
                new Scenario("Bağışçı stok göremez", "donor", "GET", "/api/hospital/stock", null, 403),
                new Scenario("Bağışçı kampanya açamaz", "donor", "POST", "/api/hospital/campaigns", "{}", 403),
                new Scenario("Bağışçı bağış onaylayamaz", "donor", "PUT",
                        "/api/hospital/donations/1/approve?bloodGroup=A_POS", null, 403),
                new Scenario("Hastane rolüyle kayıt olunamaz", "none", "POST", "/api/users/register",
                        register.formatted("x@agent.test", PASSWORD, "HOSPITAL"), 400),
                new Scenario("Aynı e-postayla kayıt", "none", "POST", "/api/users/register",
                        register.formatted("donor@agent.test", PASSWORD, "DONOR"), 400),
                new Scenario("Kısa şifre", "none", "POST", "/api/users/register",
                        register.formatted("y@agent.test", "123", "DONOR"), 400),
                new Scenario("50 kilodan az bağışçı", "zayif", "POST", "/api/donations",
                        appointment(3, true), 400),
                new Scenario("18 yaşından küçük bağışçı", "cocuk", "POST", "/api/donations",
                        appointment(3, true), 400),
                new Scenario("Geçmiş tarihe randevu", "donor", "POST", "/api/donations",
                        appointment(-1, true), 400),
                new Scenario("Sağlık onayı olmadan randevu", "donor", "POST", "/api/donations",
                        appointment(3, false), 400),
                new Scenario("Geçerli randevu", "donor", "POST", "/api/donations", appointment(3, true), 200),
                new Scenario("İkinci bekleyen randevu", "donor", "POST", "/api/donations",
                        appointment(4, true), 400),
                new Scenario("Olmayan stoktan çıkış", "hospital", "POST",
                        "/api/hospital/stock/999999/remove?units=1&reason=x", null, 400),
                new Scenario("Kontenjansız kampanya", "hospital", "POST", "/api/hospital/campaigns",
                        "{\"title\":\"K\",\"eventDate\":\"" + LocalDate.now().plusDays(5)
                                + "\",\"capacity\":0}", 400),
                new Scenario("Çok uzun ad", "donor", "PUT", "/api/donors/me",
                        profile("a".repeat(101), "Elazığ"), 400),
                new Scenario("Çok uzun şehir", "donor", "PUT", "/api/donors/me",
                        profile("donor", "a".repeat(51)), 400),
                new Scenario("Çok uzun ret gerekçesi", "hospital", "PUT",
                        "/api/hospital/donations/1/reject?reason=" + "a".repeat(256), null, 400));
        int passed = 0;
        report.append("\n### Sabit kurallar\n");
        for (Scenario s : rules) {
            Reply reply = call(s.user(), s.method(), s.path(), s.body());
            if (reply.status() == s.expected()) {
                passed++;
            } else {
                blockers.add("Kural ihlali: " + s.name() + " (beklenen " + s.expected()
                        + ", gelen " + reply.status() + ")");
                report.append("- ❌ ").append(describe(s, reply)).append('\n');
            }
        }
        report.append(passed).append('/').append(rules.size()).append(" kural sağlandı.\n");
    }

    private void generatedScenarios() throws Exception {
        report.append("\n### Yapay zekânın ürettiği senaryolar\n");
        String answer = ask("Sen bir test mühendisisin. Aşağıdaki Spring Boot uygulaması için sınır "
                + "değerleri ve hatalı girdileri zorlayan en fazla 15 HTTP senaryosu üret. Yalnızca JSON "
                + "dizisi döndür. Her öğe: {\"name\": Türkçe kısa ad, \"user\": \"none\"|\"donor\"|"
                + "\"hospital\", \"method\": \"GET\"|\"POST\"|\"PUT\"|\"DELETE\", \"path\": /api/ ile "
                + "başlayan yol (sorgu parametreleri dahil), \"body\": JSON nesnesi veya null, "
                + "\"expected\": beklenen HTTP durum kodu}. Kurallar: geçersiz istek 400, girişsiz 401, "
                + "yetkisiz 403. Bugün " + LocalDate.now() + ". Hastane kimliği " + hospitalId
                + ". donor: 30 yaşında, 70 kg, A_POS, Elazığ, 3 gün sonraya bekleyen randevusu var.\n\n"
                + cut(sources("src/main/java/org/example/controller") + sources("src/main/java/org/example/dto")
                + sources("src/main/java/org/example/service")
                + Files.readString(Path.of("src/main/java/org/example/config/SecurityConfig.java")), 60000), true);
        if (llmError != null) {
            report.append(answer);
            return;
        }
        List<Scenario> scenarios;
        try {
            scenarios = parse(answer);
        } catch (Exception e) {
            report.append("Yapay zekâ cevabı okunamadı: ").append(e.getMessage()).append('\n');
            return;
        }
        int matched = 0;
        List<String> suspicious = new ArrayList<>();
        for (Scenario s : scenarios) {
            Reply reply = call(s.user(), s.method(), s.path(), s.body());
            if (reply.status() >= 500) {
                blockers.add("Sunucu hatası: " + s.name() + " (" + reply.status() + ")");
                suspicious.add("❌ " + describe(s, reply));
            } else if (reply.status() != s.expected()) {
                suspicious.add("⚠️ İncelenmeli: " + describe(s, reply));
            } else {
                matched++;
            }
        }
        report.append(scenarios.size()).append(" senaryo çalıştı, ").append(matched)
                .append(" tanesi beklendiği gibi.\n");
        suspicious.forEach(s -> report.append("- ").append(s).append('\n'));
        if (!suspicious.isEmpty()) {
            report.append("\n### Olası nedenler (yapay zekâ, uygulama loguyla)\n")
                    .append(ask("Aşağıdaki senaryolarda beklenmeyen cevap alındı. Her biri için hatanın "
                            + "uygulamada mı yoksa beklentide mi olduğunu Türkçe, tek cümleyle yaz.\n\n"
                            + cut(String.join("\n", suspicious), 5000) + "\n\nUygulama logu:\n"
                            + tail(LOG, 8000), false));
        }
    }

    private List<Scenario> parse(String answer) {
        String json = answer.substring(answer.indexOf('['), answer.lastIndexOf(']') + 1);
        List<Scenario> list = new ArrayList<>();
        for (JsonNode n : JSON.readTree(json)) {
            String path = n.path("path").asString("");
            String method = n.path("method").asString("");
            if (!path.startsWith("/api/") || !List.of("GET", "POST", "PUT", "DELETE").contains(method)) continue;
            JsonNode body = n.path("body");
            list.add(new Scenario(n.path("name").asString("adsız"), n.path("user").asString("none"),
                    method, path.replace(" ", "%20"),
                    body.isMissingNode() || body.isNull() ? null
                            : body.isString() ? body.asString() : body.toString(),
                    n.path("expected").asInt(0)));
            if (list.size() == 15) break;
        }
        return list;
    }

    private static String describe(Scenario s, Reply reply) {
        return s.name() + ": " + s.method() + " " + s.path() + " (" + s.user() + ") beklenen "
                + s.expected() + ", gelen " + reply.status() + " " + cut(reply.body(), 150);
    }

    private Reply call(String user, String method, String path, String body) {
        try {
            var request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30))
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body));
            if (body != null) request.header("Content-Type", "application/json");
            if (!"none".equals(user)) {
                String login = "hospital".equals(user)
                        ? "hastane@test.com:Hastane123!" : user + "@agent.test:" + PASSWORD;
                request.header("Authorization", "Basic "
                        + Base64.getEncoder().encodeToString(login.getBytes(StandardCharsets.UTF_8)));
            }
            var response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
            return new Reply(response.statusCode(), response.body());
        } catch (IllegalArgumentException e) {
            return new Reply(0, "İstek kurulamadı: " + e.getMessage());
        } catch (IOException e) {
            return new Reply(0, "Bağlantı hatası: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    // ---------- Gemini ----------

    private String ask(String prompt, boolean json) {
        if (KEY.isBlank()) llmError = "GEMINI_API_KEY tanımlı değil";
        if (llmError != null) return "Yapay zekâ adımı atlandı: " + llmError + "\n";
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
            if (json) body.put("generationConfig", Map.of("responseMimeType", "application/json"));
            var request = HttpRequest.newBuilder(URI.create(API + "/v1beta/models/" + MODEL + ":generateContent"))
                    .timeout(Duration.ofMinutes(3))
                    .header("x-goog-api-key", KEY)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                    .build();
            var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 429 || response.statusCode() == 503) {
                Thread.sleep(Duration.ofSeconds(40));
                response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            }
            if (response.statusCode() != 200) {
                llmError = "HTTP " + response.statusCode() + " " + cut(response.body(), 300);
                return "Yapay zekâ adımı atlandı: " + llmError + "\n";
            }
            StringBuilder text = new StringBuilder();
            for (JsonNode part : JSON.readTree(response.body()).path("candidates").path(0)
                    .path("content").path("parts")) {
                text.append(part.path("text").asString(""));
            }
            return text.append('\n').toString();
        } catch (Exception e) {
            llmError = e.toString();
            return "Yapay zekâ adımı atlandı: " + llmError + "\n";
        }
    }

    // ---------- Yardımcılar ----------

    private interface NameFilter {
        boolean test(String name);
    }

    private static List<Path> find(Path root, NameFilter filter) throws IOException {
        if (!Files.exists(root)) return List.of();
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(Files::isRegularFile)
                    .filter(p -> filter.test(p.getFileName().toString())).sorted().toList();
        }
    }

    private static String sources(String dir) throws IOException {
        StringBuilder all = new StringBuilder();
        for (Path p : find(Path.of(dir), n -> n.endsWith(".java"))) {
            Files.readAllLines(p).stream().filter(l -> !l.startsWith("import "))
                    .forEach(l -> all.append(l).append('\n'));
        }
        return all.toString();
    }

    private static String testNames() throws IOException {
        StringBuilder names = new StringBuilder();
        for (Path p : find(Path.of("src/test/java/org/example/service"), n -> n.endsWith("Test.java"))) {
            Files.readAllLines(p).stream().map(String::strip).filter(l -> l.startsWith("void "))
                    .forEach(l -> names.append(l, 5, Math.max(5, l.indexOf('('))).append('\n'));
        }
        return names.toString();
    }

    private static String gitDiff() {
        try {
            var p = new ProcessBuilder("git", "diff", "HEAD~1", "--", "src/main/java")
                    .redirectErrorStream(true).start();
            return new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private static String tail(Path file, int max) throws IOException {
        if (!Files.exists(file)) return "";
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        return text.substring(Math.max(0, text.length() - max));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
