package org.delcom.ifs25018springbootcampuslost.adapter.presenter;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportMatch;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ReportPresenter {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"));

    private static final String EMPTY_MESSAGE = "Belum ada laporan barang";
    private static final String NOT_FOUND_MESSAGE = "Laporan tidak ditemukan";
    private static final String NO_MATCH_MESSAGE = "Belum ada laporan lawan yang cocok";

    public String renderReportList(List<Report> reports, String title) {
        if (reports.isEmpty()) {
            return EMPTY_MESSAGE;
        }
        return buildRows(reports, title);
    }

    public String renderSearchResults(List<Report> reports, String keyword) {
        if (reports.isEmpty()) {
            return NOT_FOUND_MESSAGE;
        }
        return buildRows(reports, "Hasil Pencarian: \"" + keyword + "\"");
    }

    public String renderReportRow(Report report) {
        return "[" + report.getId() + "] "
                + report.getItemName()
                + " | "
                + report.getLocation()
                + " | ["
                + report.getType().getLabel()
                + "] | ["
                + report.getStatus().getLabel()
                + "]";
    }

    public String renderSummary(long lost, long found, long returned) {
        return "Hilang: " + lost + " | Ditemukan: " + found + " | Dikembalikan: " + returned;
    }

    public String renderMatch(ReportMatch match) {
        return renderReportRow(match.report())
                + " — kecocokan " + match.score() + "%: "
                + match.reason();
    }

    public String renderMatches(List<ReportMatch> matches) {
        if (matches.isEmpty()) {
            return NO_MATCH_MESSAGE;
        }
        StringBuilder builder = new StringBuilder("=== Kandidat Cocok ===\n");
        for (int i = 0; i < matches.size(); i++) {
            builder.append(renderMatch(matches.get(i)));
            if (i < matches.size() - 1) {
                builder.append("\n");
            }
        }
        return builder.toString();
    }

    public String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "-";
        }
        return dateTime.format(DATE_TIME_FORMAT);
    }

    /** Waktu relatif untuk daftar pemberitahuan, contoh "5 menit lalu". */
    public String formatAgo(LocalDateTime time, LocalDateTime now) {
        if (time == null) {
            return "-";
        }
        long minutes = Duration.between(time, now).toMinutes();
        if (minutes < 1) {
            return "baru saja";
        }
        if (minutes < 60) {
            return minutes + " menit lalu";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " jam lalu";
        }
        long days = hours / 24;
        if (days < 7) {
            return days + " hari lalu";
        }
        return formatDate(time.toLocalDate());
    }

    public String formatDate(LocalDate date) {
        if (date == null) {
            return "-";
        }
        return date.format(DATE_FORMAT);
    }

    public String emptyMessage() {
        return EMPTY_MESSAGE;
    }

    public String notFoundMessage() {
        return NOT_FOUND_MESSAGE;
    }

    public String noMatchMessage() {
        return NO_MATCH_MESSAGE;
    }

    private String buildRows(List<Report> reports, String title) {
        StringBuilder builder = new StringBuilder();
        builder.append("=== ").append(title).append(" ===\n");
        for (int i = 0; i < reports.size(); i++) {
            builder.append(renderReportRow(reports.get(i)));
            if (i < reports.size() - 1) {
                builder.append("\n");
            }
        }
        return builder.toString();
    }
}
