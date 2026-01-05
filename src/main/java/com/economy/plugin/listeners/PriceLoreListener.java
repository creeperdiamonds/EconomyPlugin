package com.economy.plugin.listeners;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.utils.ItemLoreManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Listener for automatic price lore updates
 */
public class PriceLoreListener implements Listener {

    private final EconomyPlugin plugin;
    private final ItemLoreManager itemLoreManager;

    public PriceLoreListener(EconomyPlugin plugin, ItemLoreManager itemLoreManager) {
        this.plugin = plugin;
        this.itemLoreManager = itemLoreManager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        // Auto-update price lore on join if enabled
        if (plugin.getConfig().getBoolean("item_lore.update_on_join", false)) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                itemLoreManager.updateInventoryPriceLore(player);
                player.sendMessage("§6[PriceLore] §aPrice information automatically updated!");
            }, 20L); // 1 second delay
        }
    }

    @EventHandler
    public void onPlayerPickupItem(PlayerPickupItemEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem().getItemStack();
        
        // Auto-update price lore on pickup if enabled
        if (plugin.getConfig().getBoolean("item_lore.update_on_pickup", true)) {
            // Only update if item doesn't already have price lore
            if (item.hasItemMeta() && item.getItemMeta().hasLore()) {
                boolean hasPriceLore = false;
                for (String line : item.getItemMeta().getLore()) {
                    if (line.contains("(Sell Price)") || line.contains("(Buy Price)") || 
                        line.contains("Profit:") || line.contains("Loss:")) {
                        hasPriceLore = true;
                        break;
                    }
                }
                
                // Skip update if item already has price lore
                if (hasPriceLore) {
                    return;
                }
            }
            
            ItemStack updatedItem = itemLoreManager.addPriceLore(item);
            if (!updatedItem.equals(item)) {
                event.getItem().setItemStack(updatedItem);
            }
        }
    }
}
