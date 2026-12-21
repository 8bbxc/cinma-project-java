package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Booking;
import java.io.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

// Booking & ticket queries (supports 3 statuses: Active / Watched / Cancelled)
public class BookingDAO {

    private static final String STATUS_FILE = "booking_statuses.properties";

    private Properties loadStatusOverrides() {
        Properties props = new Properties();
        File f = new File(STATUS_FILE);
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                props.load(fis);
            } catch (IOException ignored) {}
        }
        return props;
    }

    private void saveStatusOverride(long bookingId, String status) {
        Properties props = loadStatusOverrides();
        if (status == null || status.isEmpty()) {
            props.remove(String.valueOf(bookingId));
        } else {
            props.setProperty(String.valueOf(bookingId), status);
        }
        try (FileOutputStream fos = new FileOutputStream(STATUS_FILE)) {
            props.store(fos, "YCinema Booking Status Overrides");
        } catch (IOException ignored) {}
    }

    public List<Booking> getAll() throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT b.booking_id, COALESCE(b.customer_id, 0) AS customer_id, "
                + "COALESCE(c.customer_name, 'Walk-in') AS customer_name, "
                + "COALESCE(b.ticket_id, 0) AS ticket_id, b.total_price, b.\"timestamp\", "
                + "s.start_time AS scr_start, s.end_time AS scr_end, "
                + "COALESCE((SELECT bool_or(COALESCE(t2.status, true)) FROM public.ticket t2 WHERE t2.booking_id = b.booking_id), COALESCE(t.status, true)) AS active, "
                + "m.title AS movie_title, "
                + "COALESCE((SELECT string_agg(chr(64 + se2.seat_row_alphabet::int) || se2.seat_column_number, ', ' ORDER BY t2.ticket_id) "
                + "  FROM public.ticket t2 JOIN public.seat se2 ON se2.seat_id = t2.seat_id WHERE t2.booking_id = b.booking_id), "
                + "  CASE WHEN se.seat_id IS NULL THEN NULL ELSE chr(64 + se.seat_row_alphabet::int) || se.seat_column_number END) AS seats, "
                + "(SELECT string_agg(o.quantity || 'x ' || sn.snack_name, ', ') FROM public.\"order\" o "
                + "  JOIN public.snack sn ON sn.snack_id = o.snack_id WHERE o.booking_id = b.booking_id) AS snacks "
                + "FROM public.booking b "
                + "LEFT JOIN public.customer c ON c.customer_id = b.customer_id "
                + "LEFT JOIN public.ticket t ON t.ticket_id = b.ticket_id "
                + "LEFT JOIN public.screening s ON s.screening_id = t.screening_id "
                + "LEFT JOIN public.movie m ON m.movie_id = s.movie_id "
                + "LEFT JOIN public.seat se ON se.seat_id = t.seat_id "
                + "ORDER BY b.booking_id ASC";
        Properties overrides = loadStatusOverrides();
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                long bid = rs.getLong("booking_id");
                Timestamp ts = rs.getTimestamp("timestamp");
                Time sStart = rs.getTime("scr_start");
                Time sEnd = rs.getTime("scr_end");
                String ov = overrides.getProperty(String.valueOf(bid));
                list.add(new Booking(
                        bid,
                        rs.getLong("customer_id"),
                        rs.getString("customer_name"),
                        rs.getLong("ticket_id"),
                        rs.getString("movie_title"),
                        rs.getString("seats"),
                        rs.getString("snacks"),
                        rs.getDouble("total_price"),
                        ts != null ? ts.toLocalDateTime() : null,
                        rs.getBoolean("active"),
                        sStart != null ? sStart.toLocalTime() : null,
                        sEnd != null ? sEnd.toLocalTime() : null,
                        ov
                ));
            }
        }
        return list;
    }

    // Returns booked seat labels (e.g. "A1", "B3") for a screening
    public Set<String> getBookedSeatLabels(long screeningId) throws SQLException {
        Set<String> set = new HashSet<>();
        String sql = "SELECT se.seat_row_alphabet, se.seat_column_number "
                + "FROM public.ticket t JOIN public.seat se ON se.seat_id = t.seat_id "
                + "WHERE t.screening_id = ? AND COALESCE(t.status, true) = true";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, screeningId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long r = rs.getLong(1);
                    long col = rs.getLong(2);
                    set.add(((char) ('A' + r - 1)) + String.valueOf(col));
                }
            }
        }
        return set;
    }

    // Ensures seat (hallId, row, col) exists in public.seat so fk_ticket_seat never fails
    private long ensureSeat(Connection c, long hallId, int row, int col) throws SQLException {
        String find = "SELECT seat_id FROM public.seat WHERE hall_id = ? AND seat_row_alphabet = ? AND seat_column_number = ? LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(find)) {
            ps.setLong(1, hallId);
            ps.setLong(2, row);
            ps.setLong(3, col);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        long id = nextId(c, "seat", "seat_id");
        String cls = row == 4 ? "B" : (row >= 2 ? "A" : "S");
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO public.seat (seat_id, hall_id, seat_column_number, seat_row_alphabet, seat_class) VALUES (?, ?, ?, ?, ?)")) {
            ps.setLong(1, id);
            ps.setLong(2, hallId);
            ps.setLong(3, col);
            ps.setLong(4, row);
            ps.setString(5, cls);
            ps.executeUpdate();
        }
        return id;
    }

    public long createFullBooking(long customerId, long screeningId, long hallId, List<int[]> seatCoords,
                                  double ticketPrice, Map<Long, Integer> snackCart, double totalPrice) throws SQLException {
        Connection c = DBConnection.getConnection();
        boolean prevAuto = c.getAutoCommit();
        c.setAutoCommit(false);
        try {
            long bookingId = nextId(c, "booking", "booking_id");

            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO public.booking (booking_id, customer_id, ticket_id, total_price, \"timestamp\") VALUES (?, ?, NULL, ?, ?)")) {
                ps.setLong(1, bookingId);
                ps.setLong(2, customerId);
                ps.setDouble(3, totalPrice);
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
            }

            Long firstTicketId = null;
            long nextTicket = nextId(c, "ticket", "ticket_id");

            if (seatCoords == null || seatCoords.isEmpty()) {
                firstTicketId = nextTicket;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO public.ticket (ticket_id, booking_id, screening_id, seat_id, \"ticket-Price\", status) VALUES (?, ?, ?, NULL, ?, true)")) {
                    ps.setLong(1, nextTicket);
                    ps.setLong(2, bookingId);
                    ps.setLong(3, screeningId);
                    ps.setDouble(4, ticketPrice);
                    ps.executeUpdate();
                }
            } else {
                String tSql = "INSERT INTO public.ticket (ticket_id, booking_id, screening_id, seat_id, \"ticket-Price\", status) VALUES (?, ?, ?, ?, ?, true)";
                for (int[] rc : seatCoords) {
                    long realSeatId = ensureSeat(c, hallId, rc[0], rc[1]);
                    long tid = nextTicket++;
                    if (firstTicketId == null) firstTicketId = tid;
                    try (PreparedStatement ps = c.prepareStatement(tSql)) {
                        ps.setLong(1, tid);
                        ps.setLong(2, bookingId);
                        ps.setLong(3, screeningId);
                        ps.setLong(4, realSeatId);
                        ps.setDouble(5, ticketPrice);
                        ps.executeUpdate();
                    }
                }
            }

            if (firstTicketId != null) {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE public.booking SET ticket_id = ? WHERE booking_id = ?")) {
                    ps.setLong(1, firstTicketId);
                    ps.setLong(2, bookingId);
                    ps.executeUpdate();
                }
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
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(" + col + "), 0) + 1 FROM public.\"" + table + "\"")) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public void setTicketStatus(long bookingId, boolean active) throws SQLException {
        setBookingStatus(bookingId, active ? "Active" : "Cancelled");
    }

    public void setBookingStatus(long bookingId, String status) throws SQLException {
        boolean dbActive = !"Cancelled".equals(status);
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE public.ticket SET status = ? WHERE booking_id = ?")) {
            ps.setBoolean(1, dbActive);
            ps.setLong(2, bookingId);
            ps.executeUpdate();
        }
        saveStatusOverride(bookingId, status);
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
            saveStatusOverride(bookingId, null);
        } catch (SQLException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(prevAuto);
        }
    }
}
