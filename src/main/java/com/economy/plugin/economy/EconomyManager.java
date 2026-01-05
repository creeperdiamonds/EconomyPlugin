package com.economy.plugin.economy;

import com.economy.plugin.EconomyPlugin;
import com.economy.plugin.config.ConfigManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class EconomyManager {
    
    private final EconomyPlugin plugin;
    private final CustomEconomy economy;
    private final ConfigManager configManager;
    private final PriceManager priceManager;
    private final DecimalFormat decimalFormat;
    
    // Advanced economy features
    private final Map<UUID, Double> playerLoans;
    private final Map<UUID, Long> loanTimestamps;
    private final Map<UUID, Double> playerInvestments;
    private final Map<UUID, Long> investmentTimestamps;
    private final Map<UUID, Integer> playerTransactions;
    
    // Economy settings
    private double interestRate;
    private double loanInterestRate;
    private double investmentReturnRate;
    private int maxLoanAmount;
    private int loanDurationHours;
    private int investmentDurationHours;
    private boolean enableInterest;
    private boolean enableLoans;
    private boolean enableInvestments;
    
    public EconomyManager(EconomyPlugin plugin, CustomEconomy economy, ConfigManager configManager, PriceManager priceManager) {
        this.plugin = plugin;
        this.economy = economy;
        this.configManager = configManager;
        this.priceManager = priceManager;
        this.decimalFormat = new DecimalFormat("#,##0.00");
        
        // Initialize advanced economy maps
        this.playerLoans = new ConcurrentHashMap<>();
        this.loanTimestamps = new ConcurrentHashMap<>();
        this.playerInvestments = new ConcurrentHashMap<>();
        this.investmentTimestamps = new ConcurrentHashMap<>();
        this.playerTransactions = new ConcurrentHashMap<>();
        
        loadEconomySettings();
        startEconomyTasks();
    }
    
    public double getItemWorth(Material material, int amount) {
        if (!priceManager.isSellable(material)) {
            return 0.0;
        }
        double price = priceManager.getSellPrice(material);
        return price * amount;
    }
    
    public boolean isSellable(Material material) {
        return priceManager.isSellable(material);
    }
    
    public double sellItem(Player player, ItemStack item) {
        // Validate input parameters
        if (player == null) {
            plugin.getLogger().warning("sellItem called with null player");
            return 0.0;
        }
        
        if (item == null || item.getType() == Material.AIR) {
            return 0.0;
        }
        
        Material material = item.getType();
        int amount = item.getAmount();
        
        // Validate amount
        if (amount <= 0) {
            plugin.getLogger().warning("Invalid item amount: " + amount + " for player " + player.getName());
            return 0.0;
        }
        
        if (!isSellable(material)) {
            return 0.0;
        }
        
        double worth = getItemWorth(material, amount);
        
        // Apply VIP buff if applicable
        worth = plugin.getVipBuffManager().applyBuff(player, worth);
        
        if (worth > 0) {
            try {
                // Check if player has enough items in inventory
                if (!player.getInventory().containsAtLeast(item, amount)) {
                    player.sendMessage("§cYou don't have enough items to sell!");
                    return 0.0;
                }
                
                // Check max balance limit
                if (economy.wouldExceedMaxBalance(player, worth)) {
                    double maxAllowed = economy.getMaxBalance() - economy.getBalance(player);
                    player.sendMessage("§cThis sale would exceed your maximum balance! You can only earn §6$" + formatMoney(maxAllowed) + " §cmore.");
                    return 0.0;
                }
                
                boolean success = economy.depositPlayer(player, worth);
                if (!success) {
                    player.sendMessage("§cFailed to add money to your account. You may have reached the maximum balance.");
                    return 0.0;
                }
                
                player.getInventory().removeItem(item);
                
                String formattedWorth = formatMoney(worth);
                player.sendMessage("§aSold " + amount + " " + formatMaterialName(material) + " for §6$" + formattedWorth);
                
                // Log transaction
                plugin.getTransactionLogger().logTransaction(
                    player.getUniqueId(), 
                    player.getName(), 
                    com.economy.plugin.logging.TransactionLogger.TransactionType.SELL, 
                    worth, 
                    "Sold " + amount + " " + material.name(), 
                    null, 
                    "Server"
                );
                
            } catch (Exception e) {
                plugin.getLogger().severe("Error during sell transaction for player " + player.getName() + ": " + e.getMessage());
                player.sendMessage("§cAn error occurred during the transaction. Please contact an administrator.");
                return 0.0;
            }
        }
        
        return worth;
    }
    
    public double sellAllItems(Player player) {
        double totalEarned = 0.0;
        Map<Material, Integer> soldItems = new HashMap<>();
        
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            
            Material material = item.getType();
            int amount = item.getAmount();
            
            if (isSellable(material)) {
                double worth = getItemWorth(material, amount);
                totalEarned += worth;
                
                soldItems.merge(material, amount, (oldValue, newValue) -> oldValue + newValue);
                player.getInventory().removeItem(item);
            }
        }
        
        if (totalEarned > 0) {
            // Check max balance limit
            if (economy.wouldExceedMaxBalance(player, totalEarned)) {
                double maxAllowed = economy.getMaxBalance() - economy.getBalance(player);
                player.sendMessage("§cThis sale would exceed your maximum balance! You can only earn §6$" + formatMoney(maxAllowed) + " §cmore.");
                return 0.0;
            }
            
            boolean success = economy.depositPlayer(player, totalEarned);
            if (!success) {
                player.sendMessage("§cFailed to add money to your account. You may have reached the maximum balance.");
                return 0.0;
            }
            
            for (Map.Entry<Material, Integer> entry : soldItems.entrySet()) {
                Material material = entry.getKey();
                int amount = entry.getValue();
                double worth = getItemWorth(material, amount);
                player.sendMessage("§aSold " + amount + " " + formatMaterialName(material) + " for §6$" + formatMoney(worth));
            }
            
            player.sendMessage("§eTotal earned: §6$" + formatMoney(totalEarned));
        } else {
            player.sendMessage("§cNo sellable items found in your inventory.");
        }
        
        return totalEarned;
    }
    
    public double sellSpecificItem(Player player, Material material) {
        double totalEarned = 0.0;
        int totalAmount = 0;
        
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() != material) {
                continue;
            }
            
            int amount = item.getAmount();
            double worth = getItemWorth(material, amount);
            totalEarned += worth;
            totalAmount += amount;
            
            player.getInventory().removeItem(item);
        }
        
        if (totalEarned > 0) {
            // Check max balance limit
            if (economy.wouldExceedMaxBalance(player, totalEarned)) {
                double maxAllowed = economy.getMaxBalance() - economy.getBalance(player);
                player.sendMessage("§cThis sale would exceed your maximum balance! You can only earn §6$" + formatMoney(maxAllowed) + " §cmore.");
                return 0.0;
            }
            
            boolean success = economy.depositPlayer(player, totalEarned);
            if (!success) {
                player.sendMessage("§cFailed to add money to your account. You may have reached the maximum balance.");
                return 0.0;
            }
            
            player.sendMessage("§aSold " + totalAmount + " " + formatMaterialName(material) + " for §6$" + formatMoney(totalEarned));
        } else {
            player.sendMessage("§cNo " + formatMaterialName(material) + " found in your inventory or item is not sellable.");
        }
        
        return totalEarned;
    }
    
    public boolean buyItem(Player player, Material material, int amount) {
        // Check if item is buyable
        if (!priceManager.isBuyable(material)) {
            player.sendMessage("§cThis item cannot be bought.");
            return false;
        }
        
        double pricePerItem = priceManager.getBuyPrice(material);
        double totalPrice = pricePerItem * amount;
        
        if (economy.getBalance(player) < totalPrice) {
            player.sendMessage("§cYou don't have enough money! Need: §6$" + formatMoney(totalPrice) + "§c, you have: §6$" + formatMoney(economy.getBalance(player)));
            return false;
        }
        
        // Check min balance limit
        if (economy.wouldGoBelowMinBalance(player, totalPrice)) {
            double minAllowed = economy.getBalance(player) - economy.getMinBalance();
            player.sendMessage("§cThis purchase would go below your minimum balance! You can only spend §6$" + formatMoney(minAllowed) + " §cmore.");
            return false;
        }
        
        boolean success = economy.withdrawPlayer(player, totalPrice);
        if (!success) {
            player.sendMessage("§cFailed to withdraw money from your account.");
            return false;
        }
        
        ItemStack item = new ItemStack(material, amount);
        player.getInventory().addItem(item);
        
        player.sendMessage("§aBought " + amount + " " + formatMaterialName(material) + " for §6$" + formatMoney(totalPrice));
        return true;
    }
    
    public void showItemWorth(Player player, Material material) {
        // Check if item is sellable
        if (!priceManager.isSellable(material)) {
            player.sendMessage("§c" + formatMaterialName(material) + " is not sellable.");
            return;
        }
        
        double pricePerItem = priceManager.getSellPrice(material);
        double priceForStack = pricePerItem * 64;
        
        player.sendMessage("§e" + formatMaterialName(material) + " worth:");
        player.sendMessage("§f1 item: §6$" + formatMoney(pricePerItem));
        player.sendMessage("§f64 items (stack): §6$" + formatMoney(priceForStack));
    }
    
    public void showHandWorth(Player player) {
        ItemStack item = player.getInventory().getItem(0);
        
        if (item == null || item.getType() == Material.AIR) {
            player.sendMessage("§cYou are not holding any item.");
            return;
        }
        
        Material material = item.getType();
        int amount = item.getAmount();
        double totalWorth = getItemWorth(material, amount);
        
        if (totalWorth > 0) {
            player.sendMessage("§e" + amount + " " + formatMaterialName(material) + " in hand worth: §6$" + formatMoney(totalWorth));
        } else {
            player.sendMessage("§c" + formatMaterialName(material) + " is not sellable.");
        }
    }
    
    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();
        
        for (String word : words) {
            if (formatted.length() > 0) {
                formatted.append(" ");
            }
            formatted.append(word.substring(0, 1).toUpperCase() + word.substring(1));
        }
        
        return formatted.toString();
    }
    
    private String formatMoney(double amount) {
        return decimalFormat.format(amount);
    }
    
    public CustomEconomy getEconomy() {
        return economy;
    }
    
    // ===== ADVANCED ECONOMY FEATURES =====
    
    private void loadEconomySettings() {
        this.enableInterest = configManager.getConfig().getBoolean("economy.interest.enabled", true);
        this.enableLoans = configManager.getConfig().getBoolean("economy.loans.enabled", true);
        this.enableInvestments = configManager.getConfig().getBoolean("economy.investments.enabled", true);
        
        this.interestRate = configManager.getConfig().getDouble("economy.interest.rate", 0.02); // 2% daily
        this.loanInterestRate = configManager.getConfig().getDouble("economy.loans.interest-rate", 0.05); // 5%
        this.investmentReturnRate = configManager.getConfig().getDouble("economy.investments.return-rate", 0.03); // 3%
        
        this.maxLoanAmount = configManager.getConfig().getInt("economy.loans.max-amount", 10000);
        this.loanDurationHours = configManager.getConfig().getInt("economy.loans.duration-hours", 24);
        this.investmentDurationHours = configManager.getConfig().getInt("economy.investments.duration-hours", 48);
    }
    
    private void startEconomyTasks() {
        // Interest task - runs daily
        if (enableInterest) {
            plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::processInterest, 
                20L * 60 * 60 * 24, 20L * 60 * 60 * 24); // Daily
        }
        
        // Loan processing task - runs hourly
        if (enableLoans) {
            plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::processLoans, 
                20L * 60 * 60, 20L * 60 * 60); // Hourly
        }
        
        // Investment processing task - runs hourly
        if (enableInvestments) {
            plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::processInvestments, 
                20L * 60 * 60, 20L * 60 * 60); // Hourly
        }
    }
    
    private void processInterest() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            double balance = economy.getBalance(player);
            
            if (balance > 0) {
                double interest = balance * interestRate;
                economy.depositPlayer(player, interest);
                
                player.sendMessage("§6§lDaily Interest! §7You earned §6$" + formatMoney(interest) + " §7in interest!");
                
                // Log transaction
                plugin.getTransactionLogger().logDeposit(playerId, player.getName(), interest, "Daily interest");
            }
        }
    }
    
    private void processLoans() {
        long currentTime = System.currentTimeMillis();
        List<UUID> completedLoans = new ArrayList<>();
        
        for (Map.Entry<UUID, Long> entry : loanTimestamps.entrySet()) {
            UUID playerId = entry.getKey();
            long loanTime = entry.getValue();
            
            long hoursElapsed = (currentTime - loanTime) / (1000 * 60 * 60);
            
            if (hoursElapsed >= loanDurationHours) {
                double loanAmount = playerLoans.get(playerId);
                double totalRepayment = loanAmount * (1 + loanInterestRate);
                
                // Check if player can repay
                Player player = plugin.getServer().getPlayer(playerId);
                if (player != null) {
                    if (economy.getBalance(player) >= totalRepayment) {
                        economy.withdrawPlayer(player, totalRepayment);
                        player.sendMessage("§aLoan repaid successfully! §7Total repayment: §6$" + formatMoney(totalRepayment));
                        
                        // Log transaction
                        plugin.getTransactionLogger().logWithdraw(playerId, player.getName(), totalRepayment, "Loan repayment");
                    } else {
                        // Player can't repay, apply penalty
                        double penalty = totalRepayment * 0.1; // 10% penalty
                        economy.withdrawPlayer(player, Math.min(economy.getBalance(player), totalRepayment + penalty));
                        player.sendMessage("§cLoan repayment failed! §7Penalty applied: §6$" + formatMoney(penalty));
                    }
                }
                
                completedLoans.add(playerId);
            }
        }
        
        // Remove completed loans
        for (UUID playerId : completedLoans) {
            playerLoans.remove(playerId);
            loanTimestamps.remove(playerId);
        }
    }
    
    private void processInvestments() {
        long currentTime = System.currentTimeMillis();
        List<UUID> maturedInvestments = new ArrayList<>();
        
        for (Map.Entry<UUID, Long> entry : investmentTimestamps.entrySet()) {
            UUID playerId = entry.getKey();
            long investmentTime = entry.getValue();
            
            long hoursElapsed = (currentTime - investmentTime) / (1000 * 60 * 60);
            
            if (hoursElapsed >= investmentDurationHours) {
                double investmentAmount = playerInvestments.get(playerId);
                double returns = investmentAmount * (1 + investmentReturnRate);
                
                Player player = plugin.getServer().getPlayer(playerId);
                if (player != null) {
                    economy.depositPlayer(player, returns);
                    player.sendMessage("§a§lInvestment Matured! §7Your investment of §6$" + formatMoney(investmentAmount) + 
                                     " §7has returned §6$" + formatMoney(returns) + " §7(§a+" + formatMoney(returns - investmentAmount) + "§7)");
                    
                    // Log transaction
                    plugin.getTransactionLogger().logDeposit(playerId, player.getName(), returns, "Investment return");
                }
                
                maturedInvestments.add(playerId);
            }
        }
        
        // Remove matured investments
        for (UUID playerId : maturedInvestments) {
            playerInvestments.remove(playerId);
            investmentTimestamps.remove(playerId);
        }
    }
    
    // ===== LOAN METHODS =====
    
    public boolean takeLoan(Player player, double amount) {
        if (!enableLoans) {
            player.sendMessage("§cLoans are disabled on this server.");
            return false;
        }
        
        UUID playerId = player.getUniqueId();
        
        if (playerLoans.containsKey(playerId)) {
            player.sendMessage("§cYou already have an active loan!");
            return false;
        }
        
        if (amount > maxLoanAmount) {
            player.sendMessage("§cMaximum loan amount is §6$" + formatMoney(maxLoanAmount) + "§c!");
            return false;
        }
        
        // Give loan to player
        economy.depositPlayer(player, amount);
        playerLoans.put(playerId, amount);
        loanTimestamps.put(playerId, System.currentTimeMillis());
        
        player.sendMessage("§aLoan approved! §7You received §6$" + formatMoney(amount) + 
                         " §7with §c" + (loanInterestRate * 100) + "%§7 interest.");
        player.sendMessage("§7Repayment due in §e" + loanDurationHours + " hours§7: §6$" + 
                         formatMoney(amount * (1 + loanInterestRate)));
        
        // Log transaction
        plugin.getTransactionLogger().logDeposit(playerId, player.getName(), amount, "Loan taken");
        
        return true;
    }
    
    public void getLoanInfo(Player player) {
        UUID playerId = player.getUniqueId();
        
        if (!playerLoans.containsKey(playerId)) {
            player.sendMessage("§7You don't have any active loans.");
            return;
        }
        
        double loanAmount = playerLoans.get(playerId);
        long loanTime = loanTimestamps.get(playerId);
        long hoursElapsed = (System.currentTimeMillis() - loanTime) / (1000 * 60 * 60);
        long hoursRemaining = loanDurationHours - hoursElapsed;
        
        double totalRepayment = loanAmount * (1 + loanInterestRate);
        
        player.sendMessage("§6§lLoan Information:");
        player.sendMessage("§7Amount: §6$" + formatMoney(loanAmount));
        player.sendMessage("§7Interest Rate: §c" + (loanInterestRate * 100) + "%");
        player.sendMessage("§7Total Repayment: §6$" + formatMoney(totalRepayment));
        player.sendMessage("§7Time Remaining: §e" + hoursRemaining + " hours");
    }
    
    // ===== INVESTMENT METHODS =====
    
    public boolean makeInvestment(Player player, double amount) {
        if (!enableInvestments) {
            player.sendMessage("§cInvestments are disabled on this server.");
            return false;
        }
        
        UUID playerId = player.getUniqueId();
        
        if (playerInvestments.containsKey(playerId)) {
            player.sendMessage("§cYou already have an active investment!");
            return false;
        }
        
        if (economy.getBalance(player) < amount) {
            player.sendMessage("§cYou don't have enough money for this investment!");
            return false;
        }
        
        // Take investment from player
        economy.withdrawPlayer(player, amount);
        playerInvestments.put(playerId, amount);
        investmentTimestamps.put(playerId, System.currentTimeMillis());
        
        double expectedReturns = amount * (1 + investmentReturnRate);
        
        player.sendMessage("§aInvestment started! §7You invested §6$" + formatMoney(amount) + 
                         " §7with expected returns of §a" + (investmentReturnRate * 100) + "%");
        player.sendMessage("§7Matures in §e" + investmentDurationHours + " hours§7: §6$" + formatMoney(expectedReturns));
        
        // Log transaction
        plugin.getTransactionLogger().logWithdraw(playerId, player.getName(), amount, "Investment");
        
        return true;
    }
    
    public void getInvestmentInfo(Player player) {
        UUID playerId = player.getUniqueId();
        
        if (!playerInvestments.containsKey(playerId)) {
            player.sendMessage("§7You don't have any active investments.");
            return;
        }
        
        double investmentAmount = playerInvestments.get(playerId);
        long investmentTime = investmentTimestamps.get(playerId);
        long hoursElapsed = (System.currentTimeMillis() - investmentTime) / (1000 * 60 * 60);
        long hoursRemaining = investmentDurationHours - hoursElapsed;
        
        double expectedReturns = investmentAmount * (1 + investmentReturnRate);
        
        player.sendMessage("§6§lInvestment Information:");
        player.sendMessage("§7Amount: §6$" + formatMoney(investmentAmount));
        player.sendMessage("§7Return Rate: §a" + (investmentReturnRate * 100) + "%");
        player.sendMessage("§7Expected Returns: §6$" + formatMoney(expectedReturns));
        player.sendMessage("§7Time Remaining: §e" + hoursRemaining + " hours");
    }
    
    // ===== ECONOMY STATISTICS =====
    
    public void getEconomyStats(Player player) {
        player.sendMessage("§6§lEconomy Statistics:");
        player.sendMessage("§7§m-------------------\n");
        player.sendMessage("§7Interest System: §6" + (enableInterest ? "Enabled" : "Disabled"));
        player.sendMessage("§7Loan System: §6" + (enableLoans ? "Enabled" : "Disabled"));
        player.sendMessage("§7Investment System: §6" + (enableInvestments ? "Enabled" : "Disabled"));
        player.sendMessage("§7§m-------------------\n");
        
        if (enableInterest) {
            player.sendMessage("§7Daily Interest Rate: §a" + (interestRate * 100) + "%");
        }
        
        if (enableLoans) {
            player.sendMessage("§7Max Loan Amount: §6$" + formatMoney(maxLoanAmount));
            player.sendMessage("§7Loan Interest: §c" + (loanInterestRate * 100) + "%");
            player.sendMessage("§7Active Loans: §6" + playerLoans.size());
        }
        
        if (enableInvestments) {
            player.sendMessage("§7Investment Return: §a" + (investmentReturnRate * 100) + "%");
            player.sendMessage("§7Active Investments: §6" + playerInvestments.size());
        }
        
        player.sendMessage("§7§m-------------------\n");
    }
    
    // ===== TRANSACTION TRACKING =====
    
    public void incrementTransactions(UUID playerId) {
        playerTransactions.merge(playerId, 1, Integer::sum);
    }
    
    public int getTransactionCount(UUID playerId) {
        return playerTransactions.getOrDefault(playerId, 0);
    }
    
    public Map<UUID, Integer> getTopTransactionCounts(int limit) {
        return playerTransactions.entrySet().stream()
                .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed())
                .limit(limit)
                .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), LinkedHashMap::putAll);
    }
}
