package pl.apex.memories.vehicles;

import pl.apex.memories.localization.Lang;

/** Niezależne podzespoły samochodu. Każdy ma własne zużycie i uszkodzenia. */
public enum CarPart {
    ENGINE("Silnik", "Engine", "ENGINE", false, 0.00004f, 4f),
    GEARBOX("Skrzynia biegów", "Gearbox", "GEARBOX", false, 0.00003f, 3f),
    CLUTCH("Sprzęgło", "Clutch", "CLUTCH", false, 0.00006f, 3f),
    SUSPENSION("Zawieszenie", "Suspension", "SUSPENSION", true, 0.00005f, 2f),
    BRAKES("Hamulce", "Brakes", "BRAKES", true, 0.00015f, 1.5f),
    ELECTRICAL("Układ elektryczny", "Electrical system", "ELECTRICAL", false, 0.00002f, 2f),
    BATTERY("Akumulator", "Battery", "BATTERY", false, 0.00003f, 0.5f),
    COOLING("Układ chłodzenia", "Cooling system", "COOLING", false, 0.00004f, 1.5f),
    FUEL("Układ paliwowy", "Fuel system", "FUEL", false, 0.00003f, 1.5f),
    EXHAUST("Wydech", "Exhaust", "EXHAUST", false, 0.00004f, 2f),
    BODY("Nadwozie", "Body", "BODY", false, 0f, 4f),
    TYRES("Koła i opony", "Wheels and tyres", "TYRES", true, 0.00012f, 1.5f);

    public final String pl;
    public final String en;
    public final String tag;
    /** Usterka może zabić: źle wykonana naprawa ma realne skutki. */
    public final boolean safetyCritical;
    public final float wearPerKm;
    /** Ile godzin zajmuje wymiana tej części. */
    public final float hours;

    CarPart(String pl, String en, String tag, boolean safetyCritical, float wearPerKm, float hours) {
        this.pl = pl;
        this.en = en;
        this.tag = tag;
        this.safetyCritical = safetyCritical;
        this.wearPerKm = wearPerKm;
        this.hours = hours;
    }

    public String label() {
        return Lang.pick(pl, en);
    }
}
