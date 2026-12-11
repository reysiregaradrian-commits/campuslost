package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcAlertRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcReportRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.SchemaInitializer;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Role;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcAlertRepositoryTest {

    private JdbcAlertRepository alerts;
    private JdbcReportRepository reports;
    private User owner;
    private User other;
    private Report lost;
    private Report found;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:alerts_" + System.nanoTime() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");

        SchemaInitializer.initialize(dataSource);
        SchemaInitializer.initialize(dataSource); // aman dijalankan berulang
        JdbcUserRepository users = new JdbcUserRepository(dataSource);
        reports = new JdbcReportRepository(dataSource);
        alerts = new JdbcAlertRepository(dataSource);

        owner = users.saveNew("andi", "h", "Andi", Role.USER);
        other = users.saveNew("budi", "h", "Budi", Role.USER);
        lost = reports.save(owner.getId(), "Dompet", "hitam", "Kantin", ReportType.LOST);
        found = reports.save(other.getId(), "Dompet kulit", "hitam", "Gedung 7", ReportType.FOUND);
    }

    @Test
    void savesListsCountsAndMarksRead() {
        assertTrue(alerts.saveIfAbsent(MatchAlert.create(owner.getId(), lost.getId(), found.getId(), 82, "Cocok!")));

        assertEquals(1, alerts.countUnread(owner.getId()));
        assertEquals(0, alerts.countUnread(other.getId()));

        List<MatchAlert> list = alerts.findByUserId(owner.getId(), 10);
        assertEquals(1, list.size());
        assertEquals(82, list.get(0).score());
        assertEquals("Cocok!", list.get(0).message());
        assertFalse(list.get(0).read());

        alerts.markAllRead(owner.getId());
        assertEquals(0, alerts.countUnread(owner.getId()));
        assertTrue(alerts.findByUserId(owner.getId(), 10).get(0).read());
    }

    @Test
    void duplicatePairIsIgnored() {
        assertTrue(alerts.saveIfAbsent(MatchAlert.create(owner.getId(), lost.getId(), found.getId(), 82, "a")));
        assertFalse(alerts.saveIfAbsent(MatchAlert.create(owner.getId(), lost.getId(), found.getId(), 90, "b")));
        assertEquals(1, alerts.findByUserId(owner.getId(), 10).size());
    }

    @Test
    void newestFirstAndLimitApplied() {
        Report third = reports.save(other.getId(), "Dompet lain", "", "Aula", ReportType.FOUND);
        alerts.saveIfAbsent(MatchAlert.create(owner.getId(), lost.getId(), found.getId(), 60, "pertama"));
        alerts.saveIfAbsent(MatchAlert.create(owner.getId(), lost.getId(), third.getId(), 70, "kedua"));

        List<MatchAlert> limited = alerts.findByUserId(owner.getId(), 1);
        assertEquals(1, limited.size());
        assertEquals("kedua", limited.get(0).message());
    }

    @Test
    void deletingAReportRemovesItsAlertsInsteadOfBlockingTheDelete() {
        alerts.saveIfAbsent(MatchAlert.create(owner.getId(), lost.getId(), found.getId(), 82, "x"));
        alerts.saveIfAbsent(MatchAlert.create(other.getId(), found.getId(), lost.getId(), 82, "y"));

        reports.deleteById(found.getId());

        assertTrue(reports.findById(found.getId()).isEmpty());
        assertEquals(0, alerts.findByUserId(owner.getId(), 10).size());
        assertEquals(0, alerts.findByUserId(other.getId(), 10).size());
    }

    @Test
    void alertForMissingReportIsSkippedNotThrown() {
        assertFalse(alerts.saveIfAbsent(MatchAlert.create(owner.getId(), 9999, found.getId(), 80, "z")));
    }
}
