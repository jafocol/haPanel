package co.javier.hapanel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Iconos dibujados a mano (no dependen de las fuentes de emoji de Android 5). */
public class IconView extends View {

    public static final int LAMP = 0, PLAY = 1, PAUSE = 2, PREV = 3, NEXT = 4,
            VOL_DOWN = 5, VOL_UP = 6, POWER = 7, PLAY_PAUSE = 8;

    private int type;
    private boolean on;
    private int color = Color.WHITE;
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    public IconView(Context c, int type) {
        super(c);
        this.type = type;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
    }

    public void setType(int type) {
        if (this.type != type) { this.type = type; invalidate(); }
    }

    public void setOn(boolean on) {
        if (this.on != on) { this.on = on; invalidate(); }
    }

    public void setColor(int color) {
        if (this.color != color) { this.color = color; invalidate(); }
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h) / 100f; // dibujo en una caja de 100 x 100
        c.save();
        c.translate((w - 100 * s) / 2f, (h - 100 * s) / 2f);
        c.scale(s, s);
        stroke.setColor(color);
        fill.setColor(color);
        stroke.setStrokeWidth(7);
        switch (type) {
            case LAMP: drawLamp(c); break;
            case PLAY: drawPlay(c, 34); break;
            case PAUSE: drawPause(c); break;
            case PLAY_PAUSE: if (on) drawPause(c); else drawPlay(c, 34); break;
            case PREV: drawSkip(c, false); break;
            case NEXT: drawSkip(c, true); break;
            case VOL_DOWN: drawSpeaker(c, 1); break;
            case VOL_UP: drawSpeaker(c, 2); break;
            case POWER: drawPower(c); break;
            default: break;
        }
        c.restore();
    }

    /** Lámpara colgante de techo; encendida: bombillo brillante, cono de luz y rayos. */
    private void drawLamp(Canvas c) {
        int body = on ? Color.parseColor("#3A2A0A") : Color.parseColor("#9AA0A6");
        if (on) {
            // Cono de luz
            path.reset();
            path.moveTo(24, 62);
            path.lineTo(76, 62);
            path.lineTo(96, 100);
            path.lineTo(4, 100);
            path.close();
            fill.setShader(new RadialGradient(50, 64, 50,
                    Color.argb(150, 255, 250, 210), Color.argb(0, 255, 250, 210),
                    Shader.TileMode.CLAMP));
            c.drawPath(path, fill);
            fill.setShader(null);
        }
        // Cable y florón
        stroke.setColor(body);
        stroke.setStrokeWidth(3.5f);
        c.drawLine(50, 0, 50, 24, stroke);
        fill.setColor(body);
        rect.set(43, 22, 57, 31);
        c.drawRoundRect(rect, 3, 3, fill);
        // Pantalla (domo)
        path.reset();
        path.moveTo(18, 62);
        path.cubicTo(18, 36, 82, 36, 82, 62);
        path.close();
        c.drawPath(path, fill);
        // Borde inferior
        stroke.setStrokeWidth(4);
        c.drawLine(16, 62, 84, 62, stroke);
        // Bombillo
        if (on) {
            fill.setShader(new RadialGradient(50, 67, 16,
                    Color.WHITE, Color.parseColor("#FFE082"), Shader.TileMode.CLAMP));
            c.drawCircle(50, 67, 10, fill);
            fill.setShader(null);
            stroke.setColor(Color.parseColor("#FFF8E1"));
            stroke.setStrokeWidth(3.5f);
            c.drawLine(50, 82, 50, 92, stroke);
            c.drawLine(36, 78, 29, 86, stroke);
            c.drawLine(64, 78, 71, 86, stroke);
        } else {
            fill.setColor(Color.parseColor("#5F6368"));
            c.drawCircle(50, 66, 8, fill);
        }
        fill.setColor(color);
        stroke.setColor(color);
    }

    private void drawPlay(Canvas c, float left) {
        path.reset();
        path.moveTo(left, 22);
        path.lineTo(left + 44, 50);
        path.lineTo(left, 78);
        path.close();
        stroke.setStrokeWidth(6);
        c.drawPath(path, fill);
        c.drawPath(path, stroke);
    }

    private void drawPause(Canvas c) {
        rect.set(30, 22, 44, 78);
        c.drawRoundRect(rect, 4, 4, fill);
        rect.set(56, 22, 70, 78);
        c.drawRoundRect(rect, 4, 4, fill);
    }

    private void drawSkip(Canvas c, boolean next) {
        c.save();
        if (!next) c.scale(-1, 1, 50, 50);
        path.reset();
        path.moveTo(26, 26);
        path.lineTo(62, 50);
        path.lineTo(26, 74);
        path.close();
        stroke.setStrokeWidth(5);
        c.drawPath(path, fill);
        c.drawPath(path, stroke);
        rect.set(66, 26, 76, 74);
        c.drawRoundRect(rect, 3, 3, fill);
        c.restore();
    }

    private void drawSpeaker(Canvas c, int waves) {
        path.reset();
        path.moveTo(16, 40);
        path.lineTo(32, 40);
        path.lineTo(50, 24);
        path.lineTo(50, 76);
        path.lineTo(32, 60);
        path.lineTo(16, 60);
        path.close();
        stroke.setStrokeWidth(5);
        c.drawPath(path, fill);
        c.drawPath(path, stroke);
        stroke.setStrokeWidth(6);
        rect.set(44, 34, 72, 66);
        c.drawArc(rect, -50, 100, false, stroke);
        if (waves > 1) {
            rect.set(42, 20, 90, 80);
            c.drawArc(rect, -50, 100, false, stroke);
        }
    }

    private void drawPower(Canvas c) {
        stroke.setStrokeWidth(7);
        rect.set(22, 24, 78, 80);
        c.drawArc(rect, -60, 300, false, stroke);
        c.drawLine(50, 14, 50, 48, stroke);
    }
}
