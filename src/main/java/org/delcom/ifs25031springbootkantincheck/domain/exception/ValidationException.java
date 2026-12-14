package org.delcom.ifs25031springbootkantincheck.domain.exception;

public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message, 400, "VALIDATION_ERROR");
    }
}
