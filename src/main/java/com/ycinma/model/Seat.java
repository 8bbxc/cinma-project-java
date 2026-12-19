package com.ycinma.model;

// Seat model (row 1 = A, row 2 = B ...)
public class Seat {
    private final long seatId;
    private final long hallId;
    private final long row;
    private final long col;
    private final String seatClass;

    public Seat(long seatId, long hallId, long row, long col, String seatClass) {
        this.seatId = seatId;
        this.hallId = hallId;
        this.row = row;
        this.col = col;
        this.seatClass = seatClass == null ? "S" : seatClass.trim();
    }

    public long getSeatId() { return seatId; }
    public long getHallId() { return hallId; }
    public long getRow() { return row; }
    public long getCol() { return col; }
    public String getSeatClass() { return seatClass; }

    public String getLabel() {
        return (char) ('A' + row - 1) + String.valueOf(col);
    }

    // S = Standard, A = Premium, B = VIP
    public double getExtra() {
        switch (seatClass) {
            case "A": return 2.0;
            case "B": return 4.0;
            default: return 0.0;
        }
    }

    public String getClassName() {
        switch (seatClass) {
            case "A": return "Premium";
            case "B": return "VIP";
            default: return "Standard";
        }
    }
}
