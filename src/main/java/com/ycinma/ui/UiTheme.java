package com.ycinma.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.TableView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

// Pure JavaFX styling helpers (no external CSS file)
public class UiTheme {

    public static final String BG_CREAM = "#F4EFE8";
    public static final String BG_SIDEBAR = "#2E2424";
    public static final String BURGUNDY = "#7A2E37";
    public static final String GOLD = "#C9A15C";
    public static final String DANGER = "#A13D3D";
    public static final String LIGHT_BTN = "#EAE2D7";

    public static void styleRoot(Pane pane) {
        pane.setStyle("-fx-background-color: " + BG_CREAM + "; -fx-font-family: 'Segoe UI', 'Arial'; -fx-font-size: 13px;");
    }

    public static void styleSidebar(VBox box) {
        box.setBackground(new Background(new BackgroundFill(Color.web(BG_SIDEBAR), CornerRadii.EMPTY, Insets.EMPTY)));
        box.setPadding(new Insets(18, 12, 18, 12));
    }

    public static void styleNav(Button b, boolean active) {
        String bg = active ? BURGUNDY : "transparent";
        String fg = active ? "#FFFFFF" : "#E6DDD3";
        String weight = active ? "bold" : "normal";
        String border = active ? "-fx-border-color: " + GOLD + "; -fx-border-width: 0 0 0 3;" : "";
        b.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + fg + "; -fx-font-weight: " + weight
                + "; -fx-alignment: CENTER_LEFT; -fx-padding: 10 14 10 14; -fx-background-radius: 8; -fx-cursor: hand;" + border);
    }

    public static void styleCard(Region r) {
        r.setBackground(new Background(new BackgroundFill(Color.WHITE, new CornerRadii(10), Insets.EMPTY)));
        r.setBorder(new Border(new BorderStroke(Color.web("#E2D9CC"), BorderStrokeStyle.SOLID, new CornerRadii(10), BorderWidths.DEFAULT)));
        r.setPadding(new Insets(14));
    }

    public static void stylePrimary(Button b) {
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setStyle("-fx-background-color: " + BURGUNDY + "; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 8 15 8 15; -fx-cursor: hand;");
    }

    public static void styleSecondary(Button b) {
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setStyle("-fx-background-color: " + GOLD + "; -fx-text-fill: #2E2424; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 8 15 8 15; -fx-cursor: hand;");
    }

    public static void styleSuccess(Button b) {
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setStyle("-fx-background-color: #2E6F40; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 8 15 8 15; -fx-cursor: hand;");
    }

    public static void styleDanger(Button b) {
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setStyle("-fx-background-color: " + DANGER + "; -fx-text-fill: #FFFFFF; -fx-background-radius: 6; -fx-padding: 8 14 8 14; -fx-cursor: hand;");
    }

    public static void styleLight(Button b) {
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setStyle("-fx-background-color: " + LIGHT_BTN + "; -fx-text-fill: #2E2424; -fx-background-radius: 6; -fx-padding: 8 14 8 14; -fx-cursor: hand;");
    }

    public static void styleInput(Control c) {
        c.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #D4C8B8; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 4 8 4 8;");
    }

    public static void styleTable(TableView<?> t) {
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        t.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E2D9CC; -fx-border-radius: 8; -fx-background-radius: 8;");
    }
}
