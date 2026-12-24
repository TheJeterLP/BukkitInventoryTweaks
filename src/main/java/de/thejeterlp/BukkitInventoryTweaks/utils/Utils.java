package de.thejeterlp.BukkitInventoryTweaks.utils;

import de.thejeterlp.BukkitInventoryTweaks.BukkitInventoryTweaks;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class Utils {

    private static final int STORAGE_SIZE = 36;
    private static final int OFF_HAND_SLOT = 40;

    public static void debug(String msg) {
        if (Config.DEBUG.getBoolean()) {
            BukkitInventoryTweaks.getInstance().getLogger().info(msg);
        }
    }

    public static void replaceWithAnotherItem(Player p, ItemStack item) {
        PlayerInventory inv = p.getInventory();
        boolean mainHand = false;

        if (inv.getItemInMainHand().isSimilar(inv.getItemInOffHand())) {
            Utils.debug("Item in Main hand is the same as in off hand! Doing nothing...");
            return;
        }

        ItemStack consumed = null;
        if (inv.getItemInMainHand().isSimilar(item)) {
            consumed = inv.getItemInMainHand();
            mainHand = true;
            Utils.debug("Item in Mainhand is similar to item used!");
        } else if (inv.getItemInOffHand().isSimilar(item)) {
            consumed = inv.getItemInOffHand();
            Utils.debug("Item in Offhand is similar to item used!");
        }

        if (consumed == null) return;

        Utils.debug("Item used before actually removing: " + consumed);
        if (consumed.getAmount() == 1) {
            consumed = null;
            if (mainHand) {
                inv.setItemInMainHand(new ItemStack(Material.AIR));
                Utils.debug("Held after removing: " + inv.getItemInMainHand());
            } else {
                inv.setItemInOffHand(new ItemStack(Material.AIR));
                Utils.debug("Held after removing: " + inv.getItemInOffHand());
            }
        } else if (consumed.getAmount() == 0) {
            Utils.debug("Amount of held is already 0, no removing necessary.");
        } else {
            Utils.debug("Amount of held is bigger than 1, no replacing of ItemStack necessary.");
        }


        //Ensure that we dropped everything of that itemstack
        if (consumed == null || consumed.getType() == Material.AIR) {
            final int handSlot = mainHand ? inv.getHeldItemSlot() : OFF_HAND_SLOT;
            final int sourceSlot = findReplacementSlot(item, inv, handSlot);
            if (sourceSlot == -1) {
                Utils.debug("No matching item found in Inventory.");
                return;
            }

            final ItemStack expected = inv.getItem(sourceSlot).clone();

            // The replacement stays in its slot until it is really moved, so it can't get lost in the meantime.
            BukkitInventoryTweaks.getInstance().getServer().getScheduler().scheduleSyncDelayedTask(BukkitInventoryTweaks.getInstance(), new Runnable() {
                @Override
                public void run() {
                    ItemStack replacement = inv.getItem(sourceSlot);
                    if (!p.isOnline() || !isEmpty(inv.getItem(handSlot)) || !expected.isSimilar(replacement)) {
                        Utils.debug("Inventory has changed in the meantime! Doing nothing...");
                        return;
                    }

                    Utils.debug("Matching Item found! Moving " + replacement + " from slot " + sourceSlot + " to slot " + handSlot);
                    inv.setItem(sourceSlot, null);
                    inv.setItem(handSlot, replacement);
                    Utils.playSound(p);
                }

            }, 5);
        }
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getType() == Material.AIR;
    }

    /**
     * Searches hotbar and main inventory, but neither armor nor off hand.
     *
     * @return the slot of the replacement or -1 if there is none
     */
    private static int findReplacementSlot(ItemStack target, PlayerInventory inv, int handSlot) {
        Material m = target.getType();

        //First check if the same material is existing in INV
        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (slot != handSlot && !isEmpty(stack) && stack.getType() == m) {
                return slot;
            }
        }

        //Now check if similar item is existing
        if (!Config.REPLACE_ITEMS_EXACT.getBoolean()) {
            for (int slot = 0; slot < STORAGE_SIZE; slot++) {
                ItemStack stack = inv.getItem(slot);
                if (slot != handSlot && !isEmpty(stack) && isSameGroup(m, stack.getType())) {
                    return slot;
                }
            }
        }

        return -1;
    }

    private static boolean isSameGroup(Material a, Material b) {
        return (ItemGroups.isFood(a) && ItemGroups.isFood(b))
                || (ItemGroups.isSword(a) && ItemGroups.isSword(b))
                || (ItemGroups.isPickaxe(a) && ItemGroups.isPickaxe(b))
                || (ItemGroups.isShovel(a) && ItemGroups.isShovel(b))
                || (ItemGroups.isAxe(a) && ItemGroups.isAxe(b))
                || (ItemGroups.isHoe(a) && ItemGroups.isHoe(b));
    }

    public static void playSound(Player p) {
        if (Config.REPLACE_ITEMS_PLAY_SOUND.getBoolean()) {
            p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 10, 10);
        }
    }

}
