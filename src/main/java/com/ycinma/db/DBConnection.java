package com.ycinma.db;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;

// Shared PostgreSQL connection (settings from .env)
public class DBConnection {

    private static final Map<String, String> env = loadEnv();
    private static Connection conn;

    private static Map<String, String> loadEnv() {
        Map<String, String> map = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(".env"))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) continue;
                String[] parts = line.split("=", 2);
                map.put(parts[0].trim(), parts[1].trim());
            }
        } catch (IOException ignored) {
        }
        return map;
    }

    private static String get(String key, String def) {
        String val = env.get(key);
        if (val != null && !val.isEmpty()) return val;
        String sys = System.getenv(key);
        return (sys != null && !sys.isEmpty()) ? sys : def;
    }

    public static synchronized Connection getConnection() throws SQLException {
        if (conn != null && !conn.isClosed() && conn.isValid(3)) return conn;
        String url = "jdbc:postgresql://" + get("DB_HOST", "localhost") + ":" + get("DB_PORT", "5432")
                + "/" + get("DB_NAME", "postgres") + "?sslmode=" + get("DB_SSLMODE", "require")
                + "&connectTimeout=8&socketTimeout=20&tcpKeepAlive=true";
        conn = DriverManager.getConnection(url, get("DB_USER", "postgres"), get("DB_PASSWORD", ""));
        return conn;
    }

    public static boolean testConnection() {
        try {
            return getConnection() != null;
        } catch (SQLException e) {
            return false;
        }
    }

    // Next free id (safe even if identity sequence is behind)
    public static long nextId(Connection c, String table, String col) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(" + col + "), 0) + 1 FROM public.\"" + table + "\"")) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public static boolean hasTable(String table) {
        String sql = "SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    public static boolean hasColumn(String table, String col) {
        String sql = "SELECT 1 FROM information_schema.columns WHERE table_schema = 'public' AND table_name = ? AND column_name = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, col);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }
}
