package pl.apex.memories.game;

import pl.apex.memories.inventory.ItemType;

/** Część zamówiona w sklepie z częściami (płatność przy odbiorze). */
public class PartOrder {
    public ItemType item;
    public int qty = 1;
    public int readyDay;

    public PartOrder() {
    }

    public PartOrder(ItemType item, int qty, int readyDay) {
        this.item = item;
        this.qty = qty;
        this.readyDay = readyDay;
    }
}
