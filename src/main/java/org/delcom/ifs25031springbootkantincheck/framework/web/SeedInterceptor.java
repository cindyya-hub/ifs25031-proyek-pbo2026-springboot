package org.delcom.ifs25031springbootkantincheck.framework.web;

import org.delcom.ifs25031springbootkantincheck.config.SchemaInitializer;
import org.delcom.ifs25031springbootkantincheck.usecase.SeedUseCase;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Menyiapkan skema dan data contoh secara lazy pada request API pertama,
 * sama seperti perilaku server Node.js (tidak pernah menyentuh database saat boot).
 */
public class SeedInterceptor implements HandlerInterceptor {

    private final SchemaInitializer schemaInitializer;
    private final SeedUseCase seedUseCase;

    public SeedInterceptor(SchemaInitializer schemaInitializer, SeedUseCase seedUseCase) {
        this.schemaInitializer = schemaInitializer;
        this.seedUseCase = seedUseCase;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) {
        schemaInitializer.initializeOnce();
        seedUseCase.ensureSeeded();
        return true;
    }
}
