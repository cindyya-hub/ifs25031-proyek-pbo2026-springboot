package org.delcom.ifs25031springbootkantincheck.framework.web;

import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Membatasi endpoint hanya untuk role tertentu (ADMIN / STUDENT).
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    UserRole value();
}
