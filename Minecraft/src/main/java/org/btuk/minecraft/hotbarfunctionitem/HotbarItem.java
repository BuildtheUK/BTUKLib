package org.btuk.minecraft.hotbarfunctionitem;

import org.btuk.minecraft.misc.PlayerUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;

import java.util.List;

/**
 * Represents and manages a 'Hotbar Item' - A hotbar item which is always there for a player, under a given condition
 */
public abstract class HotbarItem {

    /** The slot which this hotbar item should be added to */
    private final int slot;

    /** The item which should be added as the hotbar item */
    protected final ItemStack item;

    /** Any items which can be deleted and not moved if they are blocking the slot to add the item to */
    private final List<ItemStack> deletables;

    /** The refresh period on which to give the player the item, in number of ticks */
    private final int period;

    /** A reference to the interaction listener which looks for the interaction and runs the action */
    private final InteractRerouterListener listener;

    /** Tracks the taskID of the scheduled task which gives the players the item in their hotbars */
    private int taskID = -1;

    /**
     * @return Whether the scheduled task to give players the item in their hotbars is running
     */
    private boolean isScheduleRunning() {
        return taskID != -1;
    }

    /**
     * Initialises a Hotbar Item with no action
     * @param slot The slot which this hotbar item should be added to
     * @param item The item which should be added as the hotbar item
     * @param deletables Any items which can be deleted and not moved if they are blocking the slot to add the item to
     * @param period The refresh period on which to give the player the item, in number of ticks.
     *               A tick is 50ms. 20 ticks is 1 second.
     */
    public HotbarItem(int slot, ItemStack item, ItemStack[] deletables, int period) {

        this(slot, item, deletables, period, new NoActionItemInteract());

    }

    /**
     * Initialises a Hotbar Item with an action
     * @param slot The slot which this hotbar item should be added to
     * @param item The item which should be added as the hotbar item
     * @param deletables Any items which can be deleted and not moved if they are blocking the slot to add the item to
     * @param period The refresh period on which to give the player the item, in number of ticks.
     *               A tick is 50ms. 20 ticks is 1 second.
     * @param action The action which is to be performed if clicking or interacting with this hotbar item.
     */
    public HotbarItem(int slot, ItemStack item, ItemStack[] deletables, int period,
                         PlayerItemInteractionAction action) {
        this.slot = slot;
        this.item = item;
        this.deletables = List.of(deletables);
        this.period = period;
        this.listener = new InteractRerouterListener(new ItemStack[]{item}, action);
    }

    /**
     * Logic to determine whether to give the hotbar item to the given player
     * @param player The player to check
     * @return Whether to provide the hotbar item to the given player
     */
    protected abstract boolean display(Player player);

    /**
     * Starts the schedule to place the item in the players hotbar.
     * <p>If the schedule is already started, stops it and restarts it.</p>
     * Once the schedule starts, registers the listen.
     * @param plugin A reference to a plugin
     * @return Whether the schedule started successfully
     */
    public final boolean restart(Plugin plugin) {

        if (isScheduleRunning()) {
            stop(plugin.getServer().getScheduler());
        }

        taskID = plugin.getServer().getScheduler().scheduleSyncRepeatingTask(plugin, new Runnable() {
            public void run() {
                // Go through all online players
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (display(player))
                         provideItem(player);
                    else
                        // (If not, remove it if it is there)
                        PlayerUtils.removeItemFromPlayerSlot(player, slot, item);
                }
            }
        }, 0L, period);

        if (isScheduleRunning())
            listener.register(plugin);

        return isScheduleRunning();
    }

    /**
     * Unregisters the listener, then stops the schedule to place the item in players' hotbar and removes the item from
     * the hotbar of all players.
     * @param scheduler A reference to the Bukkit scheduler.
     */
    public final void stop(BukkitScheduler scheduler) {

        listener.unregister();

        scheduler.cancelTask(taskID);
        taskID = -1;

        for (Player player : Bukkit.getOnlinePlayers())
            PlayerUtils.removeItemFromPlayerSlot(player, slot, item);
    }

    /**
     * Provides the item to the player in the appropriate slot
     * @param p The player to provide the item to
     */
    private void provideItem(Player p) {

        //Gets the item in the slot where the hotbar item ought to be
        ItemStack currentItemInSlot = p.getInventory().getItem(slot - 1);

        p.getInventory().setItem(slot - 1, item);

        if (currentItemInSlot!=null && !(currentItemInSlot.equals(item) || deletables.contains(currentItemInSlot))) {
            // If it's not the current one or the deletables, attempts to move the current item to a free slot if there is one available
            int iEmptySlot = PlayerUtils.getAvailableHotbarSlot(p);
            if (iEmptySlot != -1)
                p.getInventory().setItem(iEmptySlot, currentItemInSlot);

            p.getInventory().setItem(slot - 1, item);
        }
    }
}
