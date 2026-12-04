package org.example.firstlab.obssa;

import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Lab 01 opened one Connection with DriverManager and stopped.
 * This practice shows the same MySQL target opened through HikariCP,
 * then returned to the pool instead of being a brand-new physical connection
 * on every call.
 */
public class App {

    public static void main(String[] args) {
        System.out.println("=== 1) Lab-01 style: DriverManager (no pool) ===");
        demoDriverManager();

        System.out.println();
        System.out.println("=== 2) HikariCP DataSource (pooled) ===");
        demoHikariPool();
    }

    /**
     * Same idea as Lab 01: every getConnection() can open a new TCP session.
     */
    private static void demoDriverManager() {
        String url = envOrDefault("DB_URL", "jdbc:mysql://localhost:3306/studentsdb");
        String user = envOrDefault("DB_USERNAME", "root");
        String password = envOrDefault("DB_PASSWORD", "");

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            System.out.println("DriverManager connected: " + (connection != null));
            printDatabaseProduct(connection);
        } catch (Exception ex) {
            System.out.println("DriverManager failed: " + ex.getMessage());
        }
    }

    /**
     * HikariCP usage:
     * 1. Create HikariDataSource once (expensive).
     * 2. Borrow Connection from the pool (cheap).
     * 3. Use try-with-resources so close() RETURNS the connection to the pool
     *    (it does not destroy the physical socket immediately).
     * 4. Shut down the pool when the application exits.
     */
    private static void demoHikariPool() {
        try (HikariDataSource dataSource = HikariPoolFactory.createDataSource()) {

            System.out.println("Pool name: " + dataSource.getPoolName());
            System.out.println("Max pool size: " + dataSource.getMaximumPoolSize());

            // Borrow #1
            try (Connection connection = dataSource.getConnection()) {
                System.out.println("Borrowed connection #1");
                printDatabaseProduct(connection);
                runSimpleQuery(connection);
            }
            // connection closed here => returned to pool

            // Borrow #2 — usually reuses a pooled connection
            try (Connection connection = dataSource.getConnection()) {
                System.out.println("Borrowed connection #2 (often reused from the pool)");
                printActiveAndIdle(dataSource);
            }

            System.out.println("HikariCP demo finished. Pool will close with try-with-resources.");
        } catch (Exception ex) {
            System.out.println("HikariCP failed: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static void printDatabaseProduct(Connection connection) throws Exception {
        System.out.println("Database: " + connection.getMetaData().getDatabaseProductName()
                + " " + connection.getMetaData().getDatabaseProductVersion());
    }

    /**
     * Tiny query that does not depend on application tables.
     * It only needs a live MySQL session.
     */
    private static void runSimpleQuery(Connection connection) throws Exception {
        String sql = "SELECT DATABASE() AS db_name, NOW() AS server_time";

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                System.out.println("Current schema: " + resultSet.getString("db_name"));
                System.out.println("Server time: " + resultSet.getTimestamp("server_time"));
            }
        }

        // Optional: show that Statement also works on a pooled Connection
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT 1")) {
            resultSet.next();
            System.out.println("SELECT 1 => " + resultSet.getInt(1));
        }
    }

    private static void printActiveAndIdle(HikariDataSource dataSource) {
        System.out.println("Active connections: " + dataSource.getHikariPoolMXBean().getActiveConnections());
        System.out.println("Idle connections: " + dataSource.getHikariPoolMXBean().getIdleConnections());
        System.out.println("Total connections: " + dataSource.getHikariPoolMXBean().getTotalConnections());
    }

    private static String envOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
