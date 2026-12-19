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
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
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

    public long nextId() throws SQLException {
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(movie_id), 0) + 1 FROM public.movie")) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public void insert(Movie m) throws SQLException {
        long id = nextId();
        String sql = "INSERT INTO public.movie (movie_id, catigory, director, title, descreption, script_author, language, duration, age_rate, production_company, average_rating, release_year) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setString(2, m.getCategory());
            ps.setString(3, m.getDirector());
            ps.setString(4, m.getTitle());
            ps.setString(5, m.getDescription());
            ps.setString(6, m.getScriptAuthor());
            ps.setString(7, m.getLanguage());
            ps.setDouble(8, m.getDuration());
            ps.setLong(9, m.getAgeRate());
            ps.setString(10, m.getProductionCompany());
            ps.setDouble(11, m.getAverageRating());
            ps.setLong(12, m.getReleaseYear());
            ps.executeUpdate();
        }
    }

    public void update(Movie m) throws SQLException {
        String sql = "UPDATE public.movie SET catigory=?, director=?, title=?, descreption=?, script_author=?, language=?, duration=?, age_rate=?, production_company=?, average_rating=?, release_year=? WHERE movie_id=?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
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
            ps.setLong(12, m.getMovieId());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.movie WHERE movie_id = ?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
