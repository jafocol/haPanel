package co.javier.hapanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class MainActivity extends Activity implements HaClient.Listener {

    static final int BG = Color.parseColor("#111418");
    static final int TILE_OFF = Color.parseColor("#1E242B");
    static final int TILE_ON = Color.parseColor("#F2A93B");
    static final int TILE_ALERT = Color.parseColor("#E8655A");
    static final int TEXT = Color.parseColor("#E8EAED");
    static final int TEXT_DIM = Color.parseColor("#9AA0A6");
    static final int ACCENT = Color.parseColor("#8AB4F8");

    private static final long CAMERA_REFRESH_MS = 10000;

    private HaClient ha;
    private CameraLoader cams;
    private final Map<String, JSONObject> states = new HashMap<>();
    /** Baldosas por entidad (una entidad puede salir más de una vez). */
    private final Map<String, List<Tile>> tiles = new HashMap<>();
    private final List<Tile> cameraTiles = new ArrayList<>();
    private final List<ChartHolder> charts = new ArrayList<>();
    private final List<FrigateHolder> frigates = new ArrayList<>();
    private final List<PresetHolder> presets = new ArrayList<>();
    private final List<MusicHolder> musics = new ArrayList<>();

    private LinearLayout content, tabBar;
    private ScrollView scroll;
    private final List<LinearLayout> tabPages = new ArrayList<>();
    private final List<TextView> tabButtons = new ArrayList<>();
    private int currentTab = 0;
    private TextView clock, date, status, weatherIcon, weatherText;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("h:mm", Locale.US);
    private TextView ampm, place;
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("EEEE d 'de' MMMM", new Locale("es", "CO"));
    private String builtLayout = null;
    private int builtColumns = -1;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            Date now = new Date();
            clock.setText(timeFmt.format(now));
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.setTime(now);
            ampm.setText(cal.get(java.util.Calendar.AM_PM) == java.util.Calendar.AM ? "a. m." : "p. m.");
            String d = dateFmt.format(now);
            date.setText(d.isEmpty() ? d : Character.toUpperCase(d.charAt(0)) + d.substring(1));
            handler.postDelayed(this, 1000 * (60 - (now.getTime() / 1000) % 60));
        }
    };

    private final Runnable cameraTick = new Runnable() {
        @Override public void run() {
            refreshCameras();
            refreshSpecials(false);
            handler.postDelayed(this, CAMERA_REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Se muestra encima de la pantalla de bloqueo y la quita (si no tiene PIN/patrón),
        // así al encender la pantalla aparece directamente el panel.
        TlsHelper.init(getApplicationContext());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        buildShell();
    }

    int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    // ---------------------------------------------------------------- estructura

    private void buildShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(8), dp(16), 0);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        clock = new TextView(this);
        clock.setTextColor(TEXT);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 48);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        header.addView(clock);
        ampm = new TextView(this);
        ampm.setTextColor(TEXT_DIM);
        ampm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        ampm.setPadding(dp(6), dp(14), 0, 0);
        header.addView(ampm);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), 0, 0, 0);
        place = new TextView(this);
        place.setText(DefaultLayout.PLACE);
        place.setTextColor(ACCENT);
        place.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        place.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(place);
        date = new TextView(this);
        date.setTextColor(TEXT);
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        status = new TextView(this);
        status.setTextColor(TEXT_DIM);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        col.addView(date);
        col.addView(status);
        header.addView(col, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        weatherIcon = new TextView(this);
        weatherIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34);
        header.addView(weatherIcon);
        weatherText = new TextView(this);
        weatherText.setTextColor(TEXT);
        weatherText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        weatherText.setPadding(dp(8), 0, dp(8), 0);
        header.addView(weatherText);

        TextView gear = new TextView(this);
        gear.setText("⚙");
        gear.setTextColor(TEXT_DIM);
        gear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        gear.setPadding(dp(12), dp(4), dp(4), dp(4));
        // Pulsación larga para no abrir los ajustes por accidente
        gear.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                return true;
            }
        });
        header.addView(gear);
        root.addView(header);

        // Barra de pestañas
        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(0, dp(6), 0, dp(2));
        root.addView(tabBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(16));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    /** Construye pestañas, secciones y baldosas a partir del diseño en texto. */
    private void buildTiles(String layoutText, int columns) {
        content.removeAllViews();
        tabBar.removeAllViews();
        tabPages.clear();
        tabButtons.clear();
        tiles.clear();
        cameraTiles.clear();
        charts.clear();
        frigates.clear();
        presets.clear();
        musics.clear();
        PanelLayout layout = PanelLayout.parse(layoutText);

        if (layout.tabs.isEmpty()) {
            TextView hint = new TextView(this);
            hint.setTextColor(TEXT_DIM);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            hint.setPadding(0, dp(24), 0, 0);
            hint.setText("El panel está vacío.\nMantén pulsado ⚙ para elegir entidades.");
            content.addView(hint);
            return;
        }

        for (int ti = 0; ti < layout.tabs.size(); ti++) {
            PanelLayout.Tab tab = layout.tabs.get(ti);
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            content.addView(page, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            tabPages.add(page);

            final int index = ti;
            TextView btn = new TextView(this);
            btn.setText(tab.title);
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            btn.setGravity(Gravity.CENTER);
            btn.setPadding(dp(8), dp(10), dp(8), dp(10));
            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { selectTab(index); }
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            blp.setMargins(dp(4), 0, dp(4), 0);
            tabBar.addView(btn, blp);
            tabButtons.add(btn);

            // Columnas de la pestaña y ancho mínimo de una baldosa (se adapta a la orientación)
            final int cols = tab.columns > 0 ? tab.columns : columns;
            float widthDp = getResources().getDisplayMetrics().widthPixels
                    / getResources().getDisplayMetrics().density - 32;
            float colDp = widthDp / cols;
            int minSpan = Math.max(1, (int) Math.ceil(118 / colDp));

            for (PanelLayout.Section sec : tab.sections) {
                if (sec.items.isEmpty()) continue;
                if (!sec.title.isEmpty()) {
                    TextView h = new TextView(this);
                    h.setText(sec.title.toUpperCase(new Locale("es")));
                    h.setTextColor(ACCENT);
                    h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    h.setTypeface(Typeface.DEFAULT_BOLD);
                    h.setLetterSpacing(0.08f);
                    h.setPadding(dp(4), dp(14), 0, dp(4));
                    page.addView(h);
                }

                LinearLayout row = null;
                int used = 0;
                for (PanelLayout.Item item : sec.items) {
                    if (item.isSpecial()) {
                        // Gráfica o lista de Frigate: fila propia, ancho completo
                        if (row != null) padRow(row, cols - used);
                        row = null;
                        used = 0;
                        addSpecial(page, item, index);
                        continue;
                    }
                    String d = EntityUi.domain(item.entityId);
                    int kind = "camera".equals(d) ? Tile.CAMERA
                            : "media_player".equals(d) ? Tile.MEDIA
                            : EntityUi.isLamp(item.entityId, item.icon) ? Tile.LAMP : Tile.NORMAL;
                    int span;
                    if (kind == Tile.MEDIA) span = cols;
                    else if (kind == Tile.CAMERA) span = Math.max(minSpan * 2, cols / 2);
                    else span = Math.max(item.span > 0 ? item.span : 1, minSpan);
                    span = Math.min(span, cols);
                    if (row == null || used + span > cols) {
                        if (row != null) padRow(row, cols - used);
                        row = newRow(page);
                        used = 0;
                    }
                    // Baldosa ancha (≥ 300 dp): lámpara en horizontal
                    boolean wide = span * colDp >= 300;
                    Tile t = new Tile(item, kind, index, wide);
                    int h = kind == Tile.CAMERA ? 230 : kind == Tile.MEDIA ? 290
                            : kind == Tile.LAMP ? (wide ? 110 : 150) : 118;
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(h), span);
                    lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                    row.addView(t.root, lp);
                    used += span;

                    List<Tile> list = tiles.get(item.entityId);
                    if (list == null) {
                        list = new ArrayList<>();
                        tiles.put(item.entityId, list);
                    }
                    list.add(t);
                    if (kind == Tile.CAMERA) cameraTiles.add(t);
                    t.bind(states.get(item.entityId));
                }
                if (row != null) padRow(row, cols - used);
            }
        }
        // Con una sola pestaña no hace falta la barra
        tabBar.setVisibility(layout.tabs.size() > 1 ? View.VISIBLE : View.GONE);
        selectTab(Math.min(currentTab, tabPages.size() - 1));
    }

    private void selectTab(int index) {
        currentTab = index;
        for (int i = 0; i < tabPages.size(); i++) {
            boolean sel = i == index;
            tabPages.get(i).setVisibility(sel ? View.VISIBLE : View.GONE);
            TextView b = tabButtons.get(i);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(22));
            g.setColor(sel ? ACCENT : TILE_OFF);
            b.setBackground(g);
            b.setTextColor(sel ? Color.parseColor("#0B1B33") : TEXT);
        }
        scroll.scrollTo(0, 0);
        refreshCameras();
        refreshSpecials(false);
    }

    private LinearLayout newRow(LinearLayout page) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        page.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void padRow(LinearLayout row, int emptySlots) {
        if (emptySlots <= 0) return;
        View spacer = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, emptySlots);
        lp.setMargins(dp(5), 0, dp(5), 0);
        row.addView(spacer, lp);
    }

    // ---------------------------------------------------------------- ciclo de vida

    @Override
    protected void onResume() {
        super.onResume();
        goImmersive();
        updateKeepScreenOn(registerReceiver(powerReceiver,
                new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
        handler.removeCallbacks(tick);
        tick.run();

        if (!Prefs.isConfigured(this)) {
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }

        String layoutText = Prefs.layout(this);
        int columns = Prefs.columns(this);
        if (!layoutText.equals(builtLayout) || columns != builtColumns) {
            buildTiles(layoutText, columns);
            builtLayout = layoutText;
            builtColumns = columns;
        }

        if (ha != null) ha.close();
        ha = new HaClient(Prefs.url(this), Prefs.token(this), true, this);
        ha.connect();
        cams = new CameraLoader(Prefs.url(this), Prefs.token(this));
        handler.removeCallbacks(cameraTick);
        handler.postDelayed(cameraTick, 1500);
    }

    /** Pantalla siempre encendida solo mientras carga (en batería se apaga normal). */
    private final android.content.BroadcastReceiver powerReceiver =
            new android.content.BroadcastReceiver() {
                @Override public void onReceive(android.content.Context c, Intent i) {
                    updateKeepScreenOn(i);
                }
            };

    private void updateKeepScreenOn(Intent battery) {
        boolean plugged = battery != null
                && battery.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) != 0;
        boolean keep = Prefs.keepScreenOn(this) && (plugged || !Prefs.onlyWhileCharging(this));
        if (keep) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(powerReceiver);
        } catch (IllegalArgumentException ignored) { }
        handler.removeCallbacks(tick);
        handler.removeCallbacks(cameraTick);
        if (cams != null) cams.cancelAll();
        if (ha != null) {
            ha.close();
            ha = null;
        }
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // Al girar la tablet se recalculan las columnas
        buildTiles(Prefs.layout(this), Prefs.columns(this));
        builtLayout = Prefs.layout(this);
        builtColumns = Prefs.columns(this);
        refreshCameras();
        refreshSpecials(true);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) goImmersive();
    }

    private void goImmersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    private void refreshCameras() {
        if (cams == null) return;
        for (final Tile t : cameraTiles) {
            if (t.tab != currentTab) continue; // solo las de la pestaña visible
            int w = t.root.getWidth() > 0 ? t.root.getWidth() : dp(320);
            cams.load(t.item.entityId, states.get(t.item.entityId), w, new CameraLoader.Target() {
                @Override public void onImage(Bitmap bmp) { t.setImage(bmp); }
            });
        }
    }

    private void updateHeader() {
        JSONObject w = states.get(DefaultLayout.HEADER_WEATHER);
        weatherIcon.setText(w == null ? "" : weatherEmoji(w.optString("state")));
        StringBuilder sb = new StringBuilder();
        JSONObject out = states.get(DefaultLayout.HEADER_OUTSIDE);
        JSONObject in = states.get(DefaultLayout.HEADER_INSIDE);
        if (out != null && isNumber(out.optString("state"))) {
            sb.append("Ext ").append(EntityUi.fmtNum(out.optString("state"))).append("°");
        } else if (w != null && w.optJSONObject("attributes") != null
                && w.optJSONObject("attributes").has("temperature")) {
            sb.append("Ext ").append(EntityUi.fmtNum(
                    w.optJSONObject("attributes").optString("temperature"))).append("°");
        }
        if (in != null && isNumber(in.optString("state"))) {
            if (sb.length() > 0) sb.append("\n");
            sb.append("Int ").append(EntityUi.fmtNum(in.optString("state"))).append("°");
        }
        weatherText.setText(sb.toString());
    }

    private static boolean isNumber(String s) {
        try {
            Double.parseDouble(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static String weatherEmoji(String st) {
        switch (st) {
            case "sunny": return "☀";
            case "clear-night": return "🌙";
            case "partlycloudy": return "⛅";
            case "cloudy": return "☁";
            case "rainy": return "🌧";
            case "pouring": return "🌧";
            case "lightning":
            case "lightning-rainy": return "⛈";
            case "fog": return "🌫";
            case "windy":
            case "windy-variant": return "💨";
            default: return "";
        }
    }

    // ---------------------------------------------------------------- diálogos

    private void showBrightnessDialog(final String eid, String title) {
        JSONObject st = states.get(eid);
        int current = 0;
        if (st != null && "on".equals(st.optString("state"))) {
            JSONObject a = st.optJSONObject("attributes");
            current = a == null ? 100 : Math.round(a.optInt("brightness", 255) * 100f / 255f);
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(16), dp(24), dp(8));
        final TextView label = new TextView(this);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        label.setText(current + "%");
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(current);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) { label.setText(p + "%"); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                if (ha == null) return;
                int p = s.getProgress();
                if (p == 0) {
                    ha.callService("light", "turn_off", eid, null);
                } else {
                    try {
                        JSONObject data = new JSONObject();
                        data.put("brightness_pct", p);
                        ha.callService("light", "turn_on", eid, data);
                    } catch (JSONException ignored) { }
                }
            }
        });
        box.addView(label);
        box.addView(bar);
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private void showMediaDialog(final String eid, String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        String[][] rows = {
                {"⏻ Encender / apagar", "toggle"},
                {"⏮", "media_previous_track", "⏯", "media_play_pause", "⏭", "media_next_track"},
                {"🔉 Volumen −", "volume_down", "🔊 Volumen +", "volume_up"},
        };
        for (String[] r : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < r.length; i += 2) {
                Button b = new Button(this);
                b.setText(r[i]);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
                final String service = r[i + 1];
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (ha != null) ha.callService("media_player", service, eid, null);
                    }
                });
                line.addView(b, new LinearLayout.LayoutParams(0, dp(64), 1f));
            }
            box.addView(line);
        }
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    /** Cámara a pantalla completa, actualizándose cada 2 s. Toque para cerrar. */
    private void showCameraFull(final String eid) {
        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        final ImageView img = new ImageView(this);
        img.setBackgroundColor(Color.BLACK);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        d.setContentView(img);
        final Runnable[] loop = new Runnable[1];
        loop[0] = new Runnable() {
            @Override public void run() {
                if (cams == null || !d.isShowing()) return;
                cams.load(eid, states.get(eid), getResources().getDisplayMetrics().widthPixels,
                        new CameraLoader.Target() {
                            @Override public void onImage(Bitmap bmp) {
                                if (d.isShowing()) img.setImageBitmap(bmp);
                            }
                        });
                handler.postDelayed(this, 2000);
            }
        };
        img.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.dismiss(); }
        });
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface di) { handler.removeCallbacks(loop[0]); }
        });
        d.show();
        loop[0].run();
    }

    private void showSourceDialog(final String eid, String title) {
        JSONObject st = states.get(eid);
        JSONObject a = st == null ? null : st.optJSONObject("attributes");
        JSONArray list = a == null ? null : a.optJSONArray("source_list");
        if (list == null || list.length() == 0) return;
        final String[] items = new String[list.length()];
        for (int i = 0; i < list.length(); i++) items[i] = list.optString(i);
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(title + " · fuente")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (ha == null) return;
                        try {
                            JSONObject data = new JSONObject();
                            data.put("source", items[which]);
                            ha.callService("media_player", "select_source", eid, data);
                        } catch (JSONException ignored) { }
                    }
                })
                .show();
    }

    // ---------------------------------------------------------------- gráfica y Frigate

    private static class ChartHolder {
        final TempChartView view;
        final int tab;
        long loadedAt = 0;
        ChartHolder(TempChartView v, int tab) { this.view = v; this.tab = tab; }
    }

    private class FrigateHolder {
        final LinearLayout list;
        final TextView status;
        final int tab;
        int limit = 15;
        String instance = "frigate";
        long loadedAt = 0;

        FrigateHolder(LinearLayout list, TextView status, int tab) {
            this.list = list;
            this.status = status;
            this.tab = tab;
        }
    }

    private class PresetHolder {
        final String entityId;
        final List<String> order = new ArrayList<>();
        final GridLayoutHelper grid;
        final TextView status;
        final int tab;
        long loadedAt = 0;

        PresetHolder(String entityId, GridLayoutHelper grid, TextView status, int tab) {
            this.entityId = entityId;
            this.grid = grid;
            this.status = status;
            this.tab = tab;
        }
    }

    /** Cuadrícula simple de N columnas hecha con filas horizontales. */
    private class GridLayoutHelper {
        final LinearLayout box;
        final int columns;
        LinearLayout row;
        int count = 0;

        GridLayoutHelper(LinearLayout box, int columns) {
            this.box = box;
            this.columns = columns;
        }

        void clear() {
            box.removeAllViews();
            row = null;
            count = 0;
        }

        void add(View v, int heightDp) {
            if (row == null || count % columns == 0) {
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                box.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(heightDp), 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            row.addView(v, lp);
            count++;
        }

        void finish() {
            if (row == null) return;
            while (count % columns != 0) {
                View spacer = new View(MainActivity.this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
                lp.setMargins(dp(5), 0, dp(5), 0);
                row.addView(spacer, lp);
                count++;
            }
        }
    }

    private void addSpecial(LinearLayout page, PanelLayout.Item item, int tab) {
        if ("chart".equals(item.special)) {
            TempChartView chart = new TempChartView(this);
            chart.configure(item.args);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(330));
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            page.addView(chart, lp);
            charts.add(new ChartHolder(chart, tab));
        } else if ("musica".equals(item.special)) {
            addMusic(page, item, tab);
        } else if ("presets".equals(item.special)) {
            // "presets: media_player.x"  → emisoras guardadas del equipo
            TextView st = new TextView(this);
            st.setTextColor(TEXT_DIM);
            st.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            st.setPadding(dp(6), dp(2), dp(6), dp(2));
            st.setText("Cargando emisoras…");
            page.addView(st);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            page.addView(box, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            float widthDp = getResources().getDisplayMetrics().widthPixels
                    / getResources().getDisplayMetrics().density;
            int cols = Math.max(3, (int) ((widthDp - 32) / 118));
            // "presets: media_player.x | La X, Vibra, Jazz24"  → orden preferido
            String[] pp = item.args.split("\\|");
            PresetHolder ph = new PresetHolder(pp[0].trim(), new GridLayoutHelper(box, cols), st, tab);
            if (pp.length > 1) {
                for (String o : pp[1].split(",")) {
                    String k = norm(o);
                    if (k.isEmpty()) continue;
                    ph.order.add(k);
                    keyWords.put(k, normWords(o));
                }
            }
            presets.add(ph);
        } else if ("frigate".equals(item.special)) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            TextView st = new TextView(this);
            st.setTextColor(TEXT_DIM);
            st.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            st.setPadding(dp(6), dp(2), dp(6), dp(4));
            st.setText("Cargando detecciones…");
            box.addView(st);
            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            box.addView(list);
            page.addView(box, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            FrigateHolder fh = new FrigateHolder(list, st, tab);
            // "frigate: 15 | frigate"  → cantidad | instancia
            String[] parts = item.args.split("\\|");
            try {
                if (parts.length > 0 && !parts[0].trim().isEmpty())
                    fh.limit = Integer.parseInt(parts[0].trim());
            } catch (NumberFormatException ignored) { }
            if (parts.length > 1 && !parts[1].trim().isEmpty()) fh.instance = parts[1].trim();
            frigates.add(fh);
        }
    }

    /** Recarga gráficas y detecciones de la pestaña visible si ya están viejas. */
    private void refreshSpecials(boolean force) {
        if (ha == null || !ha.isReady()) return;
        long now = System.currentTimeMillis();
        for (ChartHolder ch : charts) {
            if (ch.tab != currentTab) continue;
            if (force || now - ch.loadedAt > 5 * 60 * 1000L) loadChart(ch);
        }
        for (FrigateHolder fh : frigates) {
            if (fh.tab != currentTab) continue;
            if (force || now - fh.loadedAt > 60 * 1000L) loadFrigate(fh);
        }
        for (MusicHolder mh : musics) {
            if (mh.tab != currentTab) continue;
            refreshMusicPlayers(mh);
            if (mh.loadedAt == 0 || now - mh.loadedAt > 15 * 60 * 1000L) loadMusicLibrary(mh);
        }
        for (PresetHolder ph : presets) {
            if (ph.tab != currentTab) continue;
            if (ph.loadedAt == 0 || now - ph.loadedAt > 30 * 60 * 1000L) loadPresets(ph);
        }
    }

    private void loadChart(final ChartHolder ch) {
        ch.loadedAt = System.currentTimeMillis();
        final List<TempChartView.Series> series = ch.view.getSeries();
        if (series.isEmpty()) return;
        try {
            SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            iso.setTimeZone(TimeZone.getTimeZone("UTC"));
            long start = System.currentTimeMillis() - ch.view.getHours() * 3600 * 1000L;
            JSONObject msg = new JSONObject();
            msg.put("type", "history/history_during_period");
            msg.put("start_time", iso.format(new Date(start)));
            JSONArray ids = new JSONArray();
            for (TempChartView.Series s : series) ids.put(s.entityId);
            msg.put("entity_ids", ids);
            msg.put("minimal_response", true);
            msg.put("no_attributes", true);
            msg.put("significant_changes_only", false);
            ha.command(msg, new HaClient.ResultCallback() {
                @Override public void onResult(boolean ok, Object result, String error) {
                    if (!ok || !(result instanceof JSONObject)) {
                        ch.view.setMessage("No se pudo leer el historial"
                                + (error != null ? ": " + error : ""));
                        ch.loadedAt = 0;
                        return;
                    }
                    JSONObject res = (JSONObject) result;
                    long now = System.currentTimeMillis();
                    for (TempChartView.Series s : series) {
                        JSONArray arr = res.optJSONArray(s.entityId);
                        List<Long> ts = new ArrayList<>();
                        List<Float> vs = new ArrayList<>();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject p = arr.optJSONObject(i);
                                if (p == null) continue;
                                double t = p.has("lu") ? p.optDouble("lu") : p.optDouble("lc");
                                if (Double.isNaN(t)) continue;
                                try {
                                    float v = Float.parseFloat(p.optString("s"));
                                    ts.add((long) (t * 1000));
                                    vs.add(v);
                                } catch (NumberFormatException ignored) { }
                            }
                        }
                        // Si el valor no ha cambiado, la línea sigue hasta ahora
                        if (!ts.isEmpty() && ts.get(ts.size() - 1) < now - 60000) {
                            ts.add(now);
                            vs.add(vs.get(vs.size() - 1));
                        }
                        ch.view.setData(s, ts, vs);
                    }
                    ch.view.invalidate();
                }
            });
        } catch (JSONException e) {
            ch.view.setMessage("Error armando la consulta");
        }
    }

    private void loadFrigate(final FrigateHolder fh) {
        fh.loadedAt = System.currentTimeMillis();
        try {
            JSONObject msg = new JSONObject();
            msg.put("type", "frigate/events/get");
            msg.put("instance_id", fh.instance);
            msg.put("limit", fh.limit);
            ha.command(msg, new HaClient.ResultCallback() {
                @Override public void onResult(boolean ok, Object result, String error) {
                    JSONArray events = null;
                    if (result instanceof JSONArray) {
                        events = (JSONArray) result;
                    } else if (result instanceof String) {
                        try {
                            events = new JSONArray((String) result);
                        } catch (JSONException ignored) { }
                    }
                    if (!ok || events == null) {
                        fh.status.setText("Frigate no respondió"
                                + (error != null ? ": " + error : "")
                                + "  (instancia \"" + fh.instance + "\")");
                        fh.loadedAt = 0;
                        return;
                    }
                    showFrigateEvents(fh, events);
                }
            });
        } catch (JSONException e) {
            fh.status.setText("Error armando la consulta");
        }
    }

    private void showFrigateEvents(final FrigateHolder fh, JSONArray events) {
        fh.list.removeAllViews();
        fh.status.setText(events.length() == 0 ? "Sin detecciones recientes"
                : "Últimas " + events.length() + " detecciones · toca una para ver el video");
        SimpleDateFormat hm = new SimpleDateFormat("EEE d · HH:mm", new Locale("es", "CO"));
        for (int i = 0; i < events.length(); i++) {
            final JSONObject ev = events.optJSONObject(i);
            if (ev == null) continue;
            final String id = ev.optString("id");
            String cam = ev.optString("camera");
            String label = EntityUi.frigateLabel(ev.optString("label"));
            JSONObject data = ev.optJSONObject("data");
            double score = data != null && data.has("top_score") ? data.optDouble("top_score")
                    : ev.optDouble("top_score", ev.optDouble("score", 0));
            long start = (long) (ev.optDouble("start_time") * 1000);
            final String camName = cameraName(cam);
            final String title = label + " · " + camName;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(8), dp(12), dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(14));
            g.setColor(TILE_OFF);
            row.setBackground(g);

            final ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackgroundColor(Color.BLACK);
            row.addView(thumb, new LinearLayout.LayoutParams(dp(150), dp(96)));

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(14), 0, 0, 0);
            TextView t1 = new TextView(this);
            t1.setText(EntityUi.frigateEmoji(ev.optString("label")) + "  " + label);
            t1.setTextColor(TEXT);
            t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
            t1.setTypeface(Typeface.DEFAULT_BOLD);
            TextView t2 = new TextView(this);
            t2.setText(camName + (score > 0 ? "  ·  " + Math.round(score * 100) + "%" : ""));
            t2.setTextColor(ACCENT);
            t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            TextView t3 = new TextView(this);
            t3.setText(cap(hm.format(new Date(start))) + "  ·  " + ago(start));
            t3.setTextColor(TEXT_DIM);
            t3.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            texts.addView(t1);
            texts.addView(t2);
            texts.addView(t3);
            row.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            final boolean hasClip = ev.optBoolean("has_clip", true);
            TextView play = new TextView(this);
            play.setText(hasClip ? "▶" : "");
            play.setTextColor(TEXT);
            play.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
            row.addView(play);

            final String base = "/api/frigate/" + fh.instance + "/notifications/" + id;
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent in = new Intent(MainActivity.this, VideoActivity.class);
                    in.putExtra(VideoActivity.EXTRA_TITLE, title);
                    if (hasClip && cams != null) {
                        in.putExtra(VideoActivity.EXTRA_CLIP, cams.absolute(base + "/clip.mp4"));
                    }
                    in.putExtra(VideoActivity.EXTRA_SNAPSHOT, base + "/snapshot.jpg");
                    startActivity(in);
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(5), dp(4), dp(5), dp(4));
            fh.list.addView(row, lp);

            if (cams != null) {
                cams.loadUrl(base + "/thumbnail.jpg", dp(150), new CameraLoader.Target() {
                    @Override public void onImage(Bitmap bmp) { thumb.setImageBitmap(bmp); }
                });
            }
        }
    }

    /** Nombre bonito de una cámara de Frigate: el que tenga en el diseño, si existe. */
    private String cameraName(String cam) {
        List<Tile> list = tiles.get("camera." + cam);
        if (list != null && !list.isEmpty()) return list.get(0).title();
        JSONObject st = states.get("camera." + cam);
        if (st != null) return EntityUi.name("camera." + cam, st);
        return cam;
    }

    private static String ago(long t) {
        long m = (System.currentTimeMillis() - t) / 60000;
        if (m < 1) return "ahora";
        if (m < 60) return "hace " + m + " min";
        long h = m / 60;
        if (h < 24) return "hace " + h + " h";
        return "hace " + (h / 24) + " d";
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---------------------------------------------------------------- emisoras (presets)

    private void loadPresets(final PresetHolder ph) {
        ph.loadedAt = System.currentTimeMillis();
        browse(ph.entityId, null, null, new HaClient.ResultCallback() {
            @Override public void onResult(boolean ok, Object result, String error) {
                if (!ok || !(result instanceof JSONObject)) {
                    ph.status.setText("No se pudo explorar el equipo"
                            + (error != null ? ": " + error : ""));
                    ph.loadedAt = 0;
                    return;
                }
                JSONObject root = (JSONObject) result;
                JSONArray children = root.optJSONArray("children");
                JSONObject folder = null;
                StringBuilder seen = new StringBuilder();
                if (children != null) {
                    for (int i = 0; i < children.length(); i++) {
                        JSONObject ch = children.optJSONObject(i);
                        if (ch == null) continue;
                        String t = ch.optString("title").toLowerCase();
                        String id = ch.optString("media_content_id").toLowerCase();
                        if (seen.length() > 0) seen.append(", ");
                        seen.append(ch.optString("title"));
                        if (folder == null && (t.contains("preset") || t.contains("favor")
                                || id.contains("preset") || id.contains("favor"))) {
                            folder = ch;
                        }
                    }
                }
                if (folder == null) {
                    ph.status.setText("No encontré la carpeta de presets. El equipo ofrece: " + seen);
                    return;
                }
                browse(ph.entityId, folder.optString("media_content_id"),
                        folder.optString("media_content_type"), new HaClient.ResultCallback() {
                            @Override public void onResult(boolean ok2, Object res2, String err2) {
                                if (!ok2 || !(res2 instanceof JSONObject)) {
                                    ph.status.setText("No se pudieron leer los presets"
                                            + (err2 != null ? ": " + err2 : ""));
                                    ph.loadedAt = 0;
                                    return;
                                }
                                showPresets(ph, ((JSONObject) res2).optJSONArray("children"));
                            }
                        });
            }
        });
    }

    private void browse(String entityId, String contentId, String contentType,
                        HaClient.ResultCallback cb) {
        if (ha == null) return;
        try {
            JSONObject msg = new JSONObject();
            msg.put("type", "media_player/browse_media");
            msg.put("entity_id", entityId);
            if (contentId != null) {
                msg.put("media_content_id", contentId);
                msg.put("media_content_type", contentType);
            }
            ha.command(msg, cb);
        } catch (JSONException e) {
            cb.onResult(false, null, e.getMessage());
        }
    }

    private void showPresets(final PresetHolder ph, JSONArray items) {
        ph.grid.clear();
        if (items == null || items.length() == 0) {
            ph.status.setText("El equipo no tiene emisoras guardadas");
            return;
        }
        ph.status.setText("Toca una emisora: enciende el equipo y la pone a sonar");
        // Primero las del orden preferido, luego las demás en su orden original
        List<JSONObject> sorted = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.optJSONObject(i);
            if (o != null) sorted.add(o);
        }
        final List<String> order = ph.order;
        final List<JSONObject> original = new ArrayList<>(sorted);
        java.util.Collections.sort(sorted, new java.util.Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) {
                int ra = rank(order, a.optString("title")), rb = rank(order, b.optString("title"));
                if (ra != rb) return ra - rb;
                return original.indexOf(a) - original.indexOf(b);
            }
        });
        for (int i = 0; i < sorted.size(); i++) {
            final JSONObject it = sorted.get(i);
            if (it == null) continue;
            final String title = it.optString("title");
            if (title.isEmpty()) continue;

            // Cuadrito: logo (si HA lo da) o icono de radio sobre un color propio
            int[] palette = {Color.parseColor("#E53935"), Color.parseColor("#8E24AA"),
                    Color.parseColor("#1E88E5"), Color.parseColor("#00897B"),
                    Color.parseColor("#F4511E"), Color.parseColor("#3949AB"),
                    Color.parseColor("#C0CA33"), Color.parseColor("#6D4C41")};
            int tint = palette[Math.abs(norm(title).hashCode()) % palette.length];

            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(6), dp(8), dp(6), dp(6));
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{tint, Color.argb(255, Color.red(tint) / 3, Color.green(tint) / 3,
                            Color.blue(tint) / 3)});
            g.setCornerRadius(dp(16));
            chip.setBackground(g);

            FrameLayout logoBox = new FrameLayout(this);
            final IconView radio = new IconView(this, IconView.RADIO);
            radio.setColor(Color.WHITE);
            logoBox.addView(radio, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            final ImageView logo = new ImageView(this);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logoBox.addView(logo, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            chip.addView(logoBox, new LinearLayout.LayoutParams(dp(46), dp(46)));

            TextView name = new TextView(this);
            name.setText(title);
            name.setTextColor(Color.WHITE);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setPadding(0, dp(4), 0, 0);
            chip.addView(name);

            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80).start();
                    v.postDelayed(new ScaleBack(v), 140);
                    playPreset(ph.entityId, it);
                }
            });
            ph.grid.add(chip, 112);

            String thumb = it.optString("thumbnail", "");
            if (!thumb.isEmpty() && !"null".equals(thumb) && cams != null) {
                cams.loadUrl(thumb, dp(92), new CameraLoader.Target() {
                    @Override public void onImage(Bitmap bmp) {
                        logo.setImageBitmap(bmp);
                        radio.setVisibility(View.INVISIBLE);
                    }
                });
            }
        }
        ph.grid.finish();
    }

    /**
     * Posición de un título en el orden preferido, o al final. Compara palabras
     * completas ("La X" no coincide con "Relax") e ignora números al inicio ("1. La X").
     */
    private static int rank(List<String> order, String title) {
        String words = " " + normWords(title).replaceAll("^[0-9 ]+", "") + " ";
        String joined = words.replace(" ", "");
        for (int i = 0; i < order.size(); i++) {
            String key = order.get(i);
            if (joined.startsWith(key)) return i;
        }
        for (int i = 0; i < order.size(); i++) {
            String key = order.get(i);
            if (words.contains(" " + keyWords.get(key) + " ")) return i;
        }
        return order.size();
    }

    /** Palabras de cada clave del orden ("lax" → "la x"). */
    private static final Map<String, String> keyWords = new HashMap<>();

    static String normWords(String s) {
        String n = java.text.Normalizer.normalize(s.toLowerCase(), java.text.Normalizer.Form.NFD);
        n = n.replaceAll("\\p{M}", "");
        return n.replaceAll("[^a-z0-9]+", " ").trim();
    }

    /** Minúsculas, sin tildes ni espacios: "La X Más Música" → "laxmasmusica". */
    static String norm(String s) {
        return normWords(s).replace(" ", "");
    }

    private static class ScaleBack implements Runnable {
        private final View v;
        ScaleBack(View v) { this.v = v; }
        @Override public void run() { v.animate().scaleX(1f).scaleY(1f).setDuration(120).start(); }
    }

    /** Enciende el equipo si está apagado y reproduce el preset. */
    private void playPreset(final String eid, final JSONObject item) {
        if (ha == null) return;
        JSONObject st = states.get(eid);
        boolean off = st == null || "off".equals(st.optString("state"))
                || "standby".equals(st.optString("state"));
        final Runnable play = new Runnable() {
            @Override public void run() {
                if (ha == null) return;
                try {
                    JSONObject data = new JSONObject();
                    data.put("media_content_id", item.optString("media_content_id"));
                    data.put("media_content_type", item.optString("media_content_type", "music"));
                    ha.callService("media_player", "play_media", eid, data);
                } catch (JSONException ignored) { }
            }
        };
        if (off) {
            ha.callService("media_player", "turn_on", eid, null);
            handler.postDelayed(play, 2500); // tiempo para que el equipo despierte
        } else {
            play.run();
        }
    }

    // ---------------------------------------------------------------- Music Assistant

    /**
     * Pestaña de música con Music Assistant.
     * Diseño: "musica: 500 al azar, La X, Vibra, Jazz24, Jazz, Vallenato | ocultar: fiba"
     *  - lista de accesos (3 filas al lado del reproductor): especiales (500 al azar,
     *    Favoritas, DJ), emisoras de MA por nombre, o géneros (se busca una lista en Spotify)
     *  - "ocultar:" partes del nombre o del entity_id de reproductores que no se muestran
     */
    private class MusicHolder {
        final int tab;
        final List<String> quickLabels = new ArrayList<>();
        /** "radio", "list" o "" (sin indicar) para cada etiqueta. */
        final List<String> quickTypes = new ArrayList<>();
        final List<String> hide = new ArrayList<>();
        LinearLayout playersRow, strip, quickBox;
        FrameLayout cardBox;
        Tile card;
        String selected;
        String playersSignature = "";
        GridLayoutHelper playlists;
        TextView listStatus, stripTitle;
        String entryId;
        List<JSONObject> radioItems, playlistItems;
        final Map<String, JSONObject> searched = new HashMap<>();
        long loadedAt = 0;

        MusicHolder(int tab) { this.tab = tab; }
    }

    private TextView sectionTitle(String text) {
        TextView h = new TextView(this);
        h.setText(text.toUpperCase(new Locale("es")));
        h.setTextColor(ACCENT);
        h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setLetterSpacing(0.08f);
        h.setPadding(dp(4), dp(14), 0, dp(4));
        return h;
    }

    private TextView smallStatus(String text) {
        TextView st = new TextView(this);
        st.setTextColor(TEXT_DIM);
        st.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        st.setPadding(dp(6), dp(2), dp(6), dp(2));
        st.setText(text);
        return st;
    }

    private static final int MUSIC_CARD_DP = 330;

    private void addMusic(LinearLayout page, PanelLayout.Item item, int tab) {
        MusicHolder mh = new MusicHolder(tab);
        for (String part : item.args.split("\\|")) {
            String pt = part.trim();
            if (pt.toLowerCase().startsWith("ocultar:")) {
                for (String h : pt.substring(8).split(",")) {
                    String k = norm(h);
                    if (!k.isEmpty()) mh.hide.add(k);
                }
            } else {
                String type = "";
                String low = pt.toLowerCase();
                if (low.startsWith("emisoras:")) {
                    type = "radio";
                    pt = pt.substring(9);
                } else if (low.startsWith("listas:")) {
                    type = "list";
                    pt = pt.substring(7);
                }
                for (String o : pt.split(",")) {
                    if (o.trim().isEmpty()) continue;
                    mh.quickLabels.add(o.trim());
                    mh.quickTypes.add(type);
                }
            }
        }
        // Botones de reproductores
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        mh.playersRow = new LinearLayout(this);
        mh.playersRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(mh.playersRow);
        page.addView(hs);

        // Reproductor | cuadrícula de 3 filas
        LinearLayout halves = new LinearLayout(this);
        halves.setOrientation(LinearLayout.HORIZONTAL);
        page.addView(halves, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mh.cardBox = new FrameLayout(this);
        // Reproductor 65 % · cuadritos 35 %
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(MUSIC_CARD_DP), 0.65f);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));
        halves.addView(mh.cardBox, lp);
        mh.quickBox = new LinearLayout(this);
        mh.quickBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, dp(MUSIC_CARD_DP + 10), 0.35f);
        halves.addView(mh.quickBox, qlp);
        mh.quickBox.addView(smallStatus("Cargando…"));

        // Tira con las demás emisoras
        mh.stripTitle = sectionTitle("Más emisoras");
        mh.stripTitle.setVisibility(View.GONE);
        page.addView(mh.stripTitle);
        android.widget.HorizontalScrollView ss = new android.widget.HorizontalScrollView(this);
        ss.setHorizontalScrollBarEnabled(false);
        mh.strip = new LinearLayout(this);
        mh.strip.setOrientation(LinearLayout.HORIZONTAL);
        ss.addView(mh.strip);
        page.addView(ss);

        // Biblioteca en renglones
        float widthDp = getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density;
        page.addView(sectionTitle("Tu biblioteca"));
        mh.listStatus = smallStatus("Cargando listas…");
        page.addView(mh.listStatus);
        LinearLayout lb = new LinearLayout(this);
        lb.setOrientation(LinearLayout.VERTICAL);
        page.addView(lb);
        mh.playlists = new GridLayoutHelper(lb, widthDp > 700 ? 2 : 1);

        mh.selected = Prefs.get(this, "ma_player", null);
        musics.add(mh);
        refreshMusicPlayers(mh);
    }

    /** Reproductores de Music Assistant (atributo mass_player_type), sin los ocultos. */
    private List<String> musicAssistantPlayers(MusicHolder mh) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, JSONObject> e : states.entrySet()) {
            if (!e.getKey().startsWith("media_player.")) continue;
            JSONObject a = e.getValue().optJSONObject("attributes");
            if (a == null || !a.has("mass_player_type")) continue;
            String id = norm(e.getKey()), nm = norm(EntityUi.name(e.getKey(), e.getValue()));
            boolean hidden = false;
            for (String h : mh.hide) {
                if (id.contains(h) || nm.contains(h)) {
                    hidden = true;
                    break;
                }
            }
            if (!hidden) out.add(e.getKey());
        }
        java.util.Collections.sort(out, new java.util.Comparator<String>() {
            @Override public int compare(String a, String b) {
                boolean ya = a.contains("rx_v") || a.contains("yamaha");
                boolean yb = b.contains("rx_v") || b.contains("yamaha");
                if (ya != yb) return ya ? -1 : 1;
                return EntityUi.name(a, states.get(a)).compareToIgnoreCase(
                        EntityUi.name(b, states.get(b)));
            }
        });
        return out;
    }

    private void refreshMusicPlayers(final MusicHolder mh) {
        List<String> players = musicAssistantPlayers(mh);
        String sig = players.toString();
        if (players.isEmpty()) {
            if (mh.cardBox.getChildCount() == 0) {
                mh.cardBox.addView(smallStatus(states.isEmpty() ? "Conectando…"
                        : "No encontré reproductores de Music Assistant en Home Assistant."));
            }
            return;
        }
        if (mh.selected == null || !players.contains(mh.selected)) mh.selected = players.get(0);
        if (!sig.equals(mh.playersSignature)) {
            mh.playersSignature = sig;
            mh.playersRow.removeAllViews();
            // Con un solo reproductor no hace falta escoger
            mh.playersRow.setVisibility(players.size() > 1 ? View.VISIBLE : View.GONE);
            for (final String eid : players) {
                TextView chip = new TextView(this);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
                chip.setTypeface(Typeface.DEFAULT_BOLD);
                chip.setGravity(Gravity.CENTER);
                chip.setMinHeight(dp(50));
                chip.setPadding(dp(20), dp(8), dp(20), dp(8));
                chip.setTag(eid);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        mh.selected = eid;
                        Prefs.put(MainActivity.this, "ma_player", eid);
                        showMusicCard(mh);
                        paintPlayerChips(mh);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(dp(5), dp(4), dp(5), dp(4));
                mh.playersRow.addView(chip, lp);
            }
        }
        paintPlayerChips(mh);
        if (mh.card == null || !mh.selected.equals(mh.card.item.entityId)) showMusicCard(mh);
    }

    private void paintPlayerChips(MusicHolder mh) {
        for (int i = 0; i < mh.playersRow.getChildCount(); i++) {
            TextView chip = (TextView) mh.playersRow.getChildAt(i);
            String eid = (String) chip.getTag();
            boolean sel = eid.equals(mh.selected);
            JSONObject st = states.get(eid);
            boolean playing = st != null && "playing".equals(st.optString("state"));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(25));
            g.setColor(sel ? ACCENT : TILE_OFF);
            if (playing) g.setStroke(dp(3), Color.parseColor("#81C995"));
            chip.setBackground(g);
            chip.setTextColor(sel ? Color.parseColor("#0B1B33") : TEXT);
            chip.setText((playing ? "♪ " : "") + EntityUi.name(eid, st));
        }
    }

    private void showMusicCard(MusicHolder mh) {
        if (mh.card != null) {
            List<Tile> list = tiles.get(mh.card.item.entityId);
            if (list != null) list.remove(mh.card);
        }
        mh.cardBox.removeAllViews();
        PanelLayout.Item it = new PanelLayout.Item(mh.selected, null, null);
        Tile t = new Tile(it, Tile.MEDIA, mh.tab, true);
        mh.cardBox.addView(t.root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        List<Tile> list = tiles.get(mh.selected);
        if (list == null) {
            list = new ArrayList<>();
            tiles.put(mh.selected, list);
        }
        list.add(t);
        mh.card = t;
        t.bind(states.get(mh.selected));
    }

    // ---- carga de la biblioteca

    private void loadMusicLibrary(final MusicHolder mh) {
        if (ha == null || !ha.isReady()) return;
        mh.loadedAt = System.currentTimeMillis();
        if (mh.entryId == null) {
            try {
                JSONObject msg = new JSONObject();
                msg.put("type", "config_entries/get");
                msg.put("domain", "music_assistant");
                ha.command(msg, new HaClient.ResultCallback() {
                    @Override public void onResult(boolean ok, Object result, String error) {
                        if (ok && result instanceof JSONArray && ((JSONArray) result).length() > 0) {
                            JSONArray arr = (JSONArray) result;
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject e = arr.optJSONObject(i);
                                if (e != null && "loaded".equals(e.optString("state"))) {
                                    mh.entryId = e.optString("entry_id");
                                    break;
                                }
                            }
                            if (mh.entryId == null) mh.entryId = arr.optJSONObject(0).optString("entry_id");
                            fetchLibrary(mh, "radio");
                            fetchLibrary(mh, "playlist");
                        } else {
                            mh.quickBox.removeAllViews();
                            mh.quickBox.addView(smallStatus("No encontré la integración de Music Assistant en HA"
                                    + (error != null ? ": " + error : "")));
                            mh.loadedAt = 0;
                        }
                    }
                });
            } catch (JSONException ignored) { }
            return;
        }
        fetchLibrary(mh, "radio");
        fetchLibrary(mh, "playlist");
    }

    private void fetchLibrary(final MusicHolder mh, final String type) {
        try {
            JSONObject data = new JSONObject();
            data.put("config_entry_id", mh.entryId);
            data.put("media_type", type);
            data.put("limit", "playlist".equals(type) ? 200 : 100);
            data.put("order_by", "name");
            JSONObject msg = new JSONObject();
            msg.put("type", "call_service");
            msg.put("domain", "music_assistant");
            msg.put("service", "get_library");
            msg.put("service_data", data);
            msg.put("return_response", true);
            ha.command(msg, new HaClient.ResultCallback() {
                @Override public void onResult(boolean ok, Object result, String error) {
                    JSONArray items = null;
                    if (ok && result instanceof JSONObject) {
                        JSONObject resp = ((JSONObject) result).optJSONObject("response");
                        if (resp != null) items = resp.optJSONArray("items");
                    }
                    List<JSONObject> list = new ArrayList<>();
                    if (items != null) {
                        for (int i = 0; i < items.length(); i++) {
                            JSONObject o = items.optJSONObject(i);
                            if (o != null && !o.optString("uri").isEmpty()) list.add(o);
                        }
                    } else {
                        mh.loadedAt = 0;
                        if (error != null) mh.listStatus.setText("Music Assistant: " + error);
                    }
                    if ("radio".equals(type)) mh.radioItems = list;
                    else mh.playlistItems = list;
                    renderMusic(mh);
                }
            });
        } catch (JSONException ignored) { }
    }

    // ---- accesos de la cuadrícula

    /** Especiales: 0 DJ, 1 Favoritas, 2 500 al azar; -1 si no es especial. */
    private static int specialKind(String text) {
        String n = " " + normWords(text) + " ";
        if (n.contains(" dj ")) return 0;
        if (n.contains("favorit")) return 1;
        if (n.contains("azar") || n.contains("random") || n.contains(" 500 ")) return 2;
        return -1;
    }

    private static int playlistSpecialKind(JSONObject it) {
        String uri = it.optString("uri").toLowerCase();
        if (uri.contains("37i9dqzf1eykqdzj48dyyq")) return 0;
        if (uri.contains("all_favorite_tracks")) return 1;
        if (uri.contains("random_tracks")) return 2;
        int k = specialKind(it.optString("name"));
        // "Favoritas" solo si el nombre es de canciones favoritas
        if (k == 1 && !normWords(it.optString("name")).contains("track")
                && !normWords(it.optString("name")).contains("cancion")) return -1;
        return k;
    }

    /** ¿El nombre de la emisora coincide con la etiqueta? ("La X" con "La X Más Música"). */
    private static boolean nameMatches(String label, String name) {
        String l = norm(label);
        if (l.isEmpty()) return false;
        // Palabras completas: "Jazz" no coincide con "Jazz24", "La X" sí con "La X Más Música"
        String lw = " " + normWords(label) + " ", nw = " " + normWords(name) + " ";
        return nw.startsWith(lw) || (l.length() >= 5 && nw.contains(lw));
    }

    /** Resuelve cada etiqueta de la cuadrícula a un elemento de MA (o pendiente de búsqueda). */
    private void renderMusic(final MusicHolder mh) {
        if (mh.radioItems == null || mh.playlistItems == null) return;
        final List<JSONObject> used = new ArrayList<>();
        final JSONObject[] resolved = new JSONObject[mh.quickLabels.size()];
        for (int i = 0; i < mh.quickLabels.size(); i++) {
            String label = mh.quickLabels.get(i);
            String type = mh.quickTypes.get(i);
            boolean wantRadio = !"list".equals(type);
            boolean wantList = !"radio".equals(type);
            int sk = wantList ? specialKind(label) : -1;
            JSONObject found = null;
            if (sk >= 0) {
                for (JSONObject p : mh.playlistItems) {
                    if (playlistSpecialKind(p) == sk && !used.contains(p)) { found = p; break; }
                }
            }
            if (found == null && wantRadio) {
                for (JSONObject r : mh.radioItems) {
                    if (!used.contains(r) && nameMatches(label, r.optString("name"))) { found = r; break; }
                }
            }
            if (found == null && wantList) {
                for (JSONObject p : mh.playlistItems) {
                    if (!used.contains(p) && nameMatches(label, p.optString("name"))) { found = p; break; }
                }
            }
            if (found == null) found = mh.searched.get(label);
            resolved[i] = found;
            if (found != null) used.add(found);
        }
        drawQuickGrid(mh, resolved);
        // Géneros sin resultado aún: buscar una lista en Spotify
        for (int i = 0; i < resolved.length; i++) {
            if (resolved[i] == null && !mh.searched.containsKey(mh.quickLabels.get(i))) {
                searchPlaylist(mh, mh.quickLabels.get(i), "radio".equals(mh.quickTypes.get(i)));
            }
        }
        drawStrip(mh, used);
        drawLibrary(mh, used);
    }

    private void searchPlaylist(final MusicHolder mh, final String label, final boolean radio) {
        mh.searched.put(label, null); // marca como en curso
        try {
            JSONObject data = new JSONObject();
            data.put("config_entry_id", mh.entryId);
            data.put("name", label);
            JSONArray types = new JSONArray();
            types.put(radio ? "radio" : "playlist");
            data.put("media_type", types);
            data.put("limit", 1);
            JSONObject msg = new JSONObject();
            msg.put("type", "call_service");
            msg.put("domain", "music_assistant");
            msg.put("service", "search");
            msg.put("service_data", data);
            msg.put("return_response", true);
            ha.command(msg, new HaClient.ResultCallback() {
                @Override public void onResult(boolean ok, Object result, String error) {
                    if (!ok || !(result instanceof JSONObject)) return;
                    JSONObject resp = ((JSONObject) result).optJSONObject("response");
                    JSONArray pl = resp == null ? null : resp.optJSONArray(radio ? "radio" : "playlists");
                    if (pl != null && pl.length() > 0 && pl.optJSONObject(0) != null) {
                        mh.searched.put(label, pl.optJSONObject(0));
                        renderMusic(mh);
                    }
                }
            });
        } catch (JSONException ignored) { }
    }

    /** 3 filas exactas al lado del reproductor. */
    private void drawQuickGrid(final MusicHolder mh, JSONObject[] resolved) {
        mh.quickBox.removeAllViews();
        int n = mh.quickLabels.size();
        if (n == 0) return;
        int rows = Math.min(3, n);
        int cols = (int) Math.ceil(n / (double) rows);
        int tileH = (MUSIC_CARD_DP + 10) / rows - 10;
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            mh.quickBox.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            for (int c = 0; c < cols; c++) {
                int i = r * cols + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(tileH), 1f);
                lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                if (i >= n) {
                    row.addView(new View(this), lp);
                    continue;
                }
                final String label = mh.quickLabels.get(i);
                final int idx = i;
                final JSONObject it = resolved[i];
                String declared = mh.quickTypes.get(i);
                boolean radio = "radio".equals(declared)
                        || ("".equals(declared) && it != null && "radio".equals(it.optString("media_type")));
                int sk = specialKind(label);
                int color = sk == 2 ? Color.parseColor("#F4511E")
                        : sk == 1 ? Color.parseColor("#7E57C2")
                        : sk == 0 ? Color.parseColor("#1DB954")
                        : radio ? Color.parseColor("#1E88E5") : Color.parseColor("#1DB954");
                View tile = gridTile(label, it == null ? null : imageOf(it),
                        radio ? IconView.RADIO : IconView.PLAYLIST, color,
                        new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80).start();
                                v.postDelayed(new ScaleBack(v), 140);
                                if (it != null) {
                                    playMusic(mh, it, false);
                                } else {
                                    // Sin resultado: que Music Assistant busque la lista por nombre
                                    playByName(mh, label, "radio".equals(mh.quickTypes.get(idx)));
                                }
                            }
                        });
                row.addView(tile, lp);
            }
        }
    }

    /** Cuadro de la cuadrícula: imagen de fondo y el nombre abajo. */
    private View gridTile(String label, String imageUrl, int iconType, int color,
                          View.OnClickListener onClick) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{color, Color.argb(255, Color.red(color) / 4, Color.green(color) / 4,
                        Color.blue(color) / 4)});
        g.setCornerRadius(dp(16));
        f.setBackground(g);
        f.setClipToOutline(true);
        final IconView icon = new IconView(this, iconType);
        icon.setColor(Color.parseColor("#CCFFFFFF"));
        int p = dp(22);
        icon.setPadding(p, dp(10), p, dp(30));
        f.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        f.addView(img, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View shade = new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{Color.parseColor("#E6000000"), Color.parseColor("#00000000"),
                        Color.parseColor("#00000000")}));
        f.addView(shade, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(dp(10), 0, dp(8), dp(8));
        f.addView(t, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM));
        f.setOnClickListener(onClick);
        if (imageUrl != null && cams != null) {
            cams.loadUrl(imageUrl, dp(160), new CameraLoader.Target() {
                @Override public void onImage(Bitmap bmp) {
                    img.setImageBitmap(bmp);
                    icon.setVisibility(View.INVISIBLE);
                }
            });
        }
        return f;
    }

    /** Tira horizontal con las emisoras que no están en la cuadrícula. */
    private void drawStrip(final MusicHolder mh, List<JSONObject> used) {
        mh.strip.removeAllViews();
        int count = 0;
        for (final JSONObject r : mh.radioItems) {
            if (used.contains(r)) continue;
            View chip = mediaChip(r.optString("name"), imageOf(r), IconView.RADIO,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80).start();
                            v.postDelayed(new ScaleBack(v), 140);
                            playMusic(mh, r, false);
                        }
                    });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(120), dp(112));
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            mh.strip.addView(chip, lp);
            count++;
        }
        mh.stripTitle.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    /** "Tu biblioteca": listas en renglones (sin las que ya están en la cuadrícula). */
    private void drawLibrary(final MusicHolder mh, List<JSONObject> used) {
        mh.playlists.clear();
        List<JSONObject> rest = new ArrayList<>();
        for (JSONObject p : mh.playlistItems) {
            if (!used.contains(p)) rest.add(p);
        }
        java.util.Collections.sort(rest, new java.util.Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) {
                boolean fa = a.optBoolean("favorite"), fb = b.optBoolean("favorite");
                if (fa != fb) return fa ? -1 : 1;
                return a.optString("name").compareToIgnoreCase(b.optString("name"));
            }
        });
        if (rest.isEmpty()) {
            mh.listStatus.setText("No hay listas: conecta Spotify en Music Assistant");
            return;
        }
        mh.listStatus.setText(rest.size() + " listas  ·  toca para reproducir  ·  mantén pulsado: mezcla infinita");
        for (final JSONObject it : rest) {
            final String name = it.optString("name");
            View row = libraryRow(name, playlistSubtitle(it), imageOf(it));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    v.setAlpha(0.6f);
                    v.animate().alpha(1f).setDuration(300).start();
                    playMusic(mh, it, false);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    playMusic(mh, it, true);
                    android.widget.Toast.makeText(MainActivity.this,
                            "Mezcla infinita a partir de " + name,
                            android.widget.Toast.LENGTH_SHORT).show();
                    return true;
                }
            });
            mh.playlists.add(row, 76);
        }
        mh.playlists.finish();
    }

    private static String playlistSubtitle(JSONObject it) {
        String uri = it.optString("uri");
        String provider = uri.startsWith("spotify") ? "Spotify"
                : uri.startsWith("builtin") || uri.startsWith("library") ? "Music Assistant"
                : uri.contains("://") ? uri.substring(0, uri.indexOf("://")) : "";
        String owner = it.optString("owner", "");
        StringBuilder sb = new StringBuilder("Lista");
        if (!owner.isEmpty() && !"null".equals(owner)) sb.append(" · ").append(owner);
        else if (!provider.isEmpty()) sb.append(" · ").append(provider);
        if (it.optBoolean("favorite")) sb.append("  ♥");
        return sb.toString();
    }

    /** Renglón estilo "Tu biblioteca": portada cuadrada, nombre y subtítulo. */
    private View libraryRow(String title, String subtitle, String imageUrl) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(12), dp(6));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor(Color.parseColor("#181C21"));
        row.setBackground(g);

        FrameLayout box = new FrameLayout(this);
        GradientDrawable ib = new GradientDrawable();
        ib.setCornerRadius(dp(6));
        ib.setColor(Color.parseColor("#2A3038"));
        box.setBackground(ib);
        box.setClipToOutline(true);
        final IconView icon = new IconView(this, IconView.PLAYLIST);
        icon.setColor(TEXT_DIM);
        int p = dp(12);
        icon.setPadding(p, p, p, p);
        box.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        box.addView(img, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        row.addView(box, new LinearLayout.LayoutParams(dp(60), dp(60)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(14), 0, 0, 0);
        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextColor(TEXT);
        t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        t1.setSingleLine(true);
        t1.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView t2 = new TextView(this);
        t2.setText(subtitle);
        t2.setTextColor(TEXT_DIM);
        t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t2.setSingleLine(true);
        texts.addView(t1);
        texts.addView(t2);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (imageUrl != null && cams != null) {
            cams.loadUrl(imageUrl, dp(120), new CameraLoader.Target() {
                @Override public void onImage(Bitmap bmp) {
                    img.setImageBitmap(bmp);
                    icon.setVisibility(View.INVISIBLE);
                }
            });
        }
        return row;
    }

    /** Si no se encontró nada, Music Assistant busca y reproduce una lista con ese nombre. */
    private void playByName(MusicHolder mh, String label, boolean radio) {
        if (ha == null || mh.selected == null) return;
        try {
            JSONObject data = new JSONObject();
            data.put("media_id", label);
            data.put("media_type", radio ? "radio" : "playlist");
            data.put("enqueue", "replace");
            ha.callService("music_assistant", "play_media", mh.selected, data);
        } catch (JSONException ignored) { }
    }

    /** La imagen de un elemento de la biblioteca puede venir como texto o como objeto. */
    private static String imageOf(JSONObject it) {
        Object img = it.opt("image");
        if (img instanceof String && !((String) img).isEmpty()) return (String) img;
        if (img instanceof JSONObject) {
            String p = ((JSONObject) img).optString("path", "");
            if (p.startsWith("http")) return p;
        }
        JSONObject meta = it.optJSONObject("metadata");
        JSONArray imgs = meta == null ? null : meta.optJSONArray("images");
        if (imgs != null && imgs.length() > 0) {
            String p = imgs.optJSONObject(0) == null ? "" : imgs.optJSONObject(0).optString("path", "");
            if (p.startsWith("http")) return p;
        }
        return null;
    }

    /** Cuadrito con imagen (o icono) y nombre. */
    private View mediaChip(String title, String imageUrl, int iconType, View.OnClickListener onClick) {
        int[] palette = {Color.parseColor("#E53935"), Color.parseColor("#8E24AA"),
                Color.parseColor("#1E88E5"), Color.parseColor("#00897B"),
                Color.parseColor("#F4511E"), Color.parseColor("#3949AB"),
                Color.parseColor("#C0CA33"), Color.parseColor("#6D4C41")};
        int tint = palette[Math.abs(norm(title).hashCode()) % palette.length];
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(6), dp(8), dp(6), dp(6));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{tint, Color.argb(255, Color.red(tint) / 3, Color.green(tint) / 3,
                        Color.blue(tint) / 3)});
        g.setCornerRadius(dp(16));
        chip.setBackground(g);

        FrameLayout box = new FrameLayout(this);
        final IconView icon = new IconView(this, iconType);
        icon.setColor(Color.WHITE);
        box.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        box.addView(img, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        box.setClipToOutline(true);
        GradientDrawable round = new GradientDrawable();
        round.setCornerRadius(dp(8));
        round.setColor(Color.TRANSPARENT);
        box.setBackground(round);
        chip.addView(box, new LinearLayout.LayoutParams(dp(50), dp(50)));

        TextView name = new TextView(this);
        name.setText(title);
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setPadding(0, dp(4), 0, 0);
        chip.addView(name);
        chip.setOnClickListener(onClick);

        if (imageUrl != null && cams != null) {
            cams.loadUrl(imageUrl, dp(100), new CameraLoader.Target() {
                @Override public void onImage(Bitmap bmp) {
                    img.setImageBitmap(bmp);
                    icon.setVisibility(View.INVISIBLE);
                }
            });
        }
        return chip;
    }

    /** Reproduce en el reproductor elegido con music_assistant.play_media. */
    private void playMusic(MusicHolder mh, JSONObject item, boolean radioMode) {
        if (ha == null || mh.selected == null) return;
        try {
            JSONObject data = new JSONObject();
            data.put("media_id", item.optString("uri"));
            data.put("media_type", item.optString("media_type", "radio"));
            data.put("enqueue", "replace");
            if (radioMode) data.put("radio_mode", true);
            ha.callService("music_assistant", "play_media", mh.selected, data);
        } catch (JSONException ignored) { }
    }

    // ---------------------------------------------------------------- HaClient.Listener

    @Override
    public void onStatus(String text, boolean connected) {
        status.setText((connected ? "● " : "○ ") + text);
        status.setTextColor(connected ? Color.parseColor("#81C995") : Color.parseColor("#F28B82"));
    }

    @Override
    public void onAllStates(JSONArray arr) {
        states.clear();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) states.put(o.optString("entity_id"), o);
        }
        for (Map.Entry<String, List<Tile>> e : tiles.entrySet()) {
            for (Tile t : e.getValue()) t.bind(states.get(e.getKey()));
        }
        updateHeader();
        refreshCameras();
        refreshSpecials(true);
    }

    @Override
    public void onStateChanged(String entityId, JSONObject newState) {
        states.put(entityId, newState);
        if (entityId.startsWith("media_player.")) {
            for (MusicHolder mh : musics) paintPlayerChips(mh);
        }
        List<Tile> list = tiles.get(entityId);
        if (list != null) for (Tile t : list) t.bind(newState);
        if (entityId.equals(DefaultLayout.HEADER_WEATHER)
                || entityId.equals(DefaultLayout.HEADER_OUTSIDE)
                || entityId.equals(DefaultLayout.HEADER_INSIDE)) {
            updateHeader();
        }
    }

    @Override
    public void onAuthFailed(String message) {
        status.setText("○ Token rechazado: " + message);
        status.setTextColor(Color.parseColor("#F28B82"));
    }

    // ---------------------------------------------------------------- baldosa

    private class Tile {
        static final int NORMAL = 0, CAMERA = 1, MEDIA = 2, LAMP = 3;

        final PanelLayout.Item item;
        final boolean camera;
        final int kind;
        final int tab;
        final View root;
        final GradientDrawable bg = new GradientDrawable();
        TextView icon, name, state, source, volText;
        ImageView image;
        IconView lamp, playPause, power, shuffle, badgeIcon;
        TextView mediaTitle, badgeText;
        LinearLayout badge;
        final List<IconView> mediaIcons = new ArrayList<>();
        SeekBar volume;
        boolean userDragging = false;

        final boolean wide;
        Bitmap art;
        String artUrl;
        ImageView artView;
        View artFade;

        Tile(PanelLayout.Item item, int kind, int tab, boolean wide) {
            this.item = item;
            this.kind = kind;
            this.tab = tab;
            this.wide = wide;
            this.camera = kind == CAMERA;
            bg.setCornerRadius(dp(16));
            bg.setColor(TILE_OFF);
            root = kind == CAMERA ? buildCamera() : kind == MEDIA ? buildMedia()
                    : kind == LAMP ? buildLamp() : buildNormal();
            root.setBackground(bg);
            root.setClickable(true);
            root.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { onTap(); }
            });
            root.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) { return onLongTap(); }
            });
        }

        private View buildNormal() {
            LinearLayout t = new LinearLayout(MainActivity.this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setPadding(dp(12), dp(10), dp(12), dp(10));
            icon = new TextView(MainActivity.this);
            icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
            name = new TextView(MainActivity.this);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            name.setMaxLines(2);
            name.setPadding(0, dp(4), 0, 0);
            state = new TextView(MainActivity.this);
            state.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            state.setSingleLine(true);
            t.addView(icon);
            t.addView(name, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            t.addView(state);
            return t;
        }

        /** Lámpara: dibujo grande y nombre grande (en horizontal si la baldosa es ancha). */
        private View buildLamp() {
            int type = IconView.lightType(item.icon);
            lamp = new IconView(MainActivity.this, type >= 0 ? type : IconView.LAMP);
            name = new TextView(MainActivity.this);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, wide ? 24 : 20);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setMaxLines(2);
            name.setLineSpacing(0, 0.9f);
            state = new TextView(MainActivity.this);
            state.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            state.setSingleLine(true);
            if (wide) {
                LinearLayout t = new LinearLayout(MainActivity.this);
                t.setOrientation(LinearLayout.HORIZONTAL);
                t.setGravity(Gravity.CENTER_VERTICAL);
                t.setPadding(dp(16), dp(8), dp(16), dp(8));
                t.addView(lamp, new LinearLayout.LayoutParams(dp(72), dp(72)));
                LinearLayout texts = new LinearLayout(MainActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(dp(16), 0, 0, 0);
                texts.addView(name);
                texts.addView(state);
                t.addView(texts, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                return t;
            }
            LinearLayout t = new LinearLayout(MainActivity.this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setPadding(dp(12), dp(8), dp(12), dp(10));
            t.addView(lamp, new LinearLayout.LayoutParams(dp(60), dp(60)));
            name.setPadding(0, dp(2), 0, 0);
            t.addView(name, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            t.addView(state);
            return t;
        }

        private IconView mediaButton(int type, final String service, int sizeDp, int bgColor) {
            IconView b = new IconView(MainActivity.this, type);
            b.setColor(TEXT);
            int pad = dp(sizeDp / 4f);
            b.setPadding(pad, pad, pad, pad);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(bgColor);
            b.setBackground(g);
            b.setClickable(true);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(final View v) {
                    v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(70).withEndAction(
                            new Runnable() {
                                @Override public void run() {
                                    v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                                }
                            }).start();
                    if (ha != null) ha.callService("media_player", service, item.entityId, null);
                }
            });
            mediaIcons.add(b);
            return b;
        }

        /** Reproductor con la carátula (o el logo de la emisora) de fondo, como en HA. */
        private View buildMedia() {
            FrameLayout f = new FrameLayout(MainActivity.this);
            artView = new ImageView(MainActivity.this);
            // Imagen completa, ajustada a la altura y pegada a la derecha (sin zoom)
            artView.setScaleType(ImageView.ScaleType.FIT_END);
            artView.setAdjustViewBounds(false);
            f.addView(artView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            artFade = new View(MainActivity.this);
            f.addView(artFade, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            f.addView(buildMediaContent(), new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            f.setClipToOutline(true); // respeta las esquinas redondeadas
            return f;
        }

        /** Pone la carátula a la derecha; difuminada si es una emisora (logo). */
        void setArt(Bitmap bmp, boolean blur) {
            if (artView == null) return;
            if (bmp == null) {
                artView.setImageDrawable(null);
                return;
            }
            Bitmap shown = bmp;
            if (blur) {
                int w = Math.max(8, bmp.getWidth() / 12), h = Math.max(8, bmp.getHeight() / 12);
                Bitmap small = Bitmap.createScaledBitmap(bmp, w, h, true);
                Bitmap smaller = Bitmap.createScaledBitmap(small, Math.max(4, w / 2),
                        Math.max(4, h / 2), true);
                shown = Bitmap.createScaledBitmap(smaller, bmp.getWidth(), bmp.getHeight(), true);
            }
            artView.setImageBitmap(shown);
        }

        /** Reproductor: nombre, fuente, lo que suena, controles grandes y volumen. */
        private View buildMediaContent() {
            LinearLayout t = new LinearLayout(MainActivity.this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setPadding(dp(18), dp(14), dp(18), dp(12));

            LinearLayout top = new LinearLayout(MainActivity.this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            // Etiqueta: "Lista de Spotify" o "Emisora"
            badge = new LinearLayout(MainActivity.this);
            badge.setOrientation(LinearLayout.HORIZONTAL);
            badge.setGravity(Gravity.CENTER_VERTICAL);
            badge.setPadding(dp(10), dp(5), dp(14), dp(5));
            badgeIcon = new IconView(MainActivity.this, IconView.PLAYLIST);
            badgeIcon.setColor(Color.WHITE);
            badge.addView(badgeIcon, new LinearLayout.LayoutParams(dp(22), dp(22)));
            badgeText = new TextView(MainActivity.this);
            badgeText.setTextColor(Color.WHITE);
            badgeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            badgeText.setTypeface(Typeface.DEFAULT_BOLD);
            badgeText.setPadding(dp(8), 0, 0, 0);
            badge.addView(badgeText);
            badge.setVisibility(View.GONE);
            top.addView(badge);
            name = new TextView(MainActivity.this);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            name.setSingleLine(true);
            name.setPadding(dp(12), 0, dp(8), 0);
            top.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            source = new TextView(MainActivity.this);
            source.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            source.setTextColor(TEXT);
            source.setTypeface(Typeface.DEFAULT_BOLD);
            source.setGravity(Gravity.CENTER);
            source.setMinHeight(dp(54));
            source.setMinWidth(dp(150));
            source.setPadding(dp(22), dp(10), dp(22), dp(10));
            GradientDrawable sg = new GradientDrawable();
            sg.setCornerRadius(dp(27));
            sg.setColor(Color.parseColor("#4DFFFFFF"));
            sg.setStroke(dp(1), Color.parseColor("#80FFFFFF"));
            source.setBackground(sg);
            source.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showSourceDialog(item.entityId, title()); }
            });
            top.addView(source);
            t.addView(top);

            LinearLayout now = new LinearLayout(MainActivity.this);
            now.setOrientation(LinearLayout.VERTICAL);
            now.setGravity(Gravity.CENTER_VERTICAL);
            mediaTitle = new TextView(MainActivity.this);
            mediaTitle.setTextColor(TEXT);
            mediaTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
            mediaTitle.setTypeface(Typeface.DEFAULT_BOLD);
            mediaTitle.setMaxLines(2);
            mediaTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
            mediaTitle.setLineSpacing(0, 0.92f);
            state = new TextView(MainActivity.this);
            state.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
            state.setSingleLine(true);
            state.setEllipsize(android.text.TextUtils.TruncateAt.END);
            state.setPadding(0, dp(4), 0, 0);
            now.addView(mediaTitle);
            now.addView(state);
            t.addView(now, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            // Controles grandes: ⏮ ⏯ ⏭
            LinearLayout controls = new LinearLayout(MainActivity.this);
            controls.setOrientation(LinearLayout.HORIZONTAL);
            controls.setGravity(Gravity.CENTER);
            int dim = Color.parseColor("#26FFFFFF");
            LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(dp(68), dp(68));
            small.setMargins(dp(14), 0, dp(14), 0);
            LinearLayout.LayoutParams big = new LinearLayout.LayoutParams(dp(84), dp(84));
            big.setMargins(dp(14), 0, dp(14), 0);
            shuffle = new IconView(MainActivity.this, IconView.SHUFFLE);
            shuffle.setColor(TEXT_DIM);
            int sp = dp(14);
            shuffle.setPadding(sp, sp, sp, sp);
            GradientDrawable shg = new GradientDrawable();
            shg.setShape(GradientDrawable.OVAL);
            shg.setColor(dim);
            shuffle.setBackground(shg);
            shuffle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (ha == null) return;
                    JSONObject st = states.get(item.entityId);
                    JSONObject a = st == null ? null : st.optJSONObject("attributes");
                    boolean cur = a != null && a.optBoolean("shuffle");
                    try {
                        JSONObject data = new JSONObject();
                        data.put("shuffle", !cur);
                        ha.callService("media_player", "shuffle_set", item.entityId, data);
                    } catch (JSONException ignored) { }
                }
            });
            LinearLayout.LayoutParams shp = new LinearLayout.LayoutParams(dp(60), dp(60));
            shp.setMargins(dp(10), 0, dp(10), 0);
            controls.addView(shuffle, shp);
            controls.addView(mediaButton(IconView.PREV, "media_previous_track", 68, dim), small);
            playPause = mediaButton(IconView.PLAY_PAUSE, "media_play_pause", 84, ACCENT);
            playPause.setColor(Color.parseColor("#0B1B33"));
            controls.addView(playPause, big);
            controls.addView(mediaButton(IconView.NEXT, "media_next_track", 68, dim), small);
            t.addView(controls);

            // Encendido + volumen
            LinearLayout vol = new LinearLayout(MainActivity.this);
            vol.setOrientation(LinearLayout.HORIZONTAL);
            vol.setGravity(Gravity.CENTER_VERTICAL);
            vol.setPadding(0, dp(10), 0, 0);
            LinearLayout.LayoutParams sq = new LinearLayout.LayoutParams(dp(52), dp(52));
            sq.setMargins(dp(4), 0, dp(4), 0);
            power = mediaButton(IconView.POWER, "toggle", 52, dim);
            vol.addView(power, sq);
            vol.addView(mediaButton(IconView.VOL_DOWN, "volume_down", 52, dim), sq);
            volume = new SeekBar(MainActivity.this);
            volume.setMax(100);
            volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar sb, int p, boolean user) {
                    if (user) volText.setText(p + "%");
                }
                @Override public void onStartTrackingTouch(SeekBar sb) { userDragging = true; }
                @Override public void onStopTrackingTouch(SeekBar sb) {
                    userDragging = false;
                    if (ha == null) return;
                    try {
                        JSONObject data = new JSONObject();
                        data.put("volume_level", sb.getProgress() / 100.0);
                        ha.callService("media_player", "volume_set", item.entityId, data);
                    } catch (JSONException ignored) { }
                }
            });
            vol.addView(volume, new LinearLayout.LayoutParams(0, dp(52), 1f));
            vol.addView(mediaButton(IconView.VOL_UP, "volume_up", 52, dim), sq);
            volText = new TextView(MainActivity.this);
            volText.setTextColor(TEXT);
            volText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            volText.setGravity(Gravity.CENTER);
            vol.addView(volText, new LinearLayout.LayoutParams(dp(56),
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            t.addView(vol);
            return t;
        }

        private View buildCamera() {
            FrameLayout f = new FrameLayout(MainActivity.this);
            f.setPadding(dp(2), dp(2), dp(2), dp(2));
            image = new ImageView(MainActivity.this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            f.addView(image, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            name = new TextView(MainActivity.this);
            name.setTextColor(Color.WHITE);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            name.setBackgroundColor(Color.parseColor("#88000000"));
            name.setPadding(dp(10), dp(4), dp(10), dp(4));
            f.addView(name, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.START));
            return f;
        }

        String title() {
            return item.customName != null ? item.customName
                    : EntityUi.name(item.entityId, states.get(item.entityId));
        }

        void setImage(Bitmap bmp) {
            if (image != null) image.setImageBitmap(bmp);
        }

        void bind(JSONObject st) {
            String eid = item.entityId;
            boolean unavailable = st == null || "unavailable".equals(st.optString("state"));
            root.setAlpha(unavailable ? 0.45f : 1f);
            name.setText(title());
            if (camera) return;

            boolean active = EntityUi.isActive(eid, st);
            boolean alert = active && EntityUi.isAlert(eid, st);
            if (kind == MEDIA) {
                bindMedia(st, active);
                return;
            }
            if (item.highlight) {
                // Destacada: marco azul claro siempre; encendida en turquesa
                bg.setColor(active ? Color.parseColor("#4DD0E1") : Color.parseColor("#17323A"));
                bg.setStroke(dp(3), Color.parseColor("#4DD0E1"));
            } else {
                bg.setColor(alert ? TILE_ALERT : active ? TILE_ON : TILE_OFF);
            }
            if (kind == LAMP) {
                lamp.setOn(active);
            } else {
                icon.setText(EntityUi.icon(eid, st));
            }
            state.setText(EntityUi.stateText(eid, st));
            name.setTextColor(active ? Color.parseColor("#1A1A1A") : TEXT);
            state.setTextColor(active ? Color.parseColor("#3A2A0A")
                    : item.highlight ? Color.parseColor("#80DEEA") : TEXT_DIM);
        }

        private void bindMedia(JSONObject st, boolean active) {
            String s = st == null ? "" : st.optString("state");
            boolean off = st == null || "off".equals(s) || "unavailable".equals(s);
            int cardColor = off ? TILE_OFF : Color.parseColor("#22304A");
            bg.setColor(cardColor);
            // Degradado del color de la tarjeta hacia la carátula (a la derecha)
            GradientDrawable fade = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{cardColor, cardColor,
                            Color.argb(170, Color.red(cardColor), Color.green(cardColor),
                                    Color.blue(cardColor)),
                            Color.argb(40, Color.red(cardColor), Color.green(cardColor),
                                    Color.blue(cardColor))});
            artFade.setBackground(fade);
            JSONObject attrs = st == null ? null : st.optJSONObject("attributes");
            String pic = off || attrs == null ? null : attrs.optString("entity_picture", null);
            if (pic == null || pic.isEmpty()) {
                artUrl = null;
                setArt(null, false);
            } else if (!pic.equals(artUrl) && cams != null) {
                artUrl = pic;
                // Emisora: sin artista o con canal → logo difuminado; canción → carátula nítida
                final boolean radio = attrs.optString("source", "").toLowerCase().contains("radio")
                        || attrs.optString("media_artist", "").isEmpty()
                        || !attrs.optString("media_channel", "").isEmpty()
                        || "channel".equals(attrs.optString("media_content_type"));
                final String requested = pic;
                cams.loadUrl(pic, dp(400), new CameraLoader.Target() {
                    @Override public void onImage(Bitmap bmp) {
                        if (requested.equals(artUrl)) setArt(bmp, radio);
                    }
                });
            }
            name.setTextColor(TEXT_DIM);
            state.setTextColor(Color.parseColor("#C8CDD3"));
            JSONObject at = st == null ? null : st.optJSONObject("attributes");
            String mt = at == null ? "" : at.optString("media_title", "");
            String ma = at == null ? "" : at.optString("media_artist", "");
            if (ma.isEmpty() && at != null) ma = at.optString("media_album_name", "");
            if (off || mt.isEmpty()) {
                mediaTitle.setText(off ? "Apagado" : EntityUi.translate(s));
                state.setText("");
            } else {
                mediaTitle.setText(mt);
                state.setText(ma);
            }
            // Etiqueta de lo que suena
            String cid = at == null ? "" : at.optString("media_content_id", "").toLowerCase();
            String ctype = at == null ? "" : at.optString("media_content_type", "").toLowerCase();
            boolean isRadio = cid.contains("radio") || cid.contains("tunein")
                    || "channel".equals(ctype) || "radio".equals(ctype)
                    || (at != null && at.optString("source", "").toLowerCase().contains("radio"));
            boolean isSpotify = !isRadio && (cid.contains("spotify")
                    || (at != null && at.optString("entity_picture", "").contains("scdn")));
            if (off || (!isRadio && !isSpotify)) {
                badge.setVisibility(View.GONE);
            } else {
                badge.setVisibility(View.VISIBLE);
                GradientDrawable bgb = new GradientDrawable();
                bgb.setCornerRadius(dp(16));
                bgb.setColor(isRadio ? Color.parseColor("#1E88E5") : Color.parseColor("#1DB954"));
                badge.setBackground(bgb);
                badgeIcon.setType(isRadio ? IconView.RADIO : IconView.PLAYLIST);
                badgeText.setText(isRadio ? "Emisora" : "Lista de Spotify");
            }
            boolean sh = at != null && at.optBoolean("shuffle");
            shuffle.setColor(sh ? Color.parseColor("#1DB954") : TEXT_DIM);
            shuffle.setVisibility(at != null && at.has("shuffle") ? View.VISIBLE : View.GONE);
            playPause.setOn("playing".equals(s));
            power.setColor(off ? TEXT_DIM : Color.parseColor("#81C995"));
            JSONObject a = st == null ? null : st.optJSONObject("attributes");
            String src = a == null ? "" : a.optString("source", "");
            boolean hasSources = a != null && a.optJSONArray("source_list") != null;
            source.setVisibility(hasSources || !src.isEmpty() ? View.VISIBLE : View.GONE);
            source.setText((src.isEmpty() ? "Fuente" : src) + "  ▾");
            if (a != null && a.has("volume_level")) {
                int v = (int) Math.round(a.optDouble("volume_level", 0) * 100);
                if (!userDragging) volume.setProgress(v);
                volText.setText(v + "%");
            } else {
                volText.setText(off ? "" : "—");
            }
        }

        void onTap() {
            String eid = item.entityId;
            if (camera) {
                showCameraFull(eid);
                return;
            }
            if (kind == MEDIA) return; // usa sus propios botones
            if (!EntityUi.isTappable(eid)) return;
            root.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).withEndAction(new Runnable() {
                @Override public void run() {
                    root.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                }
            }).start();
            EntityUi.tap(ha, eid, states.get(eid));
        }

        boolean onLongTap() {
            if ("light".equals(EntityUi.domain(item.entityId))) {
                showBrightnessDialog(item.entityId, title());
                return true;
            }
            return false;
        }
    }
}
