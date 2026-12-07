package com.zhanci.app.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.zhanci.app.R;
import com.zhanci.app.util.Ui;

public class HeatmapView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private int[] counts = new int[0];

    public HeatmapView(Context context) {
        super(context);
        init();
    }

    public HeatmapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint.setStyle(Paint.Style.FILL);
        setContentDescription("近五周学习记录");
    }

    public void setCounts(int[] data) {
        counts = data == null ? new int[0] : data;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int cols = 7;
        int rows = 5;
        float gap = Ui.dp(getContext(), 5);
        float padding = Ui.dp(getContext(), 2);
        float cell = Math.min(
                (getWidth() - padding * 2 - gap * (cols - 1)) / cols,
                (getHeight() - padding * 2 - gap * (rows - 1)) / rows);
        float gridWidth = cell * cols + gap * (cols - 1);
        float gridHeight = cell * rows + gap * (rows - 1);
        float startX = (getWidth() - gridWidth) / 2f;
        float startY = (getHeight() - gridHeight) / 2f;
        int total = cols * rows;
        for (int i = 0; i < total; i++) {
            int row = i / cols;
            int col = i % cols;
            float left = startX + col * (cell + gap);
            float top = startY + row * (cell + gap);
            rect.set(left, top, left + cell, top + cell);
            paint.setColor(colorFor(i < counts.length ? counts[i] : 0));
            float radius = Ui.dp(getContext(), 4);
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
    }

    private int colorFor(int count) {
        int res;
        if (count <= 0) {
            res = R.color.heat_empty;
        } else if (count < 5) {
            res = R.color.heat_1;
        } else if (count < 10) {
            res = R.color.heat_2;
        } else if (count < 20) {
            res = R.color.heat_3;
        } else {
            res = R.color.heat_4;
        }
        return Ui.color(getContext(), res);
    }
}
