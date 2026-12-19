package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.Movie;
import com.ycinma.model.Screening;
import com.ycinma.report.ReportManager;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

// Smart Screening Scheduler (auto end-time, hall conflict check, hall seat generator)
public class ScreeningsView {

    public static Node build(AppContext ctx) {
        VBox root = new VBox(12);
        root.setPadding(new Insets(16));

        TableView<Screening> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                UiTheme.col("ID", "screeningId", 50),
                UiTheme.col("Movie Title", "movieTitle", 200),
                UiTheme.col("Hall", "hallName", 75),
                UiTheme.col("Format", "screeningType", 85),
                UiTheme.col("Res (p)", "screeningResolution", 70),
                UiTheme.moneyCol("Ticket", "ticketPrice", 75),
                UiTheme.col("Start", "startTime", 75),
                UiTheme.col("End", "endTime", 75),
                UiTheme.col("Sold / Cap", "occupancy", 85),
                UiTheme.col("Status", "status", 95)
        );
        table.setItems(FXCollections.observableArrayList(ctx.screenings));

        // Filter bar
        TextField tfSearch = UiTheme.field("Search movie or format...", 200);
        ComboBox<String> cbHallFilter = UiTheme.combo(125);
        List<String> hallOpts = new ArrayList<>();
        hallOpts.add("All Halls");
        ctx.halls.forEach(h -> hallOpts.add("Hall " + h));
        cbHallFilter.setItems(FXCollections.observableArrayList(hallOpts));
        cbHallFilter.setValue("All Halls");

        Runnable applyFilter = () -> {
            String q = tfSearch.getText() == null ? "" : tfSearch.getText().trim().toLowerCase();
            String hf = cbHallFilter.getValue();
            List<Screening> out = ctx.screenings.stream().filter(s -> {
                if (hf != null && !"All Halls".equals(hf) && !s.getHallName().equals(hf)) return false;
                if (q.isEmpty()) return true;
                return s.getMovieTitle().toLowerCase().contains(q)
                        || (s.getScreeningType() != null && s.getScreeningType().toLowerCase().contains(q));
            }).collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(out));
        };
        tfSearch.setOnKeyReleased(e -> applyFilter.run());
        cbHallFilter.setOnAction(e -> applyFilter.run());

        Button btnSell = new Button("Sell Tickets for Selected");
        UiTheme.stylePrimary(btnSell);
        btnSell.setOnAction(e -> {
            Screening sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a screening row first."); return; }
            ctx.openBoxOfficeFor(sel);
        });

        Button btnGenSeats = new Button("Populate Hall Seats (40)");
        UiTheme.styleLight(btnGenSeats);
        Tooltip.install(btnGenSeats, new Tooltip("Generates 40 standard/premium/VIP seats in public.seat for the selected hall"));
        btnGenSeats.setOnAction(e -> {
            Screening sel = table.getSelectionModel().getSelectedItem();
            long hid = sel != null ? sel.getHallId() : (ctx.halls.isEmpty() ? 100 : ctx.halls.get(0));
            ctx.runBg(() -> {
                try {
                    int added = ctx.seatDAO.generateHallLayout(hid);
                    ctx.seatsByHall = ctx.seatDAO.getAllByHall();
                    ctx.toast("Hall " + hid + ": added " + added + " seat records in public.seat");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnPdf = new Button("Schedule PDF");
        UiTheme.styleLight(btnPdf);
        btnPdf.setOnAction(e -> ctx.runBg(() -> {
            try { ReportManager.openReport("/reports/schedule_report.jrxml", "Daily Screenings Schedule"); }
            catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
        }));

        // Smart Scheduler Form Card
        ComboBox<Movie> cbMovie = UiTheme.combo(210);
        cbMovie.setPromptText("Select Movie");
        cbMovie.setItems(FXCollections.observableArrayList(ctx.movies));
        if (ctx.targetMovie != null) {
            cbMovie.setValue(ctx.targetMovie);
            ctx.targetMovie = null;
        } else if (!ctx.movies.isEmpty()) {
            cbMovie.setValue(ctx.movies.get(0));
        }

        ComboBox<Long> cbHall = UiTheme.combo(120);
        cbHall.setItems(FXCollections.observableArrayList(ctx.halls));
        cbHall.setConverter(new StringConverter<>() {
            @Override public String toString(Long h) { return h == null ? "" : "Hall " + h; }
            @Override public Long fromString(String s) { return null; }
        });
        if (!ctx.halls.isEmpty()) cbHall.setValue(ctx.halls.get(0));

        ComboBox<String> cbFormat = UiTheme.combo(115);
        cbFormat.setItems(FXCollections.observableArrayList("2D", "3D", "IMAX 2D", "IMAX 3D", "4DX"));
        cbFormat.setValue("IMAX 3D");

        TextField tfPrice = UiTheme.field("Price ($)", 90);
        tfPrice.setText("14.99");
        TextField tfRes = UiTheme.field("Res (4096)", 85);
        tfRes.setText("4096");
        TextField tfStart = UiTheme.field("Start 18:00", 90);
        tfStart.setText("18:00");
        TextField tfEnd = UiTheme.field("End (Auto)", 90);

        // Auto end-time calculator (movie duration + 15 min cleanup)
        Runnable calcEndTime = () -> {
            try {
                LocalTime st = LocalTime.parse(tfStart.getText().trim());
                Movie m = cbMovie.getValue();
                int mins = m != null && m.getDuration() > 0 ? (int) m.getDuration() + 15 : 135;
                tfEnd.setText(st.plusMinutes(mins).withSecond(0).toString());
            } catch (Exception ignored) {}
        };
        calcEndTime.run();

        cbMovie.setOnAction(e -> calcEndTime.run());
        tfStart.setOnKeyReleased(e -> calcEndTime.run());

        cbFormat.setOnAction(e -> {
            String f = cbFormat.getValue();
            if ("2D".equals(f)) { tfPrice.setText("9.99"); tfRes.setText("1080"); }
            else if ("3D".equals(f)) { tfPrice.setText("12.99"); tfRes.setText("2048"); }
            else if ("IMAX 2D".equals(f)) { tfPrice.setText("16.99"); tfRes.setText("4096"); }
            else if ("IMAX 3D".equals(f)) { tfPrice.setText("19.99"); tfRes.setText("4096"); }
            else if ("4DX".equals(f)) { tfPrice.setText("21.99"); tfRes.setText("2048"); }
        });

        // Quick preset time buttons
        HBox presets = new HBox(6, UiTheme.muted("Quick Start:"));
        presets.setAlignment(Pos.CENTER_LEFT);
        for (String t : new String[]{"14:00", "16:30", "19:00", "21:30"}) {
            Button b = new Button(t);
            UiTheme.styleLight(b);
            b.setOnAction(e -> { tfStart.setText(t); calcEndTime.run(); });
            presets.getChildren().add(b);
        }

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel == null) return;
            ctx.movies.stream().filter(m -> m.getMovieId() == sel.getMovieId()).findFirst().ifPresent(cbMovie::setValue);
            cbHall.setValue(sel.getHallId());
            if (sel.getScreeningType() != null) cbFormat.setValue(sel.getScreeningType());
            tfPrice.setText(String.valueOf(sel.getTicketPrice()));
            tfRes.setText(String.valueOf(sel.getScreeningResolution()));
            if (sel.getStartTime() != null) tfStart.setText(sel.getStartTime().toString());
            if (sel.getEndTime() != null) tfEnd.setText(sel.getEndTime().toString());
        });

        Button btnAdd = new Button("Add Show");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> saveScreening(ctx, null, cbMovie.getValue(), cbHall.getValue(),
                cbFormat.getValue(), tfPrice.getText(), tfRes.getText(), tfStart.getText(), tfEnd.getText(), applyFilter));

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Screening sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a screening row to update."); return; }
            saveScreening(ctx, sel.getScreeningId(), cbMovie.getValue(), cbHall.getValue(),
                    cbFormat.getValue(), tfPrice.getText(), tfRes.getText(), tfStart.getText(), tfEnd.getText(), applyFilter);
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Screening sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (sel.getSold() > 0) {
                ctx.toastError("Cannot delete a screening with " + sel.getSold() + " active sold tickets.");
                return;
            }
            ctx.runBg(() -> {
                try {
                    ctx.screeningDAO.delete(sel.getScreeningId());
                    ctx.screenings = ctx.screeningDAO.getAll();
                    Platform.runLater(applyFilter);
                    ctx.toast("Screening removed.");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox topBar = new HBox(8, tfSearch, cbHallFilter, sp, btnGenSeats, btnPdf, btnSell);
        topBar.setAlignment(Pos.CENTER_LEFT);

        HBox formRow = new HBox(8, cbMovie, cbHall, cbFormat, tfPrice, tfRes, tfStart, tfEnd, btnAdd, btnUpdate, btnDel);
        formRow.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(
                UiTheme.card(topBar),
                UiTheme.card(new HBox(16, UiTheme.sectionTitle("Schedule New / Edit Showtime (Auto End-Time & Conflict Check)"), presets), formRow),
                table);
        return root;
    }

    private static void saveScreening(AppContext ctx, Long editId, Movie mv, Long hallId, String fmt,
                                      String priceTxt, String resTxt, String startTxt, String endTxt, Runnable onRefresh) {
        if (mv == null || hallId == null) {
            ctx.toastError("Select a movie and hall.");
            return;
        }
        try {
            double price = Double.parseDouble(priceTxt.trim());
            if (price <= 0) { ctx.toastError("Ticket price must be positive."); return; }
            long res = Long.parseLong(resTxt.trim());
            LocalTime st = LocalTime.parse(startTxt.trim());
            LocalTime en = LocalTime.parse(endTxt.trim());

            // Hall overlap conflict check (for normal same-day shows)
            if (en.isAfter(st)) {
                for (Screening ex : ctx.screenings) {
                    if (editId != null && ex.getScreeningId() == editId) continue;
                    if (ex.getHallId() != hallId || ex.getStartTime() == null || ex.getEndTime() == null) continue;
                    if (ex.getEndTime().isAfter(ex.getStartTime())) {
                        boolean overlap = st.isBefore(ex.getEndTime()) && en.isAfter(ex.getStartTime());
                        if (overlap) {
                            ctx.toastError("Hall " + hallId + " conflict with '" + ex.getMovieTitle()
                                    + "' (" + ex.getStartTime() + "-" + ex.getEndTime() + ")");
                            return;
                        }
                    }
                }
            }

            ctx.runBg(() -> {
                try {
                    if (editId == null) ctx.screeningDAO.insert(mv.getMovieId(), hallId, price, fmt, res, st, en);
                    else ctx.screeningDAO.update(editId, mv.getMovieId(), hallId, price, fmt, res, st, en);
                    ctx.screenings = ctx.screeningDAO.getAll();
                    Platform.runLater(onRefresh);
                    ctx.toast(editId == null ? "Showtime scheduled!" : "Showtime updated!");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        } catch (Exception ex) {
            ctx.toastError("Check Price and HH:MM time format (e.g. 18:00).");
        }
    }
}
