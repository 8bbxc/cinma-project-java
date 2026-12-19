package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Booking;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Booking database operations
public class BookingDAO {

    public List<Booking> getAll() throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT * FROM public.booking ORDER BY booking_id";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("timestamp");
                list.add(new Booking(
                        rs.getLong("booking_id"),
                        rs.getLong("customer_id"),
                        rs.getLong("ticket_id"),
                        rs.getDouble("total_price"),
                        ts != null ? ts.toLocalDateTime() : null
                ));
            }
        }
        return list;
    }

    public int countTable(String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM public." + table;
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double totalRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_price), 0) FROM public.booking";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }
}
