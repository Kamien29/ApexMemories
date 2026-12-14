package pl.apex.memories.band;

/** Utwór zespołu. Jakość = jak dobry jest sam utwór, opanowanie = jak dobrze zespół go gra (0–100). */
public class Song {
    public String title = "";
    public Genre genre = Genre.ROCK;
    public int bpm = 120;
    public String progression = "Em C G D";
    public float quality = 30f;
    public float proficiency = 0f;
    /** Nazwa własnego riffu, na którym stoi ten utwór (puste = z gotowego przebiegu akordów). */
    public String riffName = "";

    public Song() {
    }
}
