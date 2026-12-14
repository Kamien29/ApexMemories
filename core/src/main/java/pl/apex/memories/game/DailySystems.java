package pl.apex.memories.game;

import pl.apex.memories.band.BandSystem;
import pl.apex.memories.localization.Lang;

/** Rzeczy, które dzieją się raz na dobę, o północy. */
public final class DailySystems {
    private DailySystems() {
    }

    public static void run(GameContext ctx) {
        GameState s = ctx.state;
        s.guitar.dailyDrift(ctx.rng);
        BandSystem.dailyTick(ctx);
        Events.daily(ctx);

        for (PartOrder o : s.orders) {
            if (o.readyDay == s.day) {
                ctx.toast(Lang.pick("Zamówiona część jest do odbioru: ", "An ordered part is ready: ") + o.item.label());
            }
        }
        if (s.car.mechanicReadyDay == s.day) {
            ctx.toast(Lang.pick("Mechanik dzwoni: samochód gotowy do odbioru.", "The mechanic called: your car is ready."));
        }
        if (s.day >= s.rentPaidUntil) {
            s.mood = Math.max(0f, s.mood - 3f);
            ctx.toast(Lang.pick("Mama przypomina o wkładzie do domowego budżetu (" + (s.day - s.rentPaidUntil) + " dni zwłoki).",
                    "Mum reminds you about your share of the household budget (" + (s.day - s.rentPaidUntil) + " days late)."));
            s.npc("mama").relation = Math.max(-100f, s.npc("mama").relation - 1f);
        } else if (s.rentPaidUntil - s.day <= 3) {
            ctx.toast(Lang.pick("Za " + (s.rentPaidUntil - s.day) + " dni wkład do domu dla mamy.",
                    "In " + (s.rentPaidUntil - s.day) + " days you owe mum your share for the house."));
        }
    }
}
