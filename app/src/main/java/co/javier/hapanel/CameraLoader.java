package co.javier.hapanel;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/** Descarga la imagen de una cámara de HA (camera_proxy) y la reduce para ahorrar memoria. */
public class CameraLoader {

    public interface Target {
        void onImage(Bitmap bmp);
    }

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String base;
    private final String token;

    public CameraLoader(String baseUrl, String token) {
        String u = baseUrl.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        this.base = u;
        this.token = token;
    }

    /** @param maxWidth ancho máximo en píxeles de la imagen resultante */
    public void load(String entityId, JSONObject state, final int maxWidth, final Target target) {
        String path = null;
        if (state != null) {
            JSONObject a = state.optJSONObject("attributes");
            if (a != null) path = a.optString("entity_picture", null);
        }
        if (path == null || path.isEmpty()) path = "/api/camera_proxy/" + entityId;
        loadUrl(path, maxWidth, target);
    }

    /** URL absoluta de una ruta de HA ("/api/..."). */
    public String absolute(String path) {
        return path.startsWith("http") ? path : base + path;
    }

    /** Servidor de Music Assistant (mismo equipo que HA, puerto 8095) para hacer de proxy. */
    private String maBase() {
        try {
            java.net.URL u = new java.net.URL(base);
            return "http://" + u.getHost() + ":8095";
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Descarga cualquier imagen (ruta "/api/..." de HA o URL completa).
     * Las https externas se piden primero al proxy de imágenes de Music Assistant, porque
     * Android 5 no reconoce muchos certificados actuales; si falla, se intenta directo.
     */
    public void loadUrl(String path, final int maxWidth, final Target target) {
        final String url = absolute(path);
        String ma = maBase();
        if (url.startsWith("https://") && ma != null) {
            String proxied;
            try {
                proxied = ma + "/imageproxy?path=" + java.net.URLEncoder.encode(url, "UTF-8")
                        + "&provider=builtin&size=" + Math.max(64, Math.min(512, maxWidth));
            } catch (java.io.UnsupportedEncodingException e) {
                proxied = null;
            }
            if (proxied != null) {
                fetch(proxied, false, maxWidth, target, url);
                return;
            }
        }
        fetch(url, true, maxWidth, target, null);
    }

    private void fetch(String url, boolean auth, final int maxWidth, final Target target,
                       final String fallback) {
        if (url.startsWith(base)) {
            // Evita que algún caché intermedio devuelva la misma imagen (cámaras)
            url += (url.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
        }
        Request req;
        try {
            Request.Builder b = new Request.Builder().url(url);
            if (auth) b.header("Authorization", "Bearer " + token);
            req = b.build();
        } catch (IllegalArgumentException e) {
            if (fallback != null) fetch(fallback, true, maxWidth, target, null);
            return;
        }
        http.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                if (fallback != null) fetch(fallback, true, maxWidth, target, null);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                ResponseBody body = response.body();
                if (!response.isSuccessful() || body == null) {
                    response.close();
                    if (fallback != null) fetch(fallback, true, maxWidth, target, null);
                    return;
                }
                byte[] bytes = body.bytes();
                response.close();
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
                int sample = 1;
                while (o.outWidth / (sample * 2) >= maxWidth) sample *= 2;
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = sample;
                o2.inPreferredConfig = Bitmap.Config.RGB_565;
                final Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o2);
                if (bmp == null) {
                    if (fallback != null) fetch(fallback, true, maxWidth, target, null);
                    return;
                }
                main.post(new Runnable() {
                    @Override public void run() { target.onImage(bmp); }
                });
            }
        });
    }

    public void cancelAll() {
        http.dispatcher().cancelAll();
    }
}
