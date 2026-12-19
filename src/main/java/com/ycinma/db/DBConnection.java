package com.ycinma.db;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

// Database connection manager (reads .env)
public class DBConnection {

    private static final Map<String, String> env = loadEnv();

    private static Map<String, String> loadEnv() {
        Map<String, String> map = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(".env"))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) {
                    continue;
                }
                String[] parts = line.split("=", 2);
                map.put(parts[0].trim(), parts[1].trim());
            }
        } catch (IOException ignored) {
            // Fall back to system env vars
        }
        return map;
    }

    private static String get(String key, String fallback) {
        String val = env.get(key);
        if (val != null && !val.isEmpty()) return val;
        String sys = System.getenv(key);
        return (sys != null && !sys.isEmpty()) ? sys : fallback;
    }

    // Open PostgreSQL connection
    public static Connection getConnection() throws SQLException {
        String host = get("DB_HOST", "localhost");
        String port = get("DB_PORT", "5432");
        String name = get("DB_NAME", "postgres");
        String user = get("DB_USER", "postgres");
        String pass = get("DB_PASSWORD", "");
        String ssl = get("DB_SSLMODE", "require");

        String url = "jdbc:postgresql://" + host + ":" + port + "/" + name + "?sslmode=" + ssl;
        return DriverManager.getConnection(url, user, pass);
    }

    // Quick connection test
    public static boolean testConnection() {
        try (Connection c = getConnection()) {
            return c != null && !c.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
