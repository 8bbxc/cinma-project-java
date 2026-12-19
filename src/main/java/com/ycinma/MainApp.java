package com.ycinma;

import com.ycinma.dao.BookingDAO;
import com.ycinma.dao.ClerkDAO;
import com.ycinma.dao.CustomerDAO;
import com.ycinma.dao.MovieDAO;
import com.ycinma.dao.ScreeningDAO;
import com.ycinma.dao.SnackDAO;
import com.ycinma.db.DBConnection;
import com.ycinma.model.Booking;
import com.ycinma.model.Clerk;
import com.ycinma.model.Customer;
import com.ycinma.model.Movie;
import com.ycinma.model.Screening;
import com.ycinma.model.Snack;
import com.ycinma.report.ReportManager;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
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
import javafx.stage.Stage;

// Main JavaFX app for YCinema
public class MainApp extends Application {

    private BorderPane root;
    private Label pageTitle;
    private Label statusLabel;
    private Button activeNav;

    private final MovieDAO movieDAO = new MovieDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final SnackDAO snackDAO = new SnackDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final ScreeningDAO screeningDAO = new ScreeningDAO();
    private final ClerkDAO clerkDAO = new ClerkDAO();

    @Override
    public void start(Stage stage) {
        Locale.setDefault(Locale.US);

        root = new BorderPane();
        root.setLeft(buildSidebar());
        root.setTop(buildTopBar());
        root.setCenter(buildDashboardView());

        Scene scene = new Scene(root, 1200, 740);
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

    // Sidebar menu
    private VBox buildSidebar() {
        VBox box = new VBox(8);
        box.setPrefWidth(225);
        box.getStyleClass().add("sidebar");

        HBox brand = new HBox(10);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 0, 14, 4));
        try {
            ImageView logo = new ImageView(new Image(getClass().getResourceAsStream("/images/logo.png")));
            logo.setFitWidth(38);
            logo.setFitHeight(38);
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
        Button btnCustomers = navButton("Customers", () -> switchView("Customers", buildCustomersView()));
        Button btnClerks = navButton("Clerks", () -> switchView("Clerks", buildClerksView()));
        Button btnSnacks = navButton("Snacks", () -> switchView("Snacks", buildSnacksView()));
        Button btnBookings = navButton("Bookings", () -> switchView("Bookings", buildBookingsView()));
        Button btnReports = navButton("Reports (PDF)", () -> switchView("Reports & Printing", buildReportsView()));

        setActive(btnDash);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label team = new Label("Team: Yazan, Yaman, Baraa");
        team.setStyle("-fx-text-fill: #B8ABA0; -fx-font-size: 11px; -fx-padding: 6 4 0 6;");

        box.getChildren().addAll(brand, btnDash, btnMovies, btnScreenings, btnCustomers, btnClerks, btnSnacks, btnBookings, btnReports, spacer, team);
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

        statusLabel = new Label("Connecting...");
        statusLabel.setStyle("-fx-text-fill: #8A6D3B; -fx-font-weight: bold;");

        bar.getChildren().addAll(pageTitle, spacer, statusLabel);
        return bar;
    }

    private void switchView(String title, Node content) {
        pageTitle.setText(title);
        root.setCenter(content);
    }

    // Dashboard view
    private Node buildDashboardView() {
        VBox box = new VBox(18);
        box.setPadding(new Insets(20));

        try {
            ImageView banner = new ImageView(new Image(getClass().getResourceAsStream("/images/cinema_banner.png")));
            banner.setFitWidth(920);
            banner.setPreserveRatio(true);
            box.getChildren().add(banner);
        } catch (Exception ignored) {}

        Label vMovies = new Label("...");
        Label vCust = new Label("...");
        Label vBook = new Label("...");
        Label vRev = new Label("...");

        HBox stats = new HBox(16,
                statCard("Total Movies", vMovies),
                statCard("Total Customers", vCust),
                statCard("Total Bookings", vBook),
                statCard("Total Revenue", vRev)
        );

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        BarChart<String, Number> movieChart = new BarChart<>(xAxis, yAxis);
        movieChart.setTitle("Movies by Category");
        movieChart.setLegendVisible(false);
        movieChart.setPrefHeight(260);
        movieChart.setPrefWidth(450);

        PieChart snackChart = new PieChart();
        snackChart.setTitle("Snacks by Category");
        snackChart.setPrefHeight(260);
        snackChart.setPrefWidth(430);

        HBox charts = new HBox(16, wrapCard(movieChart), wrapCard(snackChart));
        box.getChildren().addAll(stats, charts);

        runBg(() -> {
            try {
                int m = bookingDAO.countTable("movie");
                int cu = bookingDAO.countTable("customer");
                int bk = bookingDAO.countTable("booking");
                double rev = bookingDAO.totalRevenue();
                Map<String, Integer> mGroups = bookingDAO.countByGroup("movie", "catigory");
                Map<String, Integer> sGroups = bookingDAO.countByGroup("snack", "catigory");
                Platform.runLater(() -> {
                    vMovies.setText(String.valueOf(m));
                    vCust.setText(String.valueOf(cu));
                    vBook.setText(String.valueOf(bk));
                    vRev.setText(String.format(Locale.US, "$%.2f", rev));

                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    mGroups.forEach((k, v) -> series.getData().add(new XYChart.Data<>(k, v)));
                    movieChart.getData().setAll(series);

                    snackChart.setData(FXCollections.observableArrayList(
                            sGroups.entrySet().stream()
                                    .map(e -> new PieChart.Data(e.getKey() + " (" + e.getValue() + ")", e.getValue()))
                                    .collect(Collectors.toList())
                    ));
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
        VBox card = new VBox(6);
        card.setPrefWidth(215);
        card.getStyleClass().add("card");
        valueLbl.getStyleClass().add("stat-value");
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        card.getChildren().addAll(valueLbl, l);
        return card;
    }

    // Movies view
    private Node buildMoviesView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Movie> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "movieId", 60),
                col("Title", "title", 200),
                col("Category", "category", 110),
                col("Director", "director", 150),
                col("Language", "language", 90),
                col("Year", "releaseYear", 75),
                col("Rating", "averageRating", 75)
        );
        loadMoviesAsync(table);

        TextField tfTitle = field("Title");
        TextField tfCat = field("Category");
        TextField tfDir = field("Director");
        TextField tfLang = field("Language");
        TextField tfYear = field("Year");
        Button btnAdd = new Button("Add Movie");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                Movie m = new Movie(0, tfCat.getText(), tfDir.getText(), tfTitle.getText(), "",
                        tfDir.getText(), tfLang.getText(), 120, 13, "Studio", 7.5,
                        Long.parseLong(tfYear.getText().isEmpty() ? "2026" : tfYear.getText()));
                runBg(() -> {
                    try {
                        movieDAO.insert(m);
                        loadMoviesAsync(table);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Error", ex.getMessage());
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
                        loadMoviesAsync(table);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfTitle, tfCat, tfDir, tfLang, tfYear, btnAdd, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadMoviesAsync(TableView<Movie> table) {
        runBg(() -> {
            try {
                List<Movie> list = movieDAO.getAll();
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });
    }

    // Customers view
    private Node buildCustomersView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Customer> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "customerId", 70),
                col("Name", "customerName", 220),
                col("Gender", "gender", 100),
                col("Birthdate", "birthdate", 130),
                col("Phone", "customerPhone", 170)
        );
        loadCustomersAsync(table);

        TextField tfName = field("Customer Name");
        TextField tfGender = field("male / female");
        TextField tfPhone = field("Phone");
        DatePicker dpBirth = new DatePicker(LocalDate.of(2000, 1, 1));
        Button btnAdd = new Button("Add Customer");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            Customer cu = new Customer(0, tfName.getText(), tfGender.getText(), dpBirth.getValue(), tfPhone.getText());
            runBg(() -> {
                try {
                    customerDAO.insert(cu);
                    loadCustomersAsync(table);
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
                        loadCustomersAsync(table);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfName, tfGender, dpBirth, tfPhone, btnAdd, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadCustomersAsync(TableView<Customer> table) {
        runBg(() -> {
            try {
                List<Customer> list = customerDAO.getAll();
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });
    }

    // Snacks view
    private Node buildSnacksView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Snack> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "snackId", 70),
                col("Snack Name", "snackName", 240),
                col("Category", "category", 150),
                col("Price ($)", "price", 110)
        );
        loadSnacksAsync(table);

        TextField tfName = field("Snack Name");
        TextField tfCat = field("Category");
        TextField tfPrice = field("Price");
        Button btnAdd = new Button("Add Snack");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                Snack s = new Snack(0, tfName.getText(), tfCat.getText(), Double.parseDouble(tfPrice.getText()));
                runBg(() -> {
                    try {
                        snackDAO.insert(s);
                        loadSnacksAsync(table);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Error", "Please enter a valid number for price.");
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
                        loadSnacksAsync(table);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfName, tfCat, tfPrice, btnAdd, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadSnacksAsync(TableView<Snack> table) {
        runBg(() -> {
            try {
                List<Snack> list = snackDAO.getAll();
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });
    }

    // Bookings view (full CRUD + search)
    private Node buildBookingsView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Booking> table = new TableView<>();
        table.getColumns().addAll(
                col("Booking ID", "bookingId", 100),
                col("Customer ID", "customerId", 110),
                col("Ticket ID", "ticketId", 100),
                col("Total Price ($)", "totalPrice", 130),
                col("Timestamp", "timestamp", 210)
        );

        TextField tfSearch = field("Search ID...");
        TextField tfCustId = field("Customer ID");
        TextField tfTicketId = field("Ticket ID (opt)");
        TextField tfPrice = field("Total Price");

        Button btnAdd = new Button("New Booking");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                long custId = Long.parseLong(tfCustId.getText().trim());
                Long ticketId = tfTicketId.getText().trim().isEmpty() ? null : Long.parseLong(tfTicketId.getText().trim());
                double price = Double.parseDouble(tfPrice.getText().trim());
                runBg(() -> {
                    try {
                        bookingDAO.insert(custId, ticketId, price);
                        loadBookingsAsync(table, tfSearch.getText());
                        Platform.runLater(() -> {
                            tfCustId.clear();
                            tfTicketId.clear();
                            tfPrice.clear();
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Booking Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Enter valid numeric values for Customer ID and Total Price.");
            }
        });

        Button btnDel = new Button("Delete");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Booking sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                runBg(() -> {
                    try {
                        bookingDAO.delete(sel.getBookingId());
                        loadBookingsAsync(table, tfSearch.getText());
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        Button btnRefresh = new Button("Refresh");
        btnRefresh.getStyleClass().add("btn-light");
        btnRefresh.setOnAction(e -> loadBookingsAsync(table, tfSearch.getText()));

        Button btnTicket = new Button("Print Ticket");
        btnTicket.getStyleClass().add("btn-secondary");
        btnTicket.setOnAction(e -> {
            Booking sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showAlert("Select Booking", "Please select a booking row first to print its ticket.");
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

        tfSearch.setOnKeyReleased(e -> loadBookingsAsync(table, tfSearch.getText()));
        loadBookingsAsync(table, "");

        HBox form = new HBox(8, tfCustId, tfTicketId, tfPrice, btnAdd, btnDel, btnTicket, btnRefresh, tfSearch);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadBookingsAsync(TableView<Booking> table, String query) {
        String q = query == null ? "" : query.trim();
        runBg(() -> {
            try {
                List<Booking> list = bookingDAO.getAll();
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

    // Screenings view (with Movie Title & Add/Delete)
    private Node buildScreeningsView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Screening> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "screeningId", 55),
                col("Movie", "movieTitle", 200),
                col("Hall", "hallId", 65),
                col("Price ($)", "ticketPrice", 85),
                col("Format", "screeningType", 100),
                col("Res", "screeningResolution", 75),
                col("Start", "startTime", 90),
                col("End", "endTime", 90)
        );
        loadScreeningsAsync(table);

        TextField tfMovieId = field("Movie ID");
        TextField tfHallId = field("Hall ID");
        TextField tfPrice = field("Price ($)");
        TextField tfType = field("2D / IMAX 3D");
        TextField tfStart = field("18:00");
        TextField tfEnd = field("20:30");

        Button btnAdd = new Button("Add Screening");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                long mId = Long.parseLong(tfMovieId.getText().trim());
                long hId = Long.parseLong(tfHallId.getText().trim());
                double pr = Double.parseDouble(tfPrice.getText().trim());
                java.time.LocalTime st = java.time.LocalTime.parse(tfStart.getText().trim());
                java.time.LocalTime en = java.time.LocalTime.parse(tfEnd.getText().trim());
                String tp = tfType.getText().trim().isEmpty() ? "2D" : tfType.getText().trim();
                runBg(() -> {
                    try {
                        screeningDAO.insert(mId, hId, pr, tp, 4096, st, en);
                        loadScreeningsAsync(table);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Screening Error", ex.getMessage()));
                    }
                });
            } catch (Exception ex) {
                showAlert("Input Error", "Check IDs, price, and time format (HH:MM).");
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
                        loadScreeningsAsync(table);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert("Error", ex.getMessage()));
                    }
                });
            }
        });

        HBox form = new HBox(8, tfMovieId, tfHallId, tfPrice, tfType, tfStart, tfEnd, btnAdd, btnDel);
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadScreeningsAsync(TableView<Screening> table) {
        runBg(() -> {
            try {
                List<Screening> list = screeningDAO.getAll();
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });
    }

    // Clerks view
    private Node buildClerksView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Clerk> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "clerkId", 70),
                col("Name", "clerkName", 180),
                col("Gender", "clerkGender", 90),
                col("Address", "clerkAddress", 200),
                col("Birthdate", "clerkBirthDate", 120),
                col("Shift", "shift", 100)
        );
        runBg(() -> {
            try {
                List<Clerk> list = clerkDAO.getAll();
                Platform.runLater(() -> table.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception ignored) {}
        });

        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().add(table);
        return box;
    }

    // Reports view (JasperReports)
    private Node buildReportsView() {
        VBox wrap = new VBox(16);
        wrap.setPadding(new Insets(20));

        wrap.getChildren().addAll(
                reportCard("Bookings & Revenue Report", "All bookings, customer names, totals, and revenue summary.",
                        "/reports/bookings_report.jrxml", "bookings_report.pdf"),
                reportCard("Movies Catalog Report", "Full movie list with categories, directors, years, and average rating.",
                        "/reports/movies_report.jrxml", "movies_report.pdf"),
                reportCard("Snacks Menu Report", "Snack items, categories, prices, and average price summary.",
                        "/reports/snacks_report.jrxml", "snacks_report.pdf")
        );
        return new ScrollPane(wrap);
    }

    private HBox reportCard(String title, String desc, String jrxml, String pdfName) {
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

        Button btnExport = new Button("Export PDF");
        btnExport.getStyleClass().add("btn-secondary");
        btnExport.setOnAction(e -> runBg(() -> {
            try {
                ReportManager.exportPdf(jrxml, pdfName);
                Platform.runLater(() -> showAlert("Success", "Saved " + pdfName));
            } catch (Exception ex) {
                Platform.runLater(() -> showAlert("Export Error", ex.getMessage()));
            }
        }));

        HBox card = new HBox(12, info, spacer, btnPreview, btnExport);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPrefWidth(820);
        card.getStyleClass().add("card");
        return card;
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
        tf.setPrefWidth(130);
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
