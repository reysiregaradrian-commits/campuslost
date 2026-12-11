package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.domain.exception.AiException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.DomainException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class DomainExceptionTest {

    @Test
    void messageOnlyConstructor() {
        DomainException exception = new DomainException("pesan");
        assertEquals("pesan", exception.getMessage());
    }

    @Test
    void messageAndCauseConstructor() {
        RuntimeException cause = new RuntimeException("akar");
        DomainException exception = new DomainException("pesan", cause);

        assertEquals("pesan", exception.getMessage());
        assertSame(cause, exception.getCause());
    }

    @Test
    void entityNotFoundKeepsId() {
        EntityNotFoundException exception = new EntityNotFoundException(42);
        assertEquals(42, exception.getId());
        assertEquals("Data dengan ID 42 tidak ditemukan.", exception.getMessage());
    }

    @Test
    void validationExceptionKeepsMessage() {
        ValidationException exception = new ValidationException("nama barang kosong");
        assertEquals("nama barang kosong", exception.getMessage());
    }

    @Test
    void aiExceptionConstructors() {
        AiException plain = new AiException("ai gagal");
        assertEquals("ai gagal", plain.getMessage());

        RuntimeException cause = new RuntimeException("akar");
        AiException withCause = new AiException("ai gagal", cause);
        assertEquals("ai gagal", withCause.getMessage());
        assertSame(cause, withCause.getCause());
    }
}
