package com.treasurehunt.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.FileConfiguration;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {

    private final HikariDataSource dataSource;

    public Database(FileConfiguration config) throws SQLException {
        String host = envOrConfig("TREASUREHUNT_MYSQL_HOST", config.getString("mysql.host", "localhost"));
        int port = envPortOrConfig("TREASUREHUNT_MYSQL_PORT", config.getInt("mysql.port", 3306));
        String database = envOrConfig("TREASUREHUNT_MYSQL_DATABASE", config.getString("mysql.database", "treasurehunt"));
        String user = envOrConfig("TREASUREHUNT_MYSQL_USERNAME", config.getString("mysql.username", "root"));
        String pass = envOrConfig("TREASUREHUNT_MYSQL_PASSWORD", config.getString("mysql.password", ""));
        String explicitJdbcUrl = envOrConfig("TREASUREHUNT_MYSQL_JDBC_URL", config.getString("mysql.jdbc-url", ""));

        int maxPool = config.getInt("mysql.pool-size", config.getInt("pool.maximum-pool-size", 10));
        int minIdle = config.getInt("pool.minimum-idle", 0);
        long connTimeout = config.getLong("pool.connection-timeout-ms", 30000L);

        String jdbcUrl = explicitJdbcUrl == null || explicitJdbcUrl.isBlank()
                ? "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                : explicitJdbcUrl;
        String fallbackUrl = null;
        if ((explicitJdbcUrl == null || explicitJdbcUrl.isBlank()) && "localhost".equalsIgnoreCase(host)) {
            fallbackUrl = "jdbc:mysql://127.0.0.1:" + port + "/" + database
                    + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        }

        HikariDataSource chosenDataSource = null;
        SQLException firstError = null;
        try {
            chosenDataSource = createDataSource(jdbcUrl, user, pass, maxPool, minIdle, connTimeout, "TreasureHunt-Pool");
            initSchema(chosenDataSource);
        } catch (SQLException e) {
            firstError = e;
            if (chosenDataSource != null && !chosenDataSource.isClosed()) {
                chosenDataSource.close();
            }
            chosenDataSource = null;
        }

        if (chosenDataSource == null && fallbackUrl != null) {
            HikariDataSource fallback = null;
            try {
                fallback = createDataSource(
                        fallbackUrl, user, pass, maxPool, minIdle, connTimeout, "TreasureHunt-Pool-Fallback");
                initSchema(fallback);
                chosenDataSource = fallback;
            } catch (SQLException fallbackError) {
                if (fallback != null && !fallback.isClosed()) {
                    fallback.close();
                }
                fallbackError.addSuppressed(firstError);
                throw new SQLException(
                        "Could not connect to MySQL using localhost or 127.0.0.1. "
                                + "Ensure MySQL is running and accepting TCP connections on port " + port + ".",
                        fallbackError);
            }
        }

        if (chosenDataSource == null) {
            throw new SQLException(
                    "Could not connect to MySQL using JDBC URL: " + jdbcUrl
                            + ". Ensure MySQL is running and credentials are correct.",
                    firstError);
        }

        this.dataSource = chosenDataSource;
    }

    private static HikariDataSource createDataSource(
            String jdbcUrl,
            String user,
            String pass,
            int maxPool,
            int minIdle,
            long connTimeout,
            String poolName) throws SQLException {
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(jdbcUrl);
        hc.setUsername(user);
        hc.setPassword(pass);
        hc.setMaximumPoolSize(maxPool);
        hc.setMinimumIdle(minIdle);
        hc.setConnectionTimeout(connTimeout);
        hc.setPoolName(poolName);
        hc.setDriverClassName("com.mysql.cj.jdbc.Driver");
        return new HikariDataSource(hc);
    }

    private void initSchema(HikariDataSource source) throws SQLException {
        try (Connection c = source.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS treasures (
                        id VARCHAR(64) PRIMARY KEY,
                        world_uuid CHAR(36) NOT NULL,
                        x INT NOT NULL,
                        y INT NOT NULL,
                        z INT NOT NULL,
                        command_text TEXT NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )""");
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS treasure_completions (
                        treasure_id VARCHAR(64) NOT NULL,
                        player_uuid CHAR(36) NOT NULL,
                        completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (treasure_id, player_uuid),
                        CONSTRAINT fk_completion_treasure
                            FOREIGN KEY (treasure_id) REFERENCES treasures(id) ON DELETE CASCADE
                    )""");
        }
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    private static String envOrConfig(String envKey, String configValue) {
        String fromEnv = System.getenv(envKey);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }
        return configValue != null ? configValue : "";
    }

    private static int envPortOrConfig(String envKey, int configPort) {
        String fromEnv = System.getenv(envKey);
        if (fromEnv == null || fromEnv.isBlank()) {
            return configPort;
        }
        try {
            return Integer.parseInt(fromEnv.trim());
        } catch (NumberFormatException e) {
            return configPort;
        }
    }
}
