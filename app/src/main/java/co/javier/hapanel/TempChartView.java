package co.javier.hapanel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Gráfica de líneas estilo apexcharts: curvas suaves, relleno en degradado, máximos y
 * mínimos marcados, leyenda con el valor actual y lectura al tocar.
 */
public class TempChartView extends View {

    public static class Series {
        public final String entityId, name;
        public final int color;
        long[] t = new long[0];   // milisegundos
        float[] v = new float[0];

        public Series(String entityId, String name, int color) {
            this.entityId = entityId;
            this.name = name;
            this.color = color;
        }
    }

    private final List<Series> series = new ArrayList<>();
    private String title = "";
    private int hours = 48;
    private long bucketMs = 30 * 60 * 1000L;
    private String message = "Cargando historial…";
    private float touchX = -1;

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint area = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint card = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final SimpleDateFormat hourFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dayFmt = new SimpleDateFormat("EEE", new Locale("es", "CO"));
    private final SimpleDateFormat tipFmt = new SimpleDateFormat("EEE HH:mm", new Locale("es", "CO"));

    public TempChartView(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        area.setStyle(Paint.Style.FILL);
        grid.setStyle(Paint.Style.STROKE);
        grid.setColor(Color.parseColor("#2C333B"));
        grid.setStrokeWidth(dp(1));
        card.setColor(Color.parseColor("#1A1F26"));
        // La sombra brillante de las líneas necesita dibujo por software
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                getResources().getDisplayMetrics());
    }

    /**
     * Configura desde el texto del diseño:
     * "Título | 48 | sensor.a = Nombre = #2979FF | sensor.b = Nombre = #D500F9"
     */
    public void configure(String args) {
        series.clear();
        String[] parts = args.split("\\|");
        if (parts.length > 0) title = parts[0].trim();
        if (parts.length > 1) {
            try {
                hours = Math.max(1, Integer.parseInt(parts[1].trim()));
            } catch (NumberFormatException ignored) { }
        }
        int[] fallback = {Color.parseColor("#2979FF"), Color.parseColor("#D500F9"),
                Color.parseColor("#FF9100"), Color.parseColor("#00E676"),
                Color.parseColor("#FF1744"), Color.parseColor("#FFEA00")};
        for (int i = 2; i < parts.length; i++) {
            String[] f = parts[i].split("=");
            String id = f[0].trim();
            if (id.isEmpty()) continue;
            String name = f.length > 1 ? f[1].trim() : id;
            int color = fallback[(i - 2) % fallback.length];
            if (f.length > 2) {
                try {
                    color = Color.parseColor(f[2].trim());
                } catch (IllegalArgumentException ignored) { }
            }
            series.add(new Series(id, name, color));
        }
        // Agrupa en promedios: 30 min para 48 h, proporcional para otros lapsos
        bucketMs = Math.max(5, hours * 60L / 96) * 60 * 1000L;
        invalidate();
    }

    public List<Series> getSeries() { return series; }
    public int getHours() { return hours; }

    public void setMessage(String m) {
        message = m;
        invalidate();
    }

    /** Carga los puntos de una serie (tiempos en ms) y los promedia por intervalos. */
    public void setData(Series s, List<Long> times, List<Float> values) {
        if (times.isEmpty()) {
            s.t = new long[0];
            s.v = new float[0];
            return;
        }
        List<Long> bt = new ArrayList<>();
        List<Float> bv = new ArrayList<>();
        long curBucket = -1;
        double sum = 0;
        int n = 0;
        for (int i = 0; i < times.size(); i++) {
            long t = times.get(i);
            long b = t / bucketMs;
            if (b != curBucket && n > 0) {
                bt.add(curBucket * bucketMs + bucketMs / 2);
                bv.add((float) (sum / n));
                sum = 0;
                n = 0;
            }
            curBucket = b;
            sum += values.get(i);
            n++;
        }
        if (n > 0) {
            bt.add(curBucket * bucketMs + bucketMs / 2);
            bv.add((float) (sum / n));
        }
        // El último punto: hora y valor más recientes reales
        bt.set(bt.size() - 1, times.get(times.size() - 1));
        bv.set(bv.size() - 1, values.get(values.size() - 1));
        s.t = new long[bt.size()];
        s.v = new float[bv.size()];
        for (int i = 0; i < bt.size(); i++) {
            s.t[i] = bt.get(i);
            s.v[i] = bv.get(i);
        }
        message = null;
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                touchX = e.getX();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                touchX = e.getX();
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                getParent().requestDisallowInterceptTouchEvent(false);
                touchX = -1;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        rect.set(0, 0, w, h);
        c.drawRoundRect(rect, dp(16), dp(16), card);

        float pad = dp(16);
        // Título
        text.setColor(Color.parseColor("#E8EAED"));
        text.setTextSize(sp(17));
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextAlign(Paint.Align.LEFT);
        c.drawText(title, pad, pad + sp(17), text);

        // Valores actuales (como show_states + colorize_states)
        float lx = pad;
        float ly = pad + sp(17) + dp(12) + sp(24);
        for (Series s : series) {
            if (s.v.length == 0) continue;
            String val = EntityUi.fmtNum(String.valueOf(s.v[s.v.length - 1])) + "°";
            text.setTextSize(sp(26));
            text.setTypeface(Typeface.DEFAULT_BOLD);
            text.setColor(s.color);
            c.drawText(val, lx, ly, text);
            float vw = text.measureText(val);
            text.setTextSize(sp(12));
            text.setTypeface(Typeface.DEFAULT);
            text.setColor(Color.parseColor("#9AA0A6"));
            c.drawText(s.name, lx, ly + sp(16), text);
            lx += Math.max(vw, text.measureText(s.name)) + dp(26);
        }

        float top = ly + sp(16) + dp(18);
        float left = pad + dp(30);
        float right = w - pad;
        float bottom = h - pad - sp(14) - dp(6);
        if (bottom - top < dp(40)) return;

        if (message != null) {
            text.setTextSize(sp(14));
            text.setColor(Color.parseColor("#9AA0A6"));
            text.setTextAlign(Paint.Align.CENTER);
            c.drawText(message, w / 2, (top + bottom) / 2, text);
            return;
        }

        long now = System.currentTimeMillis();
        long t0 = now - hours * 3600 * 1000L;
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (Series s : series)
            for (float v : s.v) {
                min = Math.min(min, v);
                max = Math.max(max, v);
            }
        if (min > max) {
            text.setTextAlign(Paint.Align.CENTER);
            text.setTextSize(sp(14));
            text.setColor(Color.parseColor("#9AA0A6"));
            c.drawText("Sin datos en las últimas " + hours + " h", w / 2, (top + bottom) / 2, text);
            return;
        }
        // Escala con 5 divisiones enteras
        float lo = (float) Math.floor(min - 1), hi = (float) Math.ceil(max + 1);
        float step = Math.max(1, (float) Math.ceil((hi - lo) / 5f));
        lo = (float) (Math.floor(lo / step) * step);
        hi = lo + step * 5;
        if (hi < max) hi = lo + step * 6;

        // Rejilla y etiquetas del eje Y
        text.setTextSize(sp(11));
        text.setTypeface(Typeface.DEFAULT);
        text.setColor(Color.parseColor("#80868B"));
        text.setTextAlign(Paint.Align.RIGHT);
        for (float v = lo; v <= hi + 0.01f; v += step) {
            float y = yOf(v, lo, hi, top, bottom);
            c.drawLine(left, y, right, y, grid);
            c.drawText(EntityUi.fmtNum(String.valueOf(v)) + "°", left - dp(6), y + sp(4), text);
        }
        // Etiquetas del eje X: cada 6 h; a medianoche, el día
        text.setTextAlign(Paint.Align.CENTER);
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(t0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        int stepH = hours <= 12 ? 2 : hours <= 24 ? 4 : 6;
        while (cal.get(Calendar.HOUR_OF_DAY) % stepH != 0) cal.add(Calendar.HOUR_OF_DAY, 1);
        while (cal.getTimeInMillis() <= now) {
            long t = cal.getTimeInMillis();
            if (t >= t0) {
                float x = xOf(t, t0, now, left, right);
                c.drawLine(x, top, x, bottom, grid);
                Date d = new Date(t);
                String label = cal.get(Calendar.HOUR_OF_DAY) == 0
                        ? cap(dayFmt.format(d)) : hourFmt.format(d);
                c.drawText(label, x, bottom + sp(14) + dp(4), text);
            }
            cal.add(Calendar.HOUR_OF_DAY, stepH);
        }

        // Series: relleno degradado + línea con brillo
        for (Series s : series) {
            if (s.v.length < 2) continue;
            buildPath(s, t0, now, lo, hi, left, right, top, bottom);
            // Relleno
            Path fillPath = new Path(path);
            float lastX = xOf(s.t[s.t.length - 1], t0, now, left, right);
            float firstX = xOf(s.t[0], t0, now, left, right);
            fillPath.lineTo(lastX, bottom);
            fillPath.lineTo(firstX, bottom);
            fillPath.close();
            area.setShader(new LinearGradient(0, top, 0, bottom,
                    withAlpha(s.color, 90), withAlpha(s.color, 0), Shader.TileMode.CLAMP));
            c.drawPath(fillPath, area);
            area.setShader(null);
            // Línea
            line.setColor(s.color);
            line.setStrokeWidth(dp(3));
            line.setShadowLayer(dp(6), 0, 0, withAlpha(s.color, 160));
            c.drawPath(path, line);
            line.clearShadowLayer();
        }

        // Máximos y mínimos (extremas)
        text.setTextSize(sp(11));
        text.setTypeface(Typeface.DEFAULT_BOLD);
        for (Series s : series) {
            if (s.v.length < 2) continue;
            int iMin = 0, iMax = 0;
            for (int i = 1; i < s.v.length; i++) {
                if (s.v[i] < s.v[iMin]) iMin = i;
                if (s.v[i] > s.v[iMax]) iMax = i;
            }
            drawExtreme(c, s, iMax, true, t0, now, lo, hi, left, right, top, bottom);
            drawExtreme(c, s, iMin, false, t0, now, lo, hi, left, right, top, bottom);
        }

        // Lectura al tocar (tooltip compartido)
        if (touchX >= left && touchX <= right) {
            long t = t0 + (long) ((touchX - left) / (right - left) * (now - t0));
            Paint vline = new Paint(grid);
            vline.setColor(Color.parseColor("#BDC1C6"));
            c.drawLine(touchX, top, touchX, bottom, vline);
            List<String> rows = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();
            for (Series s : series) {
                int i = nearest(s, t);
                if (i < 0) continue;
                float y = yOf(s.v[i], lo, hi, top, bottom);
                dot.setColor(s.color);
                c.drawCircle(xOf(s.t[i], t0, now, left, right), y, dp(5), dot);
                rows.add(s.name + ": " + EntityUi.fmtNum(String.valueOf(s.v[i])) + "°");
                colors.add(s.color);
            }
            String head = cap(tipFmt.format(new Date(t)));
            text.setTextSize(sp(13));
            text.setTypeface(Typeface.DEFAULT_BOLD);
            float bw = text.measureText(head);
            text.setTypeface(Typeface.DEFAULT);
            for (String r : rows) bw = Math.max(bw, text.measureText(r) + dp(14));
            float bh = sp(13) * 1.5f * (rows.size() + 1) + dp(10);
            float bx = touchX + dp(12);
            if (bx + bw + dp(16) > right) bx = touchX - dp(12) - bw - dp(16);
            rect.set(bx, top, bx + bw + dp(16), top + bh);
            Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
            box.setColor(Color.parseColor("#E6202124"));
            c.drawRoundRect(rect, dp(8), dp(8), box);
            text.setTextAlign(Paint.Align.LEFT);
            text.setColor(Color.WHITE);
            text.setTypeface(Typeface.DEFAULT_BOLD);
            float ty = top + dp(6) + sp(13);
            c.drawText(head, bx + dp(8), ty, text);
            text.setTypeface(Typeface.DEFAULT);
            for (int i = 0; i < rows.size(); i++) {
                ty += sp(13) * 1.5f;
                dot.setColor(colors.get(i));
                c.drawCircle(bx + dp(12), ty - sp(4), dp(4), dot);
                c.drawText(rows.get(i), bx + dp(22), ty, text);
            }
        }
    }

    private void drawExtreme(Canvas c, Series s, int i, boolean isMax, long t0, long now,
                             float lo, float hi, float left, float right, float top, float bottom) {
        float x = xOf(s.t[i], t0, now, left, right);
        float y = yOf(s.v[i], lo, hi, top, bottom);
        dot.setColor(Color.parseColor("#1A1F26"));
        c.drawCircle(x, y, dp(6), dot);
        dot.setColor(s.color);
        c.drawCircle(x, y, dp(4), dot);
        String label = EntityUi.fmtNum(String.valueOf(s.v[i])) + "°";
        float tw = text.measureText(label);
        float lx = Math.max(left, Math.min(right - tw - dp(8), x - tw / 2 - dp(4)));
        float ly = isMax ? y - dp(10) : y + dp(10) + sp(11);
        rect.set(lx, ly - sp(11) - dp(2), lx + tw + dp(8), ly + dp(3));
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(s.color);
        c.drawRoundRect(rect, dp(4), dp(4), bg);
        text.setColor(Color.WHITE);
        text.setTextAlign(Paint.Align.LEFT);
        c.drawText(label, lx + dp(4), ly, text);
    }

    /** Curva suave (Catmull-Rom convertida a Bézier). */
    private void buildPath(Series s, long t0, long now, float lo, float hi,
                           float left, float right, float top, float bottom) {
        path.reset();
        int n = s.v.length;
        float[] xs = new float[n], ys = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = xOf(s.t[i], t0, now, left, right);
            ys[i] = yOf(s.v[i], lo, hi, top, bottom);
        }
        path.moveTo(xs[0], ys[0]);
        for (int i = 0; i < n - 1; i++) {
            float x0 = i > 0 ? xs[i - 1] : xs[i], y0 = i > 0 ? ys[i - 1] : ys[i];
            float x3 = i + 2 < n ? xs[i + 2] : xs[i + 1], y3 = i + 2 < n ? ys[i + 2] : ys[i + 1];
            float c1x = xs[i] + (xs[i + 1] - x0) / 6f, c1y = ys[i] + (ys[i + 1] - y0) / 6f;
            float c2x = xs[i + 1] - (x3 - xs[i]) / 6f, c2y = ys[i + 1] - (y3 - ys[i]) / 6f;
            path.cubicTo(c1x, c1y, c2x, c2y, xs[i + 1], ys[i + 1]);
        }
    }

    private static int nearest(Series s, long t) {
        int best = -1;
        long bestD = Long.MAX_VALUE;
        for (int i = 0; i < s.t.length; i++) {
            long d = Math.abs(s.t[i] - t);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    private static float xOf(long t, long t0, long t1, float left, float right) {
        float f = (t - t0) / (float) (t1 - t0);
        return left + Math.max(0, Math.min(1, f)) * (right - left);
    }

    private static float yOf(float v, float lo, float hi, float top, float bottom) {
        return bottom - (v - lo) / (hi - lo) * (bottom - top);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
