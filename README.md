# YCinema Center Management System

A complete **Java + JavaFX** Cinema Center POS, Operations, HR Shifts & Payroll Management System connected to **PostgreSQL (Supabase)** with a **9-Report JasperReports** PDF & printing suite. Built for **Apache NetBeans 25 / Maven** (Third-Year Database Systems, 2026/2027).

## Core Modules
- **Executive Dashboard (`F1`)**: Period filters (`All Time`, `This Month`, `Today`), live KPIs, interactive Showtimes & Hall Occupancy bars with 1-click ticket selling, Top Concession rankings, `BarChart` (Revenue by Movie) and `PieChart` (Concession Revenue).
- **Box Office POS & Bookings (`F2`)**:
  - **POS Mode**: Walk-in Guest or Loyalty Customer picker, Age-rating verification, **Multi-Seat Interactive Theater Map** (`Standard`, `Premium +$2`, `VIP +$4`, `Best Pair` auto-finder, center aisle), **Quick Snack Tiles & Duo Combo Deal**, live cart (`+ / - / x`), Discounts (`Student 10%`, `VIP Gold 15%`, `Combo -$2`), Cash Change calculator, and atomic JDBC transaction save.
  - **Bookings Register**: Search & status filter (`Active` / `Cancelled`), Print Ticket Stub, Print Full Invoice, Add Snack to existing booking, Cancel/Restore ticket (frees seat), and CSV export.
- **Movies Catalog (`F3`)**: Master-detail catalog editing all 12 attributes, category filter, duration/age badges, and `+ Schedule Show` shortcut.
- **Smart Showtimes & Halls (`F4`)**: Auto-calculated end time (`duration + 15 min`), format auto-pricing (`2D`, `3D`, `IMAX`, `4DX`), quick start presets, hall time-overlap conflict check, and 1-click 40-seat hall layout generator.
- **Customers & Loyalty CRM (`F6`)**: Automatic age, visit count, total spent, Loyalty Tiers (`Regular`, `Silver`, `Gold VIP`), and per-customer booking history.
- **Concession Stand (`F7`)**: Snack pricing, `+$0.50 / -$0.50` quick adjust, units sold, and concession revenue tracking.
- **Staff, Work Shifts & Monthly Payroll (`F8`)**:
  - Employee roles & hourly rates (`Manager`, `Supervisor`, `Box Office`, `Concession`, `Usher`)
  - Daily/Weekly shift scheduling, `Auto-Plan Next 7 Days`, and attendance tracking (`Scheduled`, `Done`, `Absent`, `Leave`)
  - Automated monthly payroll (`Completed Hours x Rate + Bonus - Deduction`), `Mark Paid`, `Pay All Pending`, individual **Payslip PDF**, and **Monthly Payroll Sheet PDF**.
- **Reports & Print Center (`F9`)**: 9 compiled **JasperReports** templates (`ticket_receipt`, `booking_invoice`, `bookings_report`, `movie_revenue_report`, `snacks_report`, `schedule_report`, `movies_report`, `payroll_report`, `payslip_report`) plus 1-click **Export All PDFs to Folder**.

## Setup & Run in NetBeans
1. Copy `.env.example` to `.env` and fill in your Supabase PostgreSQL Session Pooler credentials.
2. *(Optional Cloud HR Sync)*: Run `sql/upgrade_v3.sql` once in **Supabase SQL Editor** to persist custom shifts, payroll, and clerk roles in the cloud (the app also includes seamless local fallback).
3. Open the project in **Apache NetBeans** and press **Run** (or run `mvn javafx:run`).
