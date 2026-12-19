package com.ycinma.ui;

import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

// Pure JavaFX theme & widget builders (warm cinema light + optional dark mode)
public class UiTheme {

    public static boolean darkMode = false;

    public static final String SIDEBAR_BG = "#2A2121";
    public static final String BURGUNDY = "#7A2E37";
    public static final String BURGUNDY_DARK = "#5E2229";
    public static final String GOLD = "#C9A15C";
    public static final String GOLD_SOFT = "#F6EBD8";
    public static final String GREEN = "#2E6F40";
    public static final String DANGER = "#A13D3D";

    public static String bgMain() { return darkMode ? "#1E1919" : "#F4EFE8"; }
    public static String bgCard() { return darkMode ? "#2A2323" : "#FFFFFF"; }
    public static String bgSubtle() { return darkMode ? "#352C2C" : "#FAF7F2"; }
    public static String borderCol() { return darkMode ? "#453939" : "#E2D9CC"; }
    public static String textMain() { return darkMode ? "#F4EFE8" : "#2B2222"; }
    public static String textMuted() { return darkMode ? "#B8ABA0" : "#6B5E58"; }

    public static void styleRoot(Pane pane) {
        pane.setStyle("-fx-background-color: " + bgMain() + "; -fx-font-family: 'Segoe UI', 'Arial'; -fx-font-size: 13px;");
    }

    public static void styleSidebar(VBox box) {
        box.setBackground(new Background(new BackgroundFill(Color.web(SIDEBAR_BG), CornerRadii.EMPTY, Insets.EMPTY)));
        box.setPadding(new Insets(16, 10, 16, 10));
    }

    public static void styleNav(Button b, boolean active) {
        String bg = active ? BURGUNDY : "transparent";
        String fg = active ? "#FFFFFF" : "#E6DDD3";
        String weight = active ? "bold" : "normal";
        String border = active ? "-fx-border-color: " + GOLD + "; -fx-border-width: 0 0 0 3;" : "";
        b.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + fg + "; -fx-font-weight: " + weight
                + "; -fx-alignment: CENTER_LEFT; -fx-padding: 9 12 9 12; -fx-background-radius: 8; -fx-cursor: hand;" + border);
    }

    public static void styleCard(Region r) {
        r.setBackground(new Background(new BackgroundFill(Color.web(bgCard()), new CornerRadii(10), Insets.EMPTY)));
        r.setBorder(new Border(new BorderStroke(Color.web(borderCol()), BorderStrokeStyle.SOLID, new CornerRadii(10), BorderWidths.DEFAULT)));
        r.setPadding(new Insets(14));
    }

    public static VBox card(Node... children) {
        VBox box = new VBox(10, children);
        styleCard(box);
        return box;
    }

    public static VBox kpiCard(String label, String value, String sub) {
        VBox card = new VBox(3);
        card.setMinWidth(165);
        HBox.setHgrow(card, Priority.ALWAYS);
        styleCard(card);
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: " + (darkMode ? GOLD : BURGUNDY) + "; -fx-font-size: 22px; -fx-font-weight: bold;");
        Label l = new Label(label);
        l.setStyle("-fx-text-fill: " + textMain() + "; -fx-font-size: 12px; -fx-font-weight: bold;");
        card.getChildren().addAll(v, l);
        if (sub != null && !sub.isEmpty()) {
            Label s = new Label(sub);
            s.setStyle("-fx-text-fill: " + textMuted() + "; -fx-font-size: 11px;");
            card.getChildren().add(s);
        }
        return card;
    }

    public static Label sectionTitle(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: " + textMain() + "; -fx-font-size: 15px; -fx-font-weight: bold;");
        return l;
    }

    public static Label muted(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: " + textMuted() + "; -fx-font-size: 12px;");
        return l;
    }

    public static Label badge(String text, String bg, String fg) {
        Label l = new Label(text);
        l.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + fg
                + "; -fx-padding: 2 9 2 9; -fx-background-radius: 10; -fx-font-size: 11px; -fx-font-weight: bold;");
        return l;
    }

    public static void stylePrimary(Button b) {
        b.setStyle("-fx-background-color: " + BURGUNDY + "; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7 14 7 14; -fx-cursor: hand;");
    }

    public static void styleSecondary(Button b) {
        b.setStyle("-fx-background-color: " + GOLD + "; -fx-text-fill: #2A2121; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7 14 7 14; -fx-cursor: hand;");
    }

    public static void styleSuccess(Button b) {
        b.setStyle("-fx-background-color: " + GREEN + "; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7 14 7 14; -fx-cursor: hand;");
    }

    public static void styleDanger(Button b) {
        b.setStyle("-fx-background-color: " + DANGER + "; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7 13 7 13; -fx-cursor: hand;");
    }

    public static void styleLight(Button b) {
        String bg = darkMode ? "#3B3131" : "#EAE2D7";
        b.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + textMain() + "; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7 13 7 13; -fx-cursor: hand;");
    }

    public static void stylePill(ToggleButton b, boolean selected) {
        if (selected) {
            b.setStyle("-fx-background-color: " + BURGUNDY + "; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 14; -fx-padding: 5 13 5 13; -fx-cursor: hand;");
        } else {
            String bg = darkMode ? "#352C2C" : "#EDE5DA";
            b.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + textMain() + "; -fx-background-radius: 14; -fx-padding: 5 13 5 13; -fx-cursor: hand;");
        }
    }

    public static void styleInput(Control c) {
        String bg = darkMode ? "#221C1C" : "#FFFFFF";
        String bd = darkMode ? "#524343" : "#D4C8B8";
        c.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + textMain()
                + "; -fx-border-color: " + bd + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 8 5 8;");
        c.setMinHeight(33);
    }

    public static TextField field(String prompt, double width) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefWidth(width);
        styleInput(tf);
        return tf;
    }

    public static <T> ComboBox<T> combo(double width) {
        ComboBox<T> cb = new ComboBox<>();
        cb.setPrefWidth(width);
        styleInput(cb);
        return cb;
    }

    public static <T> void styleTable(TableView<T> t) {
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setStyle("-fx-background-color: " + bgCard() + "; -fx-border-color: " + borderCol() + "; -fx-border-radius: 8; -fx-background-radius: 8;");
        Label empty = muted("No matching records found.");
        t.setPlaceholder(empty);
    }

    public static <T> TableColumn<T, Object> col(String title, String prop, double width) {
        TableColumn<T, Object> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        c.setPrefWidth(width);
        return c;
    }

    public static <T> TableColumn<T, Double> moneyCol(String title, String prop, double width) {
        TableColumn<T, Double> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        c.setPrefWidth(width);
        c.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                } else {
                    setText(String.format(Locale.US, "$%.2f", val));
                    setAlignment(Pos.CENTER_RIGHT);
                    setStyle("-fx-font-weight: bold;");
                }
            }
        });
        return c;
    }

    public static ScrollPane scroll(Node content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background: " + bgMain() + "; -fx-background-color: transparent;");
        return sp;
    }

    public static SVGPath icon(String pathData, String color) {
        SVGPath svg = new SVGPath();
        svg.setContent(pathData);
        svg.setFill(Color.web(color));
        svg.setScaleX(0.82);
        svg.setScaleY(0.82);
        return svg;
    }

    public static String money(double v) {
        return String.format(Locale.US, "$%.2f", v);
    }
}
