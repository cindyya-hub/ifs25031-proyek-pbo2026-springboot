package org.delcom.ifs25031springbootkantincheck.domain.exception;

public class ForbiddenException extends DomainException {

    public ForbiddenException() {
        this("Anda tidak memiliki izin untuk mengakses sumber daya ini.");
    }

    public ForbiddenException(String message) {
        super(message, 403, "FORBIDDEN");
    }
}
