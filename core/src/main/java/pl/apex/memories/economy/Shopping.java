package pl.apex.memories.economy;

import java.util.ArrayList;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.world.AreaId;
import pl.apex.memories.world.Prop;
import pl.apex.memories.world.PropFactory;

/**
 * Zakupy: koszyk, kasa, torba. Produkty są fizycznymi przedmiotami na półkach: bierzesz je do ręki,
 * wkładasz do koszyka, płacisz przy kasie i dostajesz torbę, którą trzeba zanieść do samochodu i do domu.
 */
public class Shopping {
    public static class Line {
        public final ItemStack stack;
        public final long price;

        Line(ItemStack stack, long price) {
            this.stack = stack;
            this.price = price;
        }
    }

    public boolean hasBasket;
    public final ArrayList<Line> basket = new ArrayList<Line>();

    public long total() {
        long t = 0;
        for (Line l : basket) {
            t += l.price;
        }
        return t;
    }

    public boolean isEmpty() {
        return basket.isEmpty();
    }

    /** Zniżka dla znajomych sprzedawców (relacja ≥ 30). */
    public static float discount(GameContext ctx) {
        if (ctx.place() == AreaId.SHOP_FOOD && ctx.state.npc("halina").relation >= 30f) {
            return 0.95f;
        }
        if (ctx.place() == AreaId.JUNKYARD && ctx.state.npc("ryszard").relation >= 30f) {
            return 0.7f;
        }
        return 1f;
    }

    public boolean addToBasket(GameContext ctx, Prop p) {
        if (ctx == null || p == null || !p.forSale || !hasBasket
                || ctx.interaction.getHeld() != p) {
            if (ctx != null) {
                ctx.toast(Lang.pick("Weź koszyk i trzymaj produkt, aby włożyć go do środka.",
                        "Take a basket and hold the product before adding it."));
            }
            return false;
        }
        long price = Math.round(p.priceGr * discount(ctx));
        basket.add(new Line(p.stack.copy(), price));
        String label = p.stack.label();
        ctx.interaction.drop();
        ctx.area.destroy(p);
        ctx.toast(Lang.pick("Do koszyka: ", "In the basket: ") + label);
        return true;
    }

    /** Odkłada produkt z ręki bezpośrednio na ladę. Koszyk nie jest do tego wymagany. */
    public boolean placeOnCounter(GameContext ctx, Prop p) {
        if (ctx == null || p == null || !p.forSale || ctx.interaction.getHeld() != p) {
            if (ctx != null) {
                ctx.toast(Lang.pick("Weź produkt do ręki, aby położyć go na ladzie.",
                        "Pick up the product before placing it on the counter."));
            }
            return false;
        }
        long price = Math.round(p.priceGr * discount(ctx));
        basket.add(new Line(p.stack.copy(), price));
        String label = p.stack.label();
        ctx.interaction.drop();
        ctx.area.destroy(p);
        ctx.toast(Lang.pick("Na ladzie: ", "On the counter: ") + label);
        return true;
    }

    /** Płaci za koszyk; torba z zakupami pojawia się na ladzie (x, y, z). */
    public boolean checkout(GameContext ctx, float x, float y, float z) {
        if (basket.isEmpty()) {
            ctx.toast(Lang.pick("Najpierw włóż produkty do koszyka.", "Put some products in the basket first."));
            return false;
        }
        long total = total();
        if (!ctx.pay(total)) {
            return false;
        }
        ArrayList<ItemStack> items = new ArrayList<ItemStack>();
        for (Line l : basket) {
            items.add(l.stack);
        }
        Prop bag = PropFactory.createBag(items, x, y, z);
        ctx.area.props.add(bag);
        basket.clear();
        hasBasket = false;
        ctx.toast(Lang.pick("Zapłacono ", "Paid ") + Money.fmt(total) + Lang.pick(". Weź torbę z lady.", ". Take the bag from the counter."));
        return true;
    }

    public void reset() {
        basket.clear();
        hasBasket = false;
    }
}
