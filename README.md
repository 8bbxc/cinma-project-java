# YCinema Management System

A clean, fast desktop **Java + JavaFX** Cinema Management System connected to **PostgreSQL (Supabase)** with **JasperReports** PDF export & printing. Built for **Apache NetBeans 25 / Maven**.

## Key Features
- **Pure Java + JavaFX** warm cinema theme (`UiTheme.java` — no external CSS files)
- **Fast Performance**: shared JDBC connection, single background executor, in-memory cache, and compiled JasperReports cache
- **Dashboard**: KPI summary cards, Quick Actions, `BarChart` (Movies by Category), `PieChart` (Snacks by Category), and Recent Bookings
- **Movies**: Full CRUD (Add / Update / Delete / Search) + `Details` dialog for all 12 database attributes (`age_rate`, `script_author`, `production_company`, `description`)
- **Screenings**: Movie & Hall dropdowns, auto-calculated end time, **hall time-overlap conflict check**, Add / Update / Delete
- **Bookings & Seats**: Multi-seat interactive seat map (`A1..D8`), auto-ensured seat records, **multi-snack cart**, Student 10% discount, **age-rating warning**, double-click guard, **Active / Cancelled status**, `Cancel Ticket` (frees seat), `Print Ticket`, and `Print Invoice`
- **Customers, Clerks & Snacks**: Full CRUD with search, shift period classification (`Morning / Evening / Night`), and monthly salary display
- **Reports (PDF)**: 7 JasperReports templates (`ticket_receipt`, `booking_invoice`, `bookings_report`, `movie_revenue_report`, `schedule_report`, `movies_report`, `snacks_report`) with Preview & Save PDF (`FileChooser`)

## Setup & Run (NetBeans)
1. Copy `.env.example` to `.env` and enter your Supabase PostgreSQL Session Pooler credentials.
2. Open the project folder in **NetBeans** and click **Run** (or run `mvn javafx:run`).

## Submission Contents
- `src/` + `pom.xml` + `nbactions.xml` — NetBeans / Maven project
- `sql/cinema_ddl_dml.sql` — Complete SQL DDL & DML statements
- `docs/` — Draw.io EER & Referential Integrity diagrams
- `YCinema_Project_Report_Updated.docx` — Word project report (submit separately in Moodle Report section)
