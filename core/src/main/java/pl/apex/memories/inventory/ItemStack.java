package pl.apex.memories.inventory;

import pl.apex.memories.localization.Lang;

/** Stos przedmiotów jednego rodzaju. Jakość 0–1: stan części używanej albo ile zostało materiału. */
public class ItemStack {
    public ItemType type;
    public int count = 1;
    public float quality = 1f;
    /** Gdy to karton ze sprzętem — id z katalogu gear/Gear. */
    public String gear = "";

    public ItemStack() {
    }

    public ItemStack(ItemType type, int count, float quality) {
        this.type = type;
        this.count = count;
        this.quality = quality;
    }

    public ItemStack copy() {
        ItemStack s = new ItemStack(type, count, quality);
        s.gear = gear;
        return s;
    }

    public float weight() {
        if (gear != null && !gear.isEmpty()) {
            pl.apex.memories.gear.Gear.Def d = pl.apex.memories.gear.Gear.get(gear);
            if (d != null) {
                return d.weight * count;
            }
        }
        return type.weight * count;
    }

    public boolean isGear() {
        return gear != null && !gear.isEmpty();
    }

    public boolean canMerge(ItemType t, float q) {
        return type == t && Math.abs(quality - q) < 0.001f && (gear == null || gear.isEmpty());
    }

    public String label() {
        if (isGear()) {
            pl.apex.memories.gear.Gear.Def d = pl.apex.memories.gear.Gear.get(gear);
            if (d != null) {
                return d.name();
            }
        }
        String s = type.label();
        if (type.cat == ItemType.Cat.CAR && quality < 0.99f) {
            s += " (" + Lang.pick("używana ", "used ") + Math.round(quality * 100) + "%)";
        } else if (type.isConsumable() && quality < 0.99f) {
            s += " (" + Lang.pick("zostało ", "left ") + Math.round(quality * 100) + "%)";
        }
        return count > 1 ? s + " ×" + count : s;
    }
}
