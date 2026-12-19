package com.ycinma.report;

import com.ycinma.db.DBConnection;
import java.io.InputStream;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.view.JasperViewer;

// JasperReports PDF exporter and viewer
public class ReportManager {

    public static void openReport(String jrxmlPath, String title) throws Exception {
        openReport(jrxmlPath, title, new HashMap<>());
    }

    public static void openReport(String jrxmlPath, String title, Map<String, Object> params) throws Exception {
        InputStream in = ReportManager.class.getResourceAsStream(jrxmlPath);
        if (in == null) {
            throw new IllegalStateException("Report template not found: " + jrxmlPath);
        }
        JasperReport report = JasperCompileManager.compileReport(in);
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

    public static void exportPdf(String jrxmlPath, String outputFile) throws Exception {
        InputStream in = ReportManager.class.getResourceAsStream(jrxmlPath);
        if (in == null) {
            throw new IllegalStateException("Report template not found: " + jrxmlPath);
        }
        JasperReport report = JasperCompileManager.compileReport(in);
        Connection conn = DBConnection.getConnection();
        JasperPrint print = JasperFillManager.fillReport(report, new HashMap<>(), conn);
        JasperExportManager.exportReportToPdfFile(print, outputFile);
    }
}
