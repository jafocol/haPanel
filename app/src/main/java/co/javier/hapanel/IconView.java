package co.javier.hapanel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Iconos dibujados a mano (no dependen de las fuentes de emoji de Android 5). */
public class IconView extends View {

    // Controles de música
    public static final int PLAY = 1, PAUSE = 2, PREV = 3, NEXT = 4,
            VOL_DOWN = 5, VOL_UP = 6, POWER = 7, PLAY_PAUSE = 8, RADIO = 9, PLAYLIST = 10, SHUFFLE = 11;
    // Luces
    public static final int LAMP = 0, CHANDELIER = 20, FLUSH = 21, GLOBE = 22, TABLE = 23,
            DESK = 24, WALL = 25, LANTERN = 26, STAIRS = 27, RECESSED = 28, PATH = 29,
            MOTION = 30, GRILL = 31;

    /** Nombre usado en el diseño ("| techo") → tipo de icono. -1 si no es una luz. */
    public static int lightType(String name) {
        if (name == null) return -1;
        switch (name) {
            case "lampara": case "lámpara": case "colgante": case "lamp": return LAMP;
            case "techo": case "arana": case "araña": return CHANDELIER;
            case "plafon": case "plafón": return FLUSH;
            case "globo": case "habitacion": case "habitación": return GLOBE;
            case "mesa": case "mesita": return TABLE;
            case "escritorio": return DESK;
            case "pared": case "aplique": return WALL;
            case "farol": case "balcon": case "balcón": return LANTERN;
            case "escalera": return STAIRS;
            case "empotrada": case "spot": return RECESSED;
            case "camino": case "salida": return PATH;
            case "movimiento": case "corredor": return MOTION;
            case "parrilla": case "bbq": return GRILL;
            default: return -1;
        }
    }

    private int type;
    private boolean on;
    private int color = Color.WHITE;
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private static final int BULB_ON = Color.parseColor("#FFF3C4");
    private static final int BULB_OFF = Color.parseColor("#5F6368");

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
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = getHeight() - getPaddingTop() - getPaddingBottom();
        float s = Math.min(w, h) / 100f; // dibujo en una caja de 100 x 100
        c.save();
        c.translate(getPaddingLeft() + (w - 100 * s) / 2f, getPaddingTop() + (h - 100 * s) / 2f);
        c.scale(s, s);
        stroke.setPathEffect(null);
        fill.setShader(null);
        stroke.setColor(color);
        fill.setColor(color);
        stroke.setStrokeWidth(7);
        switch (type) {
            case PLAY: drawPlay(c, 34); break;
            case PAUSE: drawPause(c); break;
            case PLAY_PAUSE: if (on) drawPause(c); else drawPlay(c, 34); break;
            case PREV: drawSkip(c, false); break;
            case NEXT: drawSkip(c, true); break;
            case VOL_DOWN: drawSpeaker(c, 1); break;
            case VOL_UP: drawSpeaker(c, 2); break;
            case POWER: drawPower(c); break;
            case RADIO: drawRadio(c); break;
            case PLAYLIST: drawPlaylist(c); break;
            case SHUFFLE: drawShuffle(c); break;
            default: drawLight(c); break;
        }
        c.restore();
    }

    // ------------------------------------------------------------------ luces

    private int body() {
        return on ? Color.parseColor("#3A2A0A") : Color.parseColor("#9AA0A6");
    }

    /** Resplandor circular amarillo detrás de una fuente de luz. */
    private void glow(Canvas c, float cx, float cy, float r) {
        if (!on) return;
        fill.setShader(new RadialGradient(cx, cy, r,
                Color.argb(200, 255, 248, 200), Color.argb(0, 255, 248, 200),
                Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, fill);
        fill.setShader(null);
    }

    /** Cono de luz hacia abajo desde (x1..x2, y) hasta el borde inferior. */
    private void cone(Canvas c, float x1, float x2, float y, float spread) {
        if (!on) return;
        path.reset();
        path.moveTo(x1, y);
        path.lineTo(x2, y);
        path.lineTo(x2 + spread, 100);
        path.lineTo(x1 - spread, 100);
        path.close();
        fill.setShader(new android.graphics.LinearGradient(0, y, 0, 100,
                Color.argb(150, 255, 248, 200), Color.argb(0, 255, 248, 200),
                Shader.TileMode.CLAMP));
        c.drawPath(path, fill);
        fill.setShader(null);
    }

    private void bulb(Canvas c, float cx, float cy, float r) {
        fill.setColor(on ? BULB_ON : BULB_OFF);
        c.drawCircle(cx, cy, r, fill);
    }

    private void rays(Canvas c, float cx, float cy, float r1, float r2, int count, float from, float to) {
        if (!on) return;
        stroke.setColor(Color.parseColor("#FFF8E1"));
        stroke.setStrokeWidth(3.5f);
        for (int i = 0; i < count; i++) {
            double a = Math.toRadians(from + (to - from) * i / Math.max(1, count - 1));
            c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                    cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, stroke);
        }
    }

    private void drawLight(Canvas c) {
        int b = body();
        stroke.setColor(b);
        fill.setColor(b);
        switch (type) {
            case CHANDELIER: {
                cone(c, 14, 86, 52, 8);
                stroke.setStrokeWidth(4);
                c.drawLine(22, 8, 78, 8, stroke);
                float[] xs = {24, 50, 76};
                for (float x : xs) {
                    stroke.setColor(b);
                    stroke.setStrokeWidth(3);
                    c.drawLine(x, 8, x, 30, stroke);
                    glow(c, x, 50, 16);
                    fill.setColor(b);
                    path.reset();
                    path.moveTo(x - 13, 48);
                    path.cubicTo(x - 13, 30, x + 13, 30, x + 13, 48);
                    path.close();
                    c.drawPath(path, fill);
                    bulb(c, x, 51, 5);
                }
                break;
            }
            case FLUSH: {
                cone(c, 20, 80, 46, 10);
                stroke.setStrokeWidth(4);
                c.drawLine(10, 20, 90, 20, stroke);
                glow(c, 50, 40, 34);
                fill.setColor(on ? BULB_ON : b);
                rect.set(18, 4, 82, 48);
                c.drawArc(rect, 0, 180, true, fill);
                stroke.setColor(b);
                stroke.setStrokeWidth(4);
                c.drawArc(rect, 0, 180, true, stroke);
                rays(c, 50, 30, 26, 36, 5, 40, 140);
                break;
            }
            case GLOBE: {
                stroke.setStrokeWidth(3.5f);
                c.drawLine(50, 0, 50, 26, stroke);
                rect.set(42, 22, 58, 32);
                c.drawRoundRect(rect, 3, 3, fill);
                glow(c, 50, 58, 44);
                fill.setColor(on ? BULB_ON : Color.parseColor("#3C4043"));
                c.drawCircle(50, 58, 25, fill);
                stroke.setColor(b);
                stroke.setStrokeWidth(4);
                c.drawCircle(50, 58, 25, stroke);
                // Filamento
                stroke.setColor(on ? Color.parseColor("#FFB300") : b);
                stroke.setStrokeWidth(3);
                path.reset();
                path.moveTo(42, 60);
                path.quadTo(46, 50, 50, 60);
                path.quadTo(54, 50, 58, 60);
                c.drawPath(path, stroke);
                break;
            }
            case TABLE: {
                cone(c, 26, 74, 56, 6);
                glow(c, 50, 56, 26);
                fill.setColor(b);
                path.reset();
                path.moveTo(32, 18);
                path.lineTo(68, 18);
                path.lineTo(80, 56);
                path.lineTo(20, 56);
                path.close();
                c.drawPath(path, fill);
                stroke.setStrokeWidth(5);
                c.drawLine(50, 56, 50, 84, stroke);
                rect.set(30, 82, 70, 94);
                c.drawOval(rect, fill);
                break;
            }
            case DESK: {
                // Base y brazo articulado
                rect.set(14, 86, 48, 96);
                c.drawRoundRect(rect, 4, 4, fill);
                stroke.setStrokeWidth(5);
                c.drawLine(30, 88, 40, 56, stroke);
                c.drawLine(40, 56, 62, 34, stroke);
                fill.setColor(b);
                c.drawCircle(40, 56, 5, fill);
                // Cabeza inclinada
                c.save();
                c.rotate(35, 70, 36);
                if (on) {
                    path.reset();
                    path.moveTo(60, 44);
                    path.lineTo(82, 44);
                    path.lineTo(100, 110);
                    path.lineTo(44, 110);
                    path.close();
                    fill.setShader(new android.graphics.LinearGradient(0, 44, 0, 100,
                            Color.argb(160, 255, 248, 200), Color.argb(0, 255, 248, 200),
                            Shader.TileMode.CLAMP));
                    c.drawPath(path, fill);
                    fill.setShader(null);
                }
                fill.setColor(b);
                path.reset();
                path.moveTo(62, 26);
                path.lineTo(78, 26);
                path.lineTo(86, 44);
                path.lineTo(56, 44);
                path.close();
                c.drawPath(path, fill);
                bulb(c, 71, 46, 5);
                c.restore();
                break;
            }
            case WALL: {
                glow(c, 50, 50, 46);
                rect.set(22, 24, 78, 76);
                c.drawRoundRect(rect, 26, 26, fill);
                fill.setColor(on ? BULB_ON : Color.parseColor("#3C4043"));
                rect.set(30, 32, 70, 68);
                c.drawOval(rect, fill);
                stroke.setColor(b);
                stroke.setStrokeWidth(3);
                c.drawLine(30, 44, 70, 44, stroke);
                c.drawLine(28, 50, 72, 50, stroke);
                c.drawLine(30, 56, 70, 56, stroke);
                c.drawLine(50, 32, 50, 68, stroke);
                break;
            }
            case LANTERN: {
                stroke.setStrokeWidth(4);
                c.drawLine(12, 14, 12, 40, stroke);
                c.drawLine(12, 22, 40, 22, stroke);
                c.drawLine(40, 22, 40, 30, stroke);
                glow(c, 50, 54, 36);
                fill.setColor(b);
                path.reset();
                path.moveTo(26, 34);
                path.lineTo(74, 34);
                path.lineTo(50, 22);
                path.close();
                c.drawPath(path, fill);
                fill.setColor(on ? BULB_ON : Color.parseColor("#3C4043"));
                rect.set(32, 34, 68, 76);
                c.drawRect(rect, fill);
                stroke.setColor(b);
                stroke.setStrokeWidth(4);
                c.drawRect(rect, stroke);
                c.drawLine(50, 34, 50, 76, stroke);
                fill.setColor(b);
                rect.set(26, 76, 74, 84);
                c.drawRoundRect(rect, 2, 2, fill);
                break;
            }
            case STAIRS: {
                // Escalones macizos con pasamanos; encendida: tira LED bajo cada huella
                float[][] steps = {{6, 78, 30, 96}, {30, 60, 54, 96}, {54, 42, 78, 96}, {78, 24, 96, 96}};
                if (on) {
                    for (float[] st : steps) {
                        fill.setShader(new android.graphics.LinearGradient(0, st[1], 0, st[1] + 14,
                                Color.argb(220, 255, 236, 150), Color.argb(0, 255, 236, 150),
                                Shader.TileMode.CLAMP));
                        rect.set(st[0], st[1], st[2], st[1] + 14);
                        c.drawRect(rect, fill);
                    }
                    fill.setShader(null);
                }
                fill.setColor(b);
                for (float[] st : steps) {
                    rect.set(st[0] + 1, st[1] + 4, st[2] - 1, st[3]);
                    c.drawRect(rect, fill);
                }
                // Borde LED de cada escalón
                fill.setColor(on ? BULB_ON : BULB_OFF);
                for (float[] st : steps) {
                    rect.set(st[0] + 1, st[1], st[2] - 1, st[1] + 4);
                    c.drawRoundRect(rect, 2, 2, fill);
                }
                // Pasamanos con postes
                stroke.setColor(b);
                stroke.setStrokeWidth(4);
                c.drawLine(10, 52, 90, 4, stroke);
                c.drawLine(18, 78, 18, 47, stroke);
                c.drawLine(66, 42, 66, 18, stroke);
                break;
            }
            case RECESSED: {
                float[] xs = {22, 50, 78};
                for (float x : xs) cone(c, x - 7, x + 7, 26, 6);
                stroke.setStrokeWidth(4);
                c.drawLine(6, 20, 94, 20, stroke);
                for (float x : xs) {
                    fill.setColor(b);
                    rect.set(x - 9, 20, x + 9, 27);
                    c.drawRoundRect(rect, 2, 2, fill);
                    fill.setColor(on ? BULB_ON : BULB_OFF);
                    rect.set(x - 6, 25, x + 6, 29);
                    c.drawOval(rect, fill);
                }
                break;
            }
            case PATH: {
                // Luces del camino
                float[] xs = {16, 50, 84};
                for (float x : xs) glow(c, x, 86, 13);
                stroke.setStrokeWidth(3);
                stroke.setPathEffect(new DashPathEffect(new float[]{8, 6}, 0));
                c.drawLine(4, 94, 96, 94, stroke);
                stroke.setPathEffect(null);
                for (float x : xs) {
                    fill.setColor(on ? BULB_ON : BULB_OFF);
                    c.drawCircle(x, 86, 4, fill);
                }
                drawWalker(c, b, 0);
                // Flecha de salida
                stroke.setColor(b);
                stroke.setStrokeWidth(5);
                c.drawLine(74, 30, 92, 30, stroke);
                c.drawLine(84, 22, 92, 30, stroke);
                c.drawLine(84, 38, 92, 30, stroke);
                break;
            }
            case MOTION: {
                glow(c, 46, 50, 44);
                drawWalker(c, b, -8);
                stroke.setColor(b);
                stroke.setStrokeWidth(4);
                rect.set(56, 22, 84, 62);
                c.drawArc(rect, -50, 100, false, stroke);
                rect.set(60, 12, 98, 72);
                c.drawArc(rect, -50, 100, false, stroke);
                break;
            }
            case GRILL: {
                if (on) {
                    fill.setColor(Color.parseColor("#FF9100"));
                    for (int i = 0; i < 3; i++) {
                        float x = 34 + i * 16;
                        path.reset();
                        path.moveTo(x - 6, 40);
                        path.quadTo(x - 8, 26, x, 14);
                        path.quadTo(x + 8, 26, x + 6, 40);
                        path.close();
                        c.drawPath(path, fill);
                    }
                    fill.setColor(Color.parseColor("#FFEA00"));
                    for (int i = 0; i < 3; i++) {
                        float x = 34 + i * 16;
                        c.drawCircle(x, 34, 4, fill);
                    }
                }
                stroke.setColor(b);
                stroke.setStrokeWidth(4);
                c.drawLine(16, 44, 84, 44, stroke);
                fill.setColor(b);
                rect.set(18, 26, 82, 72);
                c.drawArc(rect, 0, 180, true, fill);
                stroke.setStrokeWidth(4);
                c.drawLine(34, 70, 26, 94, stroke);
                c.drawLine(66, 70, 74, 94, stroke);
                break;
            }
            default: { // LAMP: lámpara colgante
                cone(c, 24, 76, 62, 20);
                stroke.setStrokeWidth(3.5f);
                c.drawLine(50, 0, 50, 24, stroke);
                rect.set(43, 22, 57, 31);
                c.drawRoundRect(rect, 3, 3, fill);
                path.reset();
                path.moveTo(18, 62);
                path.cubicTo(18, 36, 82, 36, 82, 62);
                path.close();
                c.drawPath(path, fill);
                stroke.setStrokeWidth(4);
                c.drawLine(16, 62, 84, 62, stroke);
                glow(c, 50, 67, 18);
                bulb(c, 50, 67, on ? 10 : 8);
                rays(c, 50, 67, 16, 26, 3, 60, 120);
                break;
            }
        }
    }

    private void drawWalker(Canvas c, int b, float dx) {
        stroke.setColor(b);
        fill.setColor(b);
        stroke.setStrokeWidth(6);
        c.drawCircle(46 + dx, 16, 7, fill);
        c.drawLine(44 + dx, 26, 38 + dx, 50, stroke);
        c.drawLine(38 + dx, 50, 28 + dx, 72, stroke);
        c.drawLine(38 + dx, 50, 52 + dx, 70, stroke);
        c.drawLine(43 + dx, 32, 30 + dx, 42, stroke);
        c.drawLine(43 + dx, 32, 56 + dx, 40, stroke);
    }

    // ------------------------------------------------------------------ música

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

    /** Aleatorio: dos flechas cruzadas. */
    private void drawShuffle(Canvas c) {
        stroke.setStrokeWidth(6);
        path.reset();
        path.moveTo(12, 30);
        path.lineTo(30, 30);
        path.cubicTo(50, 30, 50, 70, 70, 70);
        path.lineTo(84, 70);
        c.drawPath(path, stroke);
        path.reset();
        path.moveTo(12, 70);
        path.lineTo(30, 70);
        path.cubicTo(50, 70, 50, 30, 70, 30);
        path.lineTo(84, 30);
        c.drawPath(path, stroke);
        // Puntas
        c.drawLine(84, 30, 74, 20, stroke);
        c.drawLine(84, 30, 74, 40, stroke);
        c.drawLine(84, 70, 74, 60, stroke);
        c.drawLine(84, 70, 74, 80, stroke);
    }

    /** Lista de reproducción: renglones y una nota musical. */
    private void drawPlaylist(Canvas c) {
        stroke.setStrokeWidth(6);
        c.drawLine(12, 22, 62, 22, stroke);
        c.drawLine(12, 40, 62, 40, stroke);
        c.drawLine(12, 58, 44, 58, stroke);
        c.drawLine(12, 76, 44, 76, stroke);
        fill.setColor(color);
        c.drawCircle(66, 78, 11, fill);
        stroke.setStrokeWidth(5);
        c.drawLine(76, 78, 76, 32, stroke);
        c.drawLine(76, 32, 90, 40, stroke);
    }

    /** Radio con antena, parlante y dial. */
    private void drawRadio(Canvas c) {
        stroke.setStrokeWidth(4);
        c.drawLine(30, 34, 70, 10, stroke);
        fill.setColor(color);
        c.drawCircle(70, 10, 4, fill);
        stroke.setStrokeWidth(5);
        rect.set(10, 34, 90, 86);
        c.drawRoundRect(rect, 10, 10, stroke);
        // Parlante
        c.drawCircle(34, 60, 13, stroke);
        c.drawCircle(34, 60, 4, fill);
        // Dial y botones
        rect.set(56, 46, 80, 56);
        c.drawRoundRect(rect, 2, 2, stroke);
        c.drawCircle(62, 72, 4, fill);
        c.drawCircle(76, 72, 4, fill);
    }

    private void drawPower(Canvas c) {
        stroke.setStrokeWidth(7);
        rect.set(22, 24, 78, 80);
        c.drawArc(rect, -60, 300, false, stroke);
        c.drawLine(50, 14, 50, 48, stroke);
    }
}
