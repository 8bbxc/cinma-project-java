package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Clerk;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Clerk (employees) table
public class ClerkDAO {

    private static final String[] DEF_ROLES = {"Manager", "Supervisor", "Box Office", "Concession", "Usher"};
    private static final double[] DEF_RATES = {14.00, 11.50, 9.00, 8.50, 8.00};

    public List<Clerk> getAll(boolean hr) throws SQLException {
        List<Clerk> list = new ArrayList<>();
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM public.clerk ORDER BY clerk_id")) {
            int idx = 0;
            while (rs.next()) {
                Date bd = rs.getDate("clerk_birth_date");
                Time sh = rs.getTime("shift");
                String role = hr && rs.getString("clerk_role") != null
                        ? rs.getString("clerk_role").trim()
                        : DEF_ROLES[idx % DEF_ROLES.length];
                double rate = hr && rs.getDouble("hourly_rate") > 0
                        ? rs.getDouble("hourly_rate")
                        : DEF_RATES[idx % DEF_RATES.length];
                idx++;
                list.add(new Clerk(
                        rs.getLong("clerk_id"),
                        rs.getString("clerk_name") == null ? "" : rs.getString("clerk_name").trim(),
                        rs.getString("clerk_gender") == null ? "male" : rs.getString("clerk_gender").trim(),
                        rs.getString("clerk_address") == null ? "" : rs.getString("clerk_address").trim(),
                        bd != null ? bd.toLocalDate() : null,
                        sh != null ? sh.toLocalTime() : null,
                        role,
                        rate));
            }
        }
        return list;
    }

    public void insert(Clerk k, boolean hr) throws SQLException {
        Connection c = DBConnection.getConnection();
        String sql = hr
                ? "INSERT INTO public.clerk (clerk_id, clerk_name, clerk_gender, clerk_address, clerk_birth_date, shift, clerk_role, hourly_rate) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
                : "INSERT INTO public.clerk (clerk_id, clerk_name, clerk_gender, clerk_address, clerk_birth_date, shift) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, DBConnection.nextId(c, "clerk", "clerk_id"));
            ps.setString(2, k.getClerkName());
            ps.setString(3, k.getClerkGender());
            ps.setString(4, k.getClerkAddress());
            ps.setDate(5, Date.valueOf(k.getClerkBirthDate()));
            ps.setTime(6, Time.valueOf(k.getShift()));
            if (hr) {
                ps.setString(7, k.getRole());
                ps.setDouble(8, k.getHourlyRate());
            }
            ps.executeUpdate();
        }
    }

    public void update(Clerk k, boolean hr) throws SQLException {
        String sql = hr
                ? "UPDATE public.clerk SET clerk_name=?, clerk_gender=?, clerk_address=?, clerk_birth_date=?, shift=?, clerk_role=?, hourly_rate=? WHERE clerk_id=?"
                : "UPDATE public.clerk SET clerk_name=?, clerk_gender=?, clerk_address=?, clerk_birth_date=?, shift=? WHERE clerk_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, k.getClerkName());
            ps.setString(2, k.getClerkGender());
            ps.setString(3, k.getClerkAddress());
            ps.setDate(4, Date.valueOf(k.getClerkBirthDate()));
            ps.setTime(5, Time.valueOf(k.getShift()));
            if (hr) {
                ps.setString(6, k.getRole());
                ps.setDouble(7, k.getHourlyRate());
                ps.setLong(8, k.getClerkId());
            } else {
                ps.setLong(6, k.getClerkId());
            }
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement("DELETE FROM public.clerk WHERE clerk_id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
