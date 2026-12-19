package com.ycinma.report;

import com.ycinma.db.DBConnection;
import com.ycinma.model.PayrollRow;
import java.awt.Desktop;
import java.io.File;
import java.io.InputStream;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

// Compiled JasperReports cache, PDF exporter, and print viewer
public class ReportManager {

    private static final Map<String, JasperReport> CACHE = new ConcurrentHashMap<>();

    private static JasperReport compile(String jrxmlPath) throws Exception {
        JasperReport cached = CACHE.get(jrxmlPath);
        if (cached != null) return cached;
        try (InputStream in = ReportManager.class.getResourceAsStream(jrxmlPath)) {
            if (in == null) {
                throw new IllegalStateException("Report template not found: " + jrxmlPath);
            }
            JasperReport r = JasperCompileManager.compileReport(in);
            CACHE.put(jrxmlPath, r);
            return r;
        }
    }

    public static void openReport(String jrxmlPath, String title) throws Exception {
        openReport(jrxmlPath, title, new HashMap<>());
    }

    public static void openReport(String jrxmlPath, String title, Map<String, Object> params) throws Exception {
        JasperReport report = compile(jrxmlPath);
        params.put("REPORT_TITLE", title);
        Connection conn = DBConnection.getConnection();
        JasperPrint print = JasperFillManager.fillReport(report, params, conn);
        JasperViewer.viewReport(print, false);
    }

    public static void openBeanReport(String jrxmlPath, String title, Collection<?> beans, Map<String, Object> params) throws Exception {
        JasperReport report = compile(jrxmlPath);
        params.put("REPORT_TITLE", title);
        JRBeanCollectionDataSource ds = new JRBeanCollectionDataSource(beans);
        JasperPrint print = JasperFillManager.fillReport(report, params, ds);
        JasperViewer.viewReport(print, false);
    }

    public static void exportBeanPdf(String jrxmlPath, Collection<?> beans, Map<String, Object> params, String outputFile) throws Exception {
        JasperReport report = compile(jrxmlPath);
        JRBeanCollectionDataSource ds = new JRBeanCollectionDataSource(beans);
        JasperPrint print = JasperFillManager.fillReport(report, params, ds);
        JasperExportManager.exportReportToPdfFile(print, outputFile);
    }

    public static void openTicketReceipt(long bookingId) throws Exception {
        Map<String, Object> params = new HashMap<>();
        params.put("BOOKING_ID", bookingId);
        openReport("/reports/ticket_receipt.jrxml", "Cinema Ticket #" + bookingId, params);
    }

    public static void openBookingInvoice(long bookingId) throws Exception {
        Map<String, Object> params = new HashMap<>();
        params.put("BOOKING_ID", bookingId);
        openReport("/reports/booking_invoice.jrxml", "Booking Invoice #" + bookingId, params);
    }

    public static void openPayrollSheet(String month, List<PayrollRow> rows) throws Exception {
        Map<String, Object> params = new HashMap<>();
        params.put("PAY_MONTH", month);
        openBeanReport("/reports/payroll_report.jrxml", "Monthly Payroll - " + month, rows, params);
    }

    public static void openPayslip(String month, PayrollRow row) throws Exception {
        Map<String, Object> params = new HashMap<>();
        params.put("PAY_MONTH", month);
        openBeanReport("/reports/payslip_report.jrxml", "Payslip - " + row.getClerkName(), Collections.singletonList(row), params);
    }

    public static void exportPdf(String jrxmlPath, String outputFile) throws Exception {
        exportPdf(jrxmlPath, new HashMap<>(), outputFile);
    }

    public static void exportPdf(String jrxmlPath, Map<String, Object> params, String outputFile) throws Exception {
        JasperReport report = compile(jrxmlPath);
        Connection conn = DBConnection.getConnection();
        JasperPrint print = JasperFillManager.fillReport(report, params, conn);
        JasperExportManager.exportReportToPdfFile(print, outputFile);
    }

    public static void openFileIfSupported(File f) {
        try {
            if (f != null && f.exists() && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(f);
            }
        } catch (Exception ignored) {
        }
    }

    // Quick verification utility for all .jrxml templates
    public static void main(String[] args) throws Exception {
        String[] templates = {
                "/reports/bookings_report.jrxml",
                "/reports/booking_invoice.jrxml",
                "/reports/movies_report.jrxml",
                "/reports/movie_revenue_report.jrxml",
                "/reports/payroll_report.jrxml",
                "/reports/payslip_report.jrxml",
                "/reports/schedule_report.jrxml",
                "/reports/snacks_report.jrxml",
                "/reports/ticket_receipt.jrxml"
        };
        for (String t : templates) {
            compile(t);
            System.out.println("Compiled OK: " + t);
        }
        System.out.println("DB Connected: " + DBConnection.testConnection());
    }
}
