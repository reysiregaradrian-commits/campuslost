package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportStatus;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.entity.SortOption;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortOptionTest {

    private static Report report(int id, ReportType type, LocalDateTime createdAt) {
        return new Report(id, 1, "Barang " + id, "", "Kampus", type, ReportStatus.OPEN, null, createdAt);
    }

    @Test
    void sortsByCreatedAtNewestAndOldest() {
        LocalDateTime base = LocalDateTime.of(2026, 11, 1, 8, 0);
        List<Report> list = new ArrayList<>();
        list.add(report(1, ReportType.LOST, base));
        list.add(report(2, ReportType.LOST, base.plusHours(2)));
        list.add(report(3, ReportType.LOST, base.plusHours(1)));

        list.sort(SortOption.NEWEST.comparator());
        assertEquals(List.of(2, 3, 1), list.stream().map(Report::getId).toList());

        list.sort(SortOption.OLDEST.comparator());
        assertEquals(List.of(1, 3, 2), list.stream().map(Report::getId).toList());
    }

    @Test
    void createdAtTiesAreBrokenById() {
        LocalDateTime same = LocalDateTime.of(2026, 11, 1, 8, 0);
        List<Report> list = new ArrayList<>(List.of(
                report(1, ReportType.LOST, same),
                report(2, ReportType.LOST, same)
        ));

        list.sort(SortOption.NEWEST.comparator());
        assertEquals(2, list.get(0).getId());

        list.sort(SortOption.OLDEST.comparator());
        assertEquals(1, list.get(0).getId());
    }

    @Test
    void sortsByReportType() {
        LocalDateTime base = LocalDateTime.of(2026, 11, 1, 8, 0);
        List<Report> list = new ArrayList<>();
        list.add(report(1, ReportType.FOUND, base));
        list.add(report(2, ReportType.LOST, base));

        list.sort(SortOption.LOST_FIRST.comparator());
        assertEquals(ReportType.LOST, list.get(0).getType());

        list.sort(SortOption.FOUND_FIRST.comparator());
        assertEquals(ReportType.FOUND, list.get(0).getType());
    }

    @Test
    void labels() {
        assertEquals("Terbaru", SortOption.NEWEST.getLabel());
        assertEquals("Terlama", SortOption.OLDEST.getLabel());
        assertEquals("Barang hilang dulu", SortOption.LOST_FIRST.getLabel());
        assertEquals("Barang temuan dulu", SortOption.FOUND_FIRST.getLabel());
    }
}
