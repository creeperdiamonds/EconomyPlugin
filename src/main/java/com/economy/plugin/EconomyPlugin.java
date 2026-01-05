package com.economy.plugin;

import com.economy.plugin.commands.*;
import com.economy.plugin.config.ConfigManager;
import com.economy.plugin.auction.AuctionGUI;
import com.economy.plugin.auction.AuctionListener;
import com.economy.plugin.auction.AuctionManager;
import com.economy.plugin.economy.CustomEconomy;
import com.economy.plugin.economy.EconomyManager;
import com.economy.plugin.economy.PriceManager;
import com.economy.plugin.economy.ShopSystem;
import com.economy.plugin.economy.TaxSystem;
import com.economy.plugin.economy.VipBuffManager;
import com.economy.plugin.orders.OrderManager;
import com.economy.plugin.gui.SellGUI;
import com.economy.plugin.listeners.InventoryListener;
import com.economy.plugin.listeners.ChatListener;
import com.economy.plugin.listeners.PriceLoreListener;
import com.economy.plugin.listeners.TabScoreboardListener;
import com.economy.plugin.storage.EconomyStorage;
import com.economy.plugin.logging.TransactionLogger;
import com.economy.plugin.utils.AutoCompleteUtils;
import com.economy.plugin.utils.ItemLoreManager;
import com.economy.plugin.placeholders.SimplePlaceholderManager;
import com.economy.plugin.placeholders.TabScoreboardManager;
import org.bukkit.command.CommandExecutor;
import org.bukkit.plugin.java.JavaPlugin;

public class EconomyPlugin extends JavaPlugin {
    
    private CustomEconomy economy;
    private EconomyManager economyManager;
    private ConfigManager configManager;
    private EconomyStorage storage;
    private TransactionLogger transactionLogger;
    private TaxSystem taxSystem;
    private ShopSystem shopSystem;
    private AuctionManager auctionManager;
    private AuctionGUI auctionGUI;
    private AuctionListener auctionListener;
    private PriceManager priceManager;
    private SellGUI sellGUI;
    private ItemLoreManager itemLoreManager;
    private VipBuffManager vipBuffManager;
    private OrderManager orderManager;
    private AutoCompleteUtils autoCompleteUtils;
    private SimplePlaceholderManager placeholderManager;
    private TabScoreboardManager tabScoreboardManager;
    
    @Override
    public void onEnable() {
        getLogger().info("EconomyPlugin is enabling...");
        
        // Create plugin instances in correct order
        this.configManager = new ConfigManager(this);
        this.storage = new EconomyStorage(this);
        this.transactionLogger = new TransactionLogger(this);
        this.taxSystem = new TaxSystem(this, storage, transactionLogger);
        this.shopSystem = new ShopSystem(this, storage, transactionLogger);
        this.priceManager = new PriceManager(this, configManager, storage, transactionLogger);
        double maxBalance = configManager.getConfig().getDouble("economy.max_balance", 10000000.0);
        double minBalance = configManager.getConfig().getDouble("economy.min_balance", -10000.0);
        this.economy = new CustomEconomy(this, maxBalance, minBalance);
        this.economyManager = new EconomyManager(this, economy, configManager, priceManager);
        this.auctionManager = new AuctionManager(this, economyManager);
        this.auctionGUI = new AuctionGUI(auctionManager);
        this.auctionListener = new AuctionListener(this, auctionManager, auctionGUI);
        this.sellGUI = new SellGUI(this, economyManager);
        this.itemLoreManager = new ItemLoreManager(this, priceManager);
        this.vipBuffManager = new VipBuffManager(this);
        this.orderManager = new OrderManager(this);
        this.autoCompleteUtils = new AutoCompleteUtils(this, priceManager, orderManager);
        this.placeholderManager = new SimplePlaceholderManager(this, economy, economyManager);
        this.tabScoreboardManager = new TabScoreboardManager(this, economy, economyManager);
        
        // Register economy
        if (!setupEconomy()) {
            getLogger().severe("Failed to set up economy!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        // Register commands
        registerCommands();
        
        // Register listeners
        registerListeners();
        
        // Print configuration summary
        configManager.printConfigurationSummary();
        priceManager.printPriceStatistics();
        
        // Start tab and scoreboard auto-update
        tabScoreboardManager.startAutoUpdate();
        
        getLogger().info("EconomyPlugin has been enabled successfully!");
    }
    
    @Override
    public void onDisable() {
        getLogger().info("EconomyPlugin is disabling...");
        
        // Save data
        if (storage != null) {
            storage.saveData();
        }
        
        if (transactionLogger != null) {
            transactionLogger.saveData();
        }
        
        getLogger().info("EconomyPlugin disabled successfully!");
    }
    
    private void registerCommands() {
        // Basic commands
        registerCommand("worth", new WorthCommand(this, economyManager));
        registerCommand("sell", new SellCommand(this, economyManager, priceManager));
        registerCommand("sellall", new SellAllCommand(this, economyManager));
        registerCommand("sellgui", new SellGUICommand(this, sellGUI));
        registerCommand("buy", new BuyCommand(this, economyManager, priceManager, itemLoreManager, autoCompleteUtils));
        registerCommand("shop", new ShopCommand(this, shopSystem));
        registerCommand("pricelore", new PriceLoreCommand(this, itemLoreManager));
        registerCommand("vip", new VipCommand(this, vipBuffManager));
        registerCommand("debugvip", new DebugVipCommand(this, vipBuffManager));
        registerCommand("order", new OrderCommand(this, orderManager));
        registerCommand("setprice", new SetPriceCommand(this, priceManager, autoCompleteUtils));
        registerCommand("balance", new BalanceCommand(this, economyManager));
        registerCommand("bal", new BalanceCommand(this, economyManager));
        
        // Admin commands
        registerCommand("economy", new EconomyCommand(this, economyManager, storage));
        registerCommand("balancetop", new BalanceTopCommand(this, storage));
        registerCommand("baltop", new BalanceTopCommand(this, storage));
        registerCommand("transactions", new TransactionCommand(this, transactionLogger));
        
        // Auction house command
        registerCommand("auctionhouse", new AuctionHouseCommand(this, auctionManager));
        registerCommand("ah", new AuctionHouseCommand(this, auctionManager));
        registerCommand("auction", new AuctionSubCommand(this, auctionManager));
        registerCommand("pay", new PayCommand(this, economyManager));
    }
    
    private void registerCommand(String commandName, CommandExecutor executor) {
        if (getCommand(commandName) != null) {
            getCommand(commandName).setExecutor(executor);
        } else {
            getLogger().warning("Command '" + commandName + "' not found in plugin.yml!");
        }
    }
    
    private void registerListeners() {
        // Enable standalone placeholder system
        getServer().getPluginManager().registerEvents(new ChatListener(this, placeholderManager), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(this, sellGUI), this);
        getServer().getPluginManager().registerEvents(new PriceLoreListener(this, itemLoreManager), this);
        getServer().getPluginManager().registerEvents(auctionListener, this);
        getServer().getPluginManager().registerEvents(new TabScoreboardListener(this, tabScoreboardManager), this);
        
        getLogger().info("Standalone placeholder system enabled - No PlaceholderAPI dependency required!");
        getLogger().info("Tab and scoreboard system enabled with auto-updates!");
    }
    
    private boolean setupEconomy() {
        // Our economy is standalone, no service registration needed
        return true;
    }
    
    // Getters for other classes
    public CustomEconomy getEconomy() {
        return economy;
    }
    
    public EconomyManager getEconomyManager() {
        return economyManager;
    }
    
    public ConfigManager getConfigManager() {
        return configManager;
    }
    
    public PriceManager getPriceManager() {
        return priceManager;
    }
    
    public EconomyStorage getStorage() {
        return storage;
    }
    
    public TransactionLogger getTransactionLogger() {
        return transactionLogger;
    }
    
    public TaxSystem getTaxSystem() {
        return taxSystem;
    }
    
    public ShopSystem getShopSystem() {
        return shopSystem;
    }
    
    public ItemLoreManager getItemLoreManager() {
        return itemLoreManager;
    }
    
    public VipBuffManager getVipBuffManager() {
        return vipBuffManager;
    }
    
    public OrderManager getOrderManager() {
        return orderManager;
    }
    
    public AutoCompleteUtils getAutoCompleteUtils() {
        return autoCompleteUtils;
    }
    
    public SimplePlaceholderManager getPlaceholderManager() {
        return placeholderManager;
    }
    
    public TabScoreboardManager getTabScoreboardManager() {
        return tabScoreboardManager;
    }
}