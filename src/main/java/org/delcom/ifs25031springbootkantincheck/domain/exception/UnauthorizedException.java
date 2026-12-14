package org.delcom.ifs25031springbootkantincheck.domain.exception;

public class UnauthorizedException extends DomainException {

    public UnauthorizedException() {
        this("Sesi tidak valid atau telah berakhir. Silakan login kembali.");
    }

    public UnauthorizedException(String message) {
        super(message, 401, "UNAUTHORIZED");
    }
}
