package pl.apex.memories.vehicles;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;

/**
 * Piątkowy nocny sprint po Żółkiewskiego. Punkty kontrolne i czas bazują na pozycji
 * rzeczywistego samochodu, więc wyścigu nie da się wygrać samym kliknięciem w menu.
 */
public final class StreetRaceSystem {
    public static final float START_X = -18f;
    public static final float ROAD_Z = 150f;
    private static final float[] CHECKPOINTS = {72f, 182f, 292f};
    private static final float FINISH_X = 342f;
    private static final long ENTRY_FEE = 2500L;
    private static final long PRIZE = 15500L;

    private StreetRaceSystem() {
    }

    public static boolean fridayNight(GameContext ctx) {
        return ctx.state.weekday() == 4 && ctx.state.hour() >= 21 && ctx.state.hour() < 24;
    }

    public static boolean carAtGrid(GameContext ctx) {
        CarState car = ctx.state.car;
        float dx = car.x - START_X;
        float dz = car.z - ROAD_Z;
        return car.mechanicReadyDay < 0 && dx * dx + dz * dz < 15f * 15f;
    }

    public static String prompt(GameContext ctx) {
        if (ctx.state.streetRaceActive) return Lang.pick("Wyścig trwa: wróć na trasę", "Race active: return to the route");
        if (!fridayNight(ctx)) return Lang.pick("Nielegalne wyścigi: piątek, 21:00–24:00", "Street races: Friday, 21:00–24:00");
        if (!carAtGrid(ctx)) return Lang.pick("Ustaw samochód na starcie przy Żółkiewskiego", "Park the car on the Żółkiewskiego start line");
        return Lang.pick("Nocny wyścig uliczny: Żółkiewskiego", "Night street race: Żółkiewskiego");
    }

    public static void start(GameContext ctx) {
        if (!fridayNight(ctx)) {
            ctx.toast(Lang.pick("Ekipa zbiera się tylko w piątek między 21:00 a północą.",
                    "The crew meets only on Friday between 21:00 and midnight."));
            return;
        }
        if (!carAtGrid(ctx) || ctx.driving) {
            ctx.toast(Lang.pick("Samochód musi stać na linii startu, a ty podejdź do organizatora.",
                    "The car must be parked on the start line. Get out and talk to the organiser."));
            return;
        }
        if (ctx.state.car.engineOn) {
            ctx.toast(Lang.pick("Zgaś silnik przed odprawą.", "Switch the engine off before the briefing."));
            return;
        }
        if (!ctx.pay(ENTRY_FEE)) return;
        ctx.state.streetRaceActive = true;
        ctx.state.streetRaceCheckpoint = 0;
        ctx.state.streetRaceElapsed = 0f;
        ctx.state.streetRaceOpponentTime = 48f + ctx.rng.nextFloat() * 19f;
        ctx.state.streetRaceHasStarted = false;
        ctx.toast(Lang.pick("Wpłacono wpisowe. Trasa: trzy punkty na Żółkiewskiego i meta na wschodzie. Wsiadaj!",
                "Entry paid. Route: three checkpoints along Żółkiewskiego, finish to the east. Get in!"));
        ctx.ui.close();
    }

    public static void update(GameContext ctx, float dt) {
        if (!ctx.state.streetRaceActive) return;
        if (!ctx.driving) {
            if (ctx.state.streetRaceHasStarted) finish(ctx, false, "Wysiadłeś z auta. Dyskwalifikacja.");
            return;
        }
        ctx.state.streetRaceHasStarted = true;
        ctx.state.streetRaceElapsed += dt;
        CarState car = ctx.state.car;
        if (Math.abs(car.z - ROAD_Z) < 13f && ctx.state.streetRaceCheckpoint < CHECKPOINTS.length
                && car.x >= CHECKPOINTS[ctx.state.streetRaceCheckpoint]) {
            ctx.state.streetRaceCheckpoint++;
            ctx.toast(Lang.pick("Punkt kontrolny ", "Checkpoint ") + ctx.state.streetRaceCheckpoint + "/3");
        }
        if (ctx.state.streetRaceCheckpoint == CHECKPOINTS.length && car.x >= FINISH_X
                && Math.abs(car.z - ROAD_Z) < 15f) {
            boolean won = ctx.state.streetRaceElapsed < ctx.state.streetRaceOpponentTime;
            finish(ctx, won, won ? null : "Rywal był szybszy.");
        } else if (ctx.state.streetRaceElapsed > 110f) {
            finish(ctx, false, "Za wolno. Rywale dawno są po mecie.");
        }
    }

    private static void finish(GameContext ctx, boolean won, String reason) {
        if (won) {
            ctx.state.money += PRIZE;
            ctx.state.streetRaceWins++;
            ctx.state.fame = Math.min(1000, ctx.state.fame + 3);
            ctx.toast(Lang.pick("Wygrałeś nocny wyścig! Nagroda: ",
                    "You won the night race! Prize: ") + pl.apex.memories.economy.Money.fmt(PRIZE));
        } else {
            ctx.state.streetRaceLosses++;
            ctx.toast(Lang.pick("Przegrany wyścig. ", "Race lost. ") + (reason == null ? "" : reason));
        }
        ctx.state.streetRaceActive = false;
        ctx.state.streetRaceHasStarted = false;
    }
}
