package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.adapter.ai.InMemoryReportAiService;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryReportAiServiceTest {

    private final InMemoryReportAiService assistant = new InMemoryReportAiService();

    @Test
    void nameIsDescriptive() {
        assertEquals("Pencocokan kata kunci (lokal)", assistant.getName());
    }

    @Test
    void ranksOnlyReportsSharingMeaningfulWords() {
        Report source = new Report(1, 1, "Dompet hitam", "Dompet kulit, hilang di kantin", "Kantin", ReportType.LOST);
        Report strong = new Report(2, 2, "Dompet kulit hitam", "ditemukan dekat kantin", "Kantin", ReportType.FOUND);
        Report weak = new Report(3, 2, "Tas", "ada dompet di aula", "Aula", ReportType.FOUND);
        Report none = new Report(4, 2, "Payung", "warna biru", "Parkiran", ReportType.FOUND);
        Report onlyStopwords = new Report(5, 2, "", "yang dan di ke", "", ReportType.FOUND);

        List<MatchScore> scores = assistant.rankMatches(source, List.of(strong, weak, none, onlyStopwords));

        assertEquals(2, scores.size());
        MatchScore strongScore = scores.stream().filter(s -> s.reportId() == 2).findFirst().orElseThrow();
        MatchScore weakScore = scores.stream().filter(s -> s.reportId() == 3).findFirst().orElseThrow();
        assertTrue(strongScore.score() > weakScore.score());
        assertTrue(strongScore.score() <= 100);
        assertTrue(weakScore.score() >= 1);
        assertTrue(strongScore.reason().startsWith("Kata yang sama: "));
        assertTrue(strongScore.reason().contains("dompet"));
        assertTrue(strongScore.reason().contains("kantin"));
    }

    @Test
    void scoreIsAtLeastOneEvenForTinyOverlap() {
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 300; i++) {
            longText.append("kata").append(i).append(' ');
        }
        Report source = new Report(1, 1, "Dompet", longText.toString(), "Kantin", ReportType.LOST);
        Report candidate = new Report(2, 2, "Dompet", "", "", ReportType.FOUND);

        List<MatchScore> scores = assistant.rankMatches(source, List.of(candidate));

        assertEquals(1, scores.size());
        assertEquals(1, scores.get(0).score());
    }

    @Test
    void improveDescriptionCapitalizesCleansAndEndsWithPunctuation() {
        assertEquals("Dompet kulit warna hitam.", assistant.improveDescription("Dompet", "  dompet   kulit\nwarna hitam "));
        assertEquals("Sudah rapi.", assistant.improveDescription("", "sudah rapi."));
        assertEquals("Ada yang lihat?", assistant.improveDescription("", "ada yang lihat?"));
        assertEquals("Tolong!", assistant.improveDescription("", "tolong!"));
    }
}
