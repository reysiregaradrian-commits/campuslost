package org.delcom.ifs25018springbootcampuslost.domain.entity;

public enum ReportType {
    LOST("Hilang"),
    FOUND("Ditemukan");

    private final String label;

    ReportType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
