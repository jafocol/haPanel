package co.javier.hapanel;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Configuración guardada en la tablet. */
public final class Prefs {
    private static final String FILE = "hapanel";

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String url(Context c) { return sp(c).getString("url", ""); }
    public static String token(Context c) { return sp(c).getString("token", ""); }
    public static int columns(Context c) { return sp(c).getInt("columns", 4); }
    public static boolean keepScreenOn(Context c) { return sp(c).getBoolean("keep_on", true); }
    public static boolean startOnBoot(Context c) { return sp(c).getBoolean("boot", true); }

    public static List<String> entities(Context c) {
        String raw = sp(c).getString("entities", "");
        List<String> out = new ArrayList<>();
        for (String s : raw.split(",")) {
            s = s.trim();
            if (!s.isEmpty()) out.add(s);
        }
        return out;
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

    public static void saveEntities(Context c, List<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        sp(c).edit().putString("entities", sb.toString()).apply();
    }

    public static boolean isConfigured(Context c) {
        return !url(c).isEmpty() && !token(c).isEmpty();
    }
}
