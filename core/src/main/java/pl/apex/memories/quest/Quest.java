package pl.apex.memories.quest;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;

/** Zadanie w dzienniku: sprawdzane samo, gdy warunek zostanie spełniony. */
public class Quest {
    public interface Check {
        boolean done(GameContext c);
    }

    public final String id;
    private final String titlePl;
    private final String titleEn;
    private final String descPl;
    private final String descEn;
    public final String prereq;
    public final Check check;
    public final long rewardMoney;
    public final int rewardFame;

    public Quest(String id, String titlePl, String titleEn, String descPl, String descEn, String prereq,
                 long rewardMoney, int rewardFame, Check check) {
        this.id = id;
        this.titlePl = titlePl;
        this.titleEn = titleEn;
        this.descPl = descPl;
        this.descEn = descEn;
        this.prereq = prereq;
        this.rewardMoney = rewardMoney;
        this.rewardFame = rewardFame;
        this.check = check;
    }

    public String title() {
        return Lang.pick(titlePl, titleEn);
    }

    public String description() {
        return Lang.pick(descPl, descEn);
    }
}
