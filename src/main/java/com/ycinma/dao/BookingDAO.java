package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.BookingRow;
import com.ycinma.model.CartItem;
import com.ycinma.model.Seat;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Booking, multi-seat tickets, and snack orders
public class BookingDAO {

    public List<BookingRow> getRows(boolean withClerk) throws SQLException {
        List<BookingRow> list = new ArrayList<>();
        String sql = "SELECT b.booking_id, COALESCE(b.customer_id, 0) AS customer_id, "
                + "COALESCE(c.customer_name, 'Walk-in Guest') AS customer_name, "
                + "b.total_price, b.\"timestamp\", "
                + "COALESCE(t.ticket_id, 0) AS ticket_id, "
                + "COALESCE((SELECT bool_or(COALESCE(t2.status, true)) FROM public.ticket t2 WHERE t2.booking_id = b.booking_id), COALESCE(t.status, true)) AS active, "
                + "m.title, COALESCE(s.hall_id, 0) AS hall_id, "
                + "COALESCE((SELECT string_agg(chr(64 + se2.seat_row_alphabet::int) || se2.seat_column_number, ', ' ORDER BY t2.ticket_id) "
                + "  FROM public.ticket t2 JOIN public.seat se2 ON se2.seat_id = t2.seat_id WHERE t2.booking_id = b.booking_id), "
                + "  CASE WHEN se.seat_id IS NULL THEN NULL ELSE chr(64 + se.seat_row_alphabet::int) || se.seat_column_number END) AS seats, "
                + "(SELECT string_agg(o.quantity || 'x ' || sn.snack_name, ', ') FROM public.\"order\" o "
                + "  JOIN public.snack sn ON sn.snack_id = o.snack_id WHERE o.booking_id = b.booking_id) AS snacks, "
                + (withClerk ? "k.clerk_name " : "NULL AS clerk_name ")
                + "FROM public.booking b "
                + "LEFT JOIN public.customer c ON c.customer_id = b.customer_id "
                + "LEFT JOIN public.ticket t ON t.ticket_id = b.ticket_id "
                + "LEFT JOIN public.screening s ON s.screening_id = t.screening_id "
                + "LEFT JOIN public.movie m ON m.movie_id = s.movie_id "
                + "LEFT JOIN public.seat se ON se.seat_id = t.seat_id "
                + (withClerk ? "LEFT JOIN public.clerk k ON k.clerk_id = b.clerk_id " : "")
                + "ORDER BY b.booking_id DESC";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("timestamp");
                list.add(new BookingRow(
                        rs.getLong("booking_id"),
                        rs.getLong("customer_id"),
                        rs.getString("customer_name"),
                        rs.getLong("ticket_id"),
                        rs.getString("title"),
                        rs.getLong("hall_id"),
                        rs.getString("seats"),
                        rs.getString("snacks"),
                        rs.getDouble("total_price"),
                        ts != null ? ts.toLocalDateTime() : null,
                        rs.getBoolean("active"),
                        rs.getString("clerk_name")));
            }
        }
        return list;
    }

    // Atomic transaction: booking + 1..N tickets (auto-ensuring seats) + 0..M snack orders
    public long create(Long customerId, Long clerkId, long screeningId, long hallId,
                       List<Seat> seats, double basePrice, List<CartItem> cart, double total) throws SQLException {
        Connection c = DBConnection.getConnection();
        c.setAutoCommit(false);
        try {
            long bookingId = DBConnection.nextId(c, "booking", "booking_id");

            String bSql = clerkId != null
                    ? "INSERT INTO public.booking (booking_id, customer_id, ticket_id, total_price, \"timestamp\", clerk_id) VALUES (?, ?, NULL, ?, ?, ?)"
                    : "INSERT INTO public.booking (booking_id, customer_id, ticket_id, total_price, \"timestamp\") VALUES (?, ?, NULL, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(bSql)) {
                ps.setLong(1, bookingId);
                if (customerId != null && customerId > 0) ps.setLong(2, customerId);
                else ps.setNull(2, Types.BIGINT);
                ps.setDouble(3, total);
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                if (clerkId != null) ps.setLong(5, clerkId);
                ps.executeUpdate();
            }

            Long firstTicketId = null;
            if (seats != null && !seats.isEmpty()) {
                long nextTicket = DBConnection.nextId(c, "ticket", "ticket_id");
                String chkSql = "SELECT 1 FROM public.ticket WHERE screening_id = ? AND seat_id = ? AND COALESCE(status, true)";
                String tSql = "INSERT INTO public.ticket (ticket_id, booking_id, screening_id, seat_id, \"ticket-Price\", status) VALUES (?, ?, ?, ?, ?, true)";
                for (Seat seat : seats) {
                    long realSeatId = SeatDAO.ensureSeat(c, hallId, seat.getRow(), seat.getCol(), seat.getSeatClass());
                    try (PreparedStatement chk = c.prepareStatement(chkSql)) {
                        chk.setLong(1, screeningId);
                        chk.setLong(2, realSeatId);
                        try (ResultSet rs = chk.executeQuery()) {
                            if (rs.next()) {
                                throw new SQLException("Seat " + seat.getLabel() + " was just booked.");
                            }
                        }
                    }
                    long tid = nextTicket++;
                    if (firstTicketId == null) firstTicketId = tid;
                    try (PreparedStatement ps = c.prepareStatement(tSql)) {
                        ps.setLong(1, tid);
                        ps.setLong(2, bookingId);
                        ps.setLong(3, screeningId);
                        ps.setLong(4, realSeatId);
                        ps.setDouble(5, Math.round((basePrice + seat.getExtra()) * 100.0) / 100.0);
                        ps.executeUpdate();
                    }
                }
            } else if (screeningId > 0) {
                long tid = DBConnection.nextId(c, "ticket", "ticket_id");
                firstTicketId = tid;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO public.ticket (ticket_id, booking_id, screening_id, seat_id, \"ticket-Price\", status) VALUES (?, ?, ?, NULL, ?, true)")) {
                    ps.setLong(1, tid);
                    ps.setLong(2, bookingId);
                    ps.setLong(3, screeningId);
                    ps.setDouble(4, basePrice);
                    ps.executeUpdate();
                }
            }

            if (firstTicketId != null) {
                try (PreparedStatement ps = c.prepareStatement("UPDATE public.booking SET ticket_id = ? WHERE booking_id = ?")) {
                    ps.setLong(1, firstTicketId);
                    ps.setLong(2, bookingId);
                    ps.executeUpdate();
                }
            }

            if (cart != null && !cart.isEmpty()) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO public.\"order\" (snack_id, booking_id, quantity) VALUES (?, ?, ?)")) {
                    for (CartItem it : cart) {
                        ps.setLong(1, it.getSnack().getSnackId());
                        ps.setLong(2, bookingId);
                        ps.setLong(3, it.getQty());
                        ps.addBatch();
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
            c.setAutoCommit(true);
        }
    }

    // Add extra snack to an existing booking and update its total
    public void addSnackToBooking(long bookingId, long snackId, int qty, double extraCost) throws SQLException {
        Connection c = DBConnection.getConnection();
        c.setAutoCommit(false);
        try {
            boolean updated;
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE public.\"order\" SET quantity = COALESCE(quantity, 0) + ? WHERE booking_id = ? AND snack_id = ?")) {
                ps.setInt(1, qty);
                ps.setLong(2, bookingId);
                ps.setLong(3, snackId);
                updated = ps.executeUpdate() > 0;
            }
            if (!updated) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO public.\"order\" (snack_id, booking_id, quantity) VALUES (?, ?, ?)")) {
                    ps.setLong(1, snackId);
                    ps.setLong(2, bookingId);
                    ps.setInt(3, qty);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE public.booking SET total_price = ROUND((total_price + ?)::numeric, 2) WHERE booking_id = ?")) {
                ps.setDouble(1, extraCost);
                ps.setLong(2, bookingId);
                ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(true);
        }
    }

    public void setCancelled(long bookingId, boolean cancelled) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "UPDATE public.ticket SET status = ? WHERE booking_id = ?")) {
            ps.setBoolean(1, !cancelled);
            ps.setLong(2, bookingId);
            ps.executeUpdate();
        }
    }

    public void delete(long bookingId) throws SQLException {
        Connection c = DBConnection.getConnection();
        c.setAutoCommit(false);
        try {
            String[] steps = {
                    "UPDATE public.booking SET ticket_id = NULL WHERE booking_id = ?",
                    "DELETE FROM public.\"order\" WHERE booking_id = ?",
                    "DELETE FROM public.ticket WHERE booking_id = ?",
                    "DELETE FROM public.booking WHERE booking_id = ?"
            };
            for (String sql : steps) {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setLong(1, bookingId);
                    ps.executeUpdate();
                }
            }
            c.commit();
        } catch (SQLException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(true);
        }
    }
}
