package com.hidefinition.treatymanager.managers;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {
    
    private final TreatyManagerPlugin plugin;
    private FileConfiguration config;
    
    public ConfigManager(TreatyManagerPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
        
        addDefaults();
        plugin.saveConfig();
    }
    
    private void addDefaults() {
        config.addDefault("settings.max-coalitions-per-server", 50);
        config.addDefault("settings.max-members-per-coalition", 20);
        config.addDefault("settings.max-treaties-per-coalition", 10);
        config.addDefault("settings.treaty-expiry-days", 30);
        config.addDefault("settings.auto-cleanup-expired", true);
        config.addDefault("settings.require-both-leaders-for-treaty", false);
        config.addDefault("settings.allow-cross-world-coalitions", true);
        
        config.addDefault("messages.coalition-created", "Coalition {name} has been created!");
        config.addDefault("messages.coalition-disbanded", "Coalition {name} has been disbanded");
        config.addDefault("messages.treaty-proposed", "Treaty {name} has been proposed to {target}");
        config.addDefault("messages.treaty-accepted", "Treaty {name} has been accepted");
        
        config.options().copyDefaults(true);
    }
    
    public int getMaxCoalitionsPerServer() {
        return config.getInt("settings.max-coalitions-per-server", 50);
    }
    
    public int getMaxMembersPerCoalition() {
        return config.getInt("settings.max-members-per-coalition", 20);
    }
    
    public int getMaxTreatiesPerCoalition() {
        return config.getInt("settings.max-treaties-per-coalition", 10);
    }
    
    public int getTreatyExpiryDays() {
        return config.getInt("settings.treaty-expiry-days", 30);
    }
    
    public boolean isAutoCleanupExpired() {
        return config.getBoolean("settings.auto-cleanup-expired", true);
    }
    
    public boolean requireBothLeadersForTreaty() {
        return config.getBoolean("settings.require-both-leaders-for-treaty", false);
    }
    
    public boolean allowCrossWorldCoalitions() {
        return config.getBoolean("settings.allow-cross-world-coalitions", true);
    }
    
    public String getMessage(String key) {
        return config.getString("messages." + key, key);
    }
    
    public void reloadConfig() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }
}