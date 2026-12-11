package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportMatch;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportTest {

    @Test
    void shortConstructorDefaultsToOpenWithoutPhoto() {
        Report r = new Report(1, 10, "Dompet", "Warna hitam", "Kantin", ReportType.LOST);

        assertEquals(1, r.getId());
        assertEquals(10, r.getUserId());
        assertEquals("Dompet", r.getItemName());
        assertEquals("Warna hitam", r.getDescription());
        assertEquals("Kantin", r.getLocation());
        assertEquals(ReportType.LOST, r.getType());
        assertEquals("Hilang", r.getType().getLabel());
        assertEquals(ReportStatus.OPEN, r.getStatus());
        assertEquals("Terbuka", r.getStatus().getLabel());
        assertNull(r.getPhotoPath());
        assertNotNull(r.getCreatedAt());
        assertTrue(r.isLost());
        assertTrue(r.isOpen());
    }

    @Test
    void fullConstructorAndNullSafeStrings() {
        LocalDateTime created = LocalDateTime.of(2026, 11, 1, 8, 0);
        Report r = new Report(2, 10, null, null, null, ReportType.FOUND,
                ReportStatus.RETURNED, "reports/a.jpg", created);

        assertEquals("", r.getItemName());
        assertEquals("", r.getDescription());
        assertEquals("", r.getLocation());
        assertEquals("Ditemukan", r.getType().getLabel());
        assertEquals("Dikembalikan", r.getStatus().getLabel());
        assertEquals("reports/a.jpg", r.getPhotoPath());
        assertEquals(created, r.getCreatedAt());
        assertFalse(r.isLost());
        assertFalse(r.isOpen());
    }

    @Test
    void mutators() {
        Report r = new Report(1, 10, "Lama", "Lama", "Lama", ReportType.LOST);

        r.changeItemName("Baru");
        r.changeDescription("Deskripsi baru");
        r.changeLocation("Perpustakaan");
        r.changeType(ReportType.FOUND);
        r.changeStatus(ReportStatus.RETURNED);
        r.changePhotoPath("reports/x.jpg");

        assertEquals("Baru", r.getItemName());
        assertEquals("Deskripsi baru", r.getDescription());
        assertEquals("Perpustakaan", r.getLocation());
        assertEquals(ReportType.FOUND, r.getType());
        assertEquals(ReportStatus.RETURNED, r.getStatus());
        assertEquals("reports/x.jpg", r.getPhotoPath());

        r.changeItemName(null);
        r.changeDescription(null);
        r.changeLocation(null);
        assertEquals("", r.getItemName());
        assertEquals("", r.getDescription());
        assertEquals("", r.getLocation());
    }

    @Test
    void reportMatchRecordKeepsValues() {
        Report r = new Report(1, 10, "Dompet", "", "Kantin", ReportType.LOST);
        ReportMatch match = new ReportMatch(r, 80, "mirip");

        assertEquals(r, match.report());
        assertEquals(80, match.score());
        assertEquals("mirip", match.reason());
    }
}
