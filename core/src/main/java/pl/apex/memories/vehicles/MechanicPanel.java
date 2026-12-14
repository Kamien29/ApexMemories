package pl.apex.memories.vehicles;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.npc.NpcState;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.world.WorldArea;
import pl.apex.memories.world.AreaId;

/** Trzecia droga: oddajesz auto do warsztatu, dostajesz diagnozę i kosztorys, odbierasz po kilku dniach. */
public class MechanicPanel extends Panel {
    private static final long LABOUR_PER_HOUR = 3500;
    private final boolean[] selected = new boolean[CarPart.values().length];
    private boolean diagnosed;

    public MechanicPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Warsztat Zdzisława: serwis", "Zdzisław's garage: service");
    }

    private float discount() {
        NpcState z = ctx.state.npc("zdzislaw");
        return z.relation >= 70f ? 0.75f : z.relation >= 40f ? 0.85f : 1f;
    }

    private long priced(long base) {
        return Math.round(base * discount());
    }

    private long quote(CarPart p) {
        ItemType part = ItemType.forTag(p.tag);
        return Math.round((part.price * 1.15f + p.hours * LABOUR_PER_HOUR) * discount());
    }

    private boolean carNearby() {
        CarState car = ctx.state.car;
        float dx = car.x - WorldArea.doorX(AreaId.GARAGE);
        float dz = car.z - WorldArea.doorZ(AreaId.GARAGE);
        return car.mechanicReadyDay < 0 && Math.sqrt(dx * dx + dz * dz) < 60f;
    }

    @Override
    protected void build(Table t) {
        final CarState car = ctx.state.car;
        t.defaults().left().pad(4f);
        if (car.mechanicReadyDay >= 0) {
            if (ctx.state.day >= car.mechanicReadyDay) {
                t.add(ctx.ui.text(Lang.pick("Twój samochód jest gotowy.", "Your car is ready."))).width(width()).row();
                t.add(ctx.ui.btn(Lang.pick("Odbierz samochód", "Collect the car"), this::collect)).row();
            } else {
                t.add(ctx.ui.text(Lang.pick("Samochód jest w naprawie. Gotowy od dnia " + car.mechanicReadyDay + ".",
                        "Your car is being repaired. Ready from day " + car.mechanicReadyDay + "."))).width(width()).row();
            }
            return;
        }
        if (!carNearby()) {
            t.add(ctx.ui.text(Lang.pick("Podjedź samochodem pod warsztat (ulica przed budynkiem), potem wróć tu.",
                    "Drive your car to the garage (the street in front), then come back."))).width(width()).row();
            return;
        }
        t.add(ctx.ui.text(Lang.pick("Mechanik zerka na auto. Diagnoza kosztuje 30 zł i pokazuje prawdziwy stan wszystkich części.",
                "The mechanic looks the car over. A diagnosis costs 30 zł and shows the true state of every part."))).width(width()).row();
        t.add(ctx.ui.line(Lang.pick("Olej: ", "Oil: ") + Math.round(car.oil * 100) + "%"
                + Lang.pick("   przebieg od wymiany ", "   since last change ") + Math.round(car.oilKm) + " km")).row();
        t.add(ctx.ui.btn(Lang.pick("Wymiana oleju z filtrem — ", "Oil and filter change — ") + Money.fmt(priced(6500)), () -> {
            if (ctx.pay(priced(6500))) {
                ctx.advance(60);
                car.oil = 1f;
                car.oilKm = 0f;
                ctx.state.npc("zdzislaw").relation = Math.min(100f, ctx.state.npc("zdzislaw").relation + 2f);
                ctx.toast(Lang.pick("Olej i filtr wymienione. Zdzisław wytarł ręce w szmatę.",
                        "Oil and filter changed. Zdzisław wiped his hands on a rag."));
                ctx.ui.refresh();
            }
        })).row();
        if (!diagnosed) {
            t.add(ctx.ui.btn(Lang.pick("Zrób diagnozę (30 zł)", "Run a diagnosis (30 zł)"), () -> {
                if (ctx.pay(3000)) {
                    ctx.advance(30);
                    diagnosed = true;
                    ctx.ui.refresh();
                }
            })).row();
            return;
        }
        long total = 0;
        float hours = 0f;
        for (final CarPart p : CarPart.values()) {
            final int i = p.ordinal();
            float eff = car.eff(p);
            String line = p.label() + ": " + Math.round(eff * 100) + "%"
                    + (car.jury[i] ? Lang.pick(" [prowizorka]", " [makeshift]") : "")
                    + (car.hidden[i] > 0.01f ? Lang.pick(" [ukryty błąd]", " [hidden fault]") : "")
                    + "   " + Lang.pick("naprawa ", "repair ") + Money.fmt(quote(p));
            Table r = new Table();
            r.defaults().pad(3f);
            r.add(ctx.ui.line(line));
            r.add(ctx.ui.btn(selected[i] ? "[x]" : "[ ]", () -> {
                selected[i] = !selected[i];
                ctx.ui.refresh();
            }));
            t.add(r).row();
            if (selected[i]) {
                total += quote(p);
                hours += p.hours;
            }
        }
        final int days = Math.max(1, (int) Math.ceil(hours / 8f));
        final long totalFinal = total;
        t.add(ctx.ui.line(Lang.pick("Razem: ", "Total: ") + Money.fmt(total) + Lang.pick("   czas: ", "   time: ") + days + Lang.pick(" dni", " days")))
                .padTop(8f).row();
        t.add(ctx.ui.btn(Lang.pick("Zleć naprawę zaznaczonych", "Order the selected repairs"), totalFinal > 0, () -> {
            if (ctx.pay(totalFinal)) {
                for (CarPart p : CarPart.values()) {
                    car.repairQueue[p.ordinal()] = selected[p.ordinal()];
                }
                car.mechanicReadyDay = ctx.state.day + days;
                car.engineOn = false;
                ctx.toast(Lang.pick("Zostawiasz auto. Odbiór od dnia " + car.mechanicReadyDay + ".",
                        "You leave the car. Pick-up from day " + car.mechanicReadyDay + "."));
                ctx.ui.refresh();
            }
        })).row();
    }

    private void collect() {
        CarState car = ctx.state.car;
        for (CarPart p : CarPart.values()) {
            int i = p.ordinal();
            if (car.repairQueue[i]) {
                car.cond[i] = 0.9f + ctx.rng.nextFloat() * 0.08f;
                car.jury[i] = false;
                car.hidden[i] = 0f;
                car.repairQueue[i] = false;
            }
        }
        car.mechanicReadyDay = -1;
        car.x = WorldArea.doorX(AreaId.GARAGE) + 6f;
        car.z = WorldArea.parkZ(AreaId.GARAGE, 3f);
        car.heading = 0f;
        ctx.toast(Lang.pick("Samochód czeka przed warsztatem.", "The car is waiting outside the garage."));
        ctx.ui.refresh();
    }
}
