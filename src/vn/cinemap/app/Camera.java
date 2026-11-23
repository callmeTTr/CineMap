package vn.cinemap.app;

final class Camera {
    static final float MIN_ZOOM = 0.8f;
    static final float MAX_ZOOM = 4f;
    float fit = 1f;
    float zoom = 1f;
    float x, y;
    private float width, height;

    void resize(int width, int height) {
        float worldX = worldX(this.width / 2);
        float worldY = worldY(this.height / 2);
        boolean first = this.width == 0 || this.height == 0;
        this.width = width;
        this.height = height;
        fit = Math.min(width / Cinema.WIDTH, height / Cinema.HEIGHT);
        if (first) {
            frame(1f, defaultX(), defaultY());
        } else {
            center(worldX, worldY, zoom);
        }
    }

    float scale() { return fit * zoom; }
    float worldX(float screenX) { return (screenX - x) / scale(); }
    float worldY(float screenY) { return (screenY - y) / scale(); }
    float defaultX() { return (width - Cinema.WIDTH * fit) / 2; }
    float defaultY() { return (height - Cinema.HEIGHT * fit) / 2; }

    void center(float worldX, float worldY, float zoom) {
        float scale = fit * clamp(zoom, MIN_ZOOM, MAX_ZOOM);
        frame(zoom, width / 2 - worldX * scale, height / 2 - worldY * scale);
    }

    void transform(float factor, float previousX, float previousY, float nextX, float nextY) {
        float target = clamp(zoom * factor, MIN_ZOOM, MAX_ZOOM);
        float targetScale = fit * target;
        frame(target, nextX - worldX(previousX) * targetScale,
                nextY - worldY(previousY) * targetScale);
    }

    void frame(float zoom, float x, float y) {
        this.zoom = clamp(zoom, MIN_ZOOM, MAX_ZOOM);
        this.x = bound(x, width, Cinema.WIDTH * scale());
        this.y = bound(y, height, Cinema.HEIGHT * scale());
    }

    private static float bound(float offset, float viewport, float content) {
        float centered = (viewport - content) / 2;
        float overhang = Math.max(-centered, Math.min(viewport, content) * .28f);
        return clamp(offset, centered - overhang, centered + overhang);
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
