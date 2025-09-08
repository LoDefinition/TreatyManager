package com.hidefinition.treatymanager.gui;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.models.Treaty;
import com.hidefinition.treatymanager.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

public class CoalitionGUI {
    
    private final TreatyManagerPlugin plugin;
    
    public CoalitionGUI(TreatyManagerPlugin plugin) {
        this.plugin = plugin;
    }
    
    public void openCoalitionMain(Player player) {
        Inventory gui = Bukkit.createInventory(null, 54, "§b✦ Coalition Management");
        
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        
        if (playerCoalition == null) {
            gui.setItem(13, createItem(Material.EMERALD_BLOCK, "§a⚒ Create Coalition", 
                "§7Click to create a new coalition", "§f", "§7You are not in any coalition"));
            
            gui.setItem(29, createItem(Material.BOOK, "§b▤ Browse Coalitions", 
                "§7View all public coalitions"));
            
            gui.setItem(33, createItem(Material.COMPASS, "§b◉ Search Coalitions", 
                "§7Search for specific coalitions"));
        } else {
            gui.setItem(10, createItem(Material.DIAMOND_BLOCK, "§b◆ " + playerCoalition.getName(), 
                "§7Your Coalition", "§f", 
                "§7Members: §f" + playerCoalition.getMembers().size(),
                "§7Role: " + getPlayerRole(playerCoalition, player.getUniqueId())));
            
            gui.setItem(12, createItem(Material.PAPER, "§b☺ Manage Members", 
                "§7Invite, kick, or promote members"));
            
            gui.setItem(14, createItem(Material.WRITABLE_BOOK, "§b▣ Treaties", 
                "§7View and manage treaties"));
            
            gui.setItem(16, createItem(Material.ANVIL, "§b⚙ Coalition Settings", 
                "§7Edit name, description, and settings"));
                
            gui.setItem(28, createItem(Material.EMERALD, "§a◈ Allied Coalitions", 
                "§7View and manage coalition allies"));
            
            if (playerCoalition.isLeader(player.getUniqueId())) {
                gui.setItem(31, createItem(Material.TNT, "§c☢ Disband Coalition", 
                    "§cPermanently delete this coalition", "§7", "§c⚠ This action cannot be undone!"));
            } else {
                gui.setItem(31, createItem(Material.BARRIER, "§c◄ Leave Coalition", 
                    "§7Leave your current coalition"));
            }
        }
        
        gui.setItem(49, createItem(Material.BOOK, "§b▦ All Treaties", 
            "§7View all server treaties"));
        
        gui.setItem(45, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    public void openCoalitionList(Player player) {
        Collection<Coalition> publicCoalitions = plugin.getCoalitionManager().getPublicCoalitions();
        
        int size = Math.min(54, Math.max(18, (publicCoalitions.size() + 8) / 9 * 9));
        Inventory gui = Bukkit.createInventory(null, size, "§b◆ Public Coalitions");
        
        int slot = 0;
        for (Coalition coalition : publicCoalitions) {
            if (slot >= size - 9) break;
            
            List<String> lore = new ArrayList<>();
            lore.add("§7Members: §f" + coalition.getMembers().size());
            lore.add("§7Leader: §f" + getPlayerName(coalition.getLeader()));
            
            if (!coalition.getDescription().isEmpty()) {
                lore.add("§f");
                lore.add("§7" + coalition.getDescription());
            }
            
            if (!coalition.getTag().isEmpty()) {
                lore.add("§f");
                lore.add("§7Tag: §b[" + coalition.getTag() + "]");
            }
            
            lore.add("§f");
            lore.add("§e▶ Click to view details");
            
            gui.setItem(slot++, createItem(Material.SHIELD, 
                "§b◆ " + coalition.getName(), lore.toArray(new String[0])));
        }
        
        gui.setItem(size - 5, createItem(Material.ARROW, "§a← Back", "§7Return to main menu"));
        gui.setItem(size - 1, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    public void openTreatyList(Player player, String coalitionId) {
        Coalition coalition = plugin.getCoalitionManager().getCoalition(coalitionId);
        if (coalition == null) {
            MessageUtils.sendError(player, "Coalition not found!");
            return;
        }
        
        Collection<Treaty> treaties = plugin.getTreatyManager().getCoalitionTreaties(coalitionId);
        
        int size = Math.min(54, Math.max(18, (treaties.size() + 8) / 9 * 9));
        Inventory gui = Bukkit.createInventory(null, size, "§b▣ " + coalition.getName() + " Treaties");
        
        int slot = 0;
        for (Treaty treaty : treaties) {
            if (slot >= size - 9) break;
            
            Material material = getTreatyMaterial(treaty);
            
            List<String> lore = new ArrayList<>();
            lore.add("§7Type: §f" + treaty.getType().getDisplayName());
            lore.add("§7Status: " + getStatusColor(treaty.getStatus()) + treaty.getStatus().name());
            
            Coalition other = getOtherCoalition(treaty, coalitionId);
            if (other != null) {
                lore.add("§7Partner: §f" + other.getName());
            }
            
            if (!treaty.getDescription().isEmpty()) {
                lore.add("§f");
                lore.add("§7" + MessageUtils.truncate(treaty.getDescription(), 30));
            }
            
            lore.add("§f");
            if (treaty.getStatus() == Treaty.TreatyStatus.PROPOSED) {
                if (treaty.getTargetCoalitionId().equals(coalitionId)) {
                    lore.add("§a▶ Left-click to accept");
                    lore.add("§c▶ Right-click to decline");
                } else {
                    lore.add("§e▶ Waiting for response");
                }
            } else if (treaty.getStatus() == Treaty.TreatyStatus.ACTIVE) {
                lore.add("§b▶ Left-click for treaty book");
                lore.add("§c▶ Right-click to revoke");
            } else {
                lore.add("§7▶ Click to view details");
            }
            
            gui.setItem(slot++, createItem(material, 
                treaty.getType().getEmoji() + " §b" + treaty.getName(), lore.toArray(new String[0])));
        }
        
        if (coalition.hasPermission(player.getUniqueId())) {
            gui.setItem(size - 9, createItem(Material.WRITABLE_BOOK, "§a✎ Propose New Treaty", 
                "§7Create a new treaty proposal"));
        }
        
        gui.setItem(size - 5, createItem(Material.ARROW, "§a← Back", "§7Return to coalition menu"));
        gui.setItem(size - 1, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    public void openMemberManagement(Player player, String coalitionId) {
        Coalition coalition = plugin.getCoalitionManager().getCoalition(coalitionId);
        if (coalition == null) {
            MessageUtils.sendError(player, "Coalition not found!");
            return;
        }
        
        Set<UUID> members = coalition.getMembers();
        int size = Math.min(54, Math.max(18, (members.size() + 8) / 9 * 9));
        Inventory gui = Bukkit.createInventory(null, size, "§b☺ " + coalition.getName() + " Members");
        
        int slot = 0;
        for (UUID memberId : members) {
            if (slot >= size - 9) break;
            
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(memberId);
            String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
            
            List<String> lore = new ArrayList<>();
            
            if (coalition.isLeader(memberId)) {
                lore.add("§6◆ Leader");
            } else if (coalition.isModerator(memberId)) {
                lore.add("§e◆ Moderator");
            } else {
                lore.add("§7◆ Member");
            }
            
            if (offlinePlayer.isOnline()) {
                lore.add("§a● Online");
            } else {
                lore.add("§7● Offline");
                if (offlinePlayer.getLastPlayed() > 0) {
                    long timeDiff = System.currentTimeMillis() - offlinePlayer.getLastPlayed();
                    String timeAgo = formatTimeAgo(timeDiff);
                    lore.add("§7Last seen: " + timeAgo + " ago");
                }
            }
            
            lore.add("§f");
            
            if (coalition.hasPermission(player.getUniqueId()) && !coalition.isLeader(memberId)) {
                if (coalition.isModerator(memberId)) {
                    lore.add("§c▶ Left-click to demote");
                } else {
                    lore.add("§e▶ Left-click to promote");
                }
                lore.add("§c▶ Right-click to kick");
            } else {
                lore.add("§7▶ Click to view profile");
            }
            
            ItemStack playerHead = createPlayerHead(offlinePlayer, "§b" + playerName, lore.toArray(new String[0]));
            gui.setItem(slot++, playerHead);
        }
        
        if (coalition.hasPermission(player.getUniqueId())) {
            gui.setItem(size - 9, createItem(Material.EMERALD, "§a+ Invite Member", 
                "§7Invite a player to join your coalition"));
        }
        
        gui.setItem(size - 5, createItem(Material.ARROW, "§a← Back", "§7Return to coalition menu"));
        gui.setItem(size - 1, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    private ItemStack createPlayerHead(OfflinePlayer player, String name, String... lore) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        
        meta.setOwningPlayer(player);
        meta.setDisplayName(MessageUtils.colorize(name));
        
        if (lore.length > 0) {
            List<String> coloredLore = new ArrayList<>();
            for (String line : lore) {
                coloredLore.add(MessageUtils.colorize(line));
            }
            meta.setLore(coloredLore);
        }
        
        skull.setItemMeta(meta);
        return skull;
    }
    
    public void openAllTreaties(Player player) {
        Collection<Treaty> allTreaties = plugin.getTreatyManager().getAllActiveTreaties();
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        boolean isStaff = player.hasPermission("treatymanager.admin");
        
        List<Treaty> visibleTreaties = new ArrayList<>();
        for (Treaty treaty : allTreaties) {
            if (isSecretTreaty(treaty)) {
                if (isStaff || (playerCoalition != null && 
                    (treaty.getProposerCoalitionId().equals(playerCoalition.getId()) || 
                     treaty.getTargetCoalitionId().equals(playerCoalition.getId())))) {
                    visibleTreaties.add(treaty);
                }
            } else {
                visibleTreaties.add(treaty);
            }
        }
        
        int size = Math.min(54, Math.max(18, (visibleTreaties.size() + 8) / 9 * 9));
        Inventory gui = Bukkit.createInventory(null, size, "§b◦ All Server Treaties");
        
        int slot = 0;
        for (Treaty treaty : visibleTreaties) {
            if (slot >= size - 9) break;
            
            Material material = getTreatyMaterial(treaty);
            
            List<String> lore = new ArrayList<>();
            lore.add("§7Type: §f" + treaty.getType().getDisplayName());
            lore.add("§7Status: " + getStatusColor(treaty.getStatus()) + treaty.getStatus().name());
            
            Coalition proposer = plugin.getCoalitionManager().getCoalition(treaty.getProposerCoalitionId());
            Coalition target = plugin.getCoalitionManager().getCoalition(treaty.getTargetCoalitionId());
            
            if (proposer != null && target != null) {
                lore.add("§7Between: §f" + proposer.getName() + " §7& §f" + target.getName());
            }
            
            if (isSecretTreaty(treaty)) {
                lore.add("§c※ Secret Treaty");
            }
            
            if (!treaty.getDescription().isEmpty()) {
                lore.add("§f");
                lore.add("§7" + MessageUtils.truncate(treaty.getDescription(), 30));
            }
            
            lore.add("§f");
            lore.add("§7▶ Click to view details");
            
            String displayName = treaty.getType().getEmoji() + " §b" + treaty.getName();
            if (isSecretTreaty(treaty)) {
                displayName = "§c" + treaty.getType().getEmoji() + " §4" + treaty.getName();
            }
            
            gui.setItem(slot++, createItem(material, displayName, lore.toArray(new String[0])));
        }
        
        gui.setItem(size - 5, createItem(Material.ARROW, "§a← Back", "§7Return to main menu"));
        gui.setItem(size - 1, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    private boolean isSecretTreaty(Treaty treaty) {
        return treaty.getConditions().containsKey("secret") && 
               (Boolean) treaty.getConditions().getOrDefault("secret", false);
    }
    
    public void openCoalitionSearch(Player player, String searchTerm) {
        Collection<Coalition> allCoalitions = plugin.getCoalitionManager().getPublicCoalitions();
        List<Coalition> filteredCoalitions = new ArrayList<>();
        
        String lowerSearchTerm = searchTerm.toLowerCase();
        
        for (Coalition coalition : allCoalitions) {
            if (coalition.getName().toLowerCase().contains(lowerSearchTerm) ||
                (!coalition.getTag().isEmpty() && coalition.getTag().toLowerCase().contains(lowerSearchTerm)) ||
                (!coalition.getDescription().isEmpty() && coalition.getDescription().toLowerCase().contains(lowerSearchTerm))) {
                filteredCoalitions.add(coalition);
            }
        }
        
        int size = Math.min(54, Math.max(18, (filteredCoalitions.size() + 8) / 9 * 9));
        String searchTitle = searchTerm.isEmpty() ? "§b◉ All Coalitions" : "§b◉ Search: " + searchTerm;
        Inventory gui = Bukkit.createInventory(null, size, searchTitle);
        
        int slot = 0;
        for (Coalition coalition : filteredCoalitions) {
            if (slot >= size - 9) break;
            
            List<String> lore = new ArrayList<>();
            lore.add("§7Members: §f" + coalition.getMembers().size());
            lore.add("§7Leader: §f" + getPlayerName(coalition.getLeader()));
            
            if (!coalition.getDescription().isEmpty()) {
                lore.add("§f");
                lore.add("§7" + coalition.getDescription());
            }
            
            if (!coalition.getTag().isEmpty()) {
                lore.add("§f");
                lore.add("§7Tag: §b[" + coalition.getTag() + "]");
            }
            
            lore.add("§f");
            lore.add("§e▶ Click to view details");
            
            gui.setItem(slot++, createItem(Material.SHIELD, 
                "§b◆ " + coalition.getName(), lore.toArray(new String[0])));
        }
        
        if (filteredCoalitions.isEmpty()) {
            gui.setItem(13, createProtectedItem(Material.BARRIER, "§c✗ No Results", 
                "§7No coalitions found", "§7Try a different search term"));
        }
        
        gui.setItem(size - 9, createItem(Material.COMPASS, "§e◉ New Search", 
            "§7Type in chat to search for coalitions"));
        
        gui.setItem(size - 5, createItem(Material.ARROW, "§a← Back", "§7Return to main menu"));
        gui.setItem(size - 1, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    public void openTreatySearch(Player player, String coalitionId, String searchTerm) {
        Coalition coalition = plugin.getCoalitionManager().getCoalition(coalitionId);
        if (coalition == null) return;
        
        Collection<Treaty> allTreaties = plugin.getTreatyManager().getCoalitionTreaties(coalitionId);
        List<Treaty> filteredTreaties = new ArrayList<>();
        
        String lowerSearchTerm = searchTerm.toLowerCase();
        
        for (Treaty treaty : allTreaties) {
            if (treaty.getName().toLowerCase().contains(lowerSearchTerm) ||
                treaty.getType().getDisplayName().toLowerCase().contains(lowerSearchTerm) ||
                (!treaty.getDescription().isEmpty() && treaty.getDescription().toLowerCase().contains(lowerSearchTerm))) {
                filteredTreaties.add(treaty);
            }
        }
        
        int size = Math.min(54, Math.max(18, (filteredTreaties.size() + 8) / 9 * 9));
        String searchTitle = searchTerm.isEmpty() ? "§b◉ All Treaties" : "§b◉ Search: " + searchTerm;
        Inventory gui = Bukkit.createInventory(null, size, searchTitle);
        
        int slot = 0;
        for (Treaty treaty : filteredTreaties) {
            if (slot >= size - 9) break;
            
            Material material = getTreatyMaterial(treaty);
            
            List<String> lore = new ArrayList<>();
            lore.add("§7Type: §f" + treaty.getType().getDisplayName());
            lore.add("§7Status: " + getStatusColor(treaty.getStatus()) + treaty.getStatus().name());
            
            Coalition other = getOtherCoalition(treaty, coalitionId);
            if (other != null) {
                lore.add("§7Partner: §f" + other.getName());
            }
            
            if (!treaty.getDescription().isEmpty()) {
                lore.add("§f");
                lore.add("§7" + MessageUtils.truncate(treaty.getDescription(), 30));
            }
            
            lore.add("§f");
            if (treaty.getStatus() == Treaty.TreatyStatus.PROPOSED) {
                if (treaty.getTargetCoalitionId().equals(coalitionId)) {
                    lore.add("§a▶ Left-click to accept");
                    lore.add("§c▶ Right-click to decline");
                } else {
                    lore.add("§e▶ Waiting for response");
                }
            } else if (treaty.getStatus() == Treaty.TreatyStatus.ACTIVE) {
                lore.add("§b▶ Left-click for treaty book");
                lore.add("§c▶ Right-click to revoke");
            } else {
                lore.add("§7▶ Click to view details");
            }
            
            gui.setItem(slot++, createItem(material, 
                treaty.getType().getEmoji() + " §b" + treaty.getName(), lore.toArray(new String[0])));
        }
        
        if (filteredTreaties.isEmpty()) {
            gui.setItem(13, createProtectedItem(Material.BARRIER, "§c✗ No Results", 
                "§7No treaties found", "§7Try a different search term"));
        }
        
        gui.setItem(size - 9, createItem(Material.COMPASS, "§e◉ New Search", 
            "§7Type in chat to search for treaties"));
        
        gui.setItem(size - 5, createItem(Material.ARROW, "§a← Back", "§7Return to treaty list"));
        gui.setItem(size - 1, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    public void openAlliesManagement(Player player, String coalitionId) {
        Coalition coalition = plugin.getCoalitionManager().getCoalition(coalitionId);
        if (coalition == null) {
            MessageUtils.sendError(player, "Coalition not found!");
            return;
        }
        
        Set<String> allyIds = coalition.getAlliedCoalitions();
        Collection<Coalition> potentialAllies = plugin.getCoalitionManager().getPublicCoalitions();
        
        List<Coalition> allies = new ArrayList<>();
        List<Coalition> nonAllies = new ArrayList<>();
        
        for (Coalition other : potentialAllies) {
            if (!other.getId().equals(coalitionId)) {
                if (allyIds.contains(other.getId())) {
                    allies.add(other);
                } else {
                    nonAllies.add(other);
                }
            }
        }
        
        int size = Math.min(54, Math.max(27, ((allies.size() + nonAllies.size()) + 8) / 9 * 9));
        Inventory gui = Bukkit.createInventory(null, size, "§a◈ " + coalition.getName() + " Allies");
        
        int slot = 0;
        
        for (Coalition ally : allies) {
            if (slot >= size - 9) break;
            
            List<String> lore = new ArrayList<>();
            lore.add("§a◈ Allied Coalition");
            lore.add("§7Members: §f" + ally.getMembers().size());
            lore.add("§7Leader: §f" + getPlayerName(ally.getLeader()));
            
            if (!ally.getDescription().isEmpty()) {
                lore.add("§f");
                lore.add("§7" + ally.getDescription());
            }
            
            if (!ally.getTag().isEmpty()) {
                lore.add("§f");
                lore.add("§7Tag: §b[" + ally.getTag() + "]");
            }
            
            lore.add("§f");
            if (coalition.hasPermission(player.getUniqueId())) {
                lore.add("§c▶ Click to remove alliance");
            } else {
                lore.add("§7▶ Click to view details");
            }
            
            gui.setItem(slot++, createItem(Material.EMERALD_BLOCK, 
                "§a◆ " + ally.getName(), lore.toArray(new String[0])));
        }
        
        for (Coalition other : nonAllies) {
            if (slot >= size - 9) break;
            
            List<String> lore = new ArrayList<>();
            lore.add("§7○ Not Allied");
            lore.add("§7Members: §f" + other.getMembers().size());
            lore.add("§7Leader: §f" + getPlayerName(other.getLeader()));
            
            if (!other.getDescription().isEmpty()) {
                lore.add("§f");
                lore.add("§7" + other.getDescription());
            }
            
            if (!other.getTag().isEmpty()) {
                lore.add("§f");
                lore.add("§7Tag: §b[" + other.getTag() + "]");
            }
            
            lore.add("§f");
            if (coalition.hasPermission(player.getUniqueId())) {
                lore.add("§a▶ Click to request alliance");
            } else {
                lore.add("§7▶ Click to view details");
            }
            
            gui.setItem(slot++, createItem(Material.IRON_BLOCK, 
                "§7◆ " + other.getName(), lore.toArray(new String[0])));
        }
        
        gui.setItem(size - 5, createItem(Material.ARROW, "§a← Back", "§7Return to coalition menu"));
        gui.setItem(size - 1, createItem(Material.BARRIER, "§c✖ Close", "§7Close this menu"));
        
        player.openInventory(gui);
    }
    
    private String formatTimeAgo(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return days + "d";
        } else if (hours > 0) {
            return hours + "h";
        } else if (minutes > 0) {
            return minutes + "m";
        } else {
            return seconds + "s";
        }
    }
    
    private Material getTreatyMaterial(Treaty treaty) {
        return switch (treaty.getType()) {
            case NON_AGGRESSION -> Material.WHITE_BANNER;
            case TRADE -> Material.GOLD_INGOT;
            case ALLIANCE -> Material.DIAMOND_SWORD;
            case PEACE -> Material.LILY_PAD;
            case CUSTOM -> Material.PAPER;
        };
    }
    
    private String getStatusColor(Treaty.TreatyStatus status) {
        return switch (status) {
            case ACTIVE -> "§a";
            case PROPOSED -> "§e";
            case DECLINED, REVOKED -> "§c";
            case EXPIRED -> "§7";
        };
    }
    
    private Coalition getOtherCoalition(Treaty treaty, String currentCoalitionId) {
        String otherId = treaty.getProposerCoalitionId().equals(currentCoalitionId) 
            ? treaty.getTargetCoalitionId() 
            : treaty.getProposerCoalitionId();
        
        return plugin.getCoalitionManager().getCoalition(otherId);
    }
    
    private String getPlayerRole(Coalition coalition, UUID playerId) {
        if (coalition.isLeader(playerId)) {
            return "§6Leader";
        } else if (coalition.isModerator(playerId)) {
            return "§eModerator";
        } else {
            return "§7Member";
        }
    }
    
    private String getPlayerName(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        return player != null ? player.getName() : "Unknown";
    }
    
    private ItemStack createItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        meta.setDisplayName(MessageUtils.colorize(name));
        
        if (lore.length > 0) {
            List<String> coloredLore = new ArrayList<>();
            for (String line : lore) {
                coloredLore.add(MessageUtils.colorize(line));
            }
            meta.setLore(coloredLore);
        }
        
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createProtectedItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        meta.setDisplayName(MessageUtils.colorize(name));
        
        if (lore.length > 0) {
            List<String> coloredLore = new ArrayList<>();
            for (String line : lore) {
                coloredLore.add(MessageUtils.colorize(line));
            }
            meta.setLore(coloredLore);
        }
        
        // Add a special tag to identify protected items
        List<String> existingLore = meta.hasLore() ? meta.getLore() : new ArrayList<>();
        existingLore.add("§8[GUI Item - Do Not Take]");
        meta.setLore(existingLore);
        
        item.setItemMeta(meta);
        return item;
    }
}