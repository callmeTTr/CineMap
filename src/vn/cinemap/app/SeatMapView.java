package vn.cinemap.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;

final class SeatMapView extends View {
    interface Listener {
        void onSeat(Cinema.Seat seat);
        void onZoom(float zoom);
    }

    private static final Typeface SEMIBOLD = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final String[] ROWS = {"A", "B", "C", "D", "E", "F", "G", "H",
            "I", "J", "K", "L", "M", "N"};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Camera camera = new Camera();
    private final Selection selection;
    private final Listener listener;
    private final int slop;
    private int focus = -1;
    private boolean dragging;
    private boolean pinched;
    private float downX, downY, anchorX, anchorY, span;
    private ValueAnimator animation;

    SeatMapView(Context context, Selection selection, Listener listener) {
        super(context);
        this.selection = selection;
        this.listener = listener;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        setContentDescription("Sơ đồ rạp chiếu. Kéo để di chuyển, dùng hai ngón để thu phóng.");
        setClickable(true);
    }

    @Override protected void onSizeChanged(int width, int height, int previousWidth, int previousHeight) {
        stopAnimation();
        if (width > 0 && height > 0) camera.resize(width, height);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save();
        canvas.translate(camera.x, camera.y);
        canvas.scale(camera.scale(), camera.scale());

        canvas.clipRect(0, 0, Cinema.WIDTH, Cinema.HEIGHT);
        color(0xFF111B2B);
        canvas.drawRoundRect(13, 82, 707, 616, 24, 24, paint);
        color(0xFF203651);
        canvas.drawRoundRect(135, 20, 585, 51, 15, 15, paint);
        color(0xFF73BFFF);
        canvas.drawRoundRect(156, 19, 564, 24, 2.5f, 2.5f, paint);
        text(canvas, "M À N   H Ì N H", 360, 42, 15, 0xFFDBEAFC);
        zone(canvas, 99, 260, "GHẾ THƯỜNG", SeatPalette.STANDARD);
        zone(canvas, 283, 444, "GHẾ VIP", SeatPalette.VIP);
        zone(canvas, 467, 597, "GHẾ ĐÔI", SeatPalette.COUPLE);

        for (Cinema.Seat seat : selection.cinema.seats) drawSeat(canvas, seat);
        canvas.restore();
    }

    private void zone(Canvas canvas, float labelY, float floorY, String label, int accent) {
        color(0xFF18263A);
        canvas.drawRoundRect(27, labelY + 6, 693, floorY, 14, 14, paint);
        text(canvas, label, 360, labelY, 15, accent);
        int firstRow = labelY == 99 ? 0 : labelY == 283 ? 5 : 10;
        int rowCount = firstRow == 10 ? 4 : 5;
        for (int row = 0; row < rowCount; row++) {
            float y = labelY + 27 + 31 * row;
            text(canvas, ROWS[firstRow + row], 47, y, 14, 0xFF9DB1CB);
            text(canvas, ROWS[firstRow + row], 672, y, 14, 0xFF9DB1CB);
        }
    }

    private void drawSeat(Canvas canvas, Cinema.Seat seat) {
        boolean included = selection.includes(seat);
        boolean visible = selection.matches(seat);
        boolean highlighted = focus == seat.index || selection.inspected == seat.index;
        float middle = (seat.left + seat.right) / 2;
        float centerY = (seat.top + seat.bottom) / 2;
        int fill = SeatPalette.color(seat.kind);
        int ink = 0xFF111B2B;
        String label = seat.code;
        if (included) {
            fill = SeatPalette.SELECTED;
        } else if (seat.availability == Cinema.Availability.BOOKED) {
            fill = SeatPalette.BOOKED;
            label = "—";
        } else if (seat.availability == Cinema.Availability.LOCKED) {
            fill = SeatPalette.LOCKED;
            label = "×";
        }
        if (highlighted && visible) {
            color(0xFFF6F8FF);
            canvas.drawRoundRect(seat.left - 3, seat.top - 3, seat.right + 3, seat.bottom + 3,
                    7, 7, paint);
        }
        color(visible ? fill : 0xFF334358);
        canvas.drawRoundRect(seat.left, seat.top, seat.right, seat.bottom, 5, 5, paint);
        if (visible) {
            text(canvas, label, middle, centerY, 11, ink);
            if (included) {
                color(0xFF18856E);
                canvas.drawRoundRect(seat.left + 5, seat.bottom - 4, seat.right - 5,
                        seat.bottom - 2, 1, 1, paint);
            }
        }
    }

    private void color(int value) { paint.setColor(value); }

    private void text(Canvas canvas, String value, float x, float y, float size, int color) {
        paint.setTypeface(SEMIBOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        paint.setColor(color);
        canvas.drawText(value, x, y - (paint.ascent() + paint.descent()) / 2, paint);
    }

    void clearFocusSeat() { focus = -1; }

    void locate(Cinema.Seat seat) {
        focus = seat.index;
        float zoom = Math.max(camera.zoom, 2f);
        float scale = camera.fit * zoom;
        animate(zoom, getWidth() / 2f - (seat.left + seat.right) / 2 * scale,
                getHeight() / 2f - (seat.top + seat.bottom) / 2 * scale);
    }

    void reset() { animate(1f, camera.defaultX(), camera.defaultY()); }

    void zoomBy(float factor) {
        stopAnimation();
        float x = getWidth() / 2f;
        float y = getHeight() / 2f;
        camera.transform(factor, x, y, x, y);
        refresh();
    }

    private void animate(float zoom, float x, float y) {
        stopAnimation();
        float startZoom = camera.zoom;
        float startX = camera.x;
        float startY = camera.y;
        animation = ValueAnimator.ofFloat(0f, 1f);
        animation.setDuration(290);
        animation.setInterpolator(new DecelerateInterpolator());
        animation.addUpdateListener(animator -> {
            float t = (float) animator.getAnimatedValue();
            camera.frame(startZoom + (zoom - startZoom) * t,
                    startX + (x - startX) * t, startY + (y - startY) * t);
            refresh();
        });
        animation.start();
    }

    private void stopAnimation() {
        if (animation != null) {
            animation.cancel();
            animation = null;
        }
    }

    private void refresh() {
        listener.onZoom(camera.zoom);
        invalidate();
    }

    private void anchor(MotionEvent event, int excluded) {
        int a = excluded == 0 ? 1 : 0;
        int b = a + 1;
        if (b == excluded) b++;
        anchorX = event.getX(a);
        anchorY = event.getY(a);
        span = 0;
        if (b < event.getPointerCount()) {
            float x = event.getX(b);
            float y = event.getY(b);
            span = (float) Math.hypot(x - anchorX, y - anchorY);
            anchorX = (anchorX + x) / 2;
            anchorY = (anchorY + y) / 2;
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                stopAnimation();
                dragging = false;
                pinched = false;
                anchor(event, -1);
                downX = anchorX;
                downY = anchorY;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                pinched = true;
                anchor(event, -1);
                break;
            case MotionEvent.ACTION_POINTER_UP:
                anchor(event, event.getActionIndex());
                break;
            case MotionEvent.ACTION_MOVE:
                move(event);
                break;
            case MotionEvent.ACTION_UP:
                if (!pinched && !dragging && Math.hypot(event.getX() - downX, event.getY() - downY) <= slop) {
                    performClick();
                    Cinema.Seat hit = selection.cinema.at(camera.worldX(event.getX()), camera.worldY(event.getY()));
                    if (hit != null && selection.matches(hit)) listener.onSeat(hit);
                }
                break;
            default:
                break;
        }
        return true;
    }

    private void move(MotionEvent event) {
        float previousX = anchorX;
        float previousY = anchorY;
        float previousSpan = span;
        if (event.getPointerCount() > 1) {
            anchor(event, -1);
            camera.transform(previousSpan > 0 ? span / previousSpan : 1f,
                    previousX, previousY, anchorX, anchorY);
            refresh();
        } else if (dragging || pinched || Math.hypot(event.getX() - downX, event.getY() - downY) > slop) {
            dragging = true;
            anchor(event, -1);
            camera.frame(camera.zoom, camera.x + anchorX - previousX, camera.y + anchorY - previousY);
            refresh();
        }
    }

    @Override public boolean performClick() { return super.performClick(); }

    @Override protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }
}
