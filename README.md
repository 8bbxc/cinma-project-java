# YCinema Management System

A desktop **JavaFX** Cinema Management System connected to **PostgreSQL (Supabase)** with **JasperReports** PDF export and printing. Built for **NetBeans / Maven** as a Third-Year Database Systems project (2026/2027).

## Team Members
| Name | Student ID | Section | Work % |
|---|---|---|---|
| Yazan Mohammad Jaafar Saadeh | 12427772 | 10-11 (Sun/Tue/Thu) | 34% |
| Yaman Khalil Ibrahim Azem | 12429271 | 10-11 (Sun/Tue/Thu) | 33% |
| Baraa Mujeeb Fathi Abbas | 12428054 | 8 (Sun/Tue/Thu) | 33% |

## Features
- Warm, comfortable cinema UI built with JavaFX CSS (`src/main/resources/css/style.css`)
- Dashboard with live KPI counts (Movies, Customers, Bookings, Revenue)
- CRUD management for **Movies**, **Customers**, and **Snacks**
- **Bookings** table view linked to Supabase PostgreSQL
- **JasperReports** PDF viewer and export (`bookings_report.jrxml`)
- Environment-based database config via `.env` (excluded from Git)

## Setup & Run (NetBeans)
1. Copy `.env.example` to `.env` and fill in your Supabase PostgreSQL credentials.
2. Open the folder in **NetBeans** as a Maven project.
3. Click **Run** (or run `mvn javafx:run` from terminal).

## Project Structure
- `src/main/java/com/ycinma/` — JavaFX app, DB connection, models, DAOs, JasperReports manager
- `src/main/resources/` — CSS theme, logo/banner images, `.jrxml` report templates
- `sql/cinema_ddl_dml.sql` — Complete SQL DDL & DML statements
- `docs/` — Draw.io EER & Referential Integrity schema diagrams
- `YCinema_Project_Report.docx` — Complete project report (Word format)
