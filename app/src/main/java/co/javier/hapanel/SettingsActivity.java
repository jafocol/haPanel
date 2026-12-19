package co.javier.hapanel;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private EditText url, token, columns;
    private CheckBox keepOn, boot, charging;

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Configuración de HA Panel");

        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(16), dp(24), dp(24));
        scroll.addView(box);

        box.addView(label("Dirección de Home Assistant (red local)"));
        url = new EditText(this);
        url.setHint("http://192.168.1.10:8123");
        url.setSingleLine(true);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        box.addView(url);

        box.addView(label("Token de acceso de larga duración\n(Perfil → Seguridad → Crear token)"));
        token = new EditText(this);
        token.setHint("eyJhbGciOi…");
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        token.setMaxLines(4);
        box.addView(token);

        box.addView(label("Columnas de baldosas"));
        columns = new EditText(this);
        columns.setInputType(InputType.TYPE_CLASS_NUMBER);
        columns.setSingleLine(true);
        box.addView(columns);

        keepOn = new CheckBox(this);
        keepOn.setText("Mantener la pantalla encendida");
        box.addView(keepOn);

        charging = new CheckBox(this);
        charging.setText("…solo mientras está cargando (en batería se apaga para ahorrar)");
        box.addView(charging);

        boot = new CheckBox(this);
        boot.setText("Abrir automáticamente al encender la tablet");
        box.addView(boot);

        Button pick = new Button(this);
        pick.setText("Guardar y elegir entidades…");
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (save()) startActivity(new Intent(SettingsActivity.this, EntityPickerActivity.class));
            }
        });
        box.addView(pick);

        Button edit = new Button(this);
        edit.setText("Editar diseño (pestañas, secciones, nombres)…");
        edit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (save()) startActivity(new Intent(SettingsActivity.this, LayoutEditorActivity.class));
            }
        });
        box.addView(edit);

        Button done = new Button(this);
        done.setText("Guardar y volver al panel");
        done.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (save()) finish();
            }
        });
        box.addView(done);

        TextView version = new TextView(this);
        String v = "?";
        try {
            v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) { }
        version.setText("HA Panel versión " + v);
        version.setPadding(0, dp(20), 0, 0);
        box.addView(version);

        url.setText(Prefs.url(this));
        token.setText(Prefs.token(this));
        columns.setText(String.valueOf(Prefs.columns(this)));
        keepOn.setChecked(Prefs.keepScreenOn(this));
        charging.setChecked(Prefs.onlyWhileCharging(this));
        boot.setChecked(Prefs.startOnBoot(this));

        setContentView(scroll);
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setPadding(0, dp(16), 0, dp(4));
        return t;
    }

    private boolean save() {
        String u = url.getText().toString().trim();
        // El token no lleva espacios ni saltos de línea: se limpian por si se pegó con ellos
        String t = token.getText().toString().replaceAll("\\s+", "");
        int c;
        try {
            c = Integer.parseInt(columns.getText().toString().trim());
        } catch (NumberFormatException e) {
            c = 4;
        }
        c = Math.max(1, Math.min(8, c));
        if (u.isEmpty() || t.isEmpty()) {
            Toast.makeText(this, "Falta la dirección o el token", Toast.LENGTH_LONG).show();
            return false;
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://" + u;
        Prefs.saveConnection(this, u, t, c, keepOn.isChecked(), boot.isChecked());
        Prefs.setOnlyWhileCharging(this, charging.isChecked());
        return true;
    }

    @Override
    public void onBackPressed() {
        if (Prefs.isConfigured(this)) {
            super.onBackPressed();
        } else {
            // Sin configuración no hay panel al que volver
            moveTaskToBack(true);
        }
    }
}
