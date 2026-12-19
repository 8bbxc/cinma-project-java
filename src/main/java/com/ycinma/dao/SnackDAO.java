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
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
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

    public void insert(Snack s) throws SQLException {
        String sql = "INSERT INTO public.snack (snack_name, catigory, price) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getSnackName());
            ps.setString(2, s.getCategory());
            ps.setDouble(3, s.getPrice());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.snack WHERE snack_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
