package org.delcom.ifs25018springbootcampuslost.domain.exception;

public class EntityNotFoundException extends DomainException {

    private final int id;

    public EntityNotFoundException(int id) {
        super("Data dengan ID " + id + " tidak ditemukan.");
        this.id = id;
    }

    public int getId() {
        return id;
    }
}
