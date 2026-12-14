package pl.apex.memories.quest;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;

/** Dziennik: aktualne zadania, wykonane zadania i twoja ranga w mieście. */
public class JournalPanel extends Panel {
    public JournalPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Dziennik", "Journal");
    }

    @Override
    protected void build(Table t) {
        GameState s = ctx.state;
        t.defaults().left().pad(3f);
        t.add(ctx.ui.line(Lang.pick("Ranga: ", "Rank: ") + QuestSystem.rank(s.fame) + "   " + Lang.pick("sława ", "fame ") + s.fame)).row();
        t.add(ctx.ui.line(Lang.pick("— Do zrobienia —", "— To do —"))).padTop(8f).row();
        int active = 0;
        for (Quest q : QuestSystem.ALL) {
            if (QuestSystem.done(s, q.id) || (q.prereq != null && !QuestSystem.done(s, q.prereq))) {
                continue;
            }
            active++;
            t.add(ctx.ui.colored(q.title() + (q.rewardMoney > 0 ? "  (" + Money.fmt(q.rewardMoney) + ")" : ""), Color.YELLOW)).width(width()).row();
            t.add(ctx.ui.text(q.description())).width(width()).row();
        }
        if (active == 0) {
            t.add(ctx.ui.line(Lang.pick("Wszystko zrobione. Szacunek.", "All done. Respect."))).row();
        }
        t.add(ctx.ui.line(Lang.pick("— Wykonane —", "— Completed —"))).padTop(8f).row();
        for (Quest q : QuestSystem.ALL) {
            if (QuestSystem.done(s, q.id)) {
                t.add(ctx.ui.line("[x] " + q.title())).row();
            }
        }
    }
}
