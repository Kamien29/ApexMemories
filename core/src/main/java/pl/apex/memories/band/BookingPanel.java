package pl.apex.memories.band;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;

/** Rezerwacja koncertu u właściciela klubu (piątki i soboty). Potrzebny zespół i dwa opanowane utwory. */
public class BookingPanel extends Panel {
    private String message = "";

    public BookingPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Koncert w Rockowisku", "Gig at Rockowisko");
    }

    private int playable() {
        int n = 0;
        for (Song s : ctx.state.band.songs) {
            if (s.proficiency >= 20f) {
                n++;
            }
        }
        return n;
    }

    @Override
    protected void build(Table t) {
        final GameState s = ctx.state;
        t.defaults().left().pad(4f);
        if (!message.isEmpty()) {
            t.add(ctx.ui.colored("> " + message, Color.YELLOW)).width(width()).row();
        }
        t.add(ctx.ui.text(Lang.pick("Janusz: „Zagrasz u mnie w piątek albo sobotę. Potrzebuję składu (min. 3 osoby) i co najmniej dwóch kawałków, które naprawdę umiecie.”",
                "Janusz: \"You can play here on a Friday or Saturday. I need a line-up (3+ people) and at least two songs you really know.\""))).width(width()).row();
        t.add(ctx.ui.line(Lang.pick("Skład: ", "Line-up: ") + (s.band.members.size() + 1) + Lang.pick("   utwory gotowe: ", "   songs ready: ") + playable())).row();
        final boolean ok = s.band.members.size() >= 2 && playable() >= 2;
        int shown = 0;
        for (int d = s.day + 1; d <= s.day + 21 && shown < 6; d++) {
            final int day = d;
            int wd = d % 7;
            if (wd != 4 && wd != 5) {
                continue;
            }
            shown++;
            final long fee = 8000L + s.fame * 100L;
            boolean taken = false;
            for (Booking b : s.band.gigs) {
                if (b.day == d && !b.missed) {
                    taken = true;
                }
            }
            String label = s.dateText(d) + "  " + Money.fmt(fee);
            t.add(ctx.ui.btn(taken ? label + Lang.pick("  (zarezerwowane)", "  (booked)") : label, ok && !taken, () -> {
                s.band.gigs.add(new Booking(day, fee));
                message = Lang.pick("Zarezerwowano na ", "Booked for ") + s.dateText(day) + Lang.pick(". Bądź w klubie o 19:00.", ". Be at the club by 19:00.");
                ctx.ui.refresh();
            })).row();
        }
        if (!ok) {
            t.add(ctx.ui.text(Lang.pick("Najpierw zbierz zespół i opanuj dwa utwory na próbach.", "First gather a band and master two songs in rehearsals."))).width(width()).row();
        }
    }
}
