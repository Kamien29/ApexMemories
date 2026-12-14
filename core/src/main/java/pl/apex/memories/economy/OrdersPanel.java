package pl.apex.memories.economy;

import java.util.ArrayList;
import java.util.Iterator;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.game.PartOrder;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.world.Prop;
import pl.apex.memories.world.PropFactory;

/** Zamawianie dużych części samochodowych (dostawa następnego dnia roboczego) i odbiór z płatnością. */
public class OrdersPanel extends Panel {
    private static final ItemType[] CATALOG = {ItemType.ENGINE_KIT, ItemType.GEARBOX_KIT, ItemType.CLUTCH_KIT, ItemType.SHOCKS,
            ItemType.BATTERY, ItemType.FUEL_PUMP, ItemType.EXHAUST, ItemType.TYRE};
    private final float[] bagPos;

    public OrdersPanel(GameContext ctx, float[] bagPos) {
        super(ctx);
        this.bagPos = bagPos;
    }

    @Override
    public String title() {
        return Lang.pick("Auto-Części Motor: zamówienia", "Motor auto parts: orders");
    }

    private int readyDayFromNow() {
        GameState s = ctx.state;
        int d = s.day + (s.hour() >= 15 ? 2 : 1);
        if (d % 7 == 6) {
            d++;
        }
        return d;
    }

    @Override
    protected void build(Table t) {
        final GameState s = ctx.state;
        t.defaults().left().pad(4f);
        t.add(ctx.ui.line(Lang.pick("Masz: ", "You have: ") + Money.fmt(s.money))).row();
        t.add(ctx.ui.line(Lang.pick("— Twoje zamówienia —", "— Your orders —"))).padTop(8f).row();
        if (s.orders.isEmpty()) {
            t.add(ctx.ui.line(Lang.pick("brak", "none"))).row();
        }
        for (final PartOrder o : new ArrayList<PartOrder>(s.orders)) {
            boolean ready = o.readyDay <= s.day;
            String label = o.item.label() + " ×" + o.qty + "  " + Money.fmt((long) o.item.price * o.qty)
                    + (ready ? Lang.pick("  (gotowe)", "  (ready)") : Lang.pick("  (od dnia ", "  (from day ") + o.readyDay + ")");
            t.add(ctx.ui.btn(ready ? Lang.pick("Odbierz i zapłać: ", "Collect and pay: ") + label : label, ready, () -> collect(o))).row();
        }
        t.add(ctx.ui.line(Lang.pick("— Katalog (płatność przy odbiorze) —", "— Catalogue (pay on collection) —"))).padTop(8f).row();
        for (final ItemType it : CATALOG) {
            t.add(ctx.ui.btn(it.label() + "  " + Money.fmt(it.price) + "  (" + String.format("%.0f kg", it.weight) + ")", () -> {
                s.orders.add(new PartOrder(it, 1, readyDayFromNow()));
                ctx.toast(Lang.pick("Zamówiono: ", "Ordered: ") + it.label() + Lang.pick(". Odbiór od dnia ", ". Ready from day ") + s.orders.get(s.orders.size() - 1).readyDay);
                ctx.ui.refresh();
            })).row();
        }
    }

    private void collect(PartOrder o) {
        long cost = (long) o.item.price * o.qty;
        if (!ctx.pay(cost)) {
            return;
        }
        ctx.state.orders.remove(o);
        ArrayList<ItemStack> items = new ArrayList<ItemStack>();
        items.add(new ItemStack(o.item, o.qty, 1f));
        Prop bag = PropFactory.createBag(items, bagPos[0], bagPos[1], bagPos[2]);
        ctx.area.props.add(bag);
        ctx.toast(Lang.pick("Zapłacono ", "Paid ") + Money.fmt(cost) + Lang.pick(". Torba leży na ladzie.", ". The bag is on the counter."));
        ctx.ui.refresh();
    }
}
