package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcReportRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.SchemaInitializer;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Role;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoryTest {

    private JdbcUserRepository userRepository;
    private JdbcReportRepository reportRepository;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:test_" + System.nanoTime() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");

        SchemaInitializer.initialize(dataSource);
        userRepository = new JdbcUserRepository(dataSource);
        reportRepository = new JdbcReportRepository(dataSource);
    }

    @Test
    void userCrudFlow() {
        User created = userRepository.saveNew("andi", "hash1", "Andi", Role.USER);
        assertTrue(created.getId() > 0);
        assertNull(created.getPhotoPath());

        assertTrue(userRepository.findById(created.getId()).isPresent());
        assertTrue(userRepository.findById(999).isEmpty());
        assertTrue(userRepository.findByUsername("ANDI").isPresent());
        assertTrue(userRepository.findByUsername("tidakada").isEmpty());

        created.changeFullName("Andi Wijaya");
        created.changePasswordHash("hash2");
        created.changePhotoPath("profiles/a.png");
        userRepository.save(created);

        User reloaded = userRepository.findById(created.getId()).orElseThrow();
        assertEquals("Andi Wijaya", reloaded.getFullName());
        assertEquals("hash2", reloaded.getPasswordHash());
        assertEquals("profiles/a.png", reloaded.getPhotoPath());

        assertEquals(1, userRepository.findAll().size());
        assertTrue(userRepository.deleteById(created.getId()));
        assertFalse(userRepository.deleteById(created.getId()));
    }

    @Test
    void reportCrudFlow() {
        User u1 = userRepository.saveNew("u1", "h", "User 1", Role.USER);
        User u2 = userRepository.saveNew("u2", "h", "User 2", Role.USER);

        Report r1 = reportRepository.save(u1.getId(), "Dompet", "Kulit hitam", "Kantin", ReportType.LOST);
        assertTrue(r1.getId() > 0);
        assertEquals(ReportStatus.OPEN, r1.getStatus());
        assertNull(r1.getPhotoPath());

        r1.changeItemName("Dompet Kulit");
        r1.changeDescription("Ada kartu ATM");
        r1.changeLocation("Perpustakaan");
        r1.changeType(ReportType.FOUND);
        r1.changeStatus(ReportStatus.RETURNED);
        r1.changePhotoPath("reports/dompet.png");
        reportRepository.save(r1);

        Report loaded = reportRepository.findById(r1.getId()).orElseThrow();
        assertEquals("Dompet Kulit", loaded.getItemName());
        assertEquals("Ada kartu ATM", loaded.getDescription());
        assertEquals("Perpustakaan", loaded.getLocation());
        assertEquals(ReportType.FOUND, loaded.getType());
        assertEquals(ReportStatus.RETURNED, loaded.getStatus());
        assertEquals("reports/dompet.png", loaded.getPhotoPath());
        assertNotNull(loaded.getCreatedAt());

        r1.changePhotoPath(null);
        reportRepository.save(r1);
        assertNull(reportRepository.findById(r1.getId()).orElseThrow().getPhotoPath());

        Report manual = new Report(500, u2.getId(), "Manual", "d", "Aula", ReportType.LOST,
                ReportStatus.OPEN, "reports/m.png", LocalDateTime.of(2026, 11, 1, 9, 0));
        reportRepository.save(manual);
        assertTrue(reportRepository.findById(500).isPresent());

        Report manualNoPhoto = new Report(501, u2.getId(), "Manual2", "d", "Aula", ReportType.FOUND,
                ReportStatus.OPEN, null, LocalDateTime.of(2026, 11, 1, 9, 0));
        reportRepository.save(manualNoPhoto);
        assertTrue(reportRepository.findById(501).isPresent());
        assertTrue(reportRepository.findById(9999).isEmpty());

        List<Report> u1List = reportRepository.findByUserId(u1.getId());
        assertEquals(1, u1List.size());
        assertEquals(3, reportRepository.findAll().size());

        assertTrue(reportRepository.deleteById(r1.getId()));
        assertFalse(reportRepository.deleteById(r1.getId()));
    }
}
