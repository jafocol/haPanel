package co.javier.hapanel;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Cliente mínimo de la API WebSocket de Home Assistant.
 * https://developers.home-assistant.io/docs/api/websocket
 *
 * Todos los callbacks del Listener se entregan en el hilo principal (UI).
 */
public class HaClient {

    public interface Listener {
        void onStatus(String text, boolean connected);
        void onAllStates(JSONArray states);
        void onStateChanged(String entityId, JSONObject newState);
        void onAuthFailed(String message);
    }

    /** Respuesta de un comando enviado con {@link #command}. Llega en el hilo principal. */
    public interface ResultCallback {
        void onResult(boolean success, Object result, String error);
    }

    private static final String TAG = "HaClient";

    private final OkHttpClient http;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String wsUrl;
    private final String token;
    private final boolean subscribe;
    private Listener listener;

    private WebSocket ws;
    private int nextId = 1;
    private int getStatesId = -1;
    private boolean closedByUser = false;
    private boolean authFailed = false;
    private volatile boolean authed = false;
    private final Map<Integer, ResultCallback> pending = new HashMap<>();
    private long retryDelayMs = 2000;

    /**
     * @param baseUrl   p. ej. http://192.168.1.10:8123
     * @param subscribe true para recibir cambios de estado en tiempo real
     */
    public HaClient(String baseUrl, String token, boolean subscribe, Listener listener) {
        this.wsUrl = toWebSocketUrl(baseUrl);
        this.token = token;
        this.subscribe = subscribe;
        this.listener = listener;
        this.http = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(30, TimeUnit.SECONDS)
                .build();
    }

    static String toWebSocketUrl(String base) {
        String u = base.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        if (u.startsWith("https://")) u = "wss://" + u.substring(8);
        else if (u.startsWith("http://")) u = "ws://" + u.substring(7);
        else if (!u.startsWith("ws://") && !u.startsWith("wss://")) u = "ws://" + u;
        if (!u.endsWith("/api/websocket")) u = u + "/api/websocket";
        return u;
    }

    public void connect() {
        closedByUser = false;
        authFailed = false;
        open();
    }

    public boolean isReady() { return authed; }

    private void open() {
        authed = false;
        postStatus("Conectando…", false);
        Request req;
        try {
            req = new Request.Builder().url(wsUrl).build();
        } catch (IllegalArgumentException e) {
            postStatus("URL no válida: " + wsUrl, false);
            return;
        }
        ws = http.newWebSocket(req, new WebSocketListener() {
            @Override
            public void onMessage(WebSocket webSocket, String text) {
                handleMessage(webSocket, text);
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                scheduleReconnect("Desconectado");
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                Log.w(TAG, "WebSocket error", t);
                scheduleReconnect("Sin conexión: " + t.getClass().getSimpleName());
            }
        });
    }

    private void handleMessage(WebSocket socket, String text) {
        try {
            JSONObject msg = new JSONObject(text);
            String type = msg.optString("type");
            switch (type) {
                case "auth_required": {
                    JSONObject auth = new JSONObject();
                    auth.put("type", "auth");
                    auth.put("access_token", token);
                    socket.send(auth.toString());
                    break;
                }
                case "auth_ok": {
                    retryDelayMs = 2000;
                    authed = true;
                    postStatus("Conectado", true);
                    synchronized (this) {
                        getStatesId = nextId++;
                        JSONObject get = new JSONObject();
                        get.put("id", getStatesId);
                        get.put("type", "get_states");
                        socket.send(get.toString());
                        if (subscribe) {
                            JSONObject sub = new JSONObject();
                            sub.put("id", nextId++);
                            sub.put("type", "subscribe_events");
                            sub.put("event_type", "state_changed");
                            socket.send(sub.toString());
                        }
                    }
                    break;
                }
                case "auth_invalid": {
                    authFailed = true;
                    final String m = msg.optString("message", "Token no válido");
                    main.post(new Runnable() {
                        @Override public void run() {
                            if (listener != null) listener.onAuthFailed(m);
                        }
                    });
                    socket.close(1000, "auth_invalid");
                    break;
                }
                case "result": {
                    final ResultCallback cb;
                    synchronized (this) {
                        cb = pending.remove(msg.optInt("id"));
                    }
                    if (cb != null) {
                        final boolean ok = msg.optBoolean("success");
                        final Object res = msg.opt("result");
                        JSONObject err = msg.optJSONObject("error");
                        final String errText = err == null ? null : err.optString("message");
                        main.post(new Runnable() {
                            @Override public void run() {
                                if (!closedByUser) cb.onResult(ok, res, errText);
                            }
                        });
                        break;
                    }
                    if (msg.optInt("id") == getStatesId && msg.optBoolean("success")) {
                        final JSONArray arr = msg.optJSONArray("result");
                        if (arr != null) {
                            main.post(new Runnable() {
                                @Override public void run() {
                                    if (listener != null) listener.onAllStates(arr);
                                }
                            });
                        }
                    }
                    break;
                }
                case "event": {
                    JSONObject ev = msg.optJSONObject("event");
                    if (ev == null) break;
                    JSONObject data = ev.optJSONObject("data");
                    if (data == null) break;
                    final String id = data.optString("entity_id");
                    final JSONObject ns = data.optJSONObject("new_state");
                    if (ns != null && !id.isEmpty()) {
                        main.post(new Runnable() {
                            @Override public void run() {
                                if (listener != null) listener.onStateChanged(id, ns);
                            }
                        });
                    }
                    break;
                }
                default:
                    break;
            }
        } catch (JSONException e) {
            Log.w(TAG, "JSON inválido", e);
        }
    }

    /**
     * Envía un comando cualquiera de la API WebSocket (sin "id": se agrega aquí).
     * Si no hay conexión, el callback recibe success=false.
     */
    public void command(JSONObject msg, final ResultCallback cb) {
        boolean sent = false;
        synchronized (this) {
            if (ws != null && authed) {
                try {
                    int id = nextId++;
                    msg.put("id", id);
                    if (cb != null) pending.put(id, cb);
                    sent = ws.send(msg.toString());
                    if (!sent && cb != null) pending.remove(id);
                } catch (JSONException e) {
                    Log.w(TAG, "command", e);
                }
            }
        }
        if (!sent && cb != null) {
            main.post(new Runnable() {
                @Override public void run() { cb.onResult(false, null, "Sin conexión"); }
            });
        }
    }

    /** Llama un servicio, p. ej. ("light", "toggle", "light.sala", null). */
    public synchronized void callService(String domain, String service, String entityId,
                                         JSONObject extraData) {
        if (ws == null || !authed) return;
        try {
            JSONObject m = new JSONObject();
            m.put("id", nextId++);
            m.put("type", "call_service");
            m.put("domain", domain);
            m.put("service", service);
            JSONObject target = new JSONObject();
            target.put("entity_id", entityId);
            m.put("target", target);
            if (extraData != null) m.put("service_data", extraData);
            ws.send(m.toString());
        } catch (JSONException e) {
            Log.w(TAG, "callService", e);
        }
    }

    private void scheduleReconnect(String why) {
        if (closedByUser || authFailed) return;
        postStatus(why + " — reintentando…", false);
        final long delay = retryDelayMs;
        retryDelayMs = Math.min(retryDelayMs * 2, 30000);
        main.postDelayed(new Runnable() {
            @Override public void run() {
                if (!closedByUser) open();
            }
        }, delay);
    }

    private void postStatus(final String text, final boolean connected) {
        main.post(new Runnable() {
            @Override public void run() {
                if (listener != null) listener.onStatus(text, connected);
            }
        });
    }

    public void close() {
        closedByUser = true;
        listener = null;
        main.removeCallbacksAndMessages(null);
        if (ws != null) ws.close(1000, "bye");
        ws = null;
    }
}
