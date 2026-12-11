package org.delcom.ifs25018springbootcampuslost.adapter.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IAlertRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Implementasi memori untuk tes dan pengembangan. */
public class InMemoryAlertRepository implements IAlertRepository {

    private final List<MatchAlert> alerts = new ArrayList<>();
    private int nextId = 1;

    @Override
    public synchronized boolean saveIfAbsent(MatchAlert alert) {
        boolean exists = alerts.stream().anyMatch(a -> a.userId() == alert.userId()
                && a.reportId() == alert.reportId()
                && a.matchedReportId() == alert.matchedReportId());
        if (exists) {
            return false;
        }
        alerts.add(new MatchAlert(nextId++, alert.userId(), alert.reportId(), alert.matchedReportId(),
                alert.score(), alert.message(), alert.createdAt(), alert.read()));
        return true;
    }

    @Override
    public synchronized List<MatchAlert> findByUserId(int userId, int limit) {
        return alerts.stream()
                .filter(a -> a.userId() == userId)
                .sorted(Comparator.comparing(MatchAlert::createdAt).thenComparingInt(MatchAlert::id).reversed())
                .limit(limit)
                .toList();
    }

    @Override
    public synchronized int countUnread(int userId) {
        return (int) alerts.stream().filter(a -> a.userId() == userId && !a.read()).count();
    }

    @Override
    public synchronized void markAllRead(int userId) {
        alerts.replaceAll(a -> a.userId() == userId && !a.read()
                ? new MatchAlert(a.id(), a.userId(), a.reportId(), a.matchedReportId(), a.score(),
                a.message(), a.createdAt(), true)
                : a);
    }
}
