package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.adapter.repository.ReportRepository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Report;
import org.delcom.ifs25018springbootcampuslost.domain.entity.ReportType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportRepositoryTest {

    private ReportRepository repository;

    @BeforeEach
    void setUp() {
        repository = new ReportRepository();
    }

    @Test
    void saveAssignsSequentialIdAndScopedByUser() {
        Report first = repository.save(1, "Satu", "d", "Kantin", ReportType.LOST);
        Report second = repository.save(2, "Dua", "d", "Aula", ReportType.FOUND);

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertEquals(2, repository.findAll().size());
        assertEquals(1, repository.findByUserId(1).size());
        assertEquals(1, repository.findByUserId(2).size());
    }

    @Test
    void saveExistingReplacesAtSamePosition() {
        Report first = repository.save(1, "Awal", "d", "Kantin", ReportType.LOST);
        repository.save(1, "Kedua", "d", "Aula", ReportType.FOUND);

        first.changeItemName("Diperbarui");
        repository.save(first);

        assertEquals(2, repository.findAll().size());
        assertEquals("Diperbarui", repository.findById(1).orElseThrow().getItemName());
    }

    @Test
    void deleteAndFindById() {
        Report saved = repository.save(1, "Hapus", "d", "Kantin", ReportType.LOST);

        assertTrue(repository.findById(saved.getId()).isPresent());
        assertTrue(repository.deleteById(saved.getId()));
        assertFalse(repository.deleteById(saved.getId()));
        assertTrue(repository.findById(saved.getId()).isEmpty());
    }
}
