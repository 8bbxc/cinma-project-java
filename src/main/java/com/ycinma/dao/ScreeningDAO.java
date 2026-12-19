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

    public void insert(long movieId, long hallId, double price, String type, long res, LocalTime start, LocalTime end) throws SQLException {
        String sql = "INSERT INTO public.screening (movie_id, hall_id, \"ticket-Price\", screening_type, screening_resulotion, start_time, end_time) VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, movieId);
            ps.setLong(2, hallId);
            ps.setDouble(3, price);
            ps.setString(4, type);
            ps.setLong(5, res);
            ps.setTime(6, Time.valueOf(start));
            ps.setTime(7, Time.valueOf(end));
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
