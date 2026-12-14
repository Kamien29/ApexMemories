package pl.apex.memories.localization;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Proste tłumaczenia PL/EN. Domyślnie język systemu telefonu (pl → polski, reszta → angielski). */
public final class Lang {
    public enum Language { PL, EN }

    private static final Map<String, String> PL_TEXTS = new HashMap<String, String>();
    private static final Map<String, String> EN_TEXTS = new HashMap<String, String>();

    private static Language current = Language.PL;
    /** Włączane, gdy czcionka nie ma polskich liter: ogonki są wtedy zamieniane na litery bez ogonków. */
    private static boolean asciiFallback = false;

    static {
        add("title", "APEX: WSPOMNIENIA — etap 1 (fundament)", "APEX: MEMORIES — stage 1 (foundation)");
        add("hud.hint", "Lewy kciuk: ruch · prawy: rozglądanie", "Left thumb: move · right: look");
        add("hud.take", "Weź: %s", "Take: %s");
        add("hud.holding", "Trzymasz: %s (%.1f kg)", "Holding: %s (%.1f kg)");
        add("btn.take", "WEŹ", "TAKE");
        add("btn.drop", "ODŁÓŻ", "DROP");
        add("item.guitar", "Gitara elektryczna", "Electric guitar");
        add("item.strings", "Komplet strun", "String set");
        add("item.can", "Puszka groszku", "Tin of peas");
        add("item.book", "Książka", "Book");
        add("item.cassette", "Kaseta magnetofonowa", "Cassette tape");
    }

    private Lang() {
    }

    private static void add(String key, String pl, String en) {
        PL_TEXTS.put(key, pl);
        EN_TEXTS.put(key, en);
    }

    public static void detect() {
        current = "pl".equals(Locale.getDefault().getLanguage()) ? Language.PL : Language.EN;
    }

    public static void setLanguage(Language language) {
        current = language;
    }

    public static boolean isPolish() {
        return current == Language.PL;
    }

    public static Language getLanguage() {
        return current;
    }

    /** Tekst wpisany w kodzie w obu językach; wybiera ten właściwy. */
    public static String pick(String pl, String en) {
        String text = current == Language.PL ? pl : en;
        return asciiFallback ? stripDiacritics(text) : text;
    }

    public static void setAsciiFallback(boolean value) {
        asciiFallback = value;
    }

    public static String get(String key, Object... args) {
        String format = (current == Language.PL ? PL_TEXTS : EN_TEXTS).get(key);
        if (format == null) {
            return key;
        }
        String text = args.length == 0 ? format : String.format(format, args);
        return asciiFallback ? stripDiacritics(text) : text;
    }

    public static String stripDiacritics(String text) {
        final String from = "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ—·„”×ÉéÈè";
        final String to = "acelnoszzACELNOSZZ-.\"\"xEeEe";
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int idx = from.indexOf(c);
            sb.append(idx >= 0 ? to.charAt(idx) : c);
        }
        return sb.toString();
    }
}
