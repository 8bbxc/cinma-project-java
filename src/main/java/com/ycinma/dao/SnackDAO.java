package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Snack;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Snack database operations
public class SnackDAO {

    public List<Snack> getAll() throws SQLException {
        List<Snack> list = new ArrayList<>();
        String sql = "SELECT * FROM public.snack ORDER BY snack_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Snack(
                        rs.getLong("snack_id"),
                        rs.getString("snack_name"),
                        rs.getString("catigory"),
                        rs.getDouble("price")
                ));
            }
        }
        return list;
    }

    public long nextId() throws SQLException {
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(snack_id), 0) + 1 FROM public.snack")) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public void insert(Snack s) throws SQLException {
        long id = nextId();
        String sql = "INSERT INTO public.snack (snack_id, snack_name, catigory, price) VALUES (?, ?, ?, ?)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setString(2, s.getSnackName());
            ps.setString(3, s.getCategory());
            ps.setDouble(4, s.getPrice());
            ps.executeUpdate();
        }
    }

    public void update(Snack s) throws SQLException {
        String sql = "UPDATE public.snack SET snack_name=?, catigory=?, price=? WHERE snack_id=?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getSnackName());
            ps.setString(2, s.getCategory());
            ps.setDouble(3, s.getPrice());
            ps.setLong(4, s.getSnackId());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.snack WHERE snack_id = ?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
