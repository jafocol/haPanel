package co.javier.hapanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Edición directa del diseño en texto (pestañas, secciones, nombres). */
public class LayoutEditorActivity extends Activity {

    private EditText editor;

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(8), dp(16), dp(8));

        TextView help = new TextView(this);
        help.setText("# Pestaña    ## Sección    entidad = Nombre    // comentario");
        help.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        root.addView(help);

        editor = new EditText(this);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setHorizontallyScrolling(true);
        editor.setText(Prefs.layout(this));
        root.addView(editor, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        Button reset = new Button(this);
        reset.setText("Panel predeterminado");
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(LayoutEditorActivity.this)
                        .setMessage("¿Volver al panel predeterminado? Se pierden los cambios.")
                        .setPositiveButton("Sí", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                Prefs.resetLayout(LayoutEditorActivity.this);
                                editor.setText(Prefs.layout(LayoutEditorActivity.this));
                            }
                        })
                        .setNegativeButton("No", null)
                        .show();
            }
        });
        buttons.addView(reset, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button save = new Button(this);
        save.setText("Guardar");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Prefs.saveLayout(LayoutEditorActivity.this, editor.getText().toString());
                Toast.makeText(LayoutEditorActivity.this, "Diseño guardado", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        buttons.addView(save, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(buttons);

        setContentView(root);
    }
}
