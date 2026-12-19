package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Customer;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Customer table (with visits + money spent)
public class CustomerDAO {

    public List<Customer> getAll() throws SQLException {
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT c.*, COUNT(b.booking_id) AS visits, COALESCE(SUM(b.total_price), 0) AS spent "
                + "FROM public.customer c LEFT JOIN public.booking b ON b.customer_id = c.customer_id "
                + "GROUP BY c.customer_id ORDER BY c.customer_id";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Date d = rs.getDate("birthdate");
                Customer cu = new Customer(
                        rs.getLong("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("gender"),
                        d != null ? d.toLocalDate() : null,
                        rs.getString("customer_phone"));
                cu.setVisits(rs.getInt("visits"));
                cu.setSpent(rs.getDouble("spent"));
                list.add(cu);
            }
        }
        return list;
    }

    public long insert(Customer cu) throws SQLException {
        Connection c = DBConnection.getConnection();
        long id = DBConnection.nextId(c, "customer", "customer_id");
        String sql = "INSERT INTO public.customer (customer_id, customer_name, gender, birthdate, customer_phone) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setString(2, cu.getCustomerName());
            ps.setString(3, cu.getGender());
            ps.setDate(4, Date.valueOf(cu.getBirthdate()));
            ps.setString(5, cu.getCustomerPhone());
            ps.executeUpdate();
        }
        return id;
    }

    public void update(Customer cu) throws SQLException {
        String sql = "UPDATE public.customer SET customer_name=?, gender=?, birthdate=?, customer_phone=? WHERE customer_id=?";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, cu.getCustomerName());
            ps.setString(2, cu.getGender());
            ps.setDate(3, Date.valueOf(cu.getBirthdate()));
            ps.setString(4, cu.getCustomerPhone());
            ps.setLong(5, cu.getCustomerId());
            ps.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement("DELETE FROM public.customer WHERE customer_id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
