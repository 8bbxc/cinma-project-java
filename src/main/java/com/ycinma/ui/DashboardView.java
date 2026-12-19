package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.*;
import com.ycinma.report.ReportManager;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

// Cinema center executive dashboard
public class DashboardView {

    public static Node build(AppContext ctx) {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18));

        // Hero banner
        try {
            ImageView banner = new ImageView(new Image(DashboardView.class.getResourceAsStream("/images/cinema_banner.png")));
            banner.setFitWidth(980);
            banner.setPreserveRatio(true);
            box.getChildren().add(banner);
        } catch (Exception ignored) {}

        // Period filter + Quick actions bar
        HBox topActions = new HBox(10);
        topActions.setAlignment(Pos.CENTER_LEFT);

        ToggleGroup periodGrp = new ToggleGroup();
        ToggleButton tbAll = pill("All Time", periodGrp, true);
        ToggleButton tbMonth = pill("This Month", periodGrp, false);
        ToggleButton tbToday = pill("Today", periodGrp, false);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button btnPos = new Button("+ Box Office POS");
        UiTheme.stylePrimary(btnPos);
        btnPos.setOnAction(e -> ctx.navigate("boxoffice"));

        Button btnNewMovie = new Button("+ Add Movie");
        UiTheme.styleSecondary(btnNewMovie);
        btnNewMovie.setOnAction(e -> ctx.navigate("movies"));

        Button btnSchedule = new Button("+ Schedule Show");
        UiTheme.styleLight(btnSchedule);
        btnSchedule.setOnAction(e -> ctx.navigate("screenings"));

        Button btnPdf = new Button("Revenue PDF");
        UiTheme.styleLight(btnPdf);
        btnPdf.setOnAction(e -> ctx.runBg(() -> {
            try {
                ReportManager.openReport("/reports/bookings_report.jrxml", "Bookings & Revenue");
            } catch (Exception ex) {
                ctx.toastError(AppContext.friendlyError(ex));
            }
        }));

        topActions.getChildren().addAll(UiTheme.muted("Period:"), tbAll, tbMonth, tbToday, sp, btnPos, btnNewMovie, btnSchedule, btnPdf);

        // KPI row container (rebuilt on period toggle)
        HBox kpiRow = new HBox(12);

        Runnable refreshKpis = () -> {
            UiTheme.stylePill(tbAll, tbAll.isSelected());
            UiTheme.stylePill(tbMonth, tbMonth.isSelected());
            UiTheme.stylePill(tbToday, tbToday.isSelected());

            LocalDate today = LocalDate.now();
            YearMonth ym = YearMonth.now();
            List<BookingRow> filtered = ctx.bookings.stream().filter(b -> {
                if (!b.isActive()) return false;
                if (tbToday.isSelected()) return b.getTime() != null && b.getTime().toLocalDate().equals(today);
                if (tbMonth.isSelected()) return b.getTime() != null && YearMonth.from(b.getTime()).equals(ym);
                return true;
            }).collect(Collectors.toList());

            double totalRev = filtered.stream().mapToDouble(BookingRow::getTotalPrice).sum();
            double snackRev = ctx.snacks.stream().mapToDouble(Snack::getRevenue).sum();
            int activeBookings = filtered.size();
            double avgOrder = activeBookings == 0 ? 0 : totalRev / activeBookings;
            int totalSoldSeats = ctx.screenings.stream().mapToInt(Screening::getSold).sum();
            int totalCap = Math.max(1, ctx.screenings.stream().mapToInt(s -> s.getHallSeats() <= 0 ? 160 : s.getHallSeats()).sum());
            double occ = totalSoldSeats * 100.0 / totalCap;

            kpiRow.getChildren().setAll(
                    UiTheme.kpiCard("Total Revenue", UiTheme.money(totalRev), activeBookings + " active bookings"),
                    UiTheme.kpiCard("Concession Sales", UiTheme.money(snackRev), ctx.snacks.stream().mapToInt(Snack::getSold).sum() + " items sold"),
                    UiTheme.kpiCard("Avg Order Value", UiTheme.money(avgOrder), ctx.customers.size() + " registered customers"),
                    UiTheme.kpiCard("Tickets Sold", String.valueOf(totalSoldSeats), String.format(Locale.US, "%.1f%% hall occupancy", occ)),
                    UiTheme.kpiCard("Movies & Shows", ctx.movies.size() + " / " + ctx.screenings.size(), ctx.clerks.size() + " staff members")
            );
        };
        tbAll.setOnAction(e -> refreshKpis.run());
        tbMonth.setOnAction(e -> refreshKpis.run());
        tbToday.setOnAction(e -> refreshKpis.run());
        refreshKpis.run();

        // Live Showtimes strip + On-Duty Staff card
        VBox showsBox = new VBox(8);
        showsBox.getChildren().add(UiTheme.sectionTitle("Showtimes & Hall Occupancy (Click to Sell Tickets)"));
        for (Screening sc : ctx.screenings.stream().limit(4).collect(Collectors.toList())) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(6, 10, 6, 10));
            row.setStyle("-fx-background-color: " + UiTheme.bgSubtle() + "; -fx-background-radius: 7;");

            Label title = new Label(sc.getMovieTitle() + "  (" + sc.getScreeningType() + ")");
            title.setStyle("-fx-font-weight: bold; -fx-text-fill: " + UiTheme.textMain() + ";");
            title.setPrefWidth(230);

            Label time = UiTheme.muted(sc.getHallName() + "  |  " + sc.getStartTime() + " - " + sc.getEndTime());
            time.setPrefWidth(165);

            ProgressBar pb = new ProgressBar(Math.min(1.0, sc.getOccupancyRate() / 100.0));
            pb.setPrefWidth(100);
            pb.setStyle("-fx-accent: " + UiTheme.BURGUNDY + ";");

            Label occ = UiTheme.muted(sc.getOccupancy());
            occ.setPrefWidth(65);

            String st = sc.getStatus();
            Label stBadge = "Now Showing".equals(st)
                    ? UiTheme.badge(st, "#E7F4EA", "#2E6F40")
                    : ("Upcoming".equals(st) ? UiTheme.badge(st, UiTheme.GOLD_SOFT, "#6E4F1D") : UiTheme.badge(st, "#ECE7E1", "#6B5E58"));

            Region rSp = new Region();
            HBox.setHgrow(rSp, Priority.ALWAYS);

            Button sell = new Button("Sell (" + UiTheme.money(sc.getTicketPrice()) + ")");
            UiTheme.stylePrimary(sell);
            sell.setOnAction(e -> ctx.openBoxOfficeFor(sc));

            row.getChildren().addAll(title, time, pb, occ, stBadge, rSp, sell);
            showsBox.getChildren().add(row);
        }
        VBox showsCard = UiTheme.card(showsBox);
        HBox.setHgrow(showsCard, Priority.ALWAYS);

        // Top Snacks & Staff on duty side card
        VBox sideBox = new VBox(8);
        sideBox.setPrefWidth(290);
        sideBox.getChildren().add(UiTheme.sectionTitle("Top Concession Items"));
        ctx.snacks.stream()
                .sorted(Comparator.comparingDouble(Snack::getRevenue).reversed())
                .limit(3)
                .forEach(sn -> {
                    HBox r = new HBox(8);
                    r.setAlignment(Pos.CENTER_LEFT);
                    Label nm = new Label(sn.getSnackName());
                    nm.setStyle("-fx-text-fill: " + UiTheme.textMain() + ";");
                    Region s1 = new Region();
                    HBox.setHgrow(s1, Priority.ALWAYS);
                    Label rv = UiTheme.badge(sn.getSold() + " sold  " + UiTheme.money(sn.getRevenue()), UiTheme.GOLD_SOFT, "#5C4018");
                    r.getChildren().addAll(nm, s1, rv);
                    sideBox.getChildren().add(r);
                });
        sideBox.getChildren().add(new Separator());
        sideBox.getChildren().add(UiTheme.sectionTitle("Staff Roster"));
        ctx.clerks.stream().limit(3).forEach(ck -> {
            HBox r = new HBox(8);
            r.setAlignment(Pos.CENTER_LEFT);
            Label nm = new Label(ck.getClerkName() + " (" + ck.getRole() + ")");
            nm.setStyle("-fx-text-fill: " + UiTheme.textMain() + "; -fx-font-size: 12px;");
            Region s1 = new Region();
            HBox.setHgrow(s1, Priority.ALWAYS);
            r.getChildren().addAll(nm, s1, UiTheme.muted(ck.getShiftName()));
            sideBox.getChildren().add(r);
        });
        VBox sideCard = UiTheme.card(sideBox);

        HBox midRow = new HBox(14, showsCard, sideCard);

        // Charts row (no animation so axis labels never overlap)
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setMinorTickVisible(false);
        BarChart<String, Number> revChart = new BarChart<>(xAxis, yAxis);
        revChart.setTitle("Bookings Revenue by Movie ($)");
        revChart.setLegendVisible(false);
        revChart.setAnimated(false);
        revChart.setPrefHeight(235);

        Map<String, Double> revByMovie = new LinkedHashMap<>();
        for (Movie m : ctx.movies) revByMovie.put(m.getTitle(), 0.0);
        for (BookingRow b : ctx.bookings) {
            if (b.isActive() && !"-".equals(b.getMovieTitle())) {
                revByMovie.merge(b.getMovieTitle(), b.getTotalPrice(), Double::sum);
            }
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        revByMovie.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(6)
                .forEach(e -> {
                    String shortName = e.getKey().length() > 15 ? e.getKey().substring(0, 14) + "." : e.getKey();
                    series.getData().add(new XYChart.Data<>(shortName, Math.round(e.getValue() * 100.0) / 100.0));
                });
        revChart.getData().add(series);
        Platform.runLater(() -> revChart.lookupAll(".default-color0.chart-bar")
                .forEach(n -> n.setStyle("-fx-bar-fill: " + UiTheme.BURGUNDY + ";")));

        PieChart pie = new PieChart();
        pie.setTitle("Concession Revenue by Category");
        pie.setAnimated(false);
        pie.setPrefHeight(235);
        Map<String, Double> catRev = ctx.snacks.stream().collect(Collectors.groupingBy(
                s -> s.getCategory() == null ? "Other" : s.getCategory(),
                Collectors.summingDouble(Snack::getRevenue)));
        if (catRev.values().stream().mapToDouble(Double::doubleValue).sum() == 0) {
            catRev = ctx.snacks.stream().collect(Collectors.groupingBy(
                    s -> s.getCategory() == null ? "Other" : s.getCategory(),
                    Collectors.summingDouble(Snack::getPrice)));
        }
        pie.setData(FXCollections.observableArrayList(
                catRev.entrySet().stream()
                        .map(e -> new PieChart.Data(e.getKey() + " (" + UiTheme.money(e.getValue()) + ")", Math.max(0.1, e.getValue())))
                        .collect(Collectors.toList())));

        VBox c1 = UiTheme.card(revChart);
        VBox c2 = UiTheme.card(pie);
        HBox.setHgrow(c1, Priority.ALWAYS);
        HBox.setHgrow(c2, Priority.ALWAYS);
        HBox chartsRow = new HBox(14, c1, c2);

        // Recent bookings table
        TableView<BookingRow> recentTable = new TableView<>();
        UiTheme.styleTable(recentTable);
        recentTable.setPrefHeight(185);
        recentTable.getColumns().addAll(
                UiTheme.col("Booking #", "bookingId", 75),
                UiTheme.col("Customer", "customerName", 150),
                UiTheme.col("Movie", "movieTitle", 165),
                UiTheme.col("Hall", "hallName", 75),
                UiTheme.col("Seats", "seatLabel", 85),
                UiTheme.col("Snacks", "snacks", 180),
                UiTheme.moneyCol("Total", "totalPrice", 85),
                UiTheme.col("Status", "status", 80),
                UiTheme.col("Date / Time", "timeText", 130)
        );
        recentTable.setItems(FXCollections.observableArrayList(
                ctx.bookings.stream().limit(6).collect(Collectors.toList())));

        box.getChildren().addAll(topActions, kpiRow, midRow, chartsRow,
                UiTheme.card(UiTheme.sectionTitle("Latest Box Office Transactions"), recentTable));
        return UiTheme.scroll(box);
    }

    private static ToggleButton pill(String text, ToggleGroup grp, boolean sel) {
        ToggleButton b = new ToggleButton(text);
        b.setToggleGroup(grp);
        b.setSelected(sel);
        UiTheme.stylePill(b, sel);
        return b;
    }
}
