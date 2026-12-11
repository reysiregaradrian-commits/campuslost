package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;

import org.delcom.ifs25018springbootcampuslost.adapter.repository.ReportRepository;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportUseCaseCategoryDateTest {

    private static final LocalDate TODAY = LocalDate.now();

    private ReportRepository repository;
    private ReportUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new ReportRepository();
        useCase = new ReportUseCase(repository, new IReportAiService() {
            @Override
            public String getName() {
                return "stub";
            }

            @Override
            public List<MatchScore> rankMatches(Report source, List<Report> candidates) {
                return candidates.stream().map(c -> new MatchScore(c.getId(), 60, "Mirip.")).toList();
            }

            @Override
            public String improveDescription(String itemName, String roughDescription) {
                return roughDescription;
            }
        });
    }

    private static Report report(ReportType type, ReportCategory category, LocalDate date) {
        return new Report(1, 1, "Dompet", "", "Kantin", type, ReportStatus.OPEN, null,
                LocalDateTime.now(), category, date);
    }

    @Test
    void oldAddReportDefaultsToOtherCategoryAndToday() throws Exception {
        Report created = useCase.addReport(1, "Dompet", "hitam", "Kantin", ReportType.LOST);
        assertEquals(ReportCategory.OTHER, created.getCategory());
        assertEquals(TODAY, created.getIncidentDate());
    }

    @Test
    void addReportStoresCategoryAndIncidentDate() throws Exception {
        Report created = useCase.addReport(1, "Dompet", "hitam", "Kantin", ReportType.LOST,
                ReportCategory.WALLET_CARD, TODAY.minusDays(3));
        Report stored = repository.findById(created.getId()).orElseThrow();
        assertEquals(ReportCategory.WALLET_CARD, stored.getCategory());
        assertEquals(TODAY.minusDays(3), stored.getIncidentDate());
    }

    @Test
    void futureIncidentDateIsRejected() {
        assertThrows(ValidationException.class, () -> useCase.addReport(1, "Dompet", "", "Kantin",
                ReportType.LOST, ReportCategory.OTHER, TODAY.plusDays(1)));
    }

    @Test
    void oldUpdateKeepsCategoryAndDate() throws Exception {
        Report created = useCase.addReport(1, "Dompet", "", "Kantin", ReportType.LOST,
                ReportCategory.KEYS, TODAY.minusDays(2));
        useCase.updateReportForUser(1, created.getId(), "Kunci motor", null, null, null, null, null, false);
        Report stored = repository.findById(created.getId()).orElseThrow();
        assertEquals("Kunci motor", stored.getItemName());
        assertEquals(ReportCategory.KEYS, stored.getCategory());
        assertEquals(TODAY.minusDays(2), stored.getIncidentDate());
    }

    @Test
    void newUpdateChangesCategoryAndDate() throws Exception {
        Report created = useCase.addReport(1, "Dompet", "", "Kantin", ReportType.LOST);
        useCase.updateReportForUser(1, created.getId(), null, null, null, null, null, null, false,
                ReportCategory.BAG, TODAY.minusDays(4));
        Report stored = repository.findById(created.getId()).orElseThrow();
        assertEquals(ReportCategory.BAG, stored.getCategory());
        assertEquals(TODAY.minusDays(4), stored.getIncidentDate());
    }

    @Test
    void sameCategoryRaisesScoreWithoutDateBonus() {
        Report lost = report(ReportType.LOST, ReportCategory.WALLET_CARD, TODAY.minusDays(2));
        Report found = report(ReportType.FOUND, ReportCategory.WALLET_CARD, TODAY.minusDays(1));
        MatchScore refined = ReportUseCase.refineScore(lost, found, new MatchScore(2, 60, "Mirip."));
        assertEquals(60 + ReportUseCase.CATEGORY_BONUS, refined.score());
    }

    @Test
    void differentCategoryLowersScore() {
        Report lost = report(ReportType.LOST, ReportCategory.WALLET_CARD, TODAY.minusDays(2));
        Report found = report(ReportType.FOUND, ReportCategory.ELECTRONICS, TODAY.minusDays(1));
        MatchScore refined = ReportUseCase.refineScore(lost, found, new MatchScore(2, 60, "Mirip."));
        assertEquals(60 - ReportUseCase.CATEGORY_PENALTY, refined.score());
    }

    @Test
    void foundBeforeLostLowersScoreAndOtherCategoryIsNeutral() {
        Report lost = report(ReportType.LOST, ReportCategory.OTHER, TODAY.minusDays(2));
        Report found = report(ReportType.FOUND, ReportCategory.WALLET_CARD, TODAY.minusDays(10));
        MatchScore refined = ReportUseCase.refineScore(lost, found, new MatchScore(2, 60, "Mirip."));
        assertEquals(60 - ReportUseCase.DATE_REVERSED_PENALTY, refined.score());
    }

    @Test
    void farApartDatesLowerScore() {
        Report lost = report(ReportType.LOST, ReportCategory.OTHER, TODAY.minusDays(90));
        Report found = report(ReportType.FOUND, ReportCategory.OTHER, TODAY);
        MatchScore refined = ReportUseCase.refineScore(lost, found, new MatchScore(2, 60, "Mirip."));
        assertEquals(60 - ReportUseCase.DATE_FAR_PENALTY, refined.score());
    }

    @Test
    void legacyReportsWithoutCategoryKeepTheAssistantScoreAndReason() {
        Report lost = report(ReportType.LOST, ReportCategory.OTHER, TODAY);
        Report found = report(ReportType.FOUND, ReportCategory.OTHER, TODAY);
        MatchScore refined = ReportUseCase.refineScore(lost, found, new MatchScore(2, 60, "Mirip."));
        assertEquals(60, refined.score());
        assertEquals("Mirip.", refined.reason());
    }

    @Test
    void zeroScoreIsNeverBoostedAndScoreIsCapped() {
        Report lost = report(ReportType.LOST, ReportCategory.WALLET_CARD, TODAY.minusDays(2));
        Report found = report(ReportType.FOUND, ReportCategory.WALLET_CARD, TODAY.minusDays(1));
        assertEquals(0, ReportUseCase.refineScore(lost, found, new MatchScore(2, 0, "x")).score());
        assertEquals(100, ReportUseCase.refineScore(lost, found, new MatchScore(2, 98, "x")).score());
    }

    @Test
    void searchAlsoMatchesCategoryLabel() throws Exception {
        useCase.addReport(1, "Benda hitam", "", "Kantin", ReportType.LOST, ReportCategory.KEYS, TODAY);
        assertEquals(1, useCase.searchReports("kunci").size());
    }
}
