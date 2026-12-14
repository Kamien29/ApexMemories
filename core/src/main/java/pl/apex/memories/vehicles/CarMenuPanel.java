package pl.apex.memories.vehicles;

import java.util.ArrayList;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.world.Prop;
import pl.apex.memories.world.PropFactory;

/** Menu przy samochodzie: wsiadanie, bagażnik, maska (naprawy). */
public class CarMenuPanel extends Panel {
    private static final float TRUNK_MAX_KG = 80f;

    public CarMenuPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return ctx.state.car.name;
    }

    private float trunkWeight() {
        float w = 0f;
        for (ItemStack s : ctx.state.car.trunk) {
            w += s.weight();
        }
        return w;
    }

    @Override
    protected void build(Table t) {
        final CarState car = ctx.state.car;
        car.normalize();
        t.defaults().left().pad(4f);
        t.add(ctx.ui.text(Lang.pick("Paliwo: ", "Fuel: ") + String.format("%.1f l", car.fuel)
                + Lang.pick("   Przebieg: ", "   Mileage: ") + Math.round(car.km) + " km")).width(width()).row();
        t.add(ctx.ui.btn(Lang.pick("Wsiądź", "Get in"), () -> {
            for (int i = 0; i < car.doorsOpen.length; i++) car.doorsOpen[i] = false;
            car.hoodOpen = false;
            car.trunkOpen = false;
            ctx.ui.close();
            ctx.driving = true;
            ctx.carCtl.reset();
        })).row();

        t.add(ctx.ui.line(Lang.pick("Bagażnik: ", "Boot: ") + String.format("%.1f / %.0f kg", trunkWeight(), TRUNK_MAX_KG))).padTop(10f).row();
        for (ItemStack s : car.trunk) {
            t.add(ctx.ui.line("  - " + s.label())).row();
        }
        final Prop held = ctx.interaction.getHeld();
        if (held != null) {
            t.add(ctx.ui.btn(Lang.pick("Włóż do bagażnika: ", "Put in the boot: ") + held.label(), () -> load(held))).row();
        }
        if (!car.trunk.isEmpty()) {
            t.add(ctx.ui.btn(Lang.pick("Wyjmij wszystko w torbie", "Take everything out in a bag"), this::unload)).row();
        }
        t.add(ctx.ui.btn(Lang.pick("Rozbiórka i montaż podzespołów silnika", "Disassemble and rebuild engine components"),
                car.hoodOpen && !car.engineOn, () -> ctx.open(new CarMechanicsPanel(ctx)))).padTop(8f).row();
        t.add(ctx.ui.btn(Lang.pick("Maska: naprawy i diagnoza", "Bonnet: repairs and diagnosis"), () -> {
            ctx.open(new CarRepairPanel(ctx));
        })).padTop(10f).row();
    }

    private void load(Prop held) {
        CarState car = ctx.state.car;
        if (trunkWeight() + held.weightKg() > TRUNK_MAX_KG) {
            ctx.toast(Lang.pick("Bagażnik jest za pełny.", "The boot is too full."));
            return;
        }
        if (held.isBag()) {
            for (ItemStack s : held.contents) {
                car.trunk.add(s.copy());
            }
        } else {
            car.trunk.add(held.stack.copy());
        }
        ctx.interaction.drop();
        ctx.area.destroy(held);
        ctx.ui.refresh();
    }

    private void unload() {
        CarState car = ctx.state.car;
        if (ctx.interaction.getHeld() != null) {
            ctx.toast(Lang.pick("Najpierw odłóż to, co trzymasz.", "Put down what you are holding first."));
            return;
        }
        ArrayList<ItemStack> items = new ArrayList<ItemStack>(car.trunk);
        car.trunk.clear();
        Prop bag = PropFactory.createBag(items, car.x, 0.5f, car.z + 2f);
        ctx.area.props.add(bag);
        ctx.interaction.hold(bag);
        ctx.ui.close();
        ctx.toast(Lang.pick("Wyjęto bagaż. Zanieś go do domu.", "Luggage unloaded. Carry it home."));
    }
}
