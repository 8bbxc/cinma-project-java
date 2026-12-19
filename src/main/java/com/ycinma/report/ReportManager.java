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
        JasperReport report = compile(jrxmlPath);
        Connection conn = DBConnection.getConnection();
        JasperPrint print = JasperFillManager.fillReport(report, new HashMap<>(), conn);
        JasperExportManager.exportReportToPdfFile(print, outputFile);
    }
}
