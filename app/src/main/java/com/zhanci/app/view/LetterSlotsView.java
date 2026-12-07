package com.zhanci.app.view;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import com.zhanci.app.R;
import com.zhanci.app.util.Ui;

import java.util.ArrayList;
import java.util.List;

public class LetterSlotsView extends View {

    private final Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<RectF> slotRects = new ArrayList<>();
    private final List<Integer> charIndexes = new ArrayList<>();
    private String word = "";
    private String typed = "";
    private float cellWidth;
    private float cellHeight;
    private float gap;
    private float rowGap;
    private int measuredHeight;
    private float density;

    public LetterSlotsView(Context context) {
        super(context);
        init();
    }

    public LetterSlotsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        boxPaint.setColor(Ui.color(getContext(), R.color.surface));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(density * 1.2f);
        borderPaint.setColor(Ui.color(getContext(), R.color.stroke));
        textPaint.setColor(Ui.color(getContext(), R.color.text_primary));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        gap = density * 5f;
        rowGap = density * 8f;
        cellHeight = density * 44f;
    }

    public void setWord(String value) {
        word = value == null ? "" : value.toLowerCase();
        typed = "";
        buildLayout(getWidth());
        requestLayout();
        invalidate();
    }

    public void setTyped(String value) {
        typed = value == null ? "" : value;
        if (typed.length() > word.length()) {
            typed = typed.substring(0, word.length());
        }
        invalidate();
    }

    public String typed() {
        return typed;
    }

    public String word() {
        return word;
    }

    private void buildLayout(int width) {
        slotRects.clear();
        charIndexes.clear();
        int n = word.length();
        if (n == 0) {
            measuredHeight = (int) (cellHeight + density * 4);
            return;
        }
        int available = width > 0 ? width : (int) (density * 320);
        float maxCell = density * 34f;
        float minCell = density * 21f;
        float single = (available - gap * (n - 1)) / n;
        int rows;
        int perRow;
        float cell;
        if (single >= minCell) {
            rows = 1;
            perRow = n;
            cell = Math.min(maxCell, single);
        } else {
            rows = 2;
            perRow = (n + 1) / 2;
            cell = Math.min(maxCell, (available - gap * (perRow - 1)) / perRow);
            if (cell < density * 14f) {
                cell = Math.max(density * 12f, (available - gap * (perRow - 1)) / perRow);
            }
        }
        cellWidth = cell;
        float rowWidth = perRow * cell + (perRow - 1) * gap;
        float startX = (available - rowWidth) / 2f;
        measuredHeight = (int) (rows * cellHeight + (rows - 1) * rowGap + density * 4);
        for (int i = 0; i < n; i++) {
            int row = i / perRow;
            int col = i % perRow;
            int countInRow = Math.min(perRow, n - row * perRow);
            float rowW = countInRow * cell + (countInRow - 1) * gap;
            float left = (available - rowW) / 2f + col * (cell + gap);
            float top = row * (cellHeight + rowGap) + density * 2;
            slotRects.add(new RectF(left, top, left + cell, top + cellHeight));
            charIndexes.add(i);
        }
        textPaint.setTextSize(Math.min(density * 20f, cellHeight * 0.44f));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            width = (int) (density * 320);
        }
        buildLayout(width);
        setMeasuredDimension(width, measuredHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (int i = 0; i < slotRects.size(); i++) {
            RectF r = slotRects.get(i);
            float radius = density * 9f;
            boxPaint.setColor(Ui.color(getContext(), R.color.surface));
            canvas.drawRoundRect(r, radius, radius, boxPaint);
            boolean next = typed.length() == i;
            borderPaint.setStrokeWidth(next ? density * 2f : density * 1.2f);
            borderPaint.setColor(next ? Ui.color(getContext(), R.color.brand)
                    : Ui.color(getContext(), R.color.stroke));
            canvas.drawRoundRect(r, radius, radius, borderPaint);
            if (i < typed.length()) {
                textPaint.setColor(Ui.color(getContext(), R.color.text_primary));
                String ch = String.valueOf(typed.charAt(i));
                float cx = r.centerX();
                float cy = r.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f;
                canvas.drawText(ch, cx, cy, textPaint);
            } else {
                Paint dot = borderPaint;
                int oldColor = dot.getColor();
                dot.setStyle(Paint.Style.FILL);
                dot.setColor(Ui.color(getContext(), R.color.stroke));
                float cy = r.centerY();
                canvas.drawCircle(r.centerX(), cy, density * 2f, dot);
                dot.setStyle(Paint.Style.STROKE);
                dot.setColor(oldColor);
            }
        }
    }

    public void shake() {
        ObjectAnimator.ofFloat(this, "translationX", 0f, -density * 8f,
                density * 8f, -density * 5f, density * 5f, 0f)
                .setDuration(300L).start();
    }
}
