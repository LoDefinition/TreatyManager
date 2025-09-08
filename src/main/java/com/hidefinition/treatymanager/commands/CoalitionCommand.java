package com.hidefinition.treatymanager.commands;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.gui.CoalitionGUI;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.utils.MessageUtils;
import com.hidefinition.treatymanager.utils.PermissionUtils;
import com.hidefinition.treatymanager.utils.ValidationUtils;
import com.hidefinition.treatymanager.utils.SecurityManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

public class CoalitionCommand implements CommandExecutor, TabCompleter {
    
    private final TreatyManagerPlugin plugin;
    private final CoalitionGUI coalitionGUI;
    
    public CoalitionCommand(TreatyManagerPlugin plugin) {
        this.plugin = plugin;
        this.coalitionGUI = new CoalitionGUI(plugin);
    }
    
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, 
                           @NotNull String label, @NotNull String[] args) {
        
        if (!PermissionUtils.canUseTreatyManager(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "use treaty manager");
            return true;
        }
        
        if (args.length == 0) {
            if (sender instanceof Player player) {
                coalitionGUI.openCoalitionMain(player);
            } else {
                sendHelpMessage(sender);
            }
            return true;
        }
        
        String subcommand = args[0].toLowerCase();
        
        return switch (subcommand) {
            case "create" -> handleCreate(sender, args);
            case "disband" -> handleDisband(sender, args);
            case "invite" -> handleInvite(sender, args);
            case "kick" -> handleKick(sender, args);
            case "leave" -> handleLeave(sender, args);
            case "info" -> handleInfo(sender, args);
            case "list" -> handleList(sender, args);
            case "promote" -> handlePromote(sender, args);
            case "demote" -> handleDemote(sender, args);
            case "tag" -> handleTag(sender, args);
            case "description", "desc" -> handleDescription(sender, args);
            case "help" -> { sendHelpMessage(sender); yield true; }
            default -> { sendHelpMessage(sender); yield true; }
        };
    }
    
    private boolean handleCreate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canCreateCoalition(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "create coalitions");
            return true;
        }
        
        if (SecurityManager.isRateLimited(player, "coalition_create")) {
            MessageUtils.sendError(sender, "Please wait before creating another coalition!");
            return true;
        }
        
        if (SecurityManager.hasReachedActionLimit(player, "coalition_create", 3)) {
            MessageUtils.sendError(sender, "You have reached your daily coalition creation limit!");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /coalition create <name>");
            return true;
        }
        
        String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        
        if (SecurityManager.isSuspiciousActivity(player, name)) {
            MessageUtils.sendError(sender, "Your input contains suspicious content and has been blocked!");
            return true;
        }
        
        if (!ValidationUtils.isValidCoalitionName(name)) {
            MessageUtils.sendError(sender, "Invalid coalition name! Use 3-32 alphanumeric characters only.");
            return true;
        }
        
        if (plugin.getCoalitionManager().isPlayerInCoalition(player.getUniqueId())) {
            MessageUtils.sendError(sender, "You are already in a coalition! Leave your current one first.");
            return true;
        }
        
        if (plugin.getCoalitionManager().coalitionExists(name)) {
            MessageUtils.sendError(sender, "A coalition with that name already exists!");
            return true;
        }
        
        if (plugin.getCoalitionManager().createCoalition(name, player.getUniqueId())) {
            SecurityManager.incrementDailyAction(player, "coalition_create");
            MessageUtils.sendSuccess(sender, "🏗️ Coalition §f" + MessageUtils.formatCoalitionName(name) + " §acreated successfully!");
            MessageUtils.sendInfo(sender, "Use §f/coalition invite <player> §bto invite members.");
        } else {
            MessageUtils.sendError(sender, "Failed to create coalition!");
        }
        
        return true;
    }
    
    private boolean handleDisband(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canDisbandCoalition(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "disband coalitions");
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!coalition.isLeader(player.getUniqueId())) {
            MessageUtils.sendError(sender, "Only the coalition leader can disband the coalition!");
            return true;
        }
        
        String coalitionName = coalition.getName();
        if (plugin.getCoalitionManager().disbandCoalition(coalition.getId(), player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "💥 Coalition §f" + MessageUtils.formatCoalitionName(coalitionName) + " §cdisbanded");
        } else {
            MessageUtils.sendError(sender, "Failed to disband coalition!");
        }
        
        return true;
    }
    
    private boolean handleInvite(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canInviteToCoalition(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "invite to coalitions");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /coalition invite <player>");
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!coalition.hasPermission(player.getUniqueId())) {
            MessageUtils.sendError(sender, "You don't have permission to invite members!");
            return true;
        }
        
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendError(sender, "Player not found or offline!");
            return true;
        }
        
        if (coalition.getMembers().size() >= plugin.getConfigManager().getMaxMembersPerCoalition()) {
            MessageUtils.sendError(sender, "Coalition is full!");
            return true;
        }
        
        if (plugin.getCoalitionManager().invitePlayer(coalition.getId(), player.getUniqueId(), target.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "👥 §f" + MessageUtils.formatPlayerName(target.getName()) + " §ahas been invited to the coalition!");
            MessageUtils.sendInfo(target, "🏛️ You have been invited to coalition §f" + MessageUtils.formatCoalitionName(coalition.getName()) + "§b!");
        } else {
            MessageUtils.sendError(sender, "Failed to invite player! They may already be in a coalition.");
        }
        
        return true;
    }
    
    private boolean handleKick(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canKickFromCoalition(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "kick from coalitions");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /coalition kick <player>");
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!coalition.hasPermission(player.getUniqueId())) {
            MessageUtils.sendError(sender, "You don't have permission to kick members!");
            return true;
        }
        
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendError(sender, "Player not found or offline!");
            return true;
        }
        
        if (!coalition.isMember(target.getUniqueId())) {
            MessageUtils.sendError(sender, "That player is not in your coalition!");
            return true;
        }
        
        if (coalition.isLeader(target.getUniqueId())) {
            MessageUtils.sendError(sender, "You cannot kick the coalition leader!");
            return true;
        }
        
        if (plugin.getCoalitionManager().kickPlayer(coalition.getId(), player.getUniqueId(), target.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "🚪 §f" + MessageUtils.formatPlayerName(target.getName()) + " §ahas been kicked from the coalition");
            MessageUtils.sendError(target, "You have been kicked from coalition §f" + MessageUtils.formatCoalitionName(coalition.getName()));
        } else {
            MessageUtils.sendError(sender, "Failed to kick player!");
        }
        
        return true;
    }
    
    private boolean handleLeave(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (!PermissionUtils.canLeaveCoalition(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "leave coalitions");
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (coalition.isLeader(player.getUniqueId()) && coalition.getMembers().size() > 1) {
            MessageUtils.sendError(sender, "You cannot leave as leader with other members! Transfer leadership or disband the coalition first.");
            return true;
        }
        
        String coalitionName = coalition.getName();
        if (plugin.getCoalitionManager().leaveCoalition(player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "🚪 You have left coalition §f" + MessageUtils.formatCoalitionName(coalitionName));
        } else {
            MessageUtils.sendError(sender, "Failed to leave coalition!");
        }
        
        return true;
    }
    
    private boolean handleInfo(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        showDetailedCoalitionInfo(sender, coalition);
        return true;
    }
    
    private boolean handleList(CommandSender sender, String[] args) {
        if (!PermissionUtils.canViewTreaties(sender)) {
            PermissionUtils.sendNoPermissionMessage(sender, "view coalitions");
            return true;
        }
        
        Collection<Coalition> coalitions = plugin.getCoalitionManager().getPublicCoalitions();
        
        MessageUtils.sendInfo(sender, "🏛️ Public Coalitions (" + coalitions.size() + "):");
        
        for (Coalition coalition : coalitions) {
            MessageUtils.sendMessage(sender, "§b• " + coalition.getName() + 
                " §7[" + coalition.getMembers().size() + " members]");
        }
        
        if (coalitions.isEmpty()) {
            MessageUtils.sendMessage(sender, "§7No public coalitions found.");
        }
        
        return true;
    }
    
    private boolean handlePromote(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /coalition promote <player>");
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!coalition.isLeader(player.getUniqueId())) {
            MessageUtils.sendError(sender, "Only the coalition leader can promote members!");
            return true;
        }
        
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendError(sender, "Player not found or offline!");
            return true;
        }
        
        if (plugin.getCoalitionManager().promoteMember(coalition.getId(), player.getUniqueId(), target.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "⬆️ §f" + MessageUtils.formatPlayerName(target.getName()) + " §ahas been promoted to moderator!");
            MessageUtils.sendInfo(target, "You have been promoted to moderator in coalition §f" + MessageUtils.formatCoalitionName(coalition.getName()) + "§b!");
        } else {
            MessageUtils.sendError(sender, "Failed to promote player! They may already be a moderator or not in your coalition.");
        }
        
        return true;
    }
    
    private boolean handleDemote(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /coalition demote <player>");
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!coalition.isLeader(player.getUniqueId())) {
            MessageUtils.sendError(sender, "Only the coalition leader can demote members!");
            return true;
        }
        
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendError(sender, "Player not found or offline!");
            return true;
        }
        
        if (plugin.getCoalitionManager().demoteMember(coalition.getId(), player.getUniqueId(), target.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "⬇️ §f" + MessageUtils.formatPlayerName(target.getName()) + " §ahas been demoted to member");
            MessageUtils.sendError(target, "You have been demoted to member in coalition §f" + MessageUtils.formatCoalitionName(coalition.getName()));
        } else {
            MessageUtils.sendError(sender, "Failed to demote player! They may not be a moderator or not in your coalition.");
        }
        
        return true;
    }
    
    private boolean handleTag(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!coalition.hasPermission(player.getUniqueId())) {
            MessageUtils.sendError(sender, "You don't have permission to edit coalition settings!");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /coalition tag <tag> (max 6 characters)");
            return true;
        }
        
        String tag = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        
        if (!ValidationUtils.isValidTag(tag)) {
            MessageUtils.sendError(sender, "Invalid tag! Use up to 6 alphanumeric characters only.");
            return true;
        }
        
        if (plugin.getCoalitionManager().updateCoalition(coalition.getId(), "tag", tag, player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "🏷️ Coalition tag updated to §b[" + tag + "]§a!");
        } else {
            MessageUtils.sendError(sender, "Failed to update coalition tag!");
        }
        
        return true;
    }
    
    private boolean handleDescription(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            PermissionUtils.sendPlayerOnlyMessage(sender);
            return true;
        }
        
        Coalition coalition = plugin.getCoalitionManager().getPlayerCoalition(player.getUniqueId());
        if (coalition == null) {
            MessageUtils.sendError(sender, "You are not in a coalition!");
            return true;
        }
        
        if (!coalition.hasPermission(player.getUniqueId())) {
            MessageUtils.sendError(sender, "You don't have permission to edit coalition settings!");
            return true;
        }
        
        if (args.length < 2) {
            MessageUtils.sendError(sender, "Usage: /coalition description <text>");
            return true;
        }
        
        String description = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        
        if (!ValidationUtils.isValidDescription(description)) {
            MessageUtils.sendError(sender, "Invalid description! Maximum 256 characters allowed.");
            return true;
        }
        
        if (plugin.getCoalitionManager().updateCoalition(coalition.getId(), "description", description, player.getUniqueId())) {
            MessageUtils.sendSuccess(sender, "📝 Coalition description updated!");
        } else {
            MessageUtils.sendError(sender, "Failed to update coalition description!");
        }
        
        return true;
    }
    
    private void showDetailedCoalitionInfo(CommandSender sender, Coalition coalition) {
        MessageUtils.sendInfo(sender, "🏛️ Coalition Information:");
        MessageUtils.sendMessage(sender, "§7Name: §f" + coalition.getName());
        
        if (!coalition.getTag().isEmpty()) {
            MessageUtils.sendMessage(sender, "§7Tag: §b[" + coalition.getTag() + "]");
        }
        
        MessageUtils.sendMessage(sender, "§7Leader: §f" + getPlayerName(coalition.getLeader()));
        MessageUtils.sendMessage(sender, "§7Members: §f" + coalition.getMembers().size() + "/" + plugin.getConfigManager().getMaxMembersPerCoalition());
        MessageUtils.sendMessage(sender, "§7Moderators: §f" + coalition.getModerators().size());
        MessageUtils.sendMessage(sender, "§7Created: §f" + coalition.getCreatedDate().toLocalDate());
        
        if (!coalition.getDescription().isEmpty()) {
            MessageUtils.sendMessage(sender, "§7Description: §f" + coalition.getDescription());
        }
        
        int activeTreaties = plugin.getTreatyManager().getActiveTreaties(coalition.getId()).size();
        MessageUtils.sendMessage(sender, "§7Active Treaties: §f" + activeTreaties);
        
        if (!coalition.getConditions().isEmpty()) {
            MessageUtils.sendMessage(sender, "§7Conditions: §f" + coalition.getConditions().size());
        }
    }
    
    private String getPlayerName(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        return player != null ? player.getName() : "Unknown";
    }
    
    private void sendHelpMessage(CommandSender sender) {
        MessageUtils.sendInfo(sender, "🏛️ Coalition Commands:");
        MessageUtils.sendMessage(sender, "§b/coalition create <name> §7- Create a new coalition");
        MessageUtils.sendMessage(sender, "§b/coalition invite <player> §7- Invite a player");
        MessageUtils.sendMessage(sender, "§b/coalition kick <player> §7- Kick a member");
        MessageUtils.sendMessage(sender, "§b/coalition leave §7- Leave your coalition");
        MessageUtils.sendMessage(sender, "§b/coalition info §7- View coalition details");
        MessageUtils.sendMessage(sender, "§b/coalition list §7- List public coalitions");
        MessageUtils.sendMessage(sender, "§b/coalition tag <tag> §7- Set coalition tag");
        MessageUtils.sendMessage(sender, "§b/coalition description <text> §7- Set description");
        MessageUtils.sendMessage(sender, "§b/coalition promote <player> §7- Promote to moderator");
        MessageUtils.sendMessage(sender, "§b/coalition demote <player> §7- Demote to member");
    }
    
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, 
                                                @NotNull String alias, @NotNull String[] args) {
        
        if (args.length == 1) {
            return Arrays.asList("create", "disband", "invite", "kick", "leave", "info", "list", 
                "promote", "demote", "tag", "description", "help")
                .stream()
                .filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        
        if (args.length == 2) {
            String subcommand = args[0].toLowerCase();
            if ("invite".equals(subcommand) || "kick".equals(subcommand) || 
                "promote".equals(subcommand) || "demote".equals(subcommand)) {
                
                return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
        }
        
        return null;
    }
}