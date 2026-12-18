package co.javier.hapanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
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
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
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
    static final int TEXT = Color.parseColor("#E8EAED");
    static final int TEXT_DIM = Color.parseColor("#9AA0A6");

    private HaClient ha;
    private final Map<String, JSONObject> states = new HashMap<>();
    private final List<String> entityIds = new ArrayList<>();
    private TileAdapter adapter;
    private GridView grid;
    private TextView clock, date, status, emptyHint;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("EEEE d 'de' MMMM", new Locale("es", "CO"));

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            Date now = new Date();
            clock.setText(timeFmt.format(now));
            String d = dateFmt.format(now);
            date.setText(d.isEmpty() ? d : Character.toUpperCase(d.charAt(0)) + d.substring(1));
            handler.postDelayed(this, 1000 * (60 - (now.getTime() / 1000) % 60));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(12), dp(16), dp(12));

        // Encabezado: reloj + fecha + estado. Pulsación larga = ajustes.
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        clock = new TextView(this);
        clock.setTextColor(TEXT);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 52);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        header.addView(clock);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), 0, 0, 0);
        date = new TextView(this);
        date.setTextColor(TEXT);
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        status = new TextView(this);
        status.setTextColor(TEXT_DIM);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        col.addView(date);
        col.addView(status);
        header.addView(col, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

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

        emptyHint = new TextView(this);
        emptyHint.setTextColor(TEXT_DIM);
        emptyHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        emptyHint.setPadding(0, dp(24), 0, 0);
        emptyHint.setText("No hay entidades elegidas.\nMantén pulsado ⚙ para configurar.");
        emptyHint.setVisibility(View.GONE);
        root.addView(emptyHint);

        grid = new GridView(this);
        grid.setVerticalSpacing(dp(10));
        grid.setHorizontalSpacing(dp(10));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(android.R.color.transparent);
        grid.setPadding(0, dp(12), 0, 0);
        grid.setClipToPadding(false);
        adapter = new TileAdapter(this);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                String eid = entityIds.get(pos);
                if (EntityUi.isTappable(eid)) {
                    v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).withEndAction(
                            new ScaleBack(v)).start();
                    EntityUi.tap(ha, eid, states.get(eid));
                }
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> p, View v, int pos, long id) {
                String eid = entityIds.get(pos);
                if ("light".equals(EntityUi.domain(eid))) {
                    showBrightnessDialog(eid);
                    return true;
                }
                return false;
            }
        });
        root.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private static class ScaleBack implements Runnable {
        private final View v;
        ScaleBack(View v) { this.v = v; }
        @Override public void run() { v.animate().scaleX(1f).scaleY(1f).setDuration(120).start(); }
    }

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
        grid.setNumColumns(Prefs.columns(this));
        entityIds.clear();
        entityIds.addAll(Prefs.entities(this));
        emptyHint.setVisibility(entityIds.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();

        if (ha != null) ha.close();
        ha = new HaClient(Prefs.url(this), Prefs.token(this), true, this);
        ha.connect();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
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

    private void showBrightnessDialog(final String eid) {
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
        final SeekBar bar = new SeekBar(this);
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
                .setTitle(EntityUi.name(eid, st))
                .setView(box)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    // ---- HaClient.Listener ----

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
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onStateChanged(String entityId, JSONObject newState) {
        states.put(entityId, newState);
        int pos = entityIds.indexOf(entityId);
        if (pos < 0) return;
        // Actualiza solo la baldosa visible que cambió
        int first = grid.getFirstVisiblePosition();
        View v = grid.getChildAt(pos - first);
        if (v != null) adapter.getView(pos, v, grid);
    }

    @Override
    public void onAuthFailed(String message) {
        status.setText("○ Token rechazado: " + message);
        status.setTextColor(Color.parseColor("#F28B82"));
    }

    // ---- Baldosas ----

    private class TileAdapter extends BaseAdapter {
        private final Context ctx;

        TileAdapter(Context ctx) { this.ctx = ctx; }

        @Override public int getCount() { return entityIds.size(); }
        @Override public Object getItem(int i) { return entityIds.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            Holder h;
            if (convert == null) {
                LinearLayout tile = new LinearLayout(ctx);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setPadding(dp(14), dp(12), dp(14), dp(12));
                tile.setLayoutParams(new AbsListView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(130)));
                h = new Holder();
                h.bg = new GradientDrawable();
                h.bg.setCornerRadius(dp(14));
                tile.setBackground(h.bg);

                h.icon = new TextView(ctx);
                h.icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
                h.name = new TextView(ctx);
                h.name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                h.name.setMaxLines(2);
                h.name.setPadding(0, dp(6), 0, 0);
                h.state = new TextView(ctx);
                h.state.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                h.state.setSingleLine(true);

                tile.addView(h.icon);
                tile.addView(h.name, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
                tile.addView(h.state);
                tile.setTag(h);
                convert = tile;
            } else {
                h = (Holder) convert.getTag();
            }

            String eid = entityIds.get(pos);
            JSONObject st = states.get(eid);
            boolean active = EntityUi.isActive(eid, st);
            boolean unavailable = st == null || "unavailable".equals(st.optString("state"));

            h.bg.setColor(active ? TILE_ON : TILE_OFF);
            h.icon.setText(EntityUi.icon(eid, st));
            h.name.setText(EntityUi.name(eid, st));
            h.state.setText(EntityUi.stateText(eid, st));
            int fg = active ? Color.parseColor("#1A1A1A") : TEXT;
            h.name.setTextColor(fg);
            h.state.setTextColor(active ? Color.parseColor("#3A2A0A") : TEXT_DIM);
            convert.setAlpha(unavailable ? 0.5f : 1f);
            return convert;
        }
    }

    private static class Holder {
        GradientDrawable bg;
        TextView icon, name, state;
    }
}
