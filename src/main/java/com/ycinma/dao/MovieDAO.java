package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Movie;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Movie database operations
public class MovieDAO {

    public List<Movie> getAll() throws SQLException {
        List<Movie> list = new ArrayList<>();
        String sql = "SELECT * FROM public.movie ORDER BY movie_id";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Movie(
                        rs.getLong("movie_id"),
                        rs.getString("catigory"),
                        rs.getString("director"),
                        rs.getString("title"),
                        rs.getString("descreption"),
                        rs.getString("script_author"),
                        rs.getString("language"),
                        rs.getDouble("duration"),
                        rs.getLong("age_rate"),
                        rs.getString("production_company"),
                        rs.getDouble("average_rating"),
                        rs.getLong("release_year")
                ));
            }
        }
        return list;
    }

    public void insert(Movie m) throws SQLException {
        String sql = "INSERT INTO public.movie (catigory, director, title, descreption, script_author, language, duration, age_rate, production_company, average_rating, release_year) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getCategory());
            ps.setString(2, m.getDirector());
            ps.setString(3, m.getTitle());
            ps.setString(4, m.getDescription());
            ps.setString(5, m.getScriptAuthor());
            ps.setString(6, m.getLanguage());
            ps.setDouble(7, m.getDuration());
            ps.setLong(8, m.getAgeRate());
            ps.setString(9, m.getProductionCompany());
            ps.setDouble(10, m.getAverageRating());
            ps.setLong(11, m.getReleaseYear());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.movie WHERE movie_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
