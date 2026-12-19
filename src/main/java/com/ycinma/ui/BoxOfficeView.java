package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.*;
import com.ycinma.report.ReportManager;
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
import javafx.util.StringConverter;

// Integrated Box Office POS (Multi-Seat + Snack Tiles + Change Calculator) & Bookings Register
public class BoxOfficeView {

    public static Node build(AppContext ctx) {
        VBox root = new VBox(10);
        root.setPadding(new Insets(14));

        ToggleGroup modeGrp = new ToggleGroup();
        ToggleButton tbPos = new ToggleButton("1. Box Office POS (Sell Tickets & Snacks)");
        ToggleButton tbReg = new ToggleButton("2. Bookings Register & Refunds (" + ctx.bookings.size() + ")");
        tbPos.setToggleGroup(modeGrp);
        tbReg.setToggleGroup(modeGrp);
        tbPos.setSelected(true);
        UiTheme.stylePill(tbPos, true);
        UiTheme.stylePill(tbReg, false);

        StackPane body = new StackPane();
        VBox.setVgrow(body, Priority.ALWAYS);

        TableView<BookingRow> regTable = new TableView<>();
        Node posPane = buildPosPane(ctx, regTable, tbReg);
        Node regPane = buildRegisterPane(ctx, regTable);
        body.getChildren().setAll(posPane);

        tbPos.setOnAction(e -> {
            tbPos.setSelected(true);
            UiTheme.stylePill(tbPos, true);
            UiTheme.stylePill(tbReg, false);
            body.getChildren().setAll(posPane);
        });
        tbReg.setOnAction(e -> {
            tbReg.setSelected(true);
            UiTheme.stylePill(tbPos, false);
            UiTheme.stylePill(tbReg, true);
            regTable.setItems(FXCollections.observableArrayList(ctx.bookings));
            body.getChildren().setAll(regPane);
        });

        HBox tabs = new HBox(8, tbPos, tbReg);
        tabs.setAlignment(Pos.CENTER_LEFT);
        root.getChildren().addAll(tabs, body);
        return root;
    }

    private static Node buildPosPane(AppContext ctx, TableView<BookingRow> regTable, ToggleButton tbReg) {
        // State
        final List<Seat> selectedSeats = new ArrayList<>();
        final List<CartItem> cart = new ArrayList<>();
        final Set<String> takenPositions = new HashSet<>();

        // 1. Customer & Screening selector bar
        Customer walkIn = new Customer(0, "Walk-in Guest", "-", null, "-");
        List<Customer> custOptions = new ArrayList<>();
        custOptions.add(walkIn);
        custOptions.addAll(ctx.customers);

        ComboBox<Customer> cbCust = UiTheme.combo(215);
        cbCust.setItems(FXCollections.observableArrayList(custOptions));
        cbCust.setValue(ctx.targetCustomer != null ? ctx.targetCustomer : walkIn);
        ctx.targetCustomer = null;

        Button btnQuickCust = new Button("+ Guest");
        UiTheme.styleLight(btnQuickCust);
        Tooltip.install(btnQuickCust, new Tooltip("Quickly register a new customer"));

        ComboBox<String> cbFmtFilter = UiTheme.combo(95);
        cbFmtFilter.setItems(FXCollections.observableArrayList("All", "2D", "IMAX", "4DX"));
        cbFmtFilter.setValue("All");

        ComboBox<Screening> cbScreen = UiTheme.combo(340);
        cbScreen.setPromptText("Select Movie Showtime...");
        cbScreen.setItems(FXCollections.observableArrayList(ctx.screenings));
        cbScreen.setConverter(new StringConverter<>() {
            @Override public String toString(Screening s) {
                return s == null ? "Snack-Only Sale (No Ticket)" : s.getMovieTitle() + " | " + s.getHallName()
                        + " | " + s.getStartTime() + " | " + s.getScreeningType() + " (" + UiTheme.money(s.getTicketPrice()) + ")";
            }
            @Override public Screening fromString(String s) { return null; }
        });

        Label ageWarn = UiTheme.badge("", "#FDECEC", UiTheme.DANGER);
        ageWarn.setVisible(false);

        cbFmtFilter.setOnAction(e -> {
            String f = cbFmtFilter.getValue();
            List<Screening> list = "All".equals(f) ? ctx.screenings : ctx.screenings.stream()
                    .filter(s -> s.getScreeningType() != null && s.getScreeningType().toUpperCase().contains(f))
                    .collect(Collectors.toList());
            cbScreen.setItems(FXCollections.observableArrayList(list));
            if (!list.isEmpty()) cbScreen.setValue(list.get(0));
        });

        // 2. Interactive Theater Seat Map
        Label lblSeatSummary = UiTheme.muted("Available: 40  |  Booked: 0  |  Selected: 0");
        GridPane seatGrid = new GridPane();
        seatGrid.setHgap(6);
        seatGrid.setVgap(6);
        seatGrid.setAlignment(Pos.CENTER);

        // 3. Right Receipt & Checkout Panel
        Label lblMovieLine = new Label("No screening selected");
        lblMovieLine.setStyle("-fx-font-weight: bold; -fx-text-fill: " + UiTheme.textMain() + ";");
        Label lblSeatsLine = UiTheme.muted("Seats: None");
        lblSeatsLine.setWrapText(true);

        VBox cartBox = new VBox(5);
        Label lblSubTickets = UiTheme.muted("Tickets: $0.00");
        Label lblSubSnacks = UiTheme.muted("Snacks: $0.00");

        ComboBox<String> cbDiscount = UiTheme.combo(175);
        cbDiscount.setItems(FXCollections.observableArrayList(
                "No Discount", "Student 10% Off", "VIP Gold 15% Off", "Combo Deal (-$2.00)"));
        cbDiscount.setValue("No Discount");

        ComboBox<String> cbPayMethod = UiTheme.combo(105);
        cbPayMethod.setItems(FXCollections.observableArrayList("Cash", "Card"));
        cbPayMethod.setValue("Cash");

        Label lblGrandTotal = new Label("Total: $0.00");
        lblGrandTotal.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + UiTheme.BURGUNDY + ";");

        TextField tfCash = UiTheme.field("Cash Received ($)", 130);
        Label lblChange = UiTheme.badge("Change: $0.00", "#E7F4EA", UiTheme.GREEN);

        final double[] currentTotal = {0.0};

        Runnable recalc = () -> {
            // Age rating check
            Customer cu = cbCust.getValue();
            Screening sc = cbScreen.getValue();
            if (cu != null && cu.getBirthdate() != null && sc != null) {
                Movie mv = ctx.movies.stream().filter(m -> m.getMovieId() == sc.getMovieId()).findFirst().orElse(null);
                if (mv != null && mv.getAgeRate() > 0 && cu.getAge() < mv.getAgeRate()) {
                    ageWarn.setText("Age Alert: Customer is " + cu.getAge() + " (Rated +" + mv.getAgeRate() + ")");
                    ageWarn.setVisible(true);
                } else {
                    ageWarn.setVisible(false);
                }
            } else {
                ageWarn.setVisible(false);
            }

            double base = sc != null ? sc.getTicketPrice() : 0.0;
            double ticketsSum = 0.0;
            if (sc != null) {
                lblMovieLine.setText(sc.getMovieTitle() + "  (" + sc.getHallName() + " @ " + sc.getStartTime() + ")");
                for (Seat s : selectedSeats) ticketsSum += base + s.getExtra();
            } else {
                lblMovieLine.setText("Snack-Only Order");
            }

            lblSeatsLine.setText(selectedSeats.isEmpty()
                    ? "Seats: None selected"
                    : "Seats (" + selectedSeats.size() + "): " + selectedSeats.stream().map(s -> s.getLabel() + "[" + s.getSeatClass() + "]").collect(Collectors.joining(", ")));

            // Rebuild snack cart rows
            cartBox.getChildren().clear();
            double snackSum = 0.0;
            if (cart.isEmpty()) {
                cartBox.getChildren().add(UiTheme.muted("No snacks in cart. Click tiles to add."));
            } else {
                for (CartItem item : new ArrayList<>(cart)) {
                    snackSum += item.getLineTotal();
                    HBox r = new HBox(5);
                    r.setAlignment(Pos.CENTER_LEFT);
                    Label nm = new Label(item.getQty() + "x " + item.getName());
                    nm.setPrefWidth(145);
                    nm.setStyle("-fx-font-size: 12px; -fx-text-fill: " + UiTheme.textMain() + ";");
                    Label pr = UiTheme.muted(UiTheme.money(item.getLineTotal()));
                    Button minus = miniBtn("-");
                    Button plus = miniBtn("+");
                    Button rem = miniBtn("x");
                    r.getChildren().addAll(nm, pr, minus, plus, rem);
                    cartBox.getChildren().add(r);
                }
            }

            lblSubTickets.setText("Tickets Subtotal: " + UiTheme.money(ticketsSum));
            lblSubSnacks.setText("Snacks Subtotal: " + UiTheme.money(snackSum));

            double gross = ticketsSum + snackSum;
            String disc = cbDiscount.getValue();
            if ("Student 10% Off".equals(disc)) gross *= 0.90;
            else if ("VIP Gold 15% Off".equals(disc)) gross *= 0.85;
            else if ("Combo Deal (-$2.00)".equals(disc) && gross >= 2.0) gross -= 2.0;

            currentTotal[0] = Math.round(gross * 100.0) / 100.0;
            lblGrandTotal.setText("Total: " + UiTheme.money(currentTotal[0]));

            try {
                if (!tfCash.getText().trim().isEmpty()) {
                    double cash = Double.parseDouble(tfCash.getText().trim());
                    double ch = cash - currentTotal[0];
                    lblChange.setText(ch >= 0 ? "Change: " + UiTheme.money(ch) : "Due: " + UiTheme.money(-ch));
                } else {
                    lblChange.setText("Change: $0.00");
                }
            } catch (Exception ignored) {
                lblChange.setText("Change: -");
            }
        };

        // Wire cart +/- buttons cleanly via wrapper listener
        Runnable rebuildCartAndCalc = new Runnable() {
            @Override
            public void run() {
                recalc.run();
                int idx = 0;
                for (Node n : cartBox.getChildren()) {
                    if (n instanceof HBox && idx < cart.size()) {
                        CartItem item = cart.get(idx++);
                        HBox hb = (HBox) n;
                        ((Button) hb.getChildren().get(2)).setOnAction(e -> {
                            if (item.getQty() > 1) item.setQty(item.getQty() - 1);
                            else cart.remove(item);
                            this.run();
                        });
                        ((Button) hb.getChildren().get(3)).setOnAction(e -> {
                            item.setQty(item.getQty() + 1);
                            this.run();
                        });
                        ((Button) hb.getChildren().get(4)).setOnAction(e -> {
                            cart.remove(item);
                            this.run();
                        });
                    }
                }
            }
        };

        // Seat grid renderer (5 rows A..E x 8 cols with center aisle gap)
        Runnable renderSeatButtons = () -> {
            seatGrid.getChildren().clear();
            Screening sc = cbScreen.getValue();
            if (sc == null) {
                seatGrid.add(UiTheme.muted("Select a screening above to view hall seats."), 0, 0);
                return;
            }
            int bookedCount = 0;
            for (int r = 1; r <= 5; r++) {
                String rowChar = String.valueOf((char) ('A' + r - 1));
                String cls = (r == 5) ? "B" : (r >= 3 ? "A" : "S");
                Label rl = UiTheme.muted(rowChar);
                seatGrid.add(rl, 0, r - 1);

                for (int c = 1; c <= 8; c++) {
                    int gridCol = c <= 4 ? c : c + 1; // column 5 is center aisle
                    if (c == 5) {
                        Region aisle = new Region();
                        aisle.setPrefWidth(16);
                        seatGrid.add(aisle, 5, r - 1);
                    }
                    String posKey = r + ":" + c;
                    Seat seatObj = new Seat(0, sc.getHallId(), r, c, cls);
                    Button sb = new Button(seatObj.getLabel());
                    sb.setPrefSize(46, 30);

                    final int fr = r, fc = c;
                    boolean isTaken = takenPositions.contains(posKey);
                    boolean isSel = selectedSeats.stream().anyMatch(x -> x.getRow() == fr && x.getCol() == fc);
                    if (isTaken) {
                        bookedCount++;
                        sb.setDisable(true);
                        sb.setStyle("-fx-background-color: #B8ABA0; -fx-text-fill: #FFFFFF; -fx-background-radius: 6; -fx-font-size: 11px;");
                    } else {
                        styleSeatButton(sb, cls, isSel);
                        Tooltip.install(sb, new Tooltip(seatObj.getLabel() + " - " + seatObj.getClassName()
                                + " (+" + UiTheme.money(seatObj.getExtra()) + ")"));
                        sb.setOnAction(e -> {
                            Optional<Seat> ex = selectedSeats.stream().filter(x -> x.getRow() == fr && x.getCol() == fc).findFirst();
                            if (ex.isPresent()) {
                                selectedSeats.remove(ex.get());
                                styleSeatButton(sb, cls, false);
                            } else {
                                selectedSeats.add(seatObj);
                                styleSeatButton(sb, cls, true);
                            }
                            lblSeatSummary.setText("Available: " + (40 - takenPositions.size() - selectedSeats.size())
                                    + "  |  Booked: " + takenPositions.size() + "  |  Selected: " + selectedSeats.size());
                            rebuildCartAndCalc.run();
                        });
                    }
                    seatGrid.add(sb, gridCol, r - 1);
                }
            }
            lblSeatSummary.setText("Available: " + (40 - bookedCount - selectedSeats.size())
                    + "  |  Booked: " + bookedCount + "  |  Selected: " + selectedSeats.size());
        };

        Runnable loadSeatsForScreening = () -> {
            selectedSeats.clear();
            takenPositions.clear();
            Screening sc = cbScreen.getValue();
            if (sc == null) {
                renderSeatButtons.run();
                rebuildCartAndCalc.run();
                return;
            }
            ctx.runBg(() -> {
                Set<String> tk = new HashSet<>();
                try {
                    tk = ctx.seatDAO.getTakenPositions(sc.getScreeningId());
                } catch (Exception ignored) {}
                Set<String> finalTk = tk;
                Platform.runLater(() -> {
                    takenPositions.clear();
                    takenPositions.addAll(finalTk);
                    renderSeatButtons.run();
                    rebuildCartAndCalc.run();
                });
            });
        };

        // Best Pair auto-finder (picks center rows C/D cols 4&5 or nearest free adjacent pair)
        Button btnBestPair = new Button("Best Pair (2 Seats)");
        UiTheme.styleLight(btnBestPair);
        btnBestPair.setOnAction(e -> {
            Screening sc = cbScreen.getValue();
            if (sc == null) return;
            selectedSeats.clear();
            int[] prefRows = {3, 4, 2, 5, 1};
            int[][] prefPairs = {{4, 5}, {3, 4}, {5, 6}, {2, 3}, {6, 7}, {1, 2}, {7, 8}};
            outer:
            for (int r : prefRows) {
                String cls = (r == 5) ? "B" : (r >= 3 ? "A" : "S");
                for (int[] p : prefPairs) {
                    if (!takenPositions.contains(r + ":" + p[0]) && !takenPositions.contains(r + ":" + p[1])) {
                        selectedSeats.add(new Seat(0, sc.getHallId(), r, p[0], cls));
                        selectedSeats.add(new Seat(0, sc.getHallId(), r, p[1], cls));
                        break outer;
                    }
                }
            }
            renderSeatButtons.run();
            rebuildCartAndCalc.run();
        });

        Button btnClearSeats = new Button("Clear Seats");
        UiTheme.styleLight(btnClearSeats);
        btnClearSeats.setOnAction(e -> {
            selectedSeats.clear();
            renderSeatButtons.run();
            rebuildCartAndCalc.run();
        });

        // Quick guest registration dialog
        btnQuickCust.setOnAction(e -> {
            TextInputDialog td = new TextInputDialog();
            td.setTitle("Quick Customer");
            td.setHeaderText("Register Quick Customer (Name, Phone)");
            td.setContentText("Enter Name:");
            td.showAndWait().ifPresent(name -> {
                if (name.trim().isEmpty()) return;
                Customer nc = new Customer(0, name.trim(), "male", LocalDate.of(2002, 1, 1), "0590000000");
                ctx.runBg(() -> {
                    try {
                        long id = ctx.customerDAO.insert(nc);
                        nc.setCustomerId(id);
                        ctx.customers = ctx.customerDAO.getAll();
                        Platform.runLater(() -> {
                            List<Customer> opts = new ArrayList<>();
                            opts.add(walkIn);
                            opts.addAll(ctx.customers);
                            cbCust.setItems(FXCollections.observableArrayList(opts));
                            ctx.customers.stream().filter(c -> c.getCustomerId() == id).findFirst().ifPresent(cbCust::setValue);
                        });
                        ctx.toast("Registered customer #" + id);
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            });
        });

        cbCust.setOnAction(e -> {
            Customer cu = cbCust.getValue();
            if (cu != null && "Gold".equals(cu.getTier())) cbDiscount.setValue("VIP Gold 15% Off");
            rebuildCartAndCalc.run();
        });
        cbScreen.setOnAction(e -> loadSeatsForScreening.run());
        cbDiscount.setOnAction(e -> rebuildCartAndCalc.run());
        tfCash.setOnKeyReleased(e -> recalc.run());

        // Snack tiles grid + Classic Combo Deal button
        FlowPane snackTiles = new FlowPane(8, 8);
        for (Snack sn : ctx.snacks) {
            Button tile = new Button(sn.getSnackName() + "\n" + UiTheme.money(sn.getPrice()));
            tile.setPrefSize(142, 50);
            tile.setStyle("-fx-background-color: " + UiTheme.bgSubtle() + "; -fx-border-color: " + UiTheme.borderCol()
                    + "; -fx-border-radius: 7; -fx-background-radius: 7; -fx-text-fill: " + UiTheme.textMain()
                    + "; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand;");
            tile.setOnAction(e -> {
                CartItem ex = cart.stream().filter(c -> c.getSnack().getSnackId() == sn.getSnackId()).findFirst().orElse(null);
                if (ex != null) ex.setQty(ex.getQty() + 1);
                else cart.add(new CartItem(sn, 1));
                rebuildCartAndCalc.run();
            });
            snackTiles.getChildren().add(tile);
        }

        Button btnCombo = new Button("+ Duo Combo (Popcorn + 2 Drinks -$2)");
        UiTheme.styleSecondary(btnCombo);
        btnCombo.setOnAction(e -> {
            Snack pop = ctx.snacks.stream().filter(s -> s.getSnackName().toLowerCase().contains("popcorn")).findFirst().orElse(null);
            Snack drk = ctx.snacks.stream().filter(s -> "Drinks".equalsIgnoreCase(s.getCategory())).findFirst().orElse(null);
            if (pop != null) cart.add(new CartItem(pop, 1));
            if (drk != null) cart.add(new CartItem(drk, 2));
            cbDiscount.setValue("Combo Deal (-$2.00)");
            rebuildCartAndCalc.run();
        });

        Button btnSnackOnly = new Button("Snack-Only Mode");
        UiTheme.styleLight(btnSnackOnly);
        btnSnackOnly.setOnAction(e -> {
            cbScreen.setValue(null);
            selectedSeats.clear();
            loadSeatsForScreening.run();
        });

        // Confirm buttons
        Button btnConfirm = new Button("Confirm Booking");
        UiTheme.stylePrimary(btnConfirm);
        btnConfirm.setMaxWidth(Double.MAX_VALUE);

        Button btnConfirmPrint = new Button("Confirm & Print Ticket");
        UiTheme.styleSuccess(btnConfirmPrint);
        btnConfirmPrint.setMaxWidth(Double.MAX_VALUE);

        java.util.function.Consumer<Boolean> submitBooking = printAfter -> {
            Screening sc = cbScreen.getValue();
            if (sc == null && cart.isEmpty()) {
                ctx.toastError("Select a screening or add snacks first.");
                return;
            }
            if (sc != null && selectedSeats.isEmpty()) {
                ctx.toastError("Please pick at least one seat from the Hall Seat Map.");
                return;
            }
            btnConfirm.setDisable(true);
            btnConfirmPrint.setDisable(true);

            Customer cu = cbCust.getValue();
            Long custId = (cu != null && cu.getCustomerId() > 0) ? cu.getCustomerId() : null;
            long screenId = sc != null ? sc.getScreeningId() : 0;
            long hallId = sc != null ? sc.getHallId() : 0;
            double base = sc != null ? sc.getTicketPrice() : 0;
            List<Seat> seatsCopy = new ArrayList<>(selectedSeats);
            List<CartItem> cartCopy = new ArrayList<>(cart);
            double finalTotal = currentTotal[0];

            ctx.runBg(() -> {
                try {
                    long newId = ctx.bookingDAO.create(custId, ctx.activeClerkIdForBooking(),
                            screenId, hallId, seatsCopy, base, cartCopy, finalTotal);
                    ctx.bookings = ctx.bookingDAO.getRows(ctx.hasBookingClerkCol);
                    ctx.screenings = ctx.screeningDAO.getAll();
                    ctx.customers = ctx.customerDAO.getAll();
                    ctx.snacks = ctx.snackDAO.getAll();
                    Platform.runLater(() -> {
                        btnConfirm.setDisable(false);
                        btnConfirmPrint.setDisable(false);
                        cart.clear();
                        selectedSeats.clear();
                        tfCash.clear();
                        tbReg.setText("2. Bookings Register & Refunds (" + ctx.bookings.size() + ")");
                        regTable.setItems(FXCollections.observableArrayList(ctx.bookings));
                        loadSeatsForScreening.run();
                    });
                    ctx.toast("Booking #" + newId + " saved (" + UiTheme.money(finalTotal) + ")");
                    if (printAfter) {
                        ReportManager.openTicketReceipt(newId);
                    }
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        btnConfirm.setDisable(false);
                        btnConfirmPrint.setDisable(false);
                    });
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        };

        btnConfirm.setOnAction(e -> submitBooking.accept(false));
        btnConfirmPrint.setOnAction(e -> submitBooking.accept(true));

        // Preselect target screening or first screening
        if (ctx.targetScreening != null) {
            cbScreen.setValue(ctx.targetScreening);
            ctx.targetScreening = null;
        } else if (!ctx.screenings.isEmpty()) {
            cbScreen.setValue(ctx.screenings.get(0));
        }
        loadSeatsForScreening.run();

        // Assemble layout
        HBox topSelect = new HBox(8, cbCust, btnQuickCust, cbFmtFilter, cbScreen, btnSnackOnly, ageWarn);
        topSelect.setAlignment(Pos.CENTER_LEFT);

        Label screenArc = new Label("[   C I N E M A    S C R E E N   ]");
        screenArc.setMaxWidth(Double.MAX_VALUE);
        screenArc.setAlignment(Pos.CENTER);
        screenArc.setStyle("-fx-background-color: #2A2121; -fx-text-fill: " + UiTheme.GOLD
                + "; -fx-padding: 5; -fx-background-radius: 14 14 3 3; -fx-font-weight: bold; -fx-font-size: 11px;");

        HBox legend = new HBox(10,
                UiTheme.badge("Standard (+$0)", "#EDE6DC", "#2B2222"),
                UiTheme.badge("Premium (+$2)", UiTheme.GOLD_SOFT, "#5C4018"),
                UiTheme.badge("VIP (+$4)", "#F3E0E2", UiTheme.BURGUNDY),
                UiTheme.badge("Selected", UiTheme.BURGUNDY, "#FFFFFF"),
                UiTheme.badge("Booked", "#B8ABA0", "#FFFFFF"),
                new Region(), btnBestPair, btnClearSeats);
        HBox.setHgrow(legend.getChildren().get(5), Priority.ALWAYS);
        legend.setAlignment(Pos.CENTER_LEFT);

        VBox seatCard = UiTheme.card(
                new HBox(10, UiTheme.sectionTitle("Theater Hall Seat Map (Multi-Seat Toggle)"), lblSeatSummary),
                screenArc, seatGrid, legend);

        HBox snackHdr = new HBox(10, UiTheme.sectionTitle("Quick Concession Stand"), btnCombo);
        snackHdr.setAlignment(Pos.CENTER_LEFT);
        VBox snackCard = UiTheme.card(snackHdr, snackTiles);

        VBox leftCol = new VBox(10, seatCard, snackCard);
        HBox.setHgrow(leftCol, Priority.ALWAYS);

        VBox receiptCard = UiTheme.card(
                UiTheme.sectionTitle("Live Order Summary"),
                lblMovieLine,
                lblSeatsLine,
                new Separator(),
                UiTheme.sectionTitle("Snacks Cart"),
                cartBox,
                new Separator(),
                lblSubTickets,
                lblSubSnacks,
                new HBox(8, cbDiscount, cbPayMethod),
                lblGrandTotal,
                new HBox(8, tfCash, lblChange),
                btnConfirm,
                btnConfirmPrint
        );
        receiptCard.setPrefWidth(320);
        receiptCard.setMinWidth(310);

        HBox mainSplit = new HBox(12, leftCol, receiptCard);
        VBox page = new VBox(10, UiTheme.card(topSelect), mainSplit);
        return UiTheme.scroll(page);
    }

    private static Node buildRegisterPane(AppContext ctx, TableView<BookingRow> table) {
        VBox box = new VBox(10);

        UiTheme.styleTable(table);
        table.getColumns().setAll(
                UiTheme.col("ID", "bookingId", 55),
                UiTheme.col("Customer", "customerName", 145),
                UiTheme.col("Movie", "movieTitle", 165),
                UiTheme.col("Hall", "hallName", 70),
                UiTheme.col("Seats", "seatLabel", 90),
                UiTheme.col("Concession Snacks", "snacks", 185),
                UiTheme.moneyCol("Total", "totalPrice", 85),
                UiTheme.col("Status", "status", 80),
                UiTheme.col("Date / Time", "timeText", 125)
        );
        table.setItems(FXCollections.observableArrayList(ctx.bookings));

        TextField tfSearch = UiTheme.field("Search ID, customer, movie, seat...", 240);
        ComboBox<String> cbStatus = UiTheme.combo(125);
        cbStatus.setItems(FXCollections.observableArrayList("All Status", "Active", "Cancelled"));
        cbStatus.setValue("All Status");

        Label lblFilteredSum = UiTheme.badge("Total Shown: $0.00", UiTheme.GOLD_SOFT, "#5C4018");

        Runnable applyFilter = () -> {
            String q = tfSearch.getText() == null ? "" : tfSearch.getText().trim().toLowerCase();
            String st = cbStatus.getValue();
            List<BookingRow> out = ctx.bookings.stream().filter(b -> {
                if ("Active".equals(st) && !b.isActive()) return false;
                if ("Cancelled".equals(st) && b.isActive()) return false;
                if (q.isEmpty()) return true;
                return String.valueOf(b.getBookingId()).contains(q)
                        || b.getCustomerName().toLowerCase().contains(q)
                        || b.getMovieTitle().toLowerCase().contains(q)
                        || b.getSeatLabel().toLowerCase().contains(q);
            }).collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(out));
            double sum = out.stream().filter(BookingRow::isActive).mapToDouble(BookingRow::getTotalPrice).sum();
            lblFilteredSum.setText("Active Shown (" + out.size() + "): " + UiTheme.money(sum));
        };
        tfSearch.setOnKeyReleased(e -> applyFilter.run());
        cbStatus.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        Button btnTicket = new Button("Print Ticket");
        UiTheme.stylePrimary(btnTicket);
        btnTicket.setOnAction(e -> {
            BookingRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a booking row first."); return; }
            ctx.runBg(() -> {
                try { ReportManager.openTicketReceipt(sel.getBookingId()); }
                catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
            });
        });

        Button btnInvoice = new Button("Print Full Invoice");
        UiTheme.styleSecondary(btnInvoice);
        btnInvoice.setOnAction(e -> {
            BookingRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a booking row first."); return; }
            ctx.runBg(() -> {
                try { ReportManager.openBookingInvoice(sel.getBookingId()); }
                catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
            });
        });

        Button btnAddSnack = new Button("+ Add Snack");
        UiTheme.styleLight(btnAddSnack);
        btnAddSnack.setOnAction(e -> {
            BookingRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null || ctx.snacks.isEmpty()) { ctx.toastError("Select a booking row first."); return; }
            ChoiceDialog<Snack> dlg = new ChoiceDialog<>(ctx.snacks.get(0), ctx.snacks);
            dlg.setTitle("Add Concession Item");
            dlg.setHeaderText("Add snack to Booking #" + sel.getBookingId());
            dlg.setContentText("Snack:");
            dlg.showAndWait().ifPresent(sn -> ctx.runBg(() -> {
                try {
                    ctx.bookingDAO.addSnackToBooking(sel.getBookingId(), sn.getSnackId(), 1, sn.getPrice());
                    ctx.bookings = ctx.bookingDAO.getRows(ctx.hasBookingClerkCol);
                    ctx.snacks = ctx.snackDAO.getAll();
                    Platform.runLater(applyFilter);
                    ctx.toast("Added " + sn.getSnackName() + " to Booking #" + sel.getBookingId());
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            }));
        });

        Button btnCancel = new Button("Cancel / Restore Ticket");
        UiTheme.styleLight(btnCancel);
        btnCancel.setOnAction(e -> {
            BookingRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            boolean toCancel = sel.isActive();
            ctx.runBg(() -> {
                try {
                    ctx.bookingDAO.setCancelled(sel.getBookingId(), toCancel);
                    ctx.bookings = ctx.bookingDAO.getRows(ctx.hasBookingClerkCol);
                    ctx.screenings = ctx.screeningDAO.getAll();
                    Platform.runLater(applyFilter);
                    ctx.toast(toCancel ? "Ticket cancelled & seat freed." : "Ticket restored.");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnDelete = new Button("Delete");
        UiTheme.styleDanger(btnDelete);
        btnDelete.setOnAction(e -> {
            BookingRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (!AppContext.confirm("Delete Booking #" + sel.getBookingId(), "Permanently delete this booking and its tickets?")) return;
            ctx.runBg(() -> {
                try {
                    ctx.bookingDAO.delete(sel.getBookingId());
                    ctx.bookings = ctx.bookingDAO.getRows(ctx.hasBookingClerkCol);
                    ctx.screenings = ctx.screeningDAO.getAll();
                    Platform.runLater(applyFilter);
                    ctx.toast("Booking #" + sel.getBookingId() + " deleted.");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnCsv = new Button("Export CSV");
        UiTheme.styleLight(btnCsv);
        btnCsv.setOnAction(e -> {
            List<String> lines = table.getItems().stream()
                    .map(b -> b.getBookingId() + ",\"" + b.getCustomerName() + "\",\"" + b.getMovieTitle() + "\","
                            + b.getHallName() + ",\"" + b.getSeatLabel() + "\"," + b.getTotalPrice() + "," + b.getStatus())
                    .collect(Collectors.toList());
            ctx.exportCsv("bookings_export.csv", "BookingID,Customer,Movie,Hall,Seats,Total,Status", lines);
        });

        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null) {
                long id = table.getSelectionModel().getSelectedItem().getBookingId();
                ctx.runBg(() -> {
                    try { ReportManager.openTicketReceipt(id); }
                    catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
                });
            }
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox bar = new HBox(8, tfSearch, cbStatus, lblFilteredSum, sp, btnTicket, btnInvoice, btnAddSnack, btnCancel, btnDelete, btnCsv);
        bar.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(UiTheme.card(bar), table);
        return box;
    }

    private static void styleSeatButton(Button b, String cls, boolean selected) {
        if (selected) {
            b.setStyle("-fx-background-color: " + UiTheme.BURGUNDY + "; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 6; -fx-font-size: 11px; -fx-cursor: hand;");
        } else if ("B".equals(cls)) {
            b.setStyle("-fx-background-color: #F3E0E2; -fx-border-color: " + UiTheme.BURGUNDY + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: " + UiTheme.BURGUNDY + "; -fx-font-weight: bold; -fx-font-size: 11px; -fx-cursor: hand;");
        } else if ("A".equals(cls)) {
            b.setStyle("-fx-background-color: " + UiTheme.GOLD_SOFT + "; -fx-border-color: " + UiTheme.GOLD + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #4A3310; -fx-font-size: 11px; -fx-cursor: hand;");
        } else {
            b.setStyle("-fx-background-color: #EDE6DC; -fx-text-fill: #2B2222; -fx-background-radius: 6; -fx-font-size: 11px; -fx-cursor: hand;");
        }
    }

    private static Button miniBtn(String txt) {
        Button b = new Button(txt);
        b.setStyle("-fx-background-color: #EAE2D7; -fx-text-fill: #2B2222; -fx-padding: 1 7 1 7; -fx-background-radius: 4; -fx-font-weight: bold; -fx-cursor: hand;");
        return b;
    }
}
