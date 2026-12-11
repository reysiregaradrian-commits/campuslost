package org.delcom.ifs25018springbootcampuslost.domain.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportCategory;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;

import java.time.LocalDate;
import java.util.List;

public interface IReportRepository extends IRepository<Report, Integer> {

    Report save(int userId, String itemName, String description, String location, ReportType type);

    List<Report> findByUserId(int userId);

    /**
     * Menyimpan laporan baru lengkap dengan kategori dan tanggal kejadian.
     * Implementasi bawaan memakai {@link #save(int, String, String, String, ReportType)} lalu
     * melengkapi dua field tambahan, sehingga repository lama tetap berfungsi tanpa perubahan.
     */
    default Report save(
            int userId,
            String itemName,
            String description,
            String location,
            ReportType type,
            ReportCategory category,
            LocalDate incidentDate
    ) {
        Report created = save(userId, itemName, description, location, type);
        created.changeCategory(category);
        created.changeIncidentDate(incidentDate);
        return save(created);
    }
}
