package pl.apex.memories.world;

import java.util.List;

import com.badlogic.gdx.math.Vector3;

import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;

/** Tworzy przedmioty fizyczne na podstawie stosu z ekwipunku (współrzędne światowe). */
public final class PropFactory {
    private PropFactory() {
    }

    /** Dół przedmiotu na wysokości baseY. */
    public static Prop create(ItemStack s, float x, float baseY, float z) {
        ItemType t = s.type;
        Vector3 size = new Vector3(t.w, t.h, t.d);
        Vector3 center = new Vector3(x, baseY + t.h / 2f + 0.002f, z);
        return new Prop(s, center, size);
    }

    public static Prop createBag(List<ItemStack> contents, float x, float baseY, float z) {
        Prop p = create(new ItemStack(ItemType.BAG, 1, 1f), x, baseY, z);
        for (ItemStack s : contents) {
            p.contents.add(s.copy());
        }
        return p;
    }

    public static Prop createForSale(ItemType t, float quality, long priceGr, float x, float baseY, float z) {
        Prop p = create(new ItemStack(t, 1, quality), x, baseY, z);
        p.forSale = true;
        p.priceGr = priceGr;
        return p;
    }
}
