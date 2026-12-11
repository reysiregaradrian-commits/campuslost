package org.delcom.ifs25018springbootcampuslost.domain.entity;

public enum ReportStatus {
    OPEN("Terbuka"),
    RETURNED("Dikembalikan");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
