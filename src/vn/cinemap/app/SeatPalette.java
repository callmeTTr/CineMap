package vn.cinemap.app;

final class SeatPalette {
    static final int STANDARD = 0xFF72A5F4;
    static final int VIP = 0xFFCA9FF2;
    static final int COUPLE = 0xFFFFBD82;
    static final int SELECTED = 0xFF79F3CA;
    static final int BOOKED = 0xFF717F97;
    static final int LOCKED = 0xFFEB8895;

    static int color(Cinema.Kind kind) {
        switch (kind) {
            case VIP: return VIP;
            case COUPLE: return COUPLE;
            default: return STANDARD;
        }
    }

    private SeatPalette() {}
}
