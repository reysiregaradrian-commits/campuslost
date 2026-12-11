package org.delcom.ifs25018springbootcampuslost.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Laporan barang hilang (LOST) atau barang temuan (FOUND) di lingkungan kampus.
 */
public class Report {

    private final int id;
    private final int userId;
    private String itemName;
    private String description;
    private String location;
    private ReportType type;
    private ReportStatus status;
    private String photoPath;
    private final LocalDateTime createdAt;
    private ReportCategory category;
    private LocalDate incidentDate;

    public Report(int id, int userId, String itemName, String description, String location, ReportType type) {
        this(id, userId, itemName, description, location, type, ReportStatus.OPEN, null, LocalDateTime.now());
    }

    public Report(
            int id,
            int userId,
            String itemName,
            String description,
            String location,
            ReportType type,
            ReportStatus status,
            String photoPath,
            LocalDateTime createdAt
    ) {
        this(id, userId, itemName, description, location, type, status, photoPath, createdAt,
                ReportCategory.OTHER, null);
    }

    public Report(
            int id,
            int userId,
            String itemName,
            String description,
            String location,
            ReportType type,
            ReportStatus status,
            String photoPath,
            LocalDateTime createdAt,
            ReportCategory category,
            LocalDate incidentDate
    ) {
        this.id = id;
        this.userId = userId;
        this.itemName = itemName == null ? "" : itemName;
        this.description = description == null ? "" : description;
        this.location = location == null ? "" : location;
        this.type = type;
        this.status = status;
        this.photoPath = photoPath;
        this.createdAt = createdAt;
        this.category = category == null ? ReportCategory.OTHER : category;
        this.incidentDate = incidentDate != null
                ? incidentDate
                : (createdAt != null ? createdAt.toLocalDate() : LocalDate.now());
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getItemName() {
        return itemName;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public ReportType getType() {
        return type;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public ReportCategory getCategory() {
        return category;
    }

    /** Tanggal barang hilang (laporan LOST) atau ditemukan (laporan FOUND). */
    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public boolean isLost() {
        return type == ReportType.LOST;
    }

    public boolean isOpen() {
        return status == ReportStatus.OPEN;
    }

    public void changeItemName(String newItemName) {
        this.itemName = newItemName == null ? "" : newItemName;
    }

    public void changeDescription(String newDescription) {
        this.description = newDescription == null ? "" : newDescription;
    }

    public void changeLocation(String newLocation) {
        this.location = newLocation == null ? "" : newLocation;
    }

    public void changeType(ReportType newType) {
        this.type = newType;
    }

    public void changeStatus(ReportStatus newStatus) {
        this.status = newStatus;
    }

    public void changePhotoPath(String newPhotoPath) {
        this.photoPath = newPhotoPath;
    }

    public void changeCategory(ReportCategory newCategory) {
        this.category = newCategory == null ? ReportCategory.OTHER : newCategory;
    }

    public void changeIncidentDate(LocalDate newIncidentDate) {
        if (newIncidentDate != null) {
            this.incidentDate = newIncidentDate;
        }
    }
}
