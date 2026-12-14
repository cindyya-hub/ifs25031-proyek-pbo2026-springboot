package org.delcom.ifs25031springbootkantincheck.framework.web;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AuthSessionUser;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;
import org.springframework.http.HttpMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Autentikasi berbasis token Bearer (HMAC session token), setara dengan
 * middleware Express pada versi Node.js.
 */
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthUseCase authUseCase;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(AuthUseCase authUseCase, ObjectMapper objectMapper) {
        this.authUseCase = authUseCase;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        if (handlerMethod.hasMethodAnnotation(PublicEndpoint.class)
                || handlerMethod.getBeanType().isAnnotationPresent(PublicEndpoint.class)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return writeError(response, 401, "Sesi login diperlukan.");
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return writeError(response, 401, "Token sesi kosong.");
        }

        AuthSessionUser user = authUseCase.resolveSessionUserFromToken(token).orElse(null);
        if (user == null) {
            return writeError(response, 401, "Token sesi tidak valid atau telah berakhir.");
        }

        request.setAttribute(AuthContext.REQUEST_ATTRIBUTE, user);

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && user.role() != requireRole.value()) {
            String message = requireRole.value() == UserRole.ADMIN
                    ? "Hanya Admin Kantin yang dapat mengakses fitur ini."
                    : "Fitur ini khusus untuk Mahasiswa.";
            return writeError(response, 403, message);
        }

        return true;
    }

    private boolean writeError(HttpServletResponse response, int status, String message)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", message);

        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().write(objectMapper.writeValueAsString(body));
        return false;
    }
}
