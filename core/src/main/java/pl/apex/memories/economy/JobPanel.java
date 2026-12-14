package pl.apex.memories.economy;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/** Praca w magazynie hurtowni: zmiany w dni robocze 6:00–14:00, ok. 5,50 zł netto za godzinę. */
public class JobPanel extends Panel {
    private static final long PER_HOUR = 550;

    public JobPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Magazyn: zmiana", "Warehouse: shift");
    }

    @Override
    protected void build(Table t) {
        GameState s = ctx.state;
        t.defaults().left().pad(4f);
        t.add(ctx.ui.text(Lang.pick("Kierownik: „Zmiany od 6:00 do 14:00, pon.–pt. Nosisz palety, stawka ",
                "Foreman: \"Shifts 6:00-14:00, Mon-Fri. You carry pallets, pay ") + Money.fmt(PER_HOUR)
                + Lang.pick(" na godzinę.”", " an hour.\""))).width(width()).row();
        final boolean weekday = s.weekday() <= 4;
        for (final int h : new int[]{4, 8}) {
            boolean ok = weekday && s.hour() >= 6 && s.hour() + h <= 14;
            t.add(ctx.ui.btn(h + Lang.pick(" godz. — ", " h — ") + Money.fmt(PER_HOUR * h), ok, () -> work(h))).row();
        }
        if (!weekday || s.hour() < 6 || s.hour() >= 14) {
            t.add(ctx.ui.text(Lang.pick("Teraz nie ma zmiany (pon.–pt., start między 6:00 a 14:00).", "No shift right now (Mon-Fri, start between 6:00 and 14:00)."))).width(width()).row();
        }
    }

    private void work(int hours) {
        GameState s = ctx.state;
        long pay = PER_HOUR * hours;
        ctx.advance(hours * 60);
        s.money += pay;
        s.energy = Math.max(0f, s.energy - 6f * hours);
        s.addSkill(Skill.SOCIAL, 0.2f);
        s.npc("kuba").relation = Math.min(100f, s.npc("kuba").relation + 1f);
        ctx.toast(Lang.pick("Zarobiono ", "Earned ") + Money.fmt(pay) + Lang.pick(". Plecy bolą.", ". Your back aches."));
        ctx.ui.close();
    }
}
