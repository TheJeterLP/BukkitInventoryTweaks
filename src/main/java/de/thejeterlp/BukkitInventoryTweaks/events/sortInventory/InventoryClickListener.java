package de.thejeterlp.BukkitInventoryTweaks.events.sortInventory;

import de.thejeterlp.BukkitInventoryTweaks.BukkitInventoryTweaks;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class InventoryClickListener implements Listener {

    // Slots 0-8 are the hotbar, 36+ are armor and off hand. Both stay untouched.
    private static final int PLAYER_FROM = 9;
    private static final int PLAYER_TO = 36;

    @EventHandler(ignoreCancelled = true)
    public void onRightClickOutside(InventoryClickEvent e) {
        HumanEntity player = e.getWhoClicked();
        if (e.getSlotType() != InventoryType.SlotType.OUTSIDE
                || !e.isRightClick()
                || !player.hasPermission("bit.sortinventory")) {
            return;
        }

        // Right click outside with an item on the cursor means "drop one".
        ItemStack cursor = e.getCursor();
        if (cursor != null && cursor.getType() != Material.AIR) {
            return;
        }

        // getInventory() is the top inventory. Avoids InventoryView, which became an interface in 1.21.
        Inventory top = e.getInventory();
        switch (top.getType()) {
            case CRAFTING:
                Bukkit.getScheduler().runTask(BukkitInventoryTweaks.getInstance(),
                        () -> InventorySorter.sort(player.getInventory(), PLAYER_FROM, PLAYER_TO));
                break;
            case BARREL:
            case CHEST:
            case ENDER_CHEST:
            case SHULKER_BOX:
                // Plugin menus are chests without a holder/location. Never rearrange those.
                if (top.getLocation() != null || top.getType() == InventoryType.ENDER_CHEST) {
                    sortNextTick(player, top);
                }
                break;
            default:
                break;
        }
    }

    // Inventories should not be modified inside the click event itself.
    private void sortNextTick(HumanEntity player, Inventory inv) {
        Bukkit.getScheduler().runTask(BukkitInventoryTweaks.getInstance(), () -> {
            // The player may have closed it in the meantime.
            if (inv.getViewers().contains(player)) {
                InventorySorter.sort(inv, 0, inv.getSize());
            }
        });
    }
}
