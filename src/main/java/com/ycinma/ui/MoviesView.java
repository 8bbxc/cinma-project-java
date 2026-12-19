package com.ycinma.ui;

import com.ycinma.AppContext;
import com.ycinma.model.Movie;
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

// Master-detail Movie catalog (all 12 movie attributes)
public class MoviesView {

    public static Node build(AppContext ctx) {
        VBox root = new VBox(12);
        root.setPadding(new Insets(16));

        // Top KPI summary strip
        HBox kpis = new HBox(12);
        Runnable refreshKpis = () -> {
            double avg = ctx.movies.stream().mapToDouble(Movie::getAverageRating).average().orElse(0);
            Movie best = ctx.movies.stream().max(Comparator.comparingDouble(Movie::getAverageRating)).orElse(null);
            kpis.getChildren().setAll(
                    UiTheme.kpiCard("Catalog Movies", String.valueOf(ctx.movies.size()), "Active titles in library"),
                    UiTheme.kpiCard("Average Rating", String.format(Locale.US, "%.2f / 10", avg), "IMDb / audience score"),
                    UiTheme.kpiCard("Top Rated Title", best == null ? "-" : best.getTitle(), best == null ? "" : "Rated " + best.getAverageRating()),
                    UiTheme.kpiCard("Scheduled Shows", String.valueOf(ctx.screenings.size()), "Across " + ctx.halls.size() + " cinema halls")
            );
        };
        refreshKpis.run();

        // Filter bar: Search + Category pills + Print PDF
        TextField tfSearch = UiTheme.field("Search title, director, writer, studio...", 240);
        ComboBox<String> cbCatFilter = UiTheme.combo(135);
        cbCatFilter.setItems(FXCollections.observableArrayList(
                "All Categories", "Sci-Fi", "Action", "Drama", "Animation", "Thriller", "Comedy", "Horror"));
        cbCatFilter.setValue("All Categories");

        Button btnPdf = new Button("Catalog PDF");
        UiTheme.styleLight(btnPdf);
        btnPdf.setOnAction(e -> ctx.runBg(() -> {
            try { ReportManager.openReport("/reports/movies_report.jrxml", "Movies Catalog"); }
            catch (Exception ex) { ctx.toastError(AppContext.friendlyError(ex)); }
        }));

        TableView<Movie> table = new TableView<>();
        UiTheme.styleTable(table);
        table.getColumns().addAll(
                UiTheme.col("ID", "movieId", 45),
                UiTheme.col("Title", "title", 185),
                UiTheme.col("Category", "category", 90),
                UiTheme.col("Director", "director", 130),
                UiTheme.col("Duration", "durationText", 75),
                UiTheme.col("Age", "ageBadge", 55),
                UiTheme.col("Year", "releaseYear", 60),
                UiTheme.col("Rating", "averageRating", 60)
        );

        Runnable applyFilter = () -> {
            String q = tfSearch.getText() == null ? "" : tfSearch.getText().trim().toLowerCase();
            String cat = cbCatFilter.getValue();
            List<Movie> out = ctx.movies.stream().filter(m -> {
                if (cat != null && !"All Categories".equals(cat)
                        && (m.getCategory() == null || !m.getCategory().equalsIgnoreCase(cat))) return false;
                if (q.isEmpty()) return true;
                return (m.getTitle() != null && m.getTitle().toLowerCase().contains(q))
                        || (m.getDirector() != null && m.getDirector().toLowerCase().contains(q))
                        || (m.getScriptAuthor() != null && m.getScriptAuthor().toLowerCase().contains(q))
                        || (m.getProductionCompany() != null && m.getProductionCompany().toLowerCase().contains(q));
            }).collect(Collectors.toList());
            table.setItems(FXCollections.observableArrayList(out));
        };
        tfSearch.setOnKeyReleased(e -> applyFilter.run());
        cbCatFilter.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        // Right Master-Detail Editor Card (all 11 fields)
        Label posterInitials = new Label("YC");
        posterInitials.setPrefSize(66, 86);
        posterInitials.setAlignment(Pos.CENTER);
        posterInitials.setStyle("-fx-background-color: " + UiTheme.BURGUNDY + "; -fx-text-fill: " + UiTheme.GOLD
                + "; -fx-font-size: 22px; -fx-font-weight: bold; -fx-background-radius: 8;");

        Label lblSelectedStats = UiTheme.muted("Select a movie to inspect or edit");

        TextField tfTitle = UiTheme.field("Movie Title *", 210);
        ComboBox<String> cbCat = UiTheme.combo(145);
        cbCat.setEditable(true);
        cbCat.setItems(FXCollections.observableArrayList("Sci-Fi", "Action", "Drama", "Animation", "Thriller", "Comedy", "Family"));
        cbCat.setValue("Action");

        TextField tfDir = UiTheme.field("Director *", 175);
        TextField tfWriter = UiTheme.field("Script Author *", 175);
        TextField tfStudio = UiTheme.field("Production Company *", 175);

        ComboBox<String> cbLang = UiTheme.combo(120);
        cbLang.setEditable(true);
        cbLang.setItems(FXCollections.observableArrayList("English", "Arabic", "Korean", "Japanese", "French"));
        cbLang.setValue("English");

        TextField tfDur = UiTheme.field("Duration (min)", 110);
        tfDur.setText("120");
        TextField tfAge = UiTheme.field("Age (0,13,17)", 100);
        tfAge.setText("13");
        TextField tfRate = UiTheme.field("Rating (0-10)", 100);
        tfRate.setText("8.0");
        TextField tfYear = UiTheme.field("Release Year", 100);
        tfYear.setText("2026");

        TextArea taDesc = new TextArea();
        taDesc.setPromptText("Movie synopsis / description...");
        taDesc.setPrefRowCount(3);
        taDesc.setWrapText(true);
        UiTheme.styleInput(taDesc);

        table.getSelectionModel().selectedItemProperty().addListener((o, ov, sel) -> {
            if (sel == null) return;
            tfTitle.setText(sel.getTitle());
            cbCat.setValue(sel.getCategory());
            tfDir.setText(sel.getDirector());
            tfWriter.setText(sel.getScriptAuthor());
            tfStudio.setText(sel.getProductionCompany());
            cbLang.setValue(sel.getLanguage());
            tfDur.setText(String.valueOf((int) sel.getDuration()));
            tfAge.setText(String.valueOf(sel.getAgeRate()));
            tfRate.setText(String.valueOf(sel.getAverageRating()));
            tfYear.setText(String.valueOf(sel.getReleaseYear()));
            taDesc.setText(sel.getDescription() == null ? "" : sel.getDescription());

            String init = sel.getTitle() != null && sel.getTitle().length() >= 2
                    ? sel.getTitle().substring(0, 2).toUpperCase() : "MV";
            posterInitials.setText(init);
            long shows = ctx.screenings.stream().filter(s -> s.getMovieId() == sel.getMovieId()).count();
            lblSelectedStats.setText(sel.getDurationText() + "  |  Rated " + sel.getAgeBadge() + "  |  " + shows + " scheduled shows");
        });

        java.util.function.Supplier<Movie> readForm = () -> {
            String title = tfTitle.getText().trim();
            String dir = tfDir.getText().trim();
            if (title.isEmpty() || dir.isEmpty()) {
                ctx.toastError("Title and Director are required.");
                return null;
            }
            try {
                String cat = cbCat.getEditor().getText().trim().isEmpty() ? cbCat.getValue() : cbCat.getEditor().getText().trim();
                String lang = cbLang.getEditor().getText().trim().isEmpty() ? cbLang.getValue() : cbLang.getEditor().getText().trim();
                String writer = tfWriter.getText().trim().isEmpty() ? dir : tfWriter.getText().trim();
                String studio = tfStudio.getText().trim().isEmpty() ? "Independent Studio" : tfStudio.getText().trim();
                double dur = Double.parseDouble(tfDur.getText().trim());
                long age = Long.parseLong(tfAge.getText().trim());
                double rate = Math.min(10.0, Math.max(0.0, Double.parseDouble(tfRate.getText().trim())));
                long yr = Long.parseLong(tfYear.getText().trim());
                return new Movie(0, cat, dir, title, taDesc.getText().trim(), writer, lang, dur, age, studio, rate, yr);
            } catch (Exception ex) {
                ctx.toastError("Duration, Age, Rating, and Year must be valid numbers.");
                return null;
            }
        };

        Button btnAdd = new Button("Add Movie");
        UiTheme.stylePrimary(btnAdd);
        btnAdd.setOnAction(e -> {
            Movie m = readForm.get();
            if (m == null) return;
            ctx.runBg(() -> {
                try {
                    ctx.movieDAO.insert(m);
                    ctx.movies = ctx.movieDAO.getAll();
                    Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                    ctx.toast("Added movie: " + m.getTitle());
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnUpdate = new Button("Save Changes");
        UiTheme.styleSecondary(btnUpdate);
        btnUpdate.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { ctx.toastError("Select a movie from the table to update."); return; }
            Movie m = readForm.get();
            if (m == null) return;
            m.setMovieId(sel.getMovieId());
            ctx.runBg(() -> {
                try {
                    ctx.movieDAO.update(m);
                    ctx.movies = ctx.movieDAO.getAll();
                    ctx.screenings = ctx.screeningDAO.getAll();
                    Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                    ctx.toast("Updated movie #" + m.getMovieId());
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        Button btnSchedule = new Button("+ Schedule Show");
        UiTheme.styleLight(btnSchedule);
        btnSchedule.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel == null && !ctx.movies.isEmpty()) sel = ctx.movies.get(0);
            ctx.openScreeningsFor(sel);
        });

        Button btnClear = new Button("Clear");
        UiTheme.styleLight(btnClear);
        btnClear.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            tfTitle.clear(); tfDir.clear(); tfWriter.clear(); tfStudio.clear(); taDesc.clear();
            lblSelectedStats.setText("Ready to add a new movie");
        });

        Button btnDel = new Button("Delete");
        UiTheme.styleDanger(btnDel);
        btnDel.setOnAction(e -> {
            Movie sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (!AppContext.confirm("Delete Movie", "Delete '" + sel.getTitle() + "'?")) return;
            ctx.runBg(() -> {
                try {
                    ctx.movieDAO.delete(sel.getMovieId());
                    ctx.movies = ctx.movieDAO.getAll();
                    Platform.runLater(() -> { applyFilter.run(); refreshKpis.run(); });
                    ctx.toast("Movie deleted.");
                } catch (Exception ex) {
                    ctx.toastError(AppContext.friendlyError(ex));
                }
            });
        });

        // Left & Right split
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox filterBar = new HBox(8, tfSearch, cbCatFilter, sp, btnSchedule, btnPdf);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        VBox leftPane = new VBox(10, UiTheme.card(filterBar), table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(leftPane, Priority.ALWAYS);

        GridPane formGrid = new GridPane();
        formGrid.setHgap(8);
        formGrid.setVgap(8);
        formGrid.add(UiTheme.muted("Title *"), 0, 0);      formGrid.add(tfTitle, 1, 0);
        formGrid.add(UiTheme.muted("Category"), 0, 1);     formGrid.add(cbCat, 1, 1);
        formGrid.add(UiTheme.muted("Director *"), 0, 2);   formGrid.add(tfDir, 1, 2);
        formGrid.add(UiTheme.muted("Writer"), 0, 3);       formGrid.add(tfWriter, 1, 3);
        formGrid.add(UiTheme.muted("Studio"), 0, 4);       formGrid.add(tfStudio, 1, 4);
        formGrid.add(UiTheme.muted("Language"), 0, 5);     formGrid.add(cbLang, 1, 5);
        formGrid.add(UiTheme.muted("Duration/Age"), 0, 6); formGrid.add(new HBox(6, tfDur, tfAge), 1, 6);
        formGrid.add(UiTheme.muted("Rating/Year"), 0, 7);  formGrid.add(new HBox(6, tfRate, tfYear), 1, 7);

        VBox editorCard = UiTheme.card(
                new HBox(12, posterInitials, new VBox(4, UiTheme.sectionTitle("Movie Details & Editor"), lblSelectedStats)),
                formGrid,
                UiTheme.muted("Synopsis"),
                taDesc,
                new HBox(6, btnAdd, btnUpdate, btnClear, btnDel)
        );
        editorCard.setPrefWidth(365);
        editorCard.setMinWidth(355);

        HBox mainRow = new HBox(12, leftPane, editorCard);
        VBox.setVgrow(mainRow, Priority.ALWAYS);

        root.getChildren().addAll(kpis, mainRow);
        return root;
    }
}
