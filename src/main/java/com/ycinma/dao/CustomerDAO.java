package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Customer;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Customer database operations
public class CustomerDAO {

    public List<Customer> getAll() throws SQLException {
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT * FROM public.customer ORDER BY customer_id";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Date d = rs.getDate("birthdate");
                list.add(new Customer(
                        rs.getLong("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("gender"),
                        d != null ? d.toLocalDate() : null,
                        rs.getString("customer_phone")
                ));
            }
        }
        return list;
    }

    public void insert(Customer cu) throws SQLException {
        String sql = "INSERT INTO public.customer (customer_name, gender, birthdate, customer_phone) VALUES (?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cu.getCustomerName());
            ps.setString(2, cu.getGender());
            ps.setDate(3, cu.getBirthdate() != null ? Date.valueOf(cu.getBirthdate()) : null);
            ps.setString(4, cu.getCustomerPhone());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.customer WHERE customer_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
