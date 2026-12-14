package pl.apex.memories.gear;

import java.util.ArrayList;

/** Twój zestaw: wzmacniacz, kolumna, przedwzmacniacz, kostki w kolejności i ustawienia gałek. */
public class Rig {
    /** Jedna kostka na podłodze: co to jest, czy włączona i jak ustawione gałki. */
    public static class Slot {
        public String id = "";
        public boolean on = true;
        public float[] knobs = new float[0];

        public Slot() {
        }

        public Slot(String id) {
            this.id = id;
        }
    }

    public String ampId = "";
    public String cabId = "";
    public String preampId = "";
    public ArrayList<Slot> pedals = new ArrayList<Slot>();

    public float gain = 0.45f;
    public float bass = 0.55f;
    public float mid = 0.5f;
    public float treble = 0.55f;
    public float presence = 0.5f;
    public float master = 0.4f;
    /** Przetwornik: 0 = szyjkowy (ciepło), 1 = mostkowy (ostro). */
    public float pickup = 0.6f;
    public float volume = 0.85f;
    public boolean oversample = true;

    public Slot slot(String gearId) {
        for (Slot s : pedals) {
            if (s.id.equals(gearId)) {
                return s;
            }
        }
        return null;
    }

    public boolean has(String gearId) {
        return slot(gearId) != null;
    }

    /** Jakość toru sygnału 0–1: liczy się na koncertach i w ocenie brzmienia. */
    public float quality() {
        Gear.Def amp = Gear.get(ampId);
        Gear.Def cab = Gear.get(cabId);
        Gear.Def pre = Gear.get(preampId);
        if (amp == null) {
            return 0.08f;
        }
        float q = amp.quality * 0.6f;
        q += (cab != null ? cab.quality : (amp.combo ? amp.quality * 0.8f : 0.1f)) * 0.25f;
        q += (pre != null ? pre.quality : 0.4f) * 0.08f;
        int onPedals = 0;
        for (Slot s : pedals) {
            if (s.on) {
                onPedals++;
            }
        }
        q += Math.min(0.07f, onPedals * 0.02f);
        return Math.max(0f, Math.min(1f, q));
    }
}
