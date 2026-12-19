package co.javier.hapanel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lee el diseño en texto:
 *   # Pestaña
 *   ## Sección
 *   entidad = Nombre
 */
public final class PanelLayout {

    public static final class Item {
        public final String entityId;   // null en elementos especiales
        public final String customName; // puede ser null
        public final String icon;       // p. ej. "lampara"; puede ser null
        public int span = 0;            // columnas que ocupa (0 = automático)
        public boolean highlight = false; // "| destacado": marco y color propios
        /** "chart" o "frigate" para elementos especiales; null para entidades. */
        public final String special;
        /** Texto después de "chart:" o "frigate:". */
        public final String args;

        Item(String entityId, String customName, String icon) {
            this.entityId = entityId;
            this.customName = customName;
            this.icon = icon;
            this.special = null;
            this.args = null;
        }

        Item(String special, String args) {
            this.entityId = null;
            this.customName = null;
            this.icon = null;
            this.special = special;
            this.args = args;
        }

        public boolean isSpecial() { return special != null; }
    }

    static boolean isSpecialLine(String line) {
        return line.startsWith("chart:") || line.startsWith("frigate:")
                || line.startsWith("presets:") || line.startsWith("musica:");
    }

    public static final class Section {
        public final String title; // "" = sin encabezado
        public final List<Item> items = new ArrayList<>();

        Section(String title) { this.title = title; }
    }

    public static final class Tab {
        public final String title;
        public int columns = 0; // 0 = las de la configuración
        public final List<Section> sections = new ArrayList<>();

        Tab(String title) { this.title = title; }

        public boolean isEmpty() {
            for (Section s : sections) if (!s.items.isEmpty()) return false;
            return true;
        }
    }

    public final List<Tab> tabs = new ArrayList<>();

    public static PanelLayout parse(String text) {
        PanelLayout p = new PanelLayout();
        Tab tab = null;
        Section sec = null;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("//")) continue;
            if (line.startsWith("##")) {
                if (tab == null) {
                    tab = new Tab("Inicio");
                    p.tabs.add(tab);
                }
                sec = new Section(line.substring(2).trim());
                tab.sections.add(sec);
                continue;
            }
            if (line.startsWith("#")) {
                String t = line.substring(1).trim();
                int cols = 0;
                int bar = t.indexOf('|');
                if (bar > 0) {
                    try {
                        cols = Integer.parseInt(t.substring(bar + 1).trim());
                    } catch (NumberFormatException ignored) { }
                    t = t.substring(0, bar).trim();
                }
                tab = new Tab(t);
                tab.columns = cols;
                p.tabs.add(tab);
                sec = null;
                continue;
            }
            Item parsed;
            if (isSpecialLine(line)) {
                int colon = line.indexOf(':');
                parsed = new Item(line.substring(0, colon), line.substring(colon + 1).trim());
            } else {
                String[] opts = line.split("\\|");
                String main = opts[0].trim();
                String icon = null;
                int span = 0;
                boolean highlight = false;
                for (int k = 1; k < opts.length; k++) {
                    String o = opts[k].trim().toLowerCase();
                    if (o.isEmpty()) continue;
                    if (o.equals("destacado") || o.equals("marco")) {
                        highlight = true;
                        continue;
                    }
                    try {
                        span = Integer.parseInt(o);
                    } catch (NumberFormatException e) {
                        icon = o;
                    }
                }
                String id = main;
                String name = null;
                int eq = main.indexOf('=');
                if (eq > 0) {
                    id = main.substring(0, eq).trim();
                    name = main.substring(eq + 1).trim();
                    if (name.isEmpty()) name = null;
                }
                if (id.indexOf('.') <= 0 || id.contains(" ")) continue;
                parsed = new Item(id, name, icon);
                parsed.span = span;
                parsed.highlight = highlight;
            }
            if (tab == null) {
                tab = new Tab("Inicio");
                p.tabs.add(tab);
            }
            if (sec == null) {
                sec = new Section("");
                tab.sections.add(sec);
            }
            sec.items.add(parsed);
        }
        // Quita pestañas vacías
        List<Tab> keep = new ArrayList<>();
        for (Tab t : p.tabs) if (!t.isEmpty()) keep.add(t);
        p.tabs.clear();
        p.tabs.addAll(keep);
        return p;
    }

    /** Todas las entidades en orden, sin repetir. */
    public List<String> entityIds() {
        Map<String, Boolean> seen = new LinkedHashMap<>();
        for (Tab t : tabs)
            for (Section s : t.sections)
                for (Item i : s.items) if (!i.isSpecial()) seen.put(i.entityId, true);
        return new ArrayList<>(seen.keySet());
    }

    /**
     * Diseño nuevo que conserva pestañas, secciones, orden y nombres para las
     * entidades que siguen elegidas, quita las demás y agrega las nuevas al final
     * en una pestaña "Agregadas".
     */
    public static String mergeSelection(String text, List<String> selected) {
        StringBuilder out = new StringBuilder();
        List<String> pending = new ArrayList<>(selected);
        String tabHeader = null, secHeader = null;
        boolean tabEmitted = false, secEmitted = false;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.startsWith("##")) {
                secHeader = line;
                secEmitted = false;
                continue;
            }
            if (line.startsWith("#")) {
                tabHeader = line;
                tabEmitted = false;
                secHeader = null;
                secEmitted = false;
                continue;
            }
            if (line.isEmpty() || line.startsWith("//")) continue;
            if (!isSpecialLine(line)) {
                String main = line.indexOf('|') > 0 ? line.substring(0, line.indexOf('|')) : line;
                int eq = main.indexOf('=');
                String id = (eq > 0 ? main.substring(0, eq) : main).trim();
                if (!pending.contains(id)) continue;
                pending.remove(id);
            }
            if (!tabEmitted && tabHeader != null) {
                if (out.length() > 0) out.append('\n');
                out.append(tabHeader).append('\n');
                tabEmitted = true;
            }
            if (!secEmitted && secHeader != null) {
                out.append(secHeader).append('\n');
                secEmitted = true;
            }
            out.append(line).append('\n');
        }
        if (!pending.isEmpty()) {
            if (out.length() > 0) out.append('\n');
            out.append("# Agregadas\n");
            for (String id : pending) out.append(id).append('\n');
        }
        return out.toString();
    }
}
