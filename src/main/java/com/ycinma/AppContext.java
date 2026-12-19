package com.ycinma;

import com.ycinma.dao.*;
import com.ycinma.db.DBConnection;
import com.ycinma.model.*;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

// Central session, DAOs, in-memory cache, and async runner
public class AppContext {

    public final Stage stage;
    public final MovieDAO movieDAO = new MovieDAO();
    public final CustomerDAO customerDAO = new CustomerDAO();
    public final SnackDAO snackDAO = new SnackDAO();
    public final ScreeningDAO screeningDAO = new ScreeningDAO();
    public final SeatDAO seatDAO = new SeatDAO();
    public final BookingDAO bookingDAO = new BookingDAO();
    public final ClerkDAO clerkDAO = new ClerkDAO();
    public final HrDAO hrDAO = new HrDAO();

    // Sequential background worker prevents concurrent use of shared JDBC connection
    private final ExecutorService dbExec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ycinema-db");
        t.setDaemon(true);
        return t;
    });

    public volatile boolean connected = false;
    public volatile boolean hasClerkHrCols = false;
    public volatile boolean hasBookingClerkCol = false;
    public volatile boolean hasShiftTable = false;
    public volatile boolean hasPayrollTable = false;

    public volatile List<Movie> movies = new ArrayList<>();
    public volatile List<Screening> screenings = new ArrayList<>();
    public volatile List<Customer> customers = new ArrayList<>();
    public volatile List<Clerk> clerks = new ArrayList<>();
    public volatile List<Snack> snacks = new ArrayList<>();
    public volatile List<BookingRow> bookings = new ArrayList<>();
    public volatile List<Long> halls = new ArrayList<>();
    public volatile Map<Long, List<Seat>> seatsByHall = new HashMap<>();
    public volatile List<WorkShift> shifts = new ArrayList<>();

    // Local fallback memory for shifts & payroll when sql/upgrade_v3.sql hasn't been executed yet
    public final List<WorkShift> localShifts = new ArrayList<>();
    public final Map<String, PayrollRow> localPayroll = new HashMap<>();

    // Active logged-in staff session
    public Clerk activeClerk;
    public LocalTime shiftStartedAt = LocalTime.now();

    // Cross-page navigation targets
    public Screening targetScreening;
    public Customer targetCustomer;
    public Movie targetMovie;

    public BiConsumer<String, Boolean> toastHandler;
    public Consumer<String> navHandler;
    public Runnable statusUpdater;

    public AppContext(Stage stage) {
        this.stage = stage;
    }

    public void runBg(Runnable task) {
        dbExec.submit(task);
    }

    public void shutdown() {
        dbExec.shutdownNow();
    }

    public void toast(String msg) {
        toast(msg, false);
    }

    public void toastError(String msg) {
        toast(msg, true);
    }

    private void toast(String msg, boolean err) {
        if (toastHandler != null) {
            Platform.runLater(() -> toastHandler.accept(msg, err));
        }
    }

    public void navigate(String pageKey) {
        if (navHandler != null) {
            Platform.runLater(() -> navHandler.accept(pageKey));
        }
    }

    public void openBoxOfficeFor(Screening sc) {
        this.targetScreening = sc;
        navigate("boxoffice");
    }

    public void openBoxOfficeForCustomer(Customer cu) {
        this.targetCustomer = cu;
        navigate("boxoffice");
    }

    public void openScreeningsFor(Movie mv) {
        this.targetMovie = mv;
        navigate("screenings");
    }

    public boolean isManager() {
        if (activeClerk == null) return true;
        String r = activeClerk.getRole();
        return r == null || r.equalsIgnoreCase("Manager") || r.equalsIgnoreCase("Supervisor");
    }

    public Long activeClerkIdForBooking() {
        if (!hasBookingClerkCol || activeClerk == null || activeClerk.getClerkId() <= 0) return null;
        return activeClerk.getClerkId();
    }

    // Load all tables in one sequential background pass
    public void reloadAll(Runnable onDoneFx) {
        runBg(() -> {
            boolean ok = DBConnection.testConnection();
            connected = ok;
            if (ok) {
                hasClerkHrCols = DBConnection.hasColumn("clerk", "hourly_rate") && DBConnection.hasColumn("clerk", "clerk_role");
                hasBookingClerkCol = DBConnection.hasColumn("booking", "clerk_id");
                hasShiftTable = DBConnection.hasTable("work_shift");
                hasPayrollTable = DBConnection.hasTable("payroll");
                try { movies = movieDAO.getAll(); } catch (Exception ignored) {}
                try { halls = screeningDAO.getHallIds(); } catch (Exception ignored) {}
                try { screenings = screeningDAO.getAll(); } catch (Exception ignored) {}
                try { customers = customerDAO.getAll(); } catch (Exception ignored) {}
                try { clerks = clerkDAO.getAll(hasClerkHrCols); } catch (Exception ignored) {}
                try { snacks = snackDAO.getAll(); } catch (Exception ignored) {}
                try { seatsByHall = seatDAO.getAllByHall(); } catch (Exception ignored) {}
                try { bookings = bookingDAO.getRows(hasBookingClerkCol); } catch (Exception ignored) {}
                if (hasShiftTable) {
                    try { shifts = hrDAO.getShifts(); } catch (Exception ignored) {}
                } else {
                    ensureLocalShiftsSeeded();
                    shifts = new ArrayList<>(localShifts);
                }
                if (activeClerk == null && !clerks.isEmpty()) {
                    activeClerk = clerks.get(0);
                }
            }
            Platform.runLater(() -> {
                if (statusUpdater != null) statusUpdater.run();
                if (onDoneFx != null) onDoneFx.run();
            });
        });
    }

    private void ensureLocalShiftsSeeded() {
        if (!localShifts.isEmpty() || clerks.isEmpty()) return;
        long id = 1;
        LocalDate today = LocalDate.now();
        for (int d = -2; d <= 2; d++) {
            LocalDate day = today.plusDays(d);
            String st = d < 0 ? "Done" : (d == 0 ? "Done" : "Scheduled");
            for (Clerk k : clerks) {
                LocalTime s = k.getShift() == null ? LocalTime.of(8, 0) : k.getShift().withSecond(0);
                localShifts.add(new WorkShift(id++, k.getClerkId(), k.getClerkName(), day, s, s.plusHours(8), st));
            }
        }
    }

    // Compute payroll rows (cloud DB if available, otherwise derived from shifts + clerks)
    public List<PayrollRow> loadPayrollRowsSync(String month) throws Exception {
        if (hasPayrollTable && hasShiftTable && hasClerkHrCols) {
            return hrDAO.getPayroll(month);
        }
        YearMonth ym = YearMonth.parse(month);
        List<WorkShift> src = hasShiftTable ? shifts : localShifts;
        List<PayrollRow> out = new ArrayList<>();
        for (Clerk k : clerks) {
            String key = k.getClerkId() + ":" + month;
            double hrs = src.stream()
                    .filter(w -> w.getClerkId() == k.getClerkId()
                            && "Done".equalsIgnoreCase(w.getStatus())
                            && w.getWorkDate() != null
                            && YearMonth.from(w.getWorkDate()).equals(ym))
                    .mapToDouble(WorkShift::getHours)
                    .sum();
            if (hrs == 0) hrs = 160; // standard monthly hours fallback when no shifts logged for that month
            PayrollRow saved = localPayroll.get(key);
            double bonus = saved != null ? saved.getBonus() : 0;
            double ded = saved != null ? saved.getDeduction() : 0;
            LocalDate paid = saved != null ? saved.getPaidOn() : null;
            out.add(new PayrollRow(k.getClerkId(), k.getClerkName(), k.getRole(), k.getHourlyRate(), hrs, bonus, ded, paid));
        }
        return out;
    }

    public static String friendlyError(Exception ex) {
        String m = ex.getMessage();
        if (m == null) return "Unexpected error occurred.";
        if (m.contains("foreign key")) return "Cannot complete operation because this record is linked to other cinema data.";
        if (m.contains("duplicate key")) return "A record with this key already exists.";
        return m.length() > 160 ? m.substring(0, 160) + "..." : m;
    }

    public static boolean confirm(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(title);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    public void exportCsv(String defaultName, String header, List<String> rows) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export CSV");
        fc.setInitialFileName(defaultName);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File f = fc.showSaveDialog(stage);
        if (f == null) return;
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println(header);
            for (String r : rows) pw.println(r);
            toast("Exported " + f.getName());
        } catch (Exception ex) {
            toastError("CSV export failed: " + ex.getMessage());
        }
    }
}
