package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.BookingRow;
import com.ycinma.model.PayrollRow;
import com.ycinma.report.ReportManager;
import java.io.File;
import java.time.YearMonth;
import java.util.*;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

// Official JasperReports & PDF Print Center (Sales, Operations, Tickets/Invoices, HR Payroll)
public class ReportsView {

    public static Node build(AppContext ctx) {
        VBox wrap = new VBox(14);
        wrap.setPadding(new Insets(18));

        // Top batch export banner
        Button btnExportAll = new Button("Export All PDFs to Folder...");
        UiTheme.stylePrimary(btnExportAll);
        btnExportAll.setOnAction(e -> {
            DirectoryChooser dc = new DirectoryChooser();
            dc.setTitle("Choose Destination Folder for All Reports");
            File dir = dc.showDialog(ctx.stage);
            if (dir == null) return;
            ctx.toast("Generating complete PDF suite...");
            String month = YearMonth.now().toString();
            ctx.runBg(() -> {
                try {
                    ReportManager.exportPdf("/reports/bookings_report.jrxml", new File(dir, "1_bookings_revenue.pdf").getAbsolutePath());
                    ReportManager.exportPdf("/reports/movie_revenue_report.jrxml", new File(dir, "2_movie_box_office.pdf").getAbsolutePath());
                    ReportManager.exportPdf("/reports/snacks_report.jrxml", new File(dir, "3_concession_sales.pdf").getAbsolutePath());
                    ReportManager.exportPdf("/reports/schedule_report.jrxml", new File(dir, "4_daily_schedule.pdf").getAbsolutePath());
                    ReportManager.exportPdf("/reports/movies_report.jrxml", new File(dir, "5_movies_catalog.pdf").getAbsolutePath());
                    List<PayrollRow> pay = ctx.loadPayrollRowsSync(month);
                    Map<String, Object> pm = new HashMap<>();
                    pm.put("PAY_MONTH", month);
                    ReportManager.exportBeanPdf("/reports/payroll_report.jrxml", pay, pm, new File(dir, "6_monthly_payroll_" + month + ".pdf").getAbsolutePath());
                    ctx.toast("Exported 6 official PDF reports to " + dir.getName());
                    ReportManager.openFileIfSupported(dir);
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox hdr = new HBox(12,
                new VBox(2, UiTheme.sectionTitle("JasperReports Print & PDF Export Center"),
                        UiTheme.muted("Compiled templates cache enabled for fast preview, direct printing, and PDF archiving.")),
                sp, btnExportAll);
        hdr.setAlignment(Pos.CENTER_LEFT);

        // Group 1: Box Office Ticket & Detailed Invoice (by Booking)
        ComboBox<BookingRow> cbBooking = UiTheme.combo(340);
        cbBooking.setItems(FXCollections.observableArrayList(ctx.bookings));
        cbBooking.setConverter(new StringConverter<>() {
            @Override public String toString(BookingRow b) {
                return b == null ? "" : "Booking #" + b.getBookingId() + " - " + b.getCustomerName()
                        + " | " + b.getMovieTitle() + " (" + UiTheme.money(b.getTotalPrice()) + ")";
            }
            @Override public BookingRow fromString(String s) { return null; }
        });
        if (!ctx.bookings.isEmpty()) cbBooking.setValue(ctx.bookings.get(0));

        Button btnPrintTicket = new Button("Preview Ticket Stub");
        UiTheme.stylePrimary(btnPrintTicket);
        btnPrintTicket.setOnAction(e -> {
            BookingRow b = cbBooking.getValue();
            if (b == null) return;
            ctx.runBg(() -> {
                try { ReportManager.openTicketReceipt(b.getBookingId()); }
                catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
            });
        });

        Button btnPrintInv = new Button("Preview Full Invoice");
        UiTheme.styleSecondary(btnPrintInv);
        btnPrintInv.setOnAction(e -> {
            BookingRow b = cbBooking.getValue();
            if (b == null) return;
            ctx.runBg(() -> {
                try { ReportManager.openBookingInvoice(b.getBookingId()); }
                catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
            });
        });

        VBox ticketCard = UiTheme.card(
                UiTheme.sectionTitle("1. Customer Tickets & Detailed Invoices"),
                new HBox(10, UiTheme.muted("Booking:"), cbBooking, btnPrintTicket, btnPrintInv)
        );

        // Group 2: Financial & Operational SQL Reports
        VBox sqlGroup = new VBox(10,
                UiTheme.sectionTitle("2. Financial, Box Office & Concession Reports"),
                sqlReportRow(ctx, "Bookings & Grand Revenue Report",
                        "All customer bookings, ticket references, timestamps, and total box-office revenue.",
                        "/reports/bookings_report.jrxml", "bookings_report.pdf"),
                sqlReportRow(ctx, "Revenue by Movie Breakdown",
                        "Tickets sold and ticket revenue aggregated per movie in descending order.",
                        "/reports/movie_revenue_report.jrxml", "movie_revenue_report.pdf"),
                sqlReportRow(ctx, "Concession & Snacks Sales Report",
                        "Menu items, unit pricing, actual units sold, and total concession revenue.",
                        "/reports/snacks_report.jrxml", "snacks_report.pdf"),
                sqlReportRow(ctx, "Daily Screenings & Hall Schedule",
                        "Chronological showtime schedule with hall numbers, formats, and ticket pricing.",
                        "/reports/schedule_report.jrxml", "schedule_report.pdf"),
                sqlReportRow(ctx, "Movies Catalog & Audience Ratings",
                        "Complete film catalog with directors, release years, categories, and average rating.",
                        "/reports/movies_report.jrxml", "movies_report.pdf")
        );

        // Group 3: HR & Monthly Payroll Reports
        ComboBox<String> cbMonth = UiTheme.combo(130);
        YearMonth ym = YearMonth.now();
        cbMonth.setItems(FXCollections.observableArrayList(ym.toString(), ym.minusMonths(1).toString()));
        cbMonth.setValue(ym.toString());

        Button btnPayrollPreview = new Button("Preview Payroll Sheet");
        UiTheme.stylePrimary(btnPayrollPreview);
        btnPayrollPreview.setOnAction(e -> {
            String m = cbMonth.getValue();
            ctx.runBg(() -> {
                try {
                    List<PayrollRow> rows = ctx.loadPayrollRowsSync(m);
                    ReportManager.openPayrollSheet(m, rows);
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnPayrollSave = new Button("Save Payroll PDF...");
        UiTheme.styleSecondary(btnPayrollSave);
        btnPayrollSave.setOnAction(e -> {
            String m = cbMonth.getValue();
            File f = choosePdf(ctx, "payroll_" + m + ".pdf");
            if (f == null) return;
            ctx.runBg(() -> {
                try {
                    List<PayrollRow> rows = ctx.loadPayrollRowsSync(m);
                    Map<String, Object> pm = new HashMap<>();
                    pm.put("PAY_MONTH", m);
                    ReportManager.exportBeanPdf("/reports/payroll_report.jrxml", rows, pm, f.getAbsolutePath());
                    ctx.toast("Saved " + f.getName());
                    ReportManager.openFileIfSupported(f);
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        VBox hrCard = UiTheme.card(
                UiTheme.sectionTitle("3. Staff & Monthly Payroll Reports"),
                new HBox(10, UiTheme.muted("Payroll Month:"), cbMonth, btnPayrollPreview, btnPayrollSave)
        );

        wrap.getChildren().addAll(UiTheme.card(hdr), ticketCard, UiTheme.card(sqlGroup), hrCard);
        return UiTheme.scroll(wrap);
    }

    private static HBox sqlReportRow(AppContext ctx, String title, String desc, String jrxml, String defaultName) {
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + UiTheme.textMain() + ";");
        VBox info = new VBox(2, t, UiTheme.muted(desc));

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button btnPrev = new Button("Preview & Print");
        UiTheme.stylePrimary(btnPrev);
        btnPrev.setOnAction(e -> {
            ctx.toast("Opening " + title + "...");
            ctx.runBg(() -> {
                try { ReportManager.openReport(jrxml, title); }
                catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
            });
        });

        Button btnSave = new Button("Save PDF...");
        UiTheme.styleSecondary(btnSave);
        btnSave.setOnAction(e -> {
            File file = choosePdf(ctx, defaultName);
            if (file == null) return;
            ctx.runBg(() -> {
                try {
                    ReportManager.exportPdf(jrxml, file.getAbsolutePath());
                    ctx.toast("Saved: " + file.getName());
                    ReportManager.openFileIfSupported(file);
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        HBox row = new HBox(10, info, sp, btnPrev, btnSave);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 10, 8, 10));
        row.setStyle("-fx-background-color: " + UiTheme.bgSubtle() + "; -fx-background-radius: 8;");
        return row;
    }

    private static File choosePdf(AppContext ctx, String defaultName) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save PDF Report");
        fc.setInitialFileName(defaultName);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        return fc.showSaveDialog(ctx.stage);
    }
}
