package pl.apex.memories.economy;

import pl.apex.memories.localization.Lang;

/** Pieniądze w groszach (long). Formatowanie: „12,50 zł". */
public final class Money {
    /** Wkład w domowy budżet rodziców za miesiąc (30 dni). */
    public static final long RENT = 10000;
    /** Cena benzyny Pb95 za litr. */
    public static final long FUEL_PER_LITRE = 320;

    private Money() {
    }

    public static String fmt(long grosze) {
        long a = Math.abs(grosze);
        String frac = (a % 100 < 10 ? "0" : "") + (a % 100);
        String sign = grosze < 0 ? "-" : "";
        return Lang.pick(sign + (a / 100) + "," + frac + " zł", sign + "PLN " + (a / 100) + "." + frac);
    }
}
