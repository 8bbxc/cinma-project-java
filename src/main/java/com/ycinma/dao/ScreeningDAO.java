package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Screening;
import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Screening table (with tickets sold per show)
public class ScreeningDAO {

    public List<Screening> getAll() throws SQLException {
        List<Screening> list = new ArrayList<>();
        String sql = "SELECT s.*, COALESCE(m.title, 'Movie #' || s.movie_id) AS movie_title, "
                + "COALESCE(h.hall_total_seats, 160) AS hall_seats, "
                + "(SELECT COUNT(*) FROM public.ticket t WHERE t.screening_id = s.screening_id AND COALESCE(t.status, true)) AS sold "
                + "FROM public.screening s "
                + "LEFT JOIN public.movie m ON s.movie_id = m.movie_id "
                + "LEFT JOIN public.hall h ON s.hall_id = h.hall_id "
                + "ORDER BY s.start_time, s.hall_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Time a = rs.getTime("start_time");
                Time b = rs.getTime("end_time");
                list.add(new Screening(
                        rs.getLong("screening_id"),
                        rs.getLong("movie_id"),
                        rs.getString("movie_title"),
                        rs.getLong("hall_id"),
                        rs.getDouble("ticket-Price"),
                        rs.getString("screening_type"),
                        rs.getLong("screening_resulotion"),
                        a != null ? a.toLocalTime() : null,
                        b != null ? b.toLocalTime() : null,
                        rs.getInt("sold"),
                        rs.getInt("hall_seats")));
            }
        }
        return list;
    }

    public List<Long> getHallIds() throws SQLException {
        List<Long> ids = new ArrayList<>();
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT hall_id FROM public.hall ORDER BY hall_id")) {
            while (rs.next()) ids.add(rs.getLong(1));
        }
        return ids;
    }

    public void insert(long movieId, long hallId, double price, String type, long res, LocalTime start, LocalTime end) throws SQLException {
        Connection c = DBConnection.getConnection();
        String sql = "INSERT INTO public.screening (screening_id, movie_id, hall_id, \"ticket-Price\", screening_type, "
                + "screening_resulotion, start_time, end_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, DBConnection.nextId(c, "screening", "screening_id"));
            ps.setLong(2, movieId);
            ps.setLong(3, hallId);
            ps.setDouble(4, price);
            ps.setString(5, type);
            ps.setLong(6, res);
            ps.setTime(7, Time.valueOf(start));
            ps.setTime(8, Time.valueOf(end));
            ps.executeUpdate();
        }
    }

    public void update(long id, long movieId, long hallId, double price, String type, long res, LocalTime start, LocalTime end) throws SQLException {
        String sql = "UPDATE public.screening SET movie_id=?, hall_id=?, \"ticket-Price\"=?, screening_type=?, "
                + "screening_resulotion=?, start_time=?, end_time=? WHERE screening_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setLong(1, movieId);
            ps.setLong(2, hallId);
            ps.setDouble(3, price);
            ps.setString(4, type);
            ps.setLong(5, res);
            ps.setTime(6, Time.valueOf(start));
            ps.setTime(7, Time.valueOf(end));
            ps.setLong(8, id);
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement("DELETE FROM public.screening WHERE screening_id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
