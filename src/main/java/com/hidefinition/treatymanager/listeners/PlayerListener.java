package com.hidefinition.treatymanager.listeners;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.gui.CoalitionGUI;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.models.Treaty;
import com.hidefinition.treatymanager.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class PlayerListener implements Listener {
    
    private final TreatyManagerPlugin plugin;
    private final CoalitionGUI coalitionGUI;
    
    public PlayerListener(TreatyManagerPlugin plugin) {
        this.plugin = plugin;
        this.coalitionGUI = new CoalitionGUI(plugin);
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        
        if (coalition != null) {
            Collection<Treaty> pending = plugin.getTreatyManager().getPendingTreaties(coalition.getId());
            if (!pending.isEmpty()) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    MessageUtils.sendInfo(player, "You have §e" + pending.size() + 
                        " §bpending treaty proposal(s). Use §f/treaties §bto view them.");
                }, 40L);
            }
        }
    }
    
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        
        String title = event.getView().getTitle();
        
        // More comprehensive title checking to prevent item taking from any Treaty Manager GUI
        if (!title.contains("Coalition") && !title.contains("Treaty") && !title.contains("Treaties") && 
            !title.contains("Members") && !title.contains("Allies") && !title.contains("Search")) return;
        
        // Always cancel the click first to prevent item taking
        event.setCancelled(true);
        
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        
        // If item has no metadata or display name, it's likely a GUI filler item - do nothing
        if (!clicked.hasItemMeta() || !clicked.getItemMeta().hasDisplayName()) return;
        
        // Check if this is a protected GUI item (like "No Results")
        if (clicked.hasItemMeta() && clicked.getItemMeta().hasLore()) {
            List<String> lore = clicked.getItemMeta().getLore();
            for (String line : lore) {
                if (line.contains("[GUI Item - Do Not Take]")) {
                    // This is a protected item, do nothing and return
                    return;
                }
            }
        }
        
        String displayName = clicked.getItemMeta().getDisplayName();
        
        if (title.equals("§b✦ Coalition Management")) {
            handleMainMenuClick(player, displayName, event.isLeftClick());
        } else if (title.contains("Treaties")) {
            handleTreatyMenuClick(player, displayName, event.isLeftClick());
        } else if (title.equals("§b◆ Public Coalitions")) {
            handleCoalitionListClick(player, displayName);
        } else if (title.contains("Members")) {
            handleMemberManagementClick(player, displayName, event.isLeftClick(), title);
        } else if (title.contains("All Server Treaties")) {
            handleAllTreatiesClick(player, displayName);
        } else if (title.contains("Search:") || title.contains("All Coalitions") || title.contains("All Treaties")) {
            handleSearchClick(player, displayName, title);
        } else if (title.contains("Allies")) {
            handleAlliesClick(player, displayName);
        }
    }
    
    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        
        String title = event.getView().getTitle();
        
        // Prevent dragging items in Treaty Manager GUIs
        if (title.contains("Coalition") || title.contains("Treaty") || title.contains("Treaties") || 
            title.contains("Members") || title.contains("Allies") || title.contains("Search")) {
            event.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onInventoryMoveItem(InventoryMoveItemEvent event) {
        // Prevent hopper/automated item movement from Treaty Manager GUIs
        if (event.getSource().getHolder() instanceof Player) {
            String sourceTitle = event.getSource().getViewers().isEmpty() ? "" : 
                event.getSource().getViewers().get(0).getOpenInventory().getTitle();
            
            if (sourceTitle.contains("Coalition") || sourceTitle.contains("Treaty") || sourceTitle.contains("Treaties") || 
                sourceTitle.contains("Members") || sourceTitle.contains("Allies") || sourceTitle.contains("Search")) {
                event.setCancelled(true);
            }
        }
    }
    
    private boolean isTreatyManagerGUI(String title) {
        return title.contains("Coalition") || title.contains("Treaty") || title.contains("Treaties") || 
               title.contains("Members") || title.contains("Allies") || title.contains("Search");
    }
    
    private void handleMainMenuClick(Player player, String displayName, boolean leftClick) {
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        
        if (displayName.contains("Create Coalition")) {
            player.closeInventory();
            MessageUtils.sendInfo(player, "Use §f/coalition create <name> §bto create a coalition");
            
        } else if (displayName.contains("Browse Coalitions")) {
            coalitionGUI.openCoalitionList(player);
            
        } else if (displayName.contains("Search Coalitions")) {
            coalitionGUI.openCoalitionSearch(player, "");
            
        } else if (displayName.contains("Treaties") && playerCoalition != null) {
            coalitionGUI.openTreatyList(player, playerCoalition.getId());
            
        } else if (displayName.contains("Manage Members")) {
            coalitionGUI.openMemberManagement(player, playerCoalition.getId());
            
        } else if (displayName.contains("Coalition Settings")) {
            player.closeInventory();
            MessageUtils.sendInfo(player, "Use §f/coalition info §bto view settings");
            
        } else if (displayName.contains("Allied Coalitions")) {
            coalitionGUI.openAlliesManagement(player, playerCoalition.getId());
            
        } else if (displayName.contains("Disband Coalition")) {
            player.closeInventory();
            MessageUtils.sendInfo(player, "Use §f/coalition disband §cto disband your coalition");
            
        } else if (displayName.contains("Leave Coalition")) {
            player.closeInventory();
            MessageUtils.sendInfo(player, "Use §f/coalition leave §cto leave your coalition");
            
        } else if (displayName.contains("All Treaties")) {
            coalitionGUI.openAllTreaties(player);
            
        } else if (displayName.contains("Close")) {
            player.closeInventory();
        }
    }
    
    private void handleTreatyMenuClick(Player player, String displayName, boolean leftClick) {
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) return;
        
        if (displayName.contains("Propose New Treaty")) {
            player.closeInventory();
            MessageUtils.sendInfo(player, "Use §f/treaty propose <coalition> <name> §bto create a treaty");
            
        } else if (displayName.contains("Back")) {
            coalitionGUI.openCoalitionMain(player);
            
        } else if (displayName.contains("Close")) {
            player.closeInventory();
            
        } else {
            String treatyName = MessageUtils.colorize(displayName).replaceAll("§[0-9a-fk-or]", "").trim();
            treatyName = treatyName.replaceFirst("^[^a-zA-Z]*", "").trim();
            
            Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
            if (treaty == null) return;
            
            if (treaty.getStatus() == Treaty.TreatyStatus.PROPOSED && 
                treaty.getTargetCoalitionId().equals(playerCoalition.getId())) {
                
                if (leftClick) {
                    if (plugin.getTreatyManager().acceptTreaty(treaty.getId(), player.getUniqueId())) {
                        MessageUtils.sendSuccess(player, "Treaty §f" + treaty.getName() + " §aaccepted!");
                        coalitionGUI.openTreatyList(player, playerCoalition.getId());
                    } else {
                        MessageUtils.sendError(player, "Failed to accept treaty!");
                    }
                } else {
                    if (plugin.getTreatyManager().declineTreaty(treaty.getId(), player.getUniqueId())) {
                        MessageUtils.sendSuccess(player, "Treaty §f" + treaty.getName() + " §cdeclined");
                        coalitionGUI.openTreatyList(player, playerCoalition.getId());
                    } else {
                        MessageUtils.sendError(player, "Failed to decline treaty!");
                    }
                }
                
            } else if (treaty.getStatus() == Treaty.TreatyStatus.ACTIVE) {
                if (leftClick) {
                    player.closeInventory();
                    plugin.getTreatyManager().shareTreatyAsBook(player, treaty.getId());
                } else {
                    if (plugin.getTreatyManager().revokeTreaty(treaty.getId(), player.getUniqueId())) {
                        MessageUtils.sendSuccess(player, "Treaty §f" + treaty.getName() + " §crevoked");
                        coalitionGUI.openTreatyList(player, playerCoalition.getId());
                    } else {
                        MessageUtils.sendError(player, "Failed to revoke treaty!");
                    }
                }
            }
        }
    }
    
    private void handleCoalitionListClick(Player player, String displayName) {
        if (displayName.contains("Back")) {
            coalitionGUI.openCoalitionMain(player);
        } else if (displayName.contains("Close")) {
            player.closeInventory();
        } else {
            String coalitionName = MessageUtils.colorize(displayName).replaceAll("§[0-9a-fk-or]", "").trim();
            coalitionName = coalitionName.replaceFirst("^[^a-zA-Z]*", "").trim();
            
            Coalition coalition = plugin.getCoalitionManager().findCoalitionByName(coalitionName);
            if (coalition != null) {
                player.closeInventory();
                showCoalitionInfo(player, coalition);
            }
        }
    }
    
    private void showCoalitionInfo(Player player, Coalition coalition) {
        MessageUtils.sendInfo(player, "§b🏛️ Coalition Information:");
        MessageUtils.sendMessage(player, "§7Name: §f" + coalition.getName());
        MessageUtils.sendMessage(player, "§7Leader: §f" + getPlayerName(coalition.getLeader()));
        MessageUtils.sendMessage(player, "§7Members: §f" + coalition.getMembers().size());
        MessageUtils.sendMessage(player, "§7Created: §f" + coalition.getCreatedDate().toLocalDate());
        
        if (!coalition.getDescription().isEmpty()) {
            MessageUtils.sendMessage(player, "§7Description: §f" + coalition.getDescription());
        }
        
        if (!coalition.getTag().isEmpty()) {
            MessageUtils.sendMessage(player, "§7Tag: §b[" + coalition.getTag() + "]");
        }
        
        Collection<Treaty> activeTreaties = plugin.getTreatyManager().getActiveTreaties(coalition.getId());
        if (!activeTreaties.isEmpty()) {
            MessageUtils.sendMessage(player, "§7Active Treaties: §f" + activeTreaties.size());
        }
    }
    
    private Treaty findTreatyByName(String name, String coalitionId) {
        return plugin.getTreatyManager().getCoalitionTreaties(coalitionId).stream()
                .filter(t -> t.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }
    
    private void handleMemberManagementClick(Player player, String displayName, boolean leftClick, String title) {
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) return;
        
        if (displayName.contains("Invite Member")) {
            player.closeInventory();
            MessageUtils.sendInfo(player, "Use §f/coalition invite <player> §bto invite players");
            
        } else if (displayName.contains("Back")) {
            coalitionGUI.openCoalitionMain(player);
            
        } else if (displayName.contains("Close")) {
            player.closeInventory();
            
        } else {
            String playerName = MessageUtils.colorize(displayName).replaceAll("§[0-9a-fk-or]", "").trim();
            
            Player targetPlayer = Bukkit.getPlayer(playerName);
            if (targetPlayer == null) {
                OfflinePlayer offlineTarget = Bukkit.getOfflinePlayer(playerName);
                if (offlineTarget.hasPlayedBefore()) {
                    UUID targetId = offlineTarget.getUniqueId();
                    
                    if (playerCoalition.hasPermission(player.getUniqueId()) && !playerCoalition.isLeader(targetId)) {
                        if (leftClick) {
                            if (playerCoalition.isModerator(targetId)) {
                                playerCoalition.removeModerator(targetId);
                                plugin.getCoalitionManager().saveCoalition(playerCoalition);
                                MessageUtils.sendSuccess(player, "§f" + playerName + " §ahas been demoted to member");
                                coalitionGUI.openMemberManagement(player, playerCoalition.getId());
                            } else {
                                playerCoalition.addModerator(targetId);
                                plugin.getCoalitionManager().saveCoalition(playerCoalition);
                                MessageUtils.sendSuccess(player, "§f" + playerName + " §ahas been promoted to moderator");
                                coalitionGUI.openMemberManagement(player, playerCoalition.getId());
                            }
                        } else {
                            playerCoalition.removeMember(targetId);
                            plugin.getCoalitionManager().saveCoalition(playerCoalition);
                            MessageUtils.sendSuccess(player, "§f" + playerName + " §ahas been kicked from the coalition");
                            coalitionGUI.openMemberManagement(player, playerCoalition.getId());
                            
                            if (offlineTarget.isOnline()) {
                                MessageUtils.sendInfo(targetPlayer, "You have been kicked from coalition §f" + playerCoalition.getName());
                            }
                        }
                    } else {
                        player.closeInventory();
                        MessageUtils.sendInfo(player, "§7Player info for §f" + playerName);
                    }
                }
            } else {
                UUID targetId = targetPlayer.getUniqueId();
                
                if (playerCoalition.hasPermission(player.getUniqueId()) && !playerCoalition.isLeader(targetId)) {
                    if (leftClick) {
                        if (playerCoalition.isModerator(targetId)) {
                            playerCoalition.removeModerator(targetId);
                            plugin.getCoalitionManager().saveCoalition(playerCoalition);
                            MessageUtils.sendSuccess(player, "§f" + playerName + " §ahas been demoted to member");
                            MessageUtils.sendInfo(targetPlayer, "You have been demoted to member in §f" + playerCoalition.getName());
                            coalitionGUI.openMemberManagement(player, playerCoalition.getId());
                        } else {
                            playerCoalition.addModerator(targetId);
                            plugin.getCoalitionManager().saveCoalition(playerCoalition);
                            MessageUtils.sendSuccess(player, "§f" + playerName + " §ahas been promoted to moderator");
                            MessageUtils.sendInfo(targetPlayer, "You have been promoted to moderator in §f" + playerCoalition.getName());
                            coalitionGUI.openMemberManagement(player, playerCoalition.getId());
                        }
                    } else {
                        playerCoalition.removeMember(targetId);
                        plugin.getCoalitionManager().saveCoalition(playerCoalition);
                        MessageUtils.sendSuccess(player, "§f" + playerName + " §ahas been kicked from the coalition");
                        MessageUtils.sendInfo(targetPlayer, "You have been kicked from coalition §f" + playerCoalition.getName());
                        coalitionGUI.openMemberManagement(player, playerCoalition.getId());
                    }
                } else {
                    player.closeInventory();
                    MessageUtils.sendInfo(player, "§7Player info for §f" + playerName);
                }
            }
        }
    }
    
    private void handleAllTreatiesClick(Player player, String displayName) {
        if (displayName.contains("Back")) {
            coalitionGUI.openCoalitionMain(player);
        } else if (displayName.contains("Close")) {
            player.closeInventory();
        } else {
            String treatyName = MessageUtils.colorize(displayName).replaceAll("§[0-9a-fk-or]", "").trim();
            treatyName = treatyName.replaceFirst("^[^a-zA-Z]*", "").trim();
            
            Treaty treaty = findTreatyByName(treatyName);
            if (treaty != null) {
                player.closeInventory();
                MessageUtils.sendMessage(player, treaty.getFormattedInfo());
            }
        }
    }
    
    private Treaty findTreatyByName(String name) {
        return plugin.getTreatyManager().getAllTreaties().stream()
                .filter(t -> t.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }
    
    private void handleSearchClick(Player player, String displayName, String title) {
        if (displayName.contains("New Search")) {
            player.closeInventory();
            MessageUtils.sendInfo(player, "§7Type your search term in chat and then reopen this menu");
            
        } else if (displayName.contains("Back")) {
            if (title.contains("Coalitions")) {
                coalitionGUI.openCoalitionMain(player);
            } else if (title.contains("Treaties")) {
                Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
                if (playerCoalition != null) {
                    coalitionGUI.openTreatyList(player, playerCoalition.getId());
                }
            }
            
        } else if (displayName.contains("Close")) {
            player.closeInventory();
            
        } else {
            if (title.contains("Coalitions")) {
                String coalitionName = MessageUtils.colorize(displayName).replaceAll("§[0-9a-fk-or]", "").trim();
                coalitionName = coalitionName.replaceFirst("^[^a-zA-Z]*", "").trim();
                
                Coalition coalition = plugin.getCoalitionManager().findCoalitionByName(coalitionName);
                if (coalition != null) {
                    player.closeInventory();
                    showCoalitionInfo(player, coalition);
                }
            } else if (title.contains("Treaties")) {
                String treatyName = MessageUtils.colorize(displayName).replaceAll("§[0-9a-fk-or]", "").trim();
                treatyName = treatyName.replaceFirst("^[^a-zA-Z]*", "").trim();
                
                Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
                if (playerCoalition != null) {
                    Treaty treaty = findTreatyByName(treatyName, playerCoalition.getId());
                    if (treaty != null) {
                        player.closeInventory();
                        MessageUtils.sendMessage(player, treaty.getFormattedInfo());
                    }
                }
            }
        }
    }
    
    private void handleAlliesClick(Player player, String displayName) {
        Coalition playerCoalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (playerCoalition == null) return;
        
        if (displayName.contains("Back")) {
            coalitionGUI.openCoalitionMain(player);
            
        } else if (displayName.contains("Close")) {
            player.closeInventory();
            
        } else {
            String coalitionName = MessageUtils.colorize(displayName).replaceAll("§[0-9a-fk-or]", "").trim();
            coalitionName = coalitionName.replaceFirst("^[^a-zA-Z]*", "").trim();
            
            Coalition targetCoalition = plugin.getCoalitionManager().findCoalitionByName(coalitionName);
            if (targetCoalition != null && playerCoalition.hasPermission(player.getUniqueId())) {
                
                if (playerCoalition.isAlly(targetCoalition.getId())) {
                    playerCoalition.removeAlly(targetCoalition.getId());
                    targetCoalition.removeAlly(playerCoalition.getId());
                    
                    plugin.getCoalitionManager().saveCoalition(playerCoalition);
                    plugin.getCoalitionManager().saveCoalition(playerCoalition);
                    
                    MessageUtils.sendSuccess(player, "Alliance with §f" + targetCoalition.getName() + " §ahas been removed");
                    
                    Collection<UUID> targetMembers = targetCoalition.getMembers();
                    for (UUID memberId : targetMembers) {
                        Player targetPlayer = Bukkit.getPlayer(memberId);
                        if (targetPlayer != null) {
                            MessageUtils.sendInfo(targetPlayer, "Alliance with §f" + playerCoalition.getName() + " §bhas been ended");
                        }
                    }
                    
                } else {
                    playerCoalition.addAlly(targetCoalition.getId());
                    targetCoalition.addAlly(playerCoalition.getId());
                    
                    plugin.getCoalitionManager().saveCoalition(playerCoalition);
                    plugin.getCoalitionManager().saveCoalition(playerCoalition);
                    
                    MessageUtils.sendSuccess(player, "Alliance with §f" + targetCoalition.getName() + " §ahas been established");
                    
                    Collection<UUID> targetMembers = targetCoalition.getMembers();
                    for (UUID memberId : targetMembers) {
                        Player targetPlayer = Bukkit.getPlayer(memberId);
                        if (targetPlayer != null) {
                            MessageUtils.sendInfo(targetPlayer, "§f" + playerCoalition.getName() + " §bhas formed an alliance with your coalition!");
                        }
                    }
                }
                
                coalitionGUI.openAlliesManagement(player, playerCoalition.getId());
                
            } else if (targetCoalition != null) {
                player.closeInventory();
                showCoalitionInfo(player, targetCoalition);
            }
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
}