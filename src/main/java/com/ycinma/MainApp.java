package com.ycinma;

import com.ycinma.dao.*;
import com.ycinma.db.DBConnection;
import com.ycinma.model.*;
import com.ycinma.report.ReportManager;
import com.ycinma.ui.UiTheme;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;

// Main JavaFX app for YCinema
public class MainApp extends Application {

    private Stage mainStage;
    private BorderPane root;
    private Label pageTitle;
    private Label toastLabel;
    private Button activeNav;

    private Button navDash, navMovies, navScreenings, navHalls, navBookings, navCustomers, navClerks, navSnacks, navReports;

    private final MovieDAO movieDAO = new MovieDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final SnackDAO snackDAO = new SnackDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final ScreeningDAO screeningDAO = new ScreeningDAO();
    private final ClerkDAO clerkDAO = new ClerkDAO();

    // Single background executor avoids JDBC connection contention
    private final ExecutorService dbExec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });

    // Cached lists for instant tab switching
    private volatile List<Movie> cacheMovies = new ArrayList<>();
    private volatile List<Screening> cacheScreenings = new ArrayList<>();
    private volatile List<Customer> cacheCustomers = new ArrayList<>();
    private volatile List<Clerk> cacheClerks = new ArrayList<>();
    private volatile List<Snack> cacheSnacks = new ArrayList<>();
    private volatile List<Booking> cacheBookings = new ArrayList<>();
    private volatile List<Long> cacheHalls = new ArrayList<>();

    @Override
    public void start(Stage stage) {
        Locale.setDefault(Locale.US);
        this.mainStage = stage;

        root = new BorderPane();
        UiTheme.styleRoot(root);
        root.setLeft(buildSidebar());
        root.setTop(buildTopBar());
        root.setCenter(buildLoadingView());

        Scene scene = new Scene(root, 1280, 760);
        stage.setTitle("YCinema Management System");
        stage.setMinWidth(1020);
        stage.setMinHeight(640);
        stage.setMaximized(true);
        stage.setScene(scene);
        stage.show();

        preloadAllAsync();
    }

    @Override
    public void stop() {
        dbExec.shutdownNow();
    }

    private void runBg(Runnable task) {
        dbExec.submit(task);
    }

    private void preloadAllAsync() {
        runBg(() -> {
            try {
                // Skip separate testConnection() round-trip for faster startup
                cacheMovies = movieDAO.getAll();
                cacheScreenings = screeningDAO.getAll();
                cacheSnacks = snackDAO.getAll();
                cacheBookings = bookingDAO.getAll();
                cacheHalls = screeningDAO.getHallIds();
            } catch (Exception ignored) {}
            Platform.runLater(() -> switchView(navDash, "Dashboard", buildDashboardView()));

            // Load remaining tables silently after Dashboard is already visible
            try {
                cacheCustomers = customerDAO.getAll();
                cacheClerks = clerkDAO.getAll();
            } catch (Exception ignored) {}
        });
    }

    // Simple loading view while connecting to Supabase
    private Node buildLoadingView() {
        VBox box = new VBox(14);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(40));
        try {
            ImageView logo = new ImageView(new Image(getClass().getResourceAsStream("/images/logo.png")));
            logo.setFitWidth(72);
            logo.setFitHeight(72);
            logo.setSmooth(true);
            box.getChildren().add(logo);
        } catch (Exception ignored) {}
        Label title = new Label("YCinema");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2E2424;");
        ProgressIndicator pi = new ProgressIndicator();
        pi.setPrefSize(38, 38);
        pi.setStyle("-fx-progress-color: #7A2E37;");
        Label msg = new Label("Loading cinema data...");
        msg.setStyle("-fx-text-fill: #6B5E58; -fx-font-size: 13px;");
        box.getChildren().addAll(title, pi, msg);
        return box;
    }

    private void showToast(String msg) {
        Platform.runLater(() -> {
            toastLabel.setText(msg);
            toastLabel.setVisible(true);
            PauseTransition pt = new PauseTransition(Duration.seconds(3));
            pt.setOnFinished(e -> toastLabel.setVisible(false));
            pt.play();
        });
    }

    // Sidebar menu
    private VBox buildSidebar() {
        VBox box = new VBox(6);
        box.setPrefWidth(220);
        UiTheme.styleSidebar(box);

        HBox brand = new HBox(10);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 0, 14, 4));
        try {
            ImageView logo = new ImageView(new Image(getClass().getResourceAsStream("/images/logo.png")));
            logo.setFitWidth(46);
            logo.setFitHeight(46);
            logo.setSmooth(true);
            brand.getChildren().add(logo);
        } catch (Exception ignored) {}

        VBox titles = new VBox(1);
        Label t = new Label("YCinema");
        t.setStyle("-fx-text-fill: #F4EFE8; -fx-font-size: 20px; -fx-font-weight: bold;");
        Label s = new Label("Cinema System");
        s.setStyle("-fx-text-fill: #C9A15C; -fx-font-size: 11px;");
        titles.getChildren().addAll(t, s);
        brand.getChildren().add(titles);

        navDash = navButton("Dashboard", () -> switchView(navDash, "Dashboard", buildDashboardView()));
        navMovies = navButton("Movies", () -> switchView(navMovies, "Movies", buildMoviesView()));
        navScreenings = navButton("Screenings", () -> switchView(navScreenings, "Screenings", buildScreeningsView()));
        navHalls = navButton("Halls & Seats", () -> switchView(navHalls, "Halls & Seats", buildHallsView()));
        navBookings = navButton("Bookings & Seats", () -> switchView(navBookings, "Bookings & Seats", buildBookingsView()));
        navCustomers = navButton("Customers", () -> switchView(navCustomers, "Customers", buildCustomersView()));
        navClerks = navButton("Clerks", () -> switchView(navClerks, "Clerks", buildClerksView()));
        navSnacks = navButton("Snacks", () -> switchView(navSnacks, "Snacks", buildSnacksView()));
        navReports = navButton("Reports (PDF)", () -> switchView(navReports, "Reports & Printing", buildReportsView()));

        setActive(navDash);
        box.getChildren().addAll(brand, navDash, navMovies, navScreenings, navHalls, navBookings,
                navCustomers, navClerks, navSnacks, navReports);
        return box;
    }

    private Button navButton(String text, Runnable action) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        UiTheme.styleNav(b, false);
        b.setOnAction(e -> action.run());
        return b;
    }

    private void setActive(Button btn) {
        if (activeNav != null) UiTheme.styleNav(activeNav, false);
        activeNav = btn;
        if (btn != null) UiTheme.styleNav(btn, true);
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 20, 14, 20));
        bar.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E0D6C8; -fx-border-width: 0 0 1 0;");

        pageTitle = new Label("Dashboard");
        pageTitle.setStyle("-fx-text-fill: #2E2424; -fx-font-size: 20px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        toastLabel = new Label("");
        toastLabel.setVisible(false);
        toastLabel.setStyle("-fx-background-color: #2E6F40; -fx-text-fill: white; -fx-padding: 4 12 4 12; -fx-background-radius: 4; -fx-font-weight: bold;");

        bar.getChildren().addAll(pageTitle, spacer, toastLabel);
        return bar;
    }

    private void switchView(Button navBtn, String title, Node content) {
        setActive(navBtn);
        pageTitle.setText(title);
        root.setCenter(content);
    }

    // Subtle 1-line usage hint bar shown on every page
    private HBox helpNote(String text) {
        Label l = new Label("Note: " + text);
        l.setStyle("-fx-text-fill: #5C4018; -fx-font-size: 12px;");
        HBox bar = new HBox(l);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(7, 12, 7, 12));
        bar.setStyle("-fx-background-color: #F6EBD8; -fx-border-color: #E3CFA8; -fx-border-radius: 6; -fx-background-radius: 6;");
        return bar;
    }

    // Dashboard view (reads directly from cache, instant!)
    private Node buildDashboardView() {
        VBox box = new VBox(16);
        box.setPadding(new Insets(20));
        box.getChildren().add(helpNote("Overview of your cinema. Use Quick Actions to jump to Booking, Movies, PDF Reports, or Sync DB."));

        try {
            ImageView banner = new ImageView(new Image(getClass().getResourceAsStream("/images/cinema_banner.png")));
            banner.setFitWidth(960);
            banner.setPreserveRatio(true);
            box.getChildren().add(banner);
        } catch (Exception ignored) {}

        double rev = cacheBookings.stream().mapToDouble(Booking::getTotalPrice).sum();
        HBox stats = new HBox(14,
                statCard("Movies", String.valueOf(cacheMovies.size())),
                statCard("Screenings", String.valueOf(cacheScreenings.size())),
                statCard("Customers", String.valueOf(cacheCustomers.size())),
                statCard("Bookings", String.valueOf(cacheBookings.size())),
                statCard("Revenue", String.format(Locale.US, "$%.2f", rev))
        );

        Button qBook = new Button("+ New Booking");
        UiTheme.stylePrimary(qBook);
        qBook.setOnAction(e -> switchView(navBookings, "Bookings & Seats", buildBookingsView()));

        Button qMovie = new Button("+ Add Movie");
        UiTheme.styleSecondary(qMovie);
        qMovie.setOnAction(e -> switchView(navMovies, "Movies", buildMoviesView()));

        Button qPrint = new Button("Print Revenue PDF");
        UiTheme.styleLight(qPrint);
        qPrint.setOnAction(e -> runBg(() -> {
            try {
                ReportManager.openReport("/reports/bookings_report.jrxml", "Bookings & Revenue");
            } catch (Exception ex) {
                Platform.runLater(() -> showAlert("Report Error", ex.getMessage()));
            }
        }));

        Button qRef = new Button("Sync DB");
        UiTheme.styleLight(qRef);
        qRef.setOnAction(e -> {
            showToast("Syncing...");
            preloadAllAsync();
        });

        HBox quickBar = new HBox(10, new Label("Quick Actions:"), qBook, qMovie, qPrint, qRef);
        quickBar.setAlignment(Pos.CENTER_LEFT);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setMinorTickVisible(false);
        yAxis.setTickUnit(1);
        BarChart<String, Number> movieChart = new BarChart<>(xAxis, yAxis);
        movieChart.setTitle("Movies by Category");
        movieChart.setLegendVisible(false);
        movieChart.setAnimated(false);
        movieChart.setPrefHeight(230);
        movieChart.setPrefWidth(460);

        Map<String, Long> mGroups = cacheMovies.stream()
                .collect(Collectors.groupingBy(m -> m.getCategory() == null ? "Other" : m.getCategory(), Collectors.counting()));
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        mGroups.forEach((k, v) -> series.getData().add(new XYChart.Data<>(k, v)));
        movieChart.getData().setAll(series);
        Platform.runLater(() -> movieChart.lookupAll(".default-color0.chart-bar")
                .forEach(n -> n.setStyle("-fx-bar-fill: " + UiTheme.BURGUNDY + ";")));

        PieChart snackChart = new PieChart();
        snackChart.setTitle("Snacks by Category");
        snackChart.setAnimated(false);
        snackChart.setPrefHeight(230);
        snackChart.setPrefWidth(460);

        Map<String, Long> sGroups = cacheSnacks.stream()
                .collect(Collectors.groupingBy(s -> s.getCategory() == null ? "Other" : s.getCategory(), Collectors.counting()));
        snackChart.setData(FXCollections.observableArrayList(
                sGroups.entrySet().stream()
                        .map(e -> new PieChart.Data(e.getKey() + " (" + e.getValue() + ")", e.getValue()))
                        .collect(Collectors.toList())
        ));

        HBox charts = new HBox(16, wrapCard(movieChart), wrapCard(snackChart));

        TableView<Booking> recentTable = new TableView<>();
        UiTheme.styleTable(recentTable);
        recentTable.setPrefHeight(180);
        recentTable.getColumns().addAll(
                col("Booking #", "bookingId", 80),
                col("Customer", "customerName", 150),
                col("Movie", "movieTitle", 160),
                col("Seats", "seatLabel", 90),
                col("Snacks", "snacksText", 180),
                col("Total ($)", "totalPrice", 95),
                col("Time", "formattedTime", 140)
        );
        List<Booking> recent = cacheBookings.size() > 5 ? cacheBookings.subList(0, 5) : cacheBookings;
        recentTable.setItems(FXCollections.observableArrayList(recent));
        VBox recentCard = wrapCard(new VBox(8, new Label("Recent Bookings"), recentTable));

        box.getChildren().addAll(stats, quickBar, charts, recentCard);

        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color: transparent;");
        return sp;
    }

    private VBox wrapCard(Node content) {
        VBox card = new VBox(content);
        UiTheme.styleCard(card);
        return card;
    }

    private VBox statCard(String label, String value) {
        VBox card = new VBox(4);
        card.setPrefWidth(180);
        UiTheme.styleCard(card);
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: " + UiTheme.BURGUNDY + "; -fx-font-size: 25px; -fx-font-weight: bold;");
        Label l = new Label(label);
        l.setStyle("-fx-text-fill: #6B5E58; -fx-font-size: 12px;");
        card.getChildren().addAll(v, l);
        return card;
    }

    // Movies view
    private Node buildMoviesView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Movie> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                col("ID", "movieId", 50),
                col("Title", "title", 180),
                col("Category", "category", 95),
                col("Director", "director", 135),
                col("Language", "language", 85),
                col("Min", "duration", 60),
                col("Age+", "ageRate", 55),
                col("Year", "releaseYear", 60),
                col("Rating", "averageRating", 60)
        );
        table.setItems(FXCollections.observableArrayList(cacheMovies));

        TextField tfSearch = field("Search movie...");
        tfSearch.setPrefWidth(220);
        TextField tfTitle = field("Title");
        TextField tfCat = field("Category");
        TextField tfDir = field("Director");
        TextField tfLang = field("Language");
        TextField tfDur = field("Min (120)");
        tfDur.setPrefWidth(75);
        TextField tfAge = field("Age+ (0-18)");
        tfAge.setPrefWidth(75);
        TextField tfYear = field("Year");
        tfYear.setPrefWidth(70);
        TextField tfRate = field("Rating");
        tfRate.setPrefWidth(70);

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel != null) {
                tfTitle.setText(sel.getTitle());
                tfCat.setText(sel.getCategory());
                tfDir.setText(sel.getDirector());
                tfLang.setText(sel.getLanguage());
                tfDur.setText(String.valueOf((int) sel.getDuration()));
                tfAge.setText(String.valueOf(sel.getAgeRate()));
                tfYear.setText(String.valueOf(sel.getReleaseYear()));
                tfRate.setText(String.valueOf(sel.getAverageRating()));
            }
        });

        Button btnAdd = new Button("Add");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            if (tfTitle.getText().trim().isEmpty() || tfDir.getText().trim().isEmpty()) {
                showAlert("Validation", "Title and Director are required.");
                return;
            }
            if (tfAge.getText().trim().isEmpty()) {
                showAlert("Validation", "Age rating (Age+) is required (e.g. 0, 13, 17).");
                return;
            }
            try {
                double dur = tfDur.getText().trim().isEmpty() ? 120 : Double.parseDouble(tfDur.getText().trim());
                long age = Long.parseLong(tfAge.getText().trim());
                if (age < 0 || age > 21) { showAlert("Validation", "Age rating must be between 0 and 21."); return; }
                long yr = tfYear.getText().trim().isEmpty() ? 2026 : Long.parseLong(tfYear.getText().trim());
                double rt = tfRate.getText().trim().isEmpty() ? 7.5 : Double.parseDouble(tfRate.getText().trim());
                if (rt < 0 || rt > 10) { showAlert("Validation", "Rating must be between 0 and 10."); return; }
                Movie m = new Movie(0, tfCat.getText().trim(), tfDir.getText().trim(), tfTitle.getText().trim(), "",
                        tfDir.getText().trim(), tfLang.getText().trim(), dur, age, "Studio", rt, yr);
                runBg(() -> {
                    try {
                        movieDAO.insert(m);
                        cacheMovies = movieDAO.getAll();
                        Platform.runLater(() -> filterMovies(table, tfSearch.getText()));
                        showToast("Movie added!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Duration, Age+, Year, and Rating must be numbers.");
            }
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showAlert("Select Movie", "Select a movie row first.");
                return;
            }
            try {
                long age = Long.parseLong(tfAge.getText().trim());
                if (age < 0 || age > 21) { showAlert("Validation", "Age rating must be between 0 and 21."); return; }
                double rt = Double.parseDouble(tfRate.getText().trim());
                if (rt < 0 || rt > 10) { showAlert("Validation", "Rating must be between 0 and 10."); return; }
                sel.setTitle(tfTitle.getText().trim());
                sel.setCategory(tfCat.getText().trim());
                sel.setDirector(tfDir.getText().trim());
                sel.setLanguage(tfLang.getText().trim());
                sel.setDuration(Double.parseDouble(tfDur.getText().trim()));
                sel.setAgeRate(age);
                sel.setReleaseYear(Long.parseLong(tfYear.getText().trim()));
                sel.setAverageRating(rt);
                // Real-time UI refresh
                filterMovies(table, tfSearch.getText());
                runBg(() -> {
                    try {
                        movieDAO.update(sel);
                        cacheScreenings = screeningDAO.getAll();
                        showToast("Movie updated!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Check numeric fields.");
            }
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && confirmAction("Delete Movie", "Delete '" + sel.getTitle() + "'?")) {
                runBg(() -> {
                    try {
                        movieDAO.delete(sel.getMovieId());
                        cacheMovies = movieDAO.getAll();
                        Platform.runLater(() -> filterMovies(table, tfSearch.getText()));
                        showToast("Movie deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "Movie is linked to screenings."));
                    }
                });
            }
        });

        Button btnDetails = new Button("Details");
        UiTheme.styleLight(btnDetails);
        Tooltip.install(btnDetails, new Tooltip("Edit age rate, writer, production studio & synopsis"));
        btnDetails.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert("Select Movie", "Select a movie row first."); return; }
            Dialog<ButtonType> dlg = new Dialog<>();
            dlg.setTitle("Movie Details - " + sel.getTitle());
            dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            TextField tfDlgAge = field("Age (0,13,17)"); tfDlgAge.setText(String.valueOf(sel.getAgeRate()));
            TextField tfWriter = field("Script Author"); tfWriter.setText(sel.getScriptAuthor() == null ? "" : sel.getScriptAuthor());
            TextField tfStudio = field("Production Studio"); tfStudio.setText(sel.getProductionCompany() == null ? "" : sel.getProductionCompany());
            TextArea taDesc = new TextArea(sel.getDescription() == null ? "" : sel.getDescription());
            taDesc.setPrefRowCount(4); taDesc.setWrapText(true);
            GridPane gp = new GridPane(); gp.setHgap(8); gp.setVgap(8); gp.setPadding(new Insets(10));
            gp.addRow(0, new Label("Age Rate (+):"), tfDlgAge);
            gp.addRow(1, new Label("Script Author:"), tfWriter);
            gp.addRow(2, new Label("Production:"), tfStudio);
            gp.addRow(3, new Label("Description:"), taDesc);
            dlg.getDialogPane().setContent(gp);
            if (dlg.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                try {
                    sel.setAgeRate(Long.parseLong(tfDlgAge.getText().trim()));
                    sel.setScriptAuthor(tfWriter.getText().trim());
                    sel.setProductionCompany(tfStudio.getText().trim());
                    sel.setDescription(taDesc.getText().trim());
                    runBg(() -> {
                        try {
                            movieDAO.update(sel);
                            cacheMovies = movieDAO.getAll();
                            Platform.runLater(() -> filterMovies(table, tfSearch.getText()));
                            showToast("Movie details saved!");
                        } catch (Exception ex) {
                            Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                        }
                    });
                } catch (Exception ex) {
                    showAlert("Input Error", "Age Rate must be a number.");
                }
            }
        });

        tfSearch.setOnKeyReleased(e -> filterMovies(table, tfSearch.getText()));

        HBox form = new HBox(8, tfTitle, tfCat, tfDir, tfLang, tfDur, tfAge, tfYear, tfRate, btnAdd, btnUpdate, btnDetails, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(
                helpNote("Fill the form to add a movie. Click any row to edit (Update), press Details for description/writer/studio, or Delete."),
                tfSearch, form, table);
        return box;
    }

    private void filterMovies(TableView<Movie> table, String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        List<Movie> list = s.isEmpty() ? cacheMovies : cacheMovies.stream()
                .filter(m -> (m.getTitle() != null && m.getTitle().toLowerCase().contains(s))
                        || (m.getDirector() != null && m.getDirector().toLowerCase().contains(s))
                        || (m.getCategory() != null && m.getCategory().toLowerCase().contains(s)))
                .collect(Collectors.toList());
        table.setItems(FXCollections.observableArrayList(list));
    }

    // Screenings view (with Update & auto End-Time calculation)
    private Node buildScreeningsView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Screening> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                col("ID", "screeningId", 55),
                col("Movie Title", "movieTitle", 220),
                col("Hall #", "hallId", 70),
                col("Price ($)", "ticketPrice", 85),
                col("Format", "screeningType", 100),
                col("Resolution", "screeningResolution", 85),
                col("Start Time", "startTime", 95),
                col("End Time", "endTime", 95)
        );
        table.setItems(FXCollections.observableArrayList(cacheScreenings));

        ComboBox<Movie> cbMovie = combo(185);
        cbMovie.setPromptText("Select Movie");
        cbMovie.setItems(FXCollections.observableArrayList(cacheMovies));
        cbMovie.setConverter(new StringConverter<>() {
            @Override public String toString(Movie m) { return m == null ? "" : m.getTitle(); }
            @Override public Movie fromString(String s) { return null; }
        });

        ComboBox<Long> cbHall = combo(115);
        cbHall.setPromptText("Hall");
        cbHall.setItems(FXCollections.observableArrayList(cacheHalls));
        cbHall.setConverter(new StringConverter<>() {
            @Override public String toString(Long h) { return h == null ? "" : "Hall " + h; }
            @Override public Long fromString(String s) { return null; }
        });
        if (!cacheHalls.isEmpty()) cbHall.setValue(cacheHalls.get(0));

        ComboBox<String> cbFormat = combo(110);
        cbFormat.setItems(FXCollections.observableArrayList("2D", "3D", "IMAX 2D", "IMAX 3D", "4DX"));
        cbFormat.setValue("2D");

        TextField tfPrice = field("Price ($)");
        tfPrice.setPrefWidth(85);
        TextField tfStart = field("Start 18:00");
        tfStart.setPrefWidth(95);
        TextField tfEnd = field("End 20:15");
        tfEnd.setPrefWidth(95);

        Runnable autoEnd = () -> {
            try {
                Movie m = cbMovie.getValue();
                LocalTime st = LocalTime.parse(tfStart.getText().trim());
                int mins = (m != null && m.getDuration() > 0) ? (int) m.getDuration() + 15 : 135;
                tfEnd.setText(st.plusMinutes(mins).withSecond(0).toString());
            } catch (Exception ignored) {}
        };
        cbMovie.setOnAction(e -> autoEnd.run());
        tfStart.setOnKeyReleased(e -> autoEnd.run());

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel == null) return;
            cacheMovies.stream().filter(m -> m.getMovieId() == sel.getMovieId()).findFirst().ifPresent(cbMovie::setValue);
            cbHall.setValue(sel.getHallId());
            if (sel.getScreeningType() != null) cbFormat.setValue(sel.getScreeningType());
            tfPrice.setText(String.valueOf(sel.getTicketPrice()));
            if (sel.getStartTime() != null) tfStart.setText(sel.getStartTime().withSecond(0).toString());
            if (sel.getEndTime() != null) tfEnd.setText(sel.getEndTime().withSecond(0).toString());
        });

        Button btnAdd = new Button("Add");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            Movie m = cbMovie.getValue();
            Long h = cbHall.getValue();
            if (m == null || h == null) {
                showAlert("Validation", "Select a movie and a hall.");
                return;
            }
            try {
                double pr = Double.parseDouble(tfPrice.getText().trim());
                if (pr <= 0) {
                    showAlert("Validation", "Ticket price must be greater than 0.");
                    return;
                }
                LocalTime st = LocalTime.parse(tfStart.getText().trim());
                LocalTime en = LocalTime.parse(tfEnd.getText().trim());
                Screening conflict = findHallConflict(null, h, st, en);
                if (conflict != null) {
                    showAlert("Hall Conflict", "Hall " + h + " is already booked for '" + conflict.getMovieTitle()
                            + "' (" + conflict.getStartTime() + " - " + conflict.getEndTime() + ").");
                    return;
                }
                runBg(() -> {
                    try {
                        screeningDAO.insert(m.getMovieId(), h, pr, cbFormat.getValue(), 4096, st, en);
                        cacheScreenings = screeningDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheScreenings)));
                        showToast("Screening scheduled!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Enter valid price and HH:MM times (e.g. 18:00).");
            }
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Screening sel = table.getSelectionModel().getSelectedItem();
            Movie m = cbMovie.getValue();
            Long h = cbHall.getValue();
            if (sel == null || m == null || h == null) {
                showAlert("Select Row", "Select a screening row to update.");
                return;
            }
            try {
                double pr = Double.parseDouble(tfPrice.getText().trim());
                if (pr <= 0) {
                    showAlert("Validation", "Ticket price must be greater than 0.");
                    return;
                }
                LocalTime st = LocalTime.parse(tfStart.getText().trim());
                LocalTime en = LocalTime.parse(tfEnd.getText().trim());
                Screening conflict = findHallConflict(sel.getScreeningId(), h, st, en);
                if (conflict != null) {
                    showAlert("Hall Conflict", "Hall " + h + " is already booked for '" + conflict.getMovieTitle()
                            + "' (" + conflict.getStartTime() + " - " + conflict.getEndTime() + ").");
                    return;
                }
                runBg(() -> {
                    try {
                        screeningDAO.update(sel.getScreeningId(), m.getMovieId(), h, pr, cbFormat.getValue(), 4096, st, en);
                        cacheScreenings = screeningDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheScreenings)));
                        showToast("Screening updated!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Enter valid price and HH:MM times.");
            }
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Screening sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && confirmAction("Delete Screening", "Delete screening #" + sel.getScreeningId() + " (" + sel.getMovieTitle() + ")?")) {
                runBg(() -> {
                    try {
                        screeningDAO.delete(sel.getScreeningId());
                        cacheScreenings = screeningDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheScreenings)));
                        showToast("Screening removed!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "Tickets exist for this screening."));
                    }
                });
            }
        });

        Button btnHalls = new Button("Halls");
        UiTheme.styleLight(btnHalls);
        Tooltip.install(btnHalls, new Tooltip("View cinema halls capacity and scheduled shows"));
        btnHalls.setOnAction(e -> {
            StringBuilder sb = new StringBuilder("Cinema Halls Summary (Capacity: 160 seats each)\n\n");
            for (Long hid : cacheHalls) {
                long cnt = cacheScreenings.stream().filter(s -> s.getHallId() == hid).count();
                sb.append("Hall ").append(hid).append("  |  160 seats  |  ").append(cnt).append(" scheduled show(s)\n");
            }
            showAlert("Cinema Halls", sb.toString());
        });

        HBox form = new HBox(8, cbMovie, cbHall, cbFormat, tfPrice, tfStart, tfEnd, btnAdd, btnUpdate, btnDel, btnHalls);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(
                helpNote("Pick a movie, hall, format, price, and start time (end time auto-calculates). Hall time overlaps are blocked automatically."),
                form, table);
        return box;
    }

    // Completely redesigned simple top-to-bottom Halls & Seats page (with 1-click Add Full Row!)
    private Node buildHallsView() {
        VBox page = new VBox(14);
        page.setPadding(new Insets(20));

        page.getChildren().add(helpNote(
                "Step 1: Pick a hall below.   Step 2: Click any seat to edit its class or delete it.   Use '+ Add Row (8 Seats)' to add a whole VIP/Premium/Standard row in 1 click."));

        // Step 1: Horizontal Hall Picker strip
        HBox hallTabs = new HBox(8);
        hallTabs.setAlignment(Pos.CENTER_LEFT);
        ScrollPane hallStripScroll = new ScrollPane(hallTabs);
        hallStripScroll.setFitToHeight(true);
        hallStripScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        hallStripScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        hallStripScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        TextField tfHallId = field("Hall # (auto)");
        tfHallId.setPrefWidth(100);
        TextField tfCap = field("Capacity");
        tfCap.setPrefWidth(90);
        tfCap.setText("160");

        Button btnAddHall = new Button("+ Add Hall");
        UiTheme.stylePrimary(btnAddHall);
        Button btnUpdHall = new Button("Update Cap");
        UiTheme.styleSecondary(btnUpdHall);
        Button btnDelHall = new Button("Delete Hall");
        UiTheme.styleDanger(btnDelHall);

        HBox hallActions = new HBox(8, new Label("Hall #:"), tfHallId, new Label("Seats:"), tfCap, btnAddHall, btnUpdHall, btnDelHall);
        hallActions.setAlignment(Pos.CENTER_LEFT);
        VBox step1Card = wrapCard(new VBox(8, new Label("1. Select or Manage Cinema Halls"), hallStripScroll, hallActions));

        // Step 2: Clean Full-Width Visual Seat Map
        Label lblHallTitle = new Label("Select a hall above");
        lblHallTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2E2424;");

        Label screenBar = new Label("SCREEN");
        screenBar.setMaxWidth(520);
        screenBar.setAlignment(Pos.CENTER);
        screenBar.setStyle("-fx-background-color: #2E2424; -fx-text-fill: #C9A15C; -fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 6 0 6 0; -fx-background-radius: 16 16 4 4;");

        Label legend = new Label("Cream = S (Standard)     •     Gold = A (Premium)     •     Burgundy = B (VIP)");
        legend.setStyle("-fx-text-fill: #6B5E58; -fx-font-size: 12px;");

        GridPane seatGrid = new GridPane();
        seatGrid.setHgap(10);
        seatGrid.setVgap(10);
        seatGrid.setAlignment(Pos.CENTER);
        seatGrid.setPadding(new Insets(14));

        VBox screenWrap = new VBox(8, screenBar, legend, seatGrid);
        screenWrap.setAlignment(Pos.CENTER);

        ScrollPane mapScroll = new ScrollPane(screenWrap);
        mapScroll.setFitToWidth(true);
        mapScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(mapScroll, Priority.ALWAYS);

        // Step 3: Simple Bottom Seat Controls
        Label lblSel = new Label("Selected: None");
        lblSel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7A2E37;");

        TextField tfRow = field("Row (A-J)");
        tfRow.setPrefWidth(75);
        tfRow.setText("E");
        TextField tfCol = field("Col (1-16)");
        tfCol.setPrefWidth(75);
        tfCol.setText("1");
        ComboBox<String> cbClass = combo(135);
        cbClass.setItems(FXCollections.observableArrayList("S (Standard)", "A (Premium)", "B (VIP)"));
        cbClass.setValue("B (VIP)");

        Button btnAddSeat = new Button("+ Add 1 Seat");
        UiTheme.stylePrimary(btnAddSeat);
        Button btnAddRow = new Button("+ Add Row (8 Seats)");
        UiTheme.styleSuccess(btnAddRow);
        Tooltip.install(btnAddRow, new Tooltip("Adds columns 1..8 for the chosen Row letter and Class in one click"));
        Button btnSaveCls = new Button("Save Class");
        UiTheme.styleSecondary(btnSaveCls);
        Button btnDelSeat = new Button("Delete Seat");
        UiTheme.styleDanger(btnDelSeat);

        final long[] activeHallId = {-1};
        final long[] activeSeatId = {-1};

        Runnable[] loadSeatsRef = new Runnable[1];
        Runnable[] loadHallsRef = new Runnable[1];

        loadSeatsRef[0] = () -> {
            long hid = activeHallId[0];
            Platform.runLater(() -> {
                seatGrid.getChildren().clear();
                activeSeatId[0] = -1;
                lblSel.setText("Selected: None");
            });
            if (hid < 0) return;
            runBg(() -> {
                List<long[]> dbSeats = new ArrayList<>();
                List<String> dbCls = new ArrayList<>();
                try {
                    java.sql.Connection conn = DBConnection.getConnection();
                    String sql = "SELECT seat_id, seat_row_alphabet, seat_column_number, COALESCE(seat_class, 'S') "
                            + "FROM public.seat WHERE hall_id = ? ORDER BY seat_row_alphabet, seat_column_number";
                    try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setLong(1, hid);
                        try (java.sql.ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                dbSeats.add(new long[]{rs.getLong(1), rs.getLong(2), rs.getLong(3)});
                                dbCls.add(rs.getString(4).trim());
                            }
                        }
                    }
                } catch (Exception ignored) {}

                Platform.runLater(() -> {
                    seatGrid.getChildren().clear();
                    lblHallTitle.setText("2. Hall " + hid + "  —  " + dbSeats.size() + " Seat(s)");
                    if (dbSeats.isEmpty()) {
                        Label emp = new Label("No seats in this hall yet. Choose a Row & Class below and click '+ Add Row (8 Seats)'.");
                        emp.setStyle("-fx-text-fill: #6B5E58;");
                        seatGrid.add(emp, 0, 0);
                        return;
                    }
                    Map<Long, List<long[]>> byRow = new TreeMap<>();
                    Map<Long, String> clsMap = new HashMap<>();
                    for (int i = 0; i < dbSeats.size(); i++) {
                        long[] s = dbSeats.get(i);
                        byRow.computeIfAbsent(s[1], k -> new ArrayList<>()).add(s);
                        clsMap.put(s[0], dbCls.get(i));
                    }
                    int rIdx = 0;
                    for (Map.Entry<Long, List<long[]>> entry : byRow.entrySet()) {
                        long rNum = entry.getKey();
                        String rLet = (rNum >= 1 && rNum <= 26) ? String.valueOf((char) ('A' + rNum - 1)) : String.valueOf(rNum);
                        Label rLbl = new Label("Row " + rLet);
                        rLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #6B5E58; -fx-padding: 0 8 0 0;");
                        seatGrid.add(rLbl, 0, rIdx);
                        entry.getValue().sort(Comparator.comparingLong(a -> a[2]));
                        int cIdx = 1;
                        for (long[] s : entry.getValue()) {
                            long sid = s[0], colNum = s[2];
                            String cls = clsMap.getOrDefault(sid, "S");
                            Button b = new Button(rLet + colNum);
                            b.setPrefSize(56, 36);
                            String style = "B".equals(cls)
                                    ? "-fx-background-color: #7A2E37; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 7; -fx-cursor: hand;"
                                    : ("A".equals(cls)
                                    ? "-fx-background-color: #E7C98F; -fx-text-fill: #2E2424; -fx-font-weight: bold; -fx-background-radius: 7; -fx-cursor: hand;"
                                    : "-fx-background-color: #EDE6DC; -fx-text-fill: #2E2424; -fx-background-radius: 7; -fx-cursor: hand;");
                            b.setStyle(style);
                            Tooltip.install(b, new Tooltip("Seat ID #" + sid + " | Class " + cls));
                            b.setOnAction(ev -> {
                                activeSeatId[0] = sid;
                                tfRow.setText(rLet);
                                tfCol.setText(String.valueOf(colNum));
                                cbClass.setValue("B".equals(cls) ? "B (VIP)" : ("A".equals(cls) ? "A (Premium)" : "S (Standard)"));
                                lblSel.setText("Selected: " + rLet + colNum + " (#" + sid + ")");
                            });
                            seatGrid.add(b, cIdx++, rIdx);
                        }
                        rIdx++;
                    }
                });
            });
        };

        loadHallsRef[0] = () -> runBg(() -> {
            List<long[]> halls = new ArrayList<>();
            try {
                java.sql.Connection conn = DBConnection.getConnection();
                String sql = "SELECT h.hall_id, h.hall_total_seats, "
                        + "(SELECT COUNT(*) FROM public.seat se WHERE se.hall_id = h.hall_id) "
                        + "FROM public.hall h ORDER BY h.hall_id";
                try (java.sql.Statement st = conn.createStatement();
                     java.sql.ResultSet rs = st.executeQuery(sql)) {
                    while (rs.next()) halls.add(new long[]{rs.getLong(1), rs.getLong(2), rs.getLong(3)});
                }
            } catch (Exception ignored) {}
            Platform.runLater(() -> {
                hallTabs.getChildren().clear();
                if (activeHallId[0] < 0 && !halls.isEmpty()) {
                    activeHallId[0] = halls.get(0)[0];
                    tfHallId.setText(String.valueOf(halls.get(0)[0]));
                    tfCap.setText(String.valueOf(halls.get(0)[1]));
                    loadSeatsRef[0].run();
                }
                for (long[] h : halls) {
                    boolean sel = h[0] == activeHallId[0];
                    Button pill = new Button("Hall " + h[0] + "  (" + h[2] + "/" + h[1] + ")");
                    pill.setStyle(sel
                            ? "-fx-background-color: #7A2E37; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-padding: 8 16 8 16; -fx-background-radius: 18; -fx-cursor: hand;"
                            : "-fx-background-color: #EDE6DC; -fx-text-fill: #2E2424; -fx-padding: 8 16 8 16; -fx-background-radius: 18; -fx-cursor: hand;");
                    pill.setOnAction(ev -> {
                        activeHallId[0] = h[0];
                        tfHallId.setText(String.valueOf(h[0]));
                        tfCap.setText(String.valueOf(h[1]));
                        loadHallsRef[0].run();
                        loadSeatsRef[0].run();
                    });
                    hallTabs.getChildren().add(pill);
                }
            });
        });

        btnAddHall.setOnAction(e -> {
            try {
                long cap = Long.parseLong(tfCap.getText().trim());
                if (cap <= 0) { showAlert("Validation", "Capacity must be positive."); return; }
                String customId = tfHallId.getText().trim();
                runBg(() -> {
                    try {
                        java.sql.Connection conn = DBConnection.getConnection();
                        long newId = !customId.isEmpty() ? Long.parseLong(customId) : 100;
                        if (customId.isEmpty()) {
                            try (java.sql.Statement st = conn.createStatement();
                                 java.sql.ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(hall_id), 0) + 50 FROM public.hall")) {
                                if (rs.next()) newId = rs.getLong(1);
                            }
                        }
                        try (java.sql.PreparedStatement ps = conn.prepareStatement("INSERT INTO public.hall (hall_id, hall_total_seats) VALUES (?, ?)")) {
                            ps.setLong(1, newId); ps.setLong(2, cap); ps.executeUpdate();
                        }
                        cacheHalls = screeningDAO.getHallIds();
                        activeHallId[0] = newId;
                        loadHallsRef[0].run();
                        loadSeatsRef[0].run();
                        showToast("Added Hall " + newId);
                    } catch (Exception ex) { Platform.runLater(() -> showAlert("Error", ex.getMessage())); }
                });
            } catch (Exception ex) { showAlert("Input Error", "Enter valid numbers."); }
        });

        btnUpdHall.setOnAction(e -> {
            if (activeHallId[0] < 0) return;
            long hid = activeHallId[0];
            try {
                long cap = Long.parseLong(tfCap.getText().trim());
                runBg(() -> {
                    try {
                        java.sql.Connection conn = DBConnection.getConnection();
                        try (java.sql.PreparedStatement ps = conn.prepareStatement("UPDATE public.hall SET hall_total_seats = ? WHERE hall_id = ?")) {
                            ps.setLong(1, cap); ps.setLong(2, hid); ps.executeUpdate();
                        }
                        loadHallsRef[0].run();
                        showToast("Updated Hall " + hid);
                    } catch (Exception ex) { Platform.runLater(() -> showAlert("Error", ex.getMessage())); }
                });
            } catch (Exception ex) { showAlert("Input Error", "Invalid capacity."); }
        });

        btnDelHall.setOnAction(e -> {
            long hid = activeHallId[0];
            if (hid < 0 || !confirmAction("Delete Hall", "Delete Hall " + hid + "?")) return;
            runBg(() -> {
                try {
                    java.sql.Connection conn = DBConnection.getConnection();
                    try (java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM public.hall WHERE hall_id = ?")) {
                        ps.setLong(1, hid); ps.executeUpdate();
                    }
                    cacheHalls = screeningDAO.getHallIds();
                    activeHallId[0] = -1;
                    loadHallsRef[0].run();
                    loadSeatsRef[0].run();
                    showToast("Deleted Hall " + hid);
                } catch (Exception ex) { Platform.runLater(() -> showAlert("Cannot Delete", "Hall has screenings or seats.")); }
            });
        });

        btnAddSeat.setOnAction(e -> {
            if (activeHallId[0] < 0) { showAlert("Select Hall", "Pick a hall first."); return; }
            String rTxt = tfRow.getText().trim().toUpperCase();
            if (rTxt.isEmpty() || rTxt.charAt(0) < 'A' || rTxt.charAt(0) > 'Z') { showAlert("Validation", "Row must be A-Z."); return; }
            long rNum = rTxt.charAt(0) - 'A' + 1;
            String cls = cbClass.getValue().substring(0, 1);
            try {
                long cNum = Long.parseLong(tfCol.getText().trim());
                long hid = activeHallId[0];
                runBg(() -> {
                    try {
                        java.sql.Connection conn = DBConnection.getConnection();
                        long nextSid = 1;
                        try (java.sql.Statement st = conn.createStatement();
                             java.sql.ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(seat_id), 0) + 1 FROM public.seat")) {
                            if (rs.next()) nextSid = rs.getLong(1);
                        }
                        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                                "INSERT INTO public.seat (seat_id, hall_id, seat_column_number, seat_row_alphabet, seat_class) VALUES (?, ?, ?, ?, ?)")) {
                            ps.setLong(1, nextSid); ps.setLong(2, hid); ps.setLong(3, cNum); ps.setLong(4, rNum); ps.setString(5, cls);
                            ps.executeUpdate();
                        }
                        loadHallsRef[0].run();
                        loadSeatsRef[0].run();
                        showToast("Added " + rTxt.charAt(0) + cNum);
                    } catch (Exception ex) { Platform.runLater(() -> showAlert("Error", ex.getMessage())); }
                });
            } catch (Exception ex) { showAlert("Input Error", "Column must be a number."); }
        });

        // 1-click full row generator (adds columns 1..8 for the chosen row letter and class)
        btnAddRow.setOnAction(e -> {
            if (activeHallId[0] < 0) { showAlert("Select Hall", "Pick a hall first."); return; }
            String rTxt = tfRow.getText().trim().toUpperCase();
            if (rTxt.isEmpty() || rTxt.charAt(0) < 'A' || rTxt.charAt(0) > 'Z') { showAlert("Validation", "Row must be A-Z."); return; }
            long rNum = rTxt.charAt(0) - 'A' + 1;
            String cls = cbClass.getValue().substring(0, 1);
            long hid = activeHallId[0];
            runBg(() -> {
                try {
                    java.sql.Connection conn = DBConnection.getConnection();
                    conn.setAutoCommit(false);
                    long nextSid = 1;
                    try (java.sql.Statement st = conn.createStatement();
                         java.sql.ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(seat_id), 0) + 1 FROM public.seat")) {
                        if (rs.next()) nextSid = rs.getLong(1);
                    }
                    try (java.sql.PreparedStatement chk = conn.prepareStatement("SELECT 1 FROM public.seat WHERE hall_id=? AND seat_row_alphabet=? AND seat_column_number=?");
                         java.sql.PreparedStatement ins = conn.prepareStatement("INSERT INTO public.seat (seat_id, hall_id, seat_column_number, seat_row_alphabet, seat_class) VALUES (?, ?, ?, ?, ?)")) {
                        for (int c = 1; c <= 8; c++) {
                            chk.setLong(1, hid); chk.setLong(2, rNum); chk.setLong(3, c);
                            try (java.sql.ResultSet rs = chk.executeQuery()) { if (rs.next()) continue; }
                            ins.setLong(1, nextSid++); ins.setLong(2, hid); ins.setLong(3, c); ins.setLong(4, rNum); ins.setString(5, cls);
                            ins.addBatch();
                        }
                        ins.executeBatch();
                    }
                    conn.commit();
                    conn.setAutoCommit(true);
                    loadHallsRef[0].run();
                    loadSeatsRef[0].run();
                    showToast("Added full Row " + rTxt.charAt(0) + " (" + cls + ")");
                } catch (Exception ex) { Platform.runLater(() -> showAlert("Error", ex.getMessage())); }
            });
        });

        btnSaveCls.setOnAction(e -> {
            if (activeSeatId[0] < 0) { showAlert("Select Seat", "Click a seat on the map first."); return; }
            long sid = activeSeatId[0];
            String cls = cbClass.getValue().substring(0, 1);
            runBg(() -> {
                try {
                    java.sql.Connection conn = DBConnection.getConnection();
                    try (java.sql.PreparedStatement ps = conn.prepareStatement("UPDATE public.seat SET seat_class = ? WHERE seat_id = ?")) {
                        ps.setString(1, cls); ps.setLong(2, sid); ps.executeUpdate();
                    }
                    loadSeatsRef[0].run();
                    showToast("Seat updated to " + cls);
                } catch (Exception ex) { Platform.runLater(() -> showAlert("Error", ex.getMessage())); }
            });
        });

        btnDelSeat.setOnAction(e -> {
            if (activeSeatId[0] < 0 || !confirmAction("Delete Seat", "Delete seat #" + activeSeatId[0] + "?")) return;
            long sid = activeSeatId[0];
            runBg(() -> {
                try {
                    java.sql.Connection conn = DBConnection.getConnection();
                    try (java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM public.seat WHERE seat_id = ?")) {
                        ps.setLong(1, sid); ps.executeUpdate();
                    }
                    loadHallsRef[0].run();
                    loadSeatsRef[0].run();
                    showToast("Deleted seat #" + sid);
                } catch (Exception ex) { Platform.runLater(() -> showAlert("Cannot Delete", "Seat is linked to tickets.")); }
            });
        });

        loadHallsRef[0].run();

        HBox editorBar = new HBox(8, lblSel, new Label("Row:"), tfRow, new Label("Col:"), tfCol, new Label("Class:"), cbClass, btnAddSeat, btnAddRow, btnSaveCls, btnDelSeat);
        editorBar.setAlignment(Pos.CENTER_LEFT);

        VBox mapCard = wrapCard(new VBox(10, lblHallTitle, mapScroll, new Separator(), editorBar));
        VBox.setVgrow(mapCard, Priority.ALWAYS);

        page.getChildren().addAll(step1Card, mapCard);
        return page;
    }

    // Bookings & Seats + Multi-Seat + Multi-Snack Cart (no button truncation, no seat FK bug)
    private Node buildBookingsView() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(16));

        ComboBox<Customer> cbCustomer = combo(205);
        cbCustomer.setPromptText("Select Customer");
        cbCustomer.setItems(FXCollections.observableArrayList(cacheCustomers));
        cbCustomer.setConverter(new StringConverter<>() {
            @Override public String toString(Customer c) { return c == null ? "" : c.getCustomerId() + " - " + c.getCustomerName(); }
            @Override public Customer fromString(String s) { return null; }
        });

        ComboBox<Screening> cbScreening = combo(295);
        cbScreening.setPromptText("Select Screening");
        cbScreening.setItems(FXCollections.observableArrayList(cacheScreenings));
        cbScreening.setConverter(new StringConverter<>() {
            @Override public String toString(Screening s) {
                return s == null ? "" : s.getMovieTitle() + " | Hall " + s.getHallId() + " | " + s.getStartTime() + " ($" + s.getTicketPrice() + ")";
            }
            @Override public Screening fromString(String s) { return null; }
        });

        CheckBox chkDiscount = new CheckBox("Student 10% Off");
        chkDiscount.setMinWidth(Region.USE_PREF_SIZE);

        ComboBox<Snack> cbSnack = combo(195);
        cbSnack.setPromptText("Pick Snack");
        cbSnack.setItems(FXCollections.observableArrayList(cacheSnacks));
        cbSnack.setConverter(new StringConverter<>() {
            @Override public String toString(Snack sn) { return sn == null ? "" : sn.getSnackName() + " ($" + sn.getPrice() + ")"; }
            @Override public Snack fromString(String s) { return null; }
        });

        Spinner<Integer> spQty = new Spinner<>(1, 20, 1);
        spQty.setPrefWidth(70);

        // Multi-snack cart & Multi-seat map
        Map<Long, Integer> snackCart = new LinkedHashMap<>();
        Map<String, int[]> selectedSeats = new LinkedHashMap<>();

        Label lblCart = new Label("Snacks Cart: Empty");
        lblCart.setStyle("-fx-text-fill: #555555;");

        Label lblSeat = new Label("Seats: None");
        lblSeat.setStyle("-fx-font-weight: bold; -fx-text-fill: " + UiTheme.BURGUNDY + ";");
        Label lblTotal = new Label("Total: $0.00");
        lblTotal.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2E2424;");

        Runnable recalc = () -> {
            double unitTicket = cbScreening.getValue() != null ? cbScreening.getValue().getTicketPrice() : 0.0;
            int ticketCount = Math.max(1, selectedSeats.size());
            double ticketsSum = cbScreening.getValue() != null ? unitTicket * ticketCount : 0.0;

            double snTotal = 0.0;
            List<String> items = new ArrayList<>();
            for (Map.Entry<Long, Integer> entry : snackCart.entrySet()) {
                Snack match = cacheSnacks.stream().filter(x -> x.getSnackId() == entry.getKey()).findFirst().orElse(null);
                if (match != null) {
                    snTotal += match.getPrice() * entry.getValue();
                    items.add(entry.getValue() + "x " + match.getSnackName());
                }
            }
            lblCart.setText(items.isEmpty() ? "Snacks Cart: Empty" : "Snacks Cart: " + String.join(", ", items));
            lblSeat.setText(selectedSeats.isEmpty() ? "Seats: None" : "Seats: " + String.join(", ", selectedSeats.keySet()));

            double total = ticketsSum + snTotal;
            if (chkDiscount.isSelected()) total *= 0.9;
            lblTotal.setText(String.format(Locale.US, "Total: $%.2f", total));
        };

        Button btnAddSnack = new Button("+ Add Snack");
        UiTheme.styleLight(btnAddSnack);
        btnAddSnack.setOnAction(e -> {
            Snack sn = cbSnack.getValue();
            if (sn == null) return;
            snackCart.merge(sn.getSnackId(), spQty.getValue(), Integer::sum);
            recalc.run();
        });

        Button btnClearSnack = new Button("Clear Cart");
        UiTheme.styleLight(btnClearSnack);
        btnClearSnack.setOnAction(e -> {
            snackCart.clear();
            recalc.run();
        });

        GridPane seatGrid = new GridPane();
        seatGrid.setHgap(6);
        seatGrid.setVgap(6);
        seatGrid.setPadding(new Insets(6));

        // Loads real seats from public.seat for the selected screening's hall (exact sync with Halls & Seats!)
        Runnable refreshSeats = () -> {
            Screening sc = cbScreening.getValue();
            Platform.runLater(() -> {
                seatGrid.getChildren().clear();
                selectedSeats.clear();
                lblSeat.setText("Seats: None");
            });
            if (sc == null) return;
            runBg(() -> {
                Set<String> booked = new HashSet<>();
                List<long[]> dbSeats = new ArrayList<>();
                List<String> dbCls = new ArrayList<>();
                try {
                    booked = bookingDAO.getBookedSeatLabels(sc.getScreeningId());
                    java.sql.Connection conn = DBConnection.getConnection();
                    String sql = "SELECT seat_row_alphabet, seat_column_number, COALESCE(seat_class, 'S') "
                            + "FROM public.seat WHERE hall_id = ? ORDER BY seat_row_alphabet, seat_column_number";
                    try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setLong(1, sc.getHallId());
                        try (java.sql.ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                dbSeats.add(new long[]{rs.getLong(1), rs.getLong(2)});
                                dbCls.add(rs.getString(3).trim());
                            }
                        }
                    }
                } catch (Exception ignored) {}

                // If hall has no seats yet in DB, show default A1..D8 Standard seats
                if (dbSeats.isEmpty()) {
                    for (int r = 1; r <= 4; r++) {
                        for (int c = 1; c <= 8; c++) {
                            dbSeats.add(new long[]{r, c});
                            dbCls.add("S");
                        }
                    }
                }

                Set<String> finalBooked = booked;
                Platform.runLater(() -> {
                    seatGrid.getChildren().clear();
                    Map<Long, List<long[]>> byRow = new TreeMap<>();
                    Map<String, String> clsMap = new HashMap<>();
                    for (int i = 0; i < dbSeats.size(); i++) {
                        long[] s = dbSeats.get(i);
                        byRow.computeIfAbsent(s[0], k -> new ArrayList<>()).add(s);
                        clsMap.put(s[0] + ":" + s[1], dbCls.get(i));
                    }
                    int rIdx = 0;
                    for (Map.Entry<Long, List<long[]>> entry : byRow.entrySet()) {
                        long rowNum = entry.getKey();
                        String rLet = (rowNum >= 1 && rowNum <= 26) ? String.valueOf((char) ('A' + rowNum - 1)) : String.valueOf(rowNum);
                        Label rLbl = new Label("Row " + rLet);
                        rLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #6B5E58; -fx-padding: 0 6 0 0;");
                        seatGrid.add(rLbl, 0, rIdx);
                        entry.getValue().sort(Comparator.comparingLong(a -> a[1]));
                        int cIdx = 1;
                        for (long[] s : entry.getValue()) {
                            int colNum = (int) s[1];
                            String label = rLet + colNum;
                            String cls = clsMap.getOrDefault(rowNum + ":" + colNum, "S");
                            Button sb = new Button(label);
                            sb.setPrefSize(52, 30);
                            String normalStyle = "B".equals(cls)
                                    ? "-fx-background-color: #7A2E37; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand;"
                                    : ("A".equals(cls)
                                    ? "-fx-background-color: #E7C98F; -fx-text-fill: #2E2424; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand;"
                                    : "-fx-background-color: #EDE6DC; -fx-text-fill: #2E2424; -fx-background-radius: 6; -fx-cursor: hand;");
                            String selectedStyle = "-fx-background-color: #2E6F40; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand;";
                            if (finalBooked.contains(label)) {
                                sb.setDisable(true);
                                sb.setStyle("-fx-background-color: #B8ABA0; -fx-text-fill: #FFFFFF; -fx-background-radius: 6;");
                                Tooltip.install(sb, new Tooltip(label + " (Booked)"));
                            } else {
                                sb.setStyle(normalStyle);
                                Tooltip.install(sb, new Tooltip(label + " | Class " + cls + ("B".equals(cls) ? " (VIP)" : ("A".equals(cls) ? " (Premium)" : " (Standard)"))));
                                sb.setOnAction(ev -> {
                                    if (selectedSeats.containsKey(label)) {
                                        selectedSeats.remove(label);
                                        sb.setStyle(normalStyle);
                                    } else {
                                        selectedSeats.put(label, new int[]{(int) rowNum, colNum});
                                        sb.setStyle(selectedStyle);
                                    }
                                    recalc.run();
                                });
                            }
                            seatGrid.add(sb, cIdx++, rIdx);
                        }
                        rIdx++;
                    }
                });
            });
        };

        cbScreening.setOnAction(e -> { refreshSeats.run(); recalc.run(); });
        chkDiscount.setOnAction(e -> recalc.run());

        TableView<Booking> table = new TableView<>();
        UiTheme.styleTable(table);
        TableColumn<Booking, Object> statusCol = col("Status", "status", 80);
        statusCol.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    String s = item.toString();
                    setText(s);
                    if ("Active".equals(s)) {
                        setStyle("-fx-text-fill: #2E6F40; -fx-font-weight: bold;");
                    } else if ("Watched".equals(s)) {
                        setStyle("-fx-text-fill: #8B6B2E; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #A13D3D; -fx-font-weight: bold;");
                    }
                }
            }
        });
        table.getColumns().addAll(
                col("Booking #", "bookingId", 70),
                col("Customer", "customerName", 135),
                col("Movie", "movieTitle", 150),
                col("Seats", "seatLabel", 80),
                col("Snacks", "snacksText", 165),
                col("Total ($)", "totalPrice", 80),
                statusCol,
                col("Date / Time", "formattedTime", 130)
        );
        table.setItems(FXCollections.observableArrayList(cacheBookings));

        TextField tfSearch = field("Search booking / customer...");
        tfSearch.setPrefWidth(175);
        tfSearch.setOnKeyReleased(e -> filterBookings(table, tfSearch.getText()));

        Button btnBook = new Button("Confirm Booking");
        UiTheme.stylePrimary(btnBook);
        btnBook.setOnAction(e -> {
            Customer cu = cbCustomer.getValue();
            Screening sc = cbScreening.getValue();
            if (cu == null || sc == null) {
                showAlert("Validation", "Select both a Customer and a Screening.");
                return;
            }
            if (selectedSeats.isEmpty()) {
                showAlert("Select Seat", "Please select at least one seat from the Hall Seat Map.");
                return;
            }
            // Strict age rating entry requirement against customer birthdate
            Movie mv = cacheMovies.stream().filter(m -> m.getMovieId() == sc.getMovieId()).findFirst().orElse(null);
            if (mv != null && mv.getAgeRate() > 0 && cu.getBirthdate() != null) {
                int age = java.time.Period.between(cu.getBirthdate(), LocalDate.now()).getYears();
                if (age < mv.getAgeRate()) {
                    showAlert("Entry Denied (Age Restriction)",
                            cu.getCustomerName() + " is " + age + " years old.\n'" + mv.getTitle()
                                    + "' requires a minimum age of +" + mv.getAgeRate() + ".\nBooking blocked.");
                    return;
                }
            }
            double unitTicket = sc.getTicketPrice();
            double ticketsSum = unitTicket * selectedSeats.size();
            double snTotal = 0.0;
            for (Map.Entry<Long, Integer> entry : snackCart.entrySet()) {
                Snack match = cacheSnacks.stream().filter(x -> x.getSnackId() == entry.getKey()).findFirst().orElse(null);
                if (match != null) snTotal += match.getPrice() * entry.getValue();
            }
            double total = ticketsSum + snTotal;
            if (chkDiscount.isSelected()) total *= 0.9;
            double finalTotal = Math.round(total * 100.0) / 100.0;

            Map<Long, Integer> cartCopy = new LinkedHashMap<>(snackCart);
            List<int[]> seatsCopy = new ArrayList<>(selectedSeats.values());

            btnBook.setDisable(true);
            runBg(() -> {
                try {
                    long newId = bookingDAO.createFullBooking(cu.getCustomerId(), sc.getScreeningId(),
                            sc.getHallId(), seatsCopy, unitTicket, cartCopy, finalTotal);
                    cacheBookings = bookingDAO.getAll();
                    cacheSnacks = snackDAO.getAll();
                    Platform.runLater(() -> {
                        btnBook.setDisable(false);
                        snackCart.clear();
                        selectedSeats.clear();
                        filterBookings(table, tfSearch.getText());
                        recalc.run();
                        refreshSeats.run();
                    });
                    showToast("Booking #" + newId + " confirmed!");
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        btnBook.setDisable(false);
                        showAlert("Booking Error", ex.getMessage());
                    });
                }
            });
        });

        Button btnTicket = new Button("Print Ticket");
        UiTheme.styleSecondary(btnTicket);
        btnTicket.setOnAction(e -> {
            Booking sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showAlert("Select Booking", "Select a booking row to print its ticket.");
                return;
            }
            runBg(() -> {
                try {
                    ReportManager.openTicketReceipt(sel.getBookingId());
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Ticket Error", ex.getMessage()));
                }
            });
        });

        Button btnInvoice = new Button("Print Invoice");
        UiTheme.styleLight(btnInvoice);
        btnInvoice.setOnAction(e -> {
            Booking sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showAlert("Select Booking", "Select a booking row to print its invoice.");
                return;
            }
            runBg(() -> {
                try {
                    ReportManager.openBookingInvoice(sel.getBookingId());
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Invoice Error", ex.getMessage()));
                }
            });
        });

        Label bkStats = new Label("");
        bkStats.setStyle("-fx-text-fill: #6B5E58; -fx-font-size: 12px; -fx-font-weight: bold;");

        Runnable refreshStats = () -> {
            long activeCnt = cacheBookings.stream().filter(b -> "Active".equals(b.getStatus())).count();
            long watchedCnt = cacheBookings.stream().filter(b -> "Watched".equals(b.getStatus())).count();
            long cancelledCnt = cacheBookings.stream().filter(b -> "Cancelled".equals(b.getStatus())).count();
            double validSum = cacheBookings.stream().filter(Booking::isActive).mapToDouble(Booking::getTotalPrice).sum();
            bkStats.setText(String.format(Locale.US, "Active: %d   |   Watched: %d   |   Cancelled: %d   |   Total (Valid): $%.2f", activeCnt, watchedCnt, cancelledCnt, validSum));
        };
        refreshStats.run();

        ComboBox<String> cbStatus = combo(115);
        cbStatus.setItems(FXCollections.observableArrayList("Active", "Watched", "Cancelled"));
        cbStatus.setValue("Active");
        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel != null) cbStatus.setValue(sel.getStatus());
        });

        Button btnSetStatus = new Button("Set Status");
        UiTheme.styleSecondary(btnSetStatus);
        Tooltip.install(btnSetStatus, new Tooltip("Set booking status to Active, Watched, or Cancelled"));
        btnSetStatus.setOnAction(e -> {
            Booking sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showAlert("Select Booking", "Select a booking row first to change its status.");
                return;
            }
            String newStatus = cbStatus.getValue();
            if (newStatus == null || newStatus.isEmpty()) return;
            String prevOverride = sel.getStatusOverride();
            boolean prevActive = sel.isActive();
            // Instant real-time UI update
            sel.setStatusOverride(newStatus);
            table.refresh();
            refreshStats.run();
            runBg(() -> {
                try {
                    bookingDAO.setBookingStatus(sel.getBookingId(), newStatus);
                    Platform.runLater(refreshSeats);
                    showToast("Booking #" + sel.getBookingId() + " set to " + newStatus + "!");
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        sel.setStatusOverride(prevOverride);
                        sel.setActive(prevActive);
                        table.refresh();
                        refreshStats.run();
                        showAlert("Error", ex.getMessage());
                    });
                }
            });
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Booking sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && confirmAction("Delete Booking", "Permanently delete Booking #" + sel.getBookingId() + "?")) {
                cacheBookings.remove(sel);
                filterBookings(table, tfSearch.getText());
                refreshStats.run();
                runBg(() -> {
                    try {
                        bookingDAO.delete(sel.getBookingId());
                        Platform.runLater(refreshSeats);
                        showToast("Booking deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> {
                            showAlert("Error", ex.getMessage());
                        });
                    }
                });
            }
        });

        HBox row1 = new HBox(10, cbCustomer, cbScreening, chkDiscount);
        row1.setAlignment(Pos.CENTER_LEFT);
        HBox row2 = new HBox(10, cbSnack, spQty, btnAddSnack, btnClearSnack, lblCart);
        row2.setAlignment(Pos.CENTER_LEFT);
        HBox row3 = new HBox(8, lblSeat, lblTotal, btnBook, btnTicket, btnInvoice, cbStatus, btnSetStatus, btnDel, tfSearch);
        row3.setAlignment(Pos.CENTER_LEFT);

        Label screenDir = new Label("SCREEN");
        screenDir.setMaxWidth(480);
        screenDir.setAlignment(Pos.CENTER);
        screenDir.setStyle("-fx-background-color: #2E2424; -fx-text-fill: #C9A15C; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 5 0 5 0; -fx-background-radius: 14 14 4 4;");

        Label mapLegend = new Label("Cream = S (Standard)   •   Gold = A (Premium)   •   Burgundy = B (VIP)   •   Green = Selected   •   Gray = Booked");
        mapLegend.setStyle("-fx-text-fill: #6B5E58; -fx-font-size: 11px;");

        VBox seatWrap = new VBox(6, screenDir, mapLegend, seatGrid);
        seatWrap.setAlignment(Pos.CENTER);

        VBox seatCard = wrapCard(seatWrap);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(
                helpNote("1) Pick Customer & Screening.  2) Click seats (age check applies automatically).  3) Add snacks & discount, then Confirm Booking."),
                row1, row2, row3, seatCard, bkStats, table);
        return box;
    }

    private void filterBookings(TableView<Booking> table, String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        List<Booking> list = s.isEmpty() ? cacheBookings : cacheBookings.stream()
                .filter(b -> String.valueOf(b.getBookingId()).contains(s)
                        || b.getCustomerName().toLowerCase().contains(s)
                        || b.getMovieTitle().toLowerCase().contains(s)
                        || b.getSeatLabel().toLowerCase().contains(s))
                .collect(Collectors.toList());
        table.setItems(FXCollections.observableArrayList(list));
    }

    // Customers view
    private Node buildCustomersView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Customer> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                col("ID", "customerId", 60),
                col("Name", "customerName", 200),
                col("Gender", "gender", 90),
                col("Age", "age", 60),
                col("Birthdate", "birthdate", 120),
                col("Phone", "customerPhone", 155)
        );
        table.setItems(FXCollections.observableArrayList(cacheCustomers));

        TextField tfSearch = field("Search name/phone...");
        tfSearch.setPrefWidth(220);
        TextField tfName = field("Customer Name");
        ComboBox<String> cbGender = combo(105);
        cbGender.setItems(FXCollections.observableArrayList("male", "female"));
        cbGender.setValue("male");
        DatePicker dpBirth = new DatePicker(LocalDate.of(2000, 1, 1));
        UiTheme.styleInput(dpBirth);
        TextField tfPhone = field("Phone");

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel != null) {
                tfName.setText(sel.getCustomerName());
                cbGender.setValue(sel.getGender());
                if (sel.getBirthdate() != null) dpBirth.setValue(sel.getBirthdate());
                tfPhone.setText(sel.getCustomerPhone());
            }
        });

        Button btnAdd = new Button("Add");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            if (tfName.getText().trim().isEmpty()) {
                showAlert("Validation", "Customer name is required.");
                return;
            }
            if (dpBirth.getValue() == null || dpBirth.getValue().isAfter(LocalDate.now())) {
                showAlert("Validation", "Please enter a valid past birthdate.");
                return;
            }
            Customer cu = new Customer(0, tfName.getText().trim(), cbGender.getValue(), dpBirth.getValue(), tfPhone.getText().trim());
            runBg(() -> {
                try {
                    customerDAO.insert(cu);
                    cacheCustomers = customerDAO.getAll();
                    Platform.runLater(() -> filterCustomers(table, tfSearch.getText()));
                    showToast("Customer added!");
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                }
            });
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Customer sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            sel.setCustomerName(tfName.getText().trim());
            sel.setGender(cbGender.getValue());
            sel.setBirthdate(dpBirth.getValue());
            sel.setCustomerPhone(tfPhone.getText().trim());
            runBg(() -> {
                try {
                    customerDAO.update(sel);
                    cacheCustomers = customerDAO.getAll();
                    cacheBookings = bookingDAO.getAll();
                    Platform.runLater(() -> filterCustomers(table, tfSearch.getText()));
                    showToast("Customer updated!");
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                }
            });
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Customer sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && confirmAction("Delete Customer", "Delete customer '" + sel.getCustomerName() + "'?")) {
                runBg(() -> {
                    try {
                        customerDAO.delete(sel.getCustomerId());
                        cacheCustomers = customerDAO.getAll();
                        Platform.runLater(() -> filterCustomers(table, tfSearch.getText()));
                        showToast("Customer deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "Customer has existing bookings."));
                    }
                });
            }
        });

        tfSearch.setOnKeyReleased(e -> filterCustomers(table, tfSearch.getText()));

        HBox form = new HBox(8, tfName, cbGender, dpBirth, tfPhone, btnAdd, btnUpdate, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(
                helpNote("Register or update customers. Age is calculated automatically from birthdate and checked during booking."),
                tfSearch, form, table);
        return box;
    }

    private void filterCustomers(TableView<Customer> table, String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        List<Customer> list = s.isEmpty() ? cacheCustomers : cacheCustomers.stream()
                .filter(c -> (c.getCustomerName() != null && c.getCustomerName().toLowerCase().contains(s))
                        || (c.getCustomerPhone() != null && c.getCustomerPhone().contains(s)))
                .collect(Collectors.toList());
        table.setItems(FXCollections.observableArrayList(list));
    }

    // Clerks view (with Shift Period, Monthly Salary, Search, Add / Update / Delete)
    private Node buildClerksView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Clerk> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                col("ID", "clerkId", 55),
                col("Name", "clerkName", 170),
                col("Gender", "clerkGender", 80),
                col("Address", "clerkAddress", 190),
                col("Birthdate", "clerkBirthDate", 110),
                col("Work Shift", "shiftPeriod", 130),
                col("Salary ($/mo)", "monthlySalary", 105)
        );
        table.setItems(FXCollections.observableArrayList(cacheClerks));

        TextField tfSearch = field("Search clerk name/address...");
        tfSearch.setPrefWidth(220);

        TextField tfName = field("Clerk Name");
        ComboBox<String> cbGender = combo(105);
        cbGender.setItems(FXCollections.observableArrayList("male", "female"));
        cbGender.setValue("male");
        TextField tfAddr = field("Address");
        tfAddr.setPrefWidth(160);
        DatePicker dpBirth = new DatePicker(LocalDate.of(1998, 1, 1));
        UiTheme.styleInput(dpBirth);
        TextField tfShift = field("Shift 08:00");
        tfShift.setPrefWidth(95);
        TextField tfSalary = field("Salary ($)");
        tfSalary.setPrefWidth(95);

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel != null) {
                tfName.setText(sel.getClerkName());
                cbGender.setValue(sel.getClerkGender());
                tfAddr.setText(sel.getClerkAddress());
                if (sel.getClerkBirthDate() != null) dpBirth.setValue(sel.getClerkBirthDate());
                if (sel.getShift() != null) tfShift.setText(sel.getShift().withSecond(0).toString());
                tfSalary.setText(String.format("%.2f", sel.getMonthlySalary()));
            }
        });

        tfSearch.setOnKeyReleased(e -> {
            String q = tfSearch.getText().trim().toLowerCase();
            List<Clerk> list = q.isEmpty() ? cacheClerks : cacheClerks.stream()
                    .filter(c -> c.getClerkName().toLowerCase().contains(q) || c.getClerkAddress().toLowerCase().contains(q))
                    .collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(list));
        });

        Button btnAdd = new Button("Add");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            if (tfName.getText().trim().isEmpty()) {
                showAlert("Validation", "Clerk name is required.");
                return;
            }
            Double salaryVal = null;
            String salTxt = tfSalary.getText().trim();
            if (!salTxt.isEmpty()) {
                try {
                    salaryVal = Double.parseDouble(salTxt);
                    if (salaryVal < 0) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    showAlert("Input Error", "Salary must be a valid non-negative number.");
                    return;
                }
            }
            try {
                Clerk ck = new Clerk(0, tfName.getText().trim(), cbGender.getValue(), tfAddr.getText().trim(),
                        dpBirth.getValue(), LocalTime.parse(tfShift.getText().trim()), salaryVal);
                runBg(() -> {
                    try {
                        clerkDAO.insert(ck);
                        cacheClerks = clerkDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheClerks)));
                        showToast("Clerk added!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Shift time must be HH:MM (e.g. 08:00).");
            }
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Clerk sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            Double salaryVal = null;
            String salTxt = tfSalary.getText().trim();
            if (!salTxt.isEmpty()) {
                try {
                    salaryVal = Double.parseDouble(salTxt);
                    if (salaryVal < 0) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    showAlert("Input Error", "Salary must be a valid non-negative number.");
                    return;
                }
            }
            try {
                sel.setClerkName(tfName.getText().trim());
                sel.setClerkGender(cbGender.getValue());
                sel.setClerkAddress(tfAddr.getText().trim());
                sel.setClerkBirthDate(dpBirth.getValue());
                sel.setShift(LocalTime.parse(tfShift.getText().trim()));
                sel.setSalary(salaryVal);
                runBg(() -> {
                    try {
                        clerkDAO.update(sel);
                        cacheClerks = clerkDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheClerks)));
                        showToast("Clerk updated!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Shift time must be HH:MM (e.g. 08:00).");
            }
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Clerk sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && confirmAction("Delete Clerk", "Delete clerk '" + sel.getClerkName() + "'?")) {
                runBg(() -> {
                    try {
                        clerkDAO.delete(sel.getClerkId());
                        cacheClerks = clerkDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheClerks)));
                        showToast("Clerk deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfName, cbGender, tfAddr, dpBirth, tfShift, tfSalary, btnAdd, btnUpdate, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(
                helpNote("Manage cinema staff, shifts (HH:MM), and custom monthly salaries ($/mo). Leave Salary empty to use the shift default."),
                tfSearch, form, table);
        return box;
    }

    // Snacks view
    private Node buildSnacksView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Snack> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                col("ID", "snackId", 65),
                col("Snack Name", "snackName", 240),
                col("Category", "category", 150),
                col("Price ($)", "price", 110)
        );
        table.setItems(FXCollections.observableArrayList(cacheSnacks));

        TextField tfSearch = field("Search snack...");
        tfSearch.setPrefWidth(260);
        TextField tfName = field("Snack Name");
        tfName.setPrefWidth(220);
        TextField tfCat = field("Category");
        tfCat.setPrefWidth(140);
        TextField tfPrice = field("Price ($)");
        tfPrice.setPrefWidth(100);

        tfSearch.setOnKeyReleased(e -> {
            String q = tfSearch.getText().trim().toLowerCase();
            List<Snack> list = q.isEmpty() ? cacheSnacks : cacheSnacks.stream()
                    .filter(s -> s.getSnackName().toLowerCase().contains(q)
                            || (s.getCategory() != null && s.getCategory().toLowerCase().contains(q)))
                    .collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(list));
        });

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel != null) {
                tfName.setText(sel.getSnackName());
                tfCat.setText(sel.getCategory());
                tfPrice.setText(String.valueOf(sel.getPrice()));
            }
        });

        Button btnAdd = new Button("Add");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            try {
                Snack s = new Snack(0, tfName.getText().trim(), tfCat.getText().trim(), Double.parseDouble(tfPrice.getText().trim()));
                runBg(() -> {
                    try {
                        snackDAO.insert(s);
                        cacheSnacks = snackDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheSnacks)));
                        showToast("Snack added!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Enter a valid number for price.");
            }
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Snack sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                sel.setSnackName(tfName.getText().trim());
                sel.setCategory(tfCat.getText().trim());
                sel.setPrice(Double.parseDouble(tfPrice.getText().trim()));
                runBg(() -> {
                    try {
                        snackDAO.update(sel);
                        cacheSnacks = snackDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheSnacks)));
                        showToast("Snack updated!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Invalid price.");
            }
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Snack sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && confirmAction("Delete Snack", "Delete snack '" + sel.getSnackName() + "'?")) {
                runBg(() -> {
                    try {
                        snackDAO.delete(sel.getSnackId());
                        cacheSnacks = snackDAO.getAll();
                        Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(cacheSnacks)));
                        showToast("Snack deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "Snack is linked to existing orders."));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfName, tfCat, tfPrice, btnAdd, btnUpdate, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(
                helpNote("Manage concession snacks and prices. Updated prices appear immediately inside the Bookings snack cart."),
                tfSearch, form, table);
        return box;
    }

    // Reports view (All 7 JasperReports + Quick Ticket/Invoice + FileChooser Save)
    private Node buildReportsView() {
        VBox wrap = new VBox(14);
        wrap.setPadding(new Insets(20));

        ComboBox<Booking> cbBk = combo(360);
        cbBk.setPromptText("Select Booking...");
        cbBk.setItems(FXCollections.observableArrayList(cacheBookings));
        cbBk.setConverter(new StringConverter<>() {
            @Override public String toString(Booking b) {
                return b == null ? "" : "#" + b.getBookingId() + " - " + b.getCustomerName() + " | " + b.getMovieTitle() + " ($" + b.getTotalPrice() + ")";
            }
            @Override public Booking fromString(String s) { return null; }
        });
        if (!cacheBookings.isEmpty()) cbBk.setValue(cacheBookings.get(0));

        Button btnTk = new Button("Print Ticket");
        UiTheme.stylePrimary(btnTk);
        btnTk.setOnAction(e -> {
            Booking b = cbBk.getValue();
            if (b == null) return;
            runBg(() -> {
                try { ReportManager.openTicketReceipt(b.getBookingId()); }
                catch (Exception ex) { Platform.runLater(() -> showAlert("Ticket Error", ex.getMessage())); }
            });
        });

        Button btnInv = new Button("Print Invoice");
        UiTheme.styleSecondary(btnInv);
        btnInv.setOnAction(e -> {
            Booking b = cbBk.getValue();
            if (b == null) return;
            runBg(() -> {
                try { ReportManager.openBookingInvoice(b.getBookingId()); }
                catch (Exception ex) { Platform.runLater(() -> showAlert("Invoice Error", ex.getMessage())); }
            });
        });

        HBox quickTicket = new HBox(10, new Label("Ticket & Invoice:"), cbBk, btnTk, btnInv);
        quickTicket.setAlignment(Pos.CENTER_LEFT);
        UiTheme.styleCard(quickTicket);

        wrap.getChildren().addAll(
                helpNote("Choose a booking to print its Ticket or Invoice, or preview/export any SQL report below to PDF using JasperReports."),
                quickTicket,
                reportCard("Bookings & Revenue Report", "All bookings, customer names, totals, and grand revenue.",
                        "/reports/bookings_report.jrxml", "bookings_report.pdf"),
                reportCard("Revenue by Movie Report", "Tickets sold and box office revenue grouped per movie.",
                        "/reports/movie_revenue_report.jrxml", "movie_revenue_report.pdf"),
                reportCard("Daily Screenings Schedule", "Showtimes, halls, formats, and ticket prices.",
                        "/reports/schedule_report.jrxml", "schedule_report.pdf"),
                reportCard("Movies Catalog Report", "Full movie list with categories, directors, years, and average rating.",
                        "/reports/movies_report.jrxml", "movies_report.pdf"),
                reportCard("Snacks Menu & Sales Report", "Snack items, categories, prices, and concession sales summary.",
                        "/reports/snacks_report.jrxml", "snacks_report.pdf")
        );
        ScrollPane sp = new ScrollPane(wrap);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color: transparent;");
        return sp;
    }

    private HBox reportCard(String title, String desc, String jrxml, String defaultName) {
        VBox info = new VBox(4);
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2E2424;");
        Label d = new Label(desc);
        d.setStyle("-fx-text-fill: #6B5E58;");
        info.getChildren().addAll(t, d);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnPreview = new Button("Preview & Print");
        UiTheme.stylePrimary(btnPreview);
        btnPreview.setOnAction(e -> runBg(() -> {
            try {
                ReportManager.openReport(jrxml, title);
            } catch (Exception ex) {
                Platform.runLater(() -> showAlert("Report Error", ex.getMessage()));
            }
        }));

        Button btnExport = new Button("Save PDF...");
        UiTheme.styleSecondary(btnExport);
        btnExport.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Save PDF Report");
            fc.setInitialFileName(defaultName);
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            File file = fc.showSaveDialog(mainStage);
            if (file == null) return;
            runBg(() -> {
                try {
                    ReportManager.exportPdf(jrxml, file.getAbsolutePath());
                    showToast("Saved: " + file.getName());
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Export Error", ex.getMessage()));
                }
            });
        });

        HBox card = new HBox(12, info, spacer, btnPreview, btnExport);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPrefWidth(860);
        UiTheme.styleCard(card);
        return card;
    }

    private <T> TableColumn<T, Object> col(String title, String prop, double width) {
        TableColumn<T, Object> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        c.setPrefWidth(width);
        if (title.contains("($)")) {
            c.setCellFactory(tc -> new TableCell<>() {
                @Override
                protected void updateItem(Object item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else if (item instanceof Number) {
                        setText(String.format(Locale.US, "$%.2f", ((Number) item).doubleValue()));
                        setAlignment(Pos.CENTER_RIGHT);
                    } else {
                        setText(item.toString());
                    }
                }
            });
        }
        return c;
    }

    private TextField field(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefWidth(125);
        UiTheme.styleInput(tf);
        return tf;
    }

    private <T> ComboBox<T> combo(double width) {
        ComboBox<T> cb = new ComboBox<>();
        cb.setPrefWidth(width);
        UiTheme.styleInput(cb);
        return cb;
    }

    private Screening findHallConflict(Long ignoreId, long hallId, LocalTime st, LocalTime en) {
        if (!en.isAfter(st)) return null;
        for (Screening s : cacheScreenings) {
            if (ignoreId != null && s.getScreeningId() == ignoreId) continue;
            if (s.getHallId() != hallId || s.getStartTime() == null || s.getEndTime() == null) continue;
            if (s.getEndTime().isAfter(s.getStartTime()) && st.isBefore(s.getEndTime()) && en.isAfter(s.getStartTime())) {
                return s;
            }
        }
        return null;
    }

    private boolean confirmAction(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(title);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private void showAlert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
