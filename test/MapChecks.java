package vn.cinemap.app;

import java.util.HashSet;
import java.util.Set;

public final class MapChecks {
    public static void main(String[] args) {
        Selection model = new Selection();
        check(model.cinema.seats.size() == 168, "Seat count");
        Set<String> codes = new HashSet<>();
        for (Cinema.Seat seat : model.cinema.seats) {
            check(codes.add(seat.code), "Duplicate " + seat.code);
        }
        Cinema.Seat first = model.cinema.seats.get(0);
        Cinema.Seat booked = model.cinema.seats.get(4);
        Cinema.Seat locked = model.cinema.seats.get(8);
        model.tap(first);
        model.tap(booked);
        model.tap(locked);
        check(model.selected.size() == 1 && model.total() == 70000, "Unavailable seats were selected");
        check(model.inspected == locked.index, "Unavailable seat inspection");
        model.filter(Cinema.Kind.VIP, "");
        check(model.matches == 70 && model.inspected == -1, "VIP filter and stale inspection");
        model.tap(first);
        check(model.includes(first), "A filtered seat responded to tap");
        model.filter(Cinema.Kind.VIP, " a01 ");
        check(model.matches == 0, "Combined empty result");
        model.filter(Cinema.Kind.ALL, "");
        check(model.matches == 168, "Clearing filters should restore all seats");
        for (Cinema.Seat seat : model.cinema.seats) {
            check(model.matches(seat), "Seat still hidden after clearing filters: " + seat.code);
        }
        check(model.selected.size() == 1 && model.includes(first) && model.total() == 70000,
                "Clearing filters should retain the selected seat and price");
        Selection recreated = new Selection();
        recreated.restore(model.snapshot());
        recreated.restore(new int[]{first.index, booked.index, locked.index, -1, 168});
        check(recreated.selected.size() == 1 && recreated.includes(first), "Rotation restoration");
        recreated.tap(first);
        check(recreated.total() == 0, "Deselection");
        model.tap(first);
        check(model.selected.isEmpty() && model.total() == 0,
                "Tapping the selected seat after clearing filters should deselect it and reset the total");

        Camera camera = new Camera();
        camera.resize(720, 624);
        float worldX = camera.worldX(400);
        float worldY = camera.worldY(300);
        camera.transform(2, 400, 300, 435, 335);
        close(worldX, camera.worldX(435));
        close(worldY, camera.worldY(335));
        camera.frame(camera.zoom, camera.x + 38, camera.y - 24);
        for (Cinema.Seat seat : model.cinema.seats) {
            float x = seat.left + 0.1f;
            float y = seat.top + 0.1f;
            float screenX = camera.x + x * camera.scale();
            float screenY = camera.y + y * camera.scale();
            check(model.cinema.at(camera.worldX(screenX), camera.worldY(screenY)) == seat,
                    "Transformed edge hit " + seat.code);
            check(model.cinema.at(x - .2f, y) == null, "Aisle incorrectly hit " + seat.code);
        }
        camera.frame(100, -10000, 10000);
        check(camera.zoom == Camera.MAX_ZOOM, "Maximum zoom");
        check(camera.x + Cinema.WIDTH * camera.scale() > 0 && camera.y < 624, "Pan escaped viewport");
        camera.frame(0.001f, 10000, -10000);
        check(camera.zoom == Camera.MIN_ZOOM, "Minimum zoom");
        check(camera.x < 720 && camera.y + Cinema.HEIGHT * camera.scale() > 0, "Small map escaped viewport");
        camera.resize(1152, 385);
        camera.frame(1, camera.defaultX(), camera.defaultY());
        close(360, camera.worldX(576));
        close(312, camera.worldY(192.5f));
        System.out.println("CineMap model and coordinate checks passed.");
    }

    private static void close(float expected, float actual) {
        check(Math.abs(expected - actual) < 0.001f, "Coordinate " + actual + " expected " + expected);
    }

    private static void check(boolean pass, String name) {
        if (!pass) throw new AssertionError(name);
    }
}
