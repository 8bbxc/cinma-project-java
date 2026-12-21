package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Clerk;
import java.io.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

// Clerk queries (supports optional DB salary column with local fallback file)
public class ClerkDAO {

    private static final String SALARY_FILE = "clerk_salaries.properties";
    private Boolean hasSalaryColumn = null;

    private boolean dbHasSalaryColumn(Connection c) {
        if (hasSalaryColumn != null) return hasSalaryColumn;
        try (ResultSet rs = c.getMetaData().getColumns(null, "public", "clerk", "salary")) {
            hasSalaryColumn = rs.next();
        } catch (SQLException e) {
            hasSalaryColumn = false;
        }
        return hasSalaryColumn;
    }

    private Properties loadLocalSalaries() {
        Properties props = new Properties();
        File f = new File(SALARY_FILE);
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                props.load(fis);
            } catch (IOException ignored) {}
        }
        return props;
    }

    private void saveLocalSalary(long clerkId, Double salary) {
        if (salary == null || salary < 0) return;
        Properties props = loadLocalSalaries();
        props.setProperty(String.valueOf(clerkId), String.valueOf(salary));
        try (FileOutputStream fos = new FileOutputStream(SALARY_FILE)) {
            props.store(fos, "YCinema Clerk Salaries");
        } catch (IOException ignored) {}
    }

    private void removeLocalSalary(long clerkId) {
        Properties props = loadLocalSalaries();
        if (props.remove(String.valueOf(clerkId)) != null) {
            try (FileOutputStream fos = new FileOutputStream(SALARY_FILE)) {
                props.store(fos, "YCinema Clerk Salaries");
            } catch (IOException ignored) {}
        }
    }

    public List<Clerk> getAll() throws SQLException {
        List<Clerk> list = new ArrayList<>();
        String sql = "SELECT * FROM public.clerk ORDER BY clerk_id";
        Connection c = DBConnection.getConnection();
        boolean useDbSal = dbHasSalaryColumn(c);
        Properties localSal = useDbSal ? null : loadLocalSalaries();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                long cid = rs.getLong("clerk_id");
                Date bd = rs.getDate("clerk_birth_date");
                Time sh = rs.getTime("shift");
                String nm = rs.getString("clerk_name");
                String gn = rs.getString("clerk_gender");
                String ad = rs.getString("clerk_address");
                Double sal = null;
                if (useDbSal) {
                    double v = rs.getDouble("salary");
                    if (!rs.wasNull() && v >= 0) sal = v;
                } else if (localSal != null && localSal.containsKey(String.valueOf(cid))) {
                    try {
                        sal = Double.parseDouble(localSal.getProperty(String.valueOf(cid)));
                    } catch (NumberFormatException ignored) {}
                }
                list.add(new Clerk(
                        cid,
                        nm == null ? "" : nm.trim(),
                        gn == null ? "" : gn.trim(),
                        ad == null ? "" : ad.trim(),
                        bd != null ? bd.toLocalDate() : null,
                        sh != null ? sh.toLocalTime() : null,
                        sal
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
        Connection c = DBConnection.getConnection();
        boolean useDbSal = dbHasSalaryColumn(c);
        String sql = useDbSal
                ? "INSERT INTO public.clerk (clerk_id, clerk_name, clerk_gender, clerk_address, clerk_birth_date, shift, salary) VALUES (?, ?, ?, ?, ?, ?, ?)"
                : "INSERT INTO public.clerk (clerk_id, clerk_name, clerk_gender, clerk_address, clerk_birth_date, shift) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setString(2, ck.getClerkName());
            ps.setString(3, ck.getClerkGender());
            ps.setString(4, ck.getClerkAddress());
            ps.setDate(5, Date.valueOf(ck.getClerkBirthDate()));
            ps.setTime(6, Time.valueOf(ck.getShift()));
            if (useDbSal) ps.setDouble(7, ck.getMonthlySalary());
            ps.executeUpdate();
        }
        if (!useDbSal) saveLocalSalary(id, ck.getSalary());
    }

    public void update(Clerk ck) throws SQLException {
        Connection c = DBConnection.getConnection();
        boolean useDbSal = dbHasSalaryColumn(c);
        String sql = useDbSal
                ? "UPDATE public.clerk SET clerk_name=?, clerk_gender=?, clerk_address=?, clerk_birth_date=?, shift=?, salary=? WHERE clerk_id=?"
                : "UPDATE public.clerk SET clerk_name=?, clerk_gender=?, clerk_address=?, clerk_birth_date=?, shift=? WHERE clerk_id=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ck.getClerkName());
            ps.setString(2, ck.getClerkGender());
            ps.setString(3, ck.getClerkAddress());
            ps.setDate(4, Date.valueOf(ck.getClerkBirthDate()));
            ps.setTime(5, Time.valueOf(ck.getShift()));
            if (useDbSal) {
                ps.setDouble(6, ck.getMonthlySalary());
                ps.setLong(7, ck.getClerkId());
            } else {
                ps.setLong(6, ck.getClerkId());
            }
            ps.executeUpdate();
        }
        if (!useDbSal) saveLocalSalary(ck.getClerkId(), ck.getSalary());
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM public.clerk WHERE clerk_id = ?";
        Connection c = DBConnection.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
        removeLocalSalary(id);
    }
}
