package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Movie;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Movie table
public class MovieDAO {

    public List<Movie> getAll() throws SQLException {
        List<Movie> list = new ArrayList<>();
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM public.movie ORDER BY movie_id")) {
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
        Connection c = DBConnection.getConnection();
        String sql = "INSERT INTO public.movie (movie_id, catigory, director, title, descreption, script_author, language, "
                + "duration, age_rate, production_company, average_rating, release_year) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, DBConnection.nextId(c, "movie", "movie_id"));
            fill(ps, m, 2);
            ps.executeUpdate();
        }
    }

    public void update(Movie m) throws SQLException {
        String sql = "UPDATE public.movie SET catigory=?, director=?, title=?, descreption=?, script_author=?, language=?, "
                + "duration=?, age_rate=?, production_company=?, average_rating=?, release_year=? WHERE movie_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            fill(ps, m, 1);
            ps.setLong(12, m.getMovieId());
            ps.executeUpdate();
        }
    }

    private void fill(PreparedStatement ps, Movie m, int i) throws SQLException {
        ps.setString(i, m.getCategory());
        ps.setString(i + 1, m.getDirector());
        ps.setString(i + 2, m.getTitle());
        ps.setString(i + 3, m.getDescription());
        ps.setString(i + 4, m.getScriptAuthor());
        ps.setString(i + 5, m.getLanguage());
        ps.setDouble(i + 6, m.getDuration());
        ps.setLong(i + 7, m.getAgeRate());
        ps.setString(i + 8, m.getProductionCompany());
        ps.setDouble(i + 9, m.getAverageRating());
        ps.setLong(i + 10, m.getReleaseYear());
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement("DELETE FROM public.movie WHERE movie_id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
