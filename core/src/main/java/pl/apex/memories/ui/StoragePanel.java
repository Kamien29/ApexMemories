package pl.apex.memories.ui;

import java.util.ArrayList;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.Inventory;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.localization.Lang;

/** Plecak (zawsze) i domowy schowek (w mieszkaniu): przekładanie rzeczy, jedzenie, wyjmowanie do ręki. */
public class StoragePanel extends Panel {
    private final boolean atHome;

    public StoragePanel(GameContext ctx) {
        this(ctx, true);
    }

    public StoragePanel(GameContext ctx, boolean atHome) {
        super(ctx);
        this.atHome = atHome;
    }

    @Override
    public String title() {
        return atHome ? Lang.pick("Lodówka i szafki", "Fridge and cupboards") : Lang.pick("Plecak", "Backpack");
    }

    @Override
    protected void build(Table t) {
        Inventory bag = ctx.state.inventory;
        t.defaults().left().pad(3f);
        t.add(ctx.ui.line(Lang.pick("Plecak ", "Backpack ") + String.format("%.1f / %.0f kg", bag.weight(), bag.maxWeight)
                + "   " + Lang.pick("Gotówka: ", "Cash: ") + Money.fmt(ctx.state.money))).row();
        for (final ItemStack s : new ArrayList<ItemStack>(bag.stacks)) {
            Table r = new Table();
            r.defaults().pad(3f);
            r.add(ctx.ui.line(s.label()));
            if (s.type.food > 0) {
                r.add(ctx.ui.btn(Lang.pick("Zjedz", "Eat"), () -> eat(bag, s)));
            }
            if (!atHome) {
                r.add(ctx.ui.btn(Lang.pick("Do ręki", "In hand"), () -> {
                    if (ctx.interaction.takeOut(ctx, s)) {
                        bag.removeOne(s);
                        ctx.ui.close();
                    }
                }));
            } else {
                r.add(ctx.ui.btn(Lang.pick("Do schowka", "To storage"), () -> move(bag, ctx.state.storage, s)));
            }
            t.add(r).row();
        }
        if (bag.stacks.isEmpty()) {
            t.add(ctx.ui.line(Lang.pick("(pusto)", "(empty)"))).row();
        }
        if (atHome) {
            Inventory st = ctx.state.storage;
            t.add(ctx.ui.line(Lang.pick("— Schowek w domu —", "— Home storage —"))).padTop(10f).row();
            for (final ItemStack s : new ArrayList<ItemStack>(st.stacks)) {
                Table r = new Table();
                r.defaults().pad(3f);
                r.add(ctx.ui.line(s.label()));
                if (s.type.food > 0) {
                    r.add(ctx.ui.btn(Lang.pick("Zjedz", "Eat"), () -> eat(st, s)));
                }
                r.add(ctx.ui.btn(Lang.pick("Do plecaka", "To backpack"), () -> move(st, bag, s)));
                t.add(r).row();
            }
            if (st.stacks.isEmpty()) {
                t.add(ctx.ui.line(Lang.pick("(pusto)", "(empty)"))).row();
            }
        }
    }

    private void eat(Inventory from, ItemStack s) {
        ctx.state.hunger = Math.min(100f, ctx.state.hunger + s.type.food);
        if (s.type == pl.apex.memories.inventory.ItemType.COLA) {
            ctx.state.energy = Math.min(100f, ctx.state.energy + 6f);
        }
        from.removeOne(s);
        ctx.advance(5);
        ctx.toast(Lang.pick("Zjedzone: ", "Eaten: ") + s.type.label());
        ctx.ui.refresh();
    }

    private void move(Inventory from, Inventory to, ItemStack s) {
        ItemStack one = new ItemStack(s.type, 1, s.quality);
        if (to.add(one)) {
            from.removeOne(s);
        } else {
            ctx.toast(Lang.pick("Nie mieści się (waga lub miejsce).", "It does not fit (weight or slots)."));
        }
        ctx.ui.refresh();
    }
}
