package pl.apex.memories.vehicles;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.world.WorldArea;

/** Dystrybutor: samochód musi stać blisko, a silnik być zgaszony. */
public class FuelPanel extends Panel {
    public FuelPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Stacja paliw — Pb95", "Petrol station — Pb95");
    }

    @Override
    protected void build(Table t) {
        final CarState car = ctx.state.car;
        t.defaults().left().pad(4f);
        t.add(ctx.ui.text(Lang.pick("Cena: ", "Price: ") + Money.fmt(Money.FUEL_PER_LITRE) + "/l.  "
                + Lang.pick("W baku: ", "In tank: ") + String.format("%.1f / %.0f l", car.fuel, car.tank)
                + "\n" + Lang.pick("Masz: ", "You have: ") + Money.fmt(ctx.state.money))).width(width()).row();
        float dx = car.x - WorldArea.PUMP_X;
        float dz = car.z - WorldArea.PUMP_Z;
        boolean near = Math.sqrt(dx * dx + dz * dz) < 9f && car.mechanicReadyDay < 0;
        if (!near) {
            t.add(ctx.ui.text(Lang.pick("Podjedź samochodem pod dystrybutor.", "Drive your car up to the pump."))).width(width()).row();
            return;
        }
        if (car.engineOn) {
            t.add(ctx.ui.text(Lang.pick("Zgaś silnik przed tankowaniem.", "Switch the engine off before refuelling."))).width(width()).row();
            return;
        }
        Table r = new Table();
        r.defaults().pad(4f);
        r.add(ctx.ui.btn("+5 l", () -> fill(5f)));
        r.add(ctx.ui.btn("+10 l", () -> fill(10f)));
        r.add(ctx.ui.btn(Lang.pick("Do pełna", "Fill up"), () -> fill(car.tank - car.fuel)));
        t.add(r).row();
    }

    private void fill(float litres) {
        CarState car = ctx.state.car;
        litres = Math.min(litres, car.tank - car.fuel);
        if (litres <= 0.01f) {
            ctx.toast(Lang.pick("Bak jest pełny.", "The tank is full."));
            return;
        }
        long cost = Math.round(litres * Money.FUEL_PER_LITRE);
        if (ctx.pay(cost)) {
            car.fuel += litres;
            ctx.advance(5);
            ctx.toast(Lang.pick("Zatankowano ", "Added ") + String.format("%.1f l", litres) + " (" + Money.fmt(cost) + ")");
            ctx.ui.refresh();
        }
    }
}
