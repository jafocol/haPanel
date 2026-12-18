package co.javier.hapanel;

import org.json.JSONObject;

import java.util.Locale;

/** Reglas de presentación y acción por tipo de entidad. */
public final class EntityUi {

    private EntityUi() {}

    public static String domain(String entityId) {
        int i = entityId.indexOf('.');
        return i > 0 ? entityId.substring(0, i) : entityId;
    }

    public static String name(String entityId, JSONObject state) {
        if (state != null) {
            JSONObject a = state.optJSONObject("attributes");
            if (a != null) {
                String n = a.optString("friendly_name", "");
                if (!n.isEmpty()) return n;
            }
        }
        int i = entityId.indexOf('.');
        return i > 0 ? entityId.substring(i + 1).replace('_', ' ') : entityId;
    }

    public static String icon(String entityId, JSONObject state) {
        String d = domain(entityId);
        String st = state == null ? "" : state.optString("state");
        String dc = "";
        if (state != null && state.optJSONObject("attributes") != null) {
            dc = state.optJSONObject("attributes").optString("device_class", "");
        }
        switch (d) {
            case "light": return "💡";
            case "switch": return "🔌";
            case "fan": return "🌀";
            case "input_boolean": return "🔘";
            case "cover": return "open".equals(st) ? "🔓" : "🚪";
            case "lock": return "locked".equals(st) ? "🔒" : "🔓";
            case "scene": return "🎬";
            case "script": return "📜";
            case "automation": return "🤖";
            case "button":
            case "input_button": return entityId.contains("preajuste") ? "📻" : "👆";
            case "media_player": return "🎵";
            case "climate": return "🌡";
            case "camera": return "📷";
            case "person":
            case "device_tracker": return "home".equals(st) ? "🏠" : "🚶";
            case "weather": return "⛅";
            case "sun": return "☀";
            case "binary_sensor":
                switch (dc) {
                    case "door":
                    case "garage_door":
                    case "opening":
                    case "window": return "on".equals(st) ? "🚪" : "▫";
                    case "motion":
                    case "occupancy":
                    case "presence": return "on".equals(st) ? "🏃" : "▫";
                    default: return "on".equals(st) ? "●" : "○";
                }
            case "sensor":
                switch (dc) {
                    case "temperature": return "🌡";
                    case "humidity": return "💧";
                    case "power":
                    case "energy": return "⚡";
                    case "battery": return "🔋";
                    case "voltage":
                    case "current": return "⚡";
                    default: return "📊";
                }
            default: return "▪";
        }
    }

    /** Texto del estado, traducido y con unidades. */
    public static String stateText(String entityId, JSONObject state) {
        if (state == null) return "—";
        String st = state.optString("state", "");
        JSONObject a = state.optJSONObject("attributes");
        String d = domain(entityId);

        if ("unavailable".equals(st)) return "No disponible";
        if ("button".equals(d) || "input_button".equals(d) || "scene".equals(d)) return "Tocar";
        if ("script".equals(d)) return "on".equals(st) ? "Ejecutando…" : "Tocar";
        if ("unknown".equals(st)) return "Desconocido";

        if ("light".equals(d) && "on".equals(st) && a != null && a.has("brightness")) {
            int b = a.optInt("brightness", 0);
            return "Encendida · " + Math.round(b * 100f / 255f) + "%";
        }
        if ("climate".equals(d) && a != null) {
            String cur = a.has("current_temperature") ? fmtNum(a.optString("current_temperature")) + "°" : "";
            String tgt = a.has("temperature") && !a.isNull("temperature")
                    ? " → " + fmtNum(a.optString("temperature")) + "°" : "";
            return (cur + tgt + " " + translate(st)).trim();
        }
        if ("weather".equals(d) && a != null && a.has("temperature")) {
            return fmtNum(a.optString("temperature")) + "° · " + translate(st);
        }
        if ("media_player".equals(d) && a != null && "playing".equals(st)) {
            String title = a.optString("media_title", "");
            if (!title.isEmpty()) return "▶ " + title;
        }
        if ("sensor".equals(d) || "input_number".equals(d) || "number".equals(d)) {
            String unit = a == null ? "" : a.optString("unit_of_measurement", "");
            return fmtNum(st) + (unit.isEmpty() ? "" : " " + unit);
        }
        if ("binary_sensor".equals(d)) {
            String dc = a == null ? "" : a.optString("device_class", "");
            boolean on = "on".equals(st);
            switch (dc) {
                case "door": case "garage_door": case "opening": case "window":
                    return on ? "Abierta" : "Cerrada";
                case "motion": case "occupancy": case "presence":
                    return on ? "Detectado" : "Despejado";
                case "moisture": return on ? "Húmedo" : "Seco";
                case "smoke": case "gas": case "problem": case "safety":
                    return on ? "¡Alerta!" : "OK";
                case "connectivity": return on ? "Conectado" : "Desconectado";
                default: return on ? "Activo" : "Inactivo";
            }
        }
        return translate(st);
    }

    static String fmtNum(String s) {
        try {
            double v = Double.parseDouble(s);
            if (Math.abs(v - Math.rint(v)) < 1e-9) return String.valueOf((long) Math.rint(v));
            return String.format(Locale.US, "%.1f", v);
        } catch (NumberFormatException e) {
            return s;
        }
    }

    static String translate(String st) {
        switch (st) {
            case "on": return "Encendido";
            case "off": return "Apagado";
            case "open": return "Abierta";
            case "closed": return "Cerrada";
            case "opening": return "Abriendo…";
            case "closing": return "Cerrando…";
            case "locked": return "Bloqueada";
            case "unlocked": return "Desbloqueada";
            case "home": return "En casa";
            case "not_home": return "Fuera";
            case "playing": return "Reproduciendo";
            case "paused": return "En pausa";
            case "idle": return "Inactivo";
            case "standby": return "En espera";
            case "heat": return "Calor";
            case "cool": return "Frío";
            case "auto": return "Auto";
            case "above_horizon": return "De día";
            case "below_horizon": return "De noche";
            case "sunny": return "Soleado";
            case "cloudy": return "Nublado";
            case "partlycloudy": return "Parcialmente nublado";
            case "rainy": return "Lluvia";
            case "pouring": return "Aguacero";
            case "lightning-rainy": return "Tormenta";
            case "fog": return "Niebla";
            case "clear-night": return "Despejado";
            default: return st;
        }
    }

    /** ¿Se dibuja como "activo" (color destacado)? */
    public static boolean isActive(String entityId, JSONObject state) {
        if (state == null) return false;
        String st = state.optString("state");
        switch (domain(entityId)) {
            case "lock": return "unlocked".equals(st);
            case "cover": return "open".equals(st) || "opening".equals(st);
            case "media_player": return "playing".equals(st);
            case "climate": return !"off".equals(st) && !"unavailable".equals(st);
            case "person":
            case "device_tracker": return "home".equals(st);
            default: return "on".equals(st);
        }
    }

    /** Se dibuja como lámpara: luces, o cualquier entidad marcada "| lampara" en el diseño. */
    public static boolean isLamp(String entityId, String icon) {
        if (icon != null) {
            return icon.startsWith("lampara") || icon.startsWith("lámpara")
                    || icon.equals("techo") || icon.equals("lamp");
        }
        return "light".equals(domain(entityId));
    }

    public static String frigateLabel(String label) {
        switch (label) {
            case "person": return "Persona";
            case "car": return "Carro";
            case "motorcycle": return "Moto";
            case "bicycle": return "Bicicleta";
            case "dog": return "Perro";
            case "cat": return "Gato";
            case "bird": return "Pájaro";
            case "horse": return "Caballo";
            case "cow": return "Vaca";
            case "truck": return "Camión";
            case "bus": return "Bus";
            case "face": return "Rostro";
            case "license_plate": return "Placa";
            case "package": return "Paquete";
            default: return label.isEmpty() ? "Detección" : label;
        }
    }

    public static String frigateEmoji(String label) {
        switch (label) {
            case "person": return "🚶";
            case "car": case "truck": case "bus": return "🚗";
            case "motorcycle": case "bicycle": return "🏍";
            case "dog": return "🐕";
            case "cat": return "🐈";
            case "bird": return "🐦";
            default: return "👁";
        }
    }

    /** Activo que debe verse en rojo (detecciones, humo, alarmas). */
    public static boolean isAlert(String entityId, JSONObject state) {
        if (state == null || !"binary_sensor".equals(domain(entityId))) return false;
        JSONObject a = state.optJSONObject("attributes");
        String dc = a == null ? "" : a.optString("device_class", "");
        switch (dc) {
            case "occupancy": case "motion": case "presence":
            case "smoke": case "gas": case "problem": case "safety": case "moisture":
                return true;
            default:
                return false;
        }
    }

    /** Texto de un reproductor: lo que suena y el volumen. */
    public static String mediaText(JSONObject state) {
        if (state == null) return "—";
        String st = state.optString("state");
        JSONObject a = state.optJSONObject("attributes");
        StringBuilder sb = new StringBuilder();
        if (a != null && ("playing".equals(st) || "paused".equals(st))) {
            String title = a.optString("media_title", "");
            String artist = a.optString("media_artist", "");
            if (title.isEmpty()) title = a.optString("media_channel", "");
            sb.append("playing".equals(st) ? "▶ " : "⏸ ");
            sb.append(title.isEmpty() ? translate(st) : title);
            if (!artist.isEmpty()) sb.append(" — ").append(artist);
        } else {
            sb.append("unavailable".equals(st) ? "No disponible" : translate(st));
        }
        if (a != null && a.has("volume_level") && !"off".equals(st)) {
            sb.append("  ·  🔈 ").append(Math.round(a.optDouble("volume_level", 0) * 100)).append("%");
        }
        return sb.toString();
    }

    /** ¿Responde al toque? */
    public static boolean isTappable(String entityId) {
        switch (domain(entityId)) {
            case "light": case "switch": case "fan": case "input_boolean":
            case "automation": case "cover": case "lock": case "scene":
            case "script": case "button": case "input_button": case "media_player":
            case "siren": case "humidifier":
                return true;
            default:
                return false;
        }
    }

    /** Ejecuta la acción por defecto (toque corto). */
    public static void tap(HaClient ha, String entityId, JSONObject state) {
        if (ha == null) return;
        String d = domain(entityId);
        String st = state == null ? "" : state.optString("state");
        switch (d) {
            case "light": case "switch": case "fan": case "input_boolean":
            case "automation": case "cover": case "siren": case "humidifier":
                ha.callService(d, "toggle", entityId, null);
                break;
            case "lock":
                ha.callService(d, "locked".equals(st) ? "unlock" : "lock", entityId, null);
                break;
            case "scene": case "script":
                ha.callService(d, "turn_on", entityId, null);
                break;
            case "button": case "input_button":
                ha.callService(d, "press", entityId, null);
                break;
            case "media_player":
                ha.callService(d, "media_play_pause", entityId, null);
                break;
            default:
                break;
        }
    }
}
