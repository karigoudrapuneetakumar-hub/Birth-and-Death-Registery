package com.gov.register.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Manages MySQL JDBC configuration, connections, and optional schema initialization.
 */
public final class DatabaseManager {

    private static final Path CONFIG_PATH = Paths.get("db.properties");
    private static final Path SCHEMA_PATH = Paths.get("sql", "schema_and_seed.sql");

    private static String host = "localhost";
    private static String port = "3306";
    private static String dbName = "birth_death_register";
    private static String user = "root";
    private static String password = "";

    static {
        loadDriver();
        reloadConfig();
    }

    private DatabaseManager() {
    }

    private static void loadDriver() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException(
                    "MySQL JDBC Driver not found. Ensure lib/mysql-connector-j-8.4.0.jar is on the classpath.", ex);
        }
    }

    public static synchronized void reloadConfig() {
        if (!Files.exists(CONFIG_PATH)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
            props.load(in);
            host = props.getProperty("db.host", "localhost").trim();
            port = props.getProperty("db.port", "3306").trim();
            dbName = props.getProperty("db.name", "birth_death_register").trim();
            user = props.getProperty("db.user", "root").trim();
            password = props.getProperty("db.password", "");
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read db.properties: " + ex.getMessage(), ex);
        }
    }

    public static synchronized void saveConfig(String newHost, String newPort, String newDbName,
                                               String newUser, String newPassword) throws IOException {
        host = newHost.trim();
        port = newPort.trim();
        dbName = newDbName.trim();
        user = newUser.trim();
        password = newPassword == null ? "" : newPassword;

        Properties props = new Properties();
        props.setProperty("db.host", host);
        props.setProperty("db.port", port);
        props.setProperty("db.name", dbName);
        props.setProperty("db.user", user);
        props.setProperty("db.password", password);

        try (OutputStream out = Files.newOutputStream(CONFIG_PATH)) {
            props.store(out, "MySQL Database Configuration for Birth and Death Register");
        }
    }

    public static String getHost() {
        return host;
    }

    public static String getPort() {
        return port;
    }

    public static String getDbName() {
        return dbName;
    }

    public static String getUser() {
        return user;
    }

    public static String getPassword() {
        return password;
    }

    public static String buildJdbcUrl(boolean includeDatabase) {
        String base = "jdbc:mysql://" + host + ":" + port + "/";
        if (includeDatabase) {
            base += dbName;
        }
        return base + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(buildJdbcUrl(true), user, password);
    }

    public static Connection getServerConnection() throws SQLException {
        return DriverManager.getConnection(buildJdbcUrl(false), user, password);
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn.isValid(3);
        } catch (SQLException ex) {
            return false;
        }
    }

    /**
     * Executes sql/schema_and_seed.sql statement by statement so the user can initialize
     * the database and sample data directly from the application.
     */
    public static void initializeDatabaseFromSqlFile() throws IOException, SQLException {
        if (!Files.exists(SCHEMA_PATH)) {
            throw new IOException("Schema script not found at " + SCHEMA_PATH.toAbsolutePath());
        }
        String rawSql = Files.readString(SCHEMA_PATH, StandardCharsets.UTF_8);
        StringBuilder cleaned = new StringBuilder();
        for (String line : rawSql.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--") && !trimmed.isEmpty()) {
                cleaned.append(line).append('\n');
            }
        }

        String[] statements = cleaned.toString().split(";");
        try (Connection conn = getServerConnection();
             Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                String s = sql.trim();
                if (!s.isEmpty()) {
                    stmt.execute(s);
                }
            }
        }
    }
}
