package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Screening;
import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Screening queries
public class ScreeningDAO {

    public List<Screening> getAll() throws SQLException {
        List<Screening> list = new ArrayList<>();
        String sql = "SELECT s.*, COALESCE(m.title, 'Movie #' || s.movie_id) AS movie_title "
                + "FROM public.screening s "
                + "LEFT JOIN public.movie m ON s.movie_id = m.movie_id "
                + "ORDER BY s.screening_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Time stTime = rs.getTime("start_time");
                Time enTime = rs.getTime("end_time");
                list.add(new Screening(
                        rs.getLong("screening_id"),
                        rs.getLong("movie_id"),
                        rs.getString("movie_title"),
                        rs.getLong("hall_id"),
                        rs.getDouble("ticket-Price"),
                        rs.getString("screening_type"),
                        rs.getLong("screening_resulotion"),
                        stTime != null ? stTime.toLocalTime() : null,
                        enTime != null ? enTime.toLocalTime() : null
                ));
            }
        }
        return list;
    }

    public List<Long> getHallIds() throws SQLException {
        List<Long> ids = new ArrayList<>();
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT hall_id FROM public.hall ORDER BY hall_id")) {
            while (rs.next()) {
                ids.add(rs.getLong("hall_id"));
            }
        }
        return ids;
    }

    public long nextId() throws SQLException {
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(screening_id), 0) + 1 FROM public.screening")) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public void insert(long movieId, long hallId, double price, String type, long res, LocalTime start, LocalTime end) throws SQLException {
        long id = nextId();
        String sql = "INSERT INTO public.screening (screening_id, movie_id, hall_id, \"ticket-Price\", screening_type, screening_resulotion, start_time, end_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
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
        String sql = "UPDATE public.screening SET movie_id=?, hall_id=?, \"ticket-Price\"=?, screening_type=?, screening_resulotion=?, start_time=?, end_time=? WHERE screening_id=?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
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
        String sql = "DELETE FROM public.screening WHERE screening_id = ?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
