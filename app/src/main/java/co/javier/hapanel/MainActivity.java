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

    private LinearLayout content, tabBar;
    private ScrollView scroll;
    private final List<LinearLayout> tabPages = new ArrayList<>();
    private final List<TextView> tabButtons = new ArrayList<>();
    private int currentTab = 0;
    private TextView clock, date, status, weatherIcon, weatherText;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("EEEE d 'de' MMMM", new Locale("es", "CO"));
    private String builtLayout = null;
    private int builtColumns = -1;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            Date now = new Date();
            clock.setText(timeFmt.format(now));
            String d = dateFmt.format(now);
            date.setText(d.isEmpty() ? d : Character.toUpperCase(d.charAt(0)) + d.substring(1));
            handler.postDelayed(this, 1000 * (60 - (now.getTime() / 1000) % 60));
        }
    };

    private final Runnable cameraTick = new Runnable() {
        @Override public void run() {
            refreshCameras();
            handler.postDelayed(this, CAMERA_REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), 0, 0, 0);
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
                    String d = EntityUi.domain(item.entityId);
                    int kind = "camera".equals(d) ? Tile.CAMERA
                            : "media_player".equals(d) ? Tile.MEDIA : Tile.NORMAL;
                    int span = kind == Tile.NORMAL ? 1 : Math.min(2, columns);
                    if (row == null || used + span > columns) {
                        if (row != null) padRow(row, columns - used);
                        row = newRow(page);
                        used = 0;
                    }
                    Tile t = new Tile(item, kind, index);
                    int h = kind == Tile.CAMERA ? 230 : kind == Tile.MEDIA ? 150 : 108;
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
                if (row != null) padRow(row, columns - used);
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
        if (Prefs.keepScreenOn(this)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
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

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
        handler.removeCallbacks(cameraTick);
        if (cams != null) cams.cancelAll();
        if (ha != null) {
            ha.close();
            ha = null;
        }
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
    }

    @Override
    public void onStateChanged(String entityId, JSONObject newState) {
        states.put(entityId, newState);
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
        static final int NORMAL = 0, CAMERA = 1, MEDIA = 2;

        final PanelLayout.Item item;
        final boolean camera;
        final int kind;
        final int tab;
        final View root;
        final GradientDrawable bg = new GradientDrawable();
        TextView icon, name, state;
        ImageView image;

        Tile(PanelLayout.Item item, int kind, int tab) {
            this.item = item;
            this.kind = kind;
            this.tab = tab;
            this.camera = kind == CAMERA;
            bg.setCornerRadius(dp(14));
            bg.setColor(TILE_OFF);
            root = kind == CAMERA ? buildCamera() : kind == MEDIA ? buildMedia() : buildNormal();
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

        /** Reproductor: nombre, lo que suena y botones ⏮ ⏯ ⏭ 🔉 🔊 ⏻ en la misma baldosa. */
        private View buildMedia() {
            LinearLayout t = new LinearLayout(MainActivity.this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setPadding(dp(12), dp(10), dp(12), dp(6));

            LinearLayout top = new LinearLayout(MainActivity.this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            icon = new TextView(MainActivity.this);
            icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
            top.addView(icon);
            LinearLayout texts = new LinearLayout(MainActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(10), 0, 0, 0);
            name = new TextView(MainActivity.this);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            name.setSingleLine(true);
            state = new TextView(MainActivity.this);
            state.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            state.setMaxLines(2);
            texts.addView(name);
            texts.addView(state);
            top.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            t.addView(top, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            LinearLayout buttons = new LinearLayout(MainActivity.this);
            buttons.setOrientation(LinearLayout.HORIZONTAL);
            String[] labels = {"⏻", "⏮", "⏯", "⏭", "🔉", "🔊"};
            final String[] services = {"toggle", "media_previous_track", "media_play_pause",
                    "media_next_track", "volume_down", "volume_up"};
            for (int i = 0; i < labels.length; i++) {
                TextView b = new TextView(MainActivity.this);
                b.setText(labels[i]);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
                b.setGravity(Gravity.CENTER);
                b.setTextColor(TEXT);
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(10));
                g.setColor(Color.parseColor("#33000000"));
                b.setBackground(g);
                final String service = services[i];
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (ha != null) ha.callService("media_player", service, item.entityId, null);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
                lp.setMargins(dp(3), 0, dp(3), 0);
                buttons.addView(b, lp);
            }
            t.addView(buttons);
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
                // El reproductor no cambia de color: tiene botones encima
                bg.setColor(active ? Color.parseColor("#2B3A55") : TILE_OFF);
                icon.setText(EntityUi.icon(eid, st));
                state.setText(EntityUi.mediaText(st));
                name.setTextColor(TEXT);
                state.setTextColor(TEXT_DIM);
                return;
            }
            bg.setColor(alert ? TILE_ALERT : active ? TILE_ON : TILE_OFF);
            icon.setText(EntityUi.icon(eid, st));
            state.setText(EntityUi.stateText(eid, st));
            name.setTextColor(active ? Color.parseColor("#1A1A1A") : TEXT);
            state.setTextColor(active ? Color.parseColor("#3A2A0A") : TEXT_DIM);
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
            String d = EntityUi.domain(item.entityId);
            if ("light".equals(d)) {
                showBrightnessDialog(item.entityId, title());
                return true;
            }
            if ("media_player".equals(d)) {
                showMediaDialog(item.entityId, title());
                return true;
            }
            return false;
        }
    }
}
