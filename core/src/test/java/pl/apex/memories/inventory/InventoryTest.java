package pl.apex.memories.inventory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

public class InventoryTest {
    @Test
    public void addAllIsAtomicWhenTheBagIsTooHeavy() {
        Inventory inventory = new Inventory(1.0f, 4);

        boolean added = inventory.addAll(Arrays.asList(
                new ItemStack(ItemType.BREAD, 1, 1f),
                new ItemStack(ItemType.MILK, 1, 1f)));

        assertFalse(added);
        assertTrue(inventory.stacks.isEmpty());
        assertEquals(0f, inventory.weight(), 0f);
    }

    @Test
    public void addAllMergesMatchingStacksAndKeepsAllItems() {
        Inventory inventory = new Inventory(2.0f, 1);

        boolean added = inventory.addAll(Arrays.asList(
                new ItemStack(ItemType.BREAD, 1, 1f),
                new ItemStack(ItemType.BREAD, 1, 1f)));

        assertTrue(added);
        assertEquals(1, inventory.stacks.size());
        assertEquals(2, inventory.count(ItemType.BREAD));
        assertEquals(1.0f, inventory.weight(), 0.0001f);
    }
}
