package pl.apex.memories.game;

/** Pogoda: deszcz pojawia się w deterministyczny sposób (ta sama pora tego samego dnia = ta sama pogoda). */
public final class Weather {
    private Weather() {
    }

    public static boolean raining(int day, int hour) {
        long h = (day * 7919L + (hour / 5) * 104729L + 13L) * 2654435761L;
        return ((h >>> 9) % 100L) < 24L;
    }
}
