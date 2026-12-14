package org.delcom.ifs25031springbootkantincheck.adapter.ai;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisInput;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisResult;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyTrendItem;
import org.delcom.ifs25031springbootkantincheck.domain.repository.AIAnalyzerPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adapter AI. Mendukung endpoint OpenAI-compatible (OPENAI_*) dan Gemini REST
 * (GEMINI_API_KEY). Jika tidak ada kunci / gagal, memakai ringkasan statistik
 * deterministik supaya UI tetap berfungsi.
 */
public class AiInsightsAdapter implements AIAnalyzerPort {

    private static final Logger LOG = LoggerFactory.getLogger(AiInsightsAdapter.class);
    private static final Locale LOCALE_ID = Locale.of("id", "ID");

    private static final String JSON_CONTENT = "content";
    private static final String JSON_PARTS = "parts";
    private static final String MIME_JSON = "application/json";
    private static final String PRIORITY_HIGH = "Tinggi";
    private static final String PRIORITY_MEDIUM = "Sedang";
    private static final String SUFFIX_PILIHAN = " pilihan.";

    private static final String SYSTEM_PROMPT =
            "Jawab hanya dengan JSON terstruktur berbahasa Indonesia yang sesuai schema. "
                    + "Gunakan angka nyata dari input.";

    private final String openAiEndpoint;
    private final String openAiKey;
    private final String openAiModel;
    private final String geminiKey;
    private final String geminiModel;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AiInsightsAdapter(
            String openAiEndpoint,
            String openAiKey,
            String openAiModel,
            String geminiKey,
            String geminiModel,
            ObjectMapper objectMapper
    ) {
        this.openAiEndpoint = openAiEndpoint == null ? "" : openAiEndpoint.trim();
        this.openAiKey = openAiKey == null ? "" : openAiKey.trim();
        this.openAiModel = openAiModel == null || openAiModel.isBlank()
                ? "gpt-4o-mini"
                : openAiModel.trim();
        this.geminiKey = geminiKey == null ? "" : geminiKey.trim();
        this.geminiModel = geminiModel == null || geminiModel.isBlank()
                ? "gemini-4-hydrogen"
                : geminiModel.trim();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public AIAnalysisResult analyzeMenuTrends(AIAnalysisInput input) {
        if (isConfigured(openAiKey)) {
            try {
                return callOpenAi(input);
            } catch (Exception exception) {
                LOG.warn("Analisis AI (OpenAI-compatible) gagal, memakai fallback statistik.",
                        exception);
                return buildStatisticalFallback(input,
                        "Layanan AI sedang tidak tersedia; menampilkan ringkasan "
                                + "statistik deterministik dari database.");
            }
        }

        if (isConfigured(geminiKey)) {
            try {
                return callGemini(input);
            } catch (Exception exception) {
                LOG.warn("Analisis Gemini gagal, memakai fallback statistik.", exception);
                return buildStatisticalFallback(input,
                        "Layanan Gemini AI sedang tidak tersedia; menampilkan ringkasan "
                                + "statistik deterministik dari database.");
            }
        }

        return buildStatisticalFallback(input,
                "Kunci API AI belum dikonfigurasi pada server; menampilkan ringkasan "
                        + "statistik lokal dari database.");
    }

    private AIAnalysisResult callOpenAi(AIAnalysisInput input) throws Exception {
        String endpoint = openAiEndpoint.isEmpty()
                ? "https://api.openai.com/v1"
                : stripTrailingSlashes(openAiEndpoint);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", openAiModel);
        body.put("temperature", 0.4);
        body.put("response_format", Map.of("type", "json_object"));
        body.put("messages", List.of(
                Map.of("role", "system", JSON_CONTENT, SYSTEM_PROMPT),
                Map.of("role", "user", JSON_CONTENT, buildPrompt(input))
        ));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint + "/chat/completions"))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", MIME_JSON)
                .header("Authorization", "Bearer " + openAiKey)
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException(
                    "Endpoint AI mengembalikan status " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String rawText = root.path("choices").path(0).path("message").path(JSON_CONTENT)
                .asString("");
        return parseInsight(rawText, openAiModel, "openai");
    }

    private AIAnalysisResult callGemini(AIAnalysisInput input) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of(
                JSON_PARTS, List.of(Map.of("text", SYSTEM_PROMPT))));
        body.put("contents", List.of(Map.of(
                "role", "user",
                JSON_PARTS, List.of(Map.of("text", buildPrompt(input))))));
        body.put("generationConfig", Map.of(
                "responseMimeType", MIME_JSON,
                "temperature", 0.4));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        "https://generativelanguage.googleapis.com/v1beta/models/"
                                + geminiModel + ":generateContent?key=" + geminiKey))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", MIME_JSON)
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException(
                    "Endpoint Gemini mengembalikan status " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String rawText = root.path("candidates").path(0)
                .path(JSON_CONTENT).path(JSON_PARTS).path(0).path("text").asString("");
        return parseInsight(rawText, geminiModel, "gemini");
    }

    private AIAnalysisResult parseInsight(String rawText, String model, String source) {
        String cleaned = stripMarkdownFence(rawText);
        JsonNode parsed = objectMapper.readTree(cleaned);

        List<AIAnalysisResult.Rekomendasi> recommendations = new ArrayList<>();
        JsonNode recommendationNode = parsed.path("rekomendasiMenu");
        if (recommendationNode.isArray()) {
            for (int i = 0; i < recommendationNode.size(); i++) {
                JsonNode item = recommendationNode.get(i);
                recommendations.add(new AIAnalysisResult.Rekomendasi(
                        text(item, "judul", "Optimasi Porsi Harian"),
                        text(item, "alasan", "Berdasarkan data pilihan minggu terakhir."),
                        PRIORITY_HIGH.equals(text(item, "prioritas", "")) ? PRIORITY_HIGH : PRIORITY_MEDIUM
                ));
            }
        }

        return new AIAnalysisResult(
                source,
                model,
                Instant.now().toString(),
                null,
                text(parsed, "ringkasanEksekutif",
                        "Analisis menu harian berhasil dibuat oleh Gemini."),
                text(parsed, "menuPalingDiminati",
                        "Data menu terpopuler tersedia."),
                stringList(parsed.path("perbandinganPopularitas")),
                stringList(parsed.path("polaPerubahanMinat")),
                recommendations
        );
    }

    private String buildPrompt(AIAnalysisInput input) {
        return """
                Kamu adalah analis operasional kantin kampus Institut Teknologi Del (KantinCheck).
                Analisis data pilihan menu mahasiswa berikut (dalam Bahasa Indonesia yang ringkas, akurat, dan operasional):
                %s

                Berikan:
                1. ringkasanEksekutif (2-3 kalimat padat berbasis angka nyata)
                2. menuPalingDiminati (1 kalimat menyebut menu terlaris hari ini & 7 hari terakhir)
                3. perbandinganPopularitas (3 poin perbandingan konkret antar menu)
                4. polaPerubahanMinat (3 poin tren harian selama 7 hari terakhir)
                5. rekomendasiMenu (3 rekomendasi operasional kantin dengan judul, alasan, dan prioritas 'Tinggi' atau 'Sedang').
                %s
                """.formatted(objectMapper.writeValueAsString(input), promptHint(input.prompt()));
    }

    private AIAnalysisResult buildStatisticalFallback(
            AIAnalysisInput input,
            String warning
    ) {
        List<AIAnalysisInput.MenuInput> sorted7d = new ArrayList<>(input.menus());
        sorted7d.sort(Comparator.comparingInt(
                AIAnalysisInput.MenuInput::sevenDayCount).reversed());

        List<AIAnalysisInput.MenuInput> sortedToday = new ArrayList<>(input.menus());
        sortedToday.sort(Comparator.comparingInt(
                AIAnalysisInput.MenuInput::todayCount).reversed());

        AIAnalysisInput.MenuInput top7d = sorted7d.isEmpty() ? null : sorted7d.get(0);
        AIAnalysisInput.MenuInput topToday = sortedToday.isEmpty() ? null : sortedToday.get(0);
        AIAnalysisInput.MenuInput secondToday =
                sortedToday.size() > 1 ? sortedToday.get(1) : null;
        AIAnalysisInput.MenuInput last7d = sorted7d.isEmpty()
                ? null
                : sorted7d.get(sorted7d.size() - 1);

        int participationRate = input.totalStudents() > 0
                ? Math.round(((float) input.todaySelections() / input.totalStudents()) * 100)
                : 0;
        int unselected = Math.max(0, input.totalStudents() - input.todaySelections());

        List<DailyTrendItem> trendCopy = new ArrayList<>(input.weeklyTrend());
        DailyTrendItem peakDay = trendCopy.stream()
                .max(Comparator.comparingInt(DailyTrendItem::count))
                .orElse(null);
        DailyTrendItem lowDay = trendCopy.stream()
                .min(Comparator.comparingInt(DailyTrendItem::count))
                .orElse(null);

        int totalWeekly = input.weeklyTrend().stream().mapToInt(DailyTrendItem::count).sum();

        return new AIAnalysisResult(
                "statistical-fallback",
                "local-statistics",
                Instant.now().toString(),
                warning,
                "Dari " + input.totalStudents() + " mahasiswa terdaftar, "
                        + input.todaySelections() + " mahasiswa (" + participationRate
                        + "%) telah memilih menu hari ini. Total akumulasi pilihan "
                        + "7 hari terakhir mencapai " + totalWeekly + " porsi.",
                describeTopMenus(topToday, top7d),
                buildComparison(topToday, secondToday, sorted7d),
                buildPatterns(peakDay, lowDay, unselected),
                buildFallbackRecommendations(top7d, last7d, unselected)
        );
    }

    private static String describeTopMenus(
            AIAnalysisInput.MenuInput topToday,
            AIAnalysisInput.MenuInput top7d
    ) {
        if (topToday == null) {
            return "Belum ada data pilihan menu untuk dianalisis.";
        }
        AIAnalysisInput.MenuInput weeklyTop = top7d != null ? top7d : topToday;
        return topToday.namaMenu() + " memimpin hari ini dengan "
                + topToday.todayCount() + " pilihan, sementara secara mingguan "
                + weeklyTop.namaMenu()
                + " mencatat " + weeklyTop.sevenDayCount() + SUFFIX_PILIHAN;
    }

    private static List<String> buildComparison(
            AIAnalysisInput.MenuInput topToday,
            AIAnalysisInput.MenuInput secondToday,
            List<AIAnalysisInput.MenuInput> sorted7d
    ) {
        List<String> comparison = new ArrayList<>();
        if (topToday != null && secondToday != null) {
            comparison.add(topToday.namaMenu() + " (" + topToday.todayCount() + " porsi) unggul "
                    + (topToday.todayCount() - secondToday.todayCount()) + " porsi di atas "
                    + secondToday.namaMenu() + " (" + secondToday.todayCount()
                    + " porsi) hari ini.");
        } else {
            comparison.add("Data perbandingan menunggu pilihan tambahan.");
        }
        sorted7d.stream().limit(2).forEach(menu -> comparison.add(
                menu.namaMenu() + " (Rp" + formatNumber(menu.harga()) + ") mencatat "
                        + menu.sevenDayCount() + " porsi dalam 7 hari terakhir."));
        return comparison;
    }

    private static List<String> buildPatterns(
            DailyTrendItem peakDay,
            DailyTrendItem lowDay,
            int unselected
    ) {
        List<String> patterns = new ArrayList<>();
        patterns.add(peakDay != null
                ? "Puncak partisipasi minggu ini terjadi pada hari " + peakDay.hari()
                + " (" + peakDay.tanggal() + ") sebanyak " + peakDay.count() + SUFFIX_PILIHAN
                : "Tren puncak belum tersedia.");
        patterns.add(lowDay != null
                ? "Volume terendah tercatat pada hari " + lowDay.hari()
                + " (" + lowDay.tanggal() + ") sebanyak " + lowDay.count() + SUFFIX_PILIHAN
                : "Tren terendah belum tersedia.");
        patterns.add("Saat ini tersisa " + unselected
                + " mahasiswa yang belum menentukan pilihan hari ini.");
        return patterns;
    }

    private static List<AIAnalysisResult.Rekomendasi> buildFallbackRecommendations(
            AIAnalysisInput.MenuInput top7d,
            AIAnalysisInput.MenuInput last7d,
            int unselected
    ) {
        String topName = top7d != null ? top7d.namaMenu() : "Menu Utama";
        int topCount = top7d != null ? top7d.sevenDayCount() : 0;
        String lastName = last7d != null ? last7d.namaMenu() : "-";

        List<AIAnalysisResult.Rekomendasi> recommendations = new ArrayList<>();
        recommendations.add(new AIAnalysisResult.Rekomendasi(
                "Prioritaskan Stok " + topName,
                "Menjadi menu paling konsisten selama 7 hari dengan total "
                        + topCount
                        + " pilihan mahasiswa.",
                PRIORITY_HIGH
        ));
        recommendations.add(new AIAnalysisResult.Rekomendasi(
                "Pengingat Mahasiswa Sebelum Batas Waktu",
                "Masih terdapat " + unselected
                        + " mahasiswa yang belum memilih menu hari ini.",
                PRIORITY_HIGH
        ));
        recommendations.add(new AIAnalysisResult.Rekomendasi(
                "Variasi Menu Pendamping untuk Kategori Minat Rendah",
                "Menu peringkat bawah (" + lastName
                        + ") dapat dirotasi atau dipasangkan dengan promo paket.",
                PRIORITY_MEDIUM
        ));
        return recommendations;
    }

    private static String promptHint(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "";
        }
        return "Instruksi tambahan dari pengguna (patuhi bila relevan): " + prompt.trim();
    }

    private static boolean isConfigured(String key) {
        return key != null
                && !key.isBlank()
                && !"MY_GEMINI_API_KEY".equals(key)
                && !"MY_OPENAI_KEY".equals(key);
    }

    private static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        String result = value.isMissingNode() ? "" : value.asString("");
        return result == null || result.isBlank() ? fallback : result;
    }

    private static List<String> stringList(JsonNode node) {
        List<String> items = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                items.add(node.get(i).asString(""));
            }
        }
        return items;
    }

    private static String stripMarkdownFence(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.startsWith("```")) {
            int firstLineEnd = text.indexOf('\n');
            if (firstLineEnd >= 0) {
                text = text.substring(firstLineEnd + 1);
            }
            if (text.endsWith("```")) {
                text = text.substring(0, text.length() - 3);
            }
        }
        return text.trim();
    }

    private static String formatNumber(int value) {
        return NumberFormat.getInstance(LOCALE_ID).format(value);
    }

    private static String stripTrailingSlashes(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(0, end);
    }
}
