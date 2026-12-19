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
        InputStream in = ReportManager.class.getResourceAsStream(jrxmlPath);
        if (in == null) {
            throw new IllegalStateException("Report template not found: " + jrxmlPath);
        }
        JasperReport report = JasperCompileManager.compileReport(in);
        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", title);

        try (Connection conn = DBConnection.getConnection()) {
            JasperPrint print = JasperFillManager.fillReport(report, params, conn);
            JasperViewer.viewReport(print, false);
        }
    }

    public static void exportPdf(String jrxmlPath, String outputFile) throws Exception {
        InputStream in = ReportManager.class.getResourceAsStream(jrxmlPath);
        if (in == null) {
            throw new IllegalStateException("Report template not found: " + jrxmlPath);
        }
        JasperReport report = JasperCompileManager.compileReport(in);
        Map<String, Object> params = new HashMap<>();
        try (Connection conn = DBConnection.getConnection()) {
            JasperPrint print = JasperFillManager.fillReport(report, params, conn);
            JasperExportManager.exportReportToPdfFile(print, outputFile);
        }
    }
}
