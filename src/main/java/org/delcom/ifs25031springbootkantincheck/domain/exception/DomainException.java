package org.delcom.ifs25031springbootkantincheck.domain.exception;

public class DomainException extends RuntimeException {

    private final int statusCode;
    private final String code;

    public DomainException(String message, int statusCode, String code) {
        super(message);
        this.statusCode = statusCode;
        this.code = code;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getCode() {
        return code;
    }
}
