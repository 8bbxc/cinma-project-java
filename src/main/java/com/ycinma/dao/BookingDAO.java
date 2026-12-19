package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Booking;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

// Booking & ticket queries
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

    public Set<Long> getBookedSeatIds(long screeningId) throws SQLException {
        Set<Long> set = new HashSet<>();
        String sql = "SELECT seat_id FROM public.ticket WHERE screening_id = ? AND COALESCE(status, true) = true AND seat_id IS NOT NULL";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, screeningId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    set.add(rs.getLong("seat_id"));
                }
            }
        }
        return set;
    }

    public long createFullBooking(long customerId, long screeningId, Long seatId, double ticketPrice,
                                  Map<Long, Integer> snackCart, double totalPrice) throws SQLException {
        Connection c = DBConnection.getConnection();
        boolean prevAuto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            long bookingId = nextId(c, "booking", "booking_id");
            long ticketId = nextId(c, "ticket", "ticket_id");

            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO public.booking (booking_id, customer_id, ticket_id, total_price, \"timestamp\") VALUES (?, ?, NULL, ?, ?)")) {
                ps.setLong(1, bookingId);
                ps.setLong(2, customerId);
                ps.setDouble(3, totalPrice);
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO public.ticket (ticket_id, booking_id, screening_id, seat_id, \"ticket-Price\", status) VALUES (?, ?, ?, ?, ?, true)")) {
                ps.setLong(1, ticketId);
                ps.setLong(2, bookingId);
                ps.setLong(3, screeningId);
                if (seatId != null) ps.setLong(4, seatId);
                else ps.setNull(4, Types.BIGINT);
                ps.setDouble(5, ticketPrice);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE public.booking SET ticket_id = ? WHERE booking_id = ?")) {
                ps.setLong(1, ticketId);
                ps.setLong(2, bookingId);
                ps.executeUpdate();
            }

            if (snackCart != null && !snackCart.isEmpty()) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO public.\"order\" (snack_id, booking_id, quantity) VALUES (?, ?, ?)")) {
                    for (Map.Entry<Long, Integer> entry : snackCart.entrySet()) {
                        if (entry.getValue() > 0) {
                            ps.setLong(1, entry.getKey());
                            ps.setLong(2, bookingId);
                            ps.setLong(3, entry.getValue());
                            ps.addBatch();
                        }
                    }
                    ps.executeBatch();
                }
            }

            c.commit();
            return bookingId;
        } catch (SQLException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(prevAuto);
        }
    }

    private long nextId(Connection c, String table, String col) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(" + col + "), 0) + 1 FROM public." + table)) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public void delete(long bookingId) throws SQLException {
        Connection c = DBConnection.getConnection();
        boolean prevAuto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            try (PreparedStatement ps = c.prepareStatement("UPDATE public.booking SET ticket_id = NULL WHERE booking_id = ?")) {
                ps.setLong(1, bookingId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM public.\"order\" WHERE booking_id = ?")) {
                ps.setLong(1, bookingId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM public.ticket WHERE booking_id = ?")) {
                ps.setLong(1, bookingId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM public.booking WHERE booking_id = ?")) {
                ps.setLong(1, bookingId);
                ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(prevAuto);
        }
    }

    public int countTable(String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM public.\"" + table + "\"";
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

    public double[] getDashboardCounts() throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM public.movie) AS c_movie, "
                + "(SELECT COUNT(*) FROM public.screening) AS c_screen, "
                + "(SELECT COUNT(*) FROM public.customer) AS c_cust, "
                + "(SELECT COUNT(*) FROM public.booking) AS c_book, "
                + "(SELECT COALESCE(SUM(total_price), 0) FROM public.booking) AS s_rev";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return new double[]{
                        rs.getDouble("c_movie"),
                        rs.getDouble("c_screen"),
                        rs.getDouble("c_cust"),
                        rs.getDouble("c_book"),
                        rs.getDouble("s_rev")
                };
            }
        }
        return new double[]{0, 0, 0, 0, 0};
    }

    public Map<String, Integer> countByGroup(String table, String column) throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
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
