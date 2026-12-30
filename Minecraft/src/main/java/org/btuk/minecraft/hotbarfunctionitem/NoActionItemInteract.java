package org.btuk.minecraft.hotbarfunctionitem;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Represents a PlayerItemInteractionAction which performs no action when interacting or clicking
 */
class NoActionItemInteract implements PlayerItemInteractionAction {
    @Override
    public void onInteraction(PlayerInteractEvent event) {}

    @Override
    public void onClick(InventoryClickEvent event) {}
}
