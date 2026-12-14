package org.delcom.ifs25031springbootkantincheck.framework.web;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;

/**
 * Menyimpan hasil autentikasi pada request agar dapat dibaca controller.
 */
public final class AuthContext {

    public static final String REQUEST_ATTRIBUTE = "kantincheck.authUser";

    private AuthContext() {
    }

    public static AuthSessionUser require(jakarta.servlet.http.HttpServletRequest request) {
        Object value = request.getAttribute(REQUEST_ATTRIBUTE);
        if (value instanceof AuthSessionUser user) {
            return user;
        }
        throw new org.delcom.ifs25031springbootkantincheck.domain.exception.UnauthorizedException();
    }

    public static AuthSessionUser find(jakarta.servlet.http.HttpServletRequest request) {
        Object value = request.getAttribute(REQUEST_ATTRIBUTE);
        return value instanceof AuthSessionUser user ? user : null;
    }
}
