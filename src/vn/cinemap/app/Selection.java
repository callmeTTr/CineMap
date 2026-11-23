package vn.cinemap.app;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

final class Selection {
    final Cinema cinema = new Cinema();
    final Set<Integer> selected = new LinkedHashSet<>();
    Cinema.Kind kind = Cinema.Kind.ALL;
    String query = "";
    int inspected = -1;
    boolean expanded;
    int matches = Cinema.SHOW_COUNT;

    void filter(Cinema.Kind kind, String query) {
        this.kind = kind;
        this.query = query.trim().toUpperCase(Locale.ROOT);
        matches = 0;
        for (Cinema.Seat seat : cinema.seats) {
            if (matches(seat)) matches++;
        }
        if (inspected >= 0 && !matches(cinema.seats.get(inspected))) inspected = -1;
    }

    boolean matches(Cinema.Seat seat) {
        return (kind == Cinema.Kind.ALL || seat.kind == kind) && seat.code.contains(query);
    }

    boolean includes(Cinema.Seat seat) {
        return selected.contains(seat.index);
    }

    void tap(Cinema.Seat seat) {
        if (!matches(seat)) return;
        if (seat.availability != Cinema.Availability.OPEN) {
            inspected = seat.index;
            return;
        }
        inspected = -1;
        if (!selected.remove(seat.index)) selected.add(seat.index);
    }

    int total() {
        int total = 0;
        for (int index : selected) total += cinema.seats.get(index).kind.price;
        return total;
    }

    void restore(int[] indexes) {
        if (indexes == null) return;
        for (int index : indexes) {
            if (index >= 0 && index < cinema.seats.size()
                    && cinema.seats.get(index).availability == Cinema.Availability.OPEN) {
                selected.add(index);
            }
        }
    }

    int[] snapshot() {
        int[] indexes = new int[selected.size()];
        int offset = 0;
        for (int index : selected) indexes[offset++] = index;
        return indexes;
    }
}
