package org.delcom.ifs25018springbootcampuslost.domain.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.MatchAlert;

import java.util.List;

public interface IAlertRepository {

    /**
     * Menyimpan pemberitahuan bila pasangan (pengguna, laporan, laporan cocok) belum pernah ada.
     *
     * @return true bila tersimpan, false bila sudah ada sebelumnya
     */
    boolean saveIfAbsent(MatchAlert alert);

    /** Terbaru lebih dulu. */
    List<MatchAlert> findByUserId(int userId, int limit);

    int countUnread(int userId);

    void markAllRead(int userId);
}
