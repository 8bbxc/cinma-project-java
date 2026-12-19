package com.ycinma;

import com.ycinma.dao.*;
import com.ycinma.db.DBConnection;
import com.ycinma.model.*;
import com.ycinma.report.ReportManager;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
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
    private Label statusLabel;
    private Label toastLabel;
    private Button activeNav;

    private final MovieDAO movieDAO = new MovieDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final SnackDAO snackDAO = new SnackDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final ScreeningDAO screeningDAO = new ScreeningDAO();
    private final ClerkDAO clerkDAO = new ClerkDAO();

    // In-memory cache for instant tab switching
    private List<Movie> cacheMovies;
    private List<Screening> cacheScreenings;
    private List<Customer> cacheCustomers;
    private List<Clerk> cacheClerks;
    private List<Snack> cacheSnacks;
    private List<Booking> cacheBookings;
    private List<Long> cacheHalls;

    @Override
    public void start(Stage stage) {
        Locale.setDefault(Locale.US);
        this.mainStage = stage;

        root = new BorderPane();
        root.setLeft(buildSidebar());
        root.setTop(buildTopBar());
        root.setCenter(buildDashboardView());

        Scene scene = new Scene(root, 1260, 780);
        scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());

        stage.setTitle("YCinema Management System");
        stage.setScene(scene);
        stage.show();

        checkDbAsync();
    }

    private void checkDbAsync() {
        runBg(() -> {
            boolean ok = DBConnection.testConnection();
            Platform.runLater(() -> {
                statusLabel.setText(ok ? "Database: Connected" : "Database: Offline (check .env)");
                statusLabel.setStyle(ok
                        ? "-fx-text-fill: #2E6F40; -fx-font-weight: bold;"
                        : "-fx-text-fill: #A13D3D; -fx-font-weight: bold;");
            });
        });
    }

    private void runBg(Runnable task) {
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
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
        box.setPrefWidth(225);
        box.getStyleClass().add("sidebar");

        HBox brand = new HBox(10);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 0, 12, 4));
        try {
            ImageView logo = new ImageView(new Image(getClass().getResourceAsStream("/images/logo.png")));
            logo.setFitWidth(40);
            logo.setFitHeight(40);
            brand.getChildren().add(logo);
        } catch (Exception ignored) {}

        VBox titles = new VBox(1);
        Label t = new Label("YCinema");
        t.getStyleClass().add("brand-title");
        Label s = new Label("Cinema System");
        s.getStyleClass().add("brand-sub");
        titles.getChildren().addAll(t, s);
        brand.getChildren().add(titles);

        Button btnDash = navButton("Dashboard", () -> switchView("Dashboard", buildDashboardView()));
        Button btnMovies = navButton("Movies", () -> switchView("Movies", buildMoviesView()));
        Button btnScreenings = navButton("Screenings", () -> switchView("Screenings", buildScreeningsView()));
        Button btnBookings = navButton("Bookings & Seats", () -> switchView("Bookings & Seats", buildBookingsView()));
        Button btnCustomers = navButton("Customers", () -> switchView("Customers", buildCustomersView()));
        Button btnClerks = navButton("Clerks", () -> switchView("Clerks", buildClerksView()));
        Button btnSnacks = navButton("Snacks", () -> switchView("Snacks", buildSnacksView()));
        Button btnReports = navButton("Reports (PDF)", () -> switchView("Reports & Printing", buildReportsView()));
        Button btnAbout = navButton("Team & DB Info", () -> switchView("Team & Database Info", buildAboutView()));

        setActive(btnDash);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label team = new Label("Team: Yazan, Yaman, Baraa");
        team.setStyle("-fx-text-fill: #B8ABA0; -fx-font-size: 11px; -fx-padding: 6 4 0 6;");

        box.getChildren().addAll(brand, btnDash, btnMovies, btnScreenings, btnBookings,
                btnCustomers, btnClerks, btnSnacks, btnReports, btnAbout, spacer, team);
        return box;
    }

    private Button navButton(String text, Runnable action) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.getStyleClass().add("nav-btn");
        b.setOnAction(e -> {
            setActive(b);
            action.run();
        });
        return b;
    }

    private void setActive(Button btn) {
        if (activeNav != null) {
            activeNav.getStyleClass().remove("nav-btn-active");
        }
        activeNav = btn;
        btn.getStyleClass().add("nav-btn-active");
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("top-bar");
        pageTitle = new Label("Dashboard");
        pageTitle.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        toastLabel = new Label("");
        toastLabel.setVisible(false);
        toastLabel.setStyle("-fx-background-color: #2E6F40; -fx-text-fill: white; -fx-padding: 4 12 4 12; -fx-background-radius: 4; -fx-font-weight: bold;");

        statusLabel = new Label("Connecting...");
        statusLabel.setStyle("-fx-text-fill: #8A6D3B; -fx-font-weight: bold;");

        bar.getChildren().addAll(pageTitle, spacer, toastLabel, statusLabel);
        return bar;
    }

    private void styleTable(TableView<?> table) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void switchView(String title, Node content) {
        pageTitle.setText(title);
        root.setCenter(content);
    }

    // Dashboard view
    private Node buildDashboardView() {
        VBox box = new VBox(16);
        box.setPadding(new Insets(20));

        try {
            ImageView banner = new ImageView(new Image(getClass().getResourceAsStream("/images/cinema_banner.png")));
            banner.setFitWidth(960);
            banner.setPreserveRatio(true);
            box.getChildren().add(banner);
        } catch (Exception ignored) {}

        Label vMovies = new Label("...");
        Label vCust = new Label("...");
        Label vBook = new Label("...");
        Label vRev = new Label("...");
        Label vScreen = new Label("...");

        HBox stats = new HBox(14,
                statCard("Movies", vMovies),
                statCard("Screenings", vScreen),
                statCard("Customers", vCust),
                statCard("Bookings", vBook),
                statCard("Revenue", vRev)
        );

        Button qBook = new Button("+ New Booking");
        qBook.getStyleClass().add("btn-primary");
        qBook.setOnAction(e -> switchView("Bookings & Seats", buildBookingsView()));

        Button qMovie = new Button("+ Add Movie");
        qMovie.getStyleClass().add("btn-secondary");
        qMovie.setOnAction(e -> switchView("Movies", buildMoviesView()));

        Button qPrint = new Button("Print Revenue PDF");
        qPrint.getStyleClass().add("btn-light");
        qPrint.setOnAction(e -> runBg(() -> {
            try {
                ReportManager.openReport("/reports/bookings_report.jrxml", "Bookings & Revenue");
            } catch (Exception ex) {
                Platform.runLater(() -> showAlert("Report Error", ex.getMessage()));
            }
        }));

        Button qRef = new Button("Refresh");
        qRef.getStyleClass().add("btn-light");
        qRef.setOnAction(e -> switchView("Dashboard", buildDashboardView()));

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
        movieChart.setPrefHeight(240);
        movieChart.setPrefWidth(460);

        PieChart snackChart = new PieChart();
        snackChart.setTitle("Snacks by Category");
        snackChart.setAnimated(false);
        snackChart.setPrefHeight(240);
        snackChart.setPrefWidth(460);

        HBox charts = new HBox(16, wrapCard(movieChart), wrapCard(snackChart));

        TableView<Booking> recentTable = new TableView<>();
        styleTable(recentTable);
        recentTable.setPrefHeight(180);
        recentTable.getColumns().addAll(
                col("Booking #", "bookingId", 90),
                col("Customer ID", "customerId", 110),
                col("Ticket ID", "ticketId", 100),
                col("Total ($)", "totalPrice", 110),
                col("Time", "timestamp", 200)
        );
        VBox recentCard = wrapCard(new VBox(8, new Label("Recent Bookings"), recentTable));

        box.getChildren().addAll(stats, quickBar, charts, recentCard);

        runBg(() -> {
            try {
                double[] counts = bookingDAO.getDashboardCounts();
                Map<String, Integer> mGroups = bookingDAO.countByGroup("movie", "catigory");
                Map<String, Integer> sGroups = bookingDAO.countByGroup("snack", "catigory");
                if (cacheBookings == null) cacheBookings = bookingDAO.getAll();
                List<Booking> recent = cacheBookings.size() > 5
                        ? cacheBookings.subList(cacheBookings.size() - 5, cacheBookings.size()) : cacheBookings;
                Platform.runLater(() -> {
                    vMovies.setText(String.valueOf((int) counts[0]));
                    vScreen.setText(String.valueOf((int) counts[1]));
                    vCust.setText(String.valueOf((int) counts[2]));
                    vBook.setText(String.valueOf((int) counts[3]));
                    vRev.setText(String.format(Locale.US, "$%.2f", counts[4]));

                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    mGroups.forEach((k, v) -> series.getData().add(new XYChart.Data<>(k, v)));
                    movieChart.getData().setAll(series);

                    snackChart.setData(FXCollections.observableArrayList(
                            sGroups.entrySet().stream()
                                    .map(e -> new PieChart.Data(e.getKey() + " (" + e.getValue() + ")", e.getValue()))
                                    .collect(Collectors.toList())
                    ));
                    recentTable.setItems(FXCollections.observableArrayList(recent));
                });
            } catch (Exception ignored) {}
        });

        ScrollPane sp = new ScrollPane(box);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color: transparent;");
        return sp;
    }

    private VBox wrapCard(Node content) {
        VBox card = new VBox(content);
        card.getStyleClass().add("card");
        return card;
    }

    private VBox statCard(String label, Label valueLbl) {
        VBox card = new VBox(4);
        card.setPrefWidth(180);
        card.getStyleClass().add("card");
        valueLbl.getStyleClass().add("stat-value");
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        card.getChildren().addAll(valueLbl, l);
        return card;
    }

    // Movies view (Add / Update / Delete / Search)
    private Node buildMoviesView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Movie> table = new TableView<>();
        styleTable(table);
        table.getColumns().addAll(
                col("ID", "movieId", 55),
                col("Title", "title", 190),
                col("Category", "category", 100),
                col("Director", "director", 145),
                col("Language", "language", 90),
                col("Year", "releaseYear", 65),
                col("Rating", "averageRating", 65)
        );

        TextField tfSearch = field("Search movie...");
        TextField tfTitle = field("Title");
        TextField tfCat = field("Category");
        TextField tfDir = field("Director");
        TextField tfLang = field("Language");
        TextField tfYear = field("Year");
        tfYear.setPrefWidth(75);
        TextField tfRate = field("Rating");
        tfRate.setPrefWidth(75);

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel != null) {
                tfTitle.setText(sel.getTitle());
                tfCat.setText(sel.getCategory());
                tfDir.setText(sel.getDirector());
                tfLang.setText(sel.getLanguage());
                tfYear.setText(String.valueOf(sel.getReleaseYear()));
                tfRate.setText(String.valueOf(sel.getAverageRating()));
            }
        });

        Button btnAdd = new Button("Add");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            if (tfTitle.getText().trim().isEmpty() || tfDir.getText().trim().isEmpty()) {
                showAlert("Validation", "Title and Director are required.");
                return;
            }
            try {
                long yr = tfYear.getText().trim().isEmpty() ? 2026 : Long.parseLong(tfYear.getText().trim());
                double rt = tfRate.getText().trim().isEmpty() ? 7.5 : Double.parseDouble(tfRate.getText().trim());
                Movie m = new Movie(0, tfCat.getText().trim(), tfDir.getText().trim(), tfTitle.getText().trim(), "",
                        tfDir.getText().trim(), tfLang.getText().trim(), 120, 13, "Studio", rt, yr);
                runBg(() -> {
                    try {
                        movieDAO.insert(m);
                        cacheMovies = null;
                        loadMoviesAsync(table, tfSearch.getText());
                        showToast("Movie added!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Year and Rating must be valid numbers.");
            }
        });

        Button btnUpdate = new Button("Update");
        btnUpdate.getStyleClass().add("btn-secondary");
        btnUpdate.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showAlert("Select Row", "Select a movie from the table to update.");
                return;
            }
            try {
                sel.setTitle(tfTitle.getText().trim());
                sel.setCategory(tfCat.getText().trim());
                sel.setDirector(tfDir.getText().trim());
                sel.setLanguage(tfLang.getText().trim());
                sel.setReleaseYear(Long.parseLong(tfYear.getText().trim()));
                sel.setAverageRating(Double.parseDouble(tfRate.getText().trim()));
                runBg(() -> {
                    try {
                        movieDAO.update(sel);
                        cacheMovies = null;
                        loadMoviesAsync(table, tfSearch.getText());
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
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                runBg(() -> {
                    try {
                        movieDAO.delete(sel.getMovieId());
                        cacheMovies = null;
                        loadMoviesAsync(table, tfSearch.getText());
                        showToast("Movie deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "This movie is linked to existing screenings."));
                    }
                });
            }
        });

        tfSearch.setOnKeyReleased(e -> loadMoviesAsync(table, tfSearch.getText()));
        loadMoviesAsync(table, "");

        HBox form = new HBox(8, tfTitle, tfCat, tfDir, tfLang, tfYear, tfRate, btnAdd, btnUpdate, btnDel);
        HBox searchBar = new HBox(8, tfSearch);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(searchBar, form, table);
        return box;
    }

    private void loadMoviesAsync(TableView<Movie> table, String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        runBg(() -> {
            try {
                if (cacheMovies == null) cacheMovies = movieDAO.getAll();
                List<Movie> list = cacheMovies;
                if (!s.isEmpty()) {
                    list = list.stream()
                            .filter(m -> (m.getTitle() != null && m.getTitle().toLowerCase().contains(s))
                                    || (m.getDirector() != null && m.getDirector().toLowerCase().contains(s))
                                    || (m.getCategory() != null && m.getCategory().toLowerCase().contains(s)))
                            .collect(Collectors.toList());
                }
                List<Movie> out = list;
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(out)));
            } catch (Exception ignored) {}
        });
    }

    // Screenings view (Movie ComboBox by title + Hall ComboBox)
    private Node buildScreeningsView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Screening> table = new TableView<>();
        styleTable(table);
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
        loadScreeningsAsync(table);

        ComboBox<Movie> cbMovie = new ComboBox<>();
        cbMovie.setPromptText("Select Movie");
        cbMovie.setPrefWidth(180);
        cbMovie.setConverter(new StringConverter<>() {
            @Override public String toString(Movie m) { return m == null ? "" : m.getTitle(); }
            @Override public Movie fromString(String s) { return null; }
        });

        ComboBox<Long> cbHall = new ComboBox<>();
        cbHall.setPromptText("Hall");
        cbHall.setPrefWidth(115);
        cbHall.setConverter(new StringConverter<>() {
            @Override public String toString(Long h) { return h == null ? "" : "Hall " + h; }
            @Override public Long fromString(String s) { return null; }
        });

        ComboBox<String> cbFormat = new ComboBox<>(FXCollections.observableArrayList("2D", "3D", "IMAX 2D", "IMAX 3D", "4DX"));
        cbFormat.setValue("2D");
        cbFormat.setPrefWidth(105);

        TextField tfPrice = field("Price ($)");
        tfPrice.setPrefWidth(85);
        TextField tfStart = field("Start 18:00");
        tfStart.setPrefWidth(90);
        TextField tfEnd = field("End 20:30");
        tfEnd.setPrefWidth(90);

        runBg(() -> {
            try {
                if (cacheMovies == null) cacheMovies = movieDAO.getAll();
                if (cacheHalls == null) cacheHalls = screeningDAO.getHallIds();
                List<Movie> mv = cacheMovies;
                List<Long> hl = cacheHalls;
                Platform.runLater(() -> {
                    cbMovie.setItems(FXCollections.observableArrayList(mv));
                    cbHall.setItems(FXCollections.observableArrayList(hl));
                    if (!hl.isEmpty()) cbHall.setValue(hl.get(0));
                });
            } catch (Exception ignored) {}
        });

        Button btnAdd = new Button("Add Screening");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            Movie m = cbMovie.getValue();
            Long h = cbHall.getValue();
            if (m == null || h == null) {
                showAlert("Validation", "Select a movie and a hall.");
                return;
            }
            try {
                double pr = Double.parseDouble(tfPrice.getText().trim());
                LocalTime st = LocalTime.parse(tfStart.getText().trim());
                LocalTime en = LocalTime.parse(tfEnd.getText().trim());
                runBg(() -> {
                    try {
                        screeningDAO.insert(m.getMovieId(), h, pr, cbFormat.getValue(), 4096, st, en);
                        cacheScreenings = null;
                        loadScreeningsAsync(table);
                        showToast("Screening scheduled!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Enter valid price and HH:MM times (e.g. 18:00).");
            }
        });

        Button btnDel = new Button("Delete");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Screening sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                runBg(() -> {
                    try {
                        screeningDAO.delete(sel.getScreeningId());
                        cacheScreenings = null;
                        loadScreeningsAsync(table);
                        showToast("Screening removed!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "Tickets exist for this screening."));
                    }
                });
            }
        });

        HBox form = new HBox(8, cbMovie, cbHall, cbFormat, tfPrice, tfStart, tfEnd, btnAdd, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadScreeningsAsync(TableView<Screening> table) {
        runBg(() -> {
            try {
                if (cacheScreenings == null) cacheScreenings = screeningDAO.getAll();
                List<Screening> list = cacheScreenings;
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });
    }

    // Bookings & Interactive Seat Map view
    private Node buildBookingsView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(18));

        ComboBox<Customer> cbCustomer = new ComboBox<>();
        cbCustomer.setPromptText("Select Customer");
        cbCustomer.setPrefWidth(190);
        cbCustomer.setConverter(new StringConverter<>() {
            @Override public String toString(Customer c) { return c == null ? "" : c.getCustomerId() + " - " + c.getCustomerName(); }
            @Override public Customer fromString(String s) { return null; }
        });

        ComboBox<Screening> cbScreening = new ComboBox<>();
        cbScreening.setPromptText("Select Screening");
        cbScreening.setPrefWidth(270);
        cbScreening.setConverter(new StringConverter<>() {
            @Override public String toString(Screening s) {
                return s == null ? "" : s.getMovieTitle() + " | Hall " + s.getHallId() + " | " + s.getStartTime() + " ($" + s.getTicketPrice() + ")";
            }
            @Override public Screening fromString(String s) { return null; }
        });

        ComboBox<Snack> cbSnack = new ComboBox<>();
        cbSnack.setPromptText("Optional Snack");
        cbSnack.setPrefWidth(175);
        cbSnack.setConverter(new StringConverter<>() {
            @Override public String toString(Snack sn) { return sn == null ? "No Snack" : sn.getSnackName() + " ($" + sn.getPrice() + ")"; }
            @Override public Snack fromString(String s) { return null; }
        });

        Spinner<Integer> spQty = new Spinner<>(0, 10, 1);
        spQty.setPrefWidth(65);
        CheckBox chkDiscount = new CheckBox("Student 10% Off");
        Label lblSeat = new Label("Seat: None");
        lblSeat.setStyle("-fx-font-weight: bold; -fx-text-fill: #7A2E37;");
        Label lblTotal = new Label("Total: $0.00");
        lblTotal.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2E2424;");

        final Long[] selectedSeatId = {null};

        Runnable recalc = () -> {
            double base = cbScreening.getValue() != null ? cbScreening.getValue().getTicketPrice() : 0.0;
            double sn = (cbSnack.getValue() != null && cbSnack.getValue().getSnackId() > 0)
                    ? cbSnack.getValue().getPrice() * spQty.getValue() : 0.0;
            double total = base + sn;
            if (chkDiscount.isSelected()) total *= 0.9;
            lblTotal.setText(String.format(Locale.US, "Total: $%.2f", total));
        };

        // Seat grid (5 rows x 8 cols = 40 quick seats mapped to seat IDs 1..40)
        GridPane seatGrid = new GridPane();
        seatGrid.setHgap(6);
        seatGrid.setVgap(6);
        seatGrid.setPadding(new Insets(8));

        Runnable refreshSeats = () -> {
            Screening sc = cbScreening.getValue();
            seatGrid.getChildren().clear();
            selectedSeatId[0] = null;
            lblSeat.setText("Seat: None");
            if (sc == null) return;
            runBg(() -> {
                Set<Long> booked = new HashSet<>();
                try {
                    booked = bookingDAO.getBookedSeatIds(sc.getScreeningId());
                } catch (Exception ignored) {}
                Set<Long> finalBooked = booked;
                Platform.runLater(() -> {
                    String[] rows = {"A", "B", "C", "D"};
                    long seatCounter = 1;
                    for (int r = 0; r < rows.length; r++) {
                        for (int c = 1; c <= 8; c++) {
                            long sid = seatCounter++;
                            Button sb = new Button(rows[r] + c);
                            sb.setPrefSize(48, 30);
                            if (finalBooked.contains(sid)) {
                                sb.setDisable(true);
                                sb.setStyle("-fx-background-color: #B8ABA0; -fx-text-fill: #FFFFFF; -fx-background-radius: 5;");
                            } else {
                                sb.setStyle("-fx-background-color: #EDE6DC; -fx-text-fill: #2E2424; -fx-background-radius: 5; -fx-cursor: hand;");
                                sb.setOnAction(ev -> {
                                    selectedSeatId[0] = sid;
                                    lblSeat.setText("Seat: " + sb.getText() + " (ID " + sid + ")");
                                    recalc.run();
                                });
                            }
                            seatGrid.add(sb, c - 1, r);
                        }
                    }
                });
            });
        };

        cbScreening.setOnAction(e -> { refreshSeats.run(); recalc.run(); });
        cbSnack.setOnAction(e -> recalc.run());
        spQty.valueProperty().addListener((o, a, b) -> recalc.run());
        chkDiscount.setOnAction(e -> recalc.run());

        TableView<Booking> table = new TableView<>();
        styleTable(table);
        table.getColumns().addAll(
                col("Booking #", "bookingId", 90),
                col("Customer ID", "customerId", 100),
                col("Ticket ID", "ticketId", 90),
                col("Total ($)", "totalPrice", 100),
                col("Timestamp", "timestamp", 190)
        );
        TextField tfSearch = field("Search ID...");
        tfSearch.setOnKeyReleased(e -> loadBookingsAsync(table, tfSearch.getText()));
        loadBookingsAsync(table, "");

        runBg(() -> {
            try {
                if (cacheCustomers == null) cacheCustomers = customerDAO.getAll();
                if (cacheScreenings == null) cacheScreenings = screeningDAO.getAll();
                if (cacheSnacks == null) cacheSnacks = snackDAO.getAll();
                List<Customer> cs = cacheCustomers;
                List<Screening> sc = cacheScreenings;
                List<Snack> sn = new ArrayList<>();
                sn.add(new Snack(0, "No Snack", "-", 0));
                sn.addAll(cacheSnacks);
                Platform.runLater(() -> {
                    cbCustomer.setItems(FXCollections.observableArrayList(cs));
                    cbScreening.setItems(FXCollections.observableArrayList(sc));
                    cbSnack.setItems(FXCollections.observableArrayList(sn));
                    cbSnack.setValue(sn.get(0));
                });
            } catch (Exception ignored) {}
        });

        Button btnBook = new Button("Confirm Booking");
        btnBook.getStyleClass().add("btn-primary");
        btnBook.setOnAction(e -> {
            Customer cu = cbCustomer.getValue();
            Screening sc = cbScreening.getValue();
            if (cu == null || sc == null) {
                showAlert("Validation", "Select both a Customer and a Screening.");
                return;
            }
            double base = sc.getTicketPrice();
            Snack sn = cbSnack.getValue();
            Long snackId = (sn != null && sn.getSnackId() > 0) ? sn.getSnackId() : null;
            int qty = snackId != null ? spQty.getValue() : 0;
            double total = base + (snackId != null ? sn.getPrice() * qty : 0);
            if (chkDiscount.isSelected()) total *= 0.9;
            double finalTotal = Math.round(total * 100.0) / 100.0;

            runBg(() -> {
                try {
                    long newId = bookingDAO.createFullBooking(cu.getCustomerId(), sc.getScreeningId(),
                            selectedSeatId[0], base, snackId, qty, finalTotal);
                    cacheBookings = null;
                    loadBookingsAsync(table, tfSearch.getText());
                    refreshSeats.run();
                    showToast("Booking #" + newId + " confirmed!");
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Booking Error", ex.getMessage()));
                }
            });
        });

        Button btnTicket = new Button("Print Ticket");
        btnTicket.getStyleClass().add("btn-secondary");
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

        Button btnDel = new Button("Cancel / Delete");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Booking sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                runBg(() -> {
                    try {
                        bookingDAO.delete(sel.getBookingId());
                        cacheBookings = null;
                        loadBookingsAsync(table, tfSearch.getText());
                        refreshSeats.run();
                        showToast("Booking cancelled!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        HBox row1 = new HBox(8, cbCustomer, cbScreening, cbSnack, spQty, chkDiscount);
        HBox row2 = new HBox(12, lblSeat, lblTotal, btnBook, btnTicket, btnDel, tfSearch);
        row2.setAlignment(Pos.CENTER_LEFT);
        VBox seatCard = wrapCard(new VBox(4, new Label("Hall Seat Map (Select an available seat)"), seatGrid));
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(row1, row2, seatCard, table);
        return box;
    }

    private void loadBookingsAsync(TableView<Booking> table, String query) {
        String q = query == null ? "" : query.trim();
        runBg(() -> {
            try {
                if (cacheBookings == null) cacheBookings = bookingDAO.getAll();
                List<Booking> list = cacheBookings;
                if (!q.isEmpty()) {
                    list = list.stream()
                            .filter(b -> String.valueOf(b.getBookingId()).contains(q)
                                    || String.valueOf(b.getCustomerId()).contains(q))
                            .collect(Collectors.toList());
                }
                List<Booking> finalList = list;
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(finalList)));
            } catch (Exception ignored) {}
        });
    }

    // Customers view (Add / Update / Delete / Search)
    private Node buildCustomersView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Customer> table = new TableView<>();
        styleTable(table);
        table.getColumns().addAll(
                col("ID", "customerId", 65),
                col("Name", "customerName", 210),
                col("Gender", "gender", 95),
                col("Birthdate", "birthdate", 125),
                col("Phone", "customerPhone", 160)
        );

        TextField tfSearch = field("Search name/phone...");
        TextField tfName = field("Customer Name");
        ComboBox<String> cbGender = new ComboBox<>(FXCollections.observableArrayList("male", "female"));
        cbGender.setValue("male");
        DatePicker dpBirth = new DatePicker(LocalDate.of(2000, 1, 1));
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
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            if (tfName.getText().trim().isEmpty()) {
                showAlert("Validation", "Customer name is required.");
                return;
            }
            Customer cu = new Customer(0, tfName.getText().trim(), cbGender.getValue(), dpBirth.getValue(), tfPhone.getText().trim());
            runBg(() -> {
                try {
                    customerDAO.insert(cu);
                    cacheCustomers = null;
                    loadCustomersAsync(table, tfSearch.getText());
                    showToast("Customer added!");
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                }
            });
        });

        Button btnUpdate = new Button("Update");
        btnUpdate.getStyleClass().add("btn-secondary");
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
                    cacheCustomers = null;
                    loadCustomersAsync(table, tfSearch.getText());
                    showToast("Customer updated!");
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                }
            });
        });

        Button btnDel = new Button("Delete");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Customer sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                runBg(() -> {
                    try {
                        customerDAO.delete(sel.getCustomerId());
                        cacheCustomers = null;
                        loadCustomersAsync(table, tfSearch.getText());
                        showToast("Customer deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "Customer has existing bookings."));
                    }
                });
            }
        });

        tfSearch.setOnKeyReleased(e -> loadCustomersAsync(table, tfSearch.getText()));
        loadCustomersAsync(table, "");

        HBox form = new HBox(8, tfName, cbGender, dpBirth, tfPhone, btnAdd, btnUpdate, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(tfSearch, form, table);
        return box;
    }

    private void loadCustomersAsync(TableView<Customer> table, String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        runBg(() -> {
            try {
                if (cacheCustomers == null) cacheCustomers = customerDAO.getAll();
                List<Customer> list = cacheCustomers;
                if (!s.isEmpty()) {
                    list = list.stream()
                            .filter(c -> (c.getCustomerName() != null && c.getCustomerName().toLowerCase().contains(s))
                                    || (c.getCustomerPhone() != null && c.getCustomerPhone().contains(s)))
                            .collect(Collectors.toList());
                }
                List<Customer> out = list;
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(out)));
            } catch (Exception ignored) {}
        });
    }

    // Clerks view (Add / Delete)
    private Node buildClerksView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Clerk> table = new TableView<>();
        styleTable(table);
        table.getColumns().addAll(
                col("ID", "clerkId", 65),
                col("Name", "clerkName", 170),
                col("Gender", "clerkGender", 85),
                col("Address", "clerkAddress", 200),
                col("Birthdate", "clerkBirthDate", 115),
                col("Shift", "shift", 95)
        );
        loadClerksAsync(table);

        TextField tfName = field("Clerk Name");
        ComboBox<String> cbGender = new ComboBox<>(FXCollections.observableArrayList("male", "female"));
        cbGender.setValue("male");
        TextField tfAddr = field("Address");
        DatePicker dpBirth = new DatePicker(LocalDate.of(1998, 1, 1));
        TextField tfShift = field("Shift 08:00");

        Button btnAdd = new Button("Add Clerk");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                Clerk ck = new Clerk(0, tfName.getText().trim(), cbGender.getValue(), tfAddr.getText().trim(),
                        dpBirth.getValue(), LocalTime.parse(tfShift.getText().trim()));
                runBg(() -> {
                    try {
                        clerkDAO.insert(ck);
                        cacheClerks = null;
                        loadClerksAsync(table);
                        showToast("Clerk added!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Shift time must be HH:MM (e.g. 08:00).");
            }
        });

        Button btnDel = new Button("Delete");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Clerk sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                runBg(() -> {
                    try {
                        clerkDAO.delete(sel.getClerkId());
                        cacheClerks = null;
                        loadClerksAsync(table);
                        showToast("Clerk deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfName, cbGender, tfAddr, dpBirth, tfShift, btnAdd, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadClerksAsync(TableView<Clerk> table) {
        runBg(() -> {
            try {
                if (cacheClerks == null) cacheClerks = clerkDAO.getAll();
                List<Clerk> list = cacheClerks;
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });
    }

    // Snacks view (Add / Update / Delete)
    private Node buildSnacksView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Snack> table = new TableView<>();
        styleTable(table);
        table.getColumns().addAll(
                col("ID", "snackId", 65),
                col("Snack Name", "snackName", 240),
                col("Category", "category", 150),
                col("Price ($)", "price", 110)
        );
        loadSnacksAsync(table);

        TextField tfName = field("Snack Name");
        TextField tfCat = field("Category");
        TextField tfPrice = field("Price ($)");

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel != null) {
                tfName.setText(sel.getSnackName());
                tfCat.setText(sel.getCategory());
                tfPrice.setText(String.valueOf(sel.getPrice()));
            }
        });

        Button btnAdd = new Button("Add");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                Snack s = new Snack(0, tfName.getText().trim(), tfCat.getText().trim(), Double.parseDouble(tfPrice.getText().trim()));
                runBg(() -> {
                    try {
                        snackDAO.insert(s);
                        cacheSnacks = null;
                        loadSnacksAsync(table);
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
        btnUpdate.getStyleClass().add("btn-secondary");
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
                        cacheSnacks = null;
                        loadSnacksAsync(table);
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
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Snack sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                runBg(() -> {
                    try {
                        snackDAO.delete(sel.getSnackId());
                        cacheSnacks = null;
                        loadSnacksAsync(table);
                        showToast("Snack deleted!");
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Cannot Delete", "Snack is linked to existing orders."));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfName, tfCat, tfPrice, btnAdd, btnUpdate, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadSnacksAsync(TableView<Snack> table) {
        runBg(() -> {
            try {
                if (cacheSnacks == null) cacheSnacks = snackDAO.getAll();
                List<Snack> list = cacheSnacks;
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });
    }

    // Reports view (5 JasperReports + FileChooser Save)
    private Node buildReportsView() {
        VBox wrap = new VBox(14);
        wrap.setPadding(new Insets(20));

        wrap.getChildren().addAll(
                reportCard("Bookings & Revenue Report", "All bookings, customer names, totals, and grand revenue.",
                        "/reports/bookings_report.jrxml", "bookings_report.pdf"),
                reportCard("Revenue by Movie Report", "Tickets sold and box office revenue grouped per movie.",
                        "/reports/movie_revenue_report.jrxml", "movie_revenue_report.pdf"),
                reportCard("Daily Screenings Schedule", "Showtimes, halls, formats, and ticket prices.",
                        "/reports/schedule_report.jrxml", "schedule_report.pdf"),
                reportCard("Movies Catalog Report", "Full movie list with categories, directors, years, and average rating.",
                        "/reports/movies_report.jrxml", "movies_report.pdf"),
                reportCard("Snacks Menu Report", "Snack items, categories, prices, and average price summary.",
                        "/reports/snacks_report.jrxml", "snacks_report.pdf")
        );
        return new ScrollPane(wrap);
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
        btnPreview.getStyleClass().add("btn-primary");
        btnPreview.setOnAction(e -> runBg(() -> {
            try {
                ReportManager.openReport(jrxml, title);
            } catch (Exception ex) {
                Platform.runLater(() -> showAlert("Report Error", ex.getMessage()));
            }
        }));

        Button btnExport = new Button("Save PDF...");
        btnExport.getStyleClass().add("btn-secondary");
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
        card.getStyleClass().add("card");
        return card;
    }

    // Team & Database Schema Info view
    private Node buildAboutView() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(20));

        VBox teamCard = wrapCard(new VBox(6,
                boldLabel("YCinema Management System - Project Team (2026/2027)"),
                new Label("1. Yazan Mohammad Jaafar Saadeh  |  ID: 12427772  |  Sec: 10-11 (Sun/Tue/Thu)"),
                new Label("2. Yaman Khalil Ibrahim Azem  |  ID: 12429271  |  Sec: 10-11 (Sun/Tue/Thu)"),
                new Label("3. Baraa Mujeeb Fathi Abbas  |  ID: 12428054  |  Sec: 8 (Sun/Tue/Thu)")
        ));

        VBox dbCard = new VBox(6);
        dbCard.getStyleClass().add("card");
        dbCard.getChildren().add(boldLabel("Live Database Tables Overview (10 BCNF Tables)"));
        Label statsLbl = new Label("Loading table counts...");
        dbCard.getChildren().add(statsLbl);

        runBg(() -> {
            String[] tables = {"movie", "screening", "hall", "seat", "customer", "booking", "ticket", "snack", "order", "clerk"};
            StringBuilder sb = new StringBuilder();
            for (String tbl : tables) {
                try {
                    sb.append(String.format("%-12s : %d rows%n", tbl, bookingDAO.countTable(tbl)));
                } catch (Exception ex) {
                    sb.append(tbl).append(" : error\n");
                }
            }
            Platform.runLater(() -> {
                statsLbl.setText(sb.toString());
                statsLbl.setStyle("-fx-font-family: 'Consolas', monospace;");
            });
        });

        box.getChildren().addAll(teamCard, dbCard);
        return box;
    }

    private Label boldLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #7A2E37;");
        return l;
    }

    private <T> TableColumn<T, Object> col(String title, String prop, double width) {
        TableColumn<T, Object> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        c.setPrefWidth(width);
        return c;
    }

    private TextField field(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefWidth(125);
        return tf;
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
