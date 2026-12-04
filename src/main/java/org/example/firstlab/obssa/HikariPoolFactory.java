package org.example.firstlab.obssa;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Builds a small HikariCP pool.
 * Credentials are read from environment variables so passwords are not hard-coded.
 */
public final class HikariPoolFactory {

    private HikariPoolFactory() {
    }

    public static HikariDataSource createDataSource() {
        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(envOrDefault(
                "DB_URL",
                "jdbc:mysql://localhost:3306/studentsdb"
        ));
        config.setUsername(envOrDefault("DB_USERNAME", "root"));
        config.setPassword(envOrDefault("DB_PASSWORD", ""));
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");

        // Pool sizing — intentionally small for a classroom demo
        config.setPoolName("ead-hikari-practice-pool");
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(10_000L); // ms to wait for a free connection
        config.setIdleTimeout(60_000L);       // idle connections may be retired

        // Optional MySQL-friendly tuning
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");

        return new HikariDataSource(config);
    }

    private static String envOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
