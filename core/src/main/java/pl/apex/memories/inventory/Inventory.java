package pl.apex.memories.inventory;

import java.util.ArrayList;

/** Pojemnik na przedmioty z limitem wagi i liczby miejsc (plecak gracza, schowek w domu). */
public class Inventory {
    public ArrayList<ItemStack> stacks = new ArrayList<ItemStack>();
    public float maxWeight = 25f;
    public int maxSlots = 14;

    public Inventory() {
    }

    public Inventory(float maxWeight, int maxSlots) {
        this.maxWeight = maxWeight;
        this.maxSlots = maxSlots;
    }

    public float weight() {
        float w = 0f;
        for (ItemStack s : stacks) {
            w += s.weight();
        }
        return w;
    }

    private ItemStack mergeTarget(ItemType t, float q) {
        for (ItemStack s : stacks) {
            if (s.canMerge(t, q)) {
                return s;
            }
        }
        return null;
    }

    public boolean canAdd(ItemType t, int n, float q) {
        if (weight() + t.weight * n > maxWeight + 0.001f) {
            return false;
        }
        return mergeTarget(t, q) != null || stacks.size() < maxSlots;
    }

    public boolean add(ItemType t, int n, float q) {
        if (!canAdd(t, n, q)) {
            return false;
        }
        ItemStack m = mergeTarget(t, q);
        if (m != null) {
            m.count += n;
        } else {
            stacks.add(new ItemStack(t, n, q));
        }
        return true;
    }

    public boolean add(ItemStack s) {
        return add(s.type, s.count, s.quality);
    }

    /** Najlepszy (najwyższa jakość) stos danego rodzaju albo null. */
    public ItemStack find(ItemType t) {
        ItemStack best = null;
        for (ItemStack s : stacks) {
            if (s.type == t && (best == null || s.quality > best.quality)) {
                best = s;
            }
        }
        return best;
    }

    public boolean has(ItemType t) {
        return find(t) != null;
    }

    public int count(ItemType t) {
        int c = 0;
        for (ItemStack s : stacks) {
            if (s.type == t) {
                c += s.count;
            }
        }
        return c;
    }

    public void removeStack(ItemStack s) {
        stacks.remove(s);
    }

    /** Zdejmuje jedną sztukę ze stosu (stos znika, gdy pusty). */
    public void removeOne(ItemStack s) {
        s.count--;
        if (s.count <= 0) {
            stacks.remove(s);
        }
    }

    /** Zużywa część materiału z najlepszego stosu; po wyczerpaniu zdejmuje jedną sztukę. */
    public void use(ItemType t, float amount) {
        ItemStack s = find(t);
        if (s == null) {
            return;
        }
        s.quality -= amount;
        if (s.quality <= 0.01f) {
            removeOne(s);
        }
    }
}
