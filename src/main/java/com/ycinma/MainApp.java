package com.ycinma;

import com.ycinma.model.Clerk;
import com.ycinma.ui.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

// Main JavaFX entry point for YCinema Center Management System
public class MainApp extends Application {

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private AppContext ctx;
    private BorderPane root;
    private VBox sidebar;
    private Label pageTitle;
    private Label statusLabel;
    private Label clockLabel;
    private Label toastLabel;
    private MenuButton clerkMenu;

    private String currentKey = "dashboard";
    private boolean sidebarCollapsed = false;
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Map<String, String> navLabels = new LinkedHashMap<>();

    @Override
    public void start(Stage stage) {
        Locale.setDefault(Locale.US);
        ctx = new AppContext(stage);

        root = new BorderPane();
        UiTheme.styleRoot(root);

        sidebar = buildSidebar();
        root.setLeft(sidebar);
        root.setTop(buildTopBar());

        ctx.toastHandler = this::showToast;
        ctx.navHandler = this::openPage;
        ctx.statusUpdater = this::refreshTopStatus;

        openPage("dashboard");

        Scene scene = new Scene(root, 1300, 800);
        registerHotkeys(scene);

        stage.setTitle("YCinema Center Management System");
        stage.setScene(scene);
        stage.show();

        startClock();
        ctx.reloadAll(() -> openPage(currentKey));
    }

    @Override
    public void stop() {
        if (ctx != null) ctx.shutdown();
    }

    // Sidebar navigation with SVG icons and collapse toggle
    private VBox buildSidebar() {
        VBox box = new VBox(6);
        box.setPrefWidth(225);
        UiTheme.styleSidebar(box);

        HBox brand = new HBox(10);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 0, 12, 4));

        try {
            ImageView logo = new ImageView(new Image(getClass().getResourceAsStream("/images/logo.png")));
            logo.setFitWidth(38);
            logo.setFitHeight(38);
            brand.getChildren().add(logo);
        } catch (Exception ignored) {}

        Label title = new Label("YCinema");
        title.setStyle("-fx-text-fill: #F4EFE8; -fx-font-size: 19px; -fx-font-weight: bold;");
        Label sub = new Label("Cinema Center POS");
        sub.setStyle("-fx-text-fill: " + UiTheme.GOLD + "; -fx-font-size: 11px;");
        VBox brandTxt = new VBox(1, title, sub);
        brand.getChildren().add(brandTxt);

        addNav(box, "dashboard", "Dashboard  (F1)", "M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z");
        addNav(box, "boxoffice", "Box Office POS  (F2)", "M20 4H4c-1.1 0-2 .9-2 2v4c1.1 0 2 .9 2 2s-.9 2-2 2v4c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2v-4c-1.1 0-2-.9-2-2s.9-2 2-2V6c0-1.1-.9-2-2-2z");
        addNav(box, "movies", "Movies Catalog  (F3)", "M18 4l2 4h-3l-2-4h-2l2 4h-3l-2-4H8l2 4H7L5 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V4h-4z");
        addNav(box, "screenings", "Showtimes & Halls  (F4)", "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z");
        addNav(box, "customers", "Customers & VIP  (F6)", "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5z");
        addNav(box, "snacks", "Concession Stand  (F7)", "M18.06 22.99h1.66c.84 0 1.53-.64 1.63-1.46L23 5.05h-5V1h-1.97v4.05h-4.97l.3 2.34c1.71.47 3.31 1.32 4.27 2.26 1.44 1.42 2.43 2.89 2.43 5.29v8.05zM1 21.99V21h15.03v.99c0 .55-.45 1-1.01 1H2.01c-.56 0-1.01-.45-1.01-1zm15.03-7c0-5-15.03-5-15.03 0h15.03zM1.02 17h15v2h-15z");
        addNav(box, "staff", "Staff & Payroll  (F8)", "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z");
        addNav(box, "reports", "Reports & Print  (F9)", "M19 8H5c-1.66 0-3 1.34-3 3v6h4v4h12v-4h4v-6c0-1.66-1.34-3-3-3zm-3 11H8v-5h8v5zm3-7c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm-1-9H6v4h12V3z");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button btnTheme = new Button("Cinema Dark / Light");
        btnTheme.setMaxWidth(Double.MAX_VALUE);
        btnTheme.setStyle("-fx-background-color: #3D2E2E; -fx-text-fill: " + UiTheme.GOLD + "; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7; -fx-cursor: hand;");
        btnTheme.setOnAction(e -> {
            UiTheme.darkMode = !UiTheme.darkMode;
            UiTheme.styleRoot(root);
            root.setTop(buildTopBar());
            refreshTopStatus();
            openPage(currentKey);
        });

        box.getChildren().addAll(spacer, btnTheme);
        box.getChildren().add(0, brand);
        return box;
    }

    private void addNav(VBox box, String key, String label, String svgPath) {
        Button b = new Button(label);
        b.setGraphic(UiTheme.icon(svgPath, "#E6DDD3"));
        b.setGraphicTextGap(10);
        b.setMaxWidth(Double.MAX_VALUE);
        UiTheme.styleNav(b, false);
        b.setOnAction(e -> openPage(key));
        navButtons.put(key, b);
        navLabels.put(key, label);
        box.getChildren().add(b);
    }

    // Top bar: collapse button, page title, toast pill, clerk switcher, sync, clock, DB status
    private HBox buildTopBar() {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 18, 10, 14));
        bar.setStyle("-fx-background-color: " + UiTheme.bgCard() + "; -fx-border-color: " + UiTheme.borderCol() + "; -fx-border-width: 0 0 1 0;");

        Button btnToggle = new Button("Menu");
        UiTheme.styleLight(btnToggle);
        btnToggle.setOnAction(e -> toggleSidebar());

        pageTitle = new Label("Dashboard");
        pageTitle.setStyle("-fx-text-fill: " + UiTheme.textMain() + "; -fx-font-size: 19px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        toastLabel = new Label("");
        toastLabel.setVisible(false);

        clerkMenu = new MenuButton("On Duty: Loading...");
        clerkMenu.setStyle("-fx-background-color: " + UiTheme.GOLD_SOFT + "; -fx-background-radius: 7; -fx-font-weight: bold;");

        Button btnSync = new Button("Sync (F5)");
        UiTheme.styleLight(btnSync);
        btnSync.setOnAction(e -> {
            showToast("Syncing database...", false);
            ctx.reloadAll(() -> {
                openPage(currentKey);
                showToast("Synced with Supabase!", false);
            });
        });

        clockLabel = UiTheme.muted(LocalTime.now().format(CLOCK_FMT));

        statusLabel = new Label("Connecting...");
        statusLabel.setStyle("-fx-text-fill: #8A6D3B; -fx-font-weight: bold;");

        bar.getChildren().addAll(btnToggle, pageTitle, spacer, toastLabel, clerkMenu, btnSync, clockLabel, statusLabel);
        return bar;
    }

    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        sidebar.setPrefWidth(sidebarCollapsed ? 58 : 225);
        Node brand = sidebar.getChildren().get(0);
        brand.setVisible(!sidebarCollapsed);
        brand.setManaged(!sidebarCollapsed);
        navButtons.forEach((k, b) -> b.setText(sidebarCollapsed ? "" : navLabels.get(k)));
    }

    private void refreshTopStatus() {
        statusLabel.setText(ctx.connected ? "DB: Connected" : "DB: Offline (.env)");
        statusLabel.setStyle(ctx.connected
                ? "-fx-text-fill: " + UiTheme.GREEN + "; -fx-font-weight: bold;"
                : "-fx-text-fill: " + UiTheme.DANGER + "; -fx-font-weight: bold;");

        clerkMenu.getItems().clear();
        for (Clerk ck : ctx.clerks) {
            MenuItem mi = new MenuItem(ck.getClerkName() + "  [" + ck.getRole() + "]");
            mi.setOnAction(e -> {
                ctx.activeClerk = ck;
                ctx.shiftStartedAt = LocalTime.now();
                updateClerkButtonText();
                showToast("Switched active staff to " + ck.getClerkName(), false);
            });
            clerkMenu.getItems().add(mi);
        }
        updateClerkButtonText();
    }

    private void updateClerkButtonText() {
        if (ctx.activeClerk == null) {
            clerkMenu.setText("Staff: Manager");
        } else {
            clerkMenu.setText("On Duty: " + ctx.activeClerk.getClerkName() + " (" + ctx.activeClerk.getRole() + ")");
        }
    }

    private void openPage(String key) {
        currentKey = key;
        navButtons.forEach((k, b) -> UiTheme.styleNav(b, k.equals(key)));

        Node view;
        switch (key) {
            case "boxoffice":
                pageTitle.setText("Box Office POS & Bookings");
                view = BoxOfficeView.build(ctx);
                break;
            case "movies":
                pageTitle.setText("Movies Catalog");
                view = MoviesView.build(ctx);
                break;
            case "screenings":
                pageTitle.setText("Showtimes & Cinema Halls");
                view = ScreeningsView.build(ctx);
                break;
            case "customers":
                pageTitle.setText("Customers & Loyalty CRM");
                view = CustomersView.build(ctx);
                break;
            case "snacks":
                pageTitle.setText("Concession Stand & Menu");
                view = SnacksView.build(ctx);
                break;
            case "staff":
                pageTitle.setText("Staff, Work Shifts & Monthly Payroll");
                view = StaffView.build(ctx);
                break;
            case "reports":
                pageTitle.setText("Reports & PDF Print Center");
                view = ReportsView.build(ctx);
                break;
            default:
                pageTitle.setText("Cinema Executive Dashboard");
                view = DashboardView.build(ctx);
                break;
        }
        root.setCenter(view);
    }

    private void showToast(String msg, boolean isError) {
        String bg = isError ? UiTheme.DANGER : UiTheme.GREEN;
        toastLabel.setText(msg);
        toastLabel.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: #FFFFFF; -fx-padding: 4 12 4 12; -fx-background-radius: 6; -fx-font-weight: bold;");
        toastLabel.setVisible(true);
        PauseTransition pt = new PauseTransition(Duration.seconds(3.5));
        pt.setOnFinished(e -> toastLabel.setVisible(false));
        pt.play();
    }

    private void startClock() {
        Timeline tl = new Timeline(new KeyFrame(Duration.seconds(1),
                e -> clockLabel.setText(LocalTime.now().format(CLOCK_FMT))));
        tl.setCycleCount(Animation.INDEFINITE);
        tl.play();
    }

    private void registerHotkeys(Scene scene) {
        scene.setOnKeyPressed(e -> {
            KeyCode c = e.getCode();
            if (c == KeyCode.F1) openPage("dashboard");
            else if (c == KeyCode.F2) openPage("boxoffice");
            else if (c == KeyCode.F3) openPage("movies");
            else if (c == KeyCode.F4) openPage("screenings");
            else if (c == KeyCode.F5) ctx.reloadAll(() -> openPage(currentKey));
            else if (c == KeyCode.F6) openPage("customers");
            else if (c == KeyCode.F7) openPage("snacks");
            else if (c == KeyCode.F8) openPage("staff");
            else if (c == KeyCode.F9) openPage("reports");
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
