package vn.cinemap.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.NumberFormat;
import java.util.EnumMap;
import java.util.Locale;

public final class MainActivity extends Activity implements SeatMapView.Listener {
    private static final int INK = 0xFFF1F5FC;
    private static final int MUTED = 0xFFAAB9CF;
    private static final int BACKGROUND = 0xFF101520;
    private static final int PANEL = 0xFF192335;
    private static final int CONTROL = 0xFF223147;
    private static final int LINE = 0xFF2D3B50;
    private static final int ACCENT = SeatPalette.SELECTED;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    private final Selection state = new Selection();
    private final EnumMap<Cinema.Kind, TextView> filters = new EnumMap<>(Cinema.Kind.class);
    private final NumberFormat number = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
    private LinearLayout root, detailRows;
    private TextView result, clear, summary, total, chevron, zoomLabel, empty, search;
    private LinearLayout sheetToggle;
    private ScrollView detailScroll;
    private SeatMapView map;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) {
            state.restore(saved.getIntArray("selected"));
            state.expanded = saved.getBoolean("expanded");
            state.inspected = saved.getInt("inspected", -1);
            state.filter(Cinema.Kind.valueOf(saved.getString("kind", "ALL")), saved.getString("query", ""));
        }
        buildScreen();
        render();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putIntArray("selected", state.snapshot());
        out.putString("kind", state.kind.name());
        out.putString("query", state.query);
        out.putBoolean("expanded", state.expanded);
        out.putInt("inspected", state.inspected);
        super.onSaveInstanceState(out);
    }

    private void buildScreen() {
        root = column();
        root.setBackgroundColor(BACKGROUND);
        setContentView(root);

        LinearLayout header = row();
        header.setPadding(dp(16), dp(4), dp(12), dp(4));
        LinearLayout title = column();
        title.addView(label("CineMap", 24, INK, BOLD));
        title.addView(label("Phòng chiếu 01  •  168 vị trí", 12, MUTED, null));
        header.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1));
        header.addView(button("Chú thích", this::showLegend), new LinearLayout.LayoutParams(WRAP, dp(44)));
        root.addView(header, MATCH, dp(61));

        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout filterBar = row();
        filterBar.setPadding(dp(12), 0, dp(12), 0);
        for (Cinema.Kind kind : Cinema.Kind.values()) {
            TextView chip = button(kind.title, () -> changeFilter(kind, state.query));
            filters.put(kind, chip);
            addChip(filterBar, chip);
        }
        search = button("Tìm mã", this::showSearch);
        addChip(filterBar, search);
        filterScroll.addView(filterBar, WRAP, MATCH);
        root.addView(filterScroll, MATCH, dp(47));

        FrameLayout canvasFrame = new FrameLayout(this);
        map = new SeatMapView(this, state, this);
        canvasFrame.addView(map, new FrameLayout.LayoutParams(MATCH, MATCH));
        empty = label("Không tìm thấy ghế phù hợp", 15, INK, MEDIUM);
        empty.setPadding(dp(14), dp(10), dp(14), dp(10));
        empty.setBackground(shape(PANEL, 12, LINE));
        canvasFrame.addView(empty, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));
        root.addView(canvasFrame, new LinearLayout.LayoutParams(MATCH, 0, 1));

        LinearLayout toolbar = row();
        toolbar.setPadding(dp(12), 0, dp(12), 0);
        result = label("", 12, MUTED, MEDIUM);
        result.setMaxLines(2);
        toolbar.addView(result, new LinearLayout.LayoutParams(0, WRAP, 1));
        clear = button("Xóa lọc", () -> changeFilter(Cinema.Kind.ALL, ""));
        addToolbar(toolbar, clear, WRAP, "Xóa điều kiện lọc và tìm kiếm");
        addToolbar(toolbar, button("−", () -> map.zoomBy(0.8f)), dp(39), "Thu nhỏ");
        zoomLabel = label("100%", 11, MUTED, MEDIUM);
        zoomLabel.setGravity(Gravity.CENTER);
        toolbar.addView(zoomLabel, new LinearLayout.LayoutParams(dp(39), MATCH));
        addToolbar(toolbar, button("+", () -> map.zoomBy(1.25f)), dp(39), "Phóng to");
        addToolbar(toolbar, button("Đặt lại", () -> map.reset()), WRAP, "Đặt lại góc nhìn");
        root.addView(toolbar, MATCH, dp(46));

        buildSheet();
        root.addOnLayoutChangeListener((view, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (b - t != oldB - oldT && state.expanded) updateSheetSize();
        });
    }

    private void buildSheet() {
        LinearLayout sheet = column();
        sheet.setPadding(dp(14), 0, dp(14), 0);
        sheet.setBackground(shape(PANEL, 20, LINE));
        LinearLayout toggle = column();
        sheetToggle = toggle;
        toggle.setPadding(dp(3), dp(7), dp(3), dp(7));
        toggle.setBackground(selectable(0x00192335, 12));
        toggle.setOnClickListener(view -> toggleSheet(!state.expanded));
        toggle.setOnTouchListener(new View.OnTouchListener() {
            private float initialY;

            @Override public boolean onTouch(View view, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) initialY = event.getRawY();
                if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    float delta = event.getRawY() - initialY;
                    if (Math.abs(delta) > dp(22)) {
                        view.setPressed(false);
                        toggleSheet(delta < 0);
                        return true;
                    }
                }
                return false;
            }
        });
        View handle = new View(this);
        handle.setBackground(shape(0xFF657792, 4, 0));
        LinearLayout.LayoutParams grip = new LinearLayout.LayoutParams(dp(33), dp(4));
        grip.gravity = Gravity.CENTER_HORIZONTAL;
        toggle.addView(handle, grip);

        LinearLayout overview = row();
        overview.setPadding(0, dp(5), 0, 0);
        summary = label("", 16, INK, BOLD);
        summary.setMaxLines(2);
        overview.addView(summary, new LinearLayout.LayoutParams(0, WRAP, 1));
        total = label("", 15, ACCENT, BOLD);
        overview.addView(total, WRAP, WRAP);
        chevron = label("", 20, MUTED, MEDIUM);
        chevron.setGravity(Gravity.CENTER);
        overview.addView(chevron, dp(34), MATCH);
        toggle.addView(overview, MATCH, dp(43));
        sheet.addView(toggle, MATCH, dp(62));

        detailScroll = new ScrollView(this);
        detailScroll.setFillViewport(false);
        detailRows = column();
        detailRows.setPadding(dp(2), 0, dp(2), dp(7));
        detailScroll.addView(detailRows, MATCH, WRAP);
        sheet.addView(detailScroll, MATCH, 0);
        LinearLayout.LayoutParams sheetParams = new LinearLayout.LayoutParams(MATCH, WRAP);
        sheetParams.setMargins(dp(8), dp(2), dp(8), dp(6));
        root.addView(sheet, sheetParams);
    }

    private void changeFilter(Cinema.Kind kind, String query) {
        state.filter(kind, query);
        map.clearFocusSeat();
        render();
    }

    @Override public void onSeat(Cinema.Seat seat) {
        state.tap(seat);
        map.clearFocusSeat();
        render();
    }

    @Override public void onZoom(float zoom) {
        String value = Math.round(zoom * 100) + "%";
        if (!value.contentEquals(zoomLabel.getText())) zoomLabel.setText(value);
    }

    private void render() {
        for (Cinema.Kind kind : filters.keySet()) {
            TextView chip = filters.get(kind);
            boolean active = kind == state.kind;
            chip.setSelected(active);
            chip.setTextColor(active ? BACKGROUND : INK);
            chip.setBackground(selectable(active ? ACCENT : CONTROL, 13));
        }
        search.setText(state.query.isEmpty() ? "Tìm mã" : "Mã " + state.query);
        boolean hasFilter = state.kind != Cinema.Kind.ALL || !state.query.isEmpty();
        clear.setVisibility(hasFilter ? View.VISIBLE : View.GONE);
        result.setText(hasFilter ? state.matches + " / " + Cinema.SHOW_COUNT + " vị trí"
                : "Kéo để xem · Chụm để zoom");
        empty.setVisibility(state.matches == 0 ? View.VISIBLE : View.GONE);
        renderSheet();
        map.invalidate();
    }

    private void toggleSheet(boolean expanded) {
        state.expanded = expanded;
        renderSheet();
    }

    private void renderSheet() {
        int count = state.selected.size();
        Cinema.Seat inspected = state.inspected < 0 ? null : state.cinema.seats.get(state.inspected);
        if (inspected != null) {
            summary.setText(inspected.code + " · " + inspected.availability.title);
        } else if (count == 0) {
            summary.setText("Chọn ghế của bạn");
        } else if (count == 1) {
            int index = state.selected.iterator().next();
            summary.setText(state.cinema.seats.get(index).code + " · 1 ghế đang chọn");
        } else {
            summary.setText(count + " ghế đang chọn");
        }
        total.setText(money(state.total()));
        chevron.setText(state.expanded ? "⌄" : "⌃");
        sheetToggle.setContentDescription(summary.getText() + ". " + total.getText() + ". " +
                (state.expanded ? "Thu gọn danh sách" : "Mở rộng danh sách"));
        detailScroll.setVisibility(state.expanded ? View.VISIBLE : View.GONE);
        updateSheetSize();
        if (!state.expanded) return;

        int scroll = detailScroll.getScrollY();
        detailRows.removeAllViews();
        if (inspected != null) {
            addDetail(inspected, false);
        }
        if (count == 0 && inspected == null) {
            TextView tip = label("Chạm vào ghế còn trống trên sơ đồ để thêm vào danh sách.", 14, MUTED, null);
            tip.setPadding(dp(5), dp(9), dp(5), dp(11));
            detailRows.addView(tip, MATCH, WRAP);
        }
        for (int index : state.selected) addDetail(state.cinema.seats.get(index), true);
        detailScroll.post(() -> detailScroll.scrollTo(0, scroll));
    }

    private void updateSheetSize() {
        if (!state.expanded) return;
        int available = root.getHeight();
        int height = available == 0 ? dp(101)
                : Math.min(dp(260), Math.max(dp(56), Math.min(available / 3, available - dp(268))));
        ViewGroup.LayoutParams params = detailScroll.getLayoutParams();
        if (params.height != height) {
            params.height = height;
            detailScroll.setLayoutParams(params);
        }
    }

    private void addDetail(Cinema.Seat seat, boolean removable) {
        LinearLayout item = row();
        item.setPadding(dp(4), 0, 0, 0);
        LinearLayout description = column();
        description.setPadding(dp(6), dp(6), dp(4), dp(6));
        description.setBackground(selectable(PANEL, 10));
        String title = seat.code + "  ·  " + seat.kind.title;
        description.addView(label(title, 14, INK, MEDIUM));
        String detail = removable ? money(seat.kind.price) + " · " +
                (state.matches(seat) ? "Định vị" : "Xóa lọc để định vị") : seat.availability.title + " · Định vị";
        description.addView(label(detail, 12, MUTED, null));
        description.setContentDescription(title + ". " + detail);
        description.setOnClickListener(view -> {
            if (!state.matches(seat)) changeFilter(Cinema.Kind.ALL, "");
            map.locate(seat);
        });
        item.addView(description, new LinearLayout.LayoutParams(0, WRAP, 1));
        if (removable) {
            TextView remove = button("Bỏ ghế", () -> {
                state.selected.remove(seat.index);
                map.clearFocusSeat();
                render();
            });
            remove.setContentDescription("Bỏ ghế " + seat.code);
            item.addView(remove, WRAP, dp(44));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH, WRAP);
        params.bottomMargin = dp(2);
        detailRows.addView(item, params);
    }

    private void showSearch() {
        LinearLayout content = column();
        content.setPadding(dp(22), dp(8), dp(22), 0);
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setHint("Ví dụ A01, F hoặc N07");
        input.setText(state.query);
        input.setSelectAllOnFocus(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});
        content.addView(input, MATCH, WRAP);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Tìm mã ghế").setView(content)
                .setNegativeButton("Hủy", null)
                .setNeutralButton("Xóa mã", (d, which) -> changeFilter(state.kind, ""))
                .setPositiveButton("Tìm", (d, which) -> changeFilter(state.kind, input.getText().toString()))
                .create();
        input.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            changeFilter(state.kind, input.getText().toString());
            dialog.dismiss();
            return true;
        });
        input.requestFocus();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        dialog.show();
    }

    private void showLegend() {
        LinearLayout legend = column();
        legend.setPadding(dp(22), dp(8), dp(22), dp(8));
        legendRow(legend, SeatPalette.STANDARD, "A01", "Ghế thường còn trống");
        legendRow(legend, SeatPalette.VIP, "F01", "Ghế VIP còn trống");
        legendRow(legend, SeatPalette.COUPLE, "K01", "Ghế đôi còn trống");
        legendRow(legend, ACCENT, "A01", "Đang chọn");
        legendRow(legend, SeatPalette.BOOKED, "—", "Đã đặt");
        legendRow(legend, SeatPalette.LOCKED, "×", "Không khả dụng");
        legendRow(legend, 0xFF334358, "", "Nằm ngoài bộ lọc");
        legendRow(legend, 0xFFF6F8FF, "□", "Viền trắng khi định vị hoặc xem chi tiết");
        ScrollView scroll = new ScrollView(this);
        scroll.addView(legend);
        new AlertDialog.Builder(this).setTitle("Chú thích sơ đồ").setView(scroll)
                .setPositiveButton("Đóng", null).show();
    }

    private void legendRow(LinearLayout parent, int color, String mark, String title) {
        LinearLayout line = row();
        TextView sample = label(mark, 11, BACKGROUND, BOLD);
        sample.setGravity(Gravity.CENTER);
        sample.setBackground(shape(color, 4, 0));
        line.addView(sample, dp(34), dp(23));
        TextView description = label(title, 14, INK, null);
        description.setPadding(dp(11), 0, 0, 0);
        line.addView(description, new LinearLayout.LayoutParams(0, WRAP, 1));
        parent.addView(line, MATCH, dp(35));
    }

    private void addChip(LinearLayout parent, TextView chip) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(WRAP, dp(42));
        params.rightMargin = dp(6);
        parent.addView(chip, params);
    }

    private void addToolbar(LinearLayout parent, TextView view, int width, String description) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, dp(42));
        params.leftMargin = dp(4);
        if (width != WRAP) view.setPadding(0, 0, 0, 0);
        view.setContentDescription(description);
        parent.addView(view, params);
    }

    private TextView button(String text, Runnable action) {
        TextView view = label(text, 13, INK, MEDIUM);
        view.setGravity(Gravity.CENTER);
        view.setSingleLine(true);
        view.setPadding(dp(10), 0, dp(10), 0);
        view.setBackground(selectable(CONTROL, 12));
        view.setFocusable(true);
        view.setOnClickListener(clicked -> action.run());
        return view;
    }

    private TextView label(String text, int size, int color, Typeface typeface) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (typeface != null) view.setTypeface(typeface);
        return view;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private RippleDrawable selectable(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x30FFFFFF), shape(color, radius, 0),
                shape(0xFFFFFFFF, radius, 0));
    }

    private String money(int cost) { return number.format(cost) + " đ"; }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
