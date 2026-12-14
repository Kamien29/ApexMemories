package pl.apex.memories.economy;

import java.util.ArrayList;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;

/** Lombard: skupuje narzędzia i części z plecaka za ok. 40% ceny (zużyte warte mniej). Jedzenia nie bierze. */
public class PawnPanel extends Panel {
    public PawnPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Lombard", "Pawn shop");
    }

    private long offer(ItemStack s) {
        float q = (s.type.cat == ItemType.Cat.CAR || s.type.isConsumable()) ? s.quality : 1f;
        return Math.round(s.type.price * 0.4f * q);
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(3f);
        t.add(ctx.ui.text(Lang.pick("Właściciel: „Przynieś, co masz, dam uczciwą cenę. Czterdzieści procent i ani grosza więcej.”",
                "Owner: \"Bring what you have, I'll give an honest price. Forty percent and not a penny more.\""))).width(width()).row();
        t.add(ctx.ui.line(Lang.pick("Masz: ", "You have: ") + Money.fmt(ctx.state.money))).row();
        boolean any = false;
        for (final ItemStack s : new ArrayList<ItemStack>(ctx.state.inventory.stacks)) {
            if (s.type.cat == ItemType.Cat.FOOD || s.type == ItemType.BAG) {
                continue;
            }
            any = true;
            final long o = offer(s);
            t.add(ctx.ui.btn(Lang.pick("Sprzedaj: ", "Sell: ") + s.label() + " — " + Money.fmt(o), o > 0, () -> {
                ctx.state.inventory.removeOne(s);
                ctx.state.money += o;
                ctx.toast(Lang.pick("Sprzedano za ", "Sold for ") + Money.fmt(o));
                ctx.ui.refresh();
            })).row();
        }
        if (!any) {
            t.add(ctx.ui.text(Lang.pick("W plecaku nie masz nic, co lombard by wziął.", "Nothing in your backpack the pawnbroker would take."))).width(width()).row();
        }
    }
}
