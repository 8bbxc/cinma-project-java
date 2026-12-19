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
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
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

    public long nextId() throws SQLException {
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(customer_id), 0) + 1 FROM public.customer")) {
            return rs.next() ? rs.getLong(1) : 1;
        }
    }

    public void insert(Customer cu) throws SQLException {
        long id = nextId();
        String sql = "INSERT INTO public.customer (customer_id, customer_name, gender, birthdate, customer_phone) VALUES (?, ?, ?, ?, ?)";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setString(2, cu.getCustomerName());
            ps.setString(3, cu.getGender());
            ps.setDate(4, cu.getBirthdate() != null ? Date.valueOf(cu.getBirthdate()) : null);
            ps.setString(5, cu.getCustomerPhone());
            ps.executeUpdate();
        }
    }

    public void update(Customer cu) throws SQLException {
        String sql = "UPDATE public.customer SET customer_name=?, gender=?, birthdate=?, customer_phone=? WHERE customer_id=?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cu.getCustomerName());
            ps.setString(2, cu.getGender());
            ps.setDate(3, cu.getBirthdate() != null ? Date.valueOf(cu.getBirthdate()) : null);
            ps.setString(4, cu.getCustomerPhone());
            ps.setLong(5, cu.getCustomerId());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.customer WHERE customer_id = ?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
