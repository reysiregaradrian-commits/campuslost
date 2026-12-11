package org.delcom.ifs25018springbootcampuslost.usecase;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IAlertRepository;

import java.util.List;

/** Membaca dan menandai pemberitahuan kecocokan milik seorang pengguna. */
public class AlertUseCase {

    public static final int MAX_LISTED = 50;

    private final IAlertRepository repository;

    public AlertUseCase(IAlertRepository repository) {
        this.repository = repository;
    }

    public List<MatchAlert> listFor(int userId) {
        return repository.findByUserId(userId, MAX_LISTED);
    }

    public int unreadCount(int userId) {
        return repository.countUnread(userId);
    }

    public void markAllRead(int userId) {
        repository.markAllRead(userId);
    }
}
