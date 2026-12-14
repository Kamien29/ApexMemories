package pl.apex.memories.game;

/** Krótki komunikat na ekranie. */
public class Toast {
    public final String text;
    public float ttl = 4.5f;

    public Toast(String text) {
        this.text = text;
    }
}
