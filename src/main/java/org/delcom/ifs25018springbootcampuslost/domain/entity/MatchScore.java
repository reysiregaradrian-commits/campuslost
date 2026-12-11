package org.delcom.ifs25018springbootcampuslost.domain.entity;

/**
 * Skor mentah dari asisten pencocokan untuk satu laporan kandidat.
 */
public record MatchScore(int reportId, int score, String reason) {
}
