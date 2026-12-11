package org.delcom.ifs25018springbootcampuslost.domain.entity;

/**
 * Hasil pencocokan: laporan kandidat, skor kemiripan (1-100) dan alasan singkat.
 */
public record ReportMatch(Report report, int score, String reason) {
}
