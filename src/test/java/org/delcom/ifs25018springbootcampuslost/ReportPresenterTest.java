package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportMatch;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportPresenterTest {

    private ReportPresenter presenter;

    @BeforeEach
    void setUp() {
        presenter = new ReportPresenter();
    }

    @Test
    void renderEmptyList() {
        assertEquals("Belum ada laporan barang",
                presenter.renderReportList(Collections.emptyList(), "Papan Barang"));
        assertEquals("Belum ada laporan barang", presenter.emptyMessage());
    }

    @Test
    void renderEmptySearchResults() {
        assertEquals("Laporan tidak ditemukan",
                presenter.renderSearchResults(Collections.emptyList(), "xyz"));
        assertEquals("Laporan tidak ditemukan", presenter.notFoundMessage());
    }

    @Test
    void renderListAndSearchResults() {
        Report r1 = new Report(1, 1, "Dompet", "", "Kantin", ReportType.LOST);
        Report r2 = new Report(2, 1, "Kunci", "", "Parkiran", ReportType.FOUND);

        String listOutput = presenter.renderReportList(List.of(r1, r2), "Papan Barang");
        assertTrue(listOutput.contains("=== Papan Barang ==="));
        assertTrue(listOutput.contains("[1] Dompet | Kantin | [Hilang] | [Terbuka]"));
        assertTrue(listOutput.contains("[2] Kunci | Parkiran | [Ditemukan] | [Terbuka]"));

        String searchOutput = presenter.renderSearchResults(List.of(r1), "Dompet");
        assertTrue(searchOutput.contains("=== Hasil Pencarian: \"Dompet\" ==="));
    }

    @Test
    void renderSummaryAndMatches() {
        assertEquals("Hilang: 3 | Ditemukan: 2 | Dikembalikan: 1", presenter.renderSummary(3, 2, 1));

        Report r1 = new Report(1, 1, "Dompet", "", "Kantin", ReportType.FOUND);
        Report r2 = new Report(2, 1, "Tas", "", "Aula", ReportType.FOUND);
        ReportMatch m1 = new ReportMatch(r1, 90, "Warna sama");
        ReportMatch m2 = new ReportMatch(r2, 40, "Lokasi dekat");

        assertEquals("[1] Dompet | Kantin | [Ditemukan] | [Terbuka] — kecocokan 90%: Warna sama",
                presenter.renderMatch(m1));

        String output = presenter.renderMatches(List.of(m1, m2));
        assertTrue(output.startsWith("=== Kandidat Cocok ===\n"));
        assertTrue(output.contains("kecocokan 90%"));
        assertTrue(output.endsWith("kecocokan 40%: Lokasi dekat"));

        assertEquals("Belum ada laporan lawan yang cocok", presenter.renderMatches(Collections.emptyList()));
        assertEquals("Belum ada laporan lawan yang cocok", presenter.noMatchMessage());
    }

    @Test
    void formatDateTime() {
        LocalDateTime dt = LocalDateTime.of(2026, 11, 1, 9, 5, 7);
        assertEquals("2026-11-01 09:05:07", presenter.formatDateTime(dt));
        assertEquals("-", presenter.formatDateTime(null));
    }
}
