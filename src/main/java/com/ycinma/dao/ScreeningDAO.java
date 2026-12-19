package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Screening;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Screening queries
public class ScreeningDAO {

    public List<Screening> getAll() throws SQLException {
        List<Screening> list = new ArrayList<>();
        String sql = "SELECT * FROM public.screening ORDER BY screening_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Time stTime = rs.getTime("start_time");
                Time enTime = rs.getTime("end_time");
                list.add(new Screening(
                        rs.getLong("screening_id"),
                        rs.getLong("movie_id"),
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
}
