package com.hidefinition.treatymanager.managers;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CoalitionManager {
    
    private final TreatyManagerPlugin plugin;
    private final Map<String, Coalition> coalitions;
    private final Map<UUID, String> playerCoalitions;
    private final DatabaseManager database;
    
    public CoalitionManager(TreatyManagerPlugin plugin, DatabaseManager database) {
        this.plugin = plugin;
        this.database = database;
        this.coalitions = new ConcurrentHashMap<>();
        this.playerCoalitions = new ConcurrentHashMap<>();
        
        loadData();
    }
    
    
    public void loadData() {
        database.loadAllCoalitions().thenAccept(loadedCoalitions -> {
            coalitions.clear();
            playerCoalitions.clear();
            
            for (Map.Entry<String, Coalition> entry : loadedCoalitions.entrySet()) {
                Coalition coalition = entry.getValue();
                coalitions.put(coalition.getId(), coalition);
                
                for (UUID member : coalition.getMembers()) {
                    playerCoalitions.put(member, coalition.getId());
                }
            }
            
            plugin.getLogger().info("Loaded " + coalitions.size() + " coalitions from database");
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Failed to load coalitions from database: " + throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }
    
    public void saveData() {
        // Save all coalitions to database
        for (Coalition coalition : coalitions.values()) {
            database.saveCoalition(coalition).exceptionally(throwable -> {
                plugin.getLogger().severe("Failed to save coalition " + coalition.getId() + ": " + throwable.getMessage());
                return null;
            });
        }
    }
    
    public void saveCoalition(Coalition coalition) {
        database.saveCoalition(coalition).exceptionally(throwable -> {
            plugin.getLogger().severe("Failed to save coalition " + coalition.getId() + ": " + throwable.getMessage());
            return null;
        });
    }
    
    public boolean createCoalition(String name, UUID leaderId) {
        String sanitizedName = MessageUtils.sanitizeInput(name);
        
        if (!MessageUtils.isValidName(sanitizedName)) {
            return false;
        }
        
        if (isPlayerInCoalition(leaderId)) {
            return false;
        }
        
        if (coalitionExists(sanitizedName)) {
            return false;
        }
        
        String id = UUID.randomUUID().toString().substring(0, 8);
        Coalition coalition = new Coalition(id, sanitizedName, leaderId);
        
        coalitions.put(id, coalition);
        playerCoalitions.put(leaderId, id);
        
        saveCoalition(coalition);
        return true;
    }
    
    public boolean disbandCoalition(String coalitionId, UUID playerId) {
        Coalition coalition = getCoalition(coalitionId);
        if (coalition == null || !coalition.isLeader(playerId)) {
            return false;
        }
        
        for (UUID member : coalition.getMembers()) {
            playerCoalitions.remove(member);
        }
        
        coalitions.remove(coalitionId);
        database.deleteCoalition(coalitionId);
        return true;
    }
    
    public boolean invitePlayer(String coalitionId, UUID inviterId, UUID invitedId) {
        Coalition coalition = getCoalition(coalitionId);
        if (coalition == null || !coalition.hasPermission(inviterId)) {
            return false;
        }
        
        if (isPlayerInCoalition(invitedId)) {
            return false;
        }
        
        coalition.addMember(invitedId);
        playerCoalitions.put(invitedId, coalitionId);
        
        saveCoalition(coalition);
        return true;
    }
    
    public boolean kickPlayer(String coalitionId, UUID kickerId, UUID kickedId) {
        Coalition coalition = getCoalition(coalitionId);
        if (coalition == null || !coalition.hasPermission(kickerId)) {
            return false;
        }
        
        if (coalition.isLeader(kickedId)) {
            return false;
        }
        
        coalition.removeMember(kickedId);
        playerCoalitions.remove(kickedId);
        
        saveCoalition(coalition);
        return true;
    }
    
    public boolean leaveCoalition(UUID playerId) {
        String coalitionId = playerCoalitions.get(playerId);
        if (coalitionId == null) {
            return false;
        }
        
        Coalition coalition = getCoalition(coalitionId);
        if (coalition == null) {
            return false;
        }
        
        if (coalition.isLeader(playerId)) {
            if (coalition.getMembers().size() > 1) {
                return false;
            }
            disbandCoalition(coalitionId, playerId);
        } else {
            coalition.removeMember(playerId);
            playerCoalitions.remove(playerId);
            saveCoalition(coalition);
        }
        
        return true;
    }
    
    public boolean promoteMember(String coalitionId, UUID promoterId, UUID promotedId) {
        Coalition coalition = getCoalition(coalitionId);
        if (coalition == null || !coalition.isLeader(promoterId)) {
            return false;
        }
        
        if (!coalition.isMember(promotedId) || coalition.isModerator(promotedId)) {
            return false;
        }
        
        coalition.addModerator(promotedId);
        saveCoalition(coalition);
        return true;
    }
    
    public boolean demoteMember(String coalitionId, UUID demoterId, UUID demotedId) {
        Coalition coalition = getCoalition(coalitionId);
        if (coalition == null || !coalition.isLeader(demoterId)) {
            return false;
        }
        
        if (!coalition.isModerator(demotedId)) {
            return false;
        }
        
        coalition.removeModerator(demotedId);
        saveCoalition(coalition);
        return true;
    }
    
    public Coalition getCoalition(String coalitionId) {
        return coalitions.get(coalitionId);
    }
    
    public Coalition getPlayerCoalition(UUID playerId) {
        String coalitionId = playerCoalitions.get(playerId);
        return coalitionId != null ? getCoalition(coalitionId) : null;
    }
    
    public boolean isPlayerInCoalition(UUID playerId) {
        return playerCoalitions.containsKey(playerId);
    }
    
    public boolean coalitionExists(String name) {
        return coalitions.values().stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(name));
    }
    
    public Collection<Coalition> getAllCoalitions() {
        return new ArrayList<>(coalitions.values());
    }
    
    public Collection<Coalition> getPublicCoalitions() {
        return coalitions.values().stream()
                .filter(Coalition::isPublic)
                .toList();
    }
    
    public Coalition findCoalitionByName(String name) {
        return coalitions.values().stream()
                .filter(c -> c.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }
    
    public boolean updateCoalition(String coalitionId, String field, Object value, UUID editorId) {
        Coalition coalition = getCoalition(coalitionId);
        if (coalition == null || !coalition.hasPermission(editorId)) {
            return false;
        }
        
        try {
            switch (field.toLowerCase()) {
                case "name":
                    String newName = MessageUtils.sanitizeInput((String) value);
                    if (!MessageUtils.isValidName(newName) || coalitionExists(newName)) {
                        return false;
                    }
                    coalition.setName(newName);
                    break;
                case "description":
                    String newDesc = MessageUtils.sanitizeInput((String) value);
                    if (!MessageUtils.isValidDescription(newDesc)) {
                        return false;
                    }
                    coalition.setDescription(newDesc);
                    break;
                case "tag":
                    String newTag = MessageUtils.sanitizeInput((String) value);
                    if (newTag.length() > 6) {
                        return false;
                    }
                    coalition.setTag(newTag);
                    break;
                case "public":
                    coalition.setPublic((Boolean) value);
                    break;
                default:
                    return false;
            }
            saveCoalition(coalition);
            return true;
        } catch (ClassCastException e) {
            return false;
        }
    }
}