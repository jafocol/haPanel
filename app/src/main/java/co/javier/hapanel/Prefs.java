package co.javier.hapanel;

import android.content.Context;
import android.content.SharedPreferences;

/** Configuración guardada en la tablet. */
public final class Prefs {
    private static final String FILE = "hapanel";

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String url(Context c) { return sp(c).getString("url", DefaultLayout.URL); }
    public static String token(Context c) { return sp(c).getString("token", ""); }
    public static int columns(Context c) { return sp(c).getInt("columns", 4); }
    public static boolean keepScreenOn(Context c) { return sp(c).getBoolean("keep_on", true); }
    public static boolean onlyWhileCharging(Context c) { return sp(c).getBoolean("only_charging", true); }
    public static void setOnlyWhileCharging(Context c, boolean v) {
        sp(c).edit().putBoolean("only_charging", v).apply();
    }
    public static boolean startOnBoot(Context c) { return sp(c).getBoolean("boot", true); }

    /** Diseño del panel en texto; si nunca se ha cambiado, el predeterminado. */
    public static String layout(Context c) {
        // Mientras no se edite a mano, siempre el predeterminado de esta versión
        if (!sp(c).getBoolean("layout_edited", false)) return DefaultLayout.TEXT;
        return sp(c).getString("layout", DefaultLayout.TEXT);
    }

    public static void saveLayout(Context c, String text) {
        sp(c).edit().putString("layout", text).putBoolean("layout_edited", true).apply();
    }

    public static void resetLayout(Context c) {
        sp(c).edit().remove("layout").remove("layout_edited").apply();
    }

    public static void saveConnection(Context c, String url, String token, int columns,
                                      boolean keepOn, boolean boot) {
        sp(c).edit()
                .putString("url", url)
                .putString("token", token)
                .putInt("columns", columns)
                .putBoolean("keep_on", keepOn)
                .putBoolean("boot", boot)
                .apply();
    }

    public static String get(Context c, String key, String def) {
        return sp(c).getString(key, def);
    }

    public static void put(Context c, String key, String value) {
        sp(c).edit().putString(key, value).apply();
    }

    public static boolean isConfigured(Context c) {
        return !url(c).isEmpty() && !token(c).isEmpty();
    }
}
