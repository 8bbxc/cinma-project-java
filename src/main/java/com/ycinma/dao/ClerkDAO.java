package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Clerk;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Clerk queries
public class ClerkDAO {

    public List<Clerk> getAll() throws SQLException {
        List<Clerk> list = new ArrayList<>();
        String sql = "SELECT * FROM public.clerk ORDER BY clerk_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Date bd = rs.getDate("clerk_birth_date");
                Time sh = rs.getTime("shift");
                String nm = rs.getString("clerk_name");
                String gn = rs.getString("clerk_gender");
                String ad = rs.getString("clerk_address");
                list.add(new Clerk(
                        rs.getLong("clerk_id"),
                        nm == null ? "" : nm.trim(),
                        gn == null ? "" : gn.trim(),
                        ad == null ? "" : ad.trim(),
                        bd != null ? bd.toLocalDate() : null,
                        sh != null ? sh.toLocalTime() : null
                ));
            }
        }
        return list;
    }

    public long nextId() throws SQLException {
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(clerk_id), 0) + 1 FROM public.clerk")) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public void insert(Clerk ck) throws SQLException {
        long id = nextId();
        String sql = "INSERT INTO public.clerk (clerk_id, clerk_name, clerk_gender, clerk_address, clerk_birth_date, shift) VALUES (?, ?, ?, ?, ?, ?)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setString(2, ck.getClerkName());
            ps.setString(3, ck.getClerkGender());
            ps.setString(4, ck.getClerkAddress());
            ps.setDate(5, Date.valueOf(ck.getClerkBirthDate()));
            ps.setTime(6, Time.valueOf(ck.getShift()));
            ps.executeUpdate();
        }
    }

    public void update(Clerk ck) throws SQLException {
        String sql = "UPDATE public.clerk SET clerk_name=?, clerk_gender=?, clerk_address=?, clerk_birth_date=?, shift=? WHERE clerk_id=?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ck.getClerkName());
            ps.setString(2, ck.getClerkGender());
            ps.setString(3, ck.getClerkAddress());
            ps.setDate(4, Date.valueOf(ck.getClerkBirthDate()));
            ps.setTime(5, Time.valueOf(ck.getShift()));
            ps.setLong(6, ck.getClerkId());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.clerk WHERE clerk_id = ?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
