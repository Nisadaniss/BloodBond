package org.example.agent;

import org.w3c.dom.Element;
import tools.jackson.databind.json.JsonMapper;
import javax.xml.parsers.DocumentBuilderFactory;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

public class QualityAgent {
    private static final String MODEL =
            System.getenv().getOrDefault("AGENT_MODEL", "qwen2.5-coder:7b");

    public static void main(String[] args) throws Exception {
        Path reports = Path.of("target/surefire-reports");
        if (!Files.exists(reports)) {
            System.out.println("Önce Maven > test çalıştır.");
            return;
        }

        int total = 0, failed = 0, skipped = 0;
        StringBuilder failures = new StringBuilder();
        List<Path> files;
        try (var s = Files.list(reports)) {
            files = s.filter(p -> p.toString().endsWith(".xml")).toList();
        }
        for (Path file : files) {
            var doc = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder().parse(file.toFile());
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
            System.out.println("Test sonucu bulunamadı.");
            return;
        }

        double rate = 100.0 * (total - failed - skipped) / total;
        StringBuilder out = new StringBuilder("# Kalite Raporu - " + LocalDateTime.now()
                + "\n\nToplam: " + total + " | Başarısız: " + failed
                + " | Atlanan: " + skipped
                + String.format(" | Başarı: %%%.1f%n", rate));

        Path history = Path.of("agent-history.csv");
        if (Files.exists(history)) {
            String[] last = Files.readAllLines(history).getLast().split(",");
            out.append("\n## Önceki çalıştırmaya göre\nTest: ")
                    .append(String.format("%+d", total - Integer.parseInt(last[1])))
                    .append(" | Başarısız: ")
                    .append(String.format("%+d", failed - Integer.parseInt(last[2])))
                    .append('\n');
        }
        Files.writeString(history, LocalDateTime.now() + "," + total + "," + failed + "\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);

        if (failed > 0) {
            out.append("\n## Kök neden analizi\n").append(ask(
                    "Aşağıdaki Java testleri başarısız oldu. Benzer hataları grupla, "
                            + "olası kök nedeni ve düzeltme önerisini Türkçe yaz.\n\n"
                            + cut(failures.toString(), 6000)
                            + "\nSon kod değişiklikleri:\n" + cut(gitDiff(), 5000)));
        }

        out.append("\n## Eksik test önerileri\n");
        Path services = Path.of("src/main/java/org/example/service");
        List<Path> untested;
        try (var s = Files.list(services)) {
            untested = s.filter(p -> !Files.exists(Path.of("src/test/java/org/example/service",
                    p.getFileName().toString().replace(".java", "Test.java")))).toList();
        }
        for (Path p : untested.stream().limit(3).toList()) {
            String answer = ask(
                    "Aşağıdaki Java servisi için test edilmesi gereken durumları yaz. "
                            + "Yalnızca Türkçe maddeler, her madde tek cümle: durum ve beklenen sonuç. "
                            + "KESİNLİKLE kod yazma. Kodda olmayan davranış uydurma.\n\n"
                            + cut(Files.readString(p), 5000));
            out.append("\n### ").append(p.getFileName()).append('\n')
                    .append(answer.replaceAll("(?s)```.*?```", ""));
        }

        Files.writeString(Path.of("target/agent-report.md"), out);
        System.out.println(out);
    }

    private static String ask(String prompt) {
        try {
            JsonMapper json = new JsonMapper();
            String body = json.writeValueAsString(Map.of("model", MODEL, "prompt", prompt,
                    "stream", false, "options", Map.of("num_ctx", 8192)));
            var request = HttpRequest.newBuilder(URI.create("http://localhost:11434/api/generate"))
                    .timeout(Duration.ofMinutes(5))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            var response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return "LLM hatası: " + response.body() + "\n";
            return json.readTree(response.body()).get("response").asString() + "\n";
        } catch (Exception e) {
            return "LLM'e ulaşılamadı: " + e.getMessage() + "\n";
        }
    }

    private static String gitDiff() {
        try {
            var p = new ProcessBuilder("git", "diff", "HEAD~1", "--", "src/main")
                    .redirectErrorStream(true).start();
            return new String(p.getInputStream().readAllBytes());
        } catch (Exception e) {
            return "";
        }
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}