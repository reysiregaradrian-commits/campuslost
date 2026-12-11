package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.usecase.AlertUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.AutoMatchService;
import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;

import org.delcom.ifs25018springbootcampuslost.adapter.repository.InMemoryAlertRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.ReportRepository;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoMatchServiceTest {

    private static final int OWNER_A = 1;
    private static final int OWNER_B = 2;

    private ReportRepository reports;
    private InMemoryAlertRepository alerts;

    @BeforeEach
    void setUp() {
        reports = new ReportRepository();
        alerts = new InMemoryAlertRepository();
    }

    private static IReportAiService fixedScore(int score) {
        return new IReportAiService() {
            @Override
            public String getName() {
                return "stub";
            }

            @Override
            public List<MatchScore> rankMatches(Report source, List<Report> candidates) {
                return candidates.stream().map(c -> new MatchScore(c.getId(), score, "Mirip.")).toList();
            }

            @Override
            public String improveDescription(String itemName, String roughDescription) {
                return roughDescription;
            }
        };
    }

    private static IReportAiService failing(AtomicInteger calls) {
        return new IReportAiService() {
            @Override
            public String getName() {
                return "failing";
            }

            @Override
            public List<MatchScore> rankMatches(Report source, List<Report> candidates) throws AiException {
                calls.incrementAndGet();
                throw new AiException("kuota habis");
            }

            @Override
            public String improveDescription(String itemName, String roughDescription) throws AiException {
                throw new AiException("kuota habis");
            }
        };
    }

    private AutoMatchService service(IReportAiService primary, IReportAiService fallback, int minScore) {
        ReportUseCase primaryCase = new ReportUseCase(reports, primary);
        ReportUseCase fallbackCase = fallback == null ? null : new ReportUseCase(reports, fallback);
        return new AutoMatchService(primaryCase, fallbackCase, alerts, minScore, Runnable::run);
    }

    @Test
    void notifiesBothOwnersWhenScoreReachesThreshold() throws Exception {
        ReportUseCase useCase = new ReportUseCase(reports, fixedScore(80));
        Report existing = useCase.addReport(OWNER_A, "Dompet hitam", "kulit", "Kantin", ReportType.LOST);
        Report created = useCase.addReport(OWNER_B, "Dompet kulit", "hitam", "Gedung 7", ReportType.FOUND);

        int count = service(fixedScore(80), null, 50).process(created.getId());

        assertEquals(2, count);
        List<MatchAlert> forNewOwner = alerts.findByUserId(OWNER_B, 10);
        List<MatchAlert> forOldOwner = alerts.findByUserId(OWNER_A, 10);
        assertEquals(1, forNewOwner.size());
        assertEquals(1, forOldOwner.size());
        assertEquals(created.getId(), forNewOwner.get(0).reportId());
        assertEquals(existing.getId(), forNewOwner.get(0).matchedReportId());
        assertEquals(existing.getId(), forOldOwner.get(0).reportId());
        assertEquals(created.getId(), forOldOwner.get(0).matchedReportId());
        assertTrue(forOldOwner.get(0).message().contains("Dompet hitam"));
        assertEquals(1, alerts.countUnread(OWNER_A));
    }

    @Test
    void scoreBelowThresholdCreatesNothing() throws Exception {
        ReportUseCase useCase = new ReportUseCase(reports, fixedScore(40));
        useCase.addReport(OWNER_A, "Dompet", "", "Kantin", ReportType.LOST);
        Report created = useCase.addReport(OWNER_B, "Dompet", "", "Kantin", ReportType.FOUND);

        assertEquals(0, service(fixedScore(40), null, 50).process(created.getId()));
        assertEquals(0, alerts.countUnread(OWNER_A));
        assertEquals(0, alerts.countUnread(OWNER_B));
    }

    @Test
    void ownReportsAreNeverNotified() throws Exception {
        ReportUseCase useCase = new ReportUseCase(reports, fixedScore(90));
        useCase.addReport(OWNER_A, "Dompet", "", "Kantin", ReportType.LOST);
        Report created = useCase.addReport(OWNER_A, "Dompet", "", "Kantin", ReportType.FOUND);

        assertEquals(0, service(fixedScore(90), null, 50).process(created.getId()));
    }

    @Test
    void runningTwiceDoesNotDuplicateAlerts() throws Exception {
        ReportUseCase useCase = new ReportUseCase(reports, fixedScore(80));
        useCase.addReport(OWNER_A, "Dompet", "", "Kantin", ReportType.LOST);
        Report created = useCase.addReport(OWNER_B, "Dompet", "", "Kantin", ReportType.FOUND);
        AutoMatchService service = service(fixedScore(80), null, 50);

        assertEquals(2, service.process(created.getId()));
        assertEquals(0, service.process(created.getId()));
        assertEquals(1, alerts.findByUserId(OWNER_A, 10).size());
    }

    @Test
    void fallsBackWhenPrimaryAssistantFails() throws Exception {
        ReportUseCase useCase = new ReportUseCase(reports, fixedScore(80));
        useCase.addReport(OWNER_A, "Dompet", "", "Kantin", ReportType.LOST);
        Report created = useCase.addReport(OWNER_B, "Dompet", "", "Kantin", ReportType.FOUND);
        AtomicInteger primaryCalls = new AtomicInteger();

        int count = service(failing(primaryCalls), fixedScore(75), 50).process(created.getId());

        assertEquals(1, primaryCalls.get());
        assertEquals(2, count);
    }

    @Test
    void onReportCreatedNeverThrowsEvenWhenEverythingFails() throws Exception {
        ReportUseCase useCase = new ReportUseCase(reports, fixedScore(80));
        Report created = useCase.addReport(OWNER_B, "Dompet", "", "Kantin", ReportType.FOUND);

        // Tanpa cadangan dan AI gagal: tidak boleh melempar ke pemanggil.
        service(failing(new AtomicInteger()), null, 50).onReportCreated(created.getId());
        // Laporan tidak ada: juga tidak boleh melempar.
        service(fixedScore(80), null, 50).onReportCreated(9999);
        assertEquals(0, alerts.countUnread(OWNER_B));
    }

    @Test
    void alertsCanBeMarkedRead() throws Exception {
        alerts.saveIfAbsent(MatchAlert.create(OWNER_A, 1, 2, 70, "tes"));
        assertEquals(1, new AlertUseCase(alerts).unreadCount(OWNER_A));
        new AlertUseCase(alerts).markAllRead(OWNER_A);
        assertEquals(0, new AlertUseCase(alerts).unreadCount(OWNER_A));
        assertTrue(new AlertUseCase(alerts).listFor(OWNER_A).get(0).read());
    }
}
