package com.economy.plugin.gui;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.economy.EconomyManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class SellGUI {
    
    private final EconomyManager economyManager;
    private final String inventoryTitle;
    
    public SellGUI(EconomyPlugin plugin, EconomyManager economyManager) {
        this.economyManager = economyManager;
        this.inventoryTitle = "§6Sell Items";
    }
    
    public void openGUI(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 54, inventoryTitle);
        
        // Create border with unmovable items
        ItemStack borderItem = createBorderItem();
        ItemStack sellButton = createSellButton();
        ItemStack infoItem = createInfoItem();
        
        // Set border items (unmovable)
        for (int i = 45; i < 54; i++) {
            if (i == 49) {
                inventory.setItem(i, sellButton);
            } else if (i == 53) {
                inventory.setItem(i, infoItem);
            } else {
                inventory.setItem(i, borderItem);
            }
        }
        
        // Clear the main area (movable area)
        for (int i = 0; i < 45; i++) {
            inventory.setItem(i, new ItemStack(Material.AIR));
        }
        
        player.openInventory(inventory);
    }
    
    public void processSell(Player player, Inventory inventory) {
        double totalEarned = 0.0;
        int soldItems = 0;
        int returnedItems = 0;
        
        for (int i = 0; i < 45; i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            
            if (i == 49 || i == 45 || i == 53) {
                continue;
            }
            
            Material material = item.getType();
            int amount = item.getAmount();
            
            if (economyManager.isSellable(material)) {
                double worth = economyManager.getItemWorth(material, amount);
                totalEarned += worth;
                soldItems++;
                
                inventory.setItem(i, new ItemStack(Material.AIR));
            } else {
                player.getInventory().addItem(item);
                returnedItems++;
                inventory.setItem(i, new ItemStack(Material.AIR));
            }
        }
        
        if (totalEarned > 0) {
            // Check max balance limit
            if (economyManager.getEconomy().wouldExceedMaxBalance(player, totalEarned)) {
                double maxAllowed = economyManager.getEconomy().getMaxBalance() - economyManager.getEconomy().getBalance(player);
                player.sendMessage("§cThis sale would exceed your maximum balance! You can only earn §6$" + String.format("%.2f", maxAllowed) + " §cmore.");
                
                // Return all items to inventory
                for (int i = 0; i < 45; i++) {
                    ItemStack item = inventory.getItem(i);
                    if (item != null && item.getType() != Material.AIR) {
                        player.getInventory().addItem(item);
                        inventory.setItem(i, new ItemStack(Material.AIR));
                    }
                }
                player.closeInventory();
                return;
            }
            
            boolean success = economyManager.getEconomy().depositPlayer(player, totalEarned);
            if (!success) {
                player.sendMessage("§cFailed to add money to your account. You may have reached the maximum balance.");
                
                // Return all items to inventory
                for (int i = 0; i < 45; i++) {
                    ItemStack item = inventory.getItem(i);
                    if (item != null && item.getType() != Material.AIR) {
                        player.getInventory().addItem(item);
                        inventory.setItem(i, new ItemStack(Material.AIR));
                    }
                }
                player.closeInventory();
                return;
            }
            
            player.sendMessage("§aSold " + soldItems + " stack(s) for §6$" + String.format("%.2f", totalEarned));
        }
        
        if (returnedItems > 0) {
            player.sendMessage("§e" + returnedItems + " stack(s) were not sellable and returned to your inventory.");
        }
        
        if (totalEarned == 0 && returnedItems == 0) {
            player.sendMessage("§cNo items to sell.");
        }
        
        player.closeInventory();
    }
    
    private ItemStack createSellButton() {
        ItemStack item = new ItemStack(Material.EMERALD_BLOCK);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§a§lSell All Items");
            List<String> lore = new ArrayList<>();
            lore.add("§7Click to sell all sellable items");
            lore.add("§7in the GUI above.");
            lore.add("");
            lore.add("§eNon-sellable items will be");
            lore.add("§ereturned to your inventory.");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createInfoItem() {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§e§lHow to Use");
            List<String> lore = new ArrayList<>();
            lore.add("§71. Place items in the GUI");
            lore.add("§72. Click the green block to sell");
            lore.add("§73. Non-sellable items are returned");
            lore.add("§74. Use /worth to check prices");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private ItemStack createBorderItem() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName("§8");
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    public String getInventoryTitle() {
        return inventoryTitle;
    }
}
