package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.*;
import com.ycinma.report.ReportManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;

// Cinema Staff, Work Shifts & Monthly Payroll module
public class StaffView {

    public static Node build(AppContext ctx) {
        VBox root = new VBox(10);
        root.setPadding(new Insets(14));

        ToggleGroup grp = new ToggleGroup();
        ToggleButton tbEmp = new ToggleButton("1. Employees & Roles (" + ctx.clerks.size() + ")");
        ToggleButton tbShf = new ToggleButton("2. Work Shifts & Attendance");
        ToggleButton tbPay = new ToggleButton("3. Monthly Payroll & Salaries");
        tbEmp.setToggleGroup(grp); tbShf.setToggleGroup(grp); tbPay.setToggleGroup(grp);
        tbEmp.setSelected(true);
        UiTheme.stylePill(tbEmp, true);
        UiTheme.stylePill(tbShf, false);
        UiTheme.stylePill(tbPay, false);

        HBox tabBar = new HBox(8, tbEmp, tbShf, tbPay);
        tabBar.setAlignment(Pos.CENTER_LEFT);

        if (!ctx.hasShiftTable || !ctx.hasPayrollTable || !ctx.hasClerkHrCols) {
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label tip = UiTheme.badge("Local HR Mode (Run sql/upgrade_v3.sql in Supabase for Cloud HR sync)", UiTheme.GOLD_SOFT, "#5C4018");
            Button copySql = new Button("Copy SQL Upgrade");
            UiTheme.styleLight(copySql);
            copySql.setOnAction(e -> {
                try {
                    String sql = Files.readString(Path.of("sql/upgrade_v3.sql"));
                    ClipboardContent cc = new ClipboardContent();
                    cc.putString(sql);
                    Clipboard.getSystemClipboard().setContent(cc);
                    ctx.toast("Copied sql/upgrade_v3.sql to clipboard! Paste in Supabase SQL Editor.");
                } catch (Exception ex) {
                    ctx.toastError("Open sql/upgrade_v3.sql to copy the script.");
                }
            });
            tabBar.getChildren().addAll(sp, tip, copySql);
        }

        StackPane body = new StackPane();
        VBox.setVgrow(body, Priority.ALWAYS);
        body.getChildren().setAll(buildEmployeesTab(ctx, tbEmp));

        tbEmp.setOnAction(e -> {
            tbEmp.setSelected(true);
            UiTheme.stylePill(tbEmp, true); UiTheme.stylePill(tbShf, false); UiTheme.stylePill(tbPay, false);
            body.getChildren().setAll(buildEmployeesTab(ctx, tbEmp));
        });
        tbShf.setOnAction(e -> {
            tbShf.setSelected(true);
            UiTheme.stylePill(tbEmp, false); UiTheme.stylePill(tbShf, true); UiTheme.stylePill(tbPay, false);
            body.getChildren().setAll(buildShiftsTab(ctx));
        });
        tbPay.setOnAction(e -> {
            tbPay.setSelected(true);
            UiTheme.stylePill(tbEmp, false); UiTheme.stylePill(tbShf, false); UiTheme.stylePill(tbPay, true);
            body.getChildren().setAll(buildPayrollTab(ctx));
        });

        root.getChildren().addAll(tabBar, body);
        return root;
    }

    // Tab 1: Employees (public.clerk)
    private static Node buildEmployeesTab(AppContext ctx, ToggleButton tbEmp) {
        VBox box = new VBox(10);

        HBox kpis = new HBox(12);
        Runnable refreshKpis = () -> {
            double avgRate = ctx.clerks.stream().mapToDouble(Clerk::getHourlyRate).average().orElse(0);
            long morning = ctx.clerks.stream().filter(c -> c.getShiftName().startsWith("Morning")).count();
            long evening = ctx.clerks.stream().filter(c -> c.getShiftName().startsWith("Evening")).count();
            kpis.getChildren().setAll(
                    UiTheme.kpiCard("Total Staff", String.valueOf(ctx.clerks.size()), "Active cinema employees"),
                    UiTheme.kpiCard("Avg Hourly Rate", UiTheme.money(avgRate) + "/hr", "Across all roles"),
                    UiTheme.kpiCard("Morning / Evening", morning + " / " + evening, "Primary shift distribution"),
                    UiTheme.kpiCard("Active Session", ctx.activeClerk == null ? "-" : ctx.activeClerk.getClerkName(),
                            ctx.activeClerk == null ? "" : ctx.activeClerk.getRole())
            );
        };
        refreshKpis.run();

        TableView<Clerk> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                UiTheme.col("ID", "clerkId", 50),
                UiTheme.col("Employee Name", "clerkName", 170),
                UiTheme.col("Role", "role", 110),
                UiTheme.moneyCol("Hourly Rate", "hourlyRate", 95),
                UiTheme.col("Gender", "clerkGender", 75),
                UiTheme.col("Age", "age", 55),
                UiTheme.col("Primary Shift", "shiftName", 130),
                UiTheme.col("Address", "clerkAddress", 180)
        );
        table.setItems(FXCollections.observableArrayList(ctx.clerks));

        TextField tfSearch = UiTheme.field("Search employee, role, address...", 220);
        tfSearch.setOnKeyReleased(e -> {
            String q = tfSearch.getText().trim().toLowerCase();
            List<Clerk> out = q.isEmpty() ? ctx.clerks : ctx.clerks.stream()
                    .filter(c -> c.getClerkName().toLowerCase().contains(q)
                            || (c.getRole() != null && c.getRole().toLowerCase().contains(q))
                            || c.getClerkAddress().toLowerCase().contains(q))
                    .collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(out));
        });

        TextField tfName = UiTheme.field("Full Name *", 155);
        ComboBox<String> cbRole = UiTheme.combo(125);
        cbRole.setItems(FXCollections.observableArrayList("Manager", "Supervisor", "Box Office", "Concession", "Usher"));
        cbRole.setValue("Box Office");

        TextField tfRate = UiTheme.field("Rate $/hr", 80);
        tfRate.setText("9.00");

        ComboBox<String> cbGender = UiTheme.combo(95);
        cbGender.setItems(FXCollections.observableArrayList("male", "female"));
        cbGender.setValue("male");

        DatePicker dpBirth = new DatePicker(LocalDate.of(1999, 6, 1));
        dpBirth.setPrefWidth(130);
        UiTheme.styleInput(dpBirth);

        TextField tfShift = UiTheme.field("Shift 08:00", 85);
        tfShift.setText("08:00");
        TextField tfAddr = UiTheme.field("City - Address", 155);

        cbRole.setOnAction(e -> {
            String r = cbRole.getValue();
            if ("Manager".equals(r)) tfRate.setText("14.00");
            else if ("Supervisor".equals(r)) tfRate.setText("11.50");
            else if ("Box Office".equals(r)) tfRate.setText("9.00");
            else if ("Concession".equals(r)) tfRate.setText("8.50");
            else tfRate.setText("8.00");
        });

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel == null) return;
            tfName.setText(sel.getClerkName());
            cbRole.setValue(sel.getRole());
            tfRate.setText(String.valueOf(sel.getHourlyRate()));
            cbGender.setValue(sel.getClerkGender());
            if (sel.getClerkBirthDate() != null) dpBirth.setValue(sel.getClerkBirthDate());
            if (sel.getShift() != null) tfShift.setText(sel.getShift().withSecond(0).toString());
            tfAddr.setText(sel.getClerkAddress());
        });

        Button btnAdd = new Button("Add Staff");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            if (tfName.getText().trim().isEmpty()) { ctx.toastError("Employee name is required."); return; }
            try {
                double rate = Double.parseDouble(tfRate.getText().trim());
                LocalTime sh = LocalTime.parse(tfShift.getText().trim());
                Clerk ck = new Clerk(0, tfName.getText().trim(), cbGender.getValue(), tfAddr.getText().trim(),
                        dpBirth.getValue(), sh, cbRole.getValue(), rate);
                ctx.runBg(() -> {
                    try {
                        ctx.clerkDAO.insert(ck, ctx.hasClerkHrCols);
                        ctx.clerks = ctx.clerkDAO.getAll(ctx.hasClerkHrCols);
                        Platform.runLater(() -> {
                            table.setItems(FXCollections.observableArrayList(ctx.clerks));
                            tbEmp.setText("1. Employees & Roles (" + ctx.clerks.size() + ")");
                            refreshKpis.run();
                        });
                        ctx.toast("Added employee: " + ck.getClerkName());
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } catch (Exception ex) {
                ctx.toastError("Check hourly rate and HH:MM shift time (e.g. 08:00).");
            }
        });

        Button btnUpdate = new Button("Update");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Clerk sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select an employee row first."); return; }
            try {
                sel.setClerkName(tfName.getText().trim());
                sel.setRole(cbRole.getValue());
                sel.setHourlyRate(Double.parseDouble(tfRate.getText().trim()));
                sel.setClerkGender(cbGender.getValue());
                sel.setClerkBirthDate(dpBirth.getValue());
                sel.setShift(LocalTime.parse(tfShift.getText().trim()));
                sel.setClerkAddress(tfAddr.getText().trim());
                ctx.runBg(() -> {
                    try {
                        ctx.clerkDAO.update(sel, ctx.hasClerkHrCols);
                        if (ctx.hasClerkHrCols) ctx.clerks = ctx.clerkDAO.getAll(true);
                        Platform.runLater(() -> { table.refresh(); refreshKpis.run(); });
                        ctx.toast("Employee updated!");
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } catch (Exception ex) {
                ctx.toastError("Check rate and HH:MM time.");
            }
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Clerk sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (ctx.activeClerk != null && ctx.activeClerk.getClerkId() == sel.getClerkId()) {
                ctx.toastError("Cannot delete the currently logged-in employee.");
                return;
            }
            if (!AppContext.confirm("Delete Employee", "Remove '" + sel.getClerkName() + "'?")) return;
            ctx.runBg(() -> {
                try {
                    ctx.clerkDAO.delete(sel.getClerkId());
                    ctx.clerks = ctx.clerkDAO.getAll(ctx.hasClerkHrCols);
                    Platform.runLater(() -> {
                        table.setItems(FXCollections.observableArrayList(ctx.clerks));
                        tbEmp.setText("1. Employees & Roles (" + ctx.clerks.size() + ")");
                        refreshKpis.run();
                    });
                    ctx.toast("Employee removed.");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        HBox form1 = new HBox(8, tfName, cbRole, tfRate, cbGender, dpBirth, tfShift, tfAddr);
        HBox form2 = new HBox(8, tfSearch, new Region(), btnAdd, btnUpdate, btnDel);
        HBox.setHgrow(form2.getChildren().get(1), Priority.ALWAYS);
        form2.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(kpis, UiTheme.card(form1, form2), table);
        return box;
    }

    // Tab 2: Work Shifts & Attendance
    private static Node buildShiftsTab(AppContext ctx) {
        VBox box = new VBox(10);

        TableView<WorkShift> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                UiTheme.col("ID", "shiftId", 50),
                UiTheme.col("Employee", "clerkName", 170),
                UiTheme.col("Day", "day", 65),
                UiTheme.col("Work Date", "workDate", 110),
                UiTheme.col("Start", "startTime", 85),
                UiTheme.col("End", "endTime", 85),
                UiTheme.col("Duration (h)", "hours", 90),
                UiTheme.col("Attendance Status", "status", 120)
        );

        ComboBox<String> cbStatusFilter = UiTheme.combo(135);
        cbStatusFilter.setItems(FXCollections.observableArrayList("All Status", "Scheduled", "Done", "Absent", "Leave"));
        cbStatusFilter.setValue("All Status");

        Label lblSummary = UiTheme.badge("0 shifts", UiTheme.GOLD_SOFT, "#5C4018");

        Runnable refreshTable = () -> {
            String st = cbStatusFilter.getValue();
            List<WorkShift> src = ctx.hasShiftTable ? ctx.shifts : ctx.localShifts;
            List<WorkShift> out = src.stream()
                    .filter(w -> "All Status".equals(st) || w.getStatus().equalsIgnoreCase(st))
                    .collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(out));
            double doneHrs = out.stream().filter(w -> "Done".equalsIgnoreCase(w.getStatus())).mapToDouble(WorkShift::getHours).sum();
            lblSummary.setText("Shown: " + out.size() + " shifts  |  Completed Hours: " + String.format(Locale.US, "%.1f h", doneHrs));
        };
        cbStatusFilter.setOnAction(e -> refreshTable.run());
        refreshTable.run();

        // Add shift controls
        ComboBox<Clerk> cbClerk = UiTheme.combo(165);
        cbClerk.setItems(FXCollections.observableArrayList(ctx.clerks));
        if (!ctx.clerks.isEmpty()) cbClerk.setValue(ctx.clerks.get(0));

        DatePicker dpDay = new DatePicker(LocalDate.now());
        dpDay.setPrefWidth(130);
        UiTheme.styleInput(dpDay);

        ComboBox<String> cbPreset = UiTheme.combo(155);
        cbPreset.setItems(FXCollections.observableArrayList(
                "Morning (08:00-16:00)", "Evening (16:00-00:00)", "Night (00:00-08:00)"));
        cbPreset.setValue("Morning (08:00-16:00)");

        TextField tfSt = UiTheme.field("08:00", 75); tfSt.setText("08:00");
        TextField tfEn = UiTheme.field("16:00", 75); tfEn.setText("16:00");

        cbPreset.setOnAction(e -> {
            String p = cbPreset.getValue();
            if (p.startsWith("Morning")) { tfSt.setText("08:00"); tfEn.setText("16:00"); }
            else if (p.startsWith("Evening")) { tfSt.setText("16:00"); tfEn.setText("00:00"); }
            else { tfSt.setText("00:00"); tfEn.setText("08:00"); }
        });

        Button btnAdd = new Button("+ Add Shift");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            Clerk ck = cbClerk.getValue();
            if (ck == null || dpDay.getValue() == null) return;
            try {
                LocalTime s = LocalTime.parse(tfSt.getText().trim());
                LocalTime en = LocalTime.parse(tfEn.getText().trim());
                if (ctx.hasShiftTable) {
                    ctx.runBg(() -> {
                        try {
                            ctx.hrDAO.addShift(ck.getClerkId(), dpDay.getValue(), s, en);
                            ctx.shifts = ctx.hrDAO.getShifts();
                            Platform.runLater(refreshTable);
                            ctx.toast("Shift scheduled for " + ck.getClerkName());
                        } catch (Exception ex) {
                            ctx.toastError(AppContext.friendlyError(ex));
                        }
                    });
                } else {
                    long id = ctx.localShifts.size() + 1L;
                    ctx.localShifts.add(0, new WorkShift(id, ck.getClerkId(), ck.getClerkName(), dpDay.getValue(), s, en, "Scheduled"));
                    refreshTable.run();
                    ctx.toast("Shift scheduled!");
                }
            } catch (Exception ex) {
                ctx.toastError("Enter valid HH:MM times.");
            }
        });

        Button btnPlanWeek = new Button("Auto-Plan Next 7 Days");
        UiTheme.styleSecondary(btnPlanWeek);
        btnPlanWeek.setOnAction(e -> {
            if (ctx.hasShiftTable) {
                ctx.runBg(() -> {
                    try {
                        int added = ctx.hrDAO.planWeek(ctx.clerks, LocalDate.now());
                        ctx.shifts = ctx.hrDAO.getShifts();
                        Platform.runLater(refreshTable);
                        ctx.toast("Auto-planned " + added + " shifts for next 7 days!");
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } else {
                long id = ctx.localShifts.size() + 100L;
                int added = 0;
                for (int d = 0; d < 7; d++) {
                    LocalDate day = LocalDate.now().plusDays(d);
                    for (Clerk k : ctx.clerks) {
                        boolean exists = ctx.localShifts.stream().anyMatch(w -> w.getClerkId() == k.getClerkId() && day.equals(w.getWorkDate()));
                        if (exists) continue;
                        LocalTime s = k.getShift() == null ? LocalTime.of(8, 0) : k.getShift().withSecond(0);
                        ctx.localShifts.add(new WorkShift(id++, k.getClerkId(), k.getClerkName(), day, s, s.plusHours(8), "Scheduled"));
                        added++;
                    }
                }
                refreshTable.run();
                ctx.toast("Auto-planned " + added + " shifts!");
            }
        });

        java.util.function.Consumer<String> updateStatus = newSt -> {
            WorkShift sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a shift row first."); return; }
            if (ctx.hasShiftTable) {
                ctx.runBg(() -> {
                    try {
                        ctx.hrDAO.setStatus(sel.getShiftId(), newSt);
                        ctx.shifts = ctx.hrDAO.getShifts();
                        Platform.runLater(refreshTable);
                        ctx.toast("Marked shift as " + newSt);
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } else {
                int idx = ctx.localShifts.indexOf(sel);
                if (idx >= 0) {
                    ctx.localShifts.set(idx, new WorkShift(sel.getShiftId(), sel.getClerkId(), sel.getClerkName(),
                            sel.getWorkDate(), sel.getStartTime(), sel.getEndTime(), newSt));
                    refreshTable.run();
                    ctx.toast("Marked shift as " + newSt);
                }
            }
        };

        Button btnDone = new Button("Mark Done");
        UiTheme.styleSuccess(btnDone);
        btnDone.setOnAction(e -> updateStatus.accept("Done"));

        Button btnAbsent = new Button("Mark Absent");
        UiTheme.styleLight(btnAbsent);
        btnAbsent.setOnAction(e -> updateStatus.accept("Absent"));

        Button btnLeave = new Button("On Leave");
        UiTheme.styleLight(btnLeave);
        btnLeave.setOnAction(e -> updateStatus.accept("Leave"));

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            WorkShift sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (ctx.hasShiftTable) {
                ctx.runBg(() -> {
                    try {
                        ctx.hrDAO.deleteShift(sel.getShiftId());
                        ctx.shifts = ctx.hrDAO.getShifts();
                        Platform.runLater(refreshTable);
                        ctx.toast("Shift deleted.");
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } else {
                ctx.localShifts.remove(sel);
                refreshTable.run();
                ctx.toast("Shift deleted.");
            }
        });

        HBox row1 = new HBox(8, cbClerk, dpDay, cbPreset, tfSt, tfEn, btnAdd, btnPlanWeek);
        row1.setAlignment(Pos.CENTER_LEFT);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row2 = new HBox(8, cbStatusFilter, lblSummary, sp, btnDone, btnAbsent, btnLeave, btnDel);
        row2.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(UiTheme.card(row1, row2), table);
        return box;
    }

    // Tab 3: Monthly Payroll, Bonuses, Deductions & Payslip PDF
    private static Node buildPayrollTab(AppContext ctx) {
        VBox box = new VBox(10);

        ComboBox<String> cbMonth = UiTheme.combo(125);
        YearMonth now = YearMonth.now();
        cbMonth.setItems(FXCollections.observableArrayList(
                now.toString(), now.minusMonths(1).toString(), now.minusMonths(2).toString()));
        cbMonth.setValue(now.toString());

        HBox kpis = new HBox(12);
        TableView<PayrollRow> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                UiTheme.col("ID", "clerkId", 45),
                UiTheme.col("Employee", "clerkName", 155),
                UiTheme.col("Role", "role", 100),
                UiTheme.moneyCol("Rate/hr", "rate", 75),
                UiTheme.col("Hours", "hours", 70),
                UiTheme.moneyCol("Base Pay", "base", 90),
                UiTheme.moneyCol("Bonus (+)", "bonus", 85),
                UiTheme.moneyCol("Deduct (-)", "deduction", 85),
                UiTheme.moneyCol("Net Salary", "net", 95),
                UiTheme.col("Payment Status", "status", 115)
        );

        final List<PayrollRow> currentRows = new ArrayList<>();

        Runnable updateKpis = () -> {
            double totHrs = currentRows.stream().mapToDouble(PayrollRow::getHours).sum();
            double totNet = currentRows.stream().mapToDouble(PayrollRow::getNet).sum();
            double paidSum = currentRows.stream().filter(r -> r.getPaidOn() != null).mapToDouble(PayrollRow::getNet).sum();
            double boxRev = ctx.bookings.stream().filter(BookingRow::isActive).mapToDouble(BookingRow::getTotalPrice).sum();
            kpis.getChildren().setAll(
                    UiTheme.kpiCard("Monthly Hours", String.format(Locale.US, "%.1f h", totHrs), "Completed work hours"),
                    UiTheme.kpiCard("Total Net Payroll", UiTheme.money(totNet), currentRows.size() + " staff members"),
                    UiTheme.kpiCard("Paid / Pending", UiTheme.money(paidSum) + " / " + UiTheme.money(totNet - paidSum), "Disbursement status"),
                    UiTheme.kpiCard("Sales vs Payroll", UiTheme.money(boxRev - totNet), "Box office net margin")
            );
        };

        Runnable loadMonth = () -> {
            String m = cbMonth.getValue();
            ctx.runBg(() -> {
                try {
                    List<PayrollRow> rows = ctx.loadPayrollRowsSync(m);
                    Platform.runLater(() -> {
                        currentRows.clear();
                        currentRows.addAll(rows);
                        table.setItems(FXCollections.observableArrayList(currentRows));
                        updateKpis.run();
                    });
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        };
        cbMonth.setOnAction(e -> loadMonth.run());
        loadMonth.run();

        TextField tfBonus = UiTheme.field("Bonus ($)", 95);
        tfBonus.setText("0");
        TextField tfDed = UiTheme.field("Deduction ($)", 105);
        tfDed.setText("0");

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel == null) return;
            tfBonus.setText(String.valueOf(sel.getBonus()));
            tfDed.setText(String.valueOf(sel.getDeduction()));
        });

        java.util.function.Consumer<PayrollRow> persistRow = row -> {
            String m = cbMonth.getValue();
            if (ctx.hasPayrollTable) {
                ctx.runBg(() -> {
                    try {
                        ctx.hrDAO.savePayroll(row, m);
                        Platform.runLater(() -> { table.refresh(); updateKpis.run(); });
                    } catch (Exception ex) {
                        ctx.toastError(AppContext.friendlyError(ex));
                    }
                });
            } else {
                ctx.localPayroll.put(row.getClerkId() + ":" + m, row);
                table.refresh();
                updateKpis.run();
            }
        };

        Button btnSaveAdj = new Button("Apply Bonus/Deduct");
        UiTheme.stylePrimary(btnSaveAdj);
        btnSaveAdj.setOnAction(e -> {
            PayrollRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select an employee row first."); return; }
            try {
                double b = Math.max(0, Double.parseDouble(tfBonus.getText().trim()));
                double d = Math.max(0, Double.parseDouble(tfDed.getText().trim()));
                sel.setBonus(b);
                sel.setDeduction(d);
                persistRow.accept(sel);
                ctx.toast("Updated salary for " + sel.getClerkName());
            } catch (Exception ex) {
                ctx.toastError("Enter valid numbers for bonus and deduction.");
            }
        });

        Button btnPayOne = new Button("Mark Paid");
        UiTheme.styleSuccess(btnPayOne);
        btnPayOne.setOnAction(e -> {
            PayrollRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select an employee row first."); return; }
            sel.setPaidOn(LocalDate.now());
            persistRow.accept(sel);
            ctx.toast("Marked " + sel.getClerkName() + " as Paid!");
        });

        Button btnPayAll = new Button("Pay All Pending");
        UiTheme.styleSecondary(btnPayAll);
        btnPayAll.setOnAction(e -> {
            for (PayrollRow r : currentRows) {
                if (r.getPaidOn() == null) {
                    r.setPaidOn(LocalDate.now());
                    persistRow.accept(r);
                }
            }
            ctx.toast("All staff salaries marked Paid for " + cbMonth.getValue());
        });

        Button btnPayslip = new Button("Print Payslip PDF");
        UiTheme.styleLight(btnPayslip);
        btnPayslip.setOnAction(e -> {
            PayrollRow sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select an employee row to print payslip."); return; }
            String m = cbMonth.getValue();
            ctx.runBg(() -> {
                try { ReportManager.openPayslip(m, sel); }
                catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
            });
        });

        Button btnSheetPdf = new Button("Monthly Sheet PDF");
        UiTheme.styleLight(btnSheetPdf);
        btnSheetPdf.setOnAction(e -> {
            String m = cbMonth.getValue();
            List<PayrollRow> copy = new ArrayList<>(currentRows);
            ctx.runBg(() -> {
                try { ReportManager.openPayrollSheet(m, copy); }
                catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
            });
        });

        Button btnCsv = new Button("Export CSV");
        UiTheme.styleLight(btnCsv);
        btnCsv.setOnAction(e -> {
            List<String> lines = currentRows.stream()
                    .map(r -> r.getClerkId() + ",\"" + r.getClerkName() + "\"," + r.getRole() + ","
                            + r.getRate() + "," + r.getHours() + "," + r.getBonus() + "," + r.getDeduction() + "," + r.getNet() + "," + r.getStatus())
                    .collect(Collectors.toList());
            ctx.exportCsv("payroll_" + cbMonth.getValue() + ".csv",
                    "ClerkID,Employee,Role,Rate,Hours,Bonus,Deduction,NetSalary,Status", lines);
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox bar = new HBox(8, UiTheme.muted("Month:"), cbMonth, tfBonus, tfDed, btnSaveAdj, btnPayOne, btnPayAll, sp, btnPayslip, btnSheetPdf, btnCsv);
        bar.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(kpis, UiTheme.card(bar), table);
        return box;
    }
}
