package pl.apex.memories.band;

import pl.apex.memories.localization.Lang;

/** Gatunki, w których można grać, z gotowymi przebiegami akordów. */
public enum Genre {
    ROCK("Rock", "Rock", new String[]{"Em C G D", "Am F C G", "E A D A"}),
    PUNK("Punk rock", "Punk rock", new String[]{"E5 A5 D5 A5", "G5 C5 D5 C5"}),
    METAL("Heavy metal", "Heavy metal", new String[]{"E5 G5 A5 E5", "E5 E5 D5 C5"}),
    GRUNGE("Grunge", "Grunge", new String[]{"Dm F C G", "Em G D A"}),
    ALT("Alternative rock", "Alternative rock", new String[]{"C G Am F", "Em G D C"}),
    HARD("Hard rock", "Hard rock", new String[]{"E A D E", "A D E A"}),
    EXPERIMENTAL("Muzyka eksperymentalna", "Experimental", new String[]{"Em F Dm E", "Am Dm E Am"});

    private final String pl;
    private final String en;
    public final String[] progressions;

    Genre(String pl, String en, String[] progressions) {
        this.pl = pl;
        this.en = en;
        this.progressions = progressions;
    }

    public String label() {
        return Lang.pick(pl, en);
    }
}
