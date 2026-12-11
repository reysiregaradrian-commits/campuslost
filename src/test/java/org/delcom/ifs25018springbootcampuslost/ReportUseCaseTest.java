package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;

import org.delcom.ifs25018springbootcampuslost.adapter.repository.ReportRepository;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportMatch;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.entity.SortOption;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportUseCaseTest {

    private static final int USER_A = 1;
    private static final int USER_B = 2;

    private FakeAssistant assistant;
    private ReportUseCase useCase;

    @BeforeEach
    void setUp() {
        assistant = new FakeAssistant();
        useCase = new ReportUseCase(new ReportRepository(), assistant);
    }

    @Test
    void addReportTrimsAndStoresOpenReport() throws Exception {
        Report r = useCase.addReport(USER_A, "  Dompet  ", "  Kulit hitam ", " Kantin ", ReportType.LOST);

        assertEquals(1, r.getId());
        assertEquals("Dompet", r.getItemName());
        assertEquals("Kulit hitam", r.getDescription());
        assertEquals("Kantin", r.getLocation());
        assertTrue(r.isOpen());

        Report noDesc = useCase.addReport(USER_B, "Kunci", null, "Parkiran", ReportType.FOUND);
        assertEquals("", noDesc.getDescription());

        assertEquals(2, useCase.getAllReports().size());
        assertEquals(1, useCase.getReportsByUser(USER_A).size());
        assertEquals(1, useCase.getReportsByUser(USER_B).size());
        assertEquals("Fake AI", useCase.assistantName());
    }

    @Test
    void seedSamplesFillsEmptyRepositoryOnlyOnce() throws Exception {
        assertEquals(5, useCase.seedSamples(USER_A));
        assertEquals(5, useCase.getAllReports().size());
        assertEquals(3, useCase.countOpen(ReportType.LOST));
        assertEquals(2, useCase.countOpen(ReportType.FOUND));

        assertEquals(0, useCase.seedSamples(USER_A));
        assertEquals(5, useCase.getAllReports().size());
    }

    @Test
    void addReportValidations() {
        assertThrows(ValidationException.class, () -> useCase.addReport(USER_A, null, "d", "Kantin", ReportType.LOST));
        assertThrows(ValidationException.class, () -> useCase.addReport(USER_A, "  ", "d", "Kantin", ReportType.LOST));
        assertThrows(ValidationException.class, () -> useCase.addReport(USER_A, "Dompet", "d", null, ReportType.LOST));
        assertThrows(ValidationException.class, () -> useCase.addReport(USER_A, "Dompet", "d", "  ", ReportType.LOST));
        assertThrows(ValidationException.class, () -> useCase.addReport(USER_A, "Dompet", "d", "Kantin", null));
    }

    @Test
    void removeReportSuccessNotFoundAndOwnerCheck() throws Exception {
        Report r = useCase.addReport(USER_A, "Hapus", "", "Kantin", ReportType.LOST);
        assertThrows(ValidationException.class, () -> useCase.removeReportForUser(USER_B, r.getId()));
        useCase.removeReportForUser(USER_A, r.getId());
        assertTrue(useCase.getAllReports().isEmpty());

        Report r2 = useCase.addReport(USER_A, "Hapus 2", "", "Kantin", ReportType.LOST);
        useCase.removeReport(r2.getId());
        assertTrue(useCase.getAllReports().isEmpty());

        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class, () -> useCase.removeReport(99));
        assertEquals(99, ex.getId());
        assertThrows(EntityNotFoundException.class, () -> useCase.removeReportForUser(USER_A, 99));
    }

    @Test
    void updateReportAppliesEachField() throws Exception {
        Report r = useCase.addReport(USER_A, "Lama", "Lama", "Kantin", ReportType.LOST);

        useCase.updateReportForUser(USER_A, r.getId(), " Baru ", " Deskripsi baru ", " Perpustakaan ",
                ReportType.FOUND, ReportStatus.RETURNED, "reports/a.jpg", false);
        Report updated = useCase.getAllReports().get(0);
        assertEquals("Baru", updated.getItemName());
        assertEquals("Deskripsi baru", updated.getDescription());
        assertEquals("Perpustakaan", updated.getLocation());
        assertEquals(ReportType.FOUND, updated.getType());
        assertEquals(ReportStatus.RETURNED, updated.getStatus());
        assertEquals("reports/a.jpg", updated.getPhotoPath());

        useCase.updateReportForUser(USER_A, r.getId(), null, null, null, null, null, null, true);
        assertNull(useCase.getAllReports().get(0).getPhotoPath());

        useCase.updateReport(r.getId(), null, "", null, null, null, null, false);
        assertEquals("", useCase.getAllReports().get(0).getDescription());

        useCase.updateReport(r.getId(), null, null, null, null, null, null, false);
        assertEquals("Baru", useCase.getAllReports().get(0).getItemName());
    }

    @Test
    void updateReportValidationAndOwnership() throws Exception {
        Report r = useCase.addReport(USER_A, "Dompet", "d", "Kantin", ReportType.LOST);
        int id = r.getId();

        assertThrows(ValidationException.class,
                () -> useCase.updateReport(id, "  ", null, null, null, null, null, false));
        assertThrows(ValidationException.class,
                () -> useCase.updateReport(id, null, null, "  ", null, null, null, false));
        assertThrows(EntityNotFoundException.class,
                () -> useCase.updateReport(999, "X", null, null, null, null, null, false));
        assertThrows(ValidationException.class,
                () -> useCase.updateReportForUser(USER_B, id, "X", null, null, null, null, null, false));
        assertThrows(EntityNotFoundException.class,
                () -> useCase.updateReportForUser(USER_A, 999, "X", null, null, null, null, null, false));
    }

    @Test
    void searchSortAndCounters() throws Exception {
        useCase.addReport(USER_A, "Dompet Hitam", "Kulit", "Kantin", ReportType.LOST);
        useCase.addReport(USER_B, "Kunci Motor", "Gantungan Doraemon", "Parkiran", ReportType.FOUND);
        Report returned = useCase.addReport(USER_B, "Botol", "Biru", "Aula", ReportType.FOUND);
        useCase.updateReport(returned.getId(), null, null, null, null, ReportStatus.RETURNED, null, false);

        assertEquals("Dompet Hitam", useCase.searchReports("dompet").get(0).getItemName());
        assertEquals("Kunci Motor", useCase.searchReports("doraemon").get(0).getItemName());
        assertEquals("Botol", useCase.searchReports("AULA").get(0).getItemName());
        assertTrue(useCase.searchReports("tidakada").isEmpty());

        List<Report> lostFirst = useCase.sortReports(SortOption.LOST_FIRST);
        assertEquals(ReportType.LOST, lostFirst.get(0).getType());
        assertEquals(3, useCase.sortReports(SortOption.OLDEST).size());

        assertEquals(1, useCase.countOpen(ReportType.LOST));
        assertEquals(1, useCase.countOpen(ReportType.FOUND));
        assertEquals(1, useCase.countReturned());
    }

    @Test
    void findMatchesFiltersSortsAndLimitsAssistantScores() throws Exception {
        Report lost = useCase.addReport(USER_A, "Dompet", "Hitam", "Kantin", ReportType.LOST);
        Report sameType = useCase.addReport(USER_A, "Dompet lain", "", "Aula", ReportType.LOST);
        Report f1 = useCase.addReport(USER_B, "Dompet kulit", "", "Kantin", ReportType.FOUND);
        Report f2 = useCase.addReport(USER_B, "Dompet hitam", "", "Kantin", ReportType.FOUND);
        Report f3 = useCase.addReport(USER_B, "Kunci", "", "Aula", ReportType.FOUND);
        Report f4 = useCase.addReport(USER_B, "Tas", "", "Aula", ReportType.FOUND);
        Report f5 = useCase.addReport(USER_B, "Payung", "", "Aula", ReportType.FOUND);
        Report f6 = useCase.addReport(USER_B, "Botol", "", "Aula", ReportType.FOUND);
        useCase.updateReport(f5.getId(), null, null, null, null, ReportStatus.RETURNED, null, false);

        assistant.scores = List.of(
                new MatchScore(f1.getId(), 80, "mirip"),
                new MatchScore(f2.getId(), 150, "sangat mirip"),
                new MatchScore(f3.getId(), 0, "nol"),
                new MatchScore(999, 90, "id asing"),
                new MatchScore(f4.getId(), 40, "agak"),
                new MatchScore(sameType.getId(), 95, "salah tipe"),
                new MatchScore(f5.getId(), 99, "sudah kembali"),
                new MatchScore(f6.getId(), 10, "lemah")
        );

        List<ReportMatch> matches = useCase.findMatches(lost.getId());

        assertEquals(ReportUseCase.MAX_MATCHES, matches.size());
        assertEquals(f2.getId(), matches.get(0).report().getId());
        assertEquals(100, matches.get(0).score());
        assertEquals("sangat mirip", matches.get(0).reason());
        assertEquals(f1.getId(), matches.get(1).report().getId());
        assertEquals(f4.getId(), matches.get(2).report().getId());

        List<Integer> sentIds = assistant.lastCandidates.stream().map(Report::getId).sorted().toList();
        assertEquals(List.of(f1.getId(), f2.getId(), f3.getId(), f4.getId(), f6.getId()), sentIds);
        assertEquals(lost.getId(), assistant.lastSource.getId());
    }

    @Test
    void findMatchesEdgeCases() throws Exception {
        assertThrows(EntityNotFoundException.class, () -> useCase.findMatches(404));

        Report lost = useCase.addReport(USER_A, "Dompet", "", "Kantin", ReportType.LOST);
        assertTrue(useCase.findMatches(lost.getId()).isEmpty());
        assertEquals(0, assistant.rankCalls);

        Report found = useCase.addReport(USER_B, "Dompet", "", "Kantin", ReportType.FOUND);
        assistant.failWith = new AiException("kuota habis");
        AiException ex = assertThrows(AiException.class, () -> useCase.findMatches(lost.getId()));
        assertEquals("kuota habis", ex.getMessage());

        useCase.updateReport(lost.getId(), null, null, null, null, ReportStatus.RETURNED, null, false);
        assertThrows(ValidationException.class, () -> useCase.findMatches(lost.getId()));
        assertTrue(found.isOpen());
    }

    @Test
    void improveDescriptionValidatesAndDelegates() throws Exception {
        assertThrows(ValidationException.class, () -> useCase.improveDescription("Dompet", null));
        assertThrows(ValidationException.class, () -> useCase.improveDescription("Dompet", "   "));

        assertEquals("Deskripsi rapi.", useCase.improveDescription("  Dompet ", "  dompet item  "));
        assertEquals("Dompet", assistant.lastName);
        assertEquals("dompet item", assistant.lastRough);

        useCase.improveDescription(null, "apa saja");
        assertEquals("", assistant.lastName);

        assistant.failWith = new AiException("gagal");
        assertThrows(AiException.class, () -> useCase.improveDescription("Dompet", "x"));
    }

    private static class FakeAssistant implements IReportAiService {

        List<MatchScore> scores = List.of();
        AiException failWith;
        int rankCalls;
        Report lastSource;
        List<Report> lastCandidates;
        String lastName;
        String lastRough;

        @Override
        public String getName() {
            return "Fake AI";
        }

        @Override
        public List<MatchScore> rankMatches(Report source, List<Report> candidates) throws AiException {
            rankCalls++;
            if (failWith != null) {
                throw failWith;
            }
            lastSource = source;
            lastCandidates = candidates;
            return scores;
        }

        @Override
        public String improveDescription(String itemName, String roughDescription) throws AiException {
            if (failWith != null) {
                throw failWith;
            }
            lastName = itemName;
            lastRough = roughDescription;
            return "Deskripsi rapi.";
        }
    }
}
