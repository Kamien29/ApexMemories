package pl.apex.memories.skills;

import pl.apex.memories.localization.Lang;

/** Umiejętności gracza, każda 0–100. Rosną przez używanie i naukę u znajomych. */
public enum Skill {
    GUITAR("Gra na gitarze", "Guitar playing"),
    LUTHIERY("Lutnictwo", "Luthiery"),
    ELECTRONICS("Elektronika", "Electronics"),
    MECHANICS("Mechanika", "Mechanics"),
    WELDING("Spawanie", "Welding"),
    CARPENTRY("Stolarka", "Carpentry"),
    SOCIAL("Towarzyskość", "Social skills"),
    SONGWRITING("Komponowanie", "Songwriting");

    private final String pl;
    private final String en;

    Skill(String pl, String en) {
        this.pl = pl;
        this.en = en;
    }

    public String label() {
        return Lang.pick(pl, en);
    }
}
