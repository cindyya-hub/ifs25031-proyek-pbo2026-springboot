package org.delcom.ifs25031springbootkantincheck.config;

import org.delcom.ifs25031springbootkantincheck.adapter.ai.AiInsightsAdapter;
import org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc.JdbcDailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc.JdbcMenuRepository;
import org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc.JdbcMenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc.JdbcSelectionPeriodRepository;
import org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc.JdbcStudentRepository;
import org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc.JdbcSystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.adapter.repository.jdbc.JdbcUserRepository;
import org.delcom.ifs25031springbootkantincheck.adapter.security.BcryptPasswordHasher;
import org.delcom.ifs25031springbootkantincheck.adapter.security.HmacTokenService;
import org.delcom.ifs25031springbootkantincheck.domain.repository.AIAnalyzerPort;
import org.delcom.ifs25031springbootkantincheck.domain.repository.DailyMenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.MenuSelectionRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SelectionPeriodRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.StudentRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.domain.repository.UserRepository;
import org.delcom.ifs25031springbootkantincheck.usecase.AIInsightsUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.AuthUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.DashboardStatsUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SeedUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.util.function.Supplier;

/**
 * Composition root: merangkai adapter ke use case (Clean Architecture).
 * Use case tidak mengetahui Spring, JDBC, maupun HTTP.
 */
@Configuration
public class AppConfig {

    @Bean
    public SchemaInitializer schemaInitializer(DataSource dataSource) {
        return new SchemaInitializer(dataSource);
    }

    @Bean
    public UserRepository userRepository(DataSource dataSource) {
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public StudentRepository studentRepository(DataSource dataSource) {
        return new JdbcStudentRepository(dataSource);
    }

    @Bean
    public MenuRepository menuRepository(DataSource dataSource) {
        return new JdbcMenuRepository(dataSource);
    }

    @Bean
    public DailyMenuRepository dailyMenuRepository(DataSource dataSource) {
        return new JdbcDailyMenuRepository(dataSource);
    }

    @Bean
    public SelectionPeriodRepository selectionPeriodRepository(DataSource dataSource) {
        return new JdbcSelectionPeriodRepository(dataSource);
    }

    @Bean
    public MenuSelectionRepository menuSelectionRepository(DataSource dataSource) {
        return new JdbcMenuSelectionRepository(dataSource);
    }

    @Bean
    public SystemSettingsRepository systemSettingsRepository(DataSource dataSource) {
        return new JdbcSystemSettingsRepository(dataSource);
    }

    @Bean
    public AuthUseCase.PasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    public AuthUseCase.TokenService tokenService(Environment environment) {
        return new HmacTokenService(environment.getProperty("SESSION_SECRET"));
    }

    @Bean
    public Supplier<String> adminPasscodeProvider(Environment environment) {
        return () -> environment.getProperty("ADMIN_PASSCODE");
    }

    @Bean
    public AIAnalyzerPort aiAnalyzerPort(Environment environment, ObjectMapper objectMapper) {
        return new AiInsightsAdapter(
                firstProperty(environment, "OPENAI_ENDPOINT", "OPENAI_BASE_URL"),
                firstProperty(environment, "OPENAI_KEY", "OPENAI_API_KEY"),
                environment.getProperty("OPENAI_MODEL"),
                environment.getProperty("GEMINI_API_KEY"),
                environment.getProperty("GEMINI_MODEL"),
                objectMapper
        );
    }

    @Bean
    public AuthUseCase authUseCase(
            UserRepository userRepository,
            StudentRepository studentRepository,
            AuthUseCase.PasswordHasher passwordHasher,
            AuthUseCase.TokenService tokenService,
            Supplier<String> adminPasscodeProvider
    ) {
        return new AuthUseCase(
                userRepository,
                studentRepository,
                passwordHasher,
                tokenService,
                adminPasscodeProvider
        );
    }

    @Bean
    public MenuUseCase menuUseCase(
            MenuRepository menuRepository,
            DailyMenuRepository dailyMenuRepository
    ) {
        return new MenuUseCase(menuRepository, dailyMenuRepository);
    }

    @Bean
    public SelectionUseCase selectionUseCase(
            MenuSelectionRepository menuSelectionRepository,
            DailyMenuRepository dailyMenuRepository,
            MenuRepository menuRepository,
            StudentRepository studentRepository,
            SelectionPeriodRepository selectionPeriodRepository,
            SystemSettingsRepository systemSettingsRepository
    ) {
        return new SelectionUseCase(
                menuSelectionRepository,
                dailyMenuRepository,
                menuRepository,
                studentRepository,
                selectionPeriodRepository,
                systemSettingsRepository
        );
    }

    @Bean
    public DashboardStatsUseCase dashboardStatsUseCase(
            DailyMenuRepository dailyMenuRepository,
            MenuSelectionRepository menuSelectionRepository,
            StudentRepository studentRepository,
            SelectionUseCase selectionUseCase
    ) {
        return new DashboardStatsUseCase(
                dailyMenuRepository,
                menuSelectionRepository,
                studentRepository,
                selectionUseCase
        );
    }

    @Bean
    public AIInsightsUseCase aiInsightsUseCase(
            MenuRepository menuRepository,
            DailyMenuRepository dailyMenuRepository,
            MenuSelectionRepository menuSelectionRepository,
            StudentRepository studentRepository,
            AIAnalyzerPort aiAnalyzerPort
    ) {
        return new AIInsightsUseCase(
                menuRepository,
                dailyMenuRepository,
                menuSelectionRepository,
                studentRepository,
                aiAnalyzerPort
        );
    }

    @Bean
    public SeedUseCase seedUseCase(
            MenuRepository menuRepository,
            DailyMenuRepository dailyMenuRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            MenuSelectionRepository menuSelectionRepository,
            SelectionPeriodRepository selectionPeriodRepository,
            SystemSettingsRepository systemSettingsRepository,
            AuthUseCase.PasswordHasher passwordHasher,
            Supplier<String> adminPasscodeProvider
    ) {
        return new SeedUseCase(
                new SeedUseCase.Repositories(
                        menuRepository,
                        dailyMenuRepository,
                        userRepository,
                        studentRepository,
                        menuSelectionRepository,
                        selectionPeriodRepository,
                        systemSettingsRepository),
                passwordHasher,
                adminPasscodeProvider
        );
    }

    private static String firstProperty(Environment environment, String... keys) {
        for (String key : keys) {
            String value = environment.getProperty(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
