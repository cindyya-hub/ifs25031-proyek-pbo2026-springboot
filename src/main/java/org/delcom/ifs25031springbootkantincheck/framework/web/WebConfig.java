package org.delcom.ifs25031springbootkantincheck.framework.web;

import org.delcom.ifs25031springbootkantincheck.adapter.storage.FileStorage;
import org.delcom.ifs25031springbootkantincheck.config.SchemaInitializer;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SeedUseCase;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final SchemaInitializer schemaInitializer;
    private final SeedUseCase seedUseCase;
    private final AuthUseCase authUseCase;
    private final ObjectMapper objectMapper;
    private final FileStorage fileStorage;

    public WebConfig(
            SchemaInitializer schemaInitializer,
            SeedUseCase seedUseCase,
            AuthUseCase authUseCase,
            ObjectMapper objectMapper,
            FileStorage fileStorage
    ) {
        this.schemaInitializer = schemaInitializer;
        this.seedUseCase = seedUseCase;
        this.authUseCase = authUseCase;
        this.objectMapper = objectMapper;
        this.fileStorage = fileStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(fileStorage.root().toUri().toString());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SeedInterceptor(schemaInitializer, seedUseCase))
                .addPathPatterns("/api/**")
                .order(0);

        registry.addInterceptor(new AuthInterceptor(authUseCase, objectMapper))
                .addPathPatterns("/api/**")
                .order(1);
    }
}
