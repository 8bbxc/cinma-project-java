package com.ycinma;

import com.ycinma.dao.BookingDAO;
import com.ycinma.dao.CustomerDAO;
import com.ycinma.dao.MovieDAO;
import com.ycinma.dao.SnackDAO;
import com.ycinma.db.DBConnection;
import com.ycinma.model.Booking;
import com.ycinma.model.Customer;
import com.ycinma.model.Movie;
import com.ycinma.model.Snack;
import com.ycinma.report.ReportManager;
import java.time.LocalDate;
import java.util.List;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

// Main JavaFX Application
public class MainApp extends Application {

    private BorderPane root;
    private Label pageTitle;
    private Label statusLabel;

    private final MovieDAO movieDAO = new MovieDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final SnackDAO snackDAO = new SnackDAO();
    private final BookingDAO bookingDAO = new BookingDAO();

    @Override
    public void start(Stage stage) {
        root = new BorderPane();
        root.setLeft(buildSidebar());
        root.setTop(buildTopBar());
        root.setCenter(buildDashboardView());

        Scene scene = new Scene(root, 1180, 720);
        scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());

        stage.setTitle("YCinema Management System");
        stage.setScene(scene);
        stage.show();
    }

    // Sidebar navigation
    private VBox buildSidebar() {
        VBox box = new VBox(8);
        box.setPrefWidth(220);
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
        Label s = new Label("Management System");
        s.getStyleClass().add("brand-sub");
        titles.getChildren().addAll(t, s);
        brand.getChildren().add(titles);

        Button btnDash = navButton("Dashboard", () -> switchView("Dashboard", buildDashboardView()));
        Button btnMovies = navButton("Movies", () -> switchView("Movies", buildMoviesView()));
        Button btnCustomers = navButton("Customers", () -> switchView("Customers", buildCustomersView()));
        Button btnSnacks = navButton("Snacks", () -> switchView("Snacks", buildSnacksView()));
        Button btnBookings = navButton("Bookings", () -> switchView("Bookings", buildBookingsView()));
        Button btnReports = navButton("Reports (PDF)", () -> switchView("Reports & Printing", buildReportsView()));

        box.getChildren().addAll(brand, btnDash, btnMovies, btnCustomers, btnSnacks, btnBookings, btnReports);
        return box;
    }

    private Button navButton(String text, Runnable action) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.getStyleClass().add("nav-btn");
        b.setOnAction(e -> action.run());
        return b;
    }

    private HBox buildTopBar() {
        HBox bar = new HBox();
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("top-bar");
        pageTitle = new Label("Dashboard");
        pageTitle.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        statusLabel = new Label("Checking DB...");
        boolean ok = DBConnection.testConnection();
        statusLabel.setText(ok ? "Database: Connected" : "Database: Offline (check .env)");
        statusLabel.setStyle(ok ? "-fx-text-fill: #2E6F40; -fx-font-weight: bold;" : "-fx-text-fill: #A13D3D; -fx-font-weight: bold;");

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
            banner.setFitWidth(900);
            banner.setPreserveRatio(true);
            box.getChildren().add(banner);
        } catch (Exception ignored) {}

        HBox stats = new HBox(16);
        int movies = 0, customers = 0, bookings = 0;
        double revenue = 0;
        try {
            movies = bookingDAO.countTable("movie");
            customers = bookingDAO.countTable("customer");
            bookings = bookingDAO.countTable("booking");
            revenue = bookingDAO.totalRevenue();
        } catch (Exception ignored) {}

        stats.getChildren().addAll(
                statCard("Total Movies", String.valueOf(movies)),
                statCard("Total Customers", String.valueOf(customers)),
                statCard("Total Bookings", String.valueOf(bookings)),
                statCard("Total Revenue", String.format("$%.2f", revenue))
        );

        box.getChildren().add(stats);
        return new ScrollPane(box);
    }

    private VBox statCard(String label, String value) {
        VBox card = new VBox(6);
        card.setPrefWidth(210);
        card.getStyleClass().add("card");
        Label v = new Label(value);
        v.getStyleClass().add("stat-value");
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        card.getChildren().addAll(v, l);
        return card;
    }

    // Movies view
    private Node buildMoviesView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Movie> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "movieId", 60),
                col("Title", "title", 180),
                col("Category", "category", 110),
                col("Director", "director", 140),
                col("Language", "language", 90),
                col("Year", "releaseYear", 70),
                col("Rating", "averageRating", 70)
        );
        loadMovies(table);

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
                        Long.parseLong(tfYear.getText().isEmpty() ? "2025" : tfYear.getText()));
                movieDAO.insert(m);
                loadMovies(table);
            } catch (Exception ex) {
                showAlert("Error", ex.getMessage());
            }
        });

        Button btnDel = new Button("Delete Selected");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                try {
                    movieDAO.delete(sel.getMovieId());
                    loadMovies(table);
                } catch (Exception ex) {
                    showAlert("Error", ex.getMessage());
                }
            }
        });

        HBox form = new HBox(8, tfTitle, tfCat, tfDir, tfLang, tfYear, btnAdd, btnDel);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadMovies(TableView<Movie> table) {
        try {
            List<Movie> list = movieDAO.getAll();
            table.setItems(FXCollections.observableArrayList(list));
        } catch (Exception ignored) {}
    }

    // Customers view
    private Node buildCustomersView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Customer> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "customerId", 70),
                col("Name", "customerName", 200),
                col("Gender", "gender", 100),
                col("Birthdate", "birthdate", 130),
                col("Phone", "customerPhone", 160)
        );
        loadCustomers(table);

        TextField tfName = field("Customer Name");
        TextField tfGender = field("male / female");
        TextField tfPhone = field("Phone");
        DatePicker dpBirth = new DatePicker(LocalDate.of(2000, 1, 1));
        Button btnAdd = new Button("Add Customer");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                customerDAO.insert(new Customer(0, tfName.getText(), tfGender.getText(), dpBirth.getValue(), tfPhone.getText()));
                loadCustomers(table);
            } catch (Exception ex) {
                showAlert("Error", ex.getMessage());
            }
        });

        Button btnDel = new Button("Delete Selected");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Customer sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                try {
                    customerDAO.delete(sel.getCustomerId());
                    loadCustomers(table);
                } catch (Exception ex) {
                    showAlert("Error", ex.getMessage());
                }
            }
        });

        HBox form = new HBox(8, tfName, tfGender, dpBirth, tfPhone, btnAdd, btnDel);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadCustomers(TableView<Customer> table) {
        try {
            table.setItems(FXCollections.observableArrayList(customerDAO.getAll()));
        } catch (Exception ignored) {}
    }

    // Snacks view
    private Node buildSnacksView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));

        TableView<Snack> table = new TableView<>();
        table.getColumns().addAll(
                col("ID", "snackId", 70),
                col("Snack Name", "snackName", 220),
                col("Category", "category", 140),
                col("Price ($)", "price", 100)
        );
        loadSnacks(table);

        TextField tfName = field("Snack Name");
        TextField tfCat = field("Category");
        TextField tfPrice = field("Price");
        Button btnAdd = new Button("Add Snack");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setOnAction(e -> {
            try {
                snackDAO.insert(new Snack(0, tfName.getText(), tfCat.getText(), Double.parseDouble(tfPrice.getText())));
                loadSnacks(table);
            } catch (Exception ex) {
                showAlert("Error", ex.getMessage());
            }
        });

        Button btnDel = new Button("Delete Selected");
        btnDel.getStyleClass().add("btn-danger");
        btnDel.setOnAction(e -> {
            Snack sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                try {
                    snackDAO.delete(sel.getSnackId());
                    loadSnacks(table);
                } catch (Exception ex) {
                    showAlert("Error", ex.getMessage());
                }
            }
        });

        HBox form = new HBox(8, tfName, tfCat, tfPrice, btnAdd, btnDel);
        box.getChildren().addAll(form, table);
        return box;
    }

    private void loadSnacks(TableView<Snack> table) {
        try {
            table.setItems(FXCollections.observableArrayList(snackDAO.getAll()));
        } catch (Exception ignored) {}
    }

    // Bookings view
    private Node buildBookingsView() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));
        TableView<Booking> table = new TableView<>();
        table.getColumns().addAll(
                col("Booking ID", "bookingId", 100),
                col("Customer ID", "customerId", 110),
                col("Ticket ID", "ticketId", 100),
                col("Total Price ($)", "totalPrice", 130),
                col("Timestamp", "timestamp", 200)
        );
        try {
            table.setItems(FXCollections.observableArrayList(bookingDAO.getAll()));
        } catch (Exception ignored) {}
        box.getChildren().add(table);
        return box;
    }

    // Reports view (JasperReports)
    private Node buildReportsView() {
        VBox card = new VBox(14);
        card.getStyleClass().add("card");
        card.setMaxWidth(520);

        Label info = new Label("Generate and print official PDF reports using JasperReports.");
        Button btnPreview = new Button("Open Bookings Report Viewer");
        btnPreview.getStyleClass().add("btn-primary");
        btnPreview.setOnAction(e -> {
            try {
                ReportManager.openReport("/reports/bookings_report.jrxml", "Bookings Summary");
            } catch (Exception ex) {
                showAlert("Report Error", ex.getMessage());
            }
        });

        Button btnExport = new Button("Export Bookings PDF");
        btnExport.getStyleClass().add("btn-secondary");
        btnExport.setOnAction(e -> {
            try {
                ReportManager.exportPdf("/reports/bookings_report.jrxml", "bookings_report.pdf");
                showAlert("Success", "Saved bookings_report.pdf");
            } catch (Exception ex) {
                showAlert("Export Error", ex.getMessage());
            }
        });

        card.getChildren().addAll(info, btnPreview, btnExport);
        VBox wrap = new VBox(card);
        wrap.setPadding(new Insets(20));
        return wrap;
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
