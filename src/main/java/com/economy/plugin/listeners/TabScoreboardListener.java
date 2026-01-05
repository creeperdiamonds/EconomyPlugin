package com.economy.plugin.listeners;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.placeholders.TabScoreboardManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class TabScoreboardListener implements Listener {
    
    private final EconomyPlugin plugin;
    private final TabScoreboardManager tabScoreboardManager;
    
    public TabScoreboardListener(EconomyPlugin plugin, TabScoreboardManager tabScoreboardManager) {
        this.plugin = plugin;
        this.tabScoreboardManager = tabScoreboardManager;
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        // Update player's tab and scoreboard when they join
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            tabScoreboardManager.updatePlayerTab(event.getPlayer());
            tabScoreboardManager.updatePlayerScoreboard(event.getPlayer());
        }, 20L); // 1 second delay to ensure player is fully loaded
    }
    
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        // Clean up player's custom scoreboard when they leave
        tabScoreboardManager.clearPlayerScoreboard(event.getPlayer());
    }
}