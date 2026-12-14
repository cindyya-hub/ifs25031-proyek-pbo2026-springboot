package org.delcom.ifs25031springbootkantincheck.config;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class DataSourceConfigTest {

    private final DataSourceConfig config = new DataSourceConfig();

    private HikariDataSource build(MockEnvironment env) {
        return (HikariDataSource) config.dataSource(env);
    }

    @Test
    void postgresUrlIsConvertedToJdbcAndCredentialsAreUnquoted() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DB_URL", "postgres://dbhost:5432/appdb")
                .withProperty("DB_USER", "pengguna")
                .withProperty("DB_PASSWORD", "'rahasia'")
                .withProperty("DB_POOL_SIZE", "7")
                .withProperty("DB_POOL_MIN_IDLE", "bukan-angka")
                .withProperty("DB_CONNECTION_TIMEOUT_MS", "bukan-angka");

        try (HikariDataSource ds = build(env)) {
            assertThat(ds.getJdbcUrl()).isEqualTo("jdbc:postgresql://dbhost:5432/appdb");
            assertThat(ds.getUsername()).isEqualTo("pengguna");
            assertThat(ds.getPassword()).isEqualTo("rahasia");
            assertThat(ds.getMaximumPoolSize()).isEqualTo(7);
            assertThat(ds.getMinimumIdle()).isEqualTo(1);
            assertThat(ds.getConnectionTimeout()).isEqualTo(15_000L);
        }
    }

    @Test
    void postgresqlSchemeAndValidNumbersAreAccepted() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DB_URL", "   ")
                .withProperty("DATABASE_URL", "postgresql://dbhost:5432/lain")
                .withProperty("SQL_USER", "sqluser")
                .withProperty("SQL_PASSWORD", "\"sqlpass\"")
                .withProperty("DB_CONNECTION_TIMEOUT_MS", "20000");

        try (HikariDataSource ds = build(env)) {
            assertThat(ds.getJdbcUrl()).isEqualTo("jdbc:postgresql://dbhost:5432/lain");
            assertThat(ds.getUsername()).isEqualTo("sqluser");
            assertThat(ds.getPassword()).isEqualTo("sqlpass");
            assertThat(ds.getConnectionTimeout()).isEqualTo(20_000L);
        }
    }

    @Test
    void jdbcUrlIsUsedAsIsAndDefaultCredentialsApply() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("JDBC_DATABASE_URL", "jdbc:h2:mem:cfg-test-1");

        try (HikariDataSource ds = build(env)) {
            assertThat(ds.getJdbcUrl()).isEqualTo("jdbc:h2:mem:cfg-test-1");
            assertThat(ds.getUsername()).isEqualTo("postgres");
            assertThat(ds.getPassword()).isEmpty();
        }
    }

    @Test
    void hostBasedConfigurationUsesDefaults() {
        MockEnvironment env = new MockEnvironment().withProperty("DB_HOST", "dbhost");

        try (HikariDataSource ds = build(env)) {
            assertThat(ds.getJdbcUrl()).isEqualTo("jdbc:postgresql://dbhost:5432/kantincheck");
            assertThat(ds.getUsername()).isEqualTo("postgres");
            assertThat(ds.getPassword()).isEmpty();
        }
    }

    @Test
    void hostBasedConfigurationReadsAliasesAndOverrides() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("SQL_HOST", "sqlhost")
                .withProperty("SQL_PORT", "6543")
                .withProperty("DB_NAME", "\"namadb\"")
                .withProperty("DB_USERNAME", "uname")
                .withProperty("SQL_PASSWORD", "pw");

        try (HikariDataSource ds = build(env)) {
            assertThat(ds.getJdbcUrl()).isEqualTo("jdbc:postgresql://sqlhost:6543/namadb");
            assertThat(ds.getUsername()).isEqualTo("uname");
            assertThat(ds.getPassword()).isEqualTo("pw");
        }
    }

    @Test
    void fallsBackToH2WhenNothingIsConfigured() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("H2_URL", "jdbc:h2:mem:cfg-test-2");

        try (HikariDataSource ds = build(env)) {
            assertThat(ds.getJdbcUrl()).isEqualTo("jdbc:h2:mem:cfg-test-2");
            assertThat(ds.getUsername()).isEqualTo("sa");
            assertThat(ds.getMaximumPoolSize()).isEqualTo(5);
        }
    }

    @Test
    void h2FallbackHonoursCustomCredentials() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("H2_URL", "jdbc:h2:mem:cfg-test-3")
                .withProperty("H2_USER", "pemilik")
                .withProperty("H2_PASSWORD", "sandi");

        try (HikariDataSource ds = build(env)) {
            assertThat(ds.getUsername()).isEqualTo("pemilik");
            assertThat(ds.getPassword()).isEqualTo("sandi");
        }
    }
}
