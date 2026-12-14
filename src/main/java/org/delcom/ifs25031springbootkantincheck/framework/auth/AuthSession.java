package org.delcom.ifs25031springbootkantincheck.framework.auth;

import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.Cookie;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.exception.UnauthorizedException;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Optional;

/**
 * Sesi login Vaadin: menyimpan user pada {@link VaadinSession}, token pada cookie
 * {@code kantincheck_session}, dan memakai {@link #LOGGED_OUT_KEY} agar sesi yang
 * sudah logout tidak dipulihkan kembali dari cookie.
 */
@Component
public class AuthSession {

    public static final String SESSION_USER_KEY = "kantincheck.session.user";
    public static final String SESSION_TOKEN_KEY = "kantincheck.session.token";
    public static final String LOGGED_OUT_KEY = "kantincheck.session.loggedOut";
    public static final String COOKIE_NAME = "kantincheck_session";
    private static final int COOKIE_MAX_AGE_SECONDS = 60 * 60 * 24 * 7;

    private final AuthUseCase authUseCase;

    public AuthSession(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    public Optional<AuthSessionUser> currentUser() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return Optional.empty();
        }

        AuthSessionUser cached = (AuthSessionUser) session.getAttribute(SESSION_USER_KEY);
        if (cached != null) {
            return Optional.of(cached);
        }

        if (Boolean.TRUE.equals(session.getAttribute(LOGGED_OUT_KEY))) {
            return Optional.empty();
        }

        return tokenFromCookie()
                .flatMap(authUseCase::resolveSessionUserFromToken)
                .map(user -> {
                    session.setAttribute(SESSION_USER_KEY, user);
                    session.setAttribute(SESSION_TOKEN_KEY, tokenFromCookie().orElse(null));
                    session.setAttribute(LOGGED_OUT_KEY, Boolean.FALSE);
                    return user;
                });
    }

    public AuthSessionUser requireUser() {
        return currentUser().orElseThrow(() -> new UnauthorizedException("Sesi login diperlukan."));
    }

    public boolean isLoggedIn() {
        return currentUser().isPresent();
    }

    public boolean isAdmin() {
        return currentUser().map(user -> user.role() == UserRole.ADMIN).orElse(false);
    }

    public boolean isStudent() {
        return currentUser().map(user -> user.role() == UserRole.STUDENT).orElse(false);
    }

    public void login(AuthUseCase.AuthResult result) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_KEY, result.user());
            session.setAttribute(SESSION_TOKEN_KEY, result.token());
            session.setAttribute(LOGGED_OUT_KEY, Boolean.FALSE);
        }
        writeCookie(result.token(), COOKIE_MAX_AGE_SECONDS);
    }

    public void refreshUser(AuthSessionUser user) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_KEY, user);
        }
    }

    public void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_USER_KEY, null);
            session.setAttribute(SESSION_TOKEN_KEY, null);
            session.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        }
        writeCookie("", 0);
    }

    private Optional<String> tokenFromCookie() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            String cached = (String) session.getAttribute(SESSION_TOKEN_KEY);
            if (cached != null && !cached.isBlank()) {
                return Optional.of(cached);
            }
        }

        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request == null || request.getCookies() == null) {
            return Optional.empty();
        }
        return Arrays.stream(request.getCookies())
                .filter(cookie -> COOKIE_NAME.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    private void writeCookie(String value, int maxAgeSeconds) {
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response == null) {
            return;
        }
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        VaadinRequest request = VaadinService.getCurrentRequest();
        // Secure hanya bila request memang lewat HTTPS agar login lokal via HTTP tetap jalan.
        cookie.setSecure(request != null && request.isSecure());
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }
}
