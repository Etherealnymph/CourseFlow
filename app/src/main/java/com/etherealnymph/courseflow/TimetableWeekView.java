package com.etherealnymph.courseflow;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The full seven-day timetable, drawn directly on a canvas for crisp density. */
public class TimetableWeekView extends View {

    public interface OnCourseClick {
        void onClick(Store.Course course, Store.Session session, LocalDate date);
    }

    private final Palette p;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private Store.Timetable table;
    private LocalDate weekMonday = Dates.mondayOf(Dates.today());
    private int weekNumber;
    private OnCourseClick listener;
    private final List<Hit> hits = new ArrayList<>();
    private int rowHeight;
    private int headerHeight;
    private int gutter;
    private float columnWidth;
    private int layoutWidth = -1;
    private float downX;
    private float downY;
    private boolean moved;
    private int selectedDay;
    private int selectedSlot = -1;
    private final int touchSlop;

    private static class Hit {
        final RectF rect = new RectF();
        Store.Course course;
        Store.Session session;
        LocalDate date;
        int startRow;
        int span;
        int column;
        int stack;
        int stackSize;
        StaticLayout title, location, teacher;
    }

    public TimetableWeekView(Context context, Palette p) {
        super(context);
        this.p = p;
        rowHeight = Ui.dp(context, 54);
        headerHeight = Ui.dp(context, 62);
        gutter = Ui.dp(context, 44);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setClickable(true);
        setFocusable(true);
    }

    public void setData(Store.Timetable table, LocalDate weekMonday, int weekNumber,
                        OnCourseClick listener) {
        this.table = table;
        this.weekMonday = weekMonday;
        this.weekNumber = weekNumber;
        this.listener = listener;
        selectedDay = 0;
        LocalDate today = Dates.today();
        for (int d = 0; d < 7; d++) {
            if (weekMonday.plusDays(d).equals(today)) selectedDay = d + 1;
        }
        selectedSlot = -1;
        rebuild();
        requestLayout();
        invalidate();
    }

    private int slotCount() {
        return table == null ? 0 : Math.max(table.timeSlots.size(), 1);
    }

    private void rebuild() {
        hits.clear();
        if (table == null) return;
        LocalDate term = Dates.parseDate(table.termStart);
        if (term == null) return;
        for (int day = 1; day <= 7; day++) {
            LocalDate date = weekMonday.plusDays(day - 1L);
            for (Store.Course c : table.courses) {
                for (Store.Session s : c.sessions) {
                    if (!Store.occursOn(c, s, date, term)) continue;
                    int start = Store.slotIndex(table, s.slotId);
                    if (start < 0) continue;
                    int end = Store.sessionEndIndex(table, s);
                    if (end < start) end = start;
                    Hit hit = new Hit();
                    hit.course = c;
                    hit.session = s;
                    hit.date = date;
                    hit.startRow = start;
                    hit.span = Math.min(end - start + 1, slotCount() - start);
                    hit.column = day - 1;
                    hits.add(hit);
                }
            }
        }
        hits.sort(java.util.Comparator.comparingInt((Hit h) -> h.column)
                .thenComparingInt(h -> h.startRow));
        for (int first = 0; first < hits.size();) {
            Hit h = hits.get(first);
            int end = first + 1;
            while (end < hits.size() && hits.get(end).column == h.column
                    && hits.get(end).startRow == h.startRow) end++;
            for (int i = first; i < end; i++) {
                hits.get(i).stack = i - first;
                hits.get(i).stackSize = end - first;
            }
            first = end;
        }
        layoutWidth = -1;
        setContentDescription("第 " + Math.max(weekNumber, 1) + " 周课表，共 " + hits.size() + " 节课");
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width == 0) width = getResources().getDisplayMetrics().widthPixels;
        columnWidth = (width - gutter) / 7f;
        if (layoutWidth != width) {
            layoutWidth = width;
            layoutCourses();
        }
        int count = slotCount();
        int height = headerHeight + count * rowHeight + Ui.dp(getContext(), 12);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (table == null) return;
        int w = getWidth();
        int count = slotCount();
        columnWidth = (w - gutter) / 7f;
        float gridTop = headerHeight;

        LocalDate today = Dates.today();
        for (int day = 1; day <= 7; day++) {
            LocalDate date = weekMonday.plusDays(day - 1L);
            float cx = gutter + (day - 1) * columnWidth + columnWidth / 2f;
            boolean isToday = date.equals(today);
            boolean selected = day == selectedDay;
            if (selected) {
                rect.set(gutter + (day - 1) * columnWidth + Ui.dp(getContext(), 2),
                        Ui.dp(getContext(), 4), gutter + day * columnWidth - Ui.dp(getContext(), 2),
                        headerHeight - Ui.dp(getContext(), 4));
                paint.setColor(p.primarySoft);
                canvas.drawRoundRect(rect, Ui.dp(getContext(), 12), Ui.dp(getContext(), 12), paint);
            }
            textPaint.setTypeface(Ui.MEDIUM);
            textPaint.setTextSize(Ui.dp(getContext(), 11));
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setColor(selected || isToday ? p.primary : p.sub);
            canvas.drawText(Dates.weekShort(day), cx, Ui.dp(getContext(), 24), textPaint);
            textPaint.setTypeface(selected ? Ui.MEDIUM : Ui.REGULAR);
            textPaint.setTextSize(Ui.dp(getContext(), 10));
            textPaint.setColor(selected || isToday ? p.primary : p.faint);
            canvas.drawText(String.valueOf(date.getDayOfMonth()), cx, Ui.dp(getContext(), 44), textPaint);
        }

        // The "周" label sits inside the gutter rather than on its edge.
        textPaint.setTypeface(Ui.MEDIUM);
        textPaint.setTextSize(Ui.dp(getContext(), 10));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(p.faint);
        canvas.drawText("周", gutter - Ui.dp(getContext(), 9), Ui.dp(getContext(), 20), textPaint);

        int todayIndex = -1;
        for (int d = 1; d <= 7; d++) {
            if (weekMonday.plusDays(d - 1L).equals(today)) todayIndex = d;
        }
        if (todayIndex > 0) {
            paint.setColor(Palette.alpha(p.primary, p.dark ? 14 : 10));
            canvas.drawRect(gutter + (todayIndex - 1) * columnWidth, gridTop,
                    gutter + todayIndex * columnWidth, gridTop + count * rowHeight, paint);
        }
        if (selectedDay >= 1 && selectedDay <= 7) {
            paint.setColor(Palette.alpha(p.primary, p.dark ? 25 : 17));
            canvas.drawRect(gutter + (selectedDay - 1) * columnWidth, gridTop,
                    gutter + selectedDay * columnWidth, gridTop + count * rowHeight, paint);
        }
        if (selectedSlot >= 0 && selectedSlot < count) {
            paint.setColor(Palette.alpha(p.accent, p.dark ? 18 : 13));
            canvas.drawRect(gutter, gridTop + selectedSlot * rowHeight, w,
                    gridTop + (selectedSlot + 1) * rowHeight, paint);
        }

        for (int i = 0; i < count; i++) {
            float top = gridTop + i * rowHeight;
            if (i % 2 == 1) {
                paint.setColor(Palette.alpha(p.surface, p.dark ? 36 : 70));
                canvas.drawRect(0, top, w, top + rowHeight, paint);
            }
            paint.setColor(p.line);
            paint.setAlpha(p.dark ? 135 : 190);
            canvas.drawRect(gutter, top, w, top + Math.max(1, Ui.dp(getContext(), 0.7f)), paint);
            paint.setAlpha(255);
            if (i < table.timeSlots.size()) {
                Store.TimeSlot slot = table.timeSlots.get(i);
                boolean active = i == selectedSlot;
                if (active) {
                    rect.set(Ui.dp(getContext(), 4), top + Ui.dp(getContext(), 4),
                            gutter - Ui.dp(getContext(), 4), top + rowHeight - Ui.dp(getContext(), 4));
                    paint.setColor(p.accentSoft);
                    canvas.drawRoundRect(rect, Ui.dp(getContext(), 8), Ui.dp(getContext(), 8), paint);
                }
                textPaint.setTextAlign(Paint.Align.CENTER);
                textPaint.setTypeface(Ui.MEDIUM);
                textPaint.setTextSize(Ui.dp(getContext(), 8.8f));
                textPaint.setColor(active ? p.accent : p.sub);
                canvas.drawText(String.valueOf(i + 1), gutter / 2f,
                        top + Ui.dp(getContext(), 14), textPaint);
                textPaint.setTypeface(Ui.REGULAR);
                textPaint.setTextSize(Ui.dp(getContext(), 9f));
                textPaint.setColor(active ? p.accent : p.faint);
                String start = slot.segments.isEmpty() ? "" : slot.segments.get(0).start;
                String end = slot.segments.isEmpty() ? "" : slot.segments.get(slot.segments.size() - 1).end;
                canvas.drawText(start, gutter / 2f, top + Ui.dp(getContext(), 27), textPaint);
                textPaint.setColor(active ? p.accent : Palette.blend(p.faint, p.sub, 0.35f));
                canvas.drawText(end, gutter / 2f, top + Ui.dp(getContext(), 39), textPaint);
            }
        }
        paint.setColor(p.line);
        canvas.drawRect(gutter, gridTop, gutter + Math.max(1, Ui.dp(getContext(), 0.7f)),
                gridTop + count * rowHeight, paint);

        for (Hit h : hits) {
            if (!h.rect.isEmpty()) drawCourse(canvas, h);
        }

        if (hits.isEmpty()) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Ui.REGULAR);
            textPaint.setTextSize(Ui.dp(getContext(), 12));
            textPaint.setColor(p.faint);
            canvas.drawText("这一周还没有课程", gutter + (w - gutter) / 2f,
                    gridTop + Ui.dp(getContext(), 46), textPaint);
        }
    }

    private StaticLayout label(String value, int width, float size, int color, boolean title) {
        if (value == null || value.isEmpty()) return null;
        TextPaint style = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        style.setTypeface(title ? Ui.MEDIUM : Ui.REGULAR);
        style.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                size, getResources().getDisplayMetrics()));
        style.setColor(color);
        return StaticLayout.Builder.obtain(value, 0, value.length(), style, width)
                .setMaxLines(title ? 2 : 1).setIncludePad(false)
                .setEllipsize(TextUtils.TruncateAt.END).build();
    }

    // Geometry, hit targets and text share one measurement pass. Tapping a
    // cell changes only the highlights, not the line breaks.
    private void layoutCourses() {
        int gap = Ui.dp(getContext(), 2);
        int pad = Ui.dp(getContext(), 3);
        for (Hit h : hits) {
            float part = (columnWidth - gap) / h.stackSize;
            float left = gutter + h.column * columnWidth + gap + h.stack * part;
            float right = left + part - gap;
            h.rect.set(left, headerHeight + h.startRow * rowHeight + gap,
                    right, headerHeight + (h.startRow + h.span) * rowHeight - gap);
            int width = Math.max(1, (int) (right - left) - pad * 2);
            h.title = label(h.course.name, width, h.stackSize > 1 ? 9 : 10, p.ink, true);
            h.location = label(Store.effectiveLocation(h.course, h.session), width, 8.5f, p.sub, false);
            h.teacher = label(Store.teacherLine(h.course, h.session), width, 8.5f, p.ink, false);
        }
    }

    private void drawCourse(Canvas canvas, Hit h) {
        int color = h.course.color;
        int pad = Ui.dp(getContext(), 3);
        float left = h.rect.left, top = h.rect.top, right = h.rect.right, bottom = h.rect.bottom;
        rect.set(left, top, right, bottom);
        paint.setColor(Palette.blend(color, p.surface, p.dark ? 0.30f : 0.16f));
        canvas.drawRoundRect(rect, Ui.dp(getContext(), 7), Ui.dp(getContext(), 7), paint);
        paint.setColor(Palette.alpha(color, p.dark ? 160 : 110));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, Ui.dp(getContext(), 0.8f)));
        canvas.drawRoundRect(rect, Ui.dp(getContext(), 7), Ui.dp(getContext(), 7), paint);
        paint.setStyle(Paint.Style.FILL);

        rect.set(left, top + Ui.dp(getContext(), 4), left + Ui.dp(getContext(), 2.8f),
                bottom - Ui.dp(getContext(), 4));
        paint.setColor(color);
        canvas.drawRoundRect(rect, Ui.dp(getContext(), 2), Ui.dp(getContext(), 2), paint);

        canvas.save();
        canvas.clipRect(h.rect);
        canvas.translate(left + pad, top + pad);
        float remaining = h.rect.height() - pad * 2;
        if (h.title != null) {
            h.title.draw(canvas);
            int step = h.title.getHeight() + pad;
            canvas.translate(0, step);
            remaining -= step;
        }
        if (h.location != null && h.location.getHeight() <= remaining) {
            h.location.draw(canvas);
            int step = h.location.getHeight() + pad;
            canvas.translate(0, step);
            remaining -= step;
        }
        if (h.teacher != null && h.teacher.getHeight() <= remaining) h.teacher.draw(canvas);
        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                moved = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(event.getX() - downX) > touchSlop
                        || Math.abs(event.getY() - downY) > touchSlop) {
                    moved = true;
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!moved) {
                    handleTap(event.getX(), event.getY());
                    return true;
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                moved = true;
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void handleTap(float x, float y) {
        if (y < headerHeight) {
            if (x >= gutter) {
                int day = (int) ((x - gutter) / columnWidth) + 1;
                if (day < 1) day = 1;
                if (day > 7) day = 7;
                selectedDay = selectedDay == day ? 0 : day;
                invalidate();
            }
            return;
        }
        if (x < gutter) {
            int slot = (int) ((y - headerHeight) / rowHeight);
            if (slot >= 0 && slot < slotCount()) {
                selectedSlot = selectedSlot == slot ? -1 : slot;
                invalidate();
            }
            return;
        }
        for (Hit h : hits) {
            if (h.rect.contains(x, y)) {
                selectedDay = h.date.getDayOfWeek().getValue();
                selectedSlot = h.startRow;
                invalidate();
                performClick();
                if (listener != null) listener.onClick(h.course, h.session, h.date);
                return;
            }
        }
        int day = (int) ((x - gutter) / columnWidth) + 1;
        int slot = (int) ((y - headerHeight) / rowHeight);
        if (day >= 1 && day <= 7 && slot >= 0 && slot < slotCount()) {
            if (selectedDay == day && selectedSlot == slot) {
                selectedDay = 0;
                selectedSlot = -1;
            } else {
                selectedDay = day;
                selectedSlot = slot;
            }
            invalidate();
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
}
