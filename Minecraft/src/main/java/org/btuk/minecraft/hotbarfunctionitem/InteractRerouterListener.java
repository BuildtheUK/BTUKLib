package org.btuk.minecraft.hotbarfunctionitem;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;
import java.util.List;

/**
 * A listener which will block all item manipulation events for given items in the inventory but will intercept any
 * InventoryClickEvent or PlayerInteractEvent corresponding to the given item and reroute them to the specified
 * action.
 * <p>This could for example be used for hotbar 'menu openers' (items a player can click to open a menu).</p>
 * <p>Dropping the item, dragging the item or otherwise manipulating the item will be blocked.</p>
 */
public class InteractRerouterListener implements Listener {

    /** A list of items which can trigger this */
    private final List<ItemStack> triggerItems;

    /** The action to perform after clicking one of the trigger items */
    private final PlayerItemInteractionAction action;

    /**
     * Constructs the object and registers the event listeners
     * @param triggerItems An array of items to trigger this event
     * @param action The action to perform on click and interaction of one of the triggering items
     */
    public InteractRerouterListener(ItemStack[] triggerItems, PlayerItemInteractionAction action) {
        this.triggerItems = Arrays.asList(triggerItems);
        this.action = action;
    }

    /**
     * Detects all interaction events, checks whether they interacted with the menu opener item, and if so,
     * runs the action. The event will be cancelled after the action is run.
     *
     * @param event A player interact event
     */
    @EventHandler
    public void interactEvent(PlayerInteractEvent event) {
        // Checks the item in their hand
        if (event.getItem() != null) {
            if (triggerItems.contains(event.getItem())) {
                //Runs the action
                action.onInteraction(event);
                //Cancel the event
                event.setCancelled(true);
            }
        }
    }

    /**
     * Detects inventory click events, checks whether they clicked the menu opener item, and if so, cancels
     * the event and opens the menu
     * @param event An inventory click event
     */
    @EventHandler
    public void onClick(InventoryClickEvent event) {

        if (event.getCurrentItem() != null) {
            if (triggerItems.contains(event.getCurrentItem())) {
                //Runs the action
                action.onClick(event);
                //Cancel the event
                event.setCancelled(true);
            }
        }
    }

    /*
    The following events are to prevent the navigator being moved in the inventory,
    causing duplicate items which are difficult to remove.
     */
    @EventHandler
    public final void swapHands(PlayerSwapHandItemsEvent e) {
        if (triggerItems.contains(e.getOffHandItem())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public final void dropItem(PlayerDropItemEvent e) {
        if (triggerItems.contains(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public final void dragItem(InventoryMoveItemEvent e) {
        if (triggerItems.contains(e.getItem())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public final void dragItem(InventoryDragEvent e) {
        if (triggerItems.contains(e.getOldCursor())) {
            e.setCancelled(true);
        }

        if (e.getCursor() == null) {
            return;
        }

        if (triggerItems.contains(e.getCursor())) {
            e.setCancelled(true);
        }
    }

    /**
     * Registers the listener under the given plugin
     * @param plugin A reference to a plugin to register this event under
     */
    public void register(Plugin plugin) {
        Bukkit.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /**
     * Unregister the event handlers of this listener.
     */
    public void unregister() {
        HandlerList.unregisterAll(this);
    }
}
