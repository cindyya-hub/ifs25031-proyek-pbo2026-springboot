package org.delcom.ifs25031springbootkantincheck.framework.web;

import org.delcom.ifs25031springbootkantincheck.domain.exception.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pemetaan error API yang identik dengan error handler Express:
 * DomainException -> status + { error, code }, error lain -> 500 + { error }.
 */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final String KEY_ERROR = "error";

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<Map<String, Object>> handleDomainException(DomainException exception) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(KEY_ERROR, exception.getMessage());
        body.put("code", exception.getCode());
        return ResponseEntity.status(exception.getStatusCode()).body(body);
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleMissingResource(
            org.springframework.web.servlet.resource.NoResourceFoundException exception
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(KEY_ERROR, "Sumber daya tidak ditemukan.");
        return ResponseEntity.status(404).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception exception) {
        LOG.error("Unhandled API error", exception);
        String message = exception.getMessage() == null
                ? "Terjadi kesalahan pada server."
                : exception.getMessage();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put(KEY_ERROR, message);
        return ResponseEntity.status(500).body(body);
    }
}
