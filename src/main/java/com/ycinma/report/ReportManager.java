package com.ycinma.report;

import com.ycinma.db.DBConnection;
import java.io.InputStream;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.view.JasperViewer;

// JasperReports PDF exporter and viewer with compiled template cache
public class ReportManager {

    private static final Map<String, JasperReport> CACHE = new ConcurrentHashMap<>();

    private static JasperReport compile(String jrxmlPath) throws Exception {
        JasperReport cached = CACHE.get(jrxmlPath);
        if (cached != null) return cached;
        try (InputStream in = ReportManager.class.getResourceAsStream(jrxmlPath)) {
            if (in == null) {
                throw new IllegalStateException("Report template not found: " + jrxmlPath);
            }
            JasperReport report = JasperCompileManager.compileReport(in);
            CACHE.put(jrxmlPath, report);
            return report;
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

    public static void exportPdf(String jrxmlPath, String outputFile) throws Exception {
        exportPdf(jrxmlPath, new HashMap<>(), outputFile);
    }

    public static void exportPdf(String jrxmlPath, Map<String, Object> params, String outputFile) throws Exception {
        JasperReport report = compile(jrxmlPath);
        Connection conn = DBConnection.getConnection();
        JasperPrint print = JasperFillManager.fillReport(report, params, conn);
        JasperExportManager.exportReportToPdfFile(print, outputFile);
    }

    // Export all sample PDFs for offline backup
    public static void main(String[] args) throws Exception {
        java.io.File outDir = new java.io.File("docs/sample_reports");
        outDir.mkdirs();
        exportPdf("/reports/bookings_report.jrxml", "docs/sample_reports/bookings_report.pdf");
        exportPdf("/reports/movie_revenue_report.jrxml", "docs/sample_reports/movie_revenue_report.pdf");
        exportPdf("/reports/schedule_report.jrxml", "docs/sample_reports/schedule_report.pdf");
        exportPdf("/reports/movies_report.jrxml", "docs/sample_reports/movies_report.pdf");
        exportPdf("/reports/snacks_report.jrxml", "docs/sample_reports/snacks_report.pdf");
        Map<String, Object> pm = new HashMap<>();
        pm.put("BOOKING_ID", 1L);
        exportPdf("/reports/ticket_receipt.jrxml", pm, "docs/sample_reports/sample_ticket.pdf");
        exportPdf("/reports/booking_invoice.jrxml", pm, "docs/sample_reports/sample_invoice.pdf");
        System.out.println("Exported all 7 sample PDFs to docs/sample_reports/");
    }
}
