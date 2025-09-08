package com.hidefinition.treatymanager;

import com.hidefinition.treatymanager.commands.TreatyCommand;
import com.hidefinition.treatymanager.commands.CoalitionCommand;
import com.hidefinition.treatymanager.commands.TreatiesCommand;
import com.hidefinition.treatymanager.managers.CoalitionManager;
import com.hidefinition.treatymanager.managers.TreatyManager;
import com.hidefinition.treatymanager.managers.ConfigManager;
import com.hidefinition.treatymanager.managers.DatabaseManager;
import com.hidefinition.treatymanager.listeners.PlayerListener;
import com.hidefinition.treatymanager.utils.MessageUtils;
import com.hidefinition.treatymanager.utils.SecurityManager;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.models.Treaty;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.serialization.ConfigurationSerialization;

public class TreatyManagerPlugin extends JavaPlugin {
    
    private DatabaseManager databaseManager;
    private CoalitionManager coalitionManager;
    private TreatyManager treatyManager;
    private ConfigManager configManager;
    
    @Override
    public void onEnable() {
        saveDefaultConfig();
        
        ConfigurationSerialization.registerClass(Coalition.class);
        ConfigurationSerialization.registerClass(Treaty.class);
        
        this.configManager = new ConfigManager(this);
        this.databaseManager = new DatabaseManager(this);
        this.coalitionManager = new CoalitionManager(this, databaseManager);
        this.treatyManager = new TreatyManager(this, coalitionManager, databaseManager);
        
        registerCommands();
        registerListeners();
        
        getServer().getScheduler().runTaskTimer(this, SecurityManager::cleanupOldEntries, 20L * 60 * 5, 20L * 60 * 5);
        
        getServer().getScheduler().runTaskTimer(this, () -> {
            treatyManager.cleanupExpiredTreaties();
        }, 20L * 60 * 30, 20L * 60 * 30);
        
        MessageUtils.sendConsoleMessage("&b✦ &fTreaty Manager &bv" + getDescription().getVersion() + " &fby &bHiDefinition &fenabled!");
    }
    
    @Override
    public void onDisable() {
        if (coalitionManager != null) {
            coalitionManager.saveData();
        }
        if (treatyManager != null) {
            treatyManager.saveData();
        }
        if (databaseManager != null) {
            databaseManager.closeConnection();
        }
        
        MessageUtils.sendConsoleMessage("&b✦ &fTreaty Manager &bdisabled!");
    }
    
    private void registerCommands() {
        getCommand("treaty").setExecutor(new TreatyCommand(this));
        getCommand("coalition").setExecutor(new CoalitionCommand(this));
        getCommand("treaties").setExecutor(new TreatiesCommand(this));
    }
    
    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
    }
    
    public CoalitionManager getCoalitionManager() {
        return coalitionManager;
    }
    
    public TreatyManager getTreatyManager() {
        return treatyManager;
    }
    
    public ConfigManager getConfigManager() {
        return configManager;
    }
}