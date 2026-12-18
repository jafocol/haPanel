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
        public final String entityId;
        public final String customName; // puede ser null

        Item(String entityId, String customName) {
            this.entityId = entityId;
            this.customName = customName;
        }
    }

    public static final class Section {
        public final String title; // "" = sin encabezado
        public final List<Item> items = new ArrayList<>();

        Section(String title) { this.title = title; }
    }

    public static final class Tab {
        public final String title;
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
                tab = new Tab(line.substring(1).trim());
                p.tabs.add(tab);
                sec = null;
                continue;
            }
            String id = line;
            String name = null;
            int eq = line.indexOf('=');
            if (eq > 0) {
                id = line.substring(0, eq).trim();
                name = line.substring(eq + 1).trim();
                if (name.isEmpty()) name = null;
            }
            if (id.indexOf('.') <= 0 || id.contains(" ")) continue;
            if (tab == null) {
                tab = new Tab("Inicio");
                p.tabs.add(tab);
            }
            if (sec == null) {
                sec = new Section("");
                tab.sections.add(sec);
            }
            sec.items.add(new Item(id, name));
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
                for (Item i : s.items) seen.put(i.entityId, true);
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
            int eq = line.indexOf('=');
            String id = (eq > 0 ? line.substring(0, eq) : line).trim();
            if (!pending.contains(id)) continue;
            pending.remove(id);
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
