package br.zecnero.miner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Gráfico de linha simples do histórico recente de velocidade (H/s),
 * desenhado com Canvas, sem biblioteca externa. Linha Seam Orange com
 * preenchimento translúcido abaixo, como no poster do app.
 */
public class HashrateChartView extends View {

    private final List<Double> samples = new ArrayList<>();
    private boolean dimmed = false;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public HashrateChartView(Context context) { super(context); init(); }
    public HashrateChartView(Context context, AttributeSet attrs) {
        super(context, attrs); init();
    }
    public HashrateChartView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle); init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        linePaint.setColor(0xFFF26822);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.5f * density);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        fillPaint.setColor(0x33F26822);
        fillPaint.setStyle(Paint.Style.FILL);
        gridPaint.setColor(0xFF3A3A3A);
        gridPaint.setStrokeWidth(1f * density);
        dotPaint.setColor(0xFFF26822);
        dotPaint.setStyle(Paint.Style.FILL);
    }

    /** Atualiza as amostras; dimmed=true esmaece (minerador parado). */
    public void setSamples(List<Double> values, boolean dimmed) {
        samples.clear();
        if (values != null) samples.addAll(values);
        this.dimmed = dimmed;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        float pad = 6f * getResources().getDisplayMetrics().density;
        float top = pad;
        float bottom = h - pad;
        float left = pad;
        float right = w - pad;

        // Linhas de grade horizontais suaves.
        for (int i = 0; i <= 2; i++) {
            float y = top + (bottom - top) * i / 2f;
            canvas.drawLine(left, y, right, y, gridPaint);
        }
        if (samples.size() < 2) return;

        double max = 0;
        for (double v : samples) if (v > max) max = v;
        if (max <= 0) return;
        max *= 1.15; // respiro no topo

        int alpha = dimmed ? 90 : 255;
        linePaint.setAlpha(alpha);
        fillPaint.setAlpha(dimmed ? 18 : 51);
        dotPaint.setAlpha(alpha);

        Path line = new Path();
        Path fill = new Path();
        float lastX = left, lastY = bottom;
        for (int i = 0; i < samples.size(); i++) {
            float x = left + (right - left) * i / (float) (samples.size() - 1);
            float y = bottom - (float) (samples.get(i) / max) * (bottom - top);
            if (i == 0) {
                line.moveTo(x, y);
                fill.moveTo(x, bottom);
                fill.lineTo(x, y);
            } else {
                line.lineTo(x, y);
                fill.lineTo(x, y);
            }
            lastX = x;
            lastY = y;
        }
        fill.lineTo(lastX, bottom);
        fill.close();
        canvas.drawPath(fill, fillPaint);
        canvas.drawPath(line, linePaint);
        canvas.drawCircle(lastX, lastY,
                4f * getResources().getDisplayMetrics().density, dotPaint);
        // Restaura alfas para o próximo desenho.
        linePaint.setAlpha(255);
        dotPaint.setAlpha(255);
        fillPaint.setColor(Color.argb(51, 242, 104, 34));
    }
}
