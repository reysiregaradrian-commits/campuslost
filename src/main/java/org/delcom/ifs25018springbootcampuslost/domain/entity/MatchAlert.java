package org.delcom.ifs25018springbootcampuslost.domain.entity;

import java.time.LocalDateTime;

/**
 * Pemberitahuan bahwa laporan milik seorang pengguna kemungkinan cocok dengan laporan lain.
 *
 * @param id              0 untuk pemberitahuan yang belum disimpan
 * @param userId          penerima pemberitahuan
 * @param reportId        laporan milik penerima
 * @param matchedReportId laporan lain yang kemungkinan cocok
 * @param score           skor kemiripan 1-100
 * @param message         kalimat siap tampil
 */
public record MatchAlert(
        int id,
        int userId,
        int reportId,
        int matchedReportId,
        int score,
        String message,
        LocalDateTime createdAt,
        boolean read
) {
    public static MatchAlert create(int userId, int reportId, int matchedReportId, int score, String message) {
        return new MatchAlert(0, userId, reportId, matchedReportId, score, message, LocalDateTime.now(), false);
    }
}
