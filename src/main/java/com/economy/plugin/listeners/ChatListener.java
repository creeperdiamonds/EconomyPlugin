package com.economy.plugin.listeners;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.placeholders.SimplePlaceholderManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatListener implements Listener {
    
    private final SimplePlaceholderManager placeholderManager;
    
    public ChatListener(EconomyPlugin plugin, SimplePlaceholderManager placeholderManager) {
        this.placeholderManager = placeholderManager;
    }
    
    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();
        
        String replacedMessage = placeholderManager.replacePlaceholders(player, message);
        
        if (!message.equals(replacedMessage)) {
            event.setMessage(replacedMessage);
        }
    }
}
