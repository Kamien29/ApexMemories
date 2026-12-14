package pl.apex.memories.inventory;

import java.util.ArrayList;
import java.util.List;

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
        return s != null && s.type != null && s.count > 0 && add(s.type, s.count, s.quality);
    }

    /** Czy cały stos da się dodać bez zmiany zawartości plecaka. */
    public boolean canAdd(ItemStack s) {
        if (s == null || s.type == null || s.count <= 0) {
            return false;
        }
        Inventory trial = copy();
        return trial.add(s.copy());
    }

    /**
     * Sprawdza i dodaje całą listę atomowo: albo każdy zakup trafi do ekwipunku,
     * albo nie zmieni się nic. Przydaje się przy rozpakowywaniu torby z kasy.
     */
    public boolean canAddAll(List<ItemStack> items) {
        if (items == null) {
            return false;
        }
        Inventory trial = copy();
        for (ItemStack item : items) {
            if (!trial.add(item == null ? null : item.copy())) {
                return false;
            }
        }
        return true;
    }

    public boolean addAll(List<ItemStack> items) {
        if (!canAddAll(items)) {
            return false;
        }
        for (ItemStack item : items) {
            add(item.copy());
        }
        return true;
    }

    private Inventory copy() {
        Inventory result = new Inventory(maxWeight, maxSlots);
        for (ItemStack stack : stacks) {
            result.stacks.add(stack.copy());
        }
        return result;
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
