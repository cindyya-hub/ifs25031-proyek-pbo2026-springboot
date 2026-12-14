package org.delcom.ifs25031springbootkantincheck.domain.entity;

import java.util.List;

public record AIAnalysisResult(
        String source,
        String model,
        String generatedAt,
        String warning,
        String ringkasanEksekutif,
        String menuPalingDiminati,
        List<String> perbandinganPopularitas,
        List<String> polaPerubahanMinat,
        List<Rekomendasi> rekomendasiMenu
) {
    public record Rekomendasi(String judul, String alasan, String prioritas) {
    }
}
