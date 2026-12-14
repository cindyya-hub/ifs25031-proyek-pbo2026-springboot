package org.delcom.ifs25031springbootkantincheck.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisInput;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisResult;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyTrendItem;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AiInsightsAdapterTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void usesStatisticalFallbackWhenNoKeyConfigured() {
        AiInsightsAdapter adapter = new AiInsightsAdapter(
                null, null, null, null, null, mapper);

        AIAnalysisResult result = adapter.analyzeMenuTrends(input());

        assertThat(result.source()).isEqualTo("statistical-fallback");
        assertThat(result.model()).isEqualTo("local-statistics");
        assertThat(result.warning()).contains("belum dikonfigurasi");
        assertThat(result.ringkasanEksekutif()).contains("12 mahasiswa").contains("75%");
        assertThat(result.menuPalingDiminati()).contains("Nasi Ayam");
        assertThat(result.perbandinganPopularitas()).isNotEmpty();
        assertThat(result.polaPerubahanMinat()).hasSize(3);
        assertThat(result.rekomendasiMenu()).hasSize(3);
        assertThat(result.rekomendasiMenu().get(0).prioritas()).isEqualTo("Tinggi");
    }

    @Test
    void treatsPlaceholderKeysAsUnconfigured() {
        AiInsightsAdapter adapter = new AiInsightsAdapter(
                null, "MY_OPENAI_KEY", null, "MY_GEMINI_API_KEY", null, mapper);

        AIAnalysisResult result = adapter.analyzeMenuTrends(input());

        assertThat(result.source()).isEqualTo("statistical-fallback");
    }

    @Test
    void parsesOpenAiCompatibleResponseIncludingMarkdownFence() throws Exception {
        String insightJson = mapper.writeValueAsString(Map.of(
                "ringkasanEksekutif", "Ringkasan dari model.",
                "menuPalingDiminati", "Nasi Ayam paling diminati.",
                "perbandinganPopularitas", List.of("Nasi Ayam unggul."),
                "polaPerubahanMinat", List.of("Tren naik."),
                "rekomendasiMenu", List.of(Map.of(
                        "judul", "Tambah stok",
                        "alasan", "Permintaan tinggi",
                        "prioritas", "Tinggi"),
                        Map.of(
                                "judul", "Promo",
                                "alasan", "Menarik minat",
                                "prioritas", "Rendah"))));
        String fenced = "```json\n" + insightJson + "\n```";

        HttpServer server = startServer(200, mapper.writeValueAsString(Map.of(
                "choices", List.of(Map.of("message", Map.of("content", fenced))))));
        try {
            AiInsightsAdapter adapter = new AiInsightsAdapter(
                    "http://localhost:" + server.getAddress().getPort(),
                    "kunci-uji", "gpt-uji", null, null, mapper);

            AIAnalysisResult result = adapter.analyzeMenuTrends(input());

            assertThat(result.source()).isEqualTo("openai");
            assertThat(result.model()).isEqualTo("gpt-uji");
            assertThat(result.warning()).isNull();
            assertThat(result.ringkasanEksekutif()).isEqualTo("Ringkasan dari model.");
            assertThat(result.menuPalingDiminati()).isEqualTo("Nasi Ayam paling diminati.");
            assertThat(result.rekomendasiMenu()).hasSize(2);
            assertThat(result.rekomendasiMenu().get(0).judul()).isEqualTo("Tambah stok");
            assertThat(result.rekomendasiMenu().get(0).prioritas()).isEqualTo("Tinggi");
            assertThat(result.rekomendasiMenu().get(1).prioritas()).isEqualTo("Sedang");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fallsBackWhenOpenAiReturnsServerError() throws Exception {
        HttpServer server = startServer(500, "{\"error\":\"boom\"}");
        try {
            AiInsightsAdapter adapter = new AiInsightsAdapter(
                    "http://localhost:" + server.getAddress().getPort(),
                    "kunci-uji", null, null, null, mapper);

            AIAnalysisResult result = adapter.analyzeMenuTrends(input());

            assertThat(result.source()).isEqualTo("statistical-fallback");
            assertThat(result.warning()).contains("Layanan AI sedang tidak tersedia");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fallsBackWhenOpenAiPayloadIsInvalidJson() throws Exception {
        HttpServer server = startServer(200,
                "{\"choices\":[{\"message\":{\"content\":\"bukan-json\"}}]}");
        try {
            AiInsightsAdapter adapter = new AiInsightsAdapter(
                    "http://localhost:" + server.getAddress().getPort(),
                    "kunci-uji", null, null, null, mapper);

            AIAnalysisResult result = adapter.analyzeMenuTrends(input());

            assertThat(result.source()).isEqualTo("statistical-fallback");
        } finally {
            server.stop(0);
        }
    }

    private static AIAnalysisInput input() {
        return new AIAnalysisInput(
                "2026-12-13",
                12,
                9,
                List.of(
                        new AIAnalysisInput.MenuInput("Nasi Ayam", "Makanan Utama", 15000,
                                AvailabilityStatus.TERSEDIA, 4, 22),
                        new AIAnalysisInput.MenuInput("Nasi Goreng", "Makanan Utama", 13000,
                                AvailabilityStatus.TERSEDIA, 3, 18),
                        new AIAnalysisInput.MenuInput("Soto Ayam", "Makanan Utama", 12000,
                                AvailabilityStatus.TERSEDIA, 2, 10)),
                List.of(
                        new DailyTrendItem("2026-12-07", "Sen", 5, "Nasi Ayam", 0),
                        new DailyTrendItem("2026-12-08", "Sel", 4, "Nasi Ayam", -1),
                        new DailyTrendItem("2026-12-09", "Rab", 6, "Nasi Goreng", 2),
                        new DailyTrendItem("2026-12-10", "Kam", 3, "Soto Ayam", -3),
                        new DailyTrendItem("2026-12-11", "Jum", 7, "Nasi Ayam", 4),
                        new DailyTrendItem("2026-12-12", "Sab", 8, "Nasi Goreng", 1),
                        new DailyTrendItem("2026-12-13", "Min", 9, "Nasi Ayam", 1)),
                null);
    }

    private static HttpServer startServer(int status, String body) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server;
    }
}
