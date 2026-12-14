package pl.apex.memories.game;

import pl.apex.memories.localization.Lang;

/** Jakość grafiki: zasięg rysowania. Słabsze telefony → LOW. */
public enum Quality {
    LOW("Niska", "Low", 38f),
    MEDIUM("Średnia", "Medium", 80f),
    HIGH("Wysoka", "High", 150f);

    private final String pl;
    private final String en;
    public final float farPlane;

    Quality(String pl, String en, float farPlane) {
        this.pl = pl;
        this.en = en;
        this.farPlane = farPlane;
    }

    public String label() {
        return Lang.pick(pl, en);
    }

    public Quality next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
