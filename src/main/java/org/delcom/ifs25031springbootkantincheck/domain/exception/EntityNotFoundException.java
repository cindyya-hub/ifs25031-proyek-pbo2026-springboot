package org.delcom.ifs25031springbootkantincheck.domain.exception;

public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String entity, Object identifier) {
        super(
                entity + " tidak ditemukan"
                        + (identifier != null ? " (" + identifier + ")" : "") + ".",
                404,
                "ENTITY_NOT_FOUND"
        );
    }
}
