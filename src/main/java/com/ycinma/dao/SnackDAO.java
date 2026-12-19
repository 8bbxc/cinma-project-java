package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Snack;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Snack table (with quantity sold)
public class SnackDAO {

    public List<Snack> getAll() throws SQLException {
        List<Snack> list = new ArrayList<>();
        String sql = "SELECT s.*, COALESCE(SUM(o.quantity), 0) AS sold FROM public.snack s "
                + "LEFT JOIN public.\"order\" o ON o.snack_id = s.snack_id "
                + "GROUP BY s.snack_id ORDER BY s.snack_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Snack s = new Snack(rs.getLong("snack_id"), rs.getString("snack_name"),
                        rs.getString("catigory"), rs.getDouble("price"));
                s.setSold(rs.getInt("sold"));
                list.add(s);
            }
        }
        return list;
    }

    public void insert(Snack s) throws SQLException {
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO public.snack (snack_id, snack_name, catigory, price) VALUES (?, ?, ?, ?)")) {
            ps.setLong(1, DBConnection.nextId(c, "snack", "snack_id"));
            ps.setString(2, s.getSnackName());
            ps.setString(3, s.getCategory());
            ps.setDouble(4, s.getPrice());
            ps.executeUpdate();
        }
    }

    public void update(Snack s) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "UPDATE public.snack SET snack_name=?, catigory=?, price=? WHERE snack_id=?")) {
            ps.setString(1, s.getSnackName());
            ps.setString(2, s.getCategory());
            ps.setDouble(3, s.getPrice());
            ps.setLong(4, s.getSnackId());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement("DELETE FROM public.snack WHERE snack_id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
