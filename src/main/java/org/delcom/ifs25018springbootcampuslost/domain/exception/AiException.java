package org.delcom.ifs25018springbootcampuslost.domain.exception;

/**
 * Kegagalan saat memanggil layanan AI (jaringan, kuota, respons tidak valid).
 */
public class AiException extends DomainException {

    public AiException(String message) {
        super(message);
    }

    public AiException(String message, Throwable cause) {
        super(message, cause);
    }
}
