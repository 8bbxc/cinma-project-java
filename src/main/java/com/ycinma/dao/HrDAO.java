package com.ycinma.dao;

import com.ycinma.db.DBConnection;
import com.ycinma.model.Clerk;
import com.ycinma.model.PayrollRow;
import com.ycinma.model.WorkShift;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Shifts and payroll (tables work_shift + payroll)
public class HrDAO {

    public List<WorkShift> getShifts() throws SQLException {
        List<WorkShift> list = new ArrayList<>();
        String sql = "SELECT w.*, c.clerk_name FROM public.work_shift w "
                + "JOIN public.clerk c ON c.clerk_id = w.clerk_id "
                + "ORDER BY w.work_date DESC, w.start_time";
        Connection c = DBConnection.getConnection();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new WorkShift(
                        rs.getLong("shift_id"),
                        rs.getLong("clerk_id"),
                        rs.getString("clerk_name"),
                        rs.getDate("work_date").toLocalDate(),
                        rs.getTime("start_time").toLocalTime(),
                        rs.getTime("end_time").toLocalTime(),
                        rs.getString("status")));
            }
        }
        return list;
    }

    public void addShift(long clerkId, LocalDate day, LocalTime start, LocalTime end) throws SQLException {
        Connection c = DBConnection.getConnection();
        String sql = "INSERT INTO public.work_shift (shift_id, clerk_id, work_date, start_time, end_time, status) VALUES (?, ?, ?, ?, ?, 'Scheduled')";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, DBConnection.nextId(c, "work_shift", "shift_id"));
            ps.setLong(2, clerkId);
            ps.setDate(3, Date.valueOf(day));
            ps.setTime(4, Time.valueOf(start));
            ps.setTime(5, Time.valueOf(end));
            ps.executeUpdate();
        }
    }

    // 8h shift for every clerk for the next 7 days (skips days already planned)
    public int planWeek(List<Clerk> clerks, LocalDate from) throws SQLException {
        Connection c = DBConnection.getConnection();
        c.setAutoCommit(false);
        int added = 0;
        try {
            long id = DBConnection.nextId(c, "work_shift", "shift_id");
            String check = "SELECT 1 FROM public.work_shift WHERE clerk_id = ? AND work_date = ?";
            String ins = "INSERT INTO public.work_shift (shift_id, clerk_id, work_date, start_time, end_time, status) VALUES (?, ?, ?, ?, ?, 'Scheduled')";
            try (PreparedStatement chk = c.prepareStatement(check);
                 PreparedStatement ps = c.prepareStatement(ins)) {
                for (int d = 0; d < 7; d++) {
                    LocalDate day = from.plusDays(d);
                    for (Clerk k : clerks) {
                        chk.setLong(1, k.getClerkId());
                        chk.setDate(2, Date.valueOf(day));
                        try (ResultSet rs = chk.executeQuery()) {
                            if (rs.next()) continue;
                        }
                        LocalTime start = k.getShift() == null ? LocalTime.of(8, 0) : k.getShift().withSecond(0);
                        ps.setLong(1, id++);
                        ps.setLong(2, k.getClerkId());
                        ps.setDate(3, Date.valueOf(day));
                        ps.setTime(4, Time.valueOf(start));
                        ps.setTime(5, Time.valueOf(start.plusHours(8)));
                        ps.addBatch();
                        added++;
                    }
                }
                ps.executeBatch();
            }
            c.commit();
        } catch (SQLException ex) {
            c.rollback();
            throw ex;
        } finally {
            c.setAutoCommit(true);
        }
        return added;
    }

    public void setStatus(long shiftId, String status) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "UPDATE public.work_shift SET status = ? WHERE shift_id = ?")) {
            ps.setString(1, status);
            ps.setLong(2, shiftId);
            ps.executeUpdate();
        }
    }

    public void deleteShift(long shiftId) throws SQLException {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "DELETE FROM public.work_shift WHERE shift_id = ?")) {
            ps.setLong(1, shiftId);
            ps.executeUpdate();
        }
    }

    // Hours come from 'Done' shifts of the month, saved payroll overrides them
    public List<PayrollRow> getPayroll(String month) throws SQLException {
        List<PayrollRow> list = new ArrayList<>();
        String sql = "SELECT c.clerk_id, c.clerk_name, COALESCE(c.clerk_role, 'Clerk') AS role, COALESCE(c.hourly_rate, 0) AS rate, "
                + "COALESCE((SELECT SUM(EXTRACT(EPOCH FROM CASE WHEN w.end_time > w.start_time THEN w.end_time - w.start_time "
                + "  ELSE w.end_time - w.start_time + INTERVAL '24 hours' END) / 3600) "
                + "  FROM public.work_shift w WHERE w.clerk_id = c.clerk_id AND w.status = 'Done' "
                + "  AND to_char(w.work_date, 'YYYY-MM') = ?), 0) AS hours, "
                + "p.payroll_id, p.total_hours, p.hourly_rate AS p_rate, p.bonus, p.deduction, p.paid_on "
                + "FROM public.clerk c LEFT JOIN public.payroll p ON p.clerk_id = c.clerk_id AND p.pay_month = ? "
                + "ORDER BY c.clerk_id";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, month);
            ps.setString(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean saved = rs.getObject("payroll_id") != null;
                    Date paid = rs.getDate("paid_on");
                    list.add(new PayrollRow(
                            rs.getLong("clerk_id"),
                            rs.getString("clerk_name"),
                            rs.getString("role"),
                            saved ? rs.getDouble("p_rate") : rs.getDouble("rate"),
                            saved ? rs.getDouble("total_hours") : rs.getDouble("hours"),
                            saved ? rs.getDouble("bonus") : 0,
                            saved ? rs.getDouble("deduction") : 0,
                            paid != null ? paid.toLocalDate() : null));
                }
            }
        }
        return list;
    }

    public void savePayroll(PayrollRow r, String month) throws SQLException {
        Connection c = DBConnection.getConnection();
        String sql = "INSERT INTO public.payroll (payroll_id, clerk_id, pay_month, total_hours, hourly_rate, bonus, deduction, paid_on) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (clerk_id, pay_month) DO UPDATE SET "
                + "total_hours = EXCLUDED.total_hours, hourly_rate = EXCLUDED.hourly_rate, bonus = EXCLUDED.bonus, "
                + "deduction = EXCLUDED.deduction, paid_on = EXCLUDED.paid_on";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, DBConnection.nextId(c, "payroll", "payroll_id"));
            ps.setLong(2, r.getClerkId());
            ps.setString(3, month);
            ps.setDouble(4, r.getHours());
            ps.setDouble(5, r.getRate());
            ps.setDouble(6, r.getBonus());
            ps.setDouble(7, r.getDeduction());
            if (r.getPaidOn() != null) ps.setDate(8, Date.valueOf(r.getPaidOn()));
            else ps.setNull(8, Types.DATE);
            ps.executeUpdate();
        }
    }
}
