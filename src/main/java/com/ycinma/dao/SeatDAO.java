package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Seat;
import java.sql.*;
import java.util.*;

// Seat & Hall operations
public class SeatDAO {

    public Map<Long, List<Seat>> getAllByHall() throws SQLException {
        Map<Long, List<Seat>> map = new HashMap<>();
        String sql = "SELECT * FROM public.seat ORDER BY hall_id, seat_row_alphabet, seat_column_number";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Seat s = new Seat(
                        rs.getLong("seat_id"),
                        rs.getLong("hall_id"),
                        rs.getLong("seat_row_alphabet"),
                        rs.getLong("seat_column_number"),
                        rs.getString("seat_class"));
                map.computeIfAbsent(s.getHallId(), k -> new ArrayList<>()).add(s);
            }
        }
        return map;
    }

    // Taken row:col keys ("1:3") for one screening
    public Set<String> getTakenPositions(long screeningId) throws SQLException {
        Set<String> set = new HashSet<>();
        String sql = "SELECT se.seat_row_alphabet, se.seat_column_number "
                + "FROM public.ticket t JOIN public.seat se ON se.seat_id = t.seat_id "
                + "WHERE t.screening_id = ? AND COALESCE(t.status, true)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setLong(1, screeningId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    set.add(rs.getLong(1) + ":" + rs.getLong(2));
                }
            }
        }
        return set;
    }

    // Ensure a seat exists in public.seat and return its real seat_id
    public static long ensureSeat(Connection c, long hallId, long row, long col, String seatClass) throws SQLException {
        String find = "SELECT seat_id FROM public.seat WHERE hall_id = ? AND seat_row_alphabet = ? AND seat_column_number = ? LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(find)) {
            ps.setLong(1, hallId);
            ps.setLong(2, row);
            ps.setLong(3, col);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        long id = DBConnection.nextId(c, "seat", "seat_id");
        String ins = "INSERT INTO public.seat (seat_id, hall_id, seat_column_number, seat_row_alphabet, seat_class) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(ins)) {
            ps.setLong(1, id);
            ps.setLong(2, hallId);
            ps.setLong(3, col);
            ps.setLong(4, row);
            ps.setString(5, seatClass);
            ps.executeUpdate();
        }
        return id;
    }

    // Populate standard 5x8 layout for a hall (skips existing positions)
    public int generateHallLayout(long hallId) throws SQLException {
        Connection c = DBConnection.getConnection();
        c.setAutoCommit(false);
        int added = 0;
        try {
            Set<String> existing = new HashSet<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT seat_row_alphabet, seat_column_number FROM public.seat WHERE hall_id = ?")) {
                ps.setLong(1, hallId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) existing.add(rs.getLong(1) + ":" + rs.getLong(2));
                }
            }
            long id = DBConnection.nextId(c, "seat", "seat_id");
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO public.seat (seat_id, hall_id, seat_column_number, seat_row_alphabet, seat_class) VALUES (?, ?, ?, ?, ?)")) {
                for (int r = 1; r <= 5; r++) {
                    String cls = (r == 5) ? "B" : (r >= 3 ? "A" : "S");
                    for (int col = 1; col <= 8; col++) {
                        if (existing.contains(r + ":" + col)) continue;
                        ps.setLong(1, id++);
                        ps.setLong(2, hallId);
                        ps.setLong(3, col);
                        ps.setLong(4, r);
                        ps.setString(5, cls);
                        ps.addBatch();
                        added++;
                    }
                }
                ps.executeBatch();
            }
            c.commit();
        } catch (SQLException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(true);
        }
        return added;
    }
}
