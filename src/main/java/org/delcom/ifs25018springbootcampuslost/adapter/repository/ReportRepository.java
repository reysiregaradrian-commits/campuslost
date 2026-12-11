package org.delcom.ifs25018springbootcampuslost.adapter.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportRepository;

import java.util.List;
import java.util.stream.Collectors;

public class ReportRepository extends InMemoryRepository<Report, Integer> implements IReportRepository {

    private int nextId = 1;

    public ReportRepository() {
        super(Report::getId);
    }

    @Override
    public Report save(int userId, String itemName, String description, String location, ReportType type) {
        Report report = new Report(nextId++, userId, itemName, description, location, type);
        return super.save(report);
    }

    @Override
    public List<Report> findByUserId(int userId) {
        return storage.stream()
                .filter(r -> r.getUserId() == userId)
                .collect(Collectors.toList());
    }
}
