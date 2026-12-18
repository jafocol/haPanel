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

    /** Descarga cualquier imagen de HA (ruta "/api/..." o URL completa). */
    public void loadUrl(String path, final int maxWidth, final Target target) {
        String url = absolute(path);
        // Evita que algún caché intermedio devuelva la misma imagen
        url += (url.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();

        Request req;
        try {
            req = new Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer " + token)
                    .build();
        } catch (IllegalArgumentException e) {
            return;
        }
        http.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                ResponseBody body = response.body();
                if (!response.isSuccessful() || body == null) {
                    response.close();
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
                if (bmp == null) return;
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
