package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.Snack;
import com.ycinma.report.ReportManager;
import java.util.*;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

// Concession Stand & Snacks Menu Manager
public class SnacksView {

    public static Node build(AppContext ctx) {
        VBox root = new VBox(12);
        root.setPadding(new Insets(16));

        HBox kpis = new HBox(12);
        Runnable refreshKpis = () -> {
            int units = ctx.snacks.stream().mapToInt(Snack::getSold).sum();
            double rev = ctx.snacks.stream().mapToDouble(Snack::getRevenue).sum();
            Snack top = ctx.snacks.stream().max(Comparator.comparingInt(Snack::getSold)).orElse(null);
            kpis.getChildren().setAll(
                    UiTheme.kpiCard("Menu Items", String.valueOf(ctx.snacks.size()), "Active concession items"),
                    UiTheme.kpiCard("Units Sold", String.valueOf(units), "Ordered across bookings"),
                    UiTheme.kpiCard("Concession Revenue", UiTheme.money(rev), "Total snack sales"),
                    UiTheme.kpiCard("Best Seller", top == null ? "-" : top.getSnackName(), top == null ? "" : top.getSold() + " units sold")
            );
        };
        refreshKpis.run();

        TableView<Snack> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                UiTheme.col("ID", "snackId", 55),
                UiTheme.col("Snack Name", "snackName", 220),
                UiTheme.col("Category", "category", 125),
                UiTheme.moneyCol("Unit Price", "price", 100),
                UiTheme.col("Sold Qty", "sold", 90),
                UiTheme.moneyCol("Total Revenue", "revenue", 115)
        );

        TextField tfSearch = UiTheme.field("Search snack...", 190);
        ComboBox<String> cbCatFilter = UiTheme.combo(140);
        cbCatFilter.setItems(FXCollections.observableArrayList("All Categories", "Popcorn", "Drinks", "Snacks", "Candy", "Combo"));
        cbCatFilter.setValue("All Categories");

        Button btnPdf = new Button("Snacks Sales PDF");
        UiTheme.styleLight(btnPdf);
        btnPdf.setOnAction(e -> ctx.runBg(() -> {
            try { ReportManager.openReport("/reports/snacks_report.jrxml", "Concession Sales Report"); }
            catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
        }));

        Runnable applyFilter = () -> {
            String q = tfSearch.getText() == null ? "" : tfSearch.getText().trim().toLowerCase();
            String cat = cbCatFilter.getValue();
            List<Snack> out = ctx.snacks.stream().filter(s -> {
                if (cat != null && !"All Categories".equals(cat)
                        && (s.getCategory() == null || !s.getCategory().equalsIgnoreCase(cat))) return false;
                return q.isEmpty() || (s.getSnackName() != null && s.getSnackName().toLowerCase().contains(q));
            }).collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(out));
        };
        tfSearch.setOnKeyReleased(e -> applyFilter.run());
        cbCatFilter.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        // Form bar
        TextField tfName = UiTheme.field("Snack Name *", 190);
        ComboBox<String> cbCat = UiTheme.combo(135);
        cbCat.setEditable(true);
        cbCat.setItems(FXCollections.observableArrayList("Popcorn", "Drinks", "Snacks", "Candy", "Combo"));
        cbCat.setValue("Popcorn");
        TextField tfPrice = UiTheme.field("Price ($)", 95);

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel == null) return;
            tfName.setText(sel.getSnackName());
            cbCat.setValue(sel.getCategory());
            tfPrice.setText(String.valueOf(sel.getPrice()));
        });

        Button btnPlus = new Button("+$0.50");
        UiTheme.styleLight(btnPlus);
        btnPlus.setOnAction(e -> adjustPrice(tfPrice, 0.50));

        Button btnMinus = new Button("-$0.50");
        UiTheme.styleLight(btnMinus);
        btnMinus.setOnAction(e -> adjustPrice(tfPrice, -0.50));

        Button btnAdd = new Button("Add Item");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            if (tfName.getText().trim().isEmpty()) { ctx.toastError("Snack name is required."); return; }
            try {
                double pr = Double.parseDouble(tfPrice.getText().trim());
                if (pr <= 0) { ctx.toastError("Price must be greater than 0."); return; }
                String cat = cbCat.getEditor().getText().trim().isEmpty() ? cbCat.getValue() : cbCat.getEditor().getText().trim();
                Snack s = new Snack(0, tfName.getText().trim(), cat, pr);
                ctx.runBg(() -> {
                    try {
                        ctx.snackDAO.insert(s);
                        ctx.snacks = ctx.snackDAO.getAll();
                        Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                        ctx.toast("Added snack: " + s.getSnackName());
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } catch (Exception ex) {
                ctx.toastError("Enter a valid numeric price.");
            }
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Snack sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a snack row to update."); return; }
            try {
                double pr = Double.parseDouble(tfPrice.getText().trim());
                if (pr <= 0) { ctx.toastError("Price must be positive."); return; }
                String cat = cbCat.getEditor().getText().trim().isEmpty() ? cbCat.getValue() : cbCat.getEditor().getText().trim();
                sel.setSnackName(tfName.getText().trim());
                sel.setCategory(cat);
                sel.setPrice(pr);
                ctx.runBg(() -> {
                    try {
                        ctx.snackDAO.update(sel);
                        ctx.snacks = ctx.snackDAO.getAll();
                        Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                        ctx.toast("Snack updated!");
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } catch (Exception ex) {
                ctx.toastError("Invalid numeric price.");
            }
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Snack sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (sel.getSold() > 0) {
                ctx.toastError("Cannot delete snack with " + sel.getSold() + " recorded sales.");
                return;
            }
            ctx.runBg(() -> {
                try {
                    ctx.snackDAO.delete(sel.getSnackId());
                    ctx.snacks = ctx.snackDAO.getAll();
                    Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                    ctx.toast("Snack removed.");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox topBar = new HBox(8, tfSearch, cbCatFilter, sp, btnPdf);
        topBar.setAlignment(Pos.CENTER_LEFT);

        HBox formBar = new HBox(8, tfName, cbCat, tfPrice, btnMinus, btnPlus, btnAdd, btnUpdate, btnDel);
        formBar.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(kpis, UiTheme.card(topBar, formBar), table);
        return root;
    }

    private static void adjustPrice(TextField tf, double delta) {
        try {
            double v = tf.getText().trim().isEmpty() ? 5.0 : Double.parseDouble(tf.getText().trim());
            v = Math.max(0.5, Math.round((v + delta) * 100.0) / 100.0);
            tf.setText(String.format(Locale.US, "%.2f", v));
        } catch (Exception ignored) {}
    }
}
