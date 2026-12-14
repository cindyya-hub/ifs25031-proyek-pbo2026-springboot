package org.delcom.ifs25031springbootkantincheck.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;

/**
 * Konfigurasi database JDBC murni (tanpa ORM).
 *
 * Urutan prioritas konfigurasi:
 * 1. DB_URL / DATABASE_URL (JDBC URL lengkap)
 * 2. DB_HOST/SQL_HOST + DB_PORT + DB_NAME + DB_USER + DB_PASSWORD (format .env Delcom;
 *    alias SQL_* tetap didukung)
 * 3. Fallback H2 file mode (PostgreSQL compatibility) untuk menjalankan lokal.
 */
@Configuration
public class DataSourceConfig {
    private static final String JDBC_POSTGRES_PREFIX = "jdbc:postgresql://";

    private static final Logger LOG = LoggerFactory.getLogger(DataSourceConfig.class);

    @Bean
    public DataSource dataSource(Environment env) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("kantincheck-pool");
        config.setMaximumPoolSize(intValue(env, "DB_POOL_SIZE", 10));
        config.setMinimumIdle(intValue(env, "DB_POOL_MIN_IDLE", 1));
        config.setConnectionTimeout(longValue(env, "DB_CONNECTION_TIMEOUT_MS", 15_000L));
        // Jangan probe database saat boot: aplikasi tetap bisa menyajikan UI
        // walau database belum siap (sama seperti versi Node.js).
        config.setInitializationFailTimeout(-1);

        String explicitUrl = firstNonBlank(
                env.getProperty("DB_URL"),
                env.getProperty("JDBC_DATABASE_URL"),
                env.getProperty("DATABASE_URL"),
                env.getProperty("POSTGRES_URL")
        );

        if (explicitUrl != null) {
            String jdbcUrl = explicitUrl.startsWith("jdbc:")
                    ? explicitUrl
                    : toJdbcUrl(explicitUrl);
            config.setJdbcUrl(jdbcUrl);
            config.setUsername(firstNonBlank(
                    env.getProperty("DB_USER"),
                    env.getProperty("SQL_USER"),
                    "postgres"));
            config.setPassword(firstNonBlank(
                    env.getProperty("DB_PASSWORD"),
                    env.getProperty("SQL_PASSWORD"),
                    ""));
            LOG.info("Database PostgreSQL dikonfigurasi dari DB_URL.");
            return new HikariDataSource(config);
        }

        String host = firstNonBlank(
                env.getProperty("DB_HOST"),
                env.getProperty("SQL_HOST"));
        if (host != null) {
            String port = firstNonBlank(
                    env.getProperty("DB_PORT"),
                    env.getProperty("SQL_PORT"),
                    "5432");
            String database = firstNonBlank(
                    env.getProperty("DB_NAME"),
                    env.getProperty("DB_DATABASE"),
                    env.getProperty("SQL_DB_NAME"),
                    "kantincheck");
            config.setJdbcUrl(JDBC_POSTGRES_PREFIX + host + ":" + port + "/" + database);
            config.setUsername(firstNonBlank(
                    env.getProperty("DB_USER"),
                    env.getProperty("DB_USERNAME"),
                    env.getProperty("SQL_USER"),
                    "postgres"));
            config.setPassword(firstNonBlank(
                    env.getProperty("DB_PASSWORD"),
                    env.getProperty("SQL_PASSWORD"),
                    ""));
            LOG.info("Database PostgreSQL dikonfigurasi dari DB_HOST ({}).", host);
            return new HikariDataSource(config);
        }

        String h2Url = firstNonBlank(
                env.getProperty("H2_URL"),
                "jdbc:h2:file:./data/kantincheck;MODE=PostgreSQL;"
                        + "DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE");
        config.setJdbcUrl(h2Url);
        config.setUsername(firstNonBlank(env.getProperty("H2_USER"), "sa"));
        config.setPassword(firstNonBlank(env.getProperty("H2_PASSWORD"), ""));
        config.setMaximumPoolSize(Math.min(5, config.getMaximumPoolSize()));
        LOG.warn("DB_HOST/DB_URL tidak diset. Memakai database lokal H2 ({}). "
                + "Isi .env dengan kredensial PostgreSQL untuk produksi.", h2Url);
        return new HikariDataSource(config);
    }

    private static String toJdbcUrl(String url) {
        if (url.startsWith("postgres://")) {
            return JDBC_POSTGRES_PREFIX + url.substring("postgres://".length());
        }
        if (url.startsWith("postgresql://")) {
            return JDBC_POSTGRES_PREFIX + url.substring("postgresql://".length());
        }
        return url;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return stripQuotes(value.trim());
            }
        }
        return null;
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2
                && (value.startsWith("\"") && value.endsWith("\"")
                || value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static int intValue(Environment env, String key, int fallback) {
        String raw = firstNonBlank(env.getProperty(key));
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static long longValue(Environment env, String key, long fallback) {
        String raw = firstNonBlank(env.getProperty(key));
        if (raw == null) {
            return fallback;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
