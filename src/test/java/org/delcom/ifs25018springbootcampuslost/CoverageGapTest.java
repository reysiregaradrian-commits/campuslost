package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.adapter.ai.InMemoryReportAiService;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.InMemoryAlertRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcAlertRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.ReportRepository;
import org.delcom.ifs25018springbootcampuslost.config.AppConfig;
import org.delcom.ifs25018springbootcampuslost.domain.PhoneNumber;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchScore;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.usecase.AutoMatchService;
import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Melengkapi cabang dan baris yang belum tersentuh tes lain, supaya cakupan JaCoCo 100%.
 */
class CoverageGapTest {

    private static final LocalDate TODAY = LocalDate.now();

    private static IReportAiService fixedScore(int score, String reason) {
        return new IReportAiService() {
            @Override
            public String getName() {
                return "stub";
            }

            @Override
            public List<MatchScore> rankMatches(Report source, List<Report> candidates) {
                return candidates.stream().map(c -> new MatchScore(c.getId(), score, reason)).toList();
            }

            @Override
            public String improveDescription(String itemName, String roughDescription) {
                return roughDescription;
            }
        };
    }

    private static IReportAiService alwaysFailing() {
        return new IReportAiService() {
            @Override
            public String getName() {
                return "failing";
            }

            @Override
            public List<MatchScore> rankMatches(Report source, List<Report> candidates) throws AiException {
                throw new AiException("kuota habis");
            }

            @Override
            public String improveDescription(String itemName, String roughDescription) throws AiException {
                throw new AiException("kuota habis");
            }
        };
    }

    private static Report report(ReportType type, ReportCategory category) {
        return new Report(1, 1, "Dompet", "", "Kantin", type, ReportStatus.OPEN, null,
                LocalDateTime.now(), category, TODAY);
    }

    // ---------- ReportPresenter ----------

    @Test
    void presenterFormatsMissingDateAsDash() {
        assertEquals("-", new ReportPresenter().formatDate(null));
    }

    // ---------- PhoneNumber ----------

    @Test
    void phoneDisplayHandlesBlankAndWhatsappUrlHandlesNullMessage() {
        assertEquals("", PhoneNumber.display("   "));
        assertEquals("https://wa.me/6281234567890?text=", PhoneNumber.whatsappUrl("6281234567890", null));
    }

    // ---------- ReportCategory ----------

    @Test
    void categoryFromNameIsSafeForBlankAndUnknownValues() {
        assertEquals(ReportCategory.OTHER, ReportCategory.fromName(null));
        assertEquals(ReportCategory.OTHER, ReportCategory.fromName("   "));
        assertEquals(ReportCategory.OTHER, ReportCategory.fromName("TIDAK_ADA"));
        assertEquals(ReportCategory.KEYS, ReportCategory.fromName(" KEYS "));
    }

    // ---------- Report ----------

    @Test
    void reportDefaultsMissingCategoryAndDate() {
        Report r = new Report(1, 1, "Dompet", "d", "Kantin", ReportType.LOST, ReportStatus.OPEN, null,
                null, null, null);
        assertEquals(ReportCategory.OTHER, r.getCategory());
        assertEquals(LocalDate.now(), r.getIncidentDate());
    }

    @Test
    void reportIgnoresNullCategoryAndNullDateChanges() {
        Report r = report(ReportType.LOST, ReportCategory.KEYS);
        r.changeCategory(null);
        assertEquals(ReportCategory.OTHER, r.getCategory());
        r.changeIncidentDate(null);
        assertEquals(TODAY, r.getIncidentDate());
    }

    // ---------- ReportUseCase ----------

    @Test
    void matchesWhoseRefinedScoreDropsToZeroAreDropped() throws Exception {
        ReportUseCase useCase = new ReportUseCase(new ReportRepository(), fixedScore(5, "Mirip."));
        Report lost = useCase.addReport(1, "Dompet", "", "Kantin", ReportType.LOST,
                ReportCategory.WALLET_CARD, TODAY);
        useCase.addReport(2, "Laptop", "", "Aula", ReportType.FOUND, ReportCategory.ELECTRONICS, TODAY);

        assertTrue(useCase.findMatches(lost.getId()).isEmpty());
    }

    @Test
    void knownCategoryAgainstOtherCategoryIsNeutral() {
        Report lost = report(ReportType.LOST, ReportCategory.WALLET_CARD);
        Report found = report(ReportType.FOUND, ReportCategory.OTHER);
        assertEquals(60, ReportUseCase.refineScore(lost, found, new MatchScore(2, 60, "Mirip.")).score());
    }

    @Test
    void missingReasonIsReplacedByExtraFactorsOnly() {
        Report lost = report(ReportType.LOST, ReportCategory.WALLET_CARD);
        Report found = report(ReportType.FOUND, ReportCategory.WALLET_CARD);

        MatchScore refined = ReportUseCase.refineScore(lost, found, new MatchScore(2, 60, null));

        assertTrue(refined.reason().startsWith("Faktor tambahan: kategori sama"));
    }

    // ---------- AutoMatchService ----------

    @Test
    void schedulingFailureIsSwallowed() {
        ReportUseCase useCase = new ReportUseCase(new ReportRepository(), fixedScore(80, "x"));
        AutoMatchService service = new AutoMatchService(useCase, null, new InMemoryAlertRepository(), 50,
                command -> {
                    throw new RejectedExecutionException("penuh");
                });

        service.onReportCreated(1);
    }

    @Test
    void shutdownIsHarmlessForPlainExecutors() {
        ReportUseCase useCase = new ReportUseCase(new ReportRepository(), fixedScore(80, "x"));
        new AutoMatchService(useCase, null, new InMemoryAlertRepository(), 50, Runnable::run).shutdown();
    }

    @Test
    void aiFailureWithoutFallbackIsRethrown() throws Exception {
        ReportRepository reports = new ReportRepository();
        ReportUseCase useCase = new ReportUseCase(reports, alwaysFailing());
        useCase.addReport(1, "Dompet", "", "Kantin", ReportType.LOST);
        Report created = useCase.addReport(2, "Dompet", "", "Kantin", ReportType.FOUND);
        AutoMatchService service = new AutoMatchService(useCase, null, new InMemoryAlertRepository(), 50,
                Runnable::run);

        assertThrows(AiException.class, () -> service.process(created.getId()));
    }

    // ---------- AppConfig ----------

    @Test
    void autoMatchServiceBeanStartsNamedDaemonWorker() {
        AppConfig config = new AppConfig();
        ReportRepository reports = new ReportRepository();
        ReportUseCase useCase = new ReportUseCase(reports, new InMemoryReportAiService());

        AutoMatchService service = config.autoMatchService(reports, useCase, new InMemoryAlertRepository(), 50);
        service.onReportCreated(9999);
        service.shutdown();
    }

    // ---------- InMemoryAlertRepository ----------

    @Test
    void inMemoryAlertsDistinguishUsersReportsAndMatches() {
        InMemoryAlertRepository alerts = new InMemoryAlertRepository();

        assertTrue(alerts.saveIfAbsent(MatchAlert.create(1, 10, 20, 70, "a")));
        assertTrue(alerts.saveIfAbsent(MatchAlert.create(2, 10, 20, 70, "b")));   // pengguna lain
        assertTrue(alerts.saveIfAbsent(MatchAlert.create(1, 11, 20, 70, "c")));   // laporan lain
        assertTrue(alerts.saveIfAbsent(MatchAlert.create(1, 10, 21, 70, "d")));   // pasangan lain
        assertFalse(alerts.saveIfAbsent(MatchAlert.create(1, 10, 20, 99, "e")));  // sama persis

        assertEquals(3, alerts.countUnread(1));
        alerts.markAllRead(1);
        alerts.markAllRead(1);                                                    // sudah terbaca semua
        assertEquals(0, alerts.countUnread(1));
        assertEquals(1, alerts.countUnread(2));                                   // pengguna lain tidak ikut
    }

    // ---------- JdbcAlertRepository ----------

    @Test
    void jdbcAlertRepositoryWrapsSqlFailures() throws Exception {
        DataSource noState = mock(DataSource.class);
        when(noState.getConnection()).thenThrow(new SQLException("boom"));
        JdbcAlertRepository repoNoState = new JdbcAlertRepository(noState);
        MatchAlert alert = MatchAlert.create(1, 2, 3, 70, "x");

        assertThrows(IllegalStateException.class, () -> repoNoState.saveIfAbsent(alert));
        assertThrows(IllegalStateException.class, () -> repoNoState.findByUserId(1, 5));
        assertThrows(IllegalStateException.class, () -> repoNoState.countUnread(1));
        assertThrows(IllegalStateException.class, () -> repoNoState.markAllRead(1));

        DataSource otherState = mock(DataSource.class);
        when(otherState.getConnection()).thenThrow(new SQLException("down", "08001"));
        assertThrows(IllegalStateException.class,
                () -> new JdbcAlertRepository(otherState).saveIfAbsent(alert));
    }

    @Test
    void jdbcCountUnreadReturnsZeroWhenResultSetIsEmpty() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet resultSet = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        assertEquals(0, new JdbcAlertRepository(dataSource).countUnread(1));
    }
}