package org.btuk.minecraft.hotbarfunctionitem;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Represents the actions to perform upon clicking or interaction with a hotbar item.
 */
public interface PlayerItemInteractionAction {
    void onInteraction(PlayerInteractEvent event);
    void onClick(InventoryClickEvent event);
}
