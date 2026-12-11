package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportPresenterAgoTest {

    private final ReportPresenter presenter = new ReportPresenter();
    private final LocalDateTime now = LocalDateTime.of(2026, 11, 26, 12, 0);

    @Test
    void formatsRelativeTimes() {
        assertEquals("baru saja", presenter.formatAgo(now.minusSeconds(20), now));
        assertEquals("5 menit lalu", presenter.formatAgo(now.minusMinutes(5), now));
        assertEquals("3 jam lalu", presenter.formatAgo(now.minusHours(3), now));
        assertEquals("2 hari lalu", presenter.formatAgo(now.minusDays(2), now));
    }

    @Test
    void oldDatesFallBackToCalendarDate() {
        assertTrue(presenter.formatAgo(now.minusDays(30), now).contains("2026"));
    }

    @Test
    void futureOrMissingTimesAreSafe() {
        assertEquals("baru saja", presenter.formatAgo(now.plusMinutes(3), now));
        assertEquals("-", presenter.formatAgo(null, now));
    }
}
