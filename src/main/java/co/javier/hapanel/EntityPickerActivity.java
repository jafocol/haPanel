package co.javier.hapanel;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Se conecta a HA, lista las entidades y deja marcar cuáles mostrar. */
public class EntityPickerActivity extends Activity implements HaClient.Listener {

    /** Dominios que tiene sentido poner en un panel. */
    private static final Set<String> USEFUL = new HashSet<>(Arrays.asList(
            "light", "switch", "fan", "input_boolean", "cover", "lock", "scene", "script",
            "automation", "button", "input_button", "media_player", "climate", "sensor",
            "binary_sensor", "person", "weather", "siren", "humidifier", "input_number",
            "number", "sun"));

    private HaClient ha;
    private final List<String> all = new ArrayList<>();
    private final List<String> shown = new ArrayList<>();
    private final Map<String, String> names = new HashMap<>();
    // Conserva el orden en que se eligieron
    private final LinkedHashSet<String> selected = new LinkedHashSet<>();
    private TextView status;
    private EditText filter;
    private Adapter adapter;

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Elegir entidades");
        selected.addAll(PanelLayout.parse(Prefs.layout(this)).entityIds());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(8), dp(16), dp(8));

        status = new TextView(this);
        status.setText("Conectando…");
        root.addView(status);

        filter = new EditText(this);
        filter.setHint("Buscar (ej. sala, light., temperatura)");
        filter.setSingleLine(true);
        filter.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { applyFilter(); }
        });
        root.addView(filter);

        ListView list = new ListView(this);
        adapter = new Adapter();
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button save = new Button(this);
        save.setText("Guardar selección");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Prefs.saveLayout(EntityPickerActivity.this, PanelLayout.mergeSelection(
                        Prefs.layout(EntityPickerActivity.this), new ArrayList<>(selected)));
                Toast.makeText(EntityPickerActivity.this,
                        selected.size() + " entidades guardadas", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        root.addView(save);

        setContentView(root);

        ha = new HaClient(Prefs.url(this), Prefs.token(this), false, this);
        ha.connect();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ha != null) ha.close();
    }

    private void applyFilter() {
        String q = filter.getText().toString().trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (String id : all) {
            if (q.isEmpty() || id.toLowerCase(Locale.ROOT).contains(q)
                    || names.get(id).toLowerCase(Locale.ROOT).contains(q)) {
                shown.add(id);
            }
        }
        adapter.notifyDataSetChanged();
    }

    // ---- HaClient.Listener ----

    @Override
    public void onStatus(String text, boolean connected) {
        if (all.isEmpty()) status.setText(text);
    }

    @Override
    public void onAllStates(JSONArray arr) {
        all.clear();
        names.clear();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String id = o.optString("entity_id");
            if (!USEFUL.contains(EntityUi.domain(id))) continue;
            all.add(id);
            names.put(id, EntityUi.name(id, o));
        }
        Collections.sort(all, new Comparator<String>() {
            @Override public int compare(String a, String b) {
                int d = EntityUi.domain(a).compareTo(EntityUi.domain(b));
                return d != 0 ? d : names.get(a).compareToIgnoreCase(names.get(b));
            }
        });
        status.setText(all.size() + " entidades · " + selected.size() + " elegidas");
        applyFilter();
        // Ya tenemos la lista: no hace falta seguir conectado
        if (ha != null) {
            ha.close();
            ha = null;
        }
    }

    @Override
    public void onStateChanged(String entityId, JSONObject newState) { }

    @Override
    public void onAuthFailed(String message) {
        status.setText("Home Assistant rechazó el token: " + message
                + "\nVuelve atrás y revísalo.");
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            CheckBox cb = convert instanceof CheckBox ? (CheckBox) convert
                    : new CheckBox(EntityPickerActivity.this);
            final String id = shown.get(pos);
            cb.setOnCheckedChangeListener(null);
            cb.setText(names.get(id) + "\n" + id);
            cb.setPadding(dp(8), dp(10), dp(8), dp(10));
            cb.setChecked(selected.contains(id));
            cb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (((CheckBox) v).isChecked()) selected.add(id);
                    else selected.remove(id);
                    status.setText(all.size() + " entidades · " + selected.size() + " elegidas");
                }
            });
            return cb;
        }
    }
}
