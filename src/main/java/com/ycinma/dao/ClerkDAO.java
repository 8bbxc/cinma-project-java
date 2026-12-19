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
                list.add(new Clerk(
                        rs.getLong("clerk_id"),
                        rs.getString("clerk_name"),
                        rs.getString("clerk_gender"),
                        rs.getString("clerk_address"),
                        bd != null ? bd.toLocalDate() : null,
                        sh != null ? sh.toLocalTime() : null
                ));
            }
        }
        return list;
    }
}
