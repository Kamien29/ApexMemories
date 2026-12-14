package pl.apex.memories.gear;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.world.Prop;
import pl.apex.memories.world.PropFactory;

/**
 * Lada w Rock-Polu: gitary, przedwzmacniacze, wzmacniacze, kolumny i kostki.
 * Kupiony sprzęt ląduje w kartonie na ladzie — i to ty musisz go zanieść do auta i do domu.
 */
public class GearShopPanel extends Panel {
    private final float[] counter;
    private Gear.Kind tab = Gear.Kind.GUITAR;

    public GearShopPanel(GameContext ctx, float[] counter) {
        super(ctx);
        this.counter = counter;
    }

    @Override
    public String title() {
        return Lang.pick("Rock-Pol — sprzęt", "Rock-Pol — gear");
    }

    private String kindName(Gear.Kind k) {
        switch (k) {
            case GUITAR:
                return Lang.pick("GITARY", "GUITARS");
            case PREAMP:
                return Lang.pick("PRZEDWZM.", "PREAMPS");
            case AMP:
                return Lang.pick("WZMACNIACZE", "AMPS");
            case CAB:
                return Lang.pick("KOLUMNY", "CABINETS");
            default:
                return Lang.pick("KOSTKI", "PEDALS");
        }
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(3f);
        t.add(ctx.ui.line(Lang.pick("Masz: ", "You have: ") + Money.fmt(ctx.state.money))).row();
        Table tabs = new Table();
        tabs.defaults().pad(2f);
        for (final Gear.Kind k : Gear.Kind.values()) {
            tabs.add(ctx.ui.btn((tab == k ? "> " : "") + kindName(k), () -> {
                tab = k;
                ctx.ui.refresh();
            }));
        }
        t.add(tabs).row();

        for (final Gear.Def d : Gear.of(tab)) {
            if (d.price <= 0) {
                continue;
            }
            boolean owned = ctx.state.hasGear(d.id) || playsIt(d.id);
            t.add(ctx.ui.colored(d.name() + " — " + Money.fmt(d.price) + "   "
                    + String.format("%.1f kg", d.weight) + (owned ? Lang.pick("   (masz)", "   (owned)") : ""),
                    owned ? Color.GRAY : Color.WHITE)).width(width()).padTop(5f).row();
            t.add(ctx.ui.text(d.description())).width(width()).row();
            if (!owned || d.kind == Gear.Kind.GUITAR) {
                t.add(ctx.ui.btn(Lang.pick("Kup i spakuj do kartonu", "Buy and box it up"), () -> buy(d))).row();
            }
        }
    }

    private boolean playsIt(String id) {
        if (ctx.state.guitar.modelId.equals(id)) {
            return true;
        }
        for (pl.apex.memories.guitar.GuitarState g : ctx.state.spare) {
            if (g.modelId.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void buy(Gear.Def d) {
        if (!ctx.pay(d.price)) {
            return;
        }
        ItemStack s = new ItemStack(ItemType.GEAR_CRATE, 1, 1f);
        s.gear = d.id;
        Prop crate = PropFactory.create(s, counter[0], counter[1], counter[2]);
        ctx.area.props.add(crate);
        ctx.advance(10);
        ctx.toast(Lang.pick("Kupione. Karton stoi na ladzie — ", "Bought. The box is on the counter — ")
                + String.format("%.1f kg", d.weight)
                + Lang.pick(". Zanieś go do domu.", ". Carry it home."));
        ctx.ui.refresh();
    }
}
