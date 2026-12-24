package de.thejeterlp.BukkitInventoryTweaks.events.sortInventory;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Sorts a slot range in three steps: read and merge, sort, write back.
 * The inventory is only touched in the last step, so nothing can get lost halfway.
 */
public final class InventorySorter {

    private static final Comparator<ItemStack> ORDER = Comparator
            .comparing((ItemStack stack) -> stack.getType().name())
            .thenComparing(Comparator.comparingInt(ItemStack::getAmount).reversed());

    private InventorySorter() {
    }

    /**
     * @param from first slot (inclusive)
     * @param to   last slot (exclusive)
     * @return false if the result would not fit; the inventory is unchanged then
     */
    public static boolean sort(Inventory inv, int from, int to) {
        List<ItemStack> sorted = new ArrayList<>();
        for (int slot = from; slot < to; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (stack != null && stack.getType() != Material.AIR) {
                merge(sorted, stack.clone());
            }
        }

        if (sorted.size() > to - from) {
            return false;
        }

        sorted.sort(ORDER);

        for (int slot = from; slot < to; slot++) {
            int index = slot - from;
            inv.setItem(slot, index < sorted.size() ? sorted.get(index) : null);
        }
        return true;
    }

    private static void merge(List<ItemStack> target, ItemStack stack) {
        int max = Math.max(1, stack.getMaxStackSize());
        int left = stack.getAmount();

        // Fill up existing stacks first. isSimilar also compares enchantments, names etc.
        for (ItemStack existing : target) {
            if (left == 0) {
                return;
            }
            if (existing.getAmount() < max && existing.isSimilar(stack)) {
                int moved = Math.min(max - existing.getAmount(), left);
                existing.setAmount(existing.getAmount() + moved);
                left -= moved;
            }
        }

        while (left > 0) {
            ItemStack rest = stack.clone();
            rest.setAmount(Math.min(max, left));
            target.add(rest);
            left -= rest.getAmount();
        }
    }
}
