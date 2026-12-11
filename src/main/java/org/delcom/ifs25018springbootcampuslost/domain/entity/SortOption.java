package org.delcom.ifs25018springbootcampuslost.domain.entity;

import java.util.Comparator;

public enum SortOption {
    NEWEST("Terbaru", Comparator.comparing(Report::getCreatedAt).thenComparingInt(Report::getId).reversed()),
    OLDEST("Terlama", Comparator.comparing(Report::getCreatedAt).thenComparingInt(Report::getId)),
    LOST_FIRST("Barang hilang dulu", Comparator.comparing((Report r) -> r.getType() != ReportType.LOST)),
    FOUND_FIRST("Barang temuan dulu", Comparator.comparing((Report r) -> r.getType() != ReportType.FOUND));

    private final String label;
    private final Comparator<Report> comparator;

    SortOption(String label, Comparator<Report> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String getLabel() {
        return label;
    }

    public Comparator<Report> comparator() {
        return comparator;
    }
}
