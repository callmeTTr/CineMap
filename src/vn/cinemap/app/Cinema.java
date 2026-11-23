package vn.cinemap.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class Cinema {
    static final float WIDTH = 720f;
    static final float HEIGHT = 624f;
    static final int SHOW_COUNT = 168;

    enum Kind {
        ALL("Tất cả", 0), STANDARD("Thường", 70000),
        VIP("VIP", 100000), COUPLE("Đôi", 160000);

        final String title;
        final int price;

        Kind(String title, int price) {
            this.title = title;
            this.price = price;
        }
    }

    enum Availability {
        OPEN("Còn trống"), BOOKED("Đã đặt"), LOCKED("Không khả dụng");
        final String title;

        Availability(String title) {
            this.title = title;
        }
    }

    static final class Seat {
        final int index;
        final String code;
        final Kind kind;
        final Availability availability;
        final float left, top, right, bottom;

        Seat(int index, String code, Kind kind, Availability availability,
             float left, float top, float width) {
            this.index = index;
            this.code = code;
            this.kind = kind;
            this.availability = availability;
            this.left = left;
            this.top = top;
            right = left + width;
            bottom = top + 23f;
        }

        boolean contains(float x, float y) {
            return x >= left && x <= right && y >= top && y <= bottom;
        }
    }

    final List<Seat> seats;

    Cinema() {
        List<Seat> items = new ArrayList<>(SHOW_COUNT);
        addZone(items, 0, 5, 14, 114, Kind.STANDARD);
        addZone(items, 5, 5, 14, 298, Kind.VIP);
        addZone(items, 10, 4, 7, 482, Kind.COUPLE);
        seats = Collections.unmodifiableList(items);
    }

    private static void addZone(List<Seat> items, int firstRow, int rowCount,
                                int columns, float top, Kind kind) {
        for (int row = 0; row < rowCount; row++) {
            for (int column = 0; column < columns; column++) {
                int index = items.size();
                int number = column + 1;
                String code = String.format(Locale.ROOT, "%c%02d", 'A' + firstRow + row, number);
                Availability state = Availability.OPEN;
                if (index % 29 == 8) {
                    state = Availability.LOCKED;
                } else if (index % 11 == 4 || index % 19 == 10) {
                    state = Availability.BOOKED;
                }
                float left = 71 + column * 40 + (column >= 7 ? 46 : 0);
                float width = 30;
                if (kind == Kind.COUPLE) {
                    left = 71 + column * 82 + (column >= 4 ? 24 : 0);
                    width = 63;
                }
                items.add(new Seat(index, code, kind, state, left, top + row * 31, width));
            }
        }
    }

    Seat at(float x, float y) {
        for (Seat seat : seats) {
            if (seat.contains(x, y)) return seat;
        }
        return null;
    }
}
