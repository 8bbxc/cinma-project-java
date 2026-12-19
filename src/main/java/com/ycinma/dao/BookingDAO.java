package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Booking;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Booking queries
public class BookingDAO {

    public List<Booking> getAll() throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT * FROM public.booking ORDER BY booking_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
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

    public void insert(long customerId, Long ticketId, double totalPrice) throws SQLException {
        String sql = "INSERT INTO public.booking (customer_id, ticket_id, total_price, \"timestamp\") VALUES (?, ?, ?, ?)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            if (ticketId != null) {
                ps.setLong(2, ticketId);
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setDouble(3, totalPrice);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        }
    }

    public void delete(long bookingId) throws SQLException {
        String sql = "DELETE FROM public.booking WHERE booking_id = ?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, bookingId);
            ps.executeUpdate();
        }
    }

    public int countTable(String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM public." + table;
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double totalRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_price), 0) FROM public.booking";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    public java.util.Map<String, Integer> countByGroup(String table, String column) throws SQLException {
        java.util.Map<String, Integer> map = new java.util.LinkedHashMap<>();
        String sql = "SELECT COALESCE(" + column + ", 'Other') AS grp, COUNT(*) AS cnt FROM public." + table + " GROUP BY grp ORDER BY cnt DESC";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("grp"), rs.getInt("cnt"));
            }
        }
        return map;
    }
}
