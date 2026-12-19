package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.BookingRow;
import com.ycinma.model.Customer;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

// Customers CRM, Loyalty Tiers (Regular / Silver / Gold), and Booking History
public class CustomersView {

    public static Node build(AppContext ctx) {
        VBox root = new VBox(12);
        root.setPadding(new Insets(16));

        HBox kpis = new HBox(12);
        Runnable refreshKpis = () -> {
            long gold = ctx.customers.stream().filter(c -> "Gold".equals(c.getTier())).count();
            long silver = ctx.customers.stream().filter(c -> "Silver".equals(c.getTier())).count();
            Customer top = ctx.customers.stream().max(Comparator.comparingDouble(Customer::getSpent)).orElse(null);
            kpis.getChildren().setAll(
                    UiTheme.kpiCard("Total Customers", String.valueOf(ctx.customers.size()), "Registered cinema members"),
                    UiTheme.kpiCard("Gold VIP ($100+)", String.valueOf(gold), "Eligible for 15% VIP discount"),
                    UiTheme.kpiCard("Silver ($40+)", String.valueOf(silver), "Frequent cinema guests"),
                    UiTheme.kpiCard("Top Spender", top == null ? "-" : top.getCustomerName(), top == null ? "" : UiTheme.money(top.getSpent()) + " spent")
            );
        };
        refreshKpis.run();

        TableView<Customer> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                UiTheme.col("ID", "customerId", 55),
                UiTheme.col("Customer Name", "customerName", 175),
                UiTheme.col("Gender", "gender", 75),
                UiTheme.col("Age", "age", 55),
                UiTheme.col("Phone", "customerPhone", 130),
                UiTheme.col("Visits", "visits", 65),
                UiTheme.moneyCol("Spent", "spent", 85),
                UiTheme.col("Loyalty Tier", "tier", 85)
        );

        TextField tfSearch = UiTheme.field("Search name, phone, ID...", 230);
        ComboBox<String> cbTier = UiTheme.combo(135);
        cbTier.setItems(FXCollections.observableArrayList("All Tiers", "Gold", "Silver", "Regular"));
        cbTier.setValue("All Tiers");

        Runnable applyFilter = () -> {
            String q = tfSearch.getText() == null ? "" : tfSearch.getText().trim().toLowerCase();
            String tr = cbTier.getValue();
            List<Customer> out = ctx.customers.stream().filter(c -> {
                if (tr != null && !"All Tiers".equals(tr) && !c.getTier().equals(tr)) return false;
                if (q.isEmpty()) return true;
                return String.valueOf(c.getCustomerId()).contains(q)
                        || (c.getCustomerName() != null && c.getCustomerName().toLowerCase().contains(q))
                        || (c.getCustomerPhone() != null && c.getCustomerPhone().contains(q));
            }).collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(out));
        };
        tfSearch.setOnKeyReleased(e -> applyFilter.run());
        cbTier.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        // Side card: Customer Editor + Customer's Booking History
        TextField tfName = UiTheme.field("Full Name *", 200);
        ComboBox<String> cbGender = UiTheme.combo(115);
        cbGender.setItems(FXCollections.observableArrayList("male", "female"));
        cbGender.setValue("male");
        DatePicker dpBirth = new DatePicker(LocalDate.of(2002, 5, 15));
        UiTheme.styleInput(dpBirth);
        TextField tfPhone = UiTheme.field("Mobile Phone", 180);

        Label lblTierBadge = UiTheme.badge("Select Customer", "#EDE6DC", "#2B2222");

        TableView<BookingRow> histTable = new TableView<>();
        UiTheme.styleTable(histTable);
        histTable.setPrefHeight(185);
        histTable.getColumns().addAll(
                UiTheme.col("#", "bookingId", 45),
                UiTheme.col("Movie", "movieTitle", 130),
                UiTheme.col("Seats", "seatLabel", 65),
                UiTheme.moneyCol("Total", "totalPrice", 70)
        );

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel == null) return;
            tfName.setText(sel.getCustomerName());
            cbGender.setValue(sel.getGender());
            if (sel.getBirthdate() != null) dpBirth.setValue(sel.getBirthdate());
            tfPhone.setText(sel.getCustomerPhone() == null ? "" : sel.getCustomerPhone());
            lblTierBadge.setText(sel.getTier() + " Member  |  " + sel.getVisits() + " visits");

            List<BookingRow> hist = ctx.bookings.stream()
                    .filter(b -> b.getCustomerId() == sel.getCustomerId())
                    .collect(Collectors.toList());
            histTable.setItems(FXCollections.observableArrayList(hist));
        });

        Button btnAdd = new Button("Add");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            String nm = tfName.getText().trim();
            if (nm.isEmpty()) { ctx.toastError("Customer name is required."); return; }
            if (dpBirth.getValue() == null || dpBirth.getValue().isAfter(LocalDate.now())) {
                ctx.toastError("Birthdate must be a valid past date.");
                return;
            }
            Customer cu = new Customer(0, nm, cbGender.getValue(), dpBirth.getValue(), tfPhone.getText().trim());
            ctx.runBg(() -> {
                try {
                    ctx.customerDAO.insert(cu);
                    ctx.customers = ctx.customerDAO.getAll();
                    Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                    ctx.toast("Customer registered!");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Customer sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a customer first."); return; }
            if (dpBirth.getValue() == null || dpBirth.getValue().isAfter(LocalDate.now())) {
                ctx.toastError("Invalid birthdate.");
                return;
            }
            sel.setCustomerName(tfName.getText().trim());
            sel.setGender(cbGender.getValue());
            sel.setBirthdate(dpBirth.getValue());
            sel.setCustomerPhone(tfPhone.getText().trim());
            ctx.runBg(() -> {
                try {
                    ctx.customerDAO.update(sel);
                    ctx.customers = ctx.customerDAO.getAll();
                    Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                    ctx.toast("Customer updated!");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Customer sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (sel.getVisits() > 0) {
                ctx.toastError("Cannot delete customer with " + sel.getVisits() + " recorded bookings.");
                return;
            }
            ctx.runBg(() -> {
                try {
                    ctx.customerDAO.delete(sel.getCustomerId());
                    ctx.customers = ctx.customerDAO.getAll();
                    Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                    ctx.toast("Customer deleted.");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnBookFor = new Button("Book Tickets for Customer");
        UiTheme.styleSuccess(btnBookFor);
        btnBookFor.setMaxWidth(Double.MAX_VALUE);
        btnBookFor.setOnAction(e -> {
            Customer sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a customer first."); return; }
            ctx.openBoxOfficeForCustomer(sel);
        });

        HBox filterBar = new HBox(8, tfSearch, cbTier);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        VBox leftCol = new VBox(10, UiTheme.card(filterBar), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(leftCol, Priority.ALWAYS);

        GridPane fg = new GridPane();
        fg.setHgap(8); fg.setVgap(8);
        fg.add(UiTheme.muted("Name *"), 0, 0);     fg.add(tfName, 1, 0);
        fg.add(UiTheme.muted("Gender"), 0, 1);     fg.add(cbGender, 1, 1);
        fg.add(UiTheme.muted("Birthdate"), 0, 2);  fg.add(dpBirth, 1, 2);
        fg.add(UiTheme.muted("Phone"), 0, 3);      fg.add(tfPhone, 1, 3);

        VBox rightCol = UiTheme.card(
                new HBox(10, UiTheme.sectionTitle("Customer Profile"), lblTierBadge),
                fg,
                new HBox(6, btnAdd, btnUpdate, btnDel),
                btnBookFor,
                new Separator(),
                UiTheme.sectionTitle("Customer Booking History"),
                histTable
        );
        rightCol.setPrefWidth(350);
        rightCol.setMinWidth(340);

        HBox split = new HBox(12, leftCol, rightCol);
        VBox.setVgrow(split, Priority.ALWAYS);
        root.getChildren().addAll(kpis, split);
        return root;
    }
}
